package tandu.activities

import tandu.i18n.Lang

import scala.util.Random

/** The puzzle generators of the math print sheet. Each puzzle checks
  * itself: the tests show that the check holds for every setting. All sums
  * come from [[MathSums]]; at range 10 they never cross a ten. */
object MathPuzzles:
  import MathSums.{Sum, crossingApplies, picturesApply, sums}

  val Emoji: Vector[String] = Vector("🍎", "🐟", "⭐", "🌸", "🐞", "🍓", "🐱", "🎈")

  private def between(lo: Int, hi: Int, rng: Random): Int = lo + rng.nextInt(hi - lo + 1)
  private def pick[A](xs: Vector[A], rng: Random): A = xs(rng.nextInt(xs.size))

  // ---------- practice rows ----------

  enum Row:
    case Count(emoji: String, n: Int)
    case PicAdd(emoji: String, a: Int, b: Int)
    case TakeAway(emoji: String, total: Int, removed: Int)
    case Calc(sum: Sum)
    /** "a ± _ = value": the child writes `b`. */
    case Missing(sum: Sum)
    case Compare(a: Int, b: Int)

    /** A row of things to count (the picture rows). */
    def isPicture: Boolean = this match
      case Count(_, _) | PicAdd(_, _, _) | TakeAway(_, _, _) => true
      case _                                                => false

    def answer: String = this match
      case Count(_, n)           => n.toString
      case PicAdd(_, a, b)       => (a + b).toString
      case TakeAway(_, t, r)     => (t - r).toString
      case Calc(s)               => s.value.toString
      case Missing(s)            => s.b.toString
      case Compare(a, b)         => if a > b then ">" else if a < b then "<" else "="

  val PictureRows = 16
  val NumberRows = 36

  /** Pictures (only at 10): 16 rows of counting, adding two groups and
    * taking away. Numbers: 36 rows of sums, missing numbers and comparing. */
  def practice(range: Int, crossing: Boolean, pictures: Boolean, rng: Random): Vector[Row] =
    if pictures && picturesApply(range) then
      Vector.fill(PictureRows) {
        val e = pick(Emoji, rng)
        rng.nextInt(3) match
          case 0 => Row.Count(e, between(2, 10, rng))
          case 1 =>
            val a = between(1, 9, rng)
            Row.PicAdd(e, a, between(1, 10 - a, rng))
          case _ =>
            val t = between(2, 10, rng)
            Row.TakeAway(e, t, between(1, t - 1, rng))
      }
    else
      val lo = if range == 10 then 2 else 5
      val kinds = Vector.fill(NumberRows)(rng.nextInt(4))
      // Missing numbers need a bigger answer, so both parts are worth finding.
      val answers = kinds.map(k => if k == 1 then between(if range == 10 then 4 else 8, range, rng) else between(lo, range, rng))
      // Sums only for the rows that print one (not for Compare), so the
      // crossing share counts printed sums.
      val withSum = kinds.indices.filter(kinds(_) != 2).toVector
      val ss = withSum.zip(sums(withSum.map(answers), range, crossing, rng)).toMap
      kinds.indices.map { i =>
        kinds(i) match
          case 1 => Row.Missing(ss(i))
          case 2 => Row.Compare(between(1, range, rng), between(1, range, rng))
          case _ => Row.Calc(ss(i))
      }.toVector

  // ---------- secret word ----------

  /** A hidden word: one sum per letter; the key gives a number for each
    * letter of the word and for some decoy letters (sorted by number). */
  final case class Word(word: String, sums: Vector[Sum], key: Vector[(Int, Char)])

  val WordsPerPage = 4
  val MaxDecoys = 5

  def secretWords(range: Int, crossing: Boolean, lang: Lang, rng: Random): Vector[Word] =
    // The word bank of the language, shuffled: words of 4 to 7 letters.
    val bank = WordSearch.wordPool(lang, 7, rng).filter(_.length >= 4)
    val letters = bank.flatten.distinct
    val words = bank.filter(_.distinct.length <= range - 1).take(WordsPerPage)
    val codes = words.map { w =>
      val own = w.distinct.toVector
      val values = rng.shuffle((2 to range).toVector)
      val code = own.zip(values).toMap
      val free = values.drop(own.size)
      val decoys = rng.shuffle(letters.filterNot(own.contains)).take(math.min(MaxDecoys, free.size))
      (code, decoys.zip(free).toMap)
    }
    // One call for the page, so no sum comes twice on it.
    val all = sums(words.zip(codes).flatMap((w, c) => w.map(c._1)), range, crossing, rng)
    val starts = words.scanLeft(0)(_ + _.length)
    words.indices.map { i =>
      val (code, decoys) = codes(i)
      val key = (code ++ decoys).toVector.map(_.swap).sortBy(_._1)
      Word(words(i), all.slice(starts(i), starts(i + 1)), key)
    }.toVector

  // ---------- math maze ----------

  /** What a gate shows: a sum, or things (`emoji`) at `spots` to count
    * ((x, y) in percent of the gate). */
  enum Face:
    case Calc(sum: Sum)
    case Things(emoji: String, spots: Vector[(Int, Int)])

  /** A gate on the passage between cells `a` < `b`. It is open when its
    * value is the target. */
  final case class Gate(a: Int, b: Int, value: Int, face: Face)

  /** A maze of `rows` × `cols` cells (cell `r * cols + c`) from START (top
    * left) to the flag (bottom right). `passages` are the open walls, as
    * (smaller cell, larger cell); some have a gate. `route` is the way
    * from START to the flag through open gates. With `pictures` the gates
    * show things and the cells are bigger. */
  final case class GateMaze(target: Int, rows: Int, cols: Int, passages: Set[(Int, Int)], gates: Vector[Gate], route: Vector[Int], pictures: Boolean)

  val OpenOnRoute = 5
  val OpenInDeadEnds = 2
  val ShutGates = 7
  /** A shut gate joins two cells at least this far apart in the maze, so
    * the loop it makes is a real shortcut. */
  private val MinLoop = 5

  /** `n` spots at random places of a 5 × 3 grid, each moved a little, so
    * no two gates with the same number look the same: the child must
    * count. Spots stay far enough apart that things do not touch. */
  private def scatter(n: Int, rng: Random): Vector[(Int, Int)] =
    val slots = rng.shuffle((for col <- 0 until 5; row <- 0 until 3 yield (col, row)).toVector).take(n)
    slots.map((col, row) => (10 + 20 * col + between(-3, 3, rng), 17 + 33 * row + between(-5, 5, rng)))

  /** A maze (as on the Maze page) with gates. Open gates (the target) sit
    * on the route and in some dead ends; shut gates (target ± 1 or 2) sit
    * on extra passages that make loops. With the shut gates closed there
    * is one way through; a way found by looking only goes through a shut
    * gate, so the child must work out the gates. With pictures (only at
    * 10) the gates show things to count instead of sums. */
  def gateMaze(range: Int, crossing: Boolean, pictures: Boolean, rng: Random): GateMaze =
    val pics = pictures && picturesApply(range)
    val (rows, cols) = if pics then (6, 5) else (8, 7)
    val target = if pics then between(4, 8, rng) else range match
      case 10 => between(6, 10, rng)
      case 20 => between(11, 19, rng)
      case _  => between(30, 95, rng)
    val top = if pics then 10 else range
    val near = Vector(target - 2, target - 1, target + 1, target + 2).filter(v => v >= 1 && v <= top)
    val layout = MazeGraph.RectLayout(rows, cols)
    val n = layout.cellCount

    final case class Try(tree: MazeGraph.Carved, route: Vector[Int], open: Vector[(Int, Int)], loops: Vector[(Int, Int)], ok: Boolean)
    def attempt(): Try =
      val tree = MazeGraph.carve(layout, Maze.Style.Balanced, 0, rng)
      val fromGoal = tree.distancesFrom(layout.goal)
      // Walk down the distances to the goal: the one route of the tree.
      val route = Iterator.iterate(layout.start)(c => layout.neighbours(c).find(d => tree.open(c, d) && fromGoal(d) == fromGoal(c) - 1).get)
        .take(fromGoal(layout.start) + 1).toVector
      val steps = route.sliding(2).map(p => (p(0) min p(1), p(0) max p(1))).toVector
      // One open gate in each fifth of the route.
      val onRoute = (0 until OpenOnRoute).map { i =>
        val (lo, hi) = (i * steps.size / OpenOnRoute, (i + 1) * steps.size / OpenOnRoute)
        steps(lo + rng.nextInt(math.max(1, hi - lo)))
      }.distinct.toVector
      val inDeadEnds = rng.shuffle((tree.passages -- steps).toVector).take(OpenInDeadEnds)
      val walls = for a <- 0 until n; b <- layout.neighbours(a) if a < b && !tree.open(a, b) yield (a, b)
      val loops = rng.shuffle(walls.toVector.filter((a, b) => tree.distancesFrom(a)(b) >= MinLoop)).take(ShutGates)
      val shortest = tree.copy(passages = tree.passages ++ loops).distancesFrom(layout.start)(layout.goal)
      val ok = onRoute.size == OpenOnRoute && inDeadEnds.size == OpenInDeadEnds && loops.size == ShutGates && shortest < steps.size
      Try(tree, route, onRoute ++ inDeadEnds, loops, ok)

    val t = Iterator.continually(attempt()).take(MaxTries).find(_.ok).getOrElse(attempt())
    val placed = (t.open.map(_ -> target) ++ t.loops.map(_ -> pick(near, rng))).sortBy(_._1)
    val gates =
      if pics then placed.map { case ((a, b), v) => Gate(a, b, v, Face.Things(pick(Emoji, rng), scatter(v, rng))) }
      else placed.zip(sums(placed.map(_._2), range, crossing, rng)).map { case (((a, b), v), s) => Gate(a, b, v, Face.Calc(s)) }
    GateMaze(target, rows, cols, t.tree.passages ++ t.loops, gates, t.route, pics)

  // ---------- number pyramids ----------

  /** Row 0 is the top. Each brick is the sum of the two bricks under it.
    * `shown` tells which bricks are printed; the child finds the others. */
  final case class Pyramid(bricks: Vector[Vector[Int]], shown: Vector[Vector[Boolean]])

  val PyramidsPerPage = 8
  private val MaxTries = 2000

  /** The bricks of each triangle: (brick, left under it, right under it). */
  private def triangles(rows: Int): Vector[((Int, Int), (Int, Int), (Int, Int))] =
    (for y <- 0 until rows - 1; x <- 0 to y yield ((y, x), (y + 1, x), (y + 1, x + 1))).toVector

  /** True when the hidden bricks can be found one by one: each time, a
    * triangle with only one unknown brick gives that brick. A pyramid that
    * can be solved like this has one solution. */
  def solvable(shown: Vector[Vector[Boolean]]): Boolean =
    val known = shown.map(_.toArray).toArray
    val tris = triangles(shown.size)
    var changed = true
    while changed do
      changed = false
      for (t, l, r) <- tris do
        val unknown = List(t, l, r).filterNot(c => known(c._1)(c._2))
        if unknown.size == 1 then
          known(unknown.head._1)(unknown.head._2) = true
          changed = true
    known.forall(_.forall(identity))

  /** Hide bricks in a random order while the pyramid stays solvable. */
  private def hide(rows: Int, rng: Random): Vector[Vector[Boolean]] =
    val cells = rng.shuffle((for y <- 0 until rows; x <- 0 to y yield (y, x)).toVector)
    cells.foldLeft(Vector.tabulate(rows)(y => Vector.fill(y + 1)(true))) { (shown, c) =>
      val less = shown.updated(c._1, shown(c._1).updated(c._2, false))
      if solvable(less) then less else shown
    }

  /** 3 rows at 10, 4 rows above; the top is between half the range and the
    * range. Crossing off: no brick sum crosses a ten. On: a brick sum that
    * the child works out crosses a ten. At least one hidden brick is under
    * a shown brick, so the child also subtracts. */
  def pyramid(range: Int, crossing: Boolean, rng: Random): Pyramid =
    val rows = if range == 10 then 3 else 4
    val baseMax = if range == 100 then 15 else 3
    val tris = triangles(rows)
    def build(base: Vector[Int]): Vector[Vector[Int]] =
      Iterator.iterate(base)(row => row.indices.tail.map(i => row(i - 1) + row(i)).toVector)
        .take(rows).toVector.reverse
    def at(b: Vector[Vector[Int]], c: (Int, Int)) = b(c._1)(c._2)
    def crossingTris(b: Vector[Vector[Int]]) = tris.filter((_, l, r) => Sum(at(b, l), true, at(b, r)).crosses)
    def good(b: Vector[Vector[Int]], shown: Vector[Vector[Boolean]]): Boolean =
      def hidden(c: (Int, Int)) = !shown(c._1)(c._2)
      val subtracts = tris.exists((t, l, r) => !hidden(t) && (hidden(l) || hidden(r)))
      val crossOk =
        if crossing then crossingTris(b).exists((t, l, r) => List(t, l, r).exists(hidden))
        else crossingTris(b).isEmpty
      subtracts && crossOk
    val candidates = Iterator.continually(build(Vector.fill(rows)(between(1, baseMax, rng))))
      .take(MaxTries)
      .filter(b => b(0)(0) <= range && b(0)(0) * 2 >= range)
      .filter(b => crossing || crossingTris(b).isEmpty)
    val found = candidates.flatMap(b => Iterator.fill(4)(hide(rows, rng)).find(good(b, _)).map(Pyramid(b, _)))
    found.nextOption().getOrElse(Pyramid(build(Vector.fill(rows)(1)), hide(rows, rng)))

  def pyramids(range: Int, crossing: Boolean, rng: Random): Vector[Pyramid] =
    Vector.fill(PyramidsPerPage)(pyramid(range, crossing, rng))

  // ---------- balance scales ----------

  /** Both pans weigh the same; one weight is missing (`missingAt` in the
    * left pan when `missingLeft`, else in the right pan). */
  final case class Scale(left: Vector[Int], right: Vector[Int], missingLeft: Boolean, missingAt: Int):
    private def missingPan = if missingLeft then left else right
    private def otherPan = if missingLeft then right else left
    def answer: Int = missingPan(missingAt)
    /** The sums the child works out: the other pan's total (when it has two
      * weights), then the total minus the known weight. */
    def computed: Vector[Sum] =
      val total = otherPan.sum
      val known = missingPan.patch(missingAt, Nil, 1).sum
      val panSum = if otherPan.size == 2 then Vector(Sum(otherPan(0), true, otherPan(1))) else Vector.empty
      panSum :+ Sum(total, false, known)

  val ScalesPerPage = 8

  /** One pan holds a weight and the missing weight; the other holds the
    * total or two weights. Crossing off: no computed sum crosses a ten.
    * On: at least one does. */
  def scale(range: Int, crossing: Boolean, rng: Random): Scale =
    def one(): Scale =
      val total = between(math.max(5, range / 2), range, rng)
      val a = between(1, total - 1, rng)
      val other =
        if rng.nextBoolean() then Vector(total)
        else
          val b = between(1, total - 1, rng)
          Vector(b, total - b)
      // `a` is any number from 1 to total − 1, so either weight can be the
      // missing one.
      val withMissing = Vector(a, total - a)
      val missingAt = rng.nextInt(2)
      if rng.nextBoolean() then Scale(withMissing, other, true, missingAt)
      else Scale(other, withMissing, false, missingAt)
    def ok(s: Scale) = if crossing && crossingApplies(range) then s.computed.exists(_.crosses) else !s.computed.exists(_.crosses)
    val tries = Iterator.continually(one()).take(MaxTries)
    tries.find(ok).getOrElse(one())

  def scales(range: Int, crossing: Boolean, rng: Random): Vector[Scale] =
    Vector.fill(ScalesPerPage)(scale(range, crossing, rng))
