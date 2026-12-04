package tandu.activities

import org.scalatest.funsuite.AnyFunSuite

class DotGeometrySpec extends AnyFunSuite:
  import DotGeometry.*

  /** A dense closed contour: `n` points on a circle. */
  private def circle(n: Int, r: Double, cx: Double = 240, cy: Double = 240): Vector[Pt] =
    Vector.tabulate(n)(i => (cx + r * math.cos(i * 2 * math.Pi / n), cy + r * math.sin(i * 2 * math.Pi / n)))

  private def numbersTo(n: Int): Vector[String] = (1 to n).map(_.toString).toVector

  private def dist(a: Pt, b: Pt): Double = math.hypot(a._1 - b._1, a._2 - b._2)

  test("spaceOut keeps every gap at least minGap, also the closing pair") {
    val out = spaceOut(circle(400, 150), 20)
    val pairs = out.zip(out.tail :+ out.head)
    assert(pairs.forall((a, b) => dist(a, b) >= 20 - 1e-9))
  }

  test("chooseDots: the coarsest outline that meets the IoU, never more than maxDots") {
    // RDP on a circle halves the arcs: 4, 8, 16, 32 dots.
    val iou: Vector[Pt] => Double = p => if p.size >= 8 then 0.95 else 0.5
    val d = chooseDots(circle(400, 150), DotRecipe(6, 15, 0.9), 5, iou)
    val _ = assert(d.map(_.size).contains(8), d.map(_.size))
    assert(chooseDots(circle(400, 150), DotRecipe(6, 7, 0.9), 5, iou).isEmpty)
  }

  test("chooseDots tops a simple outline up to minDots") {
    // A wavy outline: RDP can stop at any count near 18.
    val wavy = Vector.tabulate(800) { i =>
      val a = i * 2 * math.Pi / 800
      val r = 160 + 25 * math.sin(7 * a) + 9 * math.sin(3 * a)
      (240 + r * math.cos(a), 240 + r * math.sin(a))
    }
    val d = chooseDots(wavy, DotRecipe(18, 45, 0.94), 20, _ => 1.0)
    assert(d.exists(p => p.size >= 17 && p.size <= 20), d.map(_.size))
  }

  test("chooseDots tops up to minDots also where RDP jumps over it") {
    // Sharp waves: RDP counts jump, and the gap removes dots near the tips.
    val spiky = Vector.tabulate(1200) { i =>
      val a = i * 2 * math.Pi / 1200
      val r = 150 + 40 * math.pow(math.abs(math.sin(6 * a)), 6)
      (240 + r * math.cos(a), 240 + r * math.sin(a))
    }
    // RDP alone stops at 24 here; 48 dots fit with this gap.
    val d = chooseDots(spiky, DotRecipe(28, 45, 0.94), 30, _ => 1.0)
    assert(d.exists(p => p.size >= 28 && p.size <= 45), d.map(_.size))
  }

  test("chooseDots gives None when the gap does not leave room for minDots") {
    // A gap of 60 px leaves room for at most 15 dots on this circle.
    assert(chooseDots(circle(400, 150), DotRecipe(22, 45, 0.94), 60, _ => 1.0).isEmpty)
  }

  test("toView fits the outline in the padded view, centred") {
    val raster = Vector((100.0, 200.0), (300.0, 200.0), (300.0, 260.0), (100.0, 260.0))
    val fit = toView(raster, 480)
    val xs = fit.pts.map(_._1)
    val ys = fit.pts.map(_._2)
    val _ = assert(math.abs(xs.min - Pad) < 1e-9 && math.abs(xs.max - (View - Pad)) < 1e-9)
    val _ = assert(math.abs((ys.min + ys.max) / 2 - View / 2) < 1e-9)
    val _ = assert(math.abs(viewScale(raster) - 0.41) < 1e-9)
    val _ = assert(math.abs(fit.imgSize - 480 * 0.41) < 1e-9)
    // The raster origin maps through the same transform.
    assert(math.abs(fit.imgX + 100 * (View - 2 * Pad) / 200 - Pad) < 1e-9)
  }

  // ---------- labels and the clarity rule ----------

  /** Points every `step` units along a closed polygon. */
  private def densify(poly: Vector[Pt], step: Double): Vector[Pt] =
    poly.zip(poly.tail :+ poly.head).flatMap { (a, b) =>
      val n = math.max(1, math.ceil(dist(a, b) / step).toInt)
      Vector.tabulate(n)(k => (a._1 + (b._1 - a._1) * k / n, a._2 + (b._2 - a._2) * k / n))
    }

  /** A U-shaped leg pair: two parallel edges `gapMm` apart on paper. */
  private def legs(board: Board, gapMm: Double): Vector[Pt] =
    val w = gapMm / board.mm
    Vector((30.0, 15.0), (70.0, 15.0), (70.0, 85.0), (50.0 + w / 2, 85.0), (50.0 + w / 2, 40.0),
      (50.0 - w / 2, 40.0), (50.0 - w / 2, 85.0), (30.0, 85.0))

  private def star(spikes: Int): Vector[Pt] =
    Vector.tabulate(2 * spikes) { i =>
      val a = -math.Pi / 2 + i * math.Pi / spikes
      val r = if i % 2 == 0 then 41.0 else 13.0
      (50 + r * math.cos(a), 50 + r * math.sin(a))
    }

  private val zigzag: Vector[Pt] =
    Vector.tabulate(7)(i => (12.0 + i * 12.6, if i % 2 == 0 then 30.0 else 12.0)) ++
      Vector((88.0, 88.0), (12.0, 88.0))

  private val shapes: List[(String, Board => Vector[Pt])] = List(
    "dense circle" -> (_ => circle(45, 40, 50, 50)),
    "legs" -> (b => densify(legs(b, 4.0), 1.0)),
    "star" -> (_ => densify(star(7), 1.0)),
    "zig-zag" -> (_ => densify(zigzag, 1.0))
  )

  private val labelSets: List[(String, Vector[String])] = List(
    "1, 2, 3" -> (1 to 45).map(_.toString).toVector
  )

  for board <- List(Board.One, Board.Two, Board.Four); (shapeName, shape) <- shapes; (setName, texts) <- labelSets do
    test(s"every label is clear: $shapeName, $setName, $board") {
      // As the puzzle maker does: the label-aware gap, then a larger gap
      // when a label is not clear.
      val tries = GapFactors.map { f =>
        val pts = spaceOut(shape(board), gapMm(board, texts) * f / board.mm).take(texts.size)
        placeLabels(pts, texts.take(pts.size), board)
      }
      val dots = tries.find(unclear(_, board).isEmpty).getOrElse(tries.last)
      val bad = unclear(dots, board)
      assert(bad.isEmpty, bad.map(i => s"${dots(i).text}: ${clarity(dots, i, board)}"))
    }

  test("unclear flags a label as near another dot as its own") {
    val b = Board.Two
    val (hw, hh) = labelBox("2", b)
    // Dot 2 at (50, 50); dot 1 at (54, 50); the label of dot 2 sits between them.
    val dots = Vector(
      Dot(54, 50, "1", 54, 40, hw, hh),
      Dot(50, 50, "2", 52, 50 - hh - 1, hw, hh)
    )
    val _ = assert(unclear(dots, b).contains(1))
    assert(!isClear(clarity(dots, 0, b)) || !unclear(dots, b).contains(0))
  }

  test("clarity in mm scales with the board") {
    val dots = Vector(Dot(50, 50, "1", 50, 45, 1, 1), Dot(50, 70, "2", 50, 75, 1, 1))
    val one = clarity(dots, 0, Board.One)
    val four = clarity(dots, 0, Board.Four)
    val _ = assert(math.abs(one.own / four.own - Board.One.mm / Board.Four.mm) < 1e-9)
    assert(math.abs(one.other - 24 * Board.One.mm) < 1e-9)
  }

  test("labelBox: two digits are wider than one; the height is the same") {
    val b = Board.Four
    val _ = assert(labelBox("45", b)._1 > 1.8 * labelBox("4", b)._1)
    assert(labelBox("1", b)._2 == labelBox("45", b)._2)
  }

  test("the gap between dots grows with the widest label") {
    val _ = assert(gapMm(Board.Four, Vector("1", "7")) == Board.Four.gapMm)
    val w = 2 * labelBox("188", Board.Four)._1 * Board.Four.mm
    assert(math.abs(gapMm(Board.Four, Vector("1", "188")) - math.max(Board.Four.gapMm, 0.75 * w + 1.0)) < 1e-9)
  }

  test("every board keeps the label text at least 2.5 mm high") {
    for b <- List(Board.One, Board.Two, Board.Four) do assert(b.fontMm * CapEm >= 2.45, b)
  }

  // ---------- several outlines (scenes) ----------

  private val sceneBounds = Bounds(186, 225)

  test("several outlines: labels clear against every picture, each from its first label") {
    val b = Board.Scene
    // Two circles of radius 30 mm, 9 mm apart. As the puzzle maker does:
    // start at the start dot; a larger gap when a label is not clear.
    def outline(cx: Double, f: Double) =
      val o = spaceOut(densify(circle(60, 30, cx, 60), 0.5), gapMm(b, numbersTo(20)) * f)
      val s = startIndex(o, b)
      o.drop(s) ++ o.take(s)
    val tries = GapFactors.map { f =>
      val outlines = Vector(outline(50, f), outline(50 + 69, f))
      placeAll(outlines, outlines.map(o => numbersTo(o.size)), b, sceneBounds)
    }
    val pics = tries.find(unclearAll(_, b, sceneBounds).isEmpty).getOrElse(tries.last)
    val _ = assert(pics.map(_.head.text) == Vector("1", "1"))
    val bad = unclearAll(pics, b, sceneBounds)
    assert(bad.isEmpty, bad)
  }

  test("several outlines: a label nearer a dot of another picture is flagged") {
    val b = Board.Scene
    val (hw, hh) = labelBox("1", b)
    val a = Vector(Dot(50, 50, "1", 50, 50 - 0.9 - 0.3 - hh - 0.2, hw, hh), Dot(50, 80, "2", 50, 86, hw, hh))
    // A dot of the other picture sits just above the label of a's dot 1.
    val other = Vector(Dot(50, 50 - 0.9 - 0.3 - 2 * hh - 1.0, "1", 70, 30, hw, hh), Dot(90, 30, "2", 96, 30, hw, hh))
    assert(unclearAll(Vector(a, other), b, sceneBounds).contains((0, 0)))
  }

  test("several outlines: a label out of non-square bounds is flagged") {
    val b = Board.Scene
    val (hw, hh) = labelBox("1", b)
    val a = Vector(Dot(180, 220, "1", 184, 224, hw, hh), Dot(150, 200, "2", 150, 194, hw, hh), Dot(160, 170, "3", 160, 164, hw, hh))
    assert(unclearAll(Vector(a), b, sceneBounds).contains((0, 0)))
  }

