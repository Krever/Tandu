package tandu.prints

import com.raquo.laminar.api.L.*
import tandu.i18n.Strings
import tandu.ui.SheetBuilder
import tandu.ui.Components.s

/** The printed Paper soccer fields: a grid of dots in a thick wall, with a
  * goal 2 squares wide at each end and a big dot in the centre, where the
  * ball starts. The only setting is the field size; the number of fields on
  * a page comes from it. The pages have no random part. */
object PaperSoccerSheet:

  /** The field sizes, in squares (width × length), and the fields on a
    * page. The width and the length are even: the centre is a dot. 2
    * classic fields side by side leave half of the page empty: so 4, with
    * squares of 7.5 mm (the game is often played on 5 mm squared paper). */
  enum Size(val w: Int, val h: Int, val perPage: Int):
    case Small extends Size(6, 8, 4)
    case Classic extends Size(8, 10, 4)
    case Large extends Size(10, 12, 1)

    def token: String = s"${w}x$h"
    def label: String = s"$w×$h"

  /** The recipe: the field size. */
  final case class SheetConfig(size: Size)

  val defaultConfig: SheetConfig = SheetConfig(Size.Classic)

  // ---------- codec ----------

  /** The recipe as one URL path segment, for example `8x10`. */
  def encodeConfig(c: SheetConfig): String = c.size.token

  /** The recipe from a URL path segment. A bad or missing size keeps the
    * value of [[defaultConfig]]. Other tokens (for example the page count
    * `p3`) are ignored. */
  def decodeConfig(token: String): SheetConfig =
    token.split('.').foldLeft(defaultConfig) { (c, t) =>
      Size.values.find(_.token == t).fold(c)(sz => c.copy(size = sz))
    }

  // ---------- layout ----------

  /** The area of the fields on the page body, in mm. The rules line is
    * over it. */
  val AreaWidthMm = 190.0
  val AreaHeightMm = 215.0

  /** The gap between two fields, in mm. */
  val GapMm = 16.0

  /** The space around the wall, in squares. */
  private val PadCells = 0.4

  /** A field on its own is not wider than this, in mm. */
  private val MaxBoardMm = 160.0

  /** The fields of a page: columns, rows and the square side, in mm. */
  final case class Layout(cols: Int, rows: Int, cell: Double)

  /** The width and height of one field with its two goals, in squares. */
  def boardCells(sz: Size): (Double, Double) = (sz.w + 2 * PadCells, sz.h + 2 + 2 * PadCells)

  /** The layout of a size: 2 columns for 4 fields, else 1. The
    * squares are as large as the area allows (in steps of 0.5 mm). */
  def layout(sz: Size): Layout =
    val cols = if sz.perPage >= 4 then 2 else 1
    val rows = (sz.perPage + cols - 1) / cols
    val (w, h) = boardCells(sz)
    val cellW = (AreaWidthMm - (cols - 1) * GapMm) / cols / w
    val cellH = (AreaHeightMm - (rows - 1) * GapMm) / rows / h
    val cap = MaxBoardMm / w
    Layout(cols, rows, math.floor(List(cellW, cellH, cap).min * 2) / 2)

  // ---------- workbook ----------

  /** The workbook row label, for example "Paper soccer · 8×10 · 4 boards". */
  def tokenSummary(token: String): Strings => String =
    val c = decodeConfig(token)
    str => s"${str.paperSoccer.name} · ${c.size.label} · ${str.ticTacToe.form.boardCount(c.size.perPage)}"

  // ---------- body ----------

  private def num(d: Double): String = f"$d%.2f"

  /** The dots of a field, as (x, y) in squares: the field from (0, 0) to
    * (w, h), and the back row of each goal (y = -1 and y = h + 1). */
  def dots(sz: Size): List[(Int, Int)] =
    val g = goalXs(sz)
    (for y <- 0 to sz.h; x <- 0 to sz.w yield (x, y)).toList ++ g.map((_, -1)) ++ g.map((_, sz.h + 1))

  /** The x of the dots across a goal mouth: 2 squares wide, in the centre. */
  def goalXs(sz: Size): List[Int] = List(sz.w / 2 - 1, sz.w / 2, sz.w / 2 + 1)

  /** The wall around the field and the two goals, as an SVG path in
    * squares. */
  private def wall(sz: Size): String =
    val (l, r) = (sz.w / 2 - 1, sz.w / 2 + 1)
    val (w, h) = (sz.w, sz.h)
    List((l, 0), (0, 0), (0, h), (l, h), (l, h + 1), (r, h + 1), (r, h), (w, h), (w, 0), (r, 0), (r, -1), (l, -1))
      .map((x, y) => s"${num(x + PadCells)} ${num(y + 1 + PadCells)}")
      .mkString("M ", " L ", " Z")

  /** One field in a viewBox of squares. */
  private def board(sz: Size, cell: Double): HtmlElement =
    val (w, h) = boardCells(sz)
    val centre = (sz.w / 2, sz.h / 2)
    div(
      cls := "psc-board",
      styleAttr := s"width: ${num(w * cell)}mm;",
      svg.svg(
        svg.viewBox := s"0 0 ${num(w)} ${num(h)}",
        svg.cls := "psc-svg",
        svg.path(svg.cls := "psc-wall", svg.d := wall(sz)),
        dots(sz).map((x, y) =>
          svg.circle(
            svg.cls := (if (x, y) == centre then "psc-dot psc-dot--centre" else "psc-dot"),
            svg.cx := num(x + PadCells), svg.cy := num(y + 1 + PadCells),
            svg.r := (if (x, y) == centre then "0.22" else "0.09")))
      )
    )

  def body(c: SheetConfig): HtmlElement =
    val l = layout(c.size)
    val (w, _) = boardCells(c.size)
    div(
      cls := "psc-page",
      dataAttr("testid") := "psc-page",
      p(cls := "psc-note", child.text <-- s(_.paperSoccer.note)),
      div(
        cls := "psc-grid",
        // A column is at most one field wide, so the fields keep their gap
        // on a wide page and become smaller in a narrow frame.
        styleAttr := s"grid-template-columns: repeat(${l.cols}, minmax(0, ${num(w * l.cell)}mm)); gap: ${num(GapMm)}mm;",
        (0 until c.size.perPage).map(_ => board(c.size, l.cell))
      )
    )

  // ---------- form ----------

  private def sheetForm(config: Var[SheetConfig]): HtmlElement =
    SheetBuilder.form(
      SheetBuilder.formRow(_.paperSoccer.field, SheetBuilder.pills(
        "psc-size", config.signal.map(_.size),
        Size.values.toList.map(sz => (sz, sz.token, Val(sz.label))),
        sz => config.set(SheetConfig(sz))))
    )

  // ---------- sheet builder ----------

  lazy val sheetSpec: SheetBuilder.Spec[SheetConfig, Unit] = SheetBuilder.Spec(
    testIdPrefix = "psc",
    // One preset: the default recipe, with no level band.
    presets = List(SheetBuilder.Preset("default", _.paperSoccer.name, defaultConfig)),
    encode = encodeConfig,
    decode = decodeConfig,
    title = _ => _.paperSoccer.name,
    pagesOf = (_, n, _, _) => IndexedSeq.fill(n)(()),
    body = (c, _) => body(c),
    form = sheetForm,
    // Not shown: the pages do not use the seed (see `seeded`).
    newLabel = _ => "",
    seeded = _ => false,
    // Only black dots and lines: no black-and-white switch.
    colour = false,
    // The field size is not a level: no "Custom" in the title and the footer.
    namesSettings = false
  )
