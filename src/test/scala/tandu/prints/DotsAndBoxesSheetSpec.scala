package tandu.prints

import org.scalatest.funsuite.AnyFunSuite

class DotsAndBoxesSheetSpec extends AnyFunSuite:
  import DotsAndBoxesSheet.*

  private val all: List[SheetConfig] = Size.values.toList.map(SheetConfig(_))

  // ---------- codec ----------

  test("codec: every recipe round trips") {
    for c <- all do
      val _ = assert(decodeConfig(encodeConfig(c)) == c, c)
  }

  test("codec: tokens") {
    val _ = assert(encodeConfig(defaultConfig) == "7x7")
    assert(encodeConfig(SheetConfig(Size.Small)) == "5x5")
  }

  test("codec: a bad or missing size gives the default; other tokens are ignored") {
    val _ = assert(decodeConfig("") == defaultConfig)
    val _ = assert(decodeConfig("zzz.6x6") == defaultConfig)
    assert(decodeConfig("p3.9x9") == SheetConfig(Size.Large))
  }

  // ---------- layout ----------

  test("layout: all boards fit the area; the boxes are large enough to write in") {
    for sz <- Size.values do
      val l = layout(sz)
      val w = boardCells(sz)
      val _ = assert(l.cols * l.rows >= sz.perPage, sz)
      val _ = assert(l.cols * w * l.cell + (l.cols - 1) * GapMm <= AreaWidthMm + 1e-9, sz)
      val _ = assert(l.rows * w * l.cell + (l.rows - 1) * GapMm <= AreaHeightMm + 1e-9, sz)
      // Room for a child's initial in a box.
      val _ = assert(l.cell >= 10, sz)
  }

  test("layout: 4 boards in 2 columns and 2 rows; the large board alone") {
    for sz <- List(Size.Small, Size.Medium) do
      val _ = assert(layout(sz).cols == 2 && layout(sz).rows == 2, sz)
    assert(layout(Size.Large).cols == 1 && layout(Size.Large).rows == 1)
  }

  test("workbook label") {
    assert(tokenSummary("5x5")(tandu.i18n.Strings.en) == "Dots and boxes · 5×5 · 4 boards")
  }
