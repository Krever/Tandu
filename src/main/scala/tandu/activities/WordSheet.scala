package tandu.activities

import com.raquo.laminar.api.L.*
import tandu.i18n.{Lang, Strings}
import tandu.ui.SheetBuilder
import tandu.ui.Components.s

import scala.util.Random

/** The printed Word Builder sheet: six kinds of puzzle that check
  * themselves. A page holds one kind, or (mixed) two or three kinds in
  * thirds of the page. A short form (page types, word length, capitals,
  * mix, answers) and presets set the recipe. */
object WordSheet:
  import WordPuzzles.{Crossword, MatchUp, WordLength, WordPicker, crossword, matchUp, missings, reads, secrets, spells}

  /** The kinds of puzzle. The order is the order in the form and in the URL. */
  enum PageType:
    case Spell, Missing, Read, Match, Secret, Cross

  /** One section of a page. */
  enum Part(val pageType: PageType):
    case SpellP(spells: Vector[WordPuzzles.Spell]) extends Part(PageType.Spell)
    case MissingP(missings: Vector[WordPuzzles.Missing]) extends Part(PageType.Missing)
    case ReadP(reads: Vector[WordPuzzles.Read]) extends Part(PageType.Read)
    case MatchP(matchUp: MatchUp) extends Part(PageType.Match)
    case SecretP(secrets: Vector[WordPuzzles.Secret]) extends Part(PageType.Secret)
    case CrossP(crossword: Crossword) extends Part(PageType.Cross)

  /** One puzzle page: one part, or the parts of a mixed page. */
  final case class WordPage(parts: Vector[Part])

  // ---------- recipe ----------

  final case class SheetConfig(types: Set[PageType], length: WordLength, caps: Boolean, mix: Boolean, answers: Boolean)

  extension (c: SheetConfig)
    /** At least one page type; mixing needs two types or more. */
    def clamped: SheetConfig =
      val types = if c.types.isEmpty then sheetPresets.head.config.types else c.types
      c.copy(types = types, mix = c.mix && types.size > 1)
    /** Turn one page type on or off; the last type stays on. */
    def withType(t: PageType): SheetConfig = c.copy(types = SheetBuilder.toggle(c.types, t)).clamped

  import PageType.*

  val sheetPresets: List[SheetBuilder.Preset[SheetConfig]] = List(
    SheetBuilder.Preset("easy", _.wordBuilder.easy.name,
      SheetConfig(Set(Spell, Read, Match, Secret), WordLength.Short, caps = true, mix = false, answers = false)),
    SheetBuilder.Preset("medium", _.wordBuilder.medium.name,
      SheetConfig(Set(Spell, Missing, Match, Secret, Cross), WordLength.Medium, caps = false, mix = true, answers = false)),
    SheetBuilder.Preset("hard", _.wordBuilder.hard.name,
      SheetConfig(Set(Spell, Missing, Secret, Cross), WordLength.Long, caps = false, mix = false, answers = false))
  )

  // ---------- codec ----------

  /** The recipe as one URL path segment, for example
    * `spell-read-match-secret.short.caps`, with `.mix` and `.ans` when on. */
  def encodeConfig(c: SheetConfig): String =
    def flag(on: Boolean, t: String) = if on then s".$t" else ""
    s"${SheetBuilder.encodeSet(PageType.values, c.types)}.${c.length.toString.toLowerCase}" +
      flag(c.caps, "caps") + flag(c.mix, "mix") + flag(c.answers, "ans")

  /** The recipe from a URL path segment. The order of tokens does not
    * matter. An empty segment gives the first preset. Otherwise a missing
    * or bad token keeps the value of the first preset, and flags are off
    * when missing. The result is clamped. */
  def decodeConfig(token: String): SheetConfig =
    val first = sheetPresets.head.config
    if token.isEmpty then first
    else
      val start = first.copy(caps = false, mix = false, answers = false)
      token.split('.').foldLeft(start) { (c, t) =>
        t match
          case "caps" => c.copy(caps = true)
          case "mix"  => c.copy(mix = true)
          case "ans"  => c.copy(answers = true)
          case _ =>
            SheetBuilder.named(WordLength.values, t).map(l => c.copy(length = l))
              .orElse(SheetBuilder.namedSet(PageType.values, t).map(v => c.copy(types = v)))
              .getOrElse(c)
      }.clamped

  // ---------- pages ----------

  export SheetBuilder.{AnswerEntry, SheetPage}

  /** Four solved pages, small, on one answer page. */
  val AnswersPerPage = 4

  /** Items in a third of a page; a full page and the crossword have their
    * own counts. */
  private val Third: Map[PageType, Int] = Map(Spell -> 4, Missing -> 4, Read -> 4, Match -> 3, Secret -> 2)
  private val Full: Map[PageType, Int] = Map(Spell -> 10, Missing -> 12, Read -> 11, Match -> 7, Secret -> 5, Cross -> 8)
  private val CrossPart = 5
  /** The biggest crossword grid (columns, rows) on a full page and in two
    * thirds of a page. */
  private val FullGrid = (12, 15)
  private val PartGrid = (10, 10)

  /** The sections of each page: (type, thirds), the thirds of a page sum
    * to 3. Not mixed: one type per page, in shuffled rounds. Mixed: the
    * thirds go to the types in shuffled rounds; the crossword needs two
    * thirds, so when one third is left it starts the next page; a type
    * that comes twice on a page gets two thirds. */
  def layout(c: SheetConfig, n: Int, rng: Random): Vector[Vector[(PageType, Int)]] =
    val chosen = PageType.values.toVector.filter(c.types)
    if !c.mix then SheetBuilder.rounds(chosen, n, rng).map(t => Vector((t, 3)))
    else
      val stream = SheetBuilder.rounds(chosen, n * 3 + chosen.size, rng).iterator
      var waiting = Option.empty[PageType]
      Vector.fill(n) {
        var page = Vector.empty[(PageType, Int)]
        def free = 3 - page.map(_._2).sum
        while free > 0 do
          val t = waiting match
            case Some(w) if free >= 2 => waiting = None; w
            case _                    => stream.next()
          val need = if t == Cross then 2 else 1
          if need > free then waiting = Some(t)
          else
            val at = page.indexWhere(_._1 == t)
            page = if at < 0 then page :+ (t, need) else page.updated(at, (t, page(at)._2 + need))
        page
      }

  /** One section of `thirds` thirds of a page. */
  private def part(t: PageType, thirds: Int, c: SheetConfig, p: WordPicker): Part =
    val n = if thirds == 3 then Full(t) else if t == Cross then CrossPart else Third(t) * thirds
    val (len, caps) = (c.length, c.caps)
    t match
      case Spell   => Part.SpellP(spells(n, len, caps, p))
      case Missing => Part.MissingP(missings(n, len, caps, p))
      case Read    => Part.ReadP(reads(n, len, caps, p))
      case Match   => Part.MatchP(matchUp(n, len, caps, p))
      case Secret  => Part.SecretP(secrets(n, len, caps, p))
      case Cross   => Part.CrossP(crossword(n, len, p, if thirds == 3 then FullGrid else PartGrid))

  /** `n` puzzle pages, then the answer pages when answers are on (see
    * [[SheetBuilder.withAnswers]]). The layout is made for
    * [[SheetBuilder.MaxPages]] pages, so pages do not change when pages
    * are added. All parts of a page share one word picker, so a page does
    * not repeat words. */
  def sheetPages(c: SheetConfig, n: Int, seed: Long, lang: Lang): IndexedSeq[SheetPage[WordPage]] =
    val plan = layout(c, math.max(n, SheetBuilder.MaxPages), new Random(seed))
    SheetBuilder.withAnswers(n, 1, AnswersPerPage, c.answers, seed) { (k, rng) =>
      val p = new WordPicker(lang, rng)
      Vector(WordPage(plan(k).map((t, thirds) => part(t, thirds, c, p))))
    }

  // ---------- sheet builder ----------

  lazy val sheetSpec: SheetBuilder.Spec[SheetConfig, SheetPage[WordPage]] = SheetBuilder.Spec(
    testIdPrefix = "wb",
    presets = sheetPresets,
    encode = encodeConfig,
    decode = decodeConfig,
    title = _ => _.wordBuilder.printTitle,
    pagesOf = sheetPages,
    body = sheetBody,
    form = sheetForm,
    newLabel = form(_.newSheet),
    // Answers are not a level: a preset keeps them on or off, so
    // Answers on does not make the level "Custom".
    applyPreset = (cur, preset) => preset.copy(answers = cur.answers)
  )

  /** The settings token of a preset (the first preset for an unknown id),
    * for workbook rows. */
  def presetToken(presetId: String): String = SheetBuilder.presetToken(sheetSpec, presetId)

  /** The workbook row label: the preset name, otherwise the word length
    * and the page types (for example "Words: Short · Spell it, Match"). */
  def tokenSummary(token: String): Strings => String =
    val c = decodeConfig(token)
    SheetBuilder.presetName(sheetSpec, c).getOrElse { str =>
      val f = str.wordBuilder.form
      val names = PageType.values.filter(c.types).map(t => pageText(t)(f).name).mkString(", ")
      s"${f.words}: ${lengthName(c.length)(f)} · $names"
    }

  /** A label of the sheet form. */
  private def form(f: Strings.WordForm => String): Strings => String = str => f(str.wordBuilder.form)

  private def pageText(t: PageType)(f: Strings.WordForm): Strings.WordPageText = t match
    case Spell   => f.spell
    case Missing => f.missing
    case Read    => f.read
    case Match   => f.matchUp
    case Secret  => f.secret
    case Cross   => f.cross

  private def lengthName(l: WordLength)(f: Strings.WordForm): String = l match
    case WordLength.Short  => f.short
    case WordLength.Medium => f.medium
    case WordLength.Long   => f.long

  // ---------- bodies ----------

  private def pic(emoji: String): HtmlElement = span(cls := "wbs-pic", emoji)

  /** A box to write one letter in; it shows the letter when given or solved. */
  private def box(letter: Char, show: Boolean, isGiven: Boolean = false): HtmlElement =
    span(cls := "wbs-box", cls("is-given") := isGiven, if show then letter.toString else "")

  private def spellBody(xs: Vector[WordPuzzles.Spell], solved: Boolean): HtmlElement =
    div(cls := "wbs-grid", xs.map { x =>
      div(cls := "wbs-spell",
        div(cls := "wbs-spell__top", pic(x.entry.emoji), div(cls := "wbs-tiles", x.letters.map(c => span(cls := "wbs-tile", c.toString)))),
        div(cls := "wbs-boxes", x.word.map(c => box(c, solved))))
    })

  private def missingBody(xs: Vector[WordPuzzles.Missing], solved: Boolean): HtmlElement =
    div(cls := "wbs-grid", xs.map { x =>
      div(cls := "wbs-missing",
        pic(x.entry.emoji),
        div(cls := "wbs-missing__word",
          div(cls := "wbs-boxes", x.word.zipWithIndex.map { (c, i) =>
            val hidden = x.hidden(i)
            box(c, !hidden || solved, isGiven = !hidden)
          }),
          span(cls := "wbs-hint", x.hint.mkString(" · "))))
    })

  private def readBody(xs: Vector[WordPuzzles.Read], solved: Boolean): HtmlElement =
    div(cls := "wbs-reads", xs.map { x =>
      div(cls := "wbs-read",
        span(cls := "wbs-word", x.word),
        div(cls := "wbs-choices", x.pictures.zipWithIndex.map { (e, i) =>
          pic(e).amend(cls := "wbs-choice", cls("is-circled") := solved && i == x.answer)
        }))
    })

  /** Words, a middle column for the lines (drawn when solved), pictures. */
  private def matchBody(m: MatchUp, solved: Boolean): HtmlElement =
    val n = m.words.size
    div(
      cls := "wbs-match",
      styleAttr := s"grid-template-rows: repeat($n, 1fr);",
      m.words.zipWithIndex.map((w, i) =>
        div(cls := "wbs-match-word", styleAttr := s"grid-row: ${i + 1};", span(w), span(cls := "wbs-dot"))),
      div(
        cls := "wbs-match-mid",
        styleAttr := s"grid-row: 1 / ${n + 1};",
        when(solved)(svg.svg(
          svg.viewBox := s"0 0 100 ${n * 10}", svg.preserveAspectRatio := "none",
          m.pictureOf.zipWithIndex.map((j, i) =>
            svg.line(svg.x1 := "0", svg.y1 := s"${i * 10 + 5}", svg.x2 := "100", svg.y2 := s"${j * 10 + 5}",
              svg.stroke := "#555", svg.strokeWidth := "1.6"))
        ))
      ),
      m.pictures.zipWithIndex.map((e, i) =>
        div(cls := "wbs-match-pic", styleAttr := s"grid-row: ${i + 1};", span(cls := "wbs-dot"), pic(e)))
    )

  private def secretBody(xs: Vector[WordPuzzles.Secret], solved: Boolean): HtmlElement =
    div(cls := "wbs-secrets", xs.map { x =>
      div(cls := "wbs-secret",
        x.clues.zip(x.word).map((e, c) => div(cls := "wbs-secret__cell", pic(e.emoji), box(c, solved))),
        span(cls := "wbs-secret__eq", "="),
        div(cls := "wbs-draw", if solved then x.word else span(child.text <-- s(form(_.draw)))))
    })

  /** The grid (always capitals) beside the numbered picture clues. The cell
    * size shrinks for a big grid, so the grid fits its part of the page. */
  private def crossBody(c: Crossword, fullPage: Boolean, solved: Boolean): HtmlElement =
    val cells = c.cells
    val numbers = c.words.map(w => (w.x, w.y) -> w.number).toMap
    val maxHeight = if fullPage then 200.0 else 135.0
    val size = math.min(13.0, math.min(145.0 / c.width, maxHeight / c.height))
    div(
      cls := "wbs-cross",
      div(
        cls := "wbs-cross__grid",
        styleAttr := f"grid-template-columns: repeat(${c.width}, ${size}%.2fmm); grid-auto-rows: ${size}%.2fmm; font-size: ${size * 0.55}%.2fmm;",
        for y <- 0 until c.height; x <- 0 until c.width yield
          cells.get((x, y)) match
            case Some(ch) =>
              div(cls := "wbs-cell is-on",
                numbers.get((x, y)).map(n => span(cls := "wbs-cell__n", n.toString)),
                if solved then ch.toString else "")
            case None => div(cls := "wbs-cell")
      ),
      div(cls := "wbs-cross__clues", c.words.map(w =>
        div(cls := "wbs-cross-clue", b(s"${w.number} ${if w.across then "→" else "↓"}"), pic(w.entry.emoji))))
    )

  private def partBody(part: Part, fullPage: Boolean, solved: Boolean): HtmlElement =
    val t = part.pageType
    div(
      cls := s"wbs-part wbs-part--${t.toString.toLowerCase}",
      div(cls := "wbs-part__head",
        h3(cls := "wbs-part__name", child.text <-- s(form(f => pageText(t)(f).name))),
        p(cls := "wbs-part__how", child.text <-- s(form(f => pageText(t)(f).how)))),
      part match
        case Part.SpellP(xs)   => spellBody(xs, solved)
        case Part.MissingP(xs) => missingBody(xs, solved)
        case Part.ReadP(xs)    => readBody(xs, solved)
        case Part.MatchP(m)    => matchBody(m, solved)
        case Part.SecretP(xs)  => secretBody(xs, solved)
        case Part.CrossP(c)    => crossBody(c, fullPage, solved)
    )

  /** One puzzle page. `solved` shows the answers (for the answer pages). */
  def body(c: SheetConfig, page: WordPage, solved: Boolean): HtmlElement =
    div(
      cls := "wbs-page",
      cls("wbs-page--long") := c.length == WordLength.Long,
      cls("wbs-page--mixed") := page.parts.size > 1,
      page.parts.map(partBody(_, page.parts.size == 1, solved))
    )

  /** Answers in a row on an answer page. */
  private val AnswerColumns = 2

  def sheetBody(c: SheetConfig, page: SheetPage[WordPage]): HtmlElement =
    page match
      case SheetPage.Puzzles(ps) => div(ps.map(body(c, _, solved = false)))
      case SheetPage.Answers(entries) =>
        SheetBuilder.answersBody(entries, AnswerColumns) { p =>
          div(cls := "sb-answer-page", div(cls := "sb-answer-page__inner", body(c, p, solved = true)))
        }

  /** The form rows: page types, word length, capitals, mix, answers. */
  private def sheetForm(config: Var[SheetConfig]): HtmlElement =
    val c = config.signal
    SheetBuilder.form(
      SheetBuilder.formRow(form(_.types), div(
        cls := "sb-chips",
        PageType.values.toList.map { t =>
          SheetBuilder.chip(s"wb-type-${t.toString.toLowerCase}", c.map(_.types(t)),
            s(form(f => pageText(t)(f).name)), () => config.update(_.withType(t)))
        }
      )),
      SheetBuilder.formRow(form(_.words), SheetBuilder.pills(
        "wb-length", c.map(_.length),
        WordLength.values.toList.map(l => (l, l.toString.toLowerCase, s(form(lengthName(l))))),
        l => config.update(_.copy(length = l)))),
      SheetBuilder.flag(config, "wb-caps", form(_.caps), _.caps, k => k.copy(caps = !k.caps)),
      SheetBuilder.flag(config, "wb-mix", form(_.mix), _.mix, k => k.copy(mix = !k.mix).clamped, _.types.size > 1),
      SheetBuilder.flag(config, "wb-answers", _.printable.answers, _.answers, k => k.copy(answers = !k.answers))
    )
