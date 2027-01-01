package tandu.prints

import com.raquo.laminar.api.L.*
import tandu.i18n.Strings
import tandu.ui.SheetBuilder
import tandu.ui.Components.s

/** The printed Dots and boxes boards: square grids of dots to play on with
  * a pen. The only setting is the board size; the number of boards on
  * a page comes from it. The pages have no random part. */
object DotsAndBoxesSheet:

  /** The board sizes, in boxes, and the boards on a page. 2 boards of 7×7
    * one over the other get the same box size as 4 in 2 columns: so 4. */
  enum Size(val boxes: Int, val perPage: Int):
    case Small extends Size(5, 4)
    case Medium extends Size(7, 4)
    case Large extends Size(9, 1)

    def token: String = s"${boxes}x$boxes"
    def label: String = s"$boxes×$boxes"

  /** The recipe: the board size. */
  final case class SheetConfig(size: Size)

  val defaultConfig: SheetConfig = SheetConfig(Size.Medium)

  // ---------- codec ----------

  /** The recipe as one URL path segment, for example `7x7`. */
  def encodeConfig(c: SheetConfig): String = c.size.token

  /** The recipe from a URL path segment. A bad or missing size keeps the
    * value of [[defaultConfig]]. Other tokens (for example the page count
    * `p3`) are ignored. */
  def decodeConfig(token: String): SheetConfig =
    token.split('.').foldLeft(defaultConfig) { (c, t) =>
      Size.values.find(_.token == t).fold(c)(sz => c.copy(size = sz))
    }

  // ---------- layout ----------

  /** The area of the boards on the page body, in mm. The rules line is
    * over it. */
  val AreaWidthMm = 190.0
  val AreaHeightMm = 215.0

  /** The gap between two boards, in mm: large, so that the boards do not
    * look like one grid. */
  val GapMm = 16.0

  /** The space around the dots, in cells. */
  private val PadCells = 0.3

  /** A board on its own is not wider than this, in mm. */
  private val MaxBoardMm = 160.0

  /** The boards of a page: columns, rows and the box side, in mm. */
  final case class Layout(cols: Int, rows: Int, cell: Double)

  /** The width (and height) of one board, in cells. */
  def boardCells(sz: Size): Double = sz.boxes + 2 * PadCells

  /** The layout of a size: 2 columns for 4 boards, else 1 column. The boxes
    * are as large as the area allows (in steps of 0.5 mm). */
  def layout(sz: Size): Layout =
    val cols = if sz.perPage >= 4 then 2 else 1
    val rows = (sz.perPage + cols - 1) / cols
    val w = boardCells(sz)
    val cellW = (AreaWidthMm - (cols - 1) * GapMm) / cols / w
    val cellH = (AreaHeightMm - (rows - 1) * GapMm) / rows / w
    val cap = MaxBoardMm / w
    Layout(cols, rows, math.floor(List(cellW, cellH, cap).min * 2) / 2)

  // ---------- workbook ----------

  /** The workbook row label, for example "Dots and boxes · 7×7 · 4 boards". */
  def tokenSummary(token: String): Strings => String =
    val c = decodeConfig(token)
    str => s"${str.dotsAndBoxes.name} · ${c.size.label} · ${str.ticTacToe.form.boardCount(c.size.perPage)}"

  // ---------- body ----------

  private def num(d: Double): String = f"$d%.2f"

  /** One board: the dots in a viewBox of cells. */
  private def board(sz: Size, cell: Double): HtmlElement =
    val w = boardCells(sz)
    div(
      cls := "dab-board",
      styleAttr := s"width: ${num(w * cell)}mm;",
      svg.svg(
        svg.viewBox := s"0 0 ${num(w)} ${num(w)}",
        svg.cls := "dab-svg",
        // A thin frame: each board stands on its own, also next to another.
        svg.rect(svg.cls := "dab-frame", svg.x := "0.02", svg.y := "0.02", svg.width := num(w - 0.04), svg.height := num(w - 0.04),
          svg.rx := "0.25"),
        for
          x <- 0 to sz.boxes
          y <- 0 to sz.boxes
        yield svg.circle(svg.cls := "dab-dot", svg.cx := num(PadCells + x), svg.cy := num(PadCells + y), svg.r := "0.09")
      )
    )

  def body(c: SheetConfig): HtmlElement =
    val l = layout(c.size)
    val w = boardCells(c.size)
    div(
      cls := "dab-page",
      dataAttr("testid") := "dab-page",
      p(cls := "dab-note", child.text <-- s(_.dotsAndBoxes.note)),
      div(
        cls := "dab-grid",
        // A column is at most one board wide, so the boards keep their gap
        // on a wide page and become smaller in a narrow frame.
        styleAttr := s"grid-template-columns: repeat(${l.cols}, minmax(0, ${num(w * l.cell)}mm)); gap: ${num(GapMm)}mm;",
        (0 until c.size.perPage).map(_ => board(c.size, l.cell))
      )
    )

  // ---------- form ----------

  private def sheetForm(config: Var[SheetConfig]): HtmlElement =
    SheetBuilder.form(
      SheetBuilder.formRow(_.ticTacToe.form.board, SheetBuilder.pills(
        "dab-size", config.signal.map(_.size),
        Size.values.toList.map(sz => (sz, sz.token, Val(sz.label))),
        sz => config.set(SheetConfig(sz))))
    )

  // ---------- sheet builder ----------

  lazy val sheetSpec: SheetBuilder.Spec[SheetConfig, Unit] = SheetBuilder.Spec(
    testIdPrefix = "dab",
    // One preset: the default recipe, with no level band.
    presets = List(SheetBuilder.Preset("default", _.dotsAndBoxes.name, defaultConfig)),
    encode = encodeConfig,
    decode = decodeConfig,
    title = _ => _.dotsAndBoxes.name,
    pagesOf = (_, n, _, _) => IndexedSeq.fill(n)(()),
    body = (c, _) => body(c),
    form = sheetForm,
    // Not shown: the pages do not use the seed (see `seeded`).
    newLabel = _ => "",
    seeded = _ => false,
    // Only black dots and lines: no black-and-white switch.
    colour = false,
    // The board size is not a level: no "Custom" in the title and the footer.
    namesSettings = false
  )
