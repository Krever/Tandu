package tandu.activities

import org.scalatest.funsuite.AnyFunSuite
import tandu.i18n.Lang

import scala.util.Random

class MathPuzzlesSpec extends AnyFunSuite:
  import MathSums.{Ranges, Sum}
  import MathPuzzles.*

  /** Every (range, crossing) the sheet can ask for: crossing only above 10. */
  private val settings: Seq[(Int, Boolean)] =
    Ranges.flatMap(r => if r == 10 then Seq((r, false)) else Seq((r, false), (r, true)))

  private def inRange(s: Sum, range: Int): Boolean =
    s.a >= 1 && s.b >= 1 && s.a <= range && s.b <= range && s.value >= 1 && s.value <= range

  // ---------- practice ----------

  test("practice: 16 picture rows at 10 with pictures, 36 number rows otherwise; answers in range, no negatives") {
    for seed <- 1 to 100 do
      val pics = practice(10, crossing = false, pictures = true, new Random(seed))
      val _ = assert(pics.size == 16)
      val _ = assert(pics.forall {
        case Row.Count(_, n)          => n >= 1 && n <= 10
        case Row.PicAdd(_, a, b)      => a >= 1 && b >= 1 && a + b <= 10
        case Row.TakeAway(_, t, r)    => r >= 1 && r < t && t <= 10
        case _                        => false
      }, seed)
      for (range, crossing) <- settings do
        val rows = practice(range, crossing, pictures = false, new Random(seed))
        val _ = assert(rows.size == 36)
        val _ = assert(rows.forall {
          case Row.Calc(s)       => inRange(s, range)
          case Row.Missing(s)    => inRange(s, range)
          case Row.Compare(a, b) => a >= 1 && b >= 1 && a <= range && b <= range
          case _                 => false
        }, s"$range $seed")
  }

  test("practice: crossing off never crosses (Calc and Missing)") {
    for range <- Ranges; seed <- 1 to 100 do
      val rows = practice(range, crossing = false, pictures = false, new Random(seed))
      assert(!rows.exists {
        case Row.Calc(s)    => s.crosses
        case Row.Missing(s) => s.crosses
        case _              => false
      }, s"$range $seed")
  }

  test("practice: pictures are ignored above 10") {
    assert(practice(20, crossing = false, pictures = true, new Random(1)).size == 36)
  }

  // ---------- secret word ----------

  private def bank(lang: Lang): Set[String] = WordBank.forLang(lang).map(WordSearch.normalize).toSet

  test("secret word: 4 different words of 4..7 letters from the bank of the language; sums match the key") {
    for lang <- List(Lang.En, Lang.Pl, Lang.De); (range, crossing) <- settings; seed <- 1 to 30 do
      val words = secretWords(range, crossing, lang, new Random(seed))
      val _ = assert(words.size == 4 && words.map(_.word).distinct.size == 4)
      for w <- words do
        val clue = s"$lang $range $seed ${w.word}"
        val _ = assert(bank(lang)(w.word), clue)
        val _ = assert(w.word.length >= 4 && w.word.length <= 7, clue)
        val _ = assert(w.word.forall(c => c.isLetter && c.isUpper), clue)
        val key = w.key.map(_.swap).toMap
        val _ = assert(w.key.map(_._1).distinct.size == w.key.size, clue)
        val _ = assert(w.key.map(_._2).distinct.size == w.key.size, clue)
        val _ = assert(w.key.map(_._1) == w.key.map(_._1).sorted, clue)
        val _ = assert(w.sums.size == w.word.length, clue)
        val _ = assert(w.word.zip(w.sums).forall((c, s) => key.get(c).contains(s.value) && inRange(s, range)), clue)
        val _ = assert(crossing || !w.sums.exists(_.crosses), clue)
        assert(w.key.exists((_, c) => !w.word.contains(c)), s"decoy: $clue")
  }

  // ---------- math maze ----------

  private def key(a: Int, b: Int) = if a < b then (a, b) else (b, a)

  /** Cells reached from `from` through `open` passages, with their path length. */
  private def bfs(n: Int, cols: Int, open: Set[(Int, Int)], from: Int): Map[Int, Int] =
    var dist = Map(from -> 0)
    var front = List(from)
    while front.nonEmpty do
      val next = (for c <- front; d <- List(c - cols, c + cols, c - 1, c + 1)
        if d >= 0 && d < n && open(key(c, d)) && !dist.contains(d) yield (c, d)).distinctBy(_._2)
      dist ++= next.map((c, d) => d -> (dist(c) + 1))
      front = next.map(_._2)
    dist

  private def checkMaze(m: GateMaze, pictures: Boolean, clue: String): Unit =
    val n = m.rows * m.cols
    val _ = assert((m.rows, m.cols) == (if pictures then (6, 5) else (8, 7)), clue)
    // Passages join neighbour cells only.
    val _ = assert(m.passages.forall((a, b) => a < b && (b == a + m.cols || (b == a + 1 && b % m.cols != 0))), clue)
    val _ = assert(m.gates.size == 14 && m.gates.map(g => (g.a, g.b)).distinct.size == 14, clue)
    val _ = assert(m.gates.forall(g => m.passages((g.a, g.b))), clue)
    val (open, shut) = m.gates.partition(_.value == m.target)
    val _ = assert(open.size == 7 && shut.size == 7, clue)
    val _ = assert(shut.forall(g => (g.value - m.target).abs <= 2 && g.value >= 1), clue)
    // With the shut gates closed, the maze is a tree: one way between two cells.
    val walk = m.passages -- shut.map(g => (g.a, g.b))
    val _ = assert(walk.size == n - 1 && bfs(n, m.cols, walk, 0).size == n, clue)
    // The route: START to the flag through walkable passages; 5 open gates on it.
    val _ = assert(m.route.head == 0 && m.route.last == n - 1 && m.route.distinct.size == m.route.size, clue)
    val steps = m.route.sliding(2).map(p => key(p(0), p(1))).toSet
    val _ = assert(steps.subsetOf(walk), clue)
    val _ = assert(open.count(g => steps((g.a, g.b))) == 5, clue)
    // Found by looking only (all gates open), the shortest way goes through a shut gate.
    val _ = assert(bfs(n, m.cols, m.passages, 0)(n - 1) < m.route.size - 1, clue)

  test("math maze: open gates make the target, shut gates are near misses; one route; a looks-only route hits a shut gate") {
    for (range, crossing) <- settings; seed <- 1 to 100 do
      val m = gateMaze(range, crossing, pictures = false, new Random(seed))
      val clue = s"$range $crossing $seed"
      checkMaze(m, pictures = false, clue)
      val sums = m.gates.map(_.face).collect { case Face.Calc(s) => s }
      val _ = assert(sums.size == m.gates.size && m.gates.zip(sums).forall((g, s) => s.value == g.value && inRange(s, range)), clue)
      assert(crossing || !sums.exists(_.crosses), clue)
  }

  test("math maze with pictures: 6 × 5, things at scattered spots in each gate") {
    for seed <- 1 to 100 do
      val m = gateMaze(10, crossing = false, pictures = true, new Random(seed))
      checkMaze(m, pictures = true, s"$seed")
      for g <- m.gates do
        val spots = g.face match
          case Face.Things(_, spots) => spots
          case f                     => fail(s"$seed: $f")
        val _ = assert(g.value >= 1 && g.value <= 10, seed)
        val _ = assert(spots.size == g.value && spots.forall((x, y) => x >= 5 && x <= 95 && y >= 5 && y <= 95), seed)
        assert(spots.combinations(2).forall(p =>
          (p(0)._1 - p(1)._1).abs >= 12 || (p(0)._2 - p(1)._2).abs >= 20), seed)
  }

  test("math maze: a page in < 30 ms") {
    for (range, crossing) <- settings do
      val rng = new Random(5)
      val _ = gateMaze(range, crossing, pictures = false, rng) // warm up
      val t0 = System.nanoTime()
      val _ = gateMaze(range, crossing, pictures = false, rng)
      assert((System.nanoTime() - t0) / 1e6 < 30, s"$range $crossing")
  }

  // ---------- number pyramids ----------

  /** (brick, left under it, right under it) for every brick above the base. */
  private def triangles(p: Pyramid): Seq[((Int, Int), (Int, Int), (Int, Int))] =
    for y <- 0 until p.bricks.size - 1; x <- 0 to y yield ((y, x), (y + 1, x), (y + 1, x + 1))

  private def at(p: Pyramid, c: (Int, Int)) = p.bricks(c._1)(c._2)
  private def isGiven(p: Pyramid, c: (Int, Int)) = p.shown(c._1)(c._2)

  test("pyramid: every brick is the sum of the two under it; bricks ≥ 1; top in [range/2, range]") {
    for (range, crossing) <- settings; seed <- 1 to 200 do
      val p = pyramid(range, crossing, new Random(seed))
      val clue = s"$range $crossing $seed"
      val _ = assert(p.bricks.size == (if range == 10 then 3 else 4), clue)
      val _ = assert(p.bricks.zipWithIndex.forall((row, y) => row.size == y + 1), clue)
      val _ = assert(triangles(p).forall((t, l, r) => at(p, t) == at(p, l) + at(p, r)), clue)
      val _ = assert(p.bricks.flatten.forall(_ >= 1), clue)
      assert(p.bricks(0)(0) <= range && p.bricks(0)(0) * 2 >= range, clue)
  }

  test("pyramid: solvable brick by brick, at least one blank under a given brick") {
    for (range, crossing) <- settings; seed <- 1 to 200 do
      val p = pyramid(range, crossing, new Random(seed))
      val clue = s"$range $crossing $seed"
      val _ = assert(solvable(p.shown), clue)
      val _ = assert(p.shown.flatten.contains(false), clue)
      assert(triangles(p).exists((t, l, r) => isGiven(p, t) && (!isGiven(p, l) || !isGiven(p, r))), clue)
  }

  test("pyramid: crossing off → no brick sum crosses; on → a brick sum with a blank brick crosses") {
    for (range, crossing) <- settings; seed <- 1 to 200 do
      val p = pyramid(range, crossing, new Random(seed))
      val clue = s"$range $crossing $seed"
      val crossingSums = triangles(p).filter((_, l, r) => Sum(at(p, l), true, at(p, r)).crosses)
      if !crossing then assert(crossingSums.isEmpty, clue)
      else assert(crossingSums.exists((t, l, r) => List(t, l, r).exists(c => !isGiven(p, c))), clue)
  }

  test("solvable: a pyramid with only the top given cannot be solved") {
    val p = Pyramid(Vector(Vector(4), Vector(2, 2), Vector(1, 1, 1)),
      Vector(Vector(true), Vector(false, false), Vector(false, false, false)))
    val _ = assert(!solvable(p.shown))
    assert(solvable(Vector(Vector(false), Vector(false, false), Vector(true, true, true))))
  }

  // ---------- balance scales ----------

  test("scales: both pans weigh the same; missing weight ≥ 1; everything within the range") {
    for (range, crossing) <- settings; seed <- 1 to 200 do
      val scs = scales(range, crossing, new Random(seed))
      val _ = assert(scs.size == 8)
      for sc <- scs do
        val clue = s"$range $crossing $seed $sc"
        val _ = assert(sc.left.sum == sc.right.sum && sc.left.sum <= range, clue)
        val _ = assert((sc.left ++ sc.right).forall(_ >= 1), clue)
        val pan = if sc.missingLeft then sc.left else sc.right
        val _ = assert(sc.answer == pan(sc.missingAt) && sc.answer >= 1, clue)
        assert(sc.computed.forall(s => s.value >= 1 && s.a <= range), clue)
  }

  test("scales: crossing off → no computed sum crosses; on → at least one per scale") {
    for (range, crossing) <- settings; seed <- 1 to 200 do
      for sc <- scales(range, crossing, new Random(seed)) do
        val clue = s"$range $crossing $seed $sc"
        if crossing then assert(sc.computed.exists(_.crosses), clue)
        else assert(!sc.computed.exists(_.crosses), clue)
  }

  test("eight pyramids and eight scales per page in < 30 ms") {
    for (range, crossing) <- settings do
      val rng = new Random(7)
      val _ = (pyramids(range, crossing, rng), scales(range, crossing, rng)) // warm up
      val t0 = System.nanoTime()
      val ps = pyramids(range, crossing, rng)
      val ss = scales(range, crossing, rng)
      val ms = (System.nanoTime() - t0) / 1e6
      val _ = assert(ps.size == 8 && ss.size == 8)
      assert(ms < 30, s"$range $crossing $ms ms")
  }

  // ---------- crossing on: at least half, page by page ----------

  /** Crossing on: at least half of the printed sums whose answer can cross
    * do cross, on every page. */
  private def halfCross(sums: Seq[Sum], range: Int): Boolean =
    val crossable = sums.filter(s => MathSums.canCross(s.value, range))
    crossable.count(_.crosses) * 2 >= crossable.size

  test("crossing on: at least half of the crossable sums cross on every page of every type") {
    for range <- List(20, 100) do
      for seed <- 1 to 100 do
        val m = gateMaze(range, crossing = true, pictures = false, new Random(seed))
        val _ = assert(halfCross(m.gates.map(_.face).collect { case Face.Calc(s) => s }, range), s"maze $range $seed")
        val rows = practice(range, crossing = true, pictures = false, new Random(seed))
        val _ = assert(halfCross(rows.collect { case Row.Calc(s) => s; case Row.Missing(s) => s }, range), s"practice $range $seed")
        val words = secretWords(range, crossing = true, Lang.En, new Random(seed))
        assert(halfCross(words.flatMap(_.sums), range), s"word $range $seed")
  }
