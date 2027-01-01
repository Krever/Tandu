package tandu.activities

import com.raquo.laminar.api.L.*
import tandu.i18n.Strings
import tandu.ui.SheetBuilder
import tandu.ui.Components.s

/** The printed game boards: blank Tic-tac-toe boards (3×3) or blank Gomoku
  * boards (five in a row, 10×10 or 15×15), to play on with a pencil. The
  * pages have no random part: each page of a recipe is the same. */
object TicTacToeSheet:

  enum Game:
    case TicTacToe, Gomoku

  /** The recipe. `perPage` applies only to Tic-tac-toe and `size` only to
    * Gomoku; the form hides the other field, but the recipe keeps its
    * value. */
  final case class SheetConfig(game: Game, perPage: Int, size: Int)

  /** The Tic-tac-toe boards on a page. */
  val PerPageOptions: List[Int] = List(6, 12, 20)

  /** The sides of a Gomoku board, in cells. */
  val SizeOptions: List[Int] = List(10, 15)

  /** The recipe of the workbook page of before: 20 small Tic-tac-toe
    * boards. */
  val defaultConfig: SheetConfig = SheetConfig(Game.TicTacToe, 20, 10)

  // ---------- codec ----------

  private def gameToken(g: Game): String = g match
    case Game.TicTacToe => "ttt"
    case Game.Gomoku    => "gomoku"

  /** The recipe as one URL path segment, with all fields (also the field
    * that does not apply), for example `ttt.pp20.s10` or `gomoku.pp20.s15`. */
  def encodeConfig(c: SheetConfig): String = s"${gameToken(c.game)}.pp${c.perPage}.s${c.size}"

  /** The value of `options` that is nearest to `v`; on a tie, the smaller
    * one. */
  private def nearest(options: List[Int], v: Int): Int = options.minBy(o => (math.abs(o - v), o))

  /** The recipe from a URL path segment. The order of tokens does not
    * matter. A bad or missing part keeps the value of [[defaultConfig]]; a
    * number that is not offered becomes the nearest offered number. Other
    * tokens (for example the page count `p3`) are ignored. */
  def decodeConfig(token: String): SheetConfig =
    token.split('.').foldLeft(defaultConfig) { (c, t) =>
      if t == "ttt" then c.copy(game = Game.TicTacToe)
      else if t == "gomoku" then c.copy(game = Game.Gomoku)
      else if t.startsWith("pp") then t.drop(2).toIntOption.fold(c)(n => c.copy(perPage = nearest(PerPageOptions, n)))
      else if t.startsWith("s") then t.drop(1).toIntOption.fold(c)(n => c.copy(size = nearest(SizeOptions, n)))
      else c
    }

  // ---------- layout ----------

  /** The area of the boards on the page body, in mm. */
  val AreaWidthMm = 190.0
  val AreaHeightMm = 230.0

  /** The gap between two Tic-tac-toe boards, in mm. */
  private val TttGapMm = 8.0

  /** The boards of a page: columns, rows, the side of a square board and
    * the gap between boards, in mm. */
  final case class Layout(cols: Int, rows: Int, side: Double, gap: Double)

  /** The layout of a recipe. Tic-tac-toe boards are as large as the area
    * allows (whole mm). Gomoku cells are 11 mm (10×10, two boards) or
    * 12 mm (15×15, one board). */
  def layout(c: SheetConfig): Layout = c.game match
    case Game.TicTacToe =>
      val (cols, rows) = c.perPage match
        case 6  => (2, 3)
        case 12 => (3, 4)
        case _  => (4, 5)
      val side = math.floor(math.min(
        (AreaWidthMm - (cols - 1) * TttGapMm) / cols,
        (AreaHeightMm - (rows - 1) * TttGapMm) / rows))
      Layout(cols, rows, side, TttGapMm)
    case Game.Gomoku =>
      if c.size == 15 then Layout(1, 1, 15 * 12.0, 0.0) else Layout(1, 2, 10 * 11.0, 10.0)

  // ---------- workbook ----------

  /** The old workbook source ids, mapped to the token of the same page. */
  val legacyTokens: Map[String, String] = Map(
    "tic-tac-toe-grids" -> encodeConfig(defaultConfig),
    "gomoku-grids" -> encodeConfig(SheetConfig(Game.Gomoku, 20, 10))
  )

  /** The workbook row label, for example "Classic · 20 boards" or
    * "Gomoku 15×15". */
  def tokenSummary(token: String): Strings => String =
    val c = decodeConfig(token)
    str => c.game match
      case Game.TicTacToe => s"${str.ticTacToe.classic.name} · ${str.ticTacToe.form.boardCount(c.perPage)}"
      case Game.Gomoku    => s"${str.ticTacToe.gomoku.name} ${c.size}×${c.size}"

  // ---------- body ----------

  private def num(d: Double): String = f"$d%.2f"

  private def line(x1: Double, y1: Double, x2: Double, y2: Double, width: Double): SvgElement =
    svg.line(svg.x1 := num(x1), svg.y1 := num(y1), svg.x2 := num(x2), svg.y2 := num(y2), svg.strokeWidth := num(width))

  /** A Tic-tac-toe board: the two lines in each direction ("#"), no
    * outer border. The line width grows with the board. */
  private def tttLines(side: Double): List[SvgElement] =
    val w = 0.016 * side
    // The round caps go past the ends of a line: keep them in the board.
    val (a, b) = (w / 2, side - w / 2)
    List(1, 2).flatMap { k =>
      val p = k * side / 3
      List(line(p, a, p, b, w), line(a, p, b, p, w))
    }

  /** A Gomoku board: an outer square and the lines between the cells. */
  private def gomokuLines(side: Double, n: Int): List[SvgElement] =
    val (outer, inner) = (0.6, 0.25)
    val cell = side / n
    svg.rect(svg.x := num(outer / 2), svg.y := num(outer / 2), svg.width := num(side - outer),
      svg.height := num(side - outer), svg.strokeWidth := num(outer)) ::
      (1 until n).toList.flatMap { k =>
        val p = k * cell
        List(line(p, 0, p, side, inner), line(0, p, side, p, inner))
      }

  /** One board, `side` mm wide; it becomes smaller when its frame is
    * narrower (the screen preview). */
  private def board(c: SheetConfig, side: Double): HtmlElement =
    div(
      cls := "tts-board",
      styleAttr := s"width: ${num(side)}mm;",
      svg.svg(
        svg.viewBox := s"0 0 ${num(side)} ${num(side)}",
        svg.cls := (if c.game == Game.TicTacToe then "tts-ttt" else "tts-gomoku"),
        if c.game == Game.TicTacToe then tttLines(side) else gomokuLines(side, c.size)
      )
    )

  def body(c: SheetConfig): HtmlElement =
    val l = layout(c)
    div(
      cls := s"tts-page tts-page--${gameToken(c.game)}",
      // A column is at most one board wide, so the boards keep their gap on
      // a wide page and become smaller in a narrow frame.
      styleAttr := s"grid-template-columns: repeat(${l.cols}, minmax(0, ${num(l.side)}mm)); gap: ${num(l.gap)}mm;",
      (0 until l.cols * l.rows).map(_ => board(c, l.side))
    )

  // ---------- form ----------

  /** The form. The boards-per-page row shows only for Tic-tac-toe and the
    * board row only for Gomoku; a hidden row keeps its value. */
  private def sheetForm(config: Var[SheetConfig]): HtmlElement =
    val c = config.signal
    def onlyFor(g: Game) = display <-- c.map(k => if k.game == g then "" else "none")
    SheetBuilder.form(
      SheetBuilder.formRow(form(_.game), SheetBuilder.pills(
        "ttt-game", c.map(_.game),
        List((Game.TicTacToe, "ttt", s(form(_.ticTacToe))), (Game.Gomoku, "gomoku", s(form(_.gomoku)))),
        g => config.update(_.copy(game = g)))),
      SheetBuilder.formRow(form(_.boardsPerPage), SheetBuilder.pills(
        "ttt-per", c.map(_.perPage),
        PerPageOptions.map(n => (n, n.toString, Val(n.toString))),
        n => config.update(_.copy(perPage = n)))).amend(onlyFor(Game.TicTacToe)),
      SheetBuilder.formRow(form(_.board), SheetBuilder.pills(
        "ttt-size", c.map(_.size),
        SizeOptions.map(n => (n, n.toString, Val(s"$n×$n"))),
        n => config.update(_.copy(size = n)))).amend(onlyFor(Game.Gomoku))
    )

  /** A label of the sheet form. */
  private def form(f: Strings.TttForm => String): Strings => String = str => f(str.ticTacToe.form)

  // ---------- sheet builder ----------

  lazy val sheetSpec: SheetBuilder.Spec[SheetConfig, Unit] = SheetBuilder.Spec(
    testIdPrefix = "ttt",
    // One preset: the default recipe, with no presets row.
    presets = List(SheetBuilder.Preset("default", _.ticTacToe.name, defaultConfig)),
    encode = encodeConfig,
    decode = decodeConfig,
    title = c => c.game match
      case Game.TicTacToe => _.ticTacToe.name
      case Game.Gomoku    => _.ticTacToe.gomoku.name,
    pagesOf = (_, n, _, _) => IndexedSeq.fill(n)(()),
    body = (c, _) => body(c),
    form = sheetForm,
    // Not shown: the pages do not use the seed (see `seeded`).
    newLabel = _ => "",
    seeded = _ => false,
    // Only black and grey lines: no black-and-white switch.
    colour = false
  )
