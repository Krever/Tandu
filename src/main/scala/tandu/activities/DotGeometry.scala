package tandu.activities

import scala.collection.mutable

/** The pure geometry of Dot-to-Dot puzzles: no DOM, no canvas. Thus the
  * unit tests can reach all of it.
  *
  *   - The outline: simplification of a traced contour and the choice of
  *     the dots (the IoU measure comes from the caller, because it needs a
  *     canvas).
  *   - The view: the dots in a square of [[View]] units.
  *   - The labels: their sizes, their places and the clarity rule (see
  *     [[unclear]]). */
object DotGeometry:

  type Pt = (Double, Double)

  /** The board is a square of `View` units. `Pad` units stay free at each
    * side for the labels. */
  val View = 100.0
  val Pad  = 9.0

  // ---------- outline ----------

  /** Ramer–Douglas–Peucker on an open polyline: keep both endpoints, recurse
    * on the farthest-out point while any point strays beyond `eps`. */
  def rdp(pts: IndexedSeq[Pt], eps: Double): Vector[Pt] =
    if pts.length < 3 then pts.toVector
    else
      val (x1, y1) = pts.head
      val (x2, y2) = pts.last
      val dx = x2 - x1
      val dy = y2 - y1
      val len = math.hypot(dx, dy)
      var maxDist = -1.0
      var maxIdx = 0
      var i = 1
      while i < pts.length - 1 do
        val (px, py) = pts(i)
        val dist =
          if len < 1e-9 then math.hypot(px - x1, py - y1)
          else math.abs(dy * px - dx * py + x2 * y1 - y2 * x1) / len
        if dist > maxDist then
          maxDist = dist
          maxIdx = i
        i += 1
      if maxDist <= eps then Vector(pts.head, pts.last)
      else rdp(pts.slice(0, maxIdx + 1), eps).init ++ rdp(pts.slice(maxIdx, pts.length), eps)

  /** RDP for a closed contour: anchor at point 0 and the point farthest from
    * it (real corners of the shape), simplify each half. The two shared
    * anchors are not repeated. */
  def rdpClosed(pts: IndexedSeq[Pt], eps: Double): Vector[Pt] =
    if pts.length < 4 then pts.toVector
    else
      val (x0, y0) = pts.head
      var farIdx = 1
      var farDist = -1.0
      var i = 1
      while i < pts.length do
        val d = math.hypot(pts(i)._1 - x0, pts(i)._2 - y0)
        if d > farDist then
          farDist = d
          farIdx = i
        i += 1
      val a = rdp(pts.slice(0, farIdx + 1), eps)
      val b = rdp(pts.slice(farIdx, pts.length) :+ pts.head, eps)
      a.init ++ b.init

  /** Binary search of the RDP tolerance for approximately `target` dots.
    * It adds dots to a faithful outline that has too few of them. */
  def simplifyToCount(pts: IndexedSeq[Pt], target: Int, maxTol: Double = 120.0): Vector[Pt] =
    var lo = 0.2
    var hi = maxTol
    var best: Vector[Pt] = null
    var iter = 0
    while iter < 20 do
      val mid = (lo + hi) / 2
      val r = rdpClosed(pts, mid)
      if best == null || math.abs(r.size - target) < math.abs(best.size - target) then best = r
      if r.size > target then lo = mid else hi = mid
      iter += 1
    best

  /** Drop each dot that is nearer than `minGap` to the last dot kept (and
    * the last dot when it is too near the first). Small groups of dots (an
    * ear, a leaf stem) become one dot. */
  def spaceOut(pts: Vector[Pt], minGap: Double): Vector[Pt] =
    val kept = mutable.ArrayBuffer(pts.head)
    for p <- pts.tail do
      if math.hypot(p._1 - kept.last._1, p._2 - kept.last._2) >= minGap then kept += p
    if kept.size > 2 && math.hypot(kept.last._1 - kept.head._1, kept.last._2 - kept.head._2) < minGap then
      val _ = kept.remove(kept.size - 1)
    kept.toVector

  /** The limits of one kind of puzzle: the fewest and the most dots, and
    * the IoU that the straight-line outline must reach. */
  final case class DotRecipe(minDots: Int, maxDots: Int, iou: Double)

  /** The dots: the coarsest simplification (fewest dots) whose polygon
    * still reaches `recipe.iou`, found by binary search on the RDP
    * tolerance. Two dots in a row are at least `gapPx` apart. Too few dots
    * are topped up to `recipe.minDots` (more dots do not make the outline
    * worse). None for a shape that needs more than `recipe.maxDots`, or
    * that cannot get `recipe.minDots` with this gap.
    * `iouOf` measures a polygon against the picture. */
  def chooseDots(contour: Vector[Pt], recipe: DotRecipe, gapPx: Double, iouOf: Vector[Pt] => Double): Option[Vector[Pt]] =
    var lo = 0.6
    var hi = 24.0
    var feasible: Vector[Pt] = null
    var iter = 0
    while iter < 12 do
      val mid = (lo + hi) / 2
      val c = spaceOut(rdpClosed(contour, mid), gapPx)
      if c.size >= 3 && iouOf(c) >= recipe.iou then
        feasible = c
        lo = mid // faithful: try coarser
      else hi = mid
      iter += 1
    Option(feasible).filter(_.size <= recipe.maxDots).map { d =>
      if d.size >= recipe.minDots then d
      else
        // RDP counts jump and the gap removes dots, thus ask for more dots
        // step by step until the result has enough. Keep the largest result
        // that stays within the maximum.
        val tries = Iterator.range(recipe.minDots, 2 * recipe.maxDots + 1)
          .map(t => spaceOut(simplifyToCount(contour, t), gapPx))
          .takeWhile(_.size <= recipe.maxDots)
        var best = d
        while best.size < recipe.minDots && tries.hasNext do
          val f = tries.next()
          if f.size > best.size then best = f
        best
    }.filter(_.size >= recipe.minDots)

  /** Ray-cast point-in-polygon. */
  def inside(poly: Vector[Pt], x: Double, y: Double): Boolean =
    var in = false
    var i = 0
    var j = poly.length - 1
    while i < poly.length do
      val (xi, yi) = poly(i)
      val (xj, yj) = poly(j)
      if (yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi then in = !in
      j = i
      i += 1
    in

  // ---------- view ----------

  /** The dots in view units, and the raster square in view units (for
    * the image layers under the outline). */
  final case class ViewFit(pts: Vector[Pt], imgX: Double, imgY: Double, imgSize: Double)

  /** View units for each raster px: the longer side of the outline fills
    * the view without the padding. */
  def viewScale(raster: Vector[Pt]): Double =
    val w = raster.map(_._1).max - raster.map(_._1).min
    val h = raster.map(_._2).max - raster.map(_._2).min
    (View - 2 * Pad) / math.max(w, h).max(1e-9)

  /** Scale raster dots into the padded view square (aspect kept, centred).
    * The raster square of `rasterSide` px goes through the same
    * transform. */
  def toView(raster: Vector[Pt], rasterSide: Double): ViewFit =
    val minX = raster.map(_._1).min
    val minY = raster.map(_._2).min
    val k = viewScale(raster)
    val offX = (View - (raster.map(_._1).max - minX) * k) / 2
    val offY = (View - (raster.map(_._2).max - minY) * k) / 2
    ViewFit(
      raster.map((x, y) => ((x - minX) * k + offX, (y - minY) * k + offY)),
      imgX = -minX * k + offX,
      imgY = -minY * k + offY,
      imgSize = rasterSide * k
    )

  // ---------- boards ----------

  /** The printed size of a board and of its parts, in mm on paper:
    * `squareMm` is the side of the dot square, `fontMm` the label font
    * size, `dotRMm` the radius of a dot mark, `ringMm` the radius of the
    * start ring and `gapMm` the smallest gap between two dots in a row.
    * `InApp` is the screen board, where one view unit counts as 1 mm. */
  enum Board(val squareMm: Double, val fontMm: Double, val dotRMm: Double, val ringMm: Double, val gapMm: Double):
    case One   extends Board(180, 5.0, 1.1, 3.0, 7.0)
    case Two   extends Board(112, 3.8, 0.9, 2.4, 5.5)
    case Four  extends Board(86, 3.6, 0.8, 2.2, 5.0)
    case InApp extends Board(100, 3.2, 1.4, 2.6, 4.3)
    /** The scene board: view units are mm (see [[DotScene]]). */
    case Scene extends Board(100, 3.8, 0.9, 2.4, 5.0)

    /** mm on paper for one view unit. */
    def mm: Double = squareMm / View
    /** The sizes in view units. */
    def font: Double = fontMm / mm
    def dotR: Double = dotRMm / mm
    def ringR: Double = ringMm / mm
    /** The free space between a label and a dot mark or the ring. */
    def margin: Double = LabelMarginMm / mm

  private val LabelMarginMm = 0.3

  // ---------- labels ----------

  /** The cap height of the label font (Outfit), in em. */
  val CapEm = 0.7

  /** The height of the text box of a label (the font box that the browser
    * gives for SVG text), in em. */
  private val BoxEm = 1.27

  /** Advance widths of the digits in Outfit 600, in em (measured in the
    * browser). A character that is not in the table counts as wide. */
  private val advance: Map[Char, Double] =
    "0123456789".zip(List(0.66, 0.37, 0.56, 0.55, 0.61, 0.56, 0.57, 0.53, 0.56, 0.57)).toMap

  /** Half width and half height of the text box of a label, in view units.
    * The width has 3% extra for small font differences. */
  def labelBox(text: String, board: Board): (Double, Double) =
    val em = text.map(advance.getOrElse(_, 0.85)).sum * 1.03
    (em * board.font / 2, BoxEm * board.font / 2)

  /** The smallest gap (mm on paper) between two dots in a row for these
    * labels: the gap of the board, or more for wide labels. Not the full
    * label width: labels of adjacent dots do not always sit side by side,
    * and the placement and the clarity rule (with the larger fallback gap)
    * settle the rest. A full-width gap left too few dots for the level
    * minimum with three-digit labels on small boards. */
  def gapMm(board: Board, texts: Vector[String]): Double =
    val widest = texts.map(t => 2 * labelBox(t, board)._1).maxOption.getOrElse(0.0) * board.mm
    math.max(board.gapMm, 0.75 * widest + 1.0)

  /** The gap factors that the puzzle maker tries, in this order: when a
    * label is not clear, more space between the dots. */
  val GapFactors: List[Double] = List(1.0, 1.4)

  /** One dot and its label: the dot at (x, y), the label `text` with its
    * box centre at (lx, ly) and the half sizes (hw, hh), in view units. */
  final case class Dot(x: Double, y: Double, text: String, lx: Double, ly: Double, hw: Double, hh: Double)

  // ---------- the clarity rule ----------

  /** A label is clear when the nearest other dot is at least `ClearRatio`
    * times as far as its own dot, and at least `ClearGapMm` farther. The
    * floors of the spec are 1.6 and 1.2 mm; the values here are higher, so
    * that small differences between this model and the drawn text box
    * cannot take a printed label below the floors. */
  val ClearRatio = 1.7
  val ClearGapMm = 1.4

  /** The distances (mm on paper) from the label box of a dot to its own dot
    * centre and to the nearest other dot centre. */
  final case class Clarity(own: Double, other: Double)

  private def boxDist(px: Double, py: Double, cx: Double, cy: Double, hw: Double, hh: Double): Double =
    math.hypot(math.max(math.abs(px - cx) - hw, 0.0), math.max(math.abs(py - cy) - hh, 0.0))

  def isClear(c: Clarity): Boolean = c.other >= ClearRatio * c.own - 1e-9 && c.other - c.own >= ClearGapMm - 1e-9

  def clarity(dots: Vector[Dot], i: Int, board: Board): Clarity = clarityOf(dots, i, board)

  /** The clarity of label `i` of a flat list of dots (the dots of all
    * pictures). */
  private def clarityOf(all: IndexedSeq[Dot], i: Int, board: Board): Clarity =
    val d = all(i)
    val own = boxDist(d.x, d.y, d.lx, d.ly, d.hw, d.hh)
    var other = Double.MaxValue
    var j = 0
    while j < all.length do
      if j != i then other = math.min(other, boxDist(all(j).x, all(j).y, d.lx, d.ly, d.hw, d.hh))
      j += 1
    Clarity(own * board.mm, other * board.mm)

  /** The space that a label keeps clear around a dot: the dot mark, or the
    * start ring for the first dot of a picture, plus the margin. */
  private def clearR(first: Boolean, board: Board): Double = (if first then board.ringR else board.dotR) + board.margin

  /** The space between two label boxes. */
  private def labelsMeet(a: Dot, b: Dot, board: Board): Boolean =
    math.abs(a.lx - b.lx) < a.hw + b.hw + board.margin && math.abs(a.ly - b.ly) < a.hh + b.hh + board.margin

  /** The board area in view units: a square of [[View]] units for one
    * puzzle, or the scene board. */
  final case class Bounds(w: Double, h: Double)
  val Square: Bounds = Bounds(View, View)

  /** The indices of the labels that break the rule: not clear, on a dot
    * mark or the start ring, on another label, or out of the board. */
  def unclear(dots: Vector[Dot], board: Board): Vector[Int] =
    unclearAll(Vector(dots), board, Square).map(_._2)

  /** [[unclear]] for several pictures on one board: (picture, dot) of
    * each label that breaks the rule. A label must be clear against the
    * dots of all pictures. */
  def unclearAll(pics: Vector[Vector[Dot]], board: Board, bounds: Bounds): Vector[(Int, Int)] =
    val all = pics.flatten
    val first = pics.flatMap(p => p.indices.map(_ == 0))
    val where = pics.zipWithIndex.flatMap((p, k) => p.indices.map(i => (k, i)))
    all.indices.filter { i =>
      val d = all(i)
      !isClear(clarityOf(all, i, board)) ||
      offBoard(d.lx, d.ly, d.hw, d.hh, bounds) ||
      all.indices.exists(j => boxDist(all(j).x, all(j).y, d.lx, d.ly, d.hw, d.hh) < clearR(first(j), board) - 1e-6) ||
      all.indices.exists(j => j != i && labelsMeet(d, all(j), board))
    }.map(where).toVector

  private def offBoard(cx: Double, cy: Double, hw: Double, hh: Double, bounds: Bounds): Boolean =
    cx - hw < 0.5 || cx + hw > bounds.w - 0.5 || cy - hh < 0.5 || cy + hh > bounds.h - 0.5

  // ---------- label placement ----------

  private val Angles = 24
  private val Steps = 6

  // Costs. A hard collision always loses against a soft preference.
  private val CostCollision = 1000.0 // unclear, on a dot or on another label
  private val CostOffBoard  = 10 * CostCollision
  private val CostOnLine    = 40.0   // on a line that the child draws
  private val CostInside    = 30.0   // inside a shape, where the detail lines are
  private val CostFarther   = 3.0    // for each step away from the dot
  private val CostOffAxis   = 3.0    // turned away from the outward direction

  /** Liang–Barsky clip test: does the segment cross the box? */
  private def segmentHitsBox(
      x0: Double, y0: Double, x1: Double, y1: Double,
      bx: Double, by: Double, hw: Double, hh: Double
  ): Boolean =
    val dx = x1 - x0
    val dy = y1 - y0
    var t0 = 0.0
    var t1 = 1.0
    var ok = true
    var side = 0
    while ok && side < 4 do
      val p = side match
        case 0 => -dx
        case 1 => dx
        case 2 => -dy
        case _ => dy
      val q = side match
        case 0 => x0 - (bx - hw)
        case 1 => (bx + hw) - x0
        case 2 => y0 - (by - hh)
        case _ => (by + hh) - y0
      if p == 0 then { if q < 0 then ok = false }
      else
        val r = q / p
        if p < 0 then { if r > t1 then ok = false else if r > t0 then t0 = r }
        else if r < t0 then ok = false
        else if r < t1 then t1 = r
      side += 1
    ok

  /** Give each dot of the closed outline `pts` its label `texts(i)`, on a
    * board of one puzzle. See [[placeAll]]. */
  def placeLabels(pts: Vector[Pt], texts: Vector[String], board: Board): Vector[Dot] =
    placeAll(Vector(pts), Vector(texts), board, Square).head

  /** Give each dot of each closed outline its label (`texts(k)(i)` for dot
    * i of outline k). A label must be clear against all dots of all
    * outlines (see [[unclearAll]]); it also stays off the lines of the
    * shapes, outside the shapes and near its dot, in this order.
    *
    * The first pass places the labels one after the other. The next passes
    * move each label again with all other labels known, which repairs a bad
    * early choice. The result can still have unclear labels: the caller
    * checks it with [[unclearAll]]. */
  def placeAll(outlines: Vector[Vector[Pt]], texts: Vector[Vector[String]], board: Board, bounds: Bounds): Vector[Vector[Dot]] =
    val starts = outlines.scanLeft(0)(_ + _.size)
    val n = starts.last
    val pic = Array.tabulate(n)(g => starts.lastIndexWhere(_ <= g).min(outlines.size - 1))
    val local = Array.tabulate(n)(g => g - starts(pic(g)))
    val pts = outlines.flatten
    val xs = Array.tabulate(n)(g => pts(g)._1)
    val ys = Array.tabulate(n)(g => pts(g)._2)
    val first = Array.tabulate(n)(g => local(g) == 0)
    // The next dot of the same outline: the outline is closed.
    val next = Array.tabulate(n)(g => starts(pic(g)) + (local(g) + 1) % outlines(pic(g)).size)
    val boxes = Array.tabulate(n)(g => labelBox(texts(pic(g))(local(g)), board))
    val lx = new Array[Double](n)
    val ly = new Array[Double](n)
    val placed = new Array[Boolean](n)
    val dirs = Vector.tabulate(Angles)(a => (math.cos(a * 2 * math.Pi / Angles), math.sin(a * 2 * math.Pi / Angles)))
    val stepLen = 0.18 * board.font
    val margin = board.margin

    // The outward direction of the corner at dot g: the bisector, pointed
    // away from the two adjacent dots of its outline.
    val axis = Vector.tabulate(n) { g =>
      val poly = outlines(pic(g))
      val m = poly.size
      val i = local(g)
      val (x, y) = poly(i)
      val (px, py) = poly((i - 1 + m) % m)
      val (nx, ny) = poly((i + 1) % m)
      val ul = math.hypot(px - x, py - y).max(1e-9)
      val vl = math.hypot(nx - x, ny - y).max(1e-9)
      var dx = -((px - x) / ul + (nx - x) / vl)
      var dy = -((py - y) / ul + (ny - y) / vl)
      if math.hypot(dx, dy) < 1e-6 then
        // The adjacent dots are in one line with this dot: use the perpendicular.
        dx = -(ny - py)
        dy = nx - px
      val l = math.hypot(dx, dy).max(1e-9)
      val (ax, ay) = (dx / l, dy / l)
      if inside(poly, x + ax * board.font, y + ay * board.font) then (-ax, -ay) else (ax, ay)
    }

    /** The cost of a label position. Costs only increase, thus the loop
      * stops when the cost reaches `limit` (the best cost found). */
    def cost(i: Int, cx: Double, cy: Double, step: Int, dirX: Double, dirY: Double, limit: Double): Double =
      val (hw, hh) = boxes(i)
      var c = step * CostFarther + (1 - (dirX * axis(i)._1 + dirY * axis(i)._2)) * CostOffAxis
      if offBoard(cx, cy, hw, hh, bounds) then c += CostOffBoard
      var other = Double.MaxValue
      var j = 0
      while j < n && c < limit do
        val dj = boxDist(xs(j), ys(j), cx, cy, hw, hh)
        if dj < clearR(first(j), board) - 1e-6 then c += CostCollision
        if j != i then
          other = math.min(other, dj)
          if placed(j) then
            val (ow, oh) = boxes(j)
            if math.abs(cx - lx(j)) < hw + ow + margin && math.abs(cy - ly(j)) < hh + oh + margin then c += CostCollision
        val k = next(j)
        if segmentHitsBox(xs(j), ys(j), xs(k), ys(k), cx, cy, hw, hh) then c += CostOnLine
        j += 1
      if c < limit then
        val own = boxDist(xs(i), ys(i), cx, cy, hw, hh)
        if !isClear(Clarity(own * board.mm, other * board.mm)) then c += CostCollision
        if outlines.exists(inside(_, cx, cy)) then c += CostInside
      c

    def place(i: Int): Unit =
      val (hw, hh) = boxes(i)
      val base = clearR(first(i), board)
      var best = Double.MaxValue
      for step <- 0 until Steps; (dirX, dirY) <- dirs do
        val g = base + step * stepLen
        val reach = g + hw * math.abs(dirX) + hh * math.abs(dirY)
        val cx = xs(i) + dirX * reach
        val cy = ys(i) + dirY * reach
        val c = cost(i, cx, cy, step, dirX, dirY, best)
        if c < best then
          best = c
          lx(i) = cx
          ly(i) = cy
      placed(i) = true

    for _ <- 0 until 3; i <- 0 until n do place(i)
    outlines.indices.toVector.map { k =>
      Vector.tabulate(outlines(k).size) { i =>
        val g = starts(k) + i
        Dot(xs(g), ys(g), texts(k)(i), lx(g), ly(g), boxes(g)._1, boxes(g)._2)
      }
    }

  /** The first dot: the topmost dot with no other dot in or near its start
    * ring; the topmost dot when there is none. */
  def startIndex(view: Vector[Pt], board: Board): Int =
    val ringClear = view.indices.filter { i =>
      view.indices.forall { j =>
        j == i || math.hypot(view(i)._1 - view(j)._1, view(i)._2 - view(j)._2) >= board.ringR + board.dotR + board.margin
      }
    }
    (if ringClear.nonEmpty then ringClear else view.indices).minBy(i => view(i)._2)
