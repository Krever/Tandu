package tandu.ui

import com.raquo.laminar.api.L.*
import com.raquo.laminar.nodes.RootNode
import org.scalajs.dom
import tandu.{AppState, Page, Routing}
import tandu.i18n.{Lang, Strings}
import tandu.ui.Components.s

import scala.util.Random

/** The sheet builder: presets, a form that edits one recipe value, all
  * the pages that will print, the page count, the print code and Print.
  * The preview and the printed pages come from the same recipe and the
  * same code (the seed). Therefore the print is exactly what the preview
  * shows, and the same code gives the same pages again.
  *
  * An activity supplies a [[Spec]]: its recipe type `C`, the page model `P`,
  * the codec of the recipe, the page generator, the sheet body and the form
  * rows. The same spec makes the sheet panel of the catalog ([[panel]]),
  * the editor of a workbook row ([[embedded]]) and the pages of that row
  * ([[workbookPages]]). */
object SheetBuilder:

  val MaxPages = 10

  /** A named starting point for the form. */
  final case class Preset[C](presetId: String, name: Strings => String, config: C)

  /** What one activity supplies.
    *   - `testIdPrefix`: the prefix of all test ids (for example "snf").
    *   - `encode` / `decode`: the recipe as one URL path segment. `decode`
    *     must accept any text and give a valid recipe.
    *   - `pagesOf(c, n, seed, lang)`: `n` pages from one seed, in the
    *     app language (an activity whose pages do not depend on the
    *     language ignores it), then optional
    *     extra pages that depend on the recipe (for example answer pages).
    *     Page k must not change when pages are added after it. The preview
    *     makes one page in each animation frame, so [[lazyPages]] can make
    *     pages when they are read.
    *   - `body`: one page body, without the printable frame.
    *   - `form`: the form rows; they read and write only the given Var.
    *   - `newLabel`: the label of the button that makes new pages.
    *   - `pageTitle`: the title of one page when the pages of a sheet have
    *     different titles; None uses `title` on all pages.
    *   - `applyPreset`: the recipe after a tap on a preset, from the
    *     current recipe and the preset's recipe. The default is the
    *     preset's recipe. A builder keeps a field that is not a level (for
    *     example a printer choice) with it; the preset then shows as active
    *     for each value of that field.
    *   - `seeded`: false for a recipe whose pages do not use the seed (for
    *     example blank game boards). Then the button that makes new pages
    *     does not show, because it would change nothing.
    *   - `namesSettings`: false for a sheet whose settings are not levels
    *     (for example only a theme). Then the panel title and the page
    *     footer show no settings name, not "Custom".
    *   - `colour`: false for a sheet with no colour (only black and grey
    *     lines and text). Then the black-and-white switch does not show,
    *     because it would change nothing.
    *
    * A spec with fewer than two presets shows no presets row: one preset is
    * not a choice. That preset is the default recipe. */
  final case class Spec[C, P](
      testIdPrefix: String,
      presets: List[Preset[C]],
      encode: C => String,
      decode: String => C,
      title: C => Strings => String,
      pagesOf: (C, Int, Long, Lang) => IndexedSeq[P],
      body: (C, P) => HtmlElement,
      form: Var[C] => HtmlElement,
      newLabel: Strings => String,
      pageTitle: Option[(C, P) => Strings => String] = None,
      applyPreset: (C, C) => C = (_: C, preset: C) => preset,
      seeded: C => Boolean = (_: C) => true,
      colour: Boolean = true,
      namesSettings: Boolean = true
  ):
    /** The title of page `p`. */
    def pageTitleOf(c: C, p: P): Strings => String = pageTitle.fold(title(c))(_(c, p))

    private[SheetBuilder] def testId(name: String): String = s"$testIdPrefix-$name"

  /** True when the builder shows the presets row: only for two presets or
    * more. */
  def showsPresets(spec: Spec[?, ?]): Boolean = spec.presets.size > 1

  // ---------- codec helpers ----------

  def clamp(v: Int, lo: Int, hi: Int): Int = math.max(lo, math.min(hi, v))

  /** The inline style of a square print board `mm` wide with `n` cells a
    * side; the symbols are `fontRatio` of a cell. */
  def boardStyle(mm: Int, n: Int, fontRatio: Double): String =
    s"width: ${mm}mm; height: ${mm}mm; font-size: ${"%.2f".format(fontRatio * mm / n)}mm;"

  /** The enum case whose lower-case name is `t`. */
  def named[E](values: Array[E], t: String): Option[E] = values.find(_.toString.toLowerCase == t)

  /** A set of enum cases as one token: the lower-case names in enum
    * order, joined by '-' (for example `square-circle`). */
  def encodeSet[E](values: Array[E], set: Set[E]): String =
    values.filter(set).map(_.toString.toLowerCase).mkString("-")

  /** The set of enum cases of a token made by [[encodeSet]]. None when a
    * part is not a case name; a token of only dashes has no parts, and
    * gives None too, so a recipe never gets an empty set. */
  def namedSet[E](values: Array[E], t: String): Option[Set[E]] =
    val parts = t.split('-').toList.map(named(values, _))
    Option.when(parts.nonEmpty && parts.forall(_.isDefined))(parts.flatten.toSet)

  /** Add `k` to `set`, or remove it; the last element stays. */
  def toggle[E](set: Set[E], k: E): Set[E] =
    if !set(k) then set + k else if set.size > 1 then set - k else set

  /** The page count is a token in the same URL segment as the recipe
    * (`.p3`), but it is not part of the recipe: a workbook row has its own
    * page count. */
  def encodePages(n: Int): String = if n == 1 then "" else s".p$n"

  def decodePages(token: String): Int =
    token.split('.').iterator.filter(_.startsWith("p")).flatMap(_.drop(1).toIntOption).nextOption()
      .fold(1)(clamp(_, 1, MaxPages))

  /** `n` values from `ids` in shuffled rounds: each value is used once
    * before any value comes back, and a new round does not start with the
    * value that ended the last one. Use it for the theme or shape of each
    * page. */
  def rounds[A](ids: Vector[A], n: Int, rng: Random): Vector[A] =
    // No values: return nothing. Without this, the rounds below never grow
    // and the loop does not end.
    if ids.isEmpty then Vector.empty
    else Iterator.iterate(Vector.empty[A]) { acc =>
      val round = rng.shuffle(ids)
      val fixed =
        if round.size > 1 && acc.lastOption.contains(round.head) then round.tail.head +: round.head +: round.drop(2)
        else round
      acc ++ fixed
    }.dropWhile(_.size < n).next().take(n)

  // ---------- pages ----------

  /** Pages that are made when they are read, once (for example a slow
    * generator: the preview shows one page only). Equality is by
    * reference: element equality would make every page. */
  final class LazyPages[A](n: Int, make: Int => A) extends IndexedSeq[A]:
    private val cache = new Array[Any](n)
    def length: Int = n
    def apply(i: Int): A =
      if cache(i) == null then cache(i) = make(i)
      cache(i).asInstanceOf[A]
    override def equals(o: Any): Boolean = o.asInstanceOf[AnyRef] eq this
    override def hashCode(): Int = System.identityHashCode(this)

  def lazyPages[A](n: Int)(make: Int => A): IndexedSeq[A] = LazyPages(n, make)

  // ---------- answer pages ----------

  /** The solution of one puzzle, labelled "page·puzzle" (both from 1),
    * or only "page" when a page has one puzzle. */
  final case class AnswerEntry[Q](label: String, puzzle: Q)

  /** A page of a sheet with answers: puzzles, or the answers of them. */
  enum SheetPage[Q]:
    case Puzzles(puzzles: Vector[Q])
    case Answers(entries: Vector[AnswerEntry[Q]])

  /** `n` puzzle pages of `per` puzzles, then, when `answers` is on, the
    * answer pages, `perAnswerPage` answers on each. Puzzle page k gets its
    * own random generator from the seed and k, so it does not change when
    * pages are added, and it can be made without the other pages. The
    * pages are made when they are read, and an answer page makes only the
    * puzzle pages that it shows. */
  def withAnswers[Q](n: Int, per: Int, perAnswerPage: Int, answers: Boolean, seed: Long)(
      puzzlePage: (Int, Random) => Vector[Q]
  ): IndexedSeq[SheetPage[Q]] =
    val puzzlePages = lazyPages(n)(k => puzzlePage(k, new Random(seed + 1_000_003L * k)))
    val answerPages = if answers then (n * per + perAnswerPage - 1) / perAnswerPage else 0
    def entries(a: Int): Vector[AnswerEntry[Q]] =
      (a * perAnswerPage until math.min((a + 1) * perAnswerPage, n * per)).map { i =>
        val (k, j) = (i / per, i % per)
        // "page·puzzle", or only the page when a page has one puzzle.
        AnswerEntry(if per == 1 then s"${k + 1}" else s"${k + 1}·${j + 1}", puzzlePages(k)(j))
      }.toVector
    lazyPages(n + answerPages)(i =>
      if i < n then SheetPage.Puzzles(puzzlePages(i)) else SheetPage.Answers(entries(i - n)))

  /** The body of an answer page: an "Answers" heading in the page (the
    * printable title stays the sheet title), then `cols` labelled boards
    * in a row. */
  def answersBody[Q](entries: Vector[AnswerEntry[Q]], cols: Int)(board: Q => HtmlElement): HtmlElement =
    div(
      cls := "sb-answers",
      h3(cls := "sb-answers__title", child.text <-- s(_.printable.answers)),
      div(
        cls := "sb-answers__grid",
        styleAttr := s"grid-template-columns: repeat($cols, auto);",
        entries.map(e => div(cls := "sb-answer", div(cls := "sb-answer__label", e.label), board(e.puzzle)))
      )
    )

  // ---------- the address of a sheet ----------

  /** The id of the panel of a sheet: an activity id, a tool id (Paper), or
    * the id of a sheet that is only on the Print side (Roll and draw).
    * Before the panel, these were the print page of an activity
    * (`/activity/<id>/print/<token>`) and of a tool (`/tool/<id>/<token>`);
    * those addresses now open the panel. */
  enum PrintRoute:
    case Activity(activityId: String)
    case Tool(toolId: String)
    case PrintOnly(sheetId: String)

    /** The activity id, the tool id or the sheet id. */
    def id: String = this match
      case Activity(a)  => a
      case Tool(t)      => t
      case PrintOnly(p) => p

    /** The panel of this sheet with the URL segment `segment` (see
      * [[encodeSegment]]); an empty segment gives the default sheet. */
    def pageOf(segment: String): Page = Page.PrintSheet(id, segment)

  /** The URL segment of a sheet: the recipe token, the page count (`.p3`,
    * see [[encodePages]]) and the print code (`_7K2Q`). No recipe token
    * has '_' (the typed text of Letter Tracing escapes it). */
  def encodeSegment(token: String, pages: Int, code: Int): String =
    s"$token${encodePages(pages)}$CodeMark${PrintCode.show(code)}"

  private val CodeMark = '_'

  /** The print code of a URL segment; None when it has no good code. */
  def decodeCode(segment: String): Option[Int] =
    segment.lastIndexOf(CodeMark) match
      case -1 => None
      case i  => PrintCode.parse(segment.drop(i + 1))

  /** The URL segment without the code: the recipe token and the page
    * count. */
  def withoutCode(segment: String): String =
    segment.lastIndexOf(CodeMark) match
      case -1 => segment
      case i  => segment.take(i)

  // ---------- the pages of a sheet ----------

  /** The pages of a sheet: the recipe, the page count, the code and the
    * page models (the extra pages, for example answer pages, included). */
  final case class Sheet[C, P](config: C, count: Int, code: Int, pages: IndexedSeq[P])

  /** The sheet of a recipe, from the code. */
  def sheetOf[C, P](spec: Spec[C, P], c: C, n: Int, code: Int, lang: Lang): Sheet[C, P] =
    Sheet(c, n, code, spec.pagesOf(c, n, PrintCode.seed(code), lang))

  /** The name of the settings of `c`: the name of the preset that is
    * active for it, or "Custom". Empty when the spec does not name its
    * settings (see `namesSettings`). */
  def settingsName[C](spec: Spec[C, ?], c: C): Strings => String =
    if !spec.namesSettings then _ => ""
    else presetName(spec, c).getOrElse(_.printable.custom)

  /** The text in the footer of page `i` (from 0) of a sheet: the settings
    * name, the code (when the pages use it) and the page number (for
    * more than one page), for example "Medium · Code 7K2Q · 2/4". */
  def footerMark[C](spec: Spec[C, ?], sh: Sheet[C, ?], i: Int): Strings => String = str =>
    val total = sh.pages.size
    List(
      Some(settingsName(spec, sh.config)(str)).filter(_.nonEmpty),
      Option.when(spec.seeded(sh.config))(s"${str.printable.code} ${PrintCode.show(sh.code)}"),
      Option.when(total > 1)(s"${i + 1}/$total")
    ).flatten.mkString(" · ")

  /** Page `i` of a sheet as it prints: the title, the body and the footer
    * mark. */
  def printedPage[C, P](spec: Spec[C, P], sh: Sheet[C, P], i: Int): HtmlElement =
    Printable.render(title = spec.pageTitleOf(sh.config, sh.pages(i)), body = spec.body(sh.config, sh.pages(i)),
      mark = footerMark(spec, sh, i))

  /** All the pages of a sheet as they print. */
  def printedPages[C, P](spec: Spec[C, P], sh: Sheet[C, P]): IndexedSeq[HtmlElement] =
    sh.pages.indices.map(printedPage(spec, sh, _))

  /** The label of page `i` (from 0) of a sheet in the preview: "Page 2 of
    * 4", or "Answers" for an extra page. */
  private def pageLabel(sh: Sheet[?, ?], i: Int): Strings => String = str =>
    val extra = sh.pages.size - sh.count
    if i < sh.count then str.printable.pageOf(i + 1, sh.count)
    else if extra == 1 then str.printable.answers
    else s"${str.printable.answers} ${i - sh.count + 1}"

  // ---------- the panel ----------

  /** The parts of a sheet in the catalog panel. The panel puts them in
    * place.
    *   - `form`: the presets and the form.
    *   - `pages`: all pages that will print, each with its label.
    *   - `pageCount`: the page stepper.
    *   - `code`: the code chip and the New button (only for a recipe whose
    *     pages use the seed).
    *   - `colour`: false for a sheet with no colour (no black-and-white
    *     switch).
    *   - `print`: the Print button.
    *   - `printCopies`: the print-only pages. They are made only while
    *     printing; `printing` turns them on (also for Ctrl+P).
    *   - `segment`: the URL segment of the sheet now.
    *   - `title`, `settings`: the sheet title and the name of its settings
    *     now (a preset name, or "Custom").
    *   - `token`, `count`, `currentCode`: the recipe token, the page count
    *     and the code now, for "Add to book". */
  final class Panel(
      val form: HtmlElement,
      val pages: HtmlElement,
      val pageCount: HtmlElement,
      val code: Modifier[HtmlElement],
      val colour: Boolean,
      val print: HtmlElement,
      val printCopies: HtmlElement,
      val printing: Var[Boolean],
      val segment: Signal[String],
      val title: Signal[Strings => String],
      val settings: Signal[Strings => String],
      val token: () => String,
      val count: () => Int,
      val currentCode: () => Int
  )

  /** The sheet panel of `spec`, from a URL segment (see [[encodeSegment]]).
    * An empty segment gives the first preset and one page; a segment with
    * no code gets a random code. */
  def panel[C, P](spec: Spec[C, P], segment: String): Panel =
    val head = withoutCode(segment)
    val config = Var(if head.isEmpty then spec.presets.head.config else spec.decode(head))
    val pages = Var(if head.isEmpty then 1 else decodePages(head))
    val code = Var(decodeCode(segment).getOrElse(PrintCode.random()))
    // The print copies exist only while printing: building every page in
    // hidden DOM on each change in the form is wasted work.
    val printing = Var(false)
    // Distinct: a tap that sets the same recipe (an active pill) must not
    // make new pages or write the URL.
    val recipe = config.signal.distinct
    // A change of the app language makes new pages too.
    val sheets = recipe.combineWith(pages.signal, code.signal, AppState.lang.signal.distinct)
      .map((c, n, k, lang) => sheetOf(spec, c, n, k, lang))
    val total = sheets.map(_.pages.size).distinct
    Panel(
      form = panelForm(spec, config),
      pages = pagesView(spec, sheets),
      pageCount = Components.stepper(
        pages.signal,
        pages.signal.map(_ > 1),
        pages.signal.map(_ < MaxPages),
        () => pages.update(_ - 1),
        () => pages.update(_ + 1),
        testId = spec.testId("pages")
      ),
      code = codeRow(spec, recipe, code),
      colour = spec.colour,
      print = Components.primary(
        total.combineWith(AppState.strings).map((n, str) => s"${str.printable.print} · ${str.catalog.pageCount(n)}"), {
          // Mounted synchronously, so the pages are there before the
          // print snapshot; beforeprint does the same for Ctrl+P.
          printing.set(true)
          Printable.print()
        }).amend(dataAttr("testid") := spec.testId("print")),
      printCopies = div(
        cls := "print-only",
        children <-- printing.signal.combineWith(sheets).map((on, sh) => if on then printedPages(spec, sh) else Nil)
      ),
      printing = printing,
      segment = recipe.combineWith(pages.signal, code.signal).map((c, n, k) => encodeSegment(spec.encode(c), n, k)),
      title = recipe.map(spec.title),
      settings = recipe.map(settingsName(spec, _)),
      token = () => spec.encode(config.now()),
      count = () => pages.now(),
      currentCode = () => code.now()
    )

  /** Redirect to the panel of the sheet at `route` (the old print page of
    * an activity or a tool). */
  def toPanel(route: PrintRoute): HtmlElement =
    div(onMountCallback(_ => Routing.replace(route.pageOf(""))))

  /** Redirect to the panel of the sheet of the activity `activityId`. */
  def toPanel(activityId: String): HtmlElement = toPanel(PrintRoute.Activity(activityId))

  /** The editor of a workbook row: presets, the form, all pages of the
    * row, the code and the New button. `token` is a two-way view of the
    * row's settings and `code` of its code, so a change from outside (a
    * book preset, new book pages) shows at once. */
  def embedded[C, P](spec: Spec[C, P], token: Var[String], count: Signal[Int], code: Var[Int]): HtmlElement =
    val config = token.zoomLazy(spec.decode)((_, c) => spec.encode(c))
    val recipe = config.signal.distinct
    val sheets = recipe.combineWith(count.distinct, code.signal.distinct, AppState.lang.signal.distinct)
      .map((c, n, k, lang) => sheetOf(spec, c, n, k, lang))
    div(
      cls := "sb-builder sb-builder--embedded",
      div(cls := "sb-builder__preview stack", pagesView(spec, sheets), codeRow(spec, recipe, code)),
      div(cls := "stack sb-builder__form", when(showsPresets(spec))(levelChoice(spec, config)), spec.form(config))
    )

  /** All `n` pages of a workbook row as they print, from the row's code:
    * the same pages as its preview. */
  def workbookPages[C, P](spec: Spec[C, P], token: String, n: Int, code: Int, lang: Lang): Seq[HtmlElement] =
    printedPages(spec, sheetOf(spec, spec.decode(token), n, code, lang))

  /** The name of the preset that is active for `c` (equal to `c` after
    * `applyPreset`), if there is one. */
  def presetName[C](spec: Spec[C, ?], c: C): Option[Strings => String] =
    spec.presets.find(pr => spec.applyPreset(c, pr.config) == c).map(_.name)

  /** The recipe token of a preset (the first preset for an unknown id),
    * for workbook rows. */
  def presetToken[C](spec: Spec[C, ?], presetId: String): String =
    spec.encode(spec.presets.find(_.presetId == presetId).getOrElse(spec.presets.head).config)

  /** The workbook row label: the preset name, or "Custom". */
  def summary[C](spec: Spec[C, ?], token: String): Strings => String =
    presetName(spec, spec.decode(token)).getOrElse(_.printable.custom)

  // ---------- parts ----------

  /** All pages of a sheet, each with its label ("Page 2 of 4", "Answers").
    * A click (or Enter) on a page enlarges it: see [[zoomView]]. The first
    * page is made at once; the next pages are made one in each animation
    * frame, so a big sheet does not stop the screen. */
  private def pagesView[C, P](spec: Spec[C, P], sheets: Signal[Sheet[C, P]]): HtmlElement =
    // The number of the last sheet. A fill of an older sheet stops.
    var generation = 0
    def fill(g: Int, i: Int, slots: IndexedSeq[Var[Option[HtmlElement]]], make: Int => HtmlElement): Unit =
      if g == generation && i < slots.size then
        slots(i).set(Some(make(i)))
        val _ = dom.window.requestAnimationFrame(_ => fill(g, i + 1, slots, make))
    div(
      cls := "sb-pages",
      dataAttr("testid") := spec.testId("preview"),
      children <-- sheets.map { sh =>
        generation += 1
        val slots = sh.pages.indices.map(_ => Var(Option.empty[HtmlElement]))
        fill(generation, 0, slots, printedPage(spec, sh, _))
        sh.pages.indices.map(i => pageTile(spec, pageLabel(sh, i), slots(i).signal, i))
      },
      onUnmountCallback(_ => generation += 1)
    )

  /** One scaled-down page with its label. */
  private def pageTile(spec: Spec[?, ?], label: Strings => String, page: Signal[Option[HtmlElement]], i: Int): HtmlElement =
    val holder = div(cls := "sb-preview__page", child <-- page.map(_.getOrElse(div(cls := "sb-page__blank"))))
    var zoomed: Option[RootNode] = None
    def close(): Unit =
      zoomed.foreach(_.unmount())
      zoomed = None
    // The enlarged view is mounted on the document body, so that no
    // ancestor (a window, a workbook row) can clip it or move it.
    def open(): Unit =
      if zoomed.isEmpty then
        Option(holder.ref.firstElementChild).filter(_.classList.contains("printable")).foreach { printable =>
          val copy = printable.cloneNode(true).asInstanceOf[dom.html.Element]
          zoomed = Some(render(dom.document.body, zoomView(copy, () => close())))
        }
    div(
      cls := "sb-page",
      dataAttr("testid") := spec.testId(s"page-$i"),
      div(cls := "sb-page__label", dataAttr("testid") := spec.testId(s"page-label-$i"), child.text <-- s(label)),
      div(
        cls := "sb-preview",
        role := "button",
        tabIndex := 0,
        aria.label <-- s(str => s"${str.printable.enlarge}: ${label(str)}"),
        holder,
        span(cls := "sb-preview__zoom", aria.hidden := true, "🔍"),
        onClick --> (_ => open()),
        onKeyDown.filter(e => e.key == "Enter" || e.key == " ") --> { e => e.preventDefault(); open() },
        onUnmountCallback(_ => close())
      )
    )

  /** The enlarged page: a copy of the preview page (the preview stays as it
    * is, so nothing moves), as wide as the window allows, over a dimmed
    * screen. A click anywhere or Esc closes it. */
  private def zoomView(copy: dom.html.Element, close: () => Unit): HtmlElement =
    div(
      cls := "sb-zoom no-print",
      role := "dialog",
      htmlAttr("aria-modal", com.raquo.laminar.codecs.StringAsIsCodec) := "true",
      onClick --> (_ => close()),
      documentEvents(_.onKeyDown).filter(_.key == "Escape") --> (_ => close()),
      div(
        cls := "sb-zoom__page",
        onMountCallback { ctx =>
          val el = ctx.thisNode.ref
          val _ = el.appendChild(copy)
          // Fit the window width, up to the real size; a page taller than
          // the window scrolls (the whole page at once would be too small
          // to read on a wide, low screen).
          val fit = math.min(1.0, dom.window.innerWidth * 0.94 / el.offsetWidth)
          el.style.setProperty("zoom", fit.toString)
        }
      )
    )

  /** The code chip and the New button, only while the recipe uses the
    * seed. They are not in the page otherwise. */
  private def codeRow[C](spec: Spec[C, ?], recipe: Signal[C], code: Var[Int]): Modifier[HtmlElement] =
    child.maybe <-- recipe.map(spec.seeded).distinct.map(on => Option.when(on)(
      div(
        cls := "row sb-code-row",
        codeChip(code.signal.map(Some(_)), code.set, spec.testId("code")),
        Components.ghost(s(spec.newLabel), code.update(PrintCode.next)).amend(dataAttr("testid") := spec.testId("new"))
      )
    ))

  /** "Code 7K2Q ✎" (`label` and the code; a dash for no code). A tap
    * changes it to a field for a code from a printed page: Enter takes a
    * good code (`set`), Esc (or a click outside it) keeps the old code. A
    * bad code shows a message, and the field stays. */
  def codeChip(code: Signal[Option[Int]], set: Int => Unit, testId: String,
      label: Strings => String = _.printable.code): HtmlElement =
    val editing = Var(false)
    val bad = Var(false)
    // The code now, for the first text of the field.
    var current: Option[Int] = None
    def take(text: String): Unit =
      PrintCode.parse(text) match
        case Some(k) =>
          set(k)
          editing.set(false)
        case None => bad.set(true)
    div(
      cls := "sb-code",
      code --> (k => current = k),
      child <-- editing.signal.map {
        case false =>
          button(
            typ := "button",
            cls := "sb-code__chip",
            dataAttr("testid") := testId,
            title <-- s(_.printable.codeEdit),
            span(cls := "sb-code__label", child.text <-- s(label)),
            span(cls := "sb-code__value", dataAttr("testid") := s"$testId-value", child.text <-- code.map(_.fold("––––")(PrintCode.show))),
            span(cls := "sb-code__pen", aria.hidden := true, "✎"),
            onClick --> { _ => bad.set(false); editing.set(true) }
          )
        case true =>
          input(
            typ := "text",
            cls := "sb-code__input",
            cls("is-bad") <-- bad.signal,
            dataAttr("testid") := s"$testId-input",
            aria.label <-- s(_.printable.codeEdit),
            aria.invalid <-- bad.signal.map(_.toString),
            maxLength := 6,
            autoComplete := "off",
            spellCheck := false,
            htmlAttr("autocapitalize", com.raquo.laminar.codecs.StringAsIsCodec) := "characters",
            placeholder := "7K2Q",
            defaultValue := current.fold("")(PrintCode.show),
            onInput --> (_ => bad.set(false)),
            inContext(el => onKeyDown --> { ev =>
              if ev.key == "Enter" then
                ev.preventDefault()
                take(el.ref.value)
              else if ev.key == "Escape" then
                // Esc closes the field, not the window around it.
                ev.stopPropagation()
                editing.set(false)
            }),
            onBlur --> (_ => editing.set(false)),
            onMountCallback { ctx =>
              ctx.thisNode.ref.focus()
              ctx.thisNode.ref.select()
            }
          )
      },
      child <-- bad.signal.map(on =>
        if on then span(cls := "sb-code__error", role := "alert", dataAttr("testid") := s"$testId-error", child.text <-- s(_.printable.codeInvalid))
        else emptyNode)
    )

  /** The form of the sheet panel. With levels (more than one preset):
    * the level choice first, then all the settings in a fold. The fold is
    * closed when the panel opens on a level, and open when it opens on
    * settings that are not a level. */
  private def panelForm[C](spec: Spec[C, ?], config: Var[C]): HtmlElement =
    if !showsPresets(spec) then div(cls := "stack sb-builder__form", spec.form(config))
    else
      val custom = config.signal.map(presetName(spec, _).isEmpty).distinct
      div(
        cls := "stack sb-builder__form",
        levelChoice(spec, config),
        detailsTag(
          cls := "sb-settings",
          dataAttr("testid") := spec.testId("settings"),
          htmlAttr("open", com.raquo.laminar.codecs.BooleanAsAttrPresenceCodec) := presetName(spec, config.now()).isEmpty,
          summaryTag(
            cls := "sb-settings__head",
            span(cls := "sb-settings__title", child.text <-- s(_.printable.changeSettings)),
            child <-- custom.map(on =>
              if on then span(cls := "sb-settings__note", child.text <-- s(_.printable.ownSettings)) else emptyNode)
          ),
          div(cls := "sb-settings__body", spec.form(config))
        )
      )

  /** The level choice: one pill for each preset. A preset is active only
    * while the recipe is equal to it (after `applyPreset`); after a change
    * in the settings, no preset is active and a "Custom" mark shows at the
    * end of the pills. */
  private def levelChoice[C](spec: Spec[C, ?], config: Var[C]): HtmlElement =
    val active = config.signal.map(c => spec.presets.find(pr => spec.applyPreset(c, pr.config) == c).map(_.presetId))
    div(
      cls := "sb-level",
      span(cls := "sb-level__label", child.text <-- s(_.printable.level)),
      pills[Option[String]](
        spec.testId("preset"),
        active,
        spec.presets.map(pr => (Some(pr.presetId), pr.presetId, s(pr.name))),
        id => spec.presets.find(pr => id.contains(pr.presetId)).foreach(pr => config.update(c => spec.applyPreset(c, pr.config)))
      ).amend(
        cls := "sb-level__pills",
        child <-- active.map(_.isEmpty).distinct.map(on =>
          if on then
            span(cls := "pill-btn is-active sb-level__custom", dataAttr("testid") := spec.testId("preset-custom"),
              child.text <-- s(_.printable.custom))
          else emptyNode)
      )
    )

  // ---------- form blocks ----------

  def form(rows: Modifier[HtmlElement]*): HtmlElement = div(cls := "sb-form", rows)

  def formRow(label: Strings => String, control: HtmlElement): HtmlElement =
    div(
      cls := "sb-form__row",
      span(cls := "sb-form__label", child.text <-- s(label)),
      control
    )

  /** Exclusive choice. Each option is (value, key, label); the test id of
    * an option is `testId-key`. */
  def pills[A](
      testId: String,
      current: Signal[A],
      options: List[(A, String, Signal[String])],
      pick: A => Unit
  ): HtmlElement =
    div(
      cls := "pill-toggle",
      options.map { (value, key, label) =>
        button(
          typ := "button",
          cls := "pill-btn",
          dataAttr("testid") := s"$testId-$key",
          cls("is-active") <-- current.map(_ == value),
          child.text <-- label,
          onClick --> (_ => pick(value))
        )
      }
    )

  /** One button of a multi-select. `isDisabled` can disable it. */
  def chip(testId: String, on: Signal[Boolean], label: Signal[String], tap: () => Unit, isDisabled: Signal[Boolean] = Val(false)): HtmlElement =
    button(
      typ := "button",
      cls := "sb-chip-btn",
      dataAttr("testid") := testId,
      cls("is-active") <-- on,
      disabled <-- isDisabled,
      aria.pressed <-- on.map(_.toString),
      child.text <-- label,
      onClick --> (_ => tap())
    )

  /** A stepper for one number field; the limits may depend on other
    * fields. */
  def fieldStepper[C](config: Var[C], testId: String, get: C => Int, lo: C => Int, hi: C => Int, set: (C, Int) => C): HtmlElement =
    val c = config.signal
    Components.stepper(
      c.map(get),
      c.map(k => get(k) > lo(k)),
      c.map(k => get(k) < hi(k)),
      () => config.update(k => set(k, get(k) - 1)),
      () => config.update(k => set(k, get(k) + 1)),
      testId
    )

  /** A form row with a switch for one flag. `applies` false disables the
    * switch (the flag does not apply to the other settings). */
  def flag[C](config: Var[C], testId: String, label: Strings => String, get: C => Boolean, flip: C => C, applies: C => Boolean = (_: C) => true): HtmlElement =
    formRow(label, Components.switch(config.signal.map(get), s(label), () => config.update(flip), testId, config.signal.map(c => !applies(c))))
