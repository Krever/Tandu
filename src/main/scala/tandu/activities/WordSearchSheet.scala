package tandu.activities

import com.raquo.laminar.api.L.*
import tandu.i18n.{Lang, Strings}
import tandu.ui.SheetBuilder
import tandu.ui.Components.s

import scala.annotation.tailrec
import scala.collection.mutable
import scala.util.Random

/** The printed Word Search sheet: the recipe, its URL codec, the pages and
  * the generator. Every asked word is on its puzzle, and it can be found
  * there exactly once. */
object WordSearchSheet:
  import WordSearch.{Dir, Placement, Puzzle}

  // ---------- recipe ----------

  /** Puzzles per page, the grid side in mm, and the largest grid that
    * keeps a cell at least about 7 mm (letters big enough to circle). */
  enum PerPage(val n: Int, val gridMm: Int, val maxSize: Int):
    case One extends PerPage(1, 150, 15)
    case Two extends PerPage(2, 95, 13)
    case Four extends PerPage(4, 84, 12)

  val MinSize = 6
  val MinWords = 3

  /** The recipe of a sheet. Across and down are always on; see
    * [[directions]]. When `answers` is on, the sheet ends with pages of the
    * solved grids. */
  final case class SheetConfig(perPage: PerPage, size: Int, words: Int, diagonal: Boolean, backwards: Boolean, answers: Boolean)

  extension (c: SheetConfig)
    /** The size in `MinSize..perPage.maxSize`, and the words in
      * `MinWords..size`. */
    def clamped: SheetConfig =
      val size = SheetBuilder.clamp(c.size, MinSize, c.perPage.maxSize)
      c.copy(size = size, words = SheetBuilder.clamp(c.words, MinWords, size))
    def withPerPage(p: PerPage): SheetConfig = c.copy(perPage = p).clamped
    def withSize(n: Int): SheetConfig = c.copy(size = n).clamped
    def withWords(n: Int): SheetConfig = c.copy(words = n).clamped

  val sheetPresets: List[SheetBuilder.Preset[SheetConfig]] = List(
    SheetBuilder.Preset("easy", _.wordSearch.easy.name, SheetConfig(PerPage.Four, 8, 6, diagonal = false, backwards = false, answers = false)),
    SheetBuilder.Preset("medium", _.wordSearch.medium.name, SheetConfig(PerPage.Four, 11, 8, diagonal = true, backwards = false, answers = false)),
    SheetBuilder.Preset("hard", _.wordSearch.hard.name, SheetConfig(PerPage.One, 13, 10, diagonal = true, backwards = true, answers = false))
  )

  /** The settings token of a preset (the first preset for an unknown id),
    * for workbook rows. */
  def presetToken(presetId: String): String = SheetBuilder.presetToken(sheetSpec, presetId)

  // ---------- workbook ----------

  /** All page bodies of a workbook row; the answer pages follow when the
    * row has answers on. */
  def workbookPages(token: String, n: Int, lang: Lang, rng: Random): Seq[HtmlElement] =
    SheetBuilder.workbookPages(sheetSpec, token, n, lang, rng)

  /** The editor of a workbook row: the print page's form and preview. */
  def settingsEditor(token: Var[String]): HtmlElement = SheetBuilder.embedded(sheetSpec, token)

  /** The workbook row label: the preset name, otherwise the size and the
    * words (for example "11×11 · Words 8"; a label, not "8 words", so
    * that no language needs plural forms). */
  def tokenSummary(token: String): Strings => String =
    val c = decodeConfig(token)
    SheetBuilder.presetName(sheetSpec, c).getOrElse(str => s"${c.size}×${c.size} · ${form(_.words)(str)} ${c.words}")

  // ---------- codec ----------

  /** The recipe as one URL path segment, for example `pp4.s8.w6`, with
    * `.diag`, `.back` and `.ans` when they are on. */
  def encodeConfig(c: SheetConfig): String =
    def flag(on: Boolean, t: String) = if on then s".$t" else ""
    s"pp${c.perPage.n}.s${c.size}.w${c.words}" + flag(c.diagonal, "diag") + flag(c.backwards, "back") + flag(c.answers, "ans")

  private val PerPageToken = "pp(\\d+)".r
  private val SizeToken = "s(\\d+)".r
  private val WordsToken = "w(\\d+)".r

  /** The recipe from a URL path segment. The order of tokens does not
    * matter. A missing or bad token keeps the value of the first preset;
    * flags are off when missing. The size and the words are clamped to
    * their limits. Therefore an edited or old link always gives a valid
    * recipe. */
  def decodeConfig(token: String): SheetConfig =
    val start = sheetPresets.head.config
    token.split('.').foldLeft(start) { (c, t) =>
      t match
        case "diag"          => c.copy(diagonal = true)
        case "back"          => c.copy(backwards = true)
        case "ans"           => c.copy(answers = true)
        case PerPageToken(n) => PerPage.values.find(p => n.toIntOption.contains(p.n)).fold(c)(p => c.copy(perPage = p))
        // toIntOption: a digit run too long for an Int must not throw.
        case SizeToken(n)    => n.toIntOption.fold(c)(v => c.copy(size = v))
        case WordsToken(n)   => n.toIntOption.fold(c)(v => c.copy(words = v))
        case _               => c
    }.clamped

  // ---------- pages ----------

  // The pages: puzzles, then answers (see SheetBuilder.withAnswers).
  export SheetBuilder.{AnswerEntry, SheetPage}

  /** Answers are small: 4 columns × 5 rows of grids on a page. */
  val AnswersPerPage = 20
  private val AnswerColumns = 4

  /** `n` puzzle pages from one seed, then the answer pages when answers
    * are on (see [[SheetBuilder.withAnswers]]). */
  def sheetPages(c: SheetConfig, n: Int, seed: Long, lang: Lang): IndexedSeq[SheetPage[Puzzle]] =
    val dirs = directions(c.diagonal, c.backwards)
    SheetBuilder.withAnswers(n, c.perPage.n, AnswersPerPage, c.answers, seed)((_, rng) =>
      pagePuzzles(c.size, c.words, dirs, c.perPage.n, lang, rng))

  // ---------- generator ----------

  /** Across and down always; `diagonal` adds the two left-to-right
    * diagonals; `backwards` adds the reverse of every direction that is
    * on. */
  def directions(diagonal: Boolean, backwards: Boolean): Vector[Dir] =
    val forward = WordSearch.Across ++ (if diagonal then WordSearch.Diagonals else Vector.empty)
    if backwards then forward ++ forward.map(WordSearch.reverse) else forward

  private val AllDirections: Vector[Dir] = directions(diagonal = true, backwards = true)

  /** How many times `word` can be found in the grid, in any of the 8
    * directions, counting up to `cap`. An occurrence is a set of cells: a
    * palindrome read backwards on the same cells counts once (each of its
    * occurrences matches twice, from both ends). This is the generator's
    * hot path, so it uses plain loops and stops at the cap. */
  def occurrences(p: Puzzle, word: String, cap: Int = Int.MaxValue): Int =
    val n = p.size
    val last = word.length - 1
    val palindrome = word == word.reverse
    val rawCap = if palindrome && cap < Int.MaxValue / 2 then cap * 2 else cap
    var count = 0
    var r = 0
    while r < n && count < rawCap do
      var c = 0
      while c < n && count < rawCap do
        if p.letterAt(r, c) == word.charAt(0) then
          for d <- AllDirections do
            val (er, ec) = (r + d.dr * last, c + d.dc * last)
            if er >= 0 && er < n && ec >= 0 && ec < n then
              var i = 1
              while i <= last && p.letterAt(r + d.dr * i, c + d.dc * i) == word.charAt(i) do i += 1
              if i > last then count += 1
        c += 1
      r += 1
    if palindrome then count / 2 else count

  /** True when one word is part of the other, forwards or reversed. Two
    * such words on one puzzle would make the shorter one appear twice. */
  private def related(a: String, b: String): Boolean =
    a.contains(b) || b.contains(a) || a.contains(b.reverse) || b.contains(a.reverse)

  /** The puzzles that [[pagePuzzles]] makes before it keeps one that has a
    * word more than once, and the new fillers that it tries for each. */
  private val MakeTries = 10
  private val RefillTries = 20

  /** `count` puzzles for one page, from one shuffled bank of the language
    * (words of 3 to size−1 letters). A word is not used twice on the page,
    * and is not part of another word of its puzzle. A puzzle in which a
    * word can be found more than once gets new filler; if that does not
    * help (or a word did not fit), it is made again. If no try works
    * (measured: practically never), the last puzzle is kept. */
  def pagePuzzles(size: Int, words: Int, dirs: Vector[Dir], count: Int, lang: Lang, rng: Random): Vector[Puzzle] =
    val bank = WordSearch.wordPool(lang, size - 1, rng)
    val used = mutable.Set.empty[String]
    def accept(placed: collection.Seq[Placement], w: String): Boolean = !placed.exists(pl => related(pl.word, w))
    def onceEach(p: Puzzle): Boolean = p.words.forall(occurrences(p, _, cap = 2) == 1)
    // New filler cannot add a word that did not fit.
    def refilled(p: Puzzle): Option[Puzzle] =
      if p.words.size != words then None
      else Iterator.iterate(p)(q => WordSearch.fillIn(size, q.placements, rng)).take(RefillTries + 1).find(onceEach)
    def puzzle(): Puzzle =
      @tailrec def go(tries: Int): Puzzle =
        val made = WordSearch.build(size, dirs, bank.iterator.filterNot(used), words, rng, accept)
        refilled(made) match
          case Some(p)            => p
          case None if tries <= 1 => made
          case None               => go(tries - 1)
      go(MakeTries)
    Vector.fill(count) {
      val p = puzzle()
      used ++= p.words
      p
    }

  // ---------- sheet builder ----------

  lazy val sheetSpec: SheetBuilder.Spec[SheetConfig, SheetPage[Puzzle]] = SheetBuilder.Spec(
    testIdPrefix = "ws",
    presets = sheetPresets,
    encode = encodeConfig,
    decode = decodeConfig,
    title = _ => _.offline.wordSearch.printTitle,
    pagesOf = sheetPages,
    body = sheetBody,
    form = sheetForm,
    newLabel = _.wordSearch.newGame
  )

  /** A label of the sheet form. */
  private def form(f: Strings.WordSearchForm => String): Strings => String = str => f(str.offline.wordSearch.form)

  /** The grid side in mm of one answer: 5 rows of answers, with their
    * labels and gaps, must fit on one A4 page. */
  private val AnswerMm = 40

  /** One grid of letters, `mm` wide. With `marks`, a rounded stroke over
    * each placed word (the answers). */
  private def grid(p: Puzzle, mm: Int, marks: Boolean): HtmlElement =
    val n = p.size
    div(
      cls := "word-search-print-grid",
      styleAttr := s"--ws-size: $n; width: ${mm}mm; height: ${mm}mm; font-size: ${"%.2f".format(0.55 * mm / n)}mm;",
      for r <- 0 until n; c <- 0 until n yield div(cls := "word-search-print-cell", p.letterAt(r, c).toString),
      when(marks)(
        svg.svg(
          svg.cls := "ws-answer__marks",
          svg.viewBox := s"0 0 $n $n",
          p.placements.map { pl =>
            val ((r0, c0), (r1, c1)) = (pl.cells.head, pl.cells.last)
            svg.line(
              svg.cls := "ws-answer__mark",
              svg.x1 := (c0 + 0.5).toString, svg.y1 := (r0 + 0.5).toString,
              svg.x2 := (c1 + 0.5).toString, svg.y2 := (r1 + 0.5).toString
            )
          }
        )
      )
    )

  def sheetBody(c: SheetConfig, page: SheetPage[Puzzle]): HtmlElement =
    page match
      case SheetPage.Puzzles(ps) =>
        div(
          cls := s"word-search-print-sheet word-search-print-sheet--pp${c.perPage.n}",
          ps.map { p =>
            div(
              cls := "word-search-print-board",
              grid(p, c.perPage.gridMm, marks = false),
              div(
                cls := "word-search-print-words",
                h4(cls := "word-search-print-words__title", child.text <-- s(_.offline.wordSearch.wordsLabel)),
                ul(cls := "word-search-print-list", p.words.map(w => li(w)))
              )
            )
          }
        )
      case SheetPage.Answers(entries) =>
        SheetBuilder.answersBody(entries, AnswerColumns)(grid(_, AnswerMm, marks = true))

  /** The form rows: puzzles per page (first: it limits the size), size,
    * words, directions, answers. */
  private def sheetForm(config: Var[SheetConfig]): HtmlElement =
    val c = config.signal
    SheetBuilder.form(
      SheetBuilder.formRow(form(_.perPage), SheetBuilder.pills(
        "ws-per-page", c.map(_.perPage),
        PerPage.values.toList.map(p => (p, p.n.toString, Val(p.n.toString))),
        p => config.update(_.withPerPage(p)))),
      SheetBuilder.formRow(form(_.size),
        SheetBuilder.fieldStepper(config, "ws-size", _.size, _ => MinSize, _.perPage.maxSize, (k, v) => k.withSize(v))),
      SheetBuilder.formRow(form(_.words),
        SheetBuilder.fieldStepper(config, "ws-words", _.words, _ => MinWords, _.size, (k, v) => k.withWords(v))),
      SheetBuilder.formRow(form(_.directions), div(
        cls := "sb-chips",
        SheetBuilder.chip("ws-diagonal", c.map(_.diagonal), s(form(_.diagonal)), () => config.update(k => k.copy(diagonal = !k.diagonal))),
        SheetBuilder.chip("ws-backwards", c.map(_.backwards), s(form(_.backwards)), () => config.update(k => k.copy(backwards = !k.backwards)))
      )),
      SheetBuilder.flag(config, "ws-answers", _.printable.answers, _.answers, k => k.copy(answers = !k.answers))
    )
