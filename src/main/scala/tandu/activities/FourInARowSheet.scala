package tandu.activities

import com.raquo.laminar.api.L.*
import tandu.i18n.Strings
import tandu.ui.SheetBuilder

/** The printed Four in a row boards: blank boards to play on with a
  * pencil. A board is a frame of empty circles, with the column numbers on
  * top and two small feet, like the real game. The pages have no random
  * part: each page of a recipe is the same. */
object FourInARowSheet:

  /** The sizes of a board: columns × rows. 7×6 is the classic board. */
  enum Size(val cols: Int, val rows: Int):
    case Small extends Size(6, 5)
    case Classic extends Size(7, 6)
    case Large extends Size(8, 7)

    def token: String = s"${cols}x$rows"
    def label: String = s"$cols×$rows"

  /** The recipe: the board size and the boards on a page. */
  final case class SheetConfig(size: Size, perPage: Int)

  /** The boards on a page. */
  val PerPageOptions: List[Int] = List(2, 4, 6)

  /** 6 classic boards: the parent review found this the best value. */
  val defaultConfig: SheetConfig = SheetConfig(Size.Classic, 6)

  // ---------- codec ----------

  /** The recipe as one URL path segment, for example `7x6.pp6`. */
  def encodeConfig(c: SheetConfig): String = s"${c.size.token}.pp${c.perPage}"

  /** The value of `options` that is nearest to `v`; on a tie, the smaller
    * one. */
  private def nearest(options: List[Int], v: Int): Int = options.minBy(o => (math.abs(o - v), o))

  /** The recipe from a URL path segment. The order of tokens does not
    * matter. A bad or missing part keeps the value of [[defaultConfig]]; a
    * number of boards that is not offered becomes the nearest offered
    * number. Other tokens (for example the page count `p3`) are ignored. */
  def decodeConfig(token: String): SheetConfig =
    token.split('.').foldLeft(defaultConfig) { (c, t) =>
      Size.values.find(_.token == t) match
        case Some(sz) => c.copy(size = sz)
        case None =>
          if t.startsWith("pp") then t.drop(2).toIntOption.fold(c)(n => c.copy(perPage = nearest(PerPageOptions, n)))
          else c
    }

  // ---------- layout ----------

  /** The area of the boards on the page body, in mm. */
  val AreaWidthMm = 190.0
  val AreaHeightMm = 230.0

  /** The gap between two boards, in mm. */
  private val GapMm = 8.0

  /** The space around the circles inside the frame, and the height of the
    * column numbers and of the feet, in cells. */
  private val PadCells = 0.25
  private val NumbersCells = 0.7
  private val FeetCells = 0.5

  /** The boards of a page: columns, rows and the cell side, in mm. */
  final case class Layout(cols: Int, rows: Int, cell: Double)

  /** The width and height of one board, in cells. */
  def boardCells(sz: Size): (Double, Double) =
    (sz.cols + 2 * PadCells, NumbersCells + sz.rows + 2 * PadCells + FeetCells)

  /** The layout of a recipe: 1 column for 2 boards, else 2 columns. The
    * cells are as large as the area allows (in steps of 0.5 mm). */
  def layout(c: SheetConfig): Layout =
    val cols = if c.perPage == 2 then 1 else 2
    val rows = (c.perPage + cols - 1) / cols
    val (w, h) = boardCells(c.size)
    val cellW = (AreaWidthMm - (cols - 1) * GapMm) / cols / w
    val cellH = (AreaHeightMm - (rows - 1) * GapMm) / rows / h
    // A board on its own is not wider than 150 mm.
    val cap = 150.0 / w
    Layout(cols, rows, math.floor(List(cellW, cellH, cap).min * 2) / 2)

  // ---------- workbook ----------

  /** The workbook row label, for example "Four in a Row · 7×6 · 6 boards". */
  def tokenSummary(token: String): Strings => String =
    val c = decodeConfig(token)
    str => s"${str.fourInARow.name} · ${c.size.label} · ${str.ticTacToe.form.boardCount(c.perPage)}"

  // ---------- body ----------

  private def num(d: Double): String = f"$d%.2f"

  /** One board in a viewBox of cells. */
  private def board(sz: Size, cell: Double): HtmlElement =
    val (w, h) = boardCells(sz)
    val frameTop = NumbersCells
    val frameH = sz.rows + 2 * PadCells
    val frameBottom = frameTop + frameH
    div(
      cls := "c4s-board",
      styleAttr := s"width: ${num(w * cell)}mm;",
      svg.svg(
        svg.viewBox := s"0 0 ${num(w)} ${num(h)}",
        svg.cls := "c4s-svg",
        // The column numbers.
        (0 until sz.cols).map(i =>
          svg.text(svg.x := num(PadCells + i + 0.5), svg.y := num(NumbersCells * 0.72), svg.cls := "c4s-num", (i + 1).toString)),
        svg.rect(svg.cls := "c4s-frame", svg.x := "0.03", svg.y := num(frameTop), svg.width := num(w - 0.06), svg.height := num(frameH),
          svg.rx := "0.25"),
        for
          c <- 0 until sz.cols
          r <- 0 until sz.rows
        yield svg.circle(svg.cls := "c4s-hole", svg.cx := num(PadCells + c + 0.5), svg.cy := num(frameTop + PadCells + r + 0.5),
          svg.r := "0.42"),
        // The two feet.
        svg.path(svg.cls := "c4s-feet", svg.d :=
          s"M 0.2 ${num(frameBottom)} L -0.1 ${num(h - 0.05)} M ${num(w - 0.2)} ${num(frameBottom)} L ${num(w + 0.1)} ${num(h - 0.05)}")
      )
    )

  def body(c: SheetConfig): HtmlElement =
    val l = layout(c)
    val (w, _) = boardCells(c.size)
    div(
      cls := "c4s-page",
      dataAttr("testid") := "c4s-page",
      // A column is at most one board wide, so the boards keep their gap on
      // a wide page and become smaller in a narrow frame.
      styleAttr := s"grid-template-columns: repeat(${l.cols}, minmax(0, ${num(w * l.cell)}mm)); gap: ${num(GapMm)}mm;",
      (0 until c.perPage).map(_ => board(c.size, l.cell))
    )

  // ---------- form ----------

  private def form(f: Strings.TttForm => String): Strings => String = str => f(str.ticTacToe.form)

  private def sheetForm(config: Var[SheetConfig]): HtmlElement =
    val c = config.signal
    SheetBuilder.form(
      SheetBuilder.formRow(form(_.board), SheetBuilder.pills(
        "c4s-size", c.map(_.size),
        Size.values.toList.map(sz => (sz, sz.token, Val(sz.label))),
        sz => config.update(_.copy(size = sz)))),
      SheetBuilder.formRow(form(_.boardsPerPage), SheetBuilder.pills(
        "c4s-per", c.map(_.perPage),
        PerPageOptions.map(n => (n, n.toString, Val(n.toString))),
        n => config.update(_.copy(perPage = n))))
    )

  // ---------- sheet builder ----------

  lazy val sheetSpec: SheetBuilder.Spec[SheetConfig, Unit] = SheetBuilder.Spec(
    testIdPrefix = "c4s",
    // One preset: the default recipe, with no level band.
    presets = List(SheetBuilder.Preset("default", _.fourInARow.name, defaultConfig)),
    encode = encodeConfig,
    decode = decodeConfig,
    title = _ => _.fourInARow.name,
    pagesOf = (_, n, _, _) => IndexedSeq.fill(n)(()),
    body = (c, _) => body(c),
    form = sheetForm,
    // Not shown: the pages do not use the seed (see `seeded`).
    newLabel = _ => "",
    seeded = _ => false,
    // Only black and grey lines: no black-and-white switch.
    colour = false,
    // The board size is not a level: no "Custom" in the title and the footer.
    namesSettings = false
  )
