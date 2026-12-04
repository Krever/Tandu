package tandu.activities

import org.scalatest.funsuite.AnyFunSuite

import scala.util.Random

class DotSceneSpec extends AnyFunSuite:
  import DotGeometry.{Bounds, Pt}
  import DotScene.*

  /** A blob around (0, 0) with the longest side `size` mm. */
  private def blob(size: Double, wobble: Int, rng: Random): Vector[Pt] =
    val phase = rng.nextDouble() * math.Pi
    Vector.tabulate(40) { i =>
      val a = i * 2 * math.Pi / 40
      val r = size / 2 * (0.8 + 0.2 * math.sin(wobble * a + phase))
      (r * math.cos(a), r * 0.8 * math.sin(a))
    }

  test("markers come in order and wrap after five") {
    val _ = assert((0 until 5).map(markerOf) == Vector(Marker.Circle, Marker.Square, Marker.Triangle, Marker.Diamond, Marker.Star))
    assert(markerOf(5) == Marker.Circle)
  }

  test("the box of each marker path is centred on the dot") {
    for m <- Marker.values do
      val nums = "-?[0-9.]+".r.findAllIn(markerPath(m, 40, 60, 2)).map(_.toDouble).toVector
      val xs = nums.grouped(2).map(_(0)).toVector
      val ys = nums.grouped(2).map(_(1)).toVector
      val _ = assert(math.abs((xs.min + xs.max) / 2 - 40) < 0.01, m)
      assert(math.abs((ys.min + ys.max) / 2 - 60) < 0.01, m)
  }

  test("scene recipes: the dot level sets the dots; smaller pictures get fewer") {
    import DotGeometry.DotRecipe
    for level <- Seq(DotRecipe(10, 15, 0.88), DotRecipe(16, 30, 0.91), DotRecipe(22, 45, 0.94)) do
      val Seq(l, m, s) = Seq(SizeClass.Large, SizeClass.Medium, SizeClass.Small).map(sceneRecipe(level, _))
      // The large picture takes the range of the level.
      val _ = assert(l == level, level)
      // Smaller pictures: fewer dots, never more than the level.
      val _ = assert(m.maxDots < l.maxDots && s.maxDots < m.maxDots, level)
      val _ = assert(m.minDots <= l.minDots && s.minDots <= m.minDots, level)
      val _ = assert(Seq(m, s).forall(r => r.minDots < r.maxDots && r.maxDots <= level.maxDots), level)
      // A little under the minimum of the level at most.
      val _ = assert(s.minDots >= level.minDots * 0.7, level)
      assert(m.iou <= l.iou && s.iou <= m.iou, level)
  }

  test("size plans: one large picture, then smaller ones") {
    val _ = assert(sizePlan(3) == Vector(SizeClass.Large, SizeClass.Medium, SizeClass.Medium))
    val _ = assert(sizePlan(4) == Vector(SizeClass.Large, SizeClass.Medium, SizeClass.Small, SizeClass.Small))
    val _ = assert(sizePlan(5) == Vector(SizeClass.Large, SizeClass.Medium, SizeClass.Medium, SizeClass.Small, SizeClass.Small))
    val rng = new Random(1)
    val counts = Vector.fill(400)(pictureCount(rng)).groupBy(identity).view.mapValues(_.size).toMap
    val _ = assert(counts.keySet == Set(3, 4, 5))
    assert(counts(4) > counts(3) && counts(4) > counts(5))
  }

  test("polyDistance: apart, crossing and nested polygons") {
    val sq = Vector((0.0, 0.0), (10.0, 0.0), (10.0, 10.0), (0.0, 10.0))
    def moved(dx: Double, dy: Double, p: Vector[Pt] = sq) = p.map((x, y) => (x + dx, y + dy))
    val _ = assert(math.abs(polyDistance(sq, moved(15, 0)) - 5) < 1e-9)
    val _ = assert(polyDistance(sq, moved(5, 5)) == 0.0)
    val inner = Vector((3.0, 3.0), (6.0, 3.0), (6.0, 6.0), (3.0, 6.0))
    val _ = assert(polyDistance(sq, inner) == 0.0)
    assert(polyDistance(inner, sq) == 0.0)
  }

  test("place: no overlap, the gap kept, all inside the area, for many seeds") {
    val area = Bounds(186, 225)
    for seed <- 0 until 200 do
      val rng = new Random(seed)
      val polys = sizePlan(4).map(s => blob(s.mm, 3 + seed % 4, rng))
      val offsets = place(polys, area, margin = 6, gap = GapMm, rng)
      val _ = assert(offsets.isDefined, seed)
      val placed = polys.zip(offsets.get).map((p, o) => p.map((x, y) => (x + o._1, y + o._2)))
      for i <- placed.indices; j <- placed.indices if i < j do
        val _ = assert(polyDistance(placed(i), placed(j)) >= GapMm - 1e-9, (seed, i, j))
      assert(placed.flatten.forall((x, y) => x >= 6 - 1e-9 && x <= 180 + 1e-9 && y >= 6 - 1e-9 && y <= 219 + 1e-9), seed)
  }

  test("emptyRadius: 0 when an outline covers the area, large when the area is empty") {
    val area = Bounds(100, 100)
    val cover = Vector((0.0, 0.0), (100.0, 0.0), (100.0, 100.0), (0.0, 100.0))
    val _ = assert(emptyRadius(Vector(cover), area, margin = 5) == 0.0)
    // A small square in one corner: the far corner of the grid, (95, 95),
    // is 80 * sqrt(2) mm away from its corner (15, 15).
    val corner = Vector((5.0, 5.0), (15.0, 5.0), (15.0, 15.0), (5.0, 15.0))
    val r = emptyRadius(Vector(corner), area, margin = 5)
    assert(math.abs(r - 80 * math.sqrt(2)) < 1e-6, r)
  }

  test("place: of several layouts, the most even one (smaller empty areas)") {
    val area = Bounds(186, 225)
    def mean(choices: Int): Double =
      val radii = (0 until 30).map { seed =>
        val rng = new Random(seed)
        val polys = sizePlan(3).map(s => blob(s.mm, 3, rng))
        val offsets = place(polys, area, margin = MarginMm, gap = GapMm, rng, choices = choices).get
        emptyRadius(polys.zip(offsets).map((p, o) => p.map((x, y) => (x + o._1, y + o._2))), area, MarginMm)
      }
      radii.sum / radii.size
    val (first, even) = (mean(1), mean(PlaceChoices))
    assert(even < first * 0.85, (first, even))
  }

  test("place: None when the pictures cannot fit") {
    val rng = new Random(1)
    val big = Vector.fill(4)(blob(170, 3, rng))
    assert(place(big, Bounds(186, 225), margin = 6, gap = GapMm, rng).isEmpty)
  }

  test("compose: smaller sizes, then fewer pictures; never under three; three try larger first") {
    var seen = Vector.empty[(Int, Double)]
    val r = compose(5, (plan, scale) => { seen :+= (plan.size, scale); Option.when(plan.size <= 3 && scale < 0.85)("ok") })
    val _ = assert(r.contains("ok"))
    val _ = assert(seen.take(3) == Vector((5, 1.0), (5, 0.9), (5, 0.8)))
    // Three pictures leave room: they try a larger size first.
    val _ = assert(seen.dropWhile(_._1 > 3) == Vector((3, 1.15), (3, 1.0), (3, 0.9), (3, 0.8)))
    assert(compose(4, (_, _) => Option.empty[String]).isEmpty)
  }
