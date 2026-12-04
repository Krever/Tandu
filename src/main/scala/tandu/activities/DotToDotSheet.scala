package tandu.activities

import com.raquo.laminar.api.L.*
import tandu.i18n.Strings
import tandu.ui.SheetBuilder
import tandu.ui.Components.s

import scala.scalajs.js
import scala.util.Random

import DotGeometry.{Board, DotRecipe}

/** The printed Dot-to-Dot sheet: one, two or four puzzles on a page, or
  * one scene of several pictures. The recipe sets the dot level (the most
  * dots of a puzzle) and the layout (puzzles per page, or Scene). The
  * labels are always the numbers from 1. */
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

  /** The layout: the puzzles on one page and the board size that they get,
    * or a themed scene of 3 to 5 pictures on one board. */
  enum PerPage(val n: Int, val board: Board):
    case X1 extends PerPage(1, Board.One)
    case X2 extends PerPage(2, Board.Two)
    case X4 extends PerPage(4, Board.Four)
    /** One scene a page. The dot level sets the dots of each picture (see
      * [[DotScene.sceneRecipe]]). */
    case Scene extends PerPage(1, Board.Scene)

  /** The recipe: the dot level and the layout. Every level works with
    * every layout. */
  final case class SheetConfig(level: Level, perPage: PerPage)

  // ---------- presets ----------

  val sheetPresets: List[SheetBuilder.Preset[SheetConfig]] = List(
    SheetBuilder.Preset("easy", form(_.presetEasy), SheetConfig(Level.D15, PerPage.X1)),
    SheetBuilder.Preset("medium", form(_.presetMedium), SheetConfig(Level.D30, PerPage.X2)),
    SheetBuilder.Preset("hard", form(_.presetHard), SheetConfig(Level.D45, PerPage.Scene))
  )

  /** The recipe of a workbook row without settings (a row saved before
    * the sheet had a form): the sheet of that time, two puzzles of up to
    * 45 dots. */
  val legacyConfig: SheetConfig = SheetConfig(Level.D45, PerPage.X2)

  // ---------- codec ----------

  /** The recipe as one URL path segment, for example `d30.x4` or
    * `d15.scene`: level, then layout. */
  def encodeConfig(c: SheetConfig): String = s"${c.level.toString.toLowerCase}.${c.perPage.toString.toLowerCase}"

  /** The recipe from a URL path segment. The order of tokens does not
    * matter. An empty segment gives the first preset; a bad or missing part
    * keeps the value of the first preset. The tokens of label kinds and of
    * the hint picture of older sheets (`n1`, `by2`, `abc`, `hint`, …) are
    * ignored: the labels are numbers and there is no hint.
    *
    * `scene` wins over a count per page. In older tokens Scene was a dot
    * level (`scene.x1`): with no level token, a scene gets the Hard dots
    * (up to 45), as those scenes had. */
  def decodeConfig(token: String): SheetConfig =
    val tokens = token.split('.').toVector
    val c = tokens.foldLeft(sheetPresets.head.config) { (c, t) =>
      SheetBuilder.named(Level.values, t).map(l => c.copy(level = l))
        .orElse(SheetBuilder.named(PerPage.values, t).map(p => c.copy(perPage = p)))
        .getOrElse(c)
    }
    if !tokens.exists(t => SheetBuilder.named(PerPage.values, t).contains(PerPage.Scene)) then c
    else if tokens.exists(t => SheetBuilder.named(Level.values, t).isDefined) then c.copy(perPage = PerPage.Scene)
    else SheetConfig(Level.D45, PerPage.Scene)

  // ---------- labels and recipe ----------

  /** The labels of `n` dots: 1, 2, 3, … */
  def numbers(n: Int): Vector[String] = Vector.tabulate(n)(i => (i + 1).toString)

  /** The limits of a puzzle of the dot level (on Scene: of the large
    * picture). */
  def recipe(c: SheetConfig): DotRecipe = DotRecipe(c.level.fewest, c.level.most, c.level.iou)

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

  /** One printed page: its puzzles in reading order, or a scene. */
  final case class DotPage(puzzles: Vector[DotToDot.Puzzle], scene: Option[DotToDot.Scene] = None)

  /** `n` pages from one seed; a page is made when it is read (the preview
    * reads one page). The pictures come from one deck in page order; on
    * the Scene layout, the themes come as a deck (each theme once before one comes
    * back) and each theme keeps its own deck of pictures, so pages of one
    * theme show other pictures. */
  def sheetPages(c: SheetConfig, n: Int, seed: Long): IndexedSeq[DotPage] =
    val pages: LazyList[DotPage] =
      if c.perPage == PerPage.Scene then LazyList.from(scenePages(recipe(c), seed))
      else
        val rc = recipe(c)
        val labels = numbers(rc.maxDots)
        val board = c.perPage.board
        LazyList.from(dealPages(DotToDot.pool, c.perPage.n, new Random(seed),
          e => DotToDot.sheetPuzzle(e, rc, board, labels).toOption,
          () => DotToDot.starPuzzle(board, labels))).map(DotPage(_))
    warmUp(n, i => { val _ = pages(i) })
    SheetBuilder.lazyPages(n)(i => pages(i))

  /** The scene pages of a seed, in order. Separate random generators for
    * the theme order, the picture decks and each page keep page k the same
    * when pages are added. When a theme gives no scene, the next theme is
    * tried; with no scene at all (no picture font), a star puzzle fills the
    * page. */
  private def scenePages(level: DotRecipe, seed: Long): Iterator[DotPage] =
    val themes = DotThemes.themes
    // A fixed length, so that the order does not depend on the page count.
    val themeOrder = SheetBuilder.rounds(themes, 4 * themes.size, new Random(seed))
    val decks = themes.map { t =>
      val rng = new Random(seed ^ t.id.hashCode.toLong)
      t.id -> Iterator.continually(rng.shuffle(t.pictures)).flatten
    }.toMap
    Iterator.from(0).map { k =>
      val rng = new Random(seed + 1_000_003L * (k + 1))
      (0 until themes.size).iterator
        .flatMap { j =>
          val theme = themeOrder((k + j) % themeOrder.size)
          DotToDot.makeScene(theme, level, () => decks(theme.id).next(), rng)
        }
        .nextOption()
        .fold(DotPage(Vector(DotToDot.starPuzzle(Board.One, numbers(10)))))(sc => DotPage(Vector.empty, Some(sc)))
    }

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

  /** A dashed arrow from the last dot to dot 1. On paper, nothing closes the
    * shape. The arrow shows the child that the picture is complete only
    * after one more line, from the last label back to the start. The arrow
    * stops at the start ring. */
  private def closingHint(dots: Vector[DotGeometry.Dot], board: Board): SvgElement =
    val last = dots.last
    val first = dots.head
    val len = math.hypot(first.x - last.x, first.y - last.y)
    if dots.size < 3 || len < 1e-6 then svg.g()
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

  /** The dots, the start ring and the labels of one picture. `marker`:
    * the dot shape of a scene picture; None draws circles. */
  private def dotsLayer(dots: Vector[DotGeometry.Dot], board: Board, marker: Option[DotScene.Marker]): Seq[SvgElement] =
    dots.zipWithIndex.map { (d, i) =>
      svg.g(
        svg.cls := "dts-dot",
        // A ring around dot 1 so the start is findable on paper.
        if i == 0 then
          svg.circle(svg.cls := "dts-start", svg.cx := num(d.x), svg.cy := num(d.y), svg.r := num(board.ringR),
            svg.strokeWidth := num(0.35 / board.mm))
        else emptyNode,
        marker match
          case None => svg.circle(svg.cls := "dts-mark", svg.cx := num(d.x), svg.cy := num(d.y), svg.r := num(board.dotR))
          case Some(m) => svg.path(svg.cls := s"dts-mark dts-mark--${m.toString.toLowerCase}", svg.d := DotScene.markerPath(m, d.x, d.y, board.dotR)),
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

  /** The colours of the pictures of a scene in colour print: dark colours
    * that are easy to tell apart. Black-and-white print draws all in black. */
  val SceneColors: Vector[String] = Vector("#1f4e9c", "#b3261e", "#1b6e3a", "#6a3d9a", "#8a5200")

  /** A scene board: the pictures (detail lines inside each outline, arrow,
    * markers and labels in the colour of the picture), then the legend:
    * the theme name and, for each picture, its marker and first label. */
  def sceneView(scene: DotToDot.Scene): HtmlElement =
    val board = Board.Scene
    val area = DotScene.SceneArea
    div(
      cls := "dts-scene",
      dataAttr("theme") := scene.theme.id,
      svg.svg(
        svg.cls := "dts-svg dts-scene__board",
        svg.viewBox := s"0 0 ${num(area.w)} ${num(area.h)}",
        svg.style := s"width: ${num(area.w)}mm; height: ${num(area.h)}mm;",
        scene.pics.zipWithIndex.map { (p, i) =>
          val clipId = nextClipId()
          svg.g(
            svg.cls := "dts-pic",
            svg.style := s"--pc: ${SceneColors(i % SceneColors.size)};",
            svg.svgAttr("data-emoji", com.raquo.laminar.codecs.StringAsIsCodec, None) := p.emoji,
            svg.defs(svg.clipPathTag(svg.idAttr := clipId,
              svg.polygon(svg.points := p.dots.map(d => s"${num(d.x)},${num(d.y)}").mkString(" ")))),
            if p.detailUrl.nonEmpty then
              svg.image(svg.cls := "dots-detail", svg.x := num(p.imgX), svg.y := num(p.imgY),
                svg.width := num(p.imgSize), svg.height := num(p.imgSize), svg.href := p.detailUrl,
                svg.clipPathAttr := s"url(#$clipId)")
            else emptyNode,
            closingHint(p.dots, board),
            dotsLayer(p.dots, board, Some(p.marker))
          )
        }
      ),
      div(
        cls := "dts-legend",
        span(cls := "dts-legend__theme", child.text <-- s(str => scene.theme.name(str.dotToDot.form.themes))),
        scene.pics.zipWithIndex.map { (p, i) =>
          span(
            cls := "dts-legend__item",
            styleAttr := s"--pc: ${SceneColors(i % SceneColors.size)};",
            svg.svg(svg.cls := "dts-legend__mark", svg.viewBox := "-3 -3 6 6",
              svg.path(svg.d := DotScene.markerPath(p.marker, 0, 0, 1.6))),
            span(cls := "dts-legend__label", p.dots.head.text)
          )
        }
      )
    )

  /** A new id for a clip path: each board in the document needs its own
    * (the preview and the print copies show the same puzzle). */
  private var clipCount = 0
  private def nextClipId(): String =
    clipCount += 1
    s"dts-clip-$clipCount"

  /** One board: the dot square (detail lines, arrow, dots and labels). With
    * `clip`, the detail lines show only inside the dot outline: a rough
    * outline (few dots) does not cover all parts of the picture, and
    * detail lines outside it would draw a picture that the dots do not. */
  private def boardView(p: DotToDot.Puzzle, board: Board, clip: Boolean): HtmlElement =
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
        closingHint(p.dots, board),
        dotsLayer(p.dots, board, None)
      )
    )

  /** One page: one board, two boards in a column, four in a 2 × 2 grid,
    * or a scene. A Scene page without a scene (no picture font) shows its
    * one puzzle as on 1 per page. */
  def body(c: SheetConfig, page: DotPage): HtmlElement =
    page.scene match
      case Some(scene) => sceneView(scene)
      case None =>
        val perPage = if c.perPage == PerPage.Scene then PerPage.X1 else c.perPage
        div(
          cls := s"dts-page dts-page--${perPage.toString.toLowerCase}",
          page.puzzles.map(boardView(_, perPage.board, clip = c.level == Level.D15))
        )

  // ---------- form ----------

  private def sheetForm(config: Var[SheetConfig]): HtmlElement =
    val c = config.signal
    SheetBuilder.form(
      SheetBuilder.formRow(form(_.dots), SheetBuilder.pills(
        "dtd-level", c.map(_.level),
        Level.values.toList.map(l => (l, l.toString.toLowerCase, s(form(levelName(l))))),
        l => config.update(_.copy(level = l)))),
      SheetBuilder.formRow(form(_.perPage), SheetBuilder.pills(
        "dtd-per", c.map(_.perPage),
        PerPage.values.toList.map(p => (p, p.toString.toLowerCase, perPageName(p))),
        p => config.update(_.copy(perPage = p))))
    )

  // ---------- sheet builder ----------

  lazy val sheetSpec: SheetBuilder.Spec[SheetConfig, DotPage] = SheetBuilder.Spec(
    testIdPrefix = "dtd",
    presets = sheetPresets,
    encode = encodeConfig,
    decode = decodeConfig,
    title = _ => _.offline.dotToDot.printTitle,
    // A scene page names its theme: "Dot to Dot — Under the sea".
    pageTitle = Some((_, page) => str =>
      page.scene.fold(str.offline.dotToDot.printTitle)(sc => s"${str.dotToDot.name} — ${sc.theme.name(str.dotToDot.form.themes)}")),
    pagesOf = (c, n, seed, _) => sheetPages(c, n, seed),
    body = body,
    form = sheetForm,
    newLabel = form(_.newSheet)
  )

  // ---------- summary ----------

  /** The settings token of a preset (the first preset for an unknown id),
    * for workbook rows. */
  def presetToken(presetId: String): String = SheetBuilder.presetToken(sheetSpec, presetId)

  /** The workbook row label: the preset name, otherwise the level (and
    * Scene on the Scene layout), for example "Up to 30" or
    * "Up to 15 · Scene". */
  def tokenSummary(token: String): Strings => String =
    val c = decodeConfig(token)
    SheetBuilder.presetName(sheetSpec, c).getOrElse { str =>
      val f = str.dotToDot.form
      if c.perPage == PerPage.Scene then s"${levelName(c.level)(f)} · ${f.scene}" else levelName(c.level)(f)
    }

  /** A label of the sheet form. */
  private def form(f: Strings.DotForm => String): Strings => String = str => f(str.dotToDot.form)

  private def levelName(l: Level)(f: Strings.DotForm): String = l match
    case Level.D15 => f.upTo15
    case Level.D30 => f.upTo30
    case Level.D45 => f.upTo45

  /** The label of a layout pill: the count per page, or Scene. */
  private def perPageName(p: PerPage): Signal[String] =
    if p == PerPage.Scene then s(form(_.scene)) else Val(p.n.toString)
