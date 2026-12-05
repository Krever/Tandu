package tandu.tools

import com.raquo.laminar.api.L.*
import tandu.i18n.Strings
import tandu.ui.SheetBuilder
import tandu.ui.Components.s

/** The printed paper to write or draw on: blank, lined, squared, or
  * handwriting rows (three lines for each row of letters). One sheet on
  * each page; the pages have no random part. */
object PaperSheet:

  enum Kind:
    case Blank, Lined, Squared, Handwriting

  /** The size of the lines or squares. Blank paper has no size: the form
    * hides the size row, but the recipe keeps its value. */
  enum Size:
    case Small, Medium, Large

  final case class SheetConfig(kind: Kind, size: Size)

  /** The lined page of before: a line every 10 mm. */
  val defaultConfig: SheetConfig = SheetConfig(Kind.Lined, Size.Medium)

  // ---------- codec ----------

  private def kindToken(k: Kind): String = k match
    case Kind.Blank       => "blank"
    case Kind.Lined       => "lined"
    case Kind.Squared     => "squared"
    case Kind.Handwriting => "hand"

  private def sizeToken(z: Size): String = z match
    case Size.Small  => "s"
    case Size.Medium => "m"
    case Size.Large  => "l"

  /** The recipe as one URL path segment, with both fields (also the size
    * of blank paper), for example `lined.m`, `squared.s` or `hand.l`. */
  def encodeConfig(c: SheetConfig): String = s"${kindToken(c.kind)}.${sizeToken(c.size)}"

  /** The recipe from a URL path segment. The order of tokens does not
    * matter. A bad or missing part keeps the value of [[defaultConfig]]
    * (`blank` alone is blank paper, size Medium). Other tokens (for example
    * the page count `p3`) are ignored. */
  def decodeConfig(token: String): SheetConfig =
    token.split('.').foldLeft(defaultConfig) { (c, t) =>
      Kind.values.find(kindToken(_) == t).map(k => c.copy(kind = k))
        .orElse(Size.values.find(sizeToken(_) == t).map(z => c.copy(size = z)))
        .getOrElse(c)
    }

  // ---------- geometry ----------

  // All lengths are in mm. SVG strokes, not CSS backgrounds, because
  // browsers do not print backgrounds by default. The SVG has no viewBox:
  // the lengths are true mm, and the sheet is as wide as its frame (190 mm
  // on a printed page). The lines across use the full width; the SVG clips
  // the lines that run past it.

  /** The area of the sheet on the page body. */
  val AreaWidthMm = 190.0
  val AreaHeightMm = 235.0

  /** The last line of lined paper is at least this far above the bottom of
    * the area. */
  private val LinedBottomMm = 10.0

  /** The distance between two lines of lined paper (the school standard is
    * 10 mm). */
  def lineSpacing(z: Size): Double = z match
    case Size.Small  => 8.0
    case Size.Medium => 10.0
    case Size.Large  => 14.0

  /** The side of a square of squared paper (the school standard is 5 mm). */
  def squareSide(z: Size): Double = z match
    case Size.Small  => 5.0
    case Size.Medium => 7.0
    case Size.Large  => 10.0

  /** One handwriting row: `height` from the top line to the baseline (the
    * dashed middle line is at half of it), then a `gap` under the baseline
    * for the letters that go below it (g, j, p, y). The gap is a little more
    * than half the height, so these letters do not touch the next row. */
  final case class HandRow(height: Double, gap: Double):
    def pitch: Double = height + gap

  def handRow(z: Size): HandRow = z match
    case Size.Small  => HandRow(8.0, 5.0)
    case Size.Medium => HandRow(10.0, 6.0)
    case Size.Large  => HandRow(14.0, 8.0)

  /** The space above the first handwriting row is at least this. */
  private val HandTopMm = 3.0

  /** The y of each line of lined paper: one line every spacing from the
    * top, to [[LinedBottomMm]] above the bottom. */
  def linedYs(z: Size): Vector[Double] =
    val d = lineSpacing(z)
    Iterator.from(1).map(_ * d).takeWhile(_ <= AreaHeightMm - LinedBottomMm + 1e-9).toVector

  /** The grid of squared paper: the number of squares across and down, and
    * the left edge of the grid (the grid is in the horizontal centre). */
  final case class Grid(cols: Int, rows: Int, left: Double)

  def grid(z: Size): Grid =
    val d = squareSide(z)
    val cols = (AreaWidthMm / d + 1e-9).toInt
    val rows = (AreaHeightMm / d + 1e-9).toInt
    Grid(cols, rows, (AreaWidthMm - cols * d) / 2)

  /** The y of the top line of each handwriting row. The rows (each with
    * its gap) are in the vertical centre of the area. */
  def handTops(z: Size): Vector[Double] =
    val r = handRow(z)
    val n = ((AreaHeightMm - HandTopMm) / r.pitch).toInt
    val top = (AreaHeightMm - n * r.pitch) / 2
    (0 until n).map(k => top + k * r.pitch).toVector

  // ---------- body ----------

  private def mm(d: Double): String = f"$d%.2fmm"

  private def lineAcross(y: Double, mod: String = ""): SvgElement =
    svg.line(svg.cls := s"wbk-paper-line$mod", svg.x1 := "0", svg.y1 := mm(y), svg.x2 := "100%", svg.y2 := mm(y))

  private def lineDown(x: Double, bottom: Double): SvgElement =
    svg.line(svg.cls := "wbk-paper-line", svg.x1 := mm(x), svg.y1 := "0", svg.x2 := mm(x), svg.y2 := mm(bottom))

  private def kindClass(k: Kind): String = k match
    case Kind.Handwriting => "handwriting"
    case other            => kindToken(other)

  /** One sheet of paper, 190 × 235 mm on a printed page. */
  def body(c: SheetConfig): HtmlElement =
    div(
      cls := s"wbk-paper wbk-paper--${kindClass(c.kind)}",
      dataAttr("size") := sizeToken(c.size),
      c.kind match
        case Kind.Blank => emptyNode
        case Kind.Lined =>
          svg.svg(svg.cls := "wbk-paper-svg", linedYs(c.size).map(lineAcross(_)))
        case Kind.Squared =>
          val d = squareSide(c.size)
          val g = grid(c.size)
          svg.svg(
            svg.cls := "wbk-paper-svg",
            (0 to g.rows).map(i => lineAcross(i * d)) ++
              (0 to g.cols).map(i => lineDown(g.left + i * d, g.rows * d))
          )
        case Kind.Handwriting =>
          val r = handRow(c.size)
          svg.svg(
            svg.cls := "wbk-paper-svg",
            handTops(c.size).flatMap { y =>
              List(
                lineAcross(y),
                lineAcross(y + r.height / 2, " wbk-paper-line--mid"),
                lineAcross(y + r.height, " wbk-paper-line--base")
              )
            }
          )
    )

  // ---------- workbook ----------

  /** The old workbook source ids, mapped to the token of the same sheet. */
  val legacyTokens: Map[String, String] = Map(
    "paper-blank" -> encodeConfig(SheetConfig(Kind.Blank, Size.Medium)),
    "paper-lined" -> encodeConfig(SheetConfig(Kind.Lined, Size.Medium)),
    "paper-squared" -> encodeConfig(SheetConfig(Kind.Squared, Size.Small))
  )

  def kindName(k: Kind): Strings => String = k match
    case Kind.Blank       => _.workbook.paperBlank
    case Kind.Lined       => _.workbook.paperLined
    case Kind.Squared     => _.workbook.paperSquared
    case Kind.Handwriting => _.workbook.paperHandwriting

  def sizeName(z: Size): Strings => String = z match
    case Size.Small  => _.workbook.paperSmall
    case Size.Medium => _.workbook.paperMedium
    case Size.Large  => _.workbook.paperLarge

  /** The workbook row label, for example "Lined · Medium", or "Blank". */
  def tokenSummary(token: String): Strings => String =
    val c = decodeConfig(token)
    str =>
      if c.kind == Kind.Blank then kindName(c.kind)(str)
      else s"${kindName(c.kind)(str)} · ${sizeName(c.size)(str)}"

  // ---------- form ----------

  /** The form. The size row does not show for blank paper; it keeps its
    * value. */
  private def sheetForm(config: Var[SheetConfig]): HtmlElement =
    val c = config.signal
    SheetBuilder.form(
      SheetBuilder.formRow(_.workbook.paperKind, SheetBuilder.pills(
        "paper-kind", c.map(_.kind),
        Kind.values.toList.map(k => (k, kindToken(k), s(kindName(k)))),
        k => config.update(_.copy(kind = k)))),
      SheetBuilder.formRow(_.workbook.paperSize, SheetBuilder.pills(
        "paper-size", c.map(_.size),
        Size.values.toList.map(z => (z, sizeToken(z), s(sizeName(z)))),
        z => config.update(_.copy(size = z)))).amend(
        display <-- c.map(k => if k.kind == Kind.Blank then "none" else "")
      )
    )

  // ---------- sheet builder ----------

  lazy val sheetSpec: SheetBuilder.Spec[SheetConfig, Unit] = SheetBuilder.Spec(
    testIdPrefix = "paper",
    // One preset: the default recipe, with no presets row.
    presets = List(SheetBuilder.Preset("default", _.workbook.paperName, defaultConfig)),
    encode = encodeConfig,
    decode = decodeConfig,
    title = _ => _.workbook.paperName,
    pagesOf = (_, n, _, _) => IndexedSeq.fill(n)(()),
    body = (c, _) => body(c),
    form = sheetForm,
    // Not shown: the pages do not use the seed (see `seeded`).
    newLabel = _ => "",
    seeded = _ => false,
    // Only grey lines: no black-and-white switch.
    colour = false
  )
