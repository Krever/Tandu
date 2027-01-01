package tandu.activities

import org.scalatest.funsuite.AnyFunSuite

class FourInARowSheetSpec extends AnyFunSuite:
  import FourInARowSheet.*

  private val all: List[SheetConfig] =
    for sz <- Size.values.toList; n <- PerPageOptions yield SheetConfig(sz, n)

  // ---------- codec ----------

  test("codec: every recipe round trips") {
    for c <- all do
      val _ = assert(decodeConfig(encodeConfig(c)) == c, c)
  }

  test("codec: tokens") {
    val _ = assert(encodeConfig(defaultConfig) == "7x6.pp6")
    assert(encodeConfig(SheetConfig(Size.Large, 2)) == "8x7.pp2")
  }

  test("codec: tolerant of order, bad parts and numbers that are not offered") {
    val _ = assert(decodeConfig("") == defaultConfig)
    val _ = assert(decodeConfig("zzz.9x9") == defaultConfig)
    val _ = assert(decodeConfig("pp4.6x5") == SheetConfig(Size.Small, 4))
    val _ = assert(decodeConfig("pp5") == SheetConfig(Size.Classic, 4))
    assert(decodeConfig("pp20.p3") == SheetConfig(Size.Classic, 6))
  }

  // ---------- layout ----------

  test("layout: all boards fit the area, and the circles are large enough to draw in") {
    for c <- all do
      val l = layout(c)
      val (w, h) = boardCells(c.size)
      val _ = assert(l.cols * l.rows >= c.perPage, c)
      val _ = assert(l.cols * w * l.cell + (l.cols - 1) * 8 <= AreaWidthMm + 1e-9, c)
      val _ = assert(l.rows * h * l.cell + (l.rows - 1) * 8 <= AreaHeightMm + 1e-9, c)
      // A circle is 0.84 of a cell: at least 6.5 mm wide, room for an X or an O.
      val _ = assert(l.cell * 0.84 >= 6.5, c)
  }

  test("layout: 2 boards in one column, else 2 columns") {
    val _ = assert(layout(SheetConfig(Size.Classic, 2)).cols == 1)
    val _ = assert(layout(SheetConfig(Size.Classic, 4)) .cols == 2)
    assert(layout(SheetConfig(Size.Classic, 6)).rows == 3)
  }

  test("workbook label") {
    assert(tokenSummary("8x7.pp4")(tandu.i18n.Strings.en) == "Four in a Row · 8×7 · 4 boards")
  }
