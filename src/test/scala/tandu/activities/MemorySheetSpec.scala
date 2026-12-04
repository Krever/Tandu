package tandu.activities

import org.scalatest.funsuite.AnyFunSuite

class MemorySheetSpec extends AnyFunSuite:
  import MemorySheet.*

  private def preset(id: String) = sheetPresets.find(_.presetId == id).get.config
  private val eps = 1e-9

  // ---------- recipe and codec ----------

  test("presets and their tokens") {
    val _ = assert(sheetPresets.map(_.presetId) == List("easy", "medium", "hard"))
    val _ = assert(preset("easy") == SheetConfig(6, back = false))
    val _ = assert(preset("medium") == SheetConfig(12, back = false))
    val _ = assert(preset("hard") == SheetConfig(24, back = false))
    val _ = assert(sheetPresets.map(p => encodeConfig(p.config)) == List("n6", "n12", "n24"))
    assert(encodeConfig(SheetConfig(12, back = true)) == "n12.back")
  }

  test("codec: every recipe round trips") {
    for p <- MinPairs to MaxPairs; b <- List(false, true) do
      val c = SheetConfig(p, b)
      val _ = assert(decodeConfig(encodeConfig(c)) == c, c)
  }

  test("codec: tolerant of order, bad parts and numbers out of range") {
    val _ = assert(decodeConfig("") == SheetConfig(6, back = false))
    val _ = assert(decodeConfig("back.n8") == SheetConfig(8, back = true))
    val _ = assert(decodeConfig("n99") == SheetConfig(24, back = false))
    val _ = assert(decodeConfig("n0") == SheetConfig(4, back = false))
    val _ = assert(decodeConfig("nX.zz") == SheetConfig(6, back = false))
    assert(decodeConfig("n12.back.p3") == SheetConfig(12, back = true))
  }

  // ---------- grid ----------

  test("grid: every pairs value holds its cards, and the square cards fit the page") {
    for p <- MinPairs to MaxPairs do
      val g = grid(p)
      val _ = assert(g.cols * g.rows >= 2 * p, p)
      val _ = assert(g.cols * g.rows - 2 * p < g.cols, p) // no empty row
      val _ = assert(g.width <= GridWidthMm + eps, p)
      val _ = assert(g.height <= GridHeightMm + eps, p)
  }

  test("grid: fewer pairs never give smaller cards") {
    for p <- MinPairs until MaxPairs do
      val _ = assert(grid(p).side >= grid(p + 1).side, p)
  }

  test("grid: the presets") {
    val _ = assert(grid(6) == Grid(3, 4, 59.0))
    val _ = assert(grid(24) == Grid(6, 8, 29.5))
    assert(grid(12).cols == 4 && grid(12).rows == 6)
  }

  test("the back mirrors the front, left to right") {
    for p <- MinPairs to MaxPairs do
      val g = grid(p)
      val n = 2 * p
      val front = cells(g, n, mirrored = false)
      val back = cells(g, n, mirrored = true)
      val _ = assert(front.size == n && back.size == n)
      for k <- 0 until n do
        val ((x, y), (bx, by)) = (front(k), back(k))
        val _ = assert(math.abs(by - y) < eps, (p, k))
        val _ = assert(math.abs(bx - (g.width - x - g.side)) < eps, (p, k))
      // In a full row, card i of the front is where card cols − 1 − i of the back is.
      for r <- 0 until n / g.cols; i <- 0 until g.cols do
        val _ = assert(math.abs(front(r * g.cols + i)._1 - back(r * g.cols + g.cols - 1 - i)._1) < eps, (p, r, i))
  }

  // ---------- decks and pages ----------

  test("a deck has `pairs` distinct pictures, each twice") {
    for p <- List(4, 6, 12, 24); deck <- decks(p, 3, 7L) do
      val _ = assert(deck.size == 2 * p, p)
      val _ = assert(deck.groupBy(identity).values.forall(_.size == 2), p)
      val _ = assert(deck.distinct.size == p, p)
      val _ = assert(deck.forall(Memory.Emojis.contains), p)
  }

  test("the decks of one sheet do not repeat a picture while the pool lasts") {
    val sets = decks(12, 4, 9L).map(_.toSet)
    for i <- sets.indices; j <- sets.indices if i < j do
      val _ = assert((sets(i) intersect sets(j)).isEmpty, (i, j))
  }

  test("the pictures are shuffled on the page") {
    // Pairs side by side on every deck would mean no shuffle.
    val ds = decks(12, 3, 5L)
    assert(!ds.forall(d => d.grouped(2).forall(pr => pr(0) == pr(1))))
  }

  test("pages do not change when pages are added; a back page follows each card page") {
    val front = SheetConfig(12, back = false)
    val _ = assert(sheetPages(front, 2, 3L).toVector == sheetPages(front, 5, 3L).take(2).toVector)
    val withBack = SheetConfig(6, back = true)
    val two = sheetPages(withBack, 2, 3L).toVector
    val _ = assert(two.size == 4)
    val _ = assert(two.map(_.isInstanceOf[MemoryPage.Cards]) == Vector(true, false, true, false))
    val _ = assert(two.collect { case MemoryPage.Backs => 1 }.size == 2)
    assert(sheetPages(withBack, 3, 3L).take(4).toVector == two)
  }

  // ---------- back pattern ----------

  test("the back ink covers at most 15% of each card") {
    import BackPattern.*
    for p <- MinPairs to MaxPairs do
      val s = grid(p).side
      val c = coverage(s)
      // The hatch covers the whole card, also under the mark.
      val hatch = 2 * WidthMm / SpacingMm * s * s
      val mark = 2 * math.Pi * (outerR(s) + innerR(s)) * MarkWidthMm
      val _ = assert(math.abs(c - (hatch + mark) / (s * s)) < 1e-12, p)
      val _ = assert(c <= 0.15, (p, c))
      val _ = assert(c > 0.08, (p, c))
  }
