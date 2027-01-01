package tandu.prints

import org.scalatest.funsuite.AnyFunSuite

class RollAndDrawSheetSpec extends AnyFunSuite:
  import RollAndDrawSheet.*

  // ---------- codec ----------

  test("codec: every theme round trips") {
    for t <- Theme.values do
      val _ = assert(decodeConfig(encodeConfig(SheetConfig(t))) == SheetConfig(t), t)
  }

  test("codec: tokens, and bad or missing parts give the default") {
    val _ = assert(encodeConfig(defaultConfig) == "monster")
    val _ = assert(decodeConfig("") == defaultConfig)
    val _ = assert(decodeConfig("zzz") == defaultConfig)
    assert(decodeConfig("p3.alien") == SheetConfig(Theme.Alien))
  }

  // ---------- parts ----------

  test("parts: each theme has at least 6 parts for each row") {
    for t <- Theme.values; r <- Row.values do
      val _ = assert(poolOf(t, r).size >= Faces, s"$t $r")
  }

  test("parts: each part has a known theme letter and at least one shape") {
    for r <- Row.values; p <- partsOf(r) do
      val _ = assert(p.themes.nonEmpty && p.themes.forall("mra".contains(_)), p)
      val _ = assert(p.shapes.nonEmpty, p)
      val _ = assert(p.shapes.forall(sh => Set("path", "circle", "ellipse", "rect").contains(sh.tag)), p)
  }

  // ---------- pages ----------

  test("pages: each row has 6 different parts of the theme, in the order of the rows") {
    for t <- Theme.values; chart <- sheetPages(SheetConfig(t), 5, 42L) do
      val _ = assert(chart.rows.map(_._1) == Row.values.toVector)
      for (r, parts) <- chart.rows do
        val _ = assert(parts.size == Faces, s"$t $r")
        val _ = assert(parts.distinct.size == Faces, s"$t $r")
        val _ = assert(parts.forall(p => poolOf(t, r).contains(p)), s"$t $r")
  }

  test("pages: the same seed gives the same pages; more pages do not change the first ones") {
    val c = SheetConfig(Theme.Robot)
    val _ = assert(sheetPages(c, 3, 7L) == sheetPages(c, 3, 7L))
    assert(sheetPages(c, 5, 7L).take(3) == sheetPages(c, 3, 7L))
  }

  test("pages: the pages of one print are different, and another seed gives another chart") {
    val c = SheetConfig(Theme.Monster)
    val pages = sheetPages(c, 4, 7L)
    val _ = assert(pages.distinct.size == 4)
    assert(sheetPages(c, 1, 8L) != sheetPages(c, 1, 7L))
  }
