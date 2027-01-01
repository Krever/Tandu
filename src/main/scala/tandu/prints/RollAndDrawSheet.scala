package tandu.prints

import com.raquo.laminar.api.L.*
import com.raquo.laminar.codecs.StringAsIsCodec
import tandu.i18n.Strings
import tandu.ui.SheetBuilder
import tandu.ui.Components.s

import scala.util.Random

/** The printed Roll and draw sheet: a chart and a big drawing frame on
  * each A4 page. The chart has one column for each face of a die (1 to 6)
  * and one row for each part of a creature (body, eyes, mouth, arms, legs,
  * a thing on top). The child rolls a real die for each row and draws the
  * part in the column of that number. The seed chooses the parts and
  * their order, so each page has a different chart. The only setting is
  * the theme: monster, robot or alien. */
object RollAndDrawSheet:

  enum Theme(val token: String, val letter: Char):
    case Monster extends Theme("monster", 'm')
    case Robot extends Theme("robot", 'r')
    case Alien extends Theme("alien", 'a')

  /** The recipe: only the theme. */
  final case class SheetConfig(theme: Theme)

  val defaultConfig: SheetConfig = SheetConfig(Theme.Monster)

  /** The rows of the chart, from top to bottom. */
  enum Row(val token: String):
    case Body extends Row("body")
    case Eyes extends Row("eyes")
    case Mouth extends Row("mouth")
    case Arms extends Row("arms")
    case Legs extends Row("legs")
    case Top extends Row("top")

  /** The faces of a die: a column of the chart for each. */
  val Faces = 6

  // ---------- codec ----------

  /** The recipe as one URL path segment: the theme token, for example
    * `robot`. */
  def encodeConfig(c: SheetConfig): String = c.theme.token

  /** The recipe from a URL path segment. A bad or missing theme gives the
    * theme of [[defaultConfig]]. Other tokens (for example the page count
    * `p3`) are ignored. */
  def decodeConfig(token: String): SheetConfig =
    token.split('.').foldLeft(defaultConfig) { (c, t) =>
      Theme.values.find(_.token == t).fold(c)(th => c.copy(theme = th))
    }

  // ---------- pages ----------

  /** The parts of all themes for a row. */
  def partsOf(row: Row): List[RollAndDrawParts.Part] = row match
    case Row.Body  => RollAndDrawParts.body
    case Row.Eyes  => RollAndDrawParts.eyes
    case Row.Mouth => RollAndDrawParts.mouth
    case Row.Arms  => RollAndDrawParts.arms
    case Row.Legs  => RollAndDrawParts.legs
    case Row.Top   => RollAndDrawParts.top

  /** The parts of `row` for `theme`. Each theme has at least [[Faces]]
    * parts for each row (a unit test checks this). */
  def poolOf(theme: Theme, row: Row): List[RollAndDrawParts.Part] =
    partsOf(row).filter(_.themes.contains(theme.letter))

  /** One page: for each row, the parts of the columns 1 to 6. */
  final case class Chart(rows: Vector[(Row, Vector[RollAndDrawParts.Part])])

  /** One chart from `rng`: for each row, [[Faces]] different parts of the
    * theme in a random order. */
  private def chartOf(theme: Theme, rng: Random): Chart =
    Chart(Row.values.toVector.map(r => r -> rng.shuffle(poolOf(theme, r)).take(Faces).toVector))

  /** `n` charts from one seed. Page k does not change when pages are added
    * after it: the pages take their parts from one random sequence, in
    * order. */
  def sheetPages(c: SheetConfig, n: Int, seed: Long): IndexedSeq[Chart] =
    val rng = new Random(seed)
    IndexedSeq.fill(n)(chartOf(c.theme, rng))

  // ---------- body ----------

  /** The drawing of one part, in its 100 × 100 box. */
  private def partSvg(part: RollAndDrawParts.Part): SvgElement =
    svg.svg(
      svg.cls := "rd-part",
      svg.viewBox := "0 0 100 100",
      // Attributes, not CSS: a shape with its own fill (for example white
      // teeth) keeps it, and the other shapes take these.
      svg.fill := "none",
      svg.stroke := "#111",
      svg.strokeWidth := "3",
      svg.strokeLineCap := "round",
      svg.strokeLineJoin := "round",
      part.shapes.map { shape =>
        svg.svgTag[org.scalajs.dom.SVGElement](shape.tag)(
          shape.attrs.map((name, value) =>
            if name == "class" then svg.cls := value else svg.svgAttr(name, StringAsIsCodec, None) := value)
        )
      }
    )

  /** The dots of each face of a die, in a 100 × 100 box. */
  private val Pips: Map[Int, List[(Int, Int)]] = Map(
    1 -> List((50, 50)),
    2 -> List((28, 28), (72, 72)),
    3 -> List((26, 26), (50, 50), (74, 74)),
    4 -> List((28, 28), (72, 28), (28, 72), (72, 72)),
    5 -> List((26, 26), (74, 26), (50, 50), (26, 74), (74, 74)),
    6 -> List((28, 24), (72, 24), (28, 50), (72, 50), (28, 76), (72, 76))
  )

  /** A die face with `n` dots; the number is for screen readers. */
  private def dieFace(n: Int): SvgElement =
    svg.svg(
      svg.cls := "rd-die",
      svg.viewBox := "0 0 100 100",
      svg.svgAttr("role", StringAsIsCodec, None) := "img",
      svg.svgAttr("aria-label", StringAsIsCodec, None) := n.toString,
      svg.rect(svg.x := "4", svg.y := "4", svg.width := "92", svg.height := "92", svg.rx := "14", svg.cls := "rd-die__face"),
      Pips(n).map((x, y) => svg.circle(svg.cx := x.toString, svg.cy := y.toString, svg.r := "9", svg.cls := "rd-die__pip"))
    )

  private def rowName(r: Row)(str: Strings): String =
    val rows = str.rollAndDraw.rows
    r match
      case Row.Body  => rows.body
      case Row.Eyes  => rows.eyes
      case Row.Mouth => rows.mouth
      case Row.Arms  => rows.arms
      case Row.Legs  => rows.legs
      case Row.Top   => rows.top

  /** The texts of a theme. */
  def themeOf(t: Theme)(str: Strings): Strings.RollTheme = t match
    case Theme.Monster => str.rollAndDraw.monster
    case Theme.Robot   => str.rollAndDraw.robot
    case Theme.Alien   => str.rollAndDraw.alien

  def body(c: SheetConfig, chart: Chart): HtmlElement =
    val theme = themeOf(c.theme)
    div(
      cls := s"rd-page rd-page--${c.theme.token}",
      dataAttr("testid") := "rd-page",
      p(cls := "rd-note", child.text <-- s(_.rollAndDraw.note)),
      table(
        cls := "rd-chart",
        thead(
          tr(
            th(cls := "rd-chart__corner", child.text <-- s(_.rollAndDraw.roll)),
            (1 to Faces).map(n => th(cls := "rd-chart__face", dieFace(n)))
          )
        ),
        tbody(
          chart.rows.map { (row, parts) =>
            tr(
              dataAttr("testid") := s"rd-row-${row.token}",
              th(cls := "rd-chart__row", child.text <-- s(rowName(row))),
              parts.map(part => td(cls := "rd-chart__cell", partSvg(part)))
            )
          }
        )
      ),
      div(
        cls := "rd-frame",
        span(cls := "rd-frame__label", child.text <-- s(theme(_).frame)),
        p(cls := "rd-frame__name", child.text <-- s(theme(_).named), span(cls := "rd-frame__line"))
      )
    )

  // ---------- form ----------

  private def sheetForm(config: Var[SheetConfig]): HtmlElement =
    SheetBuilder.form(
      SheetBuilder.formRow(_.rollAndDraw.theme, SheetBuilder.pills(
        "rd-theme", config.signal.map(_.theme),
        Theme.values.toList.map(t => (t, t.token, s(themeOf(t)(_).name))),
        t => config.update(_.copy(theme = t))))
    )

  // ---------- workbook ----------

  /** The workbook row label: the theme name, for example "Robot". */
  def tokenSummary(token: String): Strings => String =
    val c = decodeConfig(token)
    str => s"${str.rollAndDraw.name} · ${themeOf(c.theme)(str).name}"

  // ---------- sheet builder ----------

  lazy val sheetSpec: SheetBuilder.Spec[SheetConfig, Chart] = SheetBuilder.Spec(
    testIdPrefix = "rd",
    // One preset: the theme is not a level, so the panel shows no level
    // band; the theme is a row of the form.
    presets = List(SheetBuilder.Preset("default", _.rollAndDraw.name, defaultConfig)),
    encode = encodeConfig,
    decode = decodeConfig,
    title = c => themeOf(c.theme)(_).title,
    // The parts are pictures: the pages do not depend on the language.
    pagesOf = (c, n, seed, _) => sheetPages(c, n, seed),
    body = body,
    form = sheetForm,
    newLabel = _.rollAndDraw.newChart,
    // Only black and grey lines: no black-and-white switch.
    colour = false,
    // The theme is not a level: no "Custom" in the title and the footer.
    namesSettings = false
  )
