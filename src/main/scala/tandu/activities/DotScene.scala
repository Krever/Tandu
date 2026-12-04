package tandu.activities

import scala.util.Random

import DotGeometry.{Bounds, DotRecipe, Pt, inside}

/** The pure parts of a Dot-to-Dot scene: several pictures on one board,
  * each with its own sequence and marker shape. Units are mm on paper.
  *
  *   - Markers: the dot shape of each picture.
  *   - Sizes: a scene has one large picture and smaller ones.
  *   - Placement: random positions with a gap between the outlines. */
object DotScene:

  // ---------- markers ----------

  /** The dot shape of a picture. The shapes are different also in black
    * and white. */
  enum Marker:
    case Circle, Square, Triangle, Diamond, Star

  /** The marker of picture `i` (from 0), in the order of [[Marker]]. */
  def markerOf(i: Int): Marker = Marker.fromOrdinal(i % Marker.values.length)

  private def num(d: Double): String = f"$d%.3f"

  /** The marker as an SVG path. All shapes have about the area of a circle
    * of radius `r`, and the centre of their box is (x, y). */
  def markerPath(m: Marker, x: Double, y: Double, r: Double): String =
    def poly(pts: Seq[Pt]): String =
      // Centre the box on (x, y).
      val cx = (pts.map(_._1).min + pts.map(_._1).max) / 2
      val cy = (pts.map(_._2).min + pts.map(_._2).max) / 2
      pts.map((px, py) => s"${num(px - cx + x)} ${num(py - cy + y)}").mkString("M ", " L ", " Z")
    def ring(k: Int, radius: Int => Double, turn: Double): Seq[Pt] =
      (0 until k).map(i => (radius(i) * math.cos(turn + i * 2 * math.Pi / k), radius(i) * math.sin(turn + i * 2 * math.Pi / k)))
    m match
      case Marker.Circle   => poly(ring(24, _ => r, 0))
      case Marker.Square   => poly(Seq((-0.89 * r, -0.89 * r), (0.89 * r, -0.89 * r), (0.89 * r, 0.89 * r), (-0.89 * r, 0.89 * r)))
      case Marker.Triangle => poly(ring(3, _ => 1.55 * r, -math.Pi / 2))
      case Marker.Diamond  => poly(ring(4, _ => 1.25 * r, -math.Pi / 2))
      case Marker.Star     => poly(ring(10, i => if i % 2 == 0 then 1.6 * r else 0.7 * r, -math.Pi / 2))

  // ---------- sizes ----------

  /** The size of a picture in a scene: its longest side in mm. */
  enum SizeClass(val mm: Double):
    case Large  extends SizeClass(105)
    case Medium extends SizeClass(78)
    case Small  extends SizeClass(58)

  /** The limits of the dots of a scene picture of size `size`, for the dot
    * level `level`. The large picture takes the range of the level; a
    * medium picture the lower 80 % of the range, a small picture the lower
    * 60 %. Their fewest dots are a little under the fewest of the level,
    * and their outlines can be a little rougher: a small outline with few
    * dots cannot be as close to the picture. */
  def sceneRecipe(level: DotRecipe, size: SizeClass): DotRecipe =
    val span = level.maxDots - level.minDots
    size match
      case SizeClass.Large  => level
      case SizeClass.Medium =>
        DotRecipe(math.round(level.minDots * 0.9).toInt, level.minDots + math.round(span * 0.8).toInt, level.iou - 0.02)
      case SizeClass.Small  =>
        DotRecipe(math.round(level.minDots * 0.75).toInt, level.minDots + math.round(span * 0.6).toInt, level.iou - 0.04)

  /** The sizes of the `k` pictures of a scene, largest first. */
  def sizePlan(k: Int): Vector[SizeClass] = k match
    case 3 => Vector(SizeClass.Large, SizeClass.Medium, SizeClass.Medium)
    case 4 => Vector(SizeClass.Large, SizeClass.Medium, SizeClass.Small, SizeClass.Small)
    case _ => Vector(SizeClass.Large, SizeClass.Medium, SizeClass.Medium, SizeClass.Small, SizeClass.Small)

  /** The number of pictures of a scene: 3, 4 or 5; 4 two times as often. */
  def pictureCount(rng: Random): Int = Vector(3, 4, 4, 5)(rng.nextInt(4))

  /** The smallest gap between the outlines of two pictures, in mm. */
  val GapMm = 9.0

  /** The scene board: the page body under the title, without the legend. */
  val SceneArea: Bounds = Bounds(186, 225)

  /** The free border of the board around the outlines: the labels of the
    * outer dots stand there. */
  val MarginMm = 7.0

  // ---------- placement ----------

  private def segDist(px: Double, py: Double, a: Pt, b: Pt): Double =
    val (dx, dy) = (b._1 - a._1, b._2 - a._2)
    val len2 = dx * dx + dy * dy
    val t = if len2 < 1e-12 then 0.0 else math.max(0.0, math.min(1.0, ((px - a._1) * dx + (py - a._2) * dy) / len2))
    math.hypot(px - a._1 - t * dx, py - a._2 - t * dy)

  private def cross(a: Pt, b: Pt, c: Pt, d: Pt): Boolean =
    def orient(p: Pt, q: Pt, r: Pt) = math.signum((q._1 - p._1) * (r._2 - p._2) - (q._2 - p._2) * (r._1 - p._1))
    orient(a, b, c) * orient(a, b, d) < 0 && orient(c, d, a) * orient(c, d, b) < 0

  /** The distance between two closed outlines: 0 when they cross or one
    * holds the other. */
  def polyDistance(a: Vector[Pt], b: Vector[Pt]): Double =
    val ea = a.zip(a.tail :+ a.head)
    val eb = b.zip(b.tail :+ b.head)
    if inside(b, a.head._1, a.head._2) || inside(a, b.head._1, b.head._2) then 0.0
    else if ea.exists((p, q) => eb.exists((r, s) => cross(p, q, r, s))) then 0.0
    else
      val d1 = a.iterator.map((x, y) => eb.iterator.map((r, s) => segDist(x, y, r, s)).min).min
      val d2 = b.iterator.map((x, y) => ea.iterator.map((r, s) => segDist(x, y, r, s)).min).min
      math.min(d1, d2)

  private final case class Box(x0: Double, y0: Double, x1: Double, y1: Double):
    def gapTo(o: Box): Double =
      math.hypot(math.max(0.0, math.max(o.x0 - x1, x0 - o.x1)), math.max(0.0, math.max(o.y0 - y1, y0 - o.y1)))

  private def boxOf(p: Vector[Pt]): Box = Box(p.map(_._1).min, p.map(_._2).min, p.map(_._1).max, p.map(_._2).max)

  /** The number of layouts that [[place]] makes before it keeps the most
    * even one. */
  val PlaceChoices = 12

  /** The step of the grid of [[emptyRadius]], in mm. */
  private val GridMm = 5.0

  /** The radius of the largest empty circle of a scene: the largest
    * distance from a point of a 5 mm grid in the area (less the margin) to
    * the nearest outline. A point in an outline has distance 0. A smaller
    * value is a more even scene. */
  def emptyRadius(placed: Vector[Vector[Pt]], area: Bounds, margin: Double): Double =
    val edges = placed.map(p => p.zip(p.tail :+ p.head))
    val xs = Iterator.iterate(margin)(_ + GridMm).takeWhile(_ <= area.w - margin + 1e-9).toVector
    val ys = Iterator.iterate(margin)(_ + GridMm).takeWhile(_ <= area.h - margin + 1e-9).toVector
    def dist(x: Double, y: Double): Double =
      if placed.exists(inside(_, x, y)) then 0.0
      else edges.iterator.flatMap(_.iterator).map((a, b) => segDist(x, y, a, b)).minOption.getOrElse(Double.MaxValue)
    (for x <- xs.iterator; y <- ys.iterator yield dist(x, y)).maxOption.getOrElse(0.0)

  /** Random positions for the outlines `polys` (each given around (0, 0)):
    * the offsets, in the order of `polys`. All points stay `margin` inside
    * the area, and two outlines are at least `gap` apart. The largest
    * outline is placed first. Of up to `choices` layouts, the one with the
    * smallest [[emptyRadius]] is kept. None when no layout was found. */
  def place(
      polys: Vector[Vector[Pt]], area: Bounds, margin: Double, gap: Double, rng: Random,
      tries: Int = 300, choices: Int = PlaceChoices
  ): Option[Vector[Pt]] =
    val order = polys.indices.sortBy { i => val b = boxOf(polys(i)); -(b.x1 - b.x0) * (b.y1 - b.y0) }
    def attempt(): Option[Vector[Pt]] =
      val offsets = new Array[Pt](polys.size)
      var placed = Vector.empty[(Vector[Pt], Box)]
      val ok = order.forall { i =>
        val b = boxOf(polys(i))
        val (xlo, xhi) = (margin - b.x0, area.w - margin - b.x1)
        val (ylo, yhi) = (margin - b.y0, area.h - margin - b.y1)
        if xlo > xhi || ylo > yhi then false
        else
          Iterator.continually((xlo + rng.nextDouble() * (xhi - xlo), ylo + rng.nextDouble() * (yhi - ylo))).take(tries).find { (dx, dy) =>
            val box = Box(b.x0 + dx, b.y0 + dy, b.x1 + dx, b.y1 + dy)
            val moved = polys(i).map((x, y) => (x + dx, y + dy))
            placed.forall((p, pb) => pb.gapTo(box) >= gap || polyDistance(p, moved) >= gap)
          } match
            case None => false
            case Some((dx, dy)) =>
              offsets(i) = (dx, dy)
              val moved = polys(i).map((x, y) => (x + dx, y + dy))
              placed :+= (moved, boxOf(moved))
              true
      }
      Option.when(ok)(offsets.toVector)
    // At most 8 + choices - 1 attempts; with no layout in them, the pictures
    // do not fit.
    val layouts = Iterator.continually(attempt()).take(8 + choices - 1).flatten.take(choices).toVector
    def radius(offsets: Vector[Pt]): Double =
      emptyRadius(polys.zip(offsets).map((p, o) => p.map((x, y) => (x + o._1, y + o._2))), area, margin)
    Option.when(layouts.nonEmpty)(if layouts.size == 1 then layouts.head else layouts.minBy(radius))

  /** Find a scene: `k` pictures at full size, then at 0.9 and 0.8 of the
    * size, then one picture fewer, down to three. Three pictures leave
    * room on the board, so they try 1.15 of the size first.
    * `attempt(plan, scale)` gives the scene for the sizes `plan` scaled by
    * `scale`, or None. */
  def compose[A](k: Int, attempt: (Vector[SizeClass], Double) => Option[A]): Option[A] =
    def scales(n: Int): Iterator[Double] = if n == 3 then Iterator(1.15, 1.0, 0.9, 0.8) else Iterator(1.0, 0.9, 0.8)
    (for n <- (k to 3 by -1).iterator; scale <- scales(n) yield (n, scale))
      .map((n, scale) => attempt(sizePlan(n), scale))
      .collectFirst { case Some(a) => a }
