package tandu.activities

import org.scalatest.funsuite.AnyFunSuite
import tandu.activities.battleships.Domain
import tandu.activities.battleships.DomainSpec.problems
import tandu.i18n.{Lang, Strings}
import tandu.ui.SheetBuilder

class BattleshipsSheetSpec extends AnyFunSuite:
  import BattleshipsSheet.*

  private val all: List[SheetConfig] =
    for b <- BoardOptions; n <- MinShips to maxShips(b); p <- List(false, true) yield SheetConfig(b, n, p)

  // ---------- fleets ----------

  test("fleets per board: largest first, ships not longer than half the board") {
    val _ = assert(fleetSizes(6) == List(3, 2, 2, 1, 1))
    val _ = assert(fleetSizes(8) == List(4, 3, 2, 2, 1, 1, 1))
    val _ = assert(fleetSizes(10) == Domain.FleetSizes)
    for b <- BoardOptions do
      val _ = assert(fleetSizes(b) == fleetSizes(b).sortBy(-_), b)
      val _ = assert(fleetSizes(b).max <= b / 2, b)
    assert(fleetOf(SheetConfig(8, 3, false)) == List(4, 3, 2))
  }

  // ---------- codec ----------

  test("codec: every recipe round trips") {
    for c <- all do
      val _ = assert(decodeConfig(encodeConfig(c)) == c, c)
  }

  test("codec: tokens") {
    val _ = assert(defaultConfig == SheetConfig(10, 10, false))
    val _ = assert(encodeConfig(defaultConfig) == "s10.n10")
    assert(encodeConfig(SheetConfig(6, 3, true)) == "s6.n3.placed")
  }

  test("codec: tolerant of order, bad parts and numbers out of range") {
    val _ = assert(decodeConfig("") == defaultConfig)
    val _ = assert(decodeConfig("zzz") == defaultConfig)
    val _ = assert(decodeConfig("s7") == SheetConfig(6, 5, false))
    val _ = assert(decodeConfig("s9") == SheetConfig(8, 7, false))
    val _ = assert(decodeConfig("n99") == SheetConfig(10, 10, false))
    val _ = assert(decodeConfig("n1") == SheetConfig(10, 2, false))
    val _ = assert(decodeConfig("nX.sY") == defaultConfig)
    val _ = assert(decodeConfig("n10.s6") == SheetConfig(6, 5, false))
    assert(decodeConfig("placed.s8.n4.p3") == SheetConfig(8, 4, true))
  }

  test("withBoard clamps the ships and does not restore them") {
    val six = withBoard(defaultConfig, 6)
    val _ = assert(six == SheetConfig(6, 5, false))
    val _ = assert(withBoard(six, 10) == SheetConfig(10, 5, false))
    assert(withBoard(SheetConfig(8, 3, true), 6) == SheetConfig(6, 3, true))
  }

  // ---------- pages ----------

  test("pages: placed fleets fit the recipe, and the two players differ") {
    for c <- all if c.placed; seed <- 1 to 30 do
      for page <- sheetPages(c, 2, seed.toLong) do
        val (p1, p2) = page.fleets.get
        val _ = assert(problems(p1, c.board, fleetOf(c)).isEmpty, (c, seed))
        val _ = assert(problems(p2, c.board, fleetOf(c)).isEmpty, (c, seed))
        val _ = assert(p1.occupied != p2.occupied, (c, seed))
  }

  test("pages: stable for a seed; added pages do not change the first ones") {
    val c = SheetConfig(6, 5, true)
    val _ = assert(sheetPages(c, 3, 42L) == sheetPages(c, 3, 42L))
    val _ = assert(sheetPages(c, 3, 42L).take(2) == sheetPages(c, 2, 42L))
    val _ = assert(sheetPages(c, 2, 42L) != sheetPages(c, 2, 43L))
    assert(sheetPages(defaultConfig, 3, 42L) == IndexedSeq.fill(3)(Sheet(None)))
  }

  // ---------- layout ----------

  test("layout: every recipe fits the page body") {
    val _ = assert(2 * HalfMm + CutMm <= AreaHeightMm)
    for c <- all do
      val l = layout(c)
      val _ = assert(2 * l.gridMm + GridGapMm <= AreaWidthMm, c)
      val _ = assert(l.fleetWidthMm <= AreaWidthMm, c)
      val _ = assert(l.halfHeightMm <= HalfMm, c)
  }

  // ---------- workbook ----------

  test("summary: board, ships and placed") {
    val _ = assert(tokenSummary("s10.n10")(Strings.en) == "10×10 · Ships: 10")
    assert(tokenSummary("s6.n3.placed")(Strings.en) == "6×6 · Ships: 3 · placed")
  }

  // ---------- sheet builder ----------

  test("the spec: three presets, each a board with its full fleet; New only when the ships are placed") {
    val _ = assert(SheetBuilder.showsPresets(sheetSpec))
    val _ = assert(sheetSpec.presets.map(_.presetId) == List("easy", "medium", "hard"))
    val _ = assert(sheetSpec.presets.map(_.config) == List(
      SheetConfig(6, 5, placed = false), SheetConfig(8, 7, placed = false), defaultConfig))
    val _ = assert(sheetSpec.presets.forall(pr => pr.config.ships == maxShips(pr.config.board)))
    val _ = assert(!sheetSpec.seeded(defaultConfig))
    val _ = assert(sheetSpec.seeded(defaultConfig.copy(placed = true)))
    assert(sheetSpec.pagesOf(defaultConfig, 3, 1L, Lang.En).size == 3)
  }

  test("a preset keeps \"ships already placed\"") {
    val placed = SheetConfig(10, 4, placed = true)
    val _ = assert(sheetSpec.applyPreset(placed, sheetSpec.presets.head.config) == SheetConfig(6, 5, placed = true))
    assert(sheetSpec.applyPreset(defaultConfig, sheetSpec.presets.head.config) == SheetConfig(6, 5, placed = false))
  }
