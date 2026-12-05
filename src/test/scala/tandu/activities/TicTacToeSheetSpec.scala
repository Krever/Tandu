package tandu.activities

import org.scalatest.funsuite.AnyFunSuite
import tandu.i18n.Lang
import tandu.ui.SheetBuilder

class TicTacToeSheetSpec extends AnyFunSuite:
  import TicTacToeSheet.*
  import TicTacToeSheet.Game.*

  private val all: List[SheetConfig] =
    for g <- Game.values.toList; pp <- PerPageOptions; s <- SizeOptions yield SheetConfig(g, pp, s)

  // ---------- codec ----------

  test("codec: every recipe round trips, the hidden field too") {
    for c <- all do
      val _ = assert(decodeConfig(encodeConfig(c)) == c, c)
  }

  test("codec: tokens") {
    val _ = assert(defaultConfig == SheetConfig(TicTacToe, 20, 10))
    val _ = assert(encodeConfig(defaultConfig) == "ttt.pp20.s10")
    assert(encodeConfig(SheetConfig(Gomoku, 6, 15)) == "gomoku.pp6.s15")
  }

  test("codec: tolerant of order, bad parts and numbers that are not offered") {
    val _ = assert(decodeConfig("") == defaultConfig)
    val _ = assert(decodeConfig("zzz") == defaultConfig)
    val _ = assert(decodeConfig("s15.gomoku") == SheetConfig(Gomoku, 20, 15))
    val _ = assert(decodeConfig("pp7").perPage == 6)
    val _ = assert(decodeConfig("pp16").perPage == 12)
    val _ = assert(decodeConfig("pp99").perPage == 20)
    val _ = assert(decodeConfig("ppX").perPage == 20)
    val _ = assert(decodeConfig("s99").size == 15)
    val _ = assert(decodeConfig("s0").size == 10)
    assert(decodeConfig("ttt.pp12.s10.p3") == SheetConfig(TicTacToe, 12, 10))
  }

  // ---------- layout ----------

  test("layout: every recipe fits the page body") {
    for c <- all do
      val l = layout(c)
      val _ = assert(l.cols * l.side + (l.cols - 1) * l.gap <= AreaWidthMm, c)
      val _ = assert(l.rows * l.side + (l.rows - 1) * l.gap <= AreaHeightMm, c)
  }

  test("layout: boards on a page and their sides") {
    def of(c: SheetConfig) = { val l = layout(c); (l.cols * l.rows, l.side) }
    val _ = assert(of(SheetConfig(TicTacToe, 6, 10)) == (6, 71.0))
    val _ = assert(of(SheetConfig(TicTacToe, 12, 10)) == (12, 51.0))
    val _ = assert(of(SheetConfig(TicTacToe, 20, 10)) == (20, 39.0))
    val _ = assert(of(SheetConfig(Gomoku, 20, 10)) == (2, 110.0))
    assert(of(SheetConfig(Gomoku, 20, 15)) == (1, 180.0))
  }

  // ---------- workbook ----------

  test("old workbook rows map to the stated recipes") {
    val _ = assert(decodeConfig(legacyTokens("tic-tac-toe-grids")) == SheetConfig(TicTacToe, 20, 10))
    val _ = assert(decodeConfig(legacyTokens("gomoku-grids")) == SheetConfig(Gomoku, 20, 10))
    assert(legacyTokens.size == 2)
  }

  // ---------- sheet builder ----------

  test("the spec: n pages, no presets row, no New button") {
    val _ = assert(sheetSpec.pagesOf(defaultConfig, 3, 1L, Lang.En).size == 3)
    val _ = assert(sheetSpec.presets.map(_.config) == List(defaultConfig))
    val _ = assert(!SheetBuilder.showsPresets(sheetSpec))
    assert(!sheetSpec.seeded(defaultConfig))
  }
