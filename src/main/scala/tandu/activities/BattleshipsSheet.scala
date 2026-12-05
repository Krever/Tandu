package tandu.activities

import com.raquo.laminar.api.L.*
import tandu.AppState
import tandu.activities.battleships.Domain
import tandu.activities.battleships.Domain.{Fleet, Ship}
import tandu.i18n.Strings
import tandu.ui.SheetBuilder
import tandu.ui.Components.s

import scala.util.Random

/** The printed Battleships game: one A4 page for each game, cut in two
  * halves (player 1 and player 2). Each half has the "my fleet" grid, the
  * "enemy waters" grid and the fleet drawn as ship shapes. With "ships
  * already placed", each player's fleet is on their "my fleet" grid at a
  * random place (from the seed). */
object BattleshipsSheet:

  /** The recipe: the side of the board, the number of ships (the first
    * ones of the board's list) and the placed flag. */
  final case class SheetConfig(board: Int, ships: Int, placed: Boolean)

  val BoardOptions: List[Int] = List(6, 8, 10)

  val MinShips = 2

  /** The ships of a board, largest first. A ship is not longer than half
    * the board, and the full list always fits with the no-touch rule. */
  def fleetSizes(board: Int): List[Int] = board match
    case 6 => List(3, 2, 2, 1, 1)
    case 8 => List(4, 3, 2, 2, 1, 1, 1)
    case _ => Domain.FleetSizes

  def maxShips(board: Int): Int = fleetSizes(board).size

  /** The ship sizes of a recipe. */
  def fleetOf(c: SheetConfig): List[Int] = fleetSizes(c.board).take(c.ships)

  /** The recipe on another board; the ship count is clamped to that board. */
  def withBoard(c: SheetConfig, board: Int): SheetConfig =
    c.copy(board = board, ships = SheetBuilder.clamp(c.ships, MinShips, maxShips(board)))

  /** The page of before: 10×10, the classic 10 ships, not placed. */
  val defaultConfig: SheetConfig = SheetConfig(10, 10, placed = false)

  // ---------- codec ----------

  /** The recipe as one URL path segment, for example `s10.n10` or
    * `s6.n3.placed`. */
  def encodeConfig(c: SheetConfig): String = s"s${c.board}.n${c.ships}" + (if c.placed then ".placed" else "")

  /** The recipe from a URL path segment. The order of tokens does not
    * matter. A bad or missing part keeps the value of [[defaultConfig]]; a
    * board that is not offered becomes the nearest one (on a tie, the
    * smaller one); the ship count is clamped to the board. Other tokens
    * (for example the page count `p3`) are ignored. */
  def decodeConfig(token: String): SheetConfig =
    val c = token.split('.').foldLeft(defaultConfig) { (c, t) =>
      if t == "placed" then c.copy(placed = true)
      else if t.startsWith("s") then
        t.drop(1).toIntOption.fold(c)(n => c.copy(board = BoardOptions.minBy(o => (math.abs(o - n), o))))
      else if t.startsWith("n") then t.drop(1).toIntOption.fold(c)(n => c.copy(ships = n))
      else c
    }
    withBoard(c, c.board)

  // ---------- pages ----------

  /** One game: the fleets of player 1 and player 2 when the ships are
    * placed. */
  final case class Sheet(fleets: Option[(Fleet, Fleet)])

  /** `n` games. With placed ships, game k has its own random generator
    * from the seed and k, so it does not change when games are added. The
    * two players never get the same fleet. */
  def sheetPages(c: SheetConfig, n: Int, seed: Long): IndexedSeq[Sheet] =
    (0 until n).map { k =>
      if !c.placed then Sheet(None)
      else
        val rng = new Random(seed + 1_000_003L * k)
        val sizes = fleetOf(c)
        val p1 = Domain.placeFleet(c.board, sizes, rng)
        val p2 = Iterator.continually(Domain.placeFleet(c.board, sizes, rng)).find(_.occupied != p1.occupied).get
        Sheet(Some((p1, p2)))
    }

  // ---------- layout ----------

  /** The area of the page body, in mm. */
  val AreaWidthMm = 190.0
  val AreaHeightMm = 230.0

  /** The height of one half and of the cut line between the halves. */
  val HalfMm = 110.0
  val CutMm = 10.0

  /** A grid with its coordinates (board + 1 cells a side), and the gap
    * between the two grids. */
  val GridMm = 74.0
  val GridGapMm = 12.0

  /** The gap between two ships of the fleet row, and the label before
    * the ships. */
  val ShipGapMm = 3.0
  private val FleetLabelMm = 20.0

  // The other parts of a half, from the top.
  private val HeadMm = 7.0
  private val LabelMm = 5.0
  private val PartGapMm = 3.0
  private val RuleMm = 7.0

  /** The measures of a half: the side of a cell (also the cell of the
    * fleet row), the grid, the width of the fleet row (label and ships)
    * and the height of the parts of a half. */
  final case class Layout(cell: Double, gridMm: Double, fleetWidthMm: Double, halfHeightMm: Double)

  def layout(c: SheetConfig): Layout =
    val cell = GridMm / (c.board + 1)
    Layout(cell, GridMm, FleetLabelMm + shipsWidth(c, cell),
      HeadMm + LabelMm + GridMm + PartGapMm + cell + PartGapMm + RuleMm)

  private def shipsWidth(c: SheetConfig, cell: Double): Double =
    fleetOf(c).sum * cell + (c.ships - 1) * ShipGapMm

  // ---------- workbook ----------

  /** The workbook row label, for example "10×10 · Ships: 10" or
    * "6×6 · Ships: 3 · placed". */
  def tokenSummary(token: String): Strings => String =
    val c = decodeConfig(token)
    str =>
      val f = str.offline.battleships.form
      s"${c.board}×${c.board} · ${f.ships}: ${c.ships}" + (if c.placed then s" · ${f.placedShort}" else "")

  // ---------- body ----------

  private def num(d: Double): String = f"$d%.2f"

  private val Letters = "ABCDEFGHIJ"

  /** A ship shape: a rounded box over `len` cells (across), with thin
    * lines between the cells, at (x, y) in mm. */
  private def shipShape(x: Double, y: Double, len: Int, across: Boolean, cell: Double, extra: String): SvgElement =
    val inset = cell * 0.12
    val (w, h) = if across then (len * cell, cell) else (cell, len * cell)
    svg.g(
      svg.cls := extra,
      svg.rect(
        svg.cls := "bss-ship__hull",
        svg.x := num(x + inset), svg.y := num(y + inset),
        svg.width := num(w - 2 * inset), svg.height := num(h - 2 * inset),
        svg.rx := num(cell * 0.35)
      ),
      (1 until len).map { i =>
        if across then svg.line(svg.cls := "bss-ship__seam", svg.x1 := num(x + i * cell), svg.y1 := num(y + inset),
          svg.x2 := num(x + i * cell), svg.y2 := num(y + h - inset))
        else svg.line(svg.cls := "bss-ship__seam", svg.x1 := num(x + inset), svg.y1 := num(y + i * cell),
          svg.x2 := num(x + w - inset), svg.y2 := num(y + i * cell))
      }
    )

  /** A grid with letters across and numbers down; `fleet` draws ships on
    * it (only on the own grid). */
  private def grid(c: SheetConfig, kind: String, fleet: Option[Fleet]): SvgElement =
    val n = c.board
    val cell = GridMm / (n + 1)
    def label(x: Double, y: Double, text: String) =
      svg.text(svg.cls := "bss-grid__coord", svg.x := num(x), svg.y := num(y), svg.fontSize := num(cell * 0.5), text)
    def ship(sh: Ship) =
      val (x0, y0) = (sh.cells.map(_.x).min, sh.cells.map(_.y).min)
      val across = sh.cells.map(_.y).size == 1
      shipShape(cell * (x0 + 1), cell * (y0 + 1), sh.cells.size, across, cell, "bss-ship")
    svg.svg(
      svg.cls := s"bss-grid bss-grid--$kind",
      svg.viewBox := s"0 0 ${num(GridMm)} ${num(GridMm)}",
      svg.style := s"width: ${num(GridMm)}mm;",
      (0 until n).map(i => label(cell * (i + 1.5), cell * 0.5, Letters.charAt(i).toString)),
      (0 until n).map(i => label(cell * 0.5, cell * (i + 1.5), (i + 1).toString)),
      // The ships first: the grid lines go over them, so that each square
      // of a ship shows.
      fleet.toList.flatMap(_.ships.map(ship)),
      (1 until n).flatMap { i =>
        val p = cell * (i + 1)
        List(
          svg.line(svg.cls := "bss-grid__line", svg.x1 := num(p), svg.y1 := num(cell), svg.x2 := num(p), svg.y2 := num(GridMm)),
          svg.line(svg.cls := "bss-grid__line", svg.x1 := num(cell), svg.y1 := num(p), svg.x2 := num(GridMm), svg.y2 := num(p))
        )
      },
      svg.rect(svg.cls := "bss-grid__frame", svg.x := num(cell), svg.y := num(cell),
        svg.width := num(GridMm - cell), svg.height := num(GridMm - cell))
    )

  /** The fleet row: the ships of the recipe, at the cell size of the grid. */
  private def fleetRow(c: SheetConfig): HtmlElement =
    val cell = GridMm / (c.board + 1)
    val width = shipsWidth(c, cell)
    val xs = fleetOf(c).scanLeft(0.0)((x, len) => x + len * cell + ShipGapMm)
    div(
      cls := "bss-fleet",
      styleAttr := s"height: ${num(cell)}mm;",
      span(cls := "bss-fleet__label", styleAttr := s"width: ${num(FleetLabelMm)}mm;", child.text <-- s(_.offline.battleships.form.ships)),
      svg.svg(
        svg.cls := "bss-fleet__ships",
        svg.viewBox := s"0 0 ${num(width)} ${num(cell)}",
        svg.style := s"width: ${num(width)}mm;",
        fleetOf(c).zip(xs).map((len, x) => shipShape(x, 0, len, across = true, cell, "bss-fleet-ship"))
      )
    )

  private def board(c: SheetConfig, kind: String, label: Strings => String, fleet: Option[Fleet]): HtmlElement =
    div(
      cls := "bss-board",
      div(cls := "bss-board__label", styleAttr := s"height: ${num(LabelMm)}mm;", child.text <-- s(label)),
      grid(c, kind, fleet)
    )

  private def half(c: SheetConfig, player: Int, fleet: Option[Fleet]): HtmlElement =
    div(
      cls := s"bss-half bss-half--p$player",
      styleAttr := s"height: ${num(HalfMm)}mm;",
      div(
        cls := "bss-head",
        styleAttr := s"height: ${num(HeadMm)}mm;",
        span(cls := "bss-head__player", child.text <-- AppState.strings.map(Player.labelOf(player, _)))
      ),
      div(
        cls := "bss-boards",
        styleAttr := s"gap: ${num(GridGapMm)}mm;",
        board(c, "own", _.offline.battleships.ownLabel, fleet),
        board(c, "enemy", _.offline.battleships.enemyLabel, None)
      ),
      fleetRow(c).amend(marginTop := s"${num(PartGapMm)}mm"),
      div(
        cls := "bss-rule",
        styleAttr := s"height: ${num(RuleMm)}mm; margin-top: ${num(PartGapMm)}mm;",
        child.text <-- s(_.offline.battleships.sheetRule)
      )
    )

  def body(c: SheetConfig, sheet: Sheet): HtmlElement =
    div(
      cls := s"bss-page bss-page--s${c.board}",
      half(c, 1, sheet.fleets.map(_._1)),
      div(cls := "bss-cut", styleAttr := s"height: ${num(CutMm)}mm;"),
      half(c, 2, sheet.fleets.map(_._2))
    )

  // ---------- form ----------

  private def form(f: Strings.BattleshipsForm => String): Strings => String = str => f(str.offline.battleships.form)

  private def sheetForm(config: Var[SheetConfig]): HtmlElement =
    SheetBuilder.form(
      SheetBuilder.formRow(form(_.board), SheetBuilder.pills(
        "bs-board", config.signal.map(_.board),
        BoardOptions.map(n => (n, n.toString, Val(s"$n×$n"))),
        n => config.update(withBoard(_, n)))),
      SheetBuilder.formRow(form(_.ships), SheetBuilder.fieldStepper(
        config, "bs-ships", _.ships, _ => MinShips, c => maxShips(c.board), (c, v) => c.copy(ships = v))),
      SheetBuilder.flag(config, "bs-placed", form(_.placed), _.placed, c => c.copy(placed = !c.placed))
    )

  // ---------- sheet builder ----------

  /** Each preset is a board with its full fleet. Hard is the default. */
  val presets: List[SheetBuilder.Preset[SheetConfig]] = List(
    SheetBuilder.Preset("easy", form(_.presetEasy), SheetConfig(6, 5, placed = false)),
    SheetBuilder.Preset("medium", form(_.presetMedium), SheetConfig(8, 7, placed = false)),
    SheetBuilder.Preset("hard", form(_.presetHard), defaultConfig)
  )

  lazy val sheetSpec: SheetBuilder.Spec[SheetConfig, Sheet] = SheetBuilder.Spec(
    testIdPrefix = "bs",
    presets = presets,
    // A preset sets the board and the ships; it keeps "ships already placed".
    applyPreset = (current, preset) => preset.copy(placed = current.placed),
    encode = encodeConfig,
    decode = decodeConfig,
    title = _ => _.offline.battleships.printTitle,
    pagesOf = (c, n, seed, _) => sheetPages(c, n, seed),
    body = body,
    form = sheetForm,
    newLabel = form(_.newPlacement),
    // Without placed ships, the pages have no random part.
    seeded = _.placed,
    // Only black and grey lines: no black-and-white switch.
    colour = false
  )
