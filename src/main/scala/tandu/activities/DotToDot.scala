package tandu.activities

import com.raquo.laminar.api.L.*
import org.scalajs.dom
import tandu.{AppState, Page, Routing}
import tandu.i18n.Strings
import tandu.ui.{Components, Mode, ModeChooser, Pictures, RulesCard, SheetBuilder}
import tandu.ui.Components.s

import scala.collection.mutable
import scala.scalajs.js
import scala.util.Random

import DotGeometry.{Board, Dot, DotRecipe, Pad, Pt, View, chooseDots, rdpClosed}

/** Connect-the-dots: tap numbered dots in order and a picture appears.
  *
  * Puzzles are generated, not authored: an emoji is rasterised onto an
  * off-screen canvas, its alpha channel thresholded into a mask, the largest
  * connected blob's outer boundary traced (Moore-neighbour tracing), and that
  * pixel-dense contour simplified with Ramer–Douglas–Peucker. The tolerance is
  * not a fixed dot count: it's binary-searched for the *fewest dots whose
  * straight-line polygon still covers the silhouette faithfully* (IoU against
  * the source mask), so simple shapes get few dots, intricate ones get more,
  * and shapes that can't stay recognisable are rejected outright.
  *
  * Recognisability also needs more than the outline — paper dot-to-dots print
  * an eye or a mouth as anchors. We recover the same from the emoji itself:
  * colour edges *inside* the silhouette (eroded so the outline stays secret)
  * plus the full shape of small detached parts become a faint line-art layer
  * under the dots, both on screen and on the printed sheet.
  *
  * Everything runs in tens of milliseconds, so puzzles are made on demand; an
  * emoji whose silhouette traces badly on this platform's font is simply
  * rejected and another drawn.
  *
  * Dev note: /activity/dot-to-dot/lab renders every pool emoji's *finished*
  * puzzle (outline + detail layer + stats) for eyeballing the generator.
  */
object DotToDot extends Activity:
  val id = "dot-to-dot"
  def name(s: Strings): String = s.dotToDot.name
  def description(s: Strings): String = s.dotToDot.description
  val minPlayers: Int = 1
  val maxPlayers: Int = 1
  val glyph: String = "✏️"
  val tint: String = "sky"

  // ---------- geometry spaces ----------

  /** Off-screen raster size in px. Big enough that the boundary trace sees
    * smooth curves, small enough that mask work stays in the low milliseconds. */
  private val Raster = 480

  // ---------- generator tunables (exercised via the /lab page) ----------

  /** The in-app puzzle: 18 to 44 dots, IoU 0.94. */
  private val InAppRecipe = DotRecipe(18, 44, 0.94)


  /** Detail layer: how far inside the silhouette colour edges may sit (so the
    * outline itself is never given away), and how strong a colour step counts
    * as a feature line. */
  private val EdgeMargin = 9
  private val EdgeThreshold = 52

  /** Emoji whose *outline alone* still reads as the thing — solid one-blob
    * silhouettes. Faces, donuts and anything whose identity lives in interior
    * detail or thin strokes don't survive silhouetting and are left out.
    *
    * The pool is selected for the Noto picture font: each entry traces to a
    * puzzle there (see the /lab page). Pictures that show two objects (a pair
    * of socks, two gloves) are not in the pool, because only one object
    * gets dots and the other one stays as loose lines. */
  val pool: Vector[String] = Vector(
    // animals
    "🐟", "🐠", "🦋", "🐢", "🐘", "🦆", "🐇", "🐳", "🦈", "🐦", "🐬", "🐧",
    "🐌", "🐈", "🐕", "🐖", "🐄", "🐑", "🦛", "🦏", "🐋", "🦭", "🦢",
    "🦜", "🦔", "🦇", "🦕", "🦄", "🐅", "🦍",
    "🐒", "🦅", "🦉", "🐸", "🐍", "🐡", "🐿️",
    // food
    "🍎", "🍐", "🍓", "🥕", "🍄", "🍦", "🍕", "🍌", "🍉", "🍍", "🥑", "🍆",
    "🌽", "🥐", "🧁", "🍭", "🍔", "🍋", "🧀", "🍗", "☕",
    // nature and weather
    "⭐", "🌙", "🌲", "🌷", "🌳", "🪶", "☁️", "⚡", "🔥",
    "💧", "⛄", "🎄",
    // vehicles and buildings
    "🚀", "🚗", "🚌", "🚜", "🚒", "🚚", "🚢", "🚤", "🛶", "🛸", "🏠",
    "🏰", "⛺",
    // clothes
    "👕", "🎩", "👟", "👗", "🧢", "👢", "🥾", "👒", "🕶️", "🎀",
    // objects
    "❤️", "☂️", "🎈", "🔔", "🧸", "🦴", "🎸", "🎁", "⚽", "🔑", "💡", "🔨",
    "🎃", "👻", "🧲", "🔦", "🪣", "🪓", "🦷", "🖐️"
  )

  // ---------- model ----------

  /** `imageUrl` is the very canvas the dots were traced from, so placing it at
    * the raster square mapped into view units (`imgX/imgY/imgSize`) lines the
    * reveal up with the outline exactly — no font-metric guesswork.
    * `detailUrl` is the faint interior line-art shown during play and print. */
  final case class Puzzle(
      emoji: String,
      dots: Vector[Dot],
      imageUrl: String,
      detailUrl: String,
      imgX: Double,
      imgY: Double,
      imgSize: Double
  )

  // ---------- generator: emoji → mask → contour → dots ----------

  /** One shared off-screen canvas for all raster work (emoji rasterising, IoU
    * scoring, detail layer). JS is single-threaded and every caller snapshots
    * the pixels (getImageData / toDataURL) before returning, so reuse is safe
    * and spares ~15 canvas allocations per generated puzzle. */
  private lazy val scratchCanvas: dom.HTMLCanvasElement =
    val c = dom.document.createElement("canvas").asInstanceOf[dom.HTMLCanvasElement]
    c.width = Raster
    c.height = Raster
    c

  private def scratchCtx(): dom.CanvasRenderingContext2D =
    val ctx = scratchCanvas.getContext("2d").asInstanceOf[dom.CanvasRenderingContext2D]
    ctx.clearRect(0, 0, Raster, Raster)
    ctx

  private final case class Rastered(data: js.typedarray.Uint8ClampedArray, url: String)

  /** Rasterise the emoji centred on the scratch canvas; keep both the pixel
    * data (for tracing) and a PNG data URL (for the reveal). */
  private def rasterize(emoji: String): Rastered =
    val ctx = scratchCtx()
    Pictures.drawSquare(ctx, emoji, Raster)
    Rastered(ctx.getImageData(0, 0, Raster, Raster).data, scratchCanvas.toDataURL("image/png"))

  /** Anti-aliased fringe pixels (alpha ≤ 40) count as background so the traced
    * edge hugs the visible shape. */
  private def alphaMask(data: js.typedarray.Uint8ClampedArray): Array[Boolean] =
    Array.tabulate(Raster * Raster)(i => data(i * 4 + 3) > 40)

  /** Keep only the largest 8-connected blob — drops detached flourishes like
    * a rocket's exhaust flame so the trace follows one closed shape. Returns
    * the filtered mask and the blob's pixel count. */
  private def largestComponent(mask: Array[Boolean]): (Array[Boolean], Int) =
    val w = Raster
    val seen = new Array[Boolean](mask.length)
    var best: mutable.ArrayBuffer[Int] = mutable.ArrayBuffer.empty
    val queue = mutable.ArrayDeque.empty[Int]
    for start <- mask.indices if mask(start) && !seen(start) do
      val blob = mutable.ArrayBuffer.empty[Int]
      seen(start) = true
      queue.append(start)
      while queue.nonEmpty do
        val i = queue.removeHead()
        blob += i
        val x = i % w
        val y = i / w
        var dy = -1
        while dy <= 1 do
          var dx = -1
          while dx <= 1 do
            val nx = x + dx
            val ny = y + dy
            if nx >= 0 && nx < w && ny >= 0 && ny < w then
              val n = ny * w + nx
              if mask(n) && !seen(n) then
                seen(n) = true
                queue.append(n)
            dx += 1
          dy += 1
      if blob.size > best.size then best = blob
    val out = new Array[Boolean](mask.length)
    best.foreach(out(_) = true)
    (out, best.size)

  /** Thin parts narrower than approximately two times this value (raster px)
    * are removed from the outline. */
  private val ThinPartPx = 4

  /** One step of erosion (`grow = false`) or dilation (`grow = true`) with a
    * plus-shaped element, from `src` into `dst`: a pixel changes if one of
    * its four neighbours has the other state. Pixels off the raster count as
    * background. */
  private def morphStep(src: Array[Boolean], dst: Array[Boolean], grow: Boolean): Unit =
    val w = Raster
    var y = 0
    while y < w do
      val row = y * w
      var x = 0
      while x < w do
        val i = row + x
        val l = x > 0 && src(i - 1)
        val r = x < w - 1 && src(i + 1)
        val u = y > 0 && src(i - w)
        val d = y < w - 1 && src(i + w)
        dst(i) = if grow then src(i) || l || r || u || d else src(i) && l && r && u && d
        x += 1
      y += 1

  /** `steps` steps of erosion or dilation. The steps alternate between two
    * work buffers. `mask` is only read, and the result is a new array. */
  private def morph(mask: Array[Boolean], steps: Int, grow: Boolean): Array[Boolean] =
    var src = mask
    var dst = new Array[Boolean](mask.length)
    val spare = new Array[Boolean](mask.length)
    for _ <- 0 until steps do
      morphStep(src, dst, grow)
      val free = if src eq mask then spare else src
      src = dst
      dst = free
    if src eq mask then mask.clone() else src

  /** Remove thin parts (whiskers, antennae, strings) from the shape: erode
    * it, then grow it back. A part that the erosion deletes fully does not
    * come back. The outline that goes out along a thin part and back gives a
    * tight group of dots with no space for the numbers. The removed parts
    * stay visible, because the detail layer draws them as faint lines. */
  private def withoutThinParts(mask: Array[Boolean]): Array[Boolean] =
    val out = morph(morph(mask, ThinPartPx, grow = false), ThinPartPx, grow = true)
    // The grow step must not add pixels that the shape did not have.
    var i = 0
    while i < out.length do
      out(i) = out(i) && mask(i)
      i += 1
    out

  /** The 8 Moore neighbours in clockwise order (y grows downward), starting
    * west: W NW N NE E SE S SW. */
  private val moore = Vector((-1, 0), (-1, -1), (0, -1), (1, -1), (1, 0), (1, 1), (0, 1), (-1, 1))

  /** Moore-neighbour boundary tracing of a single blob: start at its
    * row-major-first pixel (whose west neighbour is guaranteed background),
    * sweep the Moore neighbourhood clockwise from the backtrack pixel, step to
    * the first foreground hit, repeat. Terminates on returning to the exact
    * start state (start pixel with the original backtrack), which closes the
    * loop without double-tracing; the step cap is a belt-and-braces guard. */
  private def traceBoundary(comp: Array[Boolean]): Vector[(Int, Int)] =
    val w = Raster
    def at(x: Int, y: Int): Boolean = x >= 0 && x < w && y >= 0 && y < w && comp(y * w + x)
    val startIdx = comp.indexWhere(identity)
    if startIdx < 0 then return Vector.empty
    val sx = startIdx % w
    val sy = startIdx / w
    val origBack = (sx - 1, sy)
    val contour = mutable.ArrayBuffer((sx, sy))
    var cur = (sx, sy)
    var back = origBack
    var done = false
    var steps = 0
    val cap = 6 * w * w
    while !done && steps < cap do
      steps += 1
      val d0 = moore.indexOf((back._1 - cur._1, back._2 - cur._2))
      var k = 1
      var moved = false
      var lastChecked = back
      while k <= 8 && !moved do
        val d = (d0 + k) % 8
        val next = (cur._1 + moore(d)._1, cur._2 + moore(d)._2)
        if at(next._1, next._2) then
          back = lastChecked
          cur = next
          moved = true
        else
          lastChecked = next
        k += 1
      if !moved then done = true // isolated pixel — nothing to trace
      else if cur == (sx, sy) && back == origBack then done = true
      else contour += cur
    contour.toVector

  /** How faithfully the dots' straight-line polygon covers the silhouette:
    * fill it on a scratch canvas and compare pixels (intersection over union)
    * with the component mask. This is the recognisability gate. */
  /** A shape mask packed in bits (1/8 of the memory of a Boolean array),
    * so that the session can keep the masks of all pictures. */
  private final class Bits(mask: Array[Boolean]):
    // Only the words and the length stay; the Boolean array does not.
    private val size = mask.length
    private val words = new Array[Int]((size + 31) / 32)
    mask.indices.foreach(i => if mask(i) then words(i >> 5) |= 1 << (i & 31))
    def apply(i: Int): Boolean = ((words(i >> 5) >>> (i & 31)) & 1) != 0
    def toArray: Array[Boolean] = Array.tabulate(size)(apply)

  private def polygonIoU(comp: Bits, poly: Vector[(Double, Double)]): Double =
    if poly.size < 3 then return 0.0
    val ctx = scratchCtx()
    ctx.fillStyle = "#000"
    ctx.beginPath()
    ctx.moveTo(poly.head._1, poly.head._2)
    poly.tail.foreach((x, y) => ctx.lineTo(x, y))
    ctx.closePath()
    ctx.fill()
    val data = ctx.getImageData(0, 0, Raster, Raster).data
    var inter = 0
    var union = 0
    var i = 0
    while i < Raster * Raster do
      val a = comp(i)
      val b = data(i * 4 + 3) > 127
      if a && b then inter += 1
      if a || b then union += 1
      i += 1
    if union == 0 then 0.0 else inter.toDouble / union

  // ---------- detail layer: the printed "eye" that anchors recognition ----------

  /** Binary erosion by a (2r+1)² square, as two 1D min passes. */
  private def erode(mask: Array[Boolean], r: Int): Array[Boolean] =
    val w = Raster
    def pass(src: Array[Boolean], horizontal: Boolean): Array[Boolean] =
      val out = new Array[Boolean](src.length)
      var y = 0
      while y < w do
        var x = 0
        while x < w do
          var ok = true
          var k = -r
          while ok && k <= r do
            val (nx, ny) = if horizontal then (x + k, y) else (x, y + k)
            if nx < 0 || nx >= w || ny < 0 || ny >= w || !src(ny * w + nx) then ok = false
            k += 1
          out(y * w + x) = ok
          x += 1
        y += 1
      out
    pass(pass(mask, true), false)

  /** Faint line-art recovered from the emoji itself: colour edges deep inside
    * the silhouette (the eye, the smile, the fin) plus the outlines of small
    * detached parts (a rocket's flame), which paper dot-to-dots would print.
    * The erosion margin keeps anything near the main outline out — the
    * outline is the puzzle. */
  private def detailLayer(
      data: js.typedarray.Uint8ClampedArray,
      mask: Array[Boolean],
      comp: Array[Boolean]
  ): String =
    val w = Raster
    val interior = erode(mask, EdgeMargin)
    val edges = new Array[Boolean](mask.length)
    var y = 1
    while y < w - 1 do
      var x = 1
      while x < w - 1 do
        val i = y * w + x
        if interior(i) then
          // strongest channel step across this pixel, horizontally or vertically
          var grad = 0
          var c = 0
          while c < 3 do
            val gx = math.abs(data((i + 1) * 4 + c) - data((i - 1) * 4 + c))
            val gy = math.abs(data((i + w) * 4 + c) - data((i - w) * 4 + c))
            if gx > grad then grad = gx
            if gy > grad then grad = gy
            c += 1
          if grad > EdgeThreshold then edges(i) = true
        else if mask(i) && !comp(i) then
          // detached part: draw its silhouette (pixels touching background)
          if !mask(i - 1) || !mask(i + 1) || !mask(i - w) || !mask(i + w) then edges(i) = true
        x += 1
      y += 1
    val ctx = scratchCtx()
    val out = ctx.createImageData(w, w)
    def plot(i: Int): Unit =
      out.data(i * 4) = 60
      out.data(i * 4 + 1) = 60
      out.data(i * 4 + 2) = 60
      out.data(i * 4 + 3) = 210
    // One-pixel dilation: single-pixel edge lines all but vanish once the
    // raster is scaled down to a print board, so thicken them to ~3px.
    var i = w + 1
    while i < mask.length - w - 1 do
      if edges(i) then
        plot(i)
        plot(i - 1)
        plot(i + 1)
        plot(i - w)
        plot(i + w)
      i += 1
    ctx.putImageData(out, 0, 0)
    scratchCanvas.toDataURL("image/png")

  // ---------- assembly ----------

  /** The canvas work of one picture, done once for all recipes and
    * boards: the reveal image (empty when not asked for), the shape mask,
    * its contour (raster px) and the detail layer (made when it is first
    * read, from a new raster: the pixel data is too large to keep). */
  private final class Prepared(val emoji: String, val imageUrl: String, val comp: Bits, val contour: Vector[Pt]):
    lazy val detailUrl: String =
      val r = rasterize(emoji)
      // The removal of thin parts also takes a rim of single pixels off
      // corners and bumps. Those pixels are not a detached part: drawn
      // as detail, they would show pieces of the outline, which is the
      // puzzle. Thus the detail layer gets the shape grown back past
      // that rim, and only real thin parts stay outside it.
      detailLayer(r.data, alphaMask(r.data), morph(comp.toArray, ThinPartPx + 2, grow = true))

  private def prepare(emoji: String, withImage: Boolean = true): Either[String, Prepared] =
    val r = rasterize(emoji)
    val mask = alphaMask(r.data)
    // The removal of thin parts can cut the shape in two, thus take the
    // largest blob again.
    val (comp, size) = largestComponent(withoutThinParts(largestComponent(mask)._1))
    if size < Raster * Raster * 0.04 then Left("blob too small")
    else
      val contour = traceBoundary(comp)
      if contour.size < 80 then Left("contour too short")
      else Right(Prepared(emoji, if withImage then r.url else "", Bits(comp), contour.map((x, y) => (x.toDouble, y.toDouble))))

  /** The prepared pictures of printed sheets (no reveal image). A new
    * recipe or board then does not trace the picture again. Kept only when
    * the state of the picture font is final. */
  private val preparedCache = mutable.Map.empty[String, Either[String, Prepared]]

  private def preparedForSheet(emoji: String): Either[String, Prepared] =
    preparedCache.getOrElse(emoji, {
      val result = prepare(emoji, withImage = false)
      if Pictures.colorFontFinal then preparedCache(emoji) = result
      result
    })

  /** A puzzle and how it was made: the IoU of its outline and the gap
    * factor that gave clear labels (for the /lab page). */
  final case class Traced(puzzle: Puzzle, iou: Double, gapFactor: Double)

  /** The dots in the view, numbered from the start dot, with their labels. */
  private def laidOut(raster: Vector[Pt], board: Board, labels: Vector[String]): (Vector[Dot], DotGeometry.ViewFit) =
    val fit = DotGeometry.toView(raster, Raster)
    val start = DotGeometry.startIndex(fit.pts, board)
    val rotated = fit.pts.drop(start) ++ fit.pts.take(start)
    (DotGeometry.placeLabels(rotated, labels.take(rotated.size), board), fit)

  /** The puzzle of a prepared picture for a recipe, a board and labels
    * (`labels.size >= recipe.maxDots`). The gap between dots grows when a
    * label is not clear (see [[DotGeometry.GapFactors]]); Left when no gap
    * gives a faithful outline with clear labels. */
  private def build(p: Prepared, recipe: DotRecipe, board: Board, labels: Vector[String]): Either[String, Traced] =
    val gapPx = DotGeometry.gapMm(board, labels.take(recipe.maxDots)) / board.mm / DotGeometry.viewScale(p.contour)
    def attempt(factors: List[Double]): Either[String, Traced] = factors match
      case Nil => Left("labels not clear")
      case f :: rest =>
        chooseDots(p.contour, recipe, gapPx * f, polygonIoU(p.comp, _)) match
          case None => Left("can't stay faithful within dot budget")
          case Some(raster) =>
            val (dots, fit) = laidOut(raster, board, labels)
            if DotGeometry.unclear(dots, board).nonEmpty then attempt(rest)
            else Right(Traced(Puzzle(p.emoji, dots, p.imageUrl, p.detailUrl, fit.imgX, fit.imgY, fit.imgSize), polygonIoU(p.comp, raster), f))
    attempt(DotGeometry.GapFactors)

  /** Trace one picture into a puzzle, or the reason why not (the /lab page
    * shows the reason). */
  private def traceInfo(emoji: String, recipe: DotRecipe, board: Board, labels: Vector[String]): Either[String, Traced] =
    prepare(emoji).flatMap(build(_, recipe, board, labels))

  /** The numbers 1, 2, 3, … */
  private def numbers(n: Int): Vector[String] = Vector.tabulate(n)(i => (i + 1).toString)

  /** The puzzles of printed sheets, per (picture, recipe, board, labels).
    * The trace of a picture is the same each time with the same font, thus
    * this only saves work. A result is kept only when the state of the
    * picture font is final. */
  private val sheetCache = mutable.Map.empty[(String, DotRecipe, Board, Vector[String]), Either[String, Puzzle]]

  /** The printed puzzle of a picture, or the reason why the picture cannot
    * make one for this recipe, board and labels. It has no reveal image. */
  def sheetPuzzle(emoji: String, recipe: DotRecipe, board: Board, labels: Vector[String]): Either[String, Puzzle] =
    val key = (emoji, recipe, board, labels)
    sheetCache.getOrElse(key, {
      val result = preparedForSheet(emoji).flatMap(build(_, recipe, board, labels)).map(_.puzzle)
      if Pictures.colorFontFinal then sheetCache(key) = result
      result
    })

  /** Whether an emoji traces well is a fixed property of this platform's
    * font, so rejections are remembered and never re-traced. */
  private val knownBad = mutable.Set.empty[String]

  /** `avoid` keeps a new draw from repeating the picture the caller already
    * has (the current board). */
  def makePuzzle(rng: Random, avoid: String = ""): Puzzle =
    var attempts = 0
    var result: Option[Puzzle] = None
    while result.isEmpty && attempts < 30 do
      val e = pool(rng.nextInt(pool.size))
      if e != avoid && !knownBad(e) then
        result = traceInfo(e, InAppRecipe, Board.InApp, numbers(InAppRecipe.maxDots)).toOption.map(_.puzzle)
        // A late font: the trace used the emoji of the device. Do not
        // remember that rejection, the picture font can give a good trace.
        if result.isEmpty && Pictures.colorFontFinal then knownBad += e
      attempts += 1
    result.getOrElse(starPuzzle(Board.InApp, numbers(10)))

  /** Last-resort puzzle if every traced emoji is rejected (e.g. a platform
    * with no colour-emoji font at all): a five-point star from pure maths. */
  def starPuzzle(board: Board, labels: Vector[String]): Puzzle =
    val c = Raster / 2.0
    val pts = Vector.tabulate(10) { i =>
      val a = -math.Pi / 2 + i * math.Pi / 5
      val r = if i % 2 == 0 then Raster * 0.42 else Raster * 0.18
      (c + r * math.cos(a), c + r * math.sin(a))
    }
    val (dots, fit) = laidOut(pts, board, labels)
    Puzzle("⭐", dots, "", "", fit.imgX, fit.imgY, fit.imgSize)

  // ---------- UI ----------

  // Tracing draws the picture on a canvas, thus wait for the picture font.
  def render(): HtmlElement = Pictures.whenDrawable(renderReady())

  private def renderReady(): HtmlElement =
    // The dev lab lives outside the mode chooser; resolve it reactively so
    // URL edits within the activity (chooser ↔ /lab) re-render correctly.
    val labPage: Signal[Option[String]] = Routing.router.currentPageSignal.map {
      case Page.Activity(`id`, "lab" :: rest) => Some(rest.headOption.getOrElse("0"))
      case _ => None
    }.distinct
    div(
      child <-- labPage.map {
        case Some("levels") => renderLevels()
        case Some(page) => renderLab(page.toIntOption.getOrElse(0))
        case None =>
          ModeChooser.render(id, List(
            Mode(
              id = "in-app",
              label = _.mode.inApp,
              render = () => renderPlay()
            ),
            Mode(
              id = "print",
              label = _.mode.offline,
              materials = List(_.offline.materials.printer, _.offline.materials.paperPen),
              hint = Some(_.offline.dotToDot.sheetHint),
              render = () => SheetBuilder.printPage(DotToDotSheet.sheetSpec, id,
                RulesCard.render(List(RulesCard.fromRules(_.offline.dotToDot.rules))))
            )
          ))
      }
    )

  private def renderPlay(): HtmlElement =
    val rng = new Random()
    val puzzle = Var(makePuzzle(rng))
    // Dots connected so far; tapping dot k (0-based) when progress == k links
    // it in. progress == dots.size means the loop is closed — picture done.
    val progress = Var(0)

    def newPicture(): Unit =
      puzzle.set(makePuzzle(rng, avoid = puzzle.now().emoji))
      progress.set(0)

    div(
      cls := "stack-lg",
      p(cls := "dots-instruction muted center no-print", child.text <-- s(_.dotToDot.instruction)),
      child <-- puzzle.signal.map(p => board(p, progress)),
      child <-- puzzle.signal.combineWith(progress.signal).map((p, k) => k >= p.dots.size).distinct.map {
        case true  => wonView(newPicture)
        case false =>
          div(
            cls := "row dots-controls no-print",
            styleAttr := "justify-content: center;",
            Components.ghost(s(_.dotToDot.newGame), newPicture())
          )
      }
    )

  /** The raster square mapped into view units, for both image layers. */
  private def imageLayer(p: Puzzle, url: String, cssClass: String): SvgElement =
    svg.image(
      svg.cls := cssClass,
      svg.x := fmt(p.imgX),
      svg.y := fmt(p.imgY),
      svg.width := fmt(p.imgSize),
      svg.height := fmt(p.imgSize),
      svg.href := url
    )

  private def board(p: Puzzle, progress: Var[Int]): SvgElement =
    val n = p.dots.size
    val doneSig = progress.signal.map(_ >= n)

    def tap(i: Int): Unit = progress.update(k => if i == k then k + 1 else k)

    // The drawn line: dots connected so far, closing back to dot 1 at the end.
    def pathPoints(k: Int): String =
      val sel = if k >= n then p.dots :+ p.dots.head else p.dots.take(k)
      sel.map(d => s"${fmt(d.x)},${fmt(d.y)}").mkString(" ")

    svg.svg(
      svg.cls <-- doneSig.map(d => if d then "dots-svg is-done" else "dots-svg"),
      svg.viewBox := s"0 0 ${View.toInt} ${View.toInt}",
      // The real picture sits exactly under the traced outline, invisible
      // until the loop closes — the reveal is the reward.
      if p.imageUrl.nonEmpty then imageLayer(p, p.imageUrl, "dots-reveal") else emptyNode,
      if p.detailUrl.nonEmpty then imageLayer(p, p.detailUrl, "dots-detail") else emptyNode,
      svg.polyline(svg.cls := "dots-path", svg.points <-- progress.signal.map(pathPoints)),
      p.dots.zipWithIndex.map { (d, i) =>
        svg.g(
          // No "you're next" highlight: spotting the next number is the
          // whole exercise, so only already-linked dots change colour.
          svg.cls <-- progress.signal.map(k => if i < k then "dots-dot is-linked" else "dots-dot"),
          onPointerDown --> (_ => tap(i)),
          svg.circle(svg.cls := "dots-hit", svg.cx := fmt(d.x), svg.cy := fmt(d.y), svg.r := "4.5"),
          svg.circle(svg.cls := "dots-mark", svg.cx := fmt(d.x), svg.cy := fmt(d.y), svg.r := fmt(Board.InApp.dotR)),
          svg.text(
            svg.cls := "dots-num",
            svg.x := fmt(d.lx),
            svg.y := fmt(d.ly),
            svg.textAnchor := "middle",
            svg.dominantBaseline := "central",
            d.text
          )
        )
      }
    )

  private def fmt(v: Double): String = f"$v%.2f"

  private def wonView(newPicture: () => Unit): HtmlElement =
    div(
      cls := "handoff card",
      div(cls := "handoff__title", child.text <-- s(_.dotToDot.won)),
      button(
        cls := "btn btn--lg",
        child.text <-- s(_.dotToDot.newGame),
        onClick --> (_ => newPicture())
      )
    )

  // ---------- coloring pages ----------
  //
  // Not surfaced anywhere yet: the outlines this produces aren't good enough
  // for a coloring book (the detail layer reads as noise at print size).
  // Kept for a future quality pass — see docs/workbook.md.

  /** A coloring page reuses the same emoji → silhouette pipeline, but keeps a
    * fine RDP tolerance so the outline stays smooth and skips the numbered
    * dots entirely: the outline plus the interior detail layer prints as line
    * art to colour in. */
  final case class Coloring(
      emoji: String,
      outline: Vector[(Double, Double)],
      detailUrl: String,
      imgX: Double,
      imgY: Double,
      imgSize: Double
  )

  private def traceColoring(emoji: String): Option[Coloring] =
    val r = rasterize(emoji)
    val mask = alphaMask(r.data)
    val (comp, size) = largestComponent(mask)
    if size < Raster * Raster * 0.04 then None
    else
      val contour = traceBoundary(comp)
      if contour.size < 80 then None
      else
        val pts = rdpClosed(contour.map((x, y) => (x.toDouble, y.toDouble)), 1.6)
        // The same scale-into-view transform as `assemble`, minus the dots.
        val minX = pts.map(_._1).min
        val maxX = pts.map(_._1).max
        val minY = pts.map(_._2).min
        val maxY = pts.map(_._2).max
        val k = (View - 2 * Pad) / math.max(maxX - minX, maxY - minY).max(1e-9)
        val offX = (View - (maxX - minX) * k) / 2
        val offY = (View - (maxY - minY) * k) / 2
        Some(Coloring(
          emoji,
          pts.map((x, y) => ((x - minX) * k + offX, (y - minY) * k + offY)),
          detailLayer(r.data, mask, comp),
          imgX = (0 - minX) * k + offX,
          imgY = (0 - minY) * k + offY,
          imgSize = Raster * k
        ))

  /** Coloring is far less demanding than dot placement (no dot-count budget),
    * so it has its own attempt loop and ignores `knownBad`. */
  def makeColoring(rng: Random, avoid: String = ""): Coloring =
    var attempts = 0
    var result: Option[Coloring] = None
    while result.isEmpty && attempts < 30 do
      val e = pool(rng.nextInt(pool.size))
      if e != avoid then result = traceColoring(e)
      attempts += 1
    result.getOrElse {
      val star = starPuzzle(Board.InApp, numbers(10))
      Coloring("⭐", star.dots.map(d => (d.x, d.y)), "", 0, 0, 0)
    }

  /** One printed coloring page, as a bare body for composed documents like
    * workbooks. */
  def coloringSheetBody(rng: Random = new Random()): HtmlElement =
    val c = makeColoring(rng)
    div(
      cls := "dots-coloring-board",
      dataAttr("emoji") := c.emoji,
      svg.svg(
        svg.cls := "dots-coloring-svg",
        svg.viewBox := s"0 0 ${View.toInt} ${View.toInt}",
        if c.detailUrl.nonEmpty then
          svg.image(
            svg.cls := "dots-detail",
            svg.x := fmt(c.imgX),
            svg.y := fmt(c.imgY),
            svg.width := fmt(c.imgSize),
            svg.height := fmt(c.imgSize),
            svg.href := c.detailUrl
          )
        else emptyNode,
        svg.polygon(
          svg.cls := "dots-coloring-outline",
          svg.points := c.outline.map((x, y) => s"${fmt(x)},${fmt(y)}").mkString(" ")
        )
      )
    )

  // ---------- lab: generator eyeball page (dev only, not in any menu) ----------

  /** One card per pool emoji with the *finished* puzzle of each dot level
    * (2 per page board, numbers) as a kid would see it on paper —
    * straight-line outline plus the detail layer — next to the stats, so
    * the generator can be judged at a glance. Paged (/lab/0, /lab/1, …) so
    * screenshots stay readable. */
  private val LabPageSize = 8

  private def renderLab(pageIdx: Int): HtmlElement =
    import DotToDotSheet.{Labels, Level, PerPage, SheetConfig}
    div(
      cls := "dots-lab",
      pool.slice(pageIdx * LabPageSize, (pageIdx + 1) * LabPageSize).map { e =>
        prepare(e) match
          case Left(reason) =>
            div(cls := "dots-lab-card dots-lab-card--rejected", div(cls := "dots-lab-meta", s"$e  rejected: $reason"))
          case Right(prep) =>
            div(
              cls := "dots-lab-card dots-lab-card--levels",
              Level.values.toList.map { level =>
                val c = SheetConfig(level, Labels.N1, PerPage.X2, hint = false)
                val r = DotToDotSheet.recipe(c, AppState.lang.now())
                build(prep, r, c.perPage.board, numbers(r.maxDots)) match
                  case Right(t) =>
                    div(
                      cls := "dots-lab-level",
                      div(cls := "dots-lab-meta", s"$e $level  ${t.puzzle.dots.size} dots  ${math.round(t.iou * 100)}%  gap ×${t.gapFactor}"),
                      labBoard(t.puzzle)
                    )
                  case Left(reason) =>
                    div(cls := "dots-lab-level dots-lab-card--rejected", div(cls := "dots-lab-meta", s"$e $level  rejected: $reason"))
              }
            )
      }
    )

  /** /lab/levels: for each dot level, how many pictures make a puzzle on
    * each board size (numbers) and with each label kind (4 per page), and
    * which pictures pass. The pictures are traced one by one with a pause
    * between them, so the page stays responsive. */
  private def renderLevels(): HtmlElement =
    import DotToDotSheet.{Labels, Level, PerPage, SheetConfig}
    val lang = AppState.lang.now()
    val combos: Vector[SheetConfig] =
      (for l <- Level.values.toVector; p <- PerPage.values.toVector yield SheetConfig(l, Labels.N1, p, hint = false)) ++
        (for l <- Level.values.toVector; k <- Vector(Labels.By2, Labels.By5, Labels.By10, Labels.Abc)
          yield SheetConfig(l, k, PerPage.X4, hint = false))
    def comboId(c: SheetConfig): String =
      val board = c.perPage match
        case PerPage.X1 => "one"
        case PerPage.X2 => "two"
        case PerPage.X4 => "four"
      s"${c.level}-$board-${c.labels}".toLowerCase
    val rows = Var(Vector.empty[(String, Vector[Either[String, Traced]])])
    val done = Var(false)
    def step(i: Int): Unit =
      if i >= pool.size then done.set(true)
      else
        val e = pool(i)
        val results = prepare(e) match
          case Left(reason) => combos.map(_ => Left(reason))
          case Right(prep) =>
            combos.map { c =>
              val r = DotToDotSheet.recipe(c, lang)
              build(prep, r, c.perPage.board, DotToDotSheet.labelTexts(c.labels, lang, r.maxDots))
            }
        rows.update(_ :+ (e, results))
        val _ = js.timers.setTimeout(0)(step(i + 1))
    def cell(r: Either[String, Traced]): HtmlElement = r match
      case Right(t) => td(cls := "dots-lab-pass", s"${t.puzzle.dots.size}${if t.gapFactor > 1 then "+" else ""}")
      case Left(reason) => td(cls := "dots-lab-fail", title := reason, "✗")
    div(
      cls := "dots-lab-levels",
      onMountCallback(_ => step(0)),
      child.maybe <-- done.signal.map(d => Option.when(d)(div(dataAttr("testid") := "dtd-lab-done", "done"))),
      table(
        thead(tr(th("picture"), combos.map(c => th(comboId(c))))),
        tbody(
          tr(
            td("passing"),
            combos.indices.map(k =>
              td(dataAttr("testid") := s"dtd-lab-count-${comboId(combos(k))}",
                child.text <-- rows.signal.map(_.count(_._2(k).isRight).toString)))
          ),
          children <-- rows.signal.map(_.map((e, rs) => tr(td(e), rs.map(cell))))
        )
      )
    )
  private def labBoard(p: Puzzle): SvgElement =
    svg.svg(
      svg.cls := "dots-lab-svg",
      svg.viewBox := s"0 0 ${View.toInt} ${View.toInt}",
      // Half-opacity reveal under the outline: any transform bug shows as the
      // outline ghosting away from the picture.
      if p.imageUrl.nonEmpty then imageLayer(p, p.imageUrl, "dots-lab-reveal") else emptyNode,
      if p.detailUrl.nonEmpty then imageLayer(p, p.detailUrl, "dots-detail") else emptyNode,
      svg.polygon(
        svg.cls := "dots-lab-outline",
        svg.points := p.dots.map(d => s"${fmt(d.x)},${fmt(d.y)}").mkString(" ")
      ),
      p.dots.map(d =>
        svg.circle(svg.cls := "dots-lab-mark", svg.cx := fmt(d.x), svg.cy := fmt(d.y), svg.r := "0.9")
      )
    )
