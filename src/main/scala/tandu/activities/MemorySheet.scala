package tandu.activities

import com.raquo.laminar.api.L.*
import tandu.i18n.Strings
import tandu.ui.SheetBuilder
import tandu.ui.Components.s

import scala.util.Random

/** The printed Memory cards: decks of pairs to cut out, each deck on one
  * page, and on request a back page after each card page. The back page
  * has the same grid, mirrored left to right, so that each back is behind
  * its card when the sheet is printed on both sides and flipped on the
  * long edge. */
object MemorySheet:

  val MinPairs = 4
  val MaxPairs = 24

  /** The recipe: the pairs of a deck and the back page switch. */
  final case class SheetConfig(pairs: Int, back: Boolean)

  // ---------- presets ----------

  val sheetPresets: List[SheetBuilder.Preset[SheetConfig]] = List(
    SheetBuilder.Preset("easy", _.memory.easy.name, SheetConfig(6, back = false)),
    SheetBuilder.Preset("medium", _.memory.medium.name, SheetConfig(12, back = false)),
    SheetBuilder.Preset("hard", _.memory.hard.name, SheetConfig(24, back = false))
  )

  // ---------- codec ----------

  /** The recipe as one URL path segment, for example `n12` or `n12.back`. */
  def encodeConfig(c: SheetConfig): String = s"n${c.pairs}" + (if c.back then ".back" else "")

  /** The recipe from a URL path segment. The order of tokens does not
    * matter. A bad or missing part keeps the value of the first preset; the
    * pairs are clamped to [[MinPairs]] … [[MaxPairs]]. */
  def decodeConfig(token: String): SheetConfig =
    token.split('.').foldLeft(sheetPresets.head.config) { (c, t) =>
      if t == "back" then c.copy(back = true)
      else if t.startsWith("n") then
        t.drop(1).toIntOption.fold(c)(n => c.copy(pairs = SheetBuilder.clamp(n, MinPairs, MaxPairs)))
      else c
    }

  // ---------- grid ----------

  /** The area of the card grid on the page body, in mm. The rest of the
    * 245 mm sheet is for the note on the back page. */
  val GridWidthMm = 190.0
  val GridHeightMm = 236.0

  /** The card grid: columns, rows and the side of a square card in mm. The
    * cards touch, so that one cut separates two cards. */
  final case class Grid(cols: Int, rows: Int, side: Double):
    def width: Double = cols * side
    def height: Double = rows * side

  /** The grid with the largest square cards that holds the `2 × pairs`
    * cards in the grid area. When two grids give the same card side, the
    * grid with fewer empty places wins, then the grid with fewer columns. */
  def grid(pairs: Int): Grid =
    val n = 2 * pairs
    (1 to n).map { c =>
      val r = (n + c - 1) / c
      Grid(c, r, math.min(GridWidthMm / c, GridHeightMm / r))
    }.minBy(g => (-g.side, g.cols * g.rows - n, g.cols))

  /** The top-left corner (x, y) in mm of each of the `n` cards. The cards
    * fill the rows from the left. `mirrored` gives the back page: each
    * card goes to the other side of the grid, from the right. */
  def cells(g: Grid, n: Int, mirrored: Boolean): Vector[(Double, Double)] =
    Vector.tabulate(n) { k =>
      val x = (k % g.cols) * g.side
      ((if mirrored then g.width - x - g.side else x), (k / g.cols) * g.side)
    }

  // ---------- decks and pages ----------

  /** One printed page: a deck of cards in page order, or the backs of the
    * deck on the page before it. */
  enum MemoryPage:
    case Cards(pictures: Vector[String])
    case Backs

  /** `n` decks of `2 × pairs` cards from one seed. The pictures of a deck
    * are different; the decks of one sheet use each picture once before a
    * picture comes back. Each deck is shuffled with its own random
    * generator, thus deck k does not change when decks are added. */
  def decks(pairs: Int, n: Int, seed: Long): Vector[Vector[String]] =
    // The pool has more pictures than the pairs of a deck, thus the
    // fallback is not used.
    DotToDotSheet.deal(Memory.Emojis, pairs, n, new Random(seed), Some(_), () => Memory.Emojis.head)
      .zipWithIndex.map { (pictures, k) =>
        new Random(seed + 1_000_003L * (k + 1)).shuffle(pictures.flatMap(p => Vector(p, p)))
      }

  /** The pages of `n` decks; with the back switch on, a back page follows
    * each card page. */
  def sheetPages(c: SheetConfig, n: Int, seed: Long): IndexedSeq[MemoryPage] =
    decks(c.pairs, n, seed).flatMap { d =>
      if c.back then Vector(MemoryPage.Cards(d), MemoryPage.Backs) else Vector(MemoryPage.Cards(d))
    }

  // ---------- back pattern ----------

  /** The pattern on the back of each card. Tune the values here. The
    * pattern has no solid fill: a cross-hatch at ±45° in grey over all of
    * the card, and in the middle a mark of two outline circles on top of the
    * hatch. The hatch also goes under the mark, because the front picture
    * is in the middle of the card. The ink must cover at most 15% of a card
    * (see [[coverage]]); it must also be dense enough that the picture on
    * the front does not show through the paper. Black-and-white print uses
    * the same grey. */
  object BackPattern:
    /** The distance between two hatch lines of one direction, in mm. */
    val SpacingMm = 2.0
    /** The width of a hatch line, in mm. */
    val WidthMm = 0.12
    val Grey = "#808080"
    /** The width of the lines of the mark, in mm. */
    val MarkWidthMm = 0.3

    def outerR(side: Double): Double = 0.16 * side
    def innerR(side: Double): Double = 0.45 * outerR(side)

    /** The part of a card of `side` mm that the ink covers: the line width
      * × the line length / the card area. The two hatch directions are both
      * counted where they cross, thus the real value is a little lower. The
      * light grid lines of the back page are not counted (about 1.4% more
      * on the smallest card). */
    def coverage(side: Double): Double =
      val hatch = 2 * WidthMm / SpacingMm * side * side
      val mark = 2 * math.Pi * (outerR(side) + innerR(side)) * MarkWidthMm
      (hatch + mark) / (side * side)

  // ---------- body ----------

  private def num(d: Double): String = f"$d%.2f"

  /** The grid lines around the `n` cards of grid `g`, as an SVG on top of
    * the grid. A line is only where it is next to a card (the last row can
    * have empty places). `mirrored`: the lines of the back page. */
  private def gridLines(g: Grid, n: Int, mirrored: Boolean, lineCls: String): SvgElement =
    val full = (n - 1) / g.cols // the full rows above the last row
    val last = n - full * g.cols // the cards in the last row
    // The columns with a card in row r.
    def inRow(r: Int): Int = if r < full then g.cols else if r == full then last else 0
    def x(mm: Double): Double = if mirrored then g.width - mm else mm
    val across = (0 to g.rows).map { k =>
      val span = inRow(math.max(k - 1, 0)) * g.side
      (x(0), k * g.side, x(span), k * g.side)
    }
    val down = (0 to g.cols).map { j =>
      val rows = full + (if j <= last then 1 else 0)
      (x(j * g.side), 0.0, x(j * g.side), rows * g.side)
    }
    svg.svg(
      svg.cls := s"ms-lines $lineCls",
      svg.viewBox := s"0 0 ${num(g.width)} ${num(g.height)}",
      (across ++ down).map { (x1, y1, x2, y2) =>
        svg.line(svg.x1 := num(x1), svg.y1 := num(y1), svg.x2 := num(x2), svg.y2 := num(y2))
      }
    )

  /** The size of the grid box, in mm. */
  private def gridStyle(g: Grid): String = s"width: ${num(g.width)}mm; height: ${num(g.height)}mm;"

  /** A card page: the pictures in their cells, with dashed cut lines. */
  private def cardsBody(c: SheetConfig, pictures: Vector[String]): HtmlElement =
    val g = grid(c.pairs)
    div(
      cls := "ms-page ms-page--front",
      div(
        cls := "ms-grid",
        styleAttr := gridStyle(g) + s" font-size: ${num(0.6 * g.side)}mm;",
        pictures.zip(cells(g, pictures.size, mirrored = false)).map { case (p, (x, y)) =>
          div(
            cls := "ms-card",
            dataAttr("emoji") := p,
            styleAttr := s"left: ${num(x)}mm; top: ${num(y)}mm; width: ${num(g.side)}mm; height: ${num(g.side)}mm;",
            p
          )
        },
        gridLines(g, pictures.size, mirrored = false, "ms-cuts")
      )
    )

  /** A new id for a hatch pattern: each back page in the document needs
    * its own (the preview and the print copies show the same page). */
  private var patternCount = 0
  private def nextPatternId(): String =
    patternCount += 1
    s"ms-hatch-$patternCount"

  /** A back page: the same grid, mirrored, with the back pattern on each
    * card and thin light grid lines, then the note on how to print. Each
    * card has its own coordinate system (a translated group), so the hatch
    * starts at the same place on each card and all backs are the same. */
  private def backsBody(c: SheetConfig): HtmlElement =
    import BackPattern.*
    val g = grid(c.pairs)
    val n = 2 * c.pairs
    val id = nextPatternId()
    val d = SpacingMm
    val mid = num(g.side / 2)
    def ring(r: Double): SvgElement =
      svg.circle(svg.cx := mid, svg.cy := mid, svg.r := num(r), svg.fill := "none",
        svg.stroke := Grey, svg.strokeWidth := num(MarkWidthMm))
    div(
      cls := "ms-page ms-page--back",
      div(
        cls := "ms-grid",
        styleAttr := gridStyle(g),
        svg.svg(
          svg.cls := "ms-backs",
          svg.viewBox := s"0 0 ${num(g.width)} ${num(g.height)}",
          svg.defs(
            svg.pattern(
              svg.idAttr := id,
              svg.svgAttr("patternUnits", com.raquo.laminar.codecs.StringAsIsCodec, None) := "userSpaceOnUse",
              svg.svgAttr("patternTransform", com.raquo.laminar.codecs.StringAsIsCodec, None) := "rotate(45)",
              svg.width := num(d),
              svg.height := num(d),
              svg.line(svg.x1 := "0", svg.y1 := num(d / 2), svg.x2 := num(d), svg.y2 := num(d / 2),
                svg.stroke := Grey, svg.strokeWidth := num(WidthMm)),
              svg.line(svg.x1 := num(d / 2), svg.y1 := "0", svg.x2 := num(d / 2), svg.y2 := num(d),
                svg.stroke := Grey, svg.strokeWidth := num(WidthMm))
            )
          ),
          cells(g, n, mirrored = true).map { (x, y) =>
            svg.g(
              svg.cls := "ms-back",
              svg.transform := s"translate(${num(x)} ${num(y)})",
              svg.rect(svg.width := num(g.side), svg.height := num(g.side), svg.fill := s"url(#$id)"),
              ring(outerR(g.side)),
              ring(innerR(g.side))
            )
          }
        ),
        gridLines(g, n, mirrored = true, "ms-back-lines")
      ),
      p(cls := "ms-note", child.text <-- s(form(_.backNote)))
    )

  def body(c: SheetConfig, page: MemoryPage): HtmlElement = page match
    case MemoryPage.Cards(pictures) => cardsBody(c, pictures)
    case MemoryPage.Backs           => backsBody(c)

  // ---------- form ----------

  private def sheetForm(config: Var[SheetConfig]): HtmlElement =
    SheetBuilder.form(
      SheetBuilder.formRow(form(_.pairs),
        SheetBuilder.fieldStepper(config, "mem-pairs", _.pairs, _ => MinPairs, _ => MaxPairs, (c, v) => c.copy(pairs = v))),
      SheetBuilder.flag(config, "mem-back", form(_.backSide), _.back, c => c.copy(back = !c.back))
    )

  /** A label of the sheet form. */
  private def form(f: Strings.MemoryForm => String): Strings => String = str => f(str.offline.memory.form)

  // ---------- sheet builder ----------

  lazy val sheetSpec: SheetBuilder.Spec[SheetConfig, MemoryPage] = SheetBuilder.Spec(
    testIdPrefix = "mem",
    presets = sheetPresets,
    encode = encodeConfig,
    decode = decodeConfig,
    title = _ => _.offline.memory.printTitle,
    pageTitle = Some((_, page) => page match
      case MemoryPage.Backs    => form(_.backTitle)
      case MemoryPage.Cards(_) => _.offline.memory.printTitle),
    pagesOf = (c, n, seed, _) => sheetPages(c, n, seed),
    body = body,
    form = sheetForm,
    newLabel = form(_.newSet),
    // The back side is a printer choice, not a level: a preset keeps it.
    applyPreset = (current, preset) => preset.copy(back = current.back)
  )
