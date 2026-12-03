package tandu.activities

import com.raquo.laminar.api.L.*
import tandu.i18n.{Lang, Strings}
import tandu.ui.SheetBuilder
import tandu.ui.Components.s

import scala.scalajs.js
import scala.util.Random

import DotGeometry.{Board, DotRecipe}

/** The printed Dot-to-Dot sheet: one, two or four puzzles on a page. The
  * recipe sets the dot level (the most dots of a puzzle), the label
  * sequence, the puzzles per page and a small hint picture. */
object DotToDotSheet:

  /** The dot level: the most and the fewest dots of a puzzle, and the IoU
    * that the outline must reach (a rougher outline is good enough with
    * few dots, but it must still show the picture). The fewest dots of a
    * level are above the fewest of the level below, so that a harder level
    * has more dots. */
  enum Level(val most: Int, val fewest: Int, val iou: Double):
    case D15 extends Level(15, 10, 0.88)
    case D30 extends Level(30, 16, 0.91)
    case D45 extends Level(45, 22, 0.94)

  /** The label sequence: 1, 2, 3; count by 2, 5 or 10; the letters. */
  enum Labels:
    case N1, By2, By5, By10, Abc

  /** The puzzles on one page and the board size that they get. */
  enum PerPage(val n: Int, val board: Board):
    case X1 extends PerPage(1, Board.One)
    case X2 extends PerPage(2, Board.Two)
    case X4 extends PerPage(4, Board.Four)

  final case class SheetConfig(level: Level, labels: Labels, perPage: PerPage, hint: Boolean)

  // ---------- presets ----------

  val sheetPresets: List[SheetBuilder.Preset[SheetConfig]] = List(
    SheetBuilder.Preset("easy", form(_.presetEasy), SheetConfig(Level.D15, Labels.N1, PerPage.X1, hint = true)),
    SheetBuilder.Preset("medium", form(_.presetMedium), SheetConfig(Level.D30, Labels.N1, PerPage.X2, hint = true)),
    SheetBuilder.Preset("hard", form(_.presetHard), SheetConfig(Level.D45, Labels.N1, PerPage.X2, hint = false))
  )

  /** The recipe of a workbook row without settings (a row saved before
    * the sheet had a form): the sheet of that time, two puzzles of up to
    * 45 dots, which is the Hard preset. */
  val legacyConfig: SheetConfig = sheetPresets.find(_.presetId == "hard").get.config

  // ---------- codec ----------

  /** The recipe as one URL path segment, for example `d30.by5.x4.hint`:
    * level, labels, puzzles per page, then `hint` when on. */
  def encodeConfig(c: SheetConfig): String =
    List(c.level, c.labels, c.perPage).map(_.toString.toLowerCase).mkString(".") + (if c.hint then ".hint" else "")

  /** The recipe from a URL path segment. The order of tokens does not
    * matter. An empty segment gives the first preset. Otherwise a bad or
    * missing part keeps the value of the first preset, and the hint is off
    * when missing. */
  def decodeConfig(token: String): SheetConfig =
    val first = sheetPresets.head.config
    if token.isEmpty then first
    else
      token.split('.').foldLeft(first.copy(hint = false)) { (c, t) =>
        if t == "hint" then c.copy(hint = true)
        else
          SheetBuilder.named(Level.values, t).map(l => c.copy(level = l))
            .orElse(SheetBuilder.named(Labels.values, t).map(k => c.copy(labels = k)))
            .orElse(SheetBuilder.named(PerPage.values, t).map(p => c.copy(perPage = p)))
            .getOrElse(c)
      }

  // ---------- labels and recipe ----------

  /** The first `n` labels of a sequence. Letters: the capitals of the
    * language, in the order of its alphabet (at most its length). */
  def labelTexts(labels: Labels, lang: Lang, n: Int): Vector[String] =
    def by(k: Int) = Vector.tabulate(n)(i => (k * (i + 1)).toString)
    labels match
      case Labels.N1   => by(1)
      case Labels.By2  => by(2)
      case Labels.By5  => by(5)
      case Labels.By10 => by(10)
      case Labels.Abc  => LetterTracingSheet.alphabet(lang).take(n).map(_.toString).toVector

  /** The limits of a puzzle: those of the level; with letters, the most
    * dots is also at most the length of the alphabet. */
  def recipe(c: SheetConfig, lang: Lang): DotRecipe =
    val most = c.labels match
      case Labels.Abc => math.min(c.level.most, LetterTracingSheet.alphabet(lang).length)
      case _          => c.level.most
    DotRecipe(c.level.fewest, most, c.level.iou)

  // ---------- deck ----------

  /** `pages` pages of `perPage` items, made from the pictures of `pool`
    * dealt as a shuffled deck: each round deals every picture once, in a
    * new order. `make` turns a picture into an item, or gives None for a
    * picture that cannot make one (that picture is skipped). A page never
    * gets a picture two times; a picture that is already on the page waits
    * for the next page. When no picture can fill a place, `fallback` fills
    * it. All pages come from `rng` in order, thus page k does not change
    * when pages are added after it. */
  def deal[A, B](pool: Vector[A], perPage: Int, pages: Int, rng: Random, make: A => Option[B], fallback: () => B): Vector[Vector[B]] =
    dealPages(pool, perPage, rng, make, fallback).take(pages).toVector

  /** The pages of [[deal]], made one by one when they are read. */
  def dealPages[A, B](pool: Vector[A], perPage: Int, rng: Random, make: A => Option[B], fallback: () => B): Iterator[Vector[B]] =
    var deck = Vector.empty[A]
    // Pictures that cannot make an item; they never come back.
    val failed = scala.collection.mutable.Set.empty[A]
    // The pictures that can still come: none left means only fallbacks.
    def usable = pool.exists(a => !failed(a))
    Iterator.continually {
      val page = scala.collection.mutable.ArrayBuffer.empty[(Option[A], B)]
      while page.size < perPage do
        // A new round when the deck is empty or has only pictures that are
        // on this page.
        if deck.forall(a => failed(a) || page.exists(_._1.contains(a))) then
          val rest = deck.filter(a => !failed(a))
          deck = rest ++ rng.shuffle(pool.filterNot(rest.contains))
        deck.indexWhere(a => !failed(a) && !page.exists(_._1.contains(a))) match
          case -1 => page += ((None, fallback()))
          case i =>
            val a = deck(i)
            deck = deck.patch(i, Nil, 1)
            make(a) match
              case Some(b) => page += ((Some(a), b))
              case None    => failed += a
        if !usable then while page.size < perPage do page += ((None, fallback()))
      page.map(_._2).toVector
    }

  // ---------- pages ----------

  /** One printed page: its puzzles, in reading order. */
  final case class DotPage(puzzles: Vector[DotToDot.Puzzle])

  /** `n` pages from one seed. The pictures come from one deck in page
    * order; a page is made when it is read (the preview reads one page). */
  def sheetPages(c: SheetConfig, n: Int, seed: Long, lang: Lang): IndexedSeq[DotPage] =
    val rc = recipe(c, lang)
    val labels = labelTexts(c.labels, lang, rc.maxDots)
    val board = c.perPage.board
    val pages = LazyList.from(dealPages(DotToDot.pool, c.perPage.n, new Random(seed),
      e => DotToDot.sheetPuzzle(e, rc, board, labels).toOption,
      () => DotToDot.starPuzzle(board, labels)))
    warmUp(n, i => { val _ = pages(i) })
    SheetBuilder.lazyPages(n)(i => DotPage(pages(i)))

  /** The number of the newest sheet: a newer sheet stops the warm-up of an
    * older one. */
  private var sheetCount = 0

  /** Make pages 2 … n in the background, one page for each pause of the
    * browser, after the preview had time to show page 1. Print then finds
    * them made and does not stop the page for seconds. */
  private def warmUp(n: Int, make: Int => Unit): Unit =
    sheetCount += 1
    val mine = sheetCount
    def step(i: Int): Unit =
      if i < n && mine == sheetCount then
        make(i)
        val _ = js.timers.setTimeout(0)(step(i + 1))
    if n > 1 then
      val _ = js.timers.setTimeout(WarmUpDelayMs)(step(1))

  private val WarmUpDelayMs = 300.0

  // ---------- body ----------

  private def num(d: Double): String = f"$d%.2f"

  /** Part of the dot square width that the hint picture takes. */
  private val HintPart = 0.17

  /** A dashed arrow from the last dot to dot 1. On paper, nothing closes the
    * shape. The arrow shows the child that the picture is complete only
    * after one more line, from the last label back to the start. The arrow
    * stops at the start ring. */
  private def closingHint(p: DotToDot.Puzzle, board: Board): SvgElement =
    val last = p.dots.last
    val first = p.dots.head
    val len = math.hypot(first.x - last.x, first.y - last.y)
    if p.dots.size < 3 || len < 1e-6 then svg.g()
    else
      val ux = (first.x - last.x) / len
      val uy = (first.y - last.y) / len
      val head = 1.4 / board.mm // the length of the arrowhead: 1.4 mm
      val tipD = (len - board.ringR - 0.2 / board.mm).max(head)
      val tailD = board.dotR + 0.6 / board.mm
      def at(d: Double, side: Double = 0): String =
        s"${num(last.x + ux * d - uy * side)},${num(last.y + uy * d + ux * side)}"
      svg.g(
        svg.cls := "dts-close",
        if tipD - head > tailD + 0.5 / board.mm then
          svg.polyline(svg.cls := "dts-close__line", svg.strokeWidth := num(0.3 / board.mm),
            svg.strokeDashArray := s"${num(0.9 / board.mm)} ${num(0.7 / board.mm)}",
            svg.points := s"${at(tailD)} ${at(tipD - head)}")
        else emptyNode,
        svg.polygon(svg.cls := "dts-close__head",
          svg.points := s"${at(tipD)} ${at(tipD - head, 0.5 * head)} ${at(tipD - head, -0.5 * head)}")
      )

  /** A new id for a clip path: each board in the document needs its own
    * (the preview and the print copies show the same puzzle). */
  private var clipCount = 0
  private def nextClipId(): String =
    clipCount += 1
    s"dts-clip-$clipCount"

  /** One board: the dot square (detail lines, arrow, dots and labels) and,
    * with `hint`, the small picture in the corner of the free strip. With
    * `clip`, the detail lines show only inside the dot outline: a rough
    * outline (few dots) does not cover all parts of the picture, and
    * detail lines outside it would draw a picture that the dots do not. */
  private def boardView(p: DotToDot.Puzzle, board: Board, hint: Boolean, clip: Boolean): HtmlElement =
    val v = DotGeometry.View.toInt
    val clipId = if clip then nextClipId() else ""
    div(
      cls := "dts-board",
      dataAttr("emoji") := p.emoji,
      svg.svg(
        svg.cls := "dts-svg",
        svg.viewBox := s"0 0 $v $v",
        svg.style := s"width: ${board.squareMm}mm; height: ${board.squareMm}mm;",
        if clip then
          svg.defs(svg.clipPathTag(svg.idAttr := clipId,
            svg.polygon(svg.points := p.dots.map(d => s"${num(d.x)},${num(d.y)}").mkString(" "))))
        else emptyNode,
        if p.detailUrl.nonEmpty then
          svg.image(svg.cls := "dots-detail", svg.x := num(p.imgX), svg.y := num(p.imgY),
            svg.width := num(p.imgSize), svg.height := num(p.imgSize), svg.href := p.detailUrl,
            if clip then svg.clipPathAttr := s"url(#$clipId)" else emptyMod)
        else emptyNode,
        closingHint(p, board),
        p.dots.zipWithIndex.map { (d, i) =>
          svg.g(
            svg.cls := "dts-dot",
            // A ring around dot 1 so the start is findable on paper.
            if i == 0 then
              svg.circle(svg.cls := "dts-start", svg.cx := num(d.x), svg.cy := num(d.y), svg.r := num(board.ringR),
                svg.strokeWidth := num(0.35 / board.mm))
            else emptyNode,
            svg.circle(svg.cls := "dts-mark", svg.cx := num(d.x), svg.cy := num(d.y), svg.r := num(board.dotR)),
            svg.text(
              svg.cls := "dts-num",
              svg.x := num(d.lx), svg.y := num(d.ly),
              svg.fontSize := num(board.font),
              svg.textAnchor := "middle",
              svg.dominantBaseline := "central",
              d.text
            )
          )
        }
      ),
      if hint then div(cls := "dts-hint", styleAttr := s"font-size: ${num(board.squareMm * HintPart)}mm;", p.emoji)
      else emptyNode
    )

  /** One page: one board, two boards in a column, or four in a 2 × 2 grid. */
  def body(c: SheetConfig, page: DotPage): HtmlElement =
    div(
      cls := s"dts-page dts-page--${c.perPage.toString.toLowerCase}",
      cls("dts-page--hint") := c.hint,
      page.puzzles.map(boardView(_, c.perPage.board, c.hint, clip = c.level == Level.D15))
    )

  // ---------- form ----------

  private def sheetForm(config: Var[SheetConfig]): HtmlElement =
    val c = config.signal
    SheetBuilder.form(
      SheetBuilder.formRow(form(_.dots), SheetBuilder.pills(
        "dtd-level", c.map(_.level),
        Level.values.toList.map(l => (l, l.toString.toLowerCase, s(form(levelName(l))))),
        l => config.update(_.copy(level = l)))),
      SheetBuilder.formRow(form(_.labels), SheetBuilder.pills(
        "dtd-labels", c.map(_.labels),
        Labels.values.toList.map(k => (k, k.toString.toLowerCase, Val(labelsName(k)))),
        k => config.update(_.copy(labels = k)))),
      SheetBuilder.formRow(form(_.perPage), SheetBuilder.pills(
        "dtd-per", c.map(_.perPage),
        PerPage.values.toList.map(p => (p, p.toString.toLowerCase, Val(p.n.toString))),
        p => config.update(_.copy(perPage = p)))),
      SheetBuilder.flag(config, "dtd-hint", form(_.hint), _.hint, k => k.copy(hint = !k.hint))
    )

  // ---------- sheet builder ----------

  lazy val sheetSpec: SheetBuilder.Spec[SheetConfig, DotPage] = SheetBuilder.Spec(
    testIdPrefix = "dtd",
    presets = sheetPresets,
    encode = encodeConfig,
    decode = decodeConfig,
    title = c => str =>
      // A sheet of numbers names its first number ("from 5 to the end").
      if c.labels == Labels.Abc then str.offline.dotToDot.printTitleLetters
      else str.offline.dotToDot.printTitle.replace("{}", labelTexts(c.labels, Lang.En, 1).head),
    pagesOf = sheetPages,
    body = body,
    form = sheetForm,
    newLabel = form(_.newSheet)
  )

  // ---------- summary ----------

  /** The settings token of a preset (the first preset for an unknown id),
    * for workbook rows. */
  def presetToken(presetId: String): String = SheetBuilder.presetToken(sheetSpec, presetId)

  /** The workbook row label: the preset name, otherwise the level and the
    * labels, for example "Up to 30 · 2, 4, 6". */
  def tokenSummary(token: String): Strings => String =
    val c = decodeConfig(token)
    SheetBuilder.presetName(sheetSpec, c).getOrElse(str => s"${levelName(c.level)(str.dotToDot.form)} · ${labelsName(c.labels)}")

  /** A label of the sheet form. */
  private def form(f: Strings.DotForm => String): Strings => String = str => f(str.dotToDot.form)

  private def levelName(l: Level)(f: Strings.DotForm): String = l match
    case Level.D15 => f.upTo15
    case Level.D30 => f.upTo30
    case Level.D45 => f.upTo45

  /** The name of a label sequence: its first three labels. */
  private def labelsName(k: Labels): String = k match
    case Labels.Abc => "A, B, C"
    case _          => labelTexts(k, Lang.En, 3).mkString(", ")
