package tandu.prints

import org.scalatest.funsuite.AnyFunSuite

class PaperSoccerSheetSpec extends AnyFunSuite:
  import PaperSoccerSheet.*

  test("codec: every recipe round trips; a bad size gives the default") {
    for sz <- Size.values do
      val _ = assert(decodeConfig(encodeConfig(SheetConfig(sz))) == SheetConfig(sz), sz)
    val _ = assert(encodeConfig(defaultConfig) == "8x10")
    val _ = assert(decodeConfig("") == defaultConfig)
    assert(decodeConfig("zz.p2.6x8") == SheetConfig(Size.Small))
  }

  test("the field: even sides, so the centre is a dot; 3 dots across each goal") {
    for sz <- Size.values do
      val _ = assert(sz.w % 2 == 0 && sz.h % 2 == 0, sz)
      val d = dots(sz)
      val _ = assert(d.size == (sz.w + 1) * (sz.h + 1) + 6, sz)
      val _ = assert(d.contains((sz.w / 2, sz.h / 2)), sz)
      val _ = assert(d.count(_._2 == -1) == 3 && d.count(_._2 == sz.h + 1) == 3, sz)
      assert(d.distinct.size == d.size, sz)
  }

  test("layout: all fields fit the area; the squares are large enough to draw in") {
    for sz <- Size.values do
      val l = layout(sz)
      val (w, h) = boardCells(sz)
      val _ = assert(l.cols * l.rows >= sz.perPage, sz)
      val _ = assert(l.cols * w * l.cell + (l.cols - 1) * GapMm <= AreaWidthMm + 1e-9, sz)
      val _ = assert(l.rows * h * l.cell + (l.rows - 1) * GapMm <= AreaHeightMm + 1e-9, sz)
      assert(l.cell >= 7.5, sz)
  }

  test("workbook label") {
    assert(tokenSummary("6x8")(tandu.i18n.Strings.en) == "Paper soccer · 6×8 · 4 boards")
  }

  test("workbook label: the plural of boards (Polish: 1 plansza, 4 plansze, 6 plansz)") {
    val pl = tandu.i18n.Strings.pl
    val _ = assert(tokenSummary("6x8")(pl) == "Piłkarzyki · 6×8 · 4 plansze")
    val _ = assert(DotsAndBoxesSheet.tokenSummary("9x9")(pl) == "Kropki i kwadraty · 9×9 · 1 plansza")
    val _ = assert(tandu.activities.FourInARowSheet.tokenSummary("7x6.pp6")(pl).endsWith(" · 7×6 · 6 plansz"))
    assert(DotsAndBoxesSheet.tokenSummary("9x9")(tandu.i18n.Strings.en).endsWith(" · 9×9 · 1 board"))
  }
