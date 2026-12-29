package tandu.activities

import com.raquo.laminar.api.L.*
import tandu.i18n.{Lang, Strings}
import tandu.ui.SheetBuilder
import tandu.ui.Components.s

import scala.util.Random

/** The printed math sheet: five kinds of puzzle page that check
  * themselves, one kind per page. A short form (page types, numbers up to,
  * crossing ten, pictures, answers) and presets set the recipe. */
object MathSheet:
  import MathPuzzles.{GateMaze, Pyramid, Row, Scale, gateMaze, practice, pyramids, scales, secretWords}
  import MathSums.{Ranges, crossingApplies, picturesApply}

  /** The kinds of page. The order is the order in the form and in the URL. */
  enum PageType:
    case Practice, Word, Pyramids, Path, Scales

  /** One puzzle page. */
  enum MathPage:
    case PracticeP(rows: Vector[Row])
    case WordP(words: Vector[MathPuzzles.Word])
    case PyramidsP(pyramids: Vector[Pyramid])
    case PathP(maze: GateMaze)
    case ScalesP(scales: Vector[Scale])

    def pageType: PageType = this match
      case PracticeP(_)    => PageType.Practice
      case WordP(_)        => PageType.Word
      case PyramidsP(_)    => PageType.Pyramids
      case PathP(_)        => PageType.Path
      case ScalesP(_)      => PageType.Scales

  // ---------- recipe ----------

  /** The recipe of a sheet. Crossing applies above 10 only, pictures at 10
    * only (Practice rows and Math maze). */
  final case class SheetConfig(types: Set[PageType], range: Int, crossing: Boolean, pictures: Boolean, answers: Boolean)

  extension (c: SheetConfig)
    /** The range is one of [[MathSums.Ranges]] (the smallest that holds the
      * value, else the largest); the switches that do not apply at that
      * range are off; there is at least one page type. */
    def clamped: SheetConfig =
      val range = Ranges.find(_ >= c.range).getOrElse(Ranges.last)
      c.copy(
        types = if c.types.isEmpty then sheetPresets.head.config.types else c.types,
        range = range,
        crossing = c.crossing && crossingApplies(range),
        pictures = c.pictures && picturesApply(range)
      )
    def withRange(n: Int): SheetConfig = c.copy(range = n).clamped
    /** Turn one page type on or off; the last type stays on. */
    def withType(t: PageType): SheetConfig = c.copy(types = SheetBuilder.toggle(c.types, t))

  import PageType.*

  val sheetPresets: List[SheetBuilder.Preset[SheetConfig]] = List(
    SheetBuilder.Preset("easy", _.mathPractice.easy.name,
      SheetConfig(Set(Path, Practice), 10, crossing = false, pictures = true, answers = false)),
    SheetBuilder.Preset("medium", _.mathPractice.medium.name,
      SheetConfig(Set(Word, Pyramids, Path, Scales), 20, crossing = false, pictures = false, answers = false)),
    SheetBuilder.Preset("hard", _.mathPractice.hard.name,
      SheetConfig(Set(Word, Pyramids, Path, Scales), 100, crossing = true, pictures = false, answers = false))
  )

  /** The settings token of a preset (the first preset for an unknown id),
    * for workbook rows. */
  def presetToken(presetId: String): String = SheetBuilder.presetToken(sheetSpec, presetId)

  /** The workbook row label: the preset name, otherwise the range and the
    * page types (for example "Up to 20 · Secret word, Math maze"). */
  def tokenSummary(token: String): Strings => String =
    val c = decodeConfig(token)
    SheetBuilder.presetName(sheetSpec, c).getOrElse { str =>
      val f = str.mathPractice.form
      val names = PageType.values.filter(c.types).map(t => pageText(t)(f).name).mkString(", ")
      s"${f.upTo} ${c.range} · $names"
    }

  // ---------- codec ----------

  /** The recipe as one URL path segment, for example
    * `practice-path.n10.pics`, with `.cross` and `.ans` when they are on. */
  def encodeConfig(c: SheetConfig): String =
    def flag(on: Boolean, t: String) = if on then s".$t" else ""
    s"${SheetBuilder.encodeSet(PageType.values, c.types)}.n${c.range}" +
      flag(c.crossing, "cross") + flag(c.pictures, "pics") + flag(c.answers, "ans")

  private val RangeToken = "n(\\d+)".r

  /** The recipe from a URL path segment. The order of tokens does not
    * matter. An empty segment gives the first preset. Otherwise a missing
    * or bad token keeps the value of the first preset, and flags are off
    * when missing. The result is clamped, so an edited or old link always
    * gives a valid recipe. */
  def decodeConfig(token: String): SheetConfig =
    val first = sheetPresets.head.config
    if token.isEmpty then first
    else
      val start = first.copy(crossing = false, pictures = false, answers = false)
      token.split('.').foldLeft(start) { (c, t) =>
        t match
          case "cross"       => c.copy(crossing = true)
          case "pics"        => c.copy(pictures = true)
          case "ans"         => c.copy(answers = true)
          // toIntOption: a digit run too long for an Int must not throw.
          case RangeToken(n) => n.toIntOption.fold(c)(v => c.copy(range = v))
          case _             => SheetBuilder.namedSet(PageType.values, t).fold(c)(v => c.copy(types = v))
      }.clamped

  // ---------- pages ----------

  export SheetBuilder.{AnswerEntry, SheetPage}

  /** Four solved pages, small, on one answer page. */
  val AnswersPerPage = 4

  /** One puzzle page of the given type. */
  def page(t: PageType, c: SheetConfig, lang: Lang, rng: Random): MathPage =
    val (r, x) = (c.range, c.crossing)
    t match
      case Practice => MathPage.PracticeP(practice(r, x, c.pictures, rng))
      case Word     => MathPage.WordP(secretWords(r, x, lang, rng))
      case Pyramids => MathPage.PyramidsP(pyramids(r, x, rng))
      case Path     => MathPage.PathP(gateMaze(r, x, c.pictures, rng))
      case Scales   => MathPage.ScalesP(scales(r, x, rng))

  /** `n` puzzle pages, one puzzle page per sheet page, then the answer
    * pages when answers are on (see [[SheetBuilder.withAnswers]]). The
    * page types go through shuffled rounds made for
    * [[SheetBuilder.MaxPages]] pages, so pages do not change when pages
    * are added. An answer is labelled with its page
    * number. */
  def sheetPages(c: SheetConfig, n: Int, seed: Long, lang: Lang): IndexedSeq[SheetPage[MathPage]] =
    val count = math.max(n, SheetBuilder.MaxPages)
    val order = new Random(seed)
    val types = SheetBuilder.rounds(PageType.values.toVector.filter(c.types), count, order)
    SheetBuilder.withAnswers(n, 1, AnswersPerPage, c.answers, seed) { (k, rng) =>
      Vector(page(types(k), c, lang, rng))
    }

  // ---------- sheet builder ----------

  lazy val sheetSpec: SheetBuilder.Spec[SheetConfig, SheetPage[MathPage]] = SheetBuilder.Spec(
    testIdPrefix = "mp",
    presets = sheetPresets,
    encode = encodeConfig,
    decode = decodeConfig,
    title = _ => _.mathPractice.printTitle,
    pagesOf = sheetPages,
    body = sheetBody,
    form = sheetForm,
    newLabel = form(_.newSheet),
    // Answers are not a level: a preset keeps them on or off, so
    // Answers on does not make the level "Custom".
    applyPreset = (cur, preset) => preset.copy(answers = cur.answers)
  )

  /** A label of the sheet form. */
  private def form(f: Strings.MathForm => String): Strings => String = str => f(str.mathPractice.form)

  private def pageText(t: PageType): Strings.MathForm => Strings.MathPageText = f => t match
    case Practice => f.practice
    case Word     => f.word
    case Pyramids => f.pyramids
    case Path     => f.path
    case Scales   => f.scales

  /** A box to write in; it shows the answer on a solved page. */
  private def slot(answer: String, solved: Boolean): HtmlElement =
    span(cls := "mps-slot", if solved then answer else "")

  private def pics(emoji: String, n: Int): HtmlElement = span(cls := "mps-pics", (0 until n).map(_ => span(emoji)))

  private def practiceBody(rows: Vector[Row], solved: Boolean): HtmlElement =
    div(
      cls := (if rows.exists(_.isPicture) then "mps-rows mps-rows--pics" else "mps-rows mps-rows--two"),
      rows.map { r =>
        val box = slot(r.answer, solved)
        div(
          cls := "mps-row",
          r match
            case Row.Count(e, n)       => Seq(pics(e, n), span(" = "), box)
            case Row.PicAdd(e, a, b)   => Seq(pics(e, a), span(" + "), pics(e, b), span(" = "), box)
            // All things are shown; the child crosses out `k` of them.
            case Row.TakeAway(e, t, k) => Seq(pics(e, t), span(s" − $k = "), box)
            case Row.Calc(sum)         => Seq(span(sum.text), span(" = "), box)
            case Row.Missing(sum)      =>
              Seq(span(s"${sum.a} ${if sum.plus then "+" else "−"} "), box, span(s" = ${sum.value}"))
            case Row.Compare(a, b)     => Seq(span(a.toString), box.amend(cls := "mps-slot--sign"), span(b.toString))
        )
      }
    )

  private def wordBody(words: Vector[MathPuzzles.Word], solved: Boolean): HtmlElement =
    div(
      cls := "mps-words",
      words.map { w =>
        div(
          cls := "mps-word-block",
          div(
            cls := "mps-word",
            w.word.zip(w.sums).map { (c, sum) =>
              div(cls := "mps-letter",
                div(cls := "mps-letter__box", if solved then c.toString else ""),
                div(cls := "mps-letter__sum", sum.text))
            }
          ),
          div(cls := "mps-key", w.key.map((v, c) => span(cls := "mps-key__pair", b(v.toString), s" = $c")))
        )
      }
    )

  private def pyramidsBody(ps: Vector[Pyramid], solved: Boolean): HtmlElement =
    div(
      cls := "mps-pyramids",
      ps.map { p =>
        div(
          cls := "mps-pyramid",
          p.bricks.zipWithIndex.map { (row, y) =>
            div(cls := "mps-prow", row.zipWithIndex.map { (v, x) =>
              val shown = p.shown(y)(x)
              div(cls := "mps-brick", cls("is-blank") := !shown, if shown || solved then v.toString else "")
            })
          }
        )
      }
    )

  /** The maze as SVG in mm: walls, gates on their passages, START and
    * the flag at the gaps in the outer wall; the route when solved. */
  private def mazeBody(m: GateMaze, solved: Boolean): HtmlElement =
    // Cell size and gate size: a gate fits between the gates of the next
    // passages, so gates never touch.
    val (cell, gw, gh) = if m.pictures then (35, 26, 14) else (25, 18, 8)
    val (w, h) = (m.cols * cell, m.rows * cell)
    def open(a: Int, b: Int) = m.passages((a, b))
    def line(x1: Int, y1: Int, x2: Int, y2: Int, width: Double): SvgElement =
      svg.line(svg.x1 := x1.toString, svg.y1 := y1.toString, svg.x2 := x2.toString, svg.y2 := y2.toString,
        svg.stroke := "#222", svg.strokeWidth := width.toString, svg.strokeLineCap := "square")
    val walls =
      for r <- 0 until m.rows; c <- 0 until m.cols; i = r * m.cols + c
        wall <- List(
          Option.when(r > 0 && !open(i - m.cols, i))(line(c * cell, r * cell, (c + 1) * cell, r * cell, 1.1)),
          Option.when(c > 0 && !open(i - 1, i))(line(c * cell, r * cell, c * cell, (r + 1) * cell, 1.1))
        ).flatten
      yield wall
    // The outer wall, with a gap at START (left of the first cell) and at
    // the flag (right of the last cell).
    val outer = List(
      line(0, 0, w, 0, 1.4), line(0, h, w, h, 1.4),
      line(0, cell, 0, h, 1.4), line(w, 0, w, h - cell, 1.4)
    )
    def centre(i: Int) = ((i % m.cols) * cell + cell / 2, (i / m.cols) * cell + cell / 2)
    val gates = m.gates.map { g =>
      val (ax, ay) = centre(g.a)
      val (bx, by) = centre(g.b)
      val (x, y) = ((ax + bx) / 2.0 - gw / 2.0, (ay + by) / 2.0 - gh / 2.0)
      // The door: a dashed bar across the whole passage, so no line can
      // go round the gate; the label sits on it.
      val door =
        if g.b == g.a + 1 then line(bx - cell / 2, by - cell / 2, bx - cell / 2, by + cell / 2, 0.9)
        else line(ax - cell / 2, ay + cell / 2, ax + cell / 2, ay + cell / 2, 0.9)
      svg.g(
        svg.cls := "mps-gate",
        door.amend(svg.strokeDashArray := "1.6 1.2", svg.strokeLineCap := "butt"),
        svg.rect(svg.x := x.toString, svg.y := y.toString, svg.width := gw.toString, svg.height := gh.toString,
          svg.rx := "1.5", svg.fill := "#fff", svg.stroke := "#222", svg.strokeWidth := "0.6"),
        g.face match
          case MathPuzzles.Face.Calc(sum) =>
            svg.text(svg.x := (x + gw / 2.0).toString, svg.y := (y + gh / 2.0 + 1.5).toString, svg.textAnchor := "middle",
              svg.fontSize := "4.2", svg.fontWeight := "600", sum.text)
          case MathPuzzles.Face.Things(emoji, spots) =>
            svg.g(svg.cls := "mps-pics", spots.map((sx, sy) =>
              svg.text(svg.cls := "mps-gate__thing", svg.x := (x + gw * sx / 100.0).toString, svg.y := (y + gh * sy / 100.0 + 1.2).toString,
                svg.textAnchor := "middle", svg.fontSize := "3.4", emoji)))
      )
    }
    val route = Option.when(solved)(svg.polyline(
      svg.points := m.route.map(centre).map((x, y) => s"$x,$y").mkString(" "),
      svg.fill := "none", svg.stroke := "#888", svg.strokeWidth := "2.2", svg.strokeLineJoin := "round"))
    div(
      cls := "mps-path-wrap",
      div(cls := "mps-target", m.target.toString),
      div(
        cls := "mps-maze",
        svg.svg(
          svg.viewBox := s"-2 -5 ${w + 11} ${h + 7}",
          svg.width := s"${w + 11}mm",
          // START above the gap in the outer wall, the flag right of the other gap.
          svg.text(svg.x := "0", svg.y := "-1.5", svg.fontSize := "3.2",
            svg.fontWeight := "700", child.text <-- s(form(_.start))),
          // The emoji font comes from the class on the group; the size
          // attribute on the text then wins over the class's font size.
          svg.g(svg.cls := "mps-pics",
            svg.text(svg.x := (w + 1).toString, svg.y := (h - cell / 2 + 2).toString, svg.fontSize := "6", "🏁")),
          route.toList,
          walls,
          outer,
          gates
        )
      )
    )

  /** A balance: the beam, the stand and a block per weight, centred on
    * its pan; the missing weight is an empty dashed block to write in (its
    * value when solved). */
  private def scaleSvg(sc: Scale, solved: Boolean): SvgElement =
    // The pan centres and half width: two blocks (2 × 34 + 4) fit on a pan.
    val (panL, panR, panHalf) = (64, 236, 40)
    def block(cx: Int, label: String, missing: Boolean): SvgElement =
      svg.g(
        svg.rect(svg.x := (cx - 17).toString, svg.y := "38", svg.width := "34", svg.height := "26", svg.rx := "4",
          svg.fill := (if missing then "#fff" else "#f2f2f2"), svg.stroke := "#222", svg.strokeWidth := "1.6",
          when(missing)(svg.strokeDashArray := "4 3")),
        svg.text(svg.x := cx.toString, svg.y := "57", svg.textAnchor := "middle", svg.fontSize := "17",
          svg.fontWeight := "700", svg.fill := (if missing && !solved then "#999" else "#111"), label)
      )
    def pan(cx: Int, weights: Vector[Int], missingAt: Option[Int]): Seq[SvgElement] =
      weights.indices.map { i =>
        val missing = missingAt.contains(i)
        block(cx - (weights.size - 1) * 19 + i * 38, if missing && !solved then "" else weights(i).toString, missing)
      }
    def line(x1: Int, y1: Int, x2: Int, y2: Int, w: Int): SvgElement =
      svg.line(svg.x1 := x1.toString, svg.y1 := y1.toString, svg.x2 := x2.toString, svg.y2 := y2.toString,
        svg.stroke := "#222", svg.strokeWidth := w.toString, svg.strokeLineCap := "round")
    svg.svg(
      svg.viewBox := "0 0 300 130",
      line(150, 20, 150, 118, 3),
      svg.polygon(svg.points := "130,124 170,124 150,108", svg.fill := "#222"),
      line(24, 68, 276, 68, 3),
      line(panL - panHalf, 68, panL + panHalf, 68, 6),
      line(panR - panHalf, 68, panR + panHalf, 68, 6),
      pan(panL, sc.left, Option.when(sc.missingLeft)(sc.missingAt)),
      pan(panR, sc.right, Option.when(!sc.missingLeft)(sc.missingAt))
    )

  private def scalesBody(scs: Vector[Scale], solved: Boolean): HtmlElement =
    div(cls := "mps-scales", scs.map(sc => div(cls := "mps-scale", scaleSvg(sc, solved))))

  /** One puzzle page: its heading and instruction, then the puzzles.
    * `solved` shows the answers (for the answer pages). */
  def body(page: MathPage, solved: Boolean): HtmlElement =
    val t = page.pageType
    val how: Strings => String = page match
      case MathPage.PathP(m) if m.pictures                  => form(_.pathPictures)
      case MathPage.PracticeP(rows) if rows.exists(_.isPicture) => form(_.practicePictures)
      case _                           => form(f => pageText(t)(f).how)
    div(
      cls := s"mps-sheet mps-sheet--${t.toString.toLowerCase}",
      div(cls := "mps-sheet__head",
        h3(cls := "mps-sheet__name", child.text <-- s(form(f => pageText(t)(f).name))),
        p(cls := "mps-sheet__how", child.text <-- s(how))),
      page match
        case MathPage.PracticeP(rows)           => practiceBody(rows, solved)
        case MathPage.WordP(words)              => wordBody(words, solved)
        case MathPage.PyramidsP(ps)             => pyramidsBody(ps, solved)
        case MathPage.PathP(m)                  => mazeBody(m, solved)
        case MathPage.ScalesP(scs)              => scalesBody(scs, solved)
    )

  /** Answers in a row on an answer page. */
  private val AnswerColumns = 2

  def sheetBody(@annotation.unused c: SheetConfig, page: SheetPage[MathPage]): HtmlElement =
    page match
      case SheetPage.Puzzles(ps) => div(ps.map(body(_, solved = false)))
      case SheetPage.Answers(entries) =>
        SheetBuilder.answersBody(entries, AnswerColumns) { p =>
          div(cls := "sb-answer-page", div(cls := "sb-answer-page__inner", body(p, solved = true)))
        }

  /** The form rows: page types, numbers up to, crossing ten, pictures,
    * answers. */
  private def sheetForm(config: Var[SheetConfig]): HtmlElement =
    val c = config.signal
    SheetBuilder.form(
      SheetBuilder.formRow(form(_.types), div(
        cls := "sb-chips",
        PageType.values.toList.map { t =>
          SheetBuilder.chip(s"mp-type-${t.toString.toLowerCase}", c.map(_.types(t)),
            s(form(f => pageText(t)(f).name)), () => config.update(_.withType(t)))
        }
      )),
      SheetBuilder.formRow(form(_.numbers), SheetBuilder.pills(
        "mp-range", c.map(_.range),
        Ranges.toList.map(r => (r, r.toString, Val(r.toString))),
        r => config.update(_.withRange(r)))),
      SheetBuilder.flag(config, "mp-crossing", form(_.crossing), _.crossing, k => k.copy(crossing = !k.crossing).clamped, c => crossingApplies(c.range)),
      SheetBuilder.flag(config, "mp-pictures", form(_.pictures), _.pictures, k => k.copy(pictures = !k.pictures).clamped, c => picturesApply(c.range)),
      SheetBuilder.flag(config, "mp-answers", _.printable.answers, _.answers, k => k.copy(answers = !k.answers))
    )
