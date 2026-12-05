package tandu.ui

import com.raquo.laminar.api.L.*
import com.raquo.laminar.nodes.RootNode
import org.scalajs.dom
import tandu.{AppState, Page, Routing}
import tandu.i18n.{Lang, Strings}
import tandu.ui.Components.s

import scala.util.Random

/** The sheet builder of a print page: presets, a form that edits one
  * recipe value, a live preview, a page count and the Print button. The
  * preview and the printed pages come from the same recipe and the same
  * seed. Therefore the print is exactly what the preview shows.
  *
  * An activity supplies a [[Spec]]: its recipe type `C`, the page model `P`,
  * the codec of the recipe, the page generator, the sheet body and the form
  * rows. The same spec also makes the editor of a workbook row
  * ([[embedded]]) and the pages of that row ([[workbookPages]]). */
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
    *     reads only the page it shows, so [[lazyPages]] can make pages
    *     when they are read.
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
      colour: Boolean = true
  ):
    /** The title of page `p`. */
    def pageTitleOf(c: C, p: P): Strings => String = pageTitle.fold(title(c))(_(c, p))

    private[SheetBuilder] def page(c: C, p: P): HtmlElement =
      Printable.render(title = pageTitleOf(c, p), body = body(c, p))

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

  /** Where a print page is in the app, and the URL segment that keeps its
    * recipe token: `/activity/<id>/print/<token>` for the print mode of an
    * activity, `/tool/<id>/<token>` for a tool (for example Paper). */
  enum PrintRoute:
    case Activity(activityId: String)
    case Tool(toolId: String)

    /** The activity id or the tool id. */
    def id: String = this match
      case Activity(a) => a
      case Tool(t)     => t

    /** The token in `page` when `page` is this print page with a token. */
    def tokenOf(page: Page): Option[String] = (this, page) match
      case (Activity(a), Page.Activity(b, "print" :: token :: _)) if a == b => Some(token)
      case (Tool(a), Page.Tool(b, token :: _)) if a == b                  => Some(token)
      case _                                                              => None

    /** This print page with `token`. */
    def pageOf(token: String): Page = this match
      case Activity(a) => Page.Activity(a, List("print", token))
      case Tool(t)     => Page.Tool(t, List(token))

  /** The print mode of an activity. `intro` comes first (the rules card).
    * The recipe and the page count are kept in the URL segment after
    * "print". */
  def printPage[C, P](spec: Spec[C, P], activityId: String, intro: HtmlElement): HtmlElement =
    printPage(spec, PrintRoute.Activity(activityId), intro)

  /** The print page at `route`. `intro` comes first (the rules card). The
    * recipe and the page count are kept in the URL segment of the route. */
  def printPage[C, P](spec: Spec[C, P], route: PrintRoute, intro: HtmlElement): HtmlElement =
    val urlToken = route.tokenOf(Routing.router.currentPageSignal.now())
    val config = Var(urlToken.fold(spec.presets.head.config)(spec.decode))
    val pages = Var(urlToken.fold(1)(decodePages))
    val seed = Var(Random.nextLong())
    // The page that the preview shows, 0-based. An observer below keeps it
    // in range; `at` is also in range before that observer runs.
    val shown = Var(0)
    // The print copies exist only while printing: building every page in
    // hidden DOM on each change in the form is wasted work.
    val printing = Var(false)
    // Distinct: a tap that sets the same recipe (an active pill) must not
    // make new pages or write the URL.
    val recipe = config.signal.distinct
    // A change of the app language makes new pages too.
    val sheets = recipe.combineWith(pages.signal, seed.signal, AppState.lang.signal.distinct).map { (c, n, sd, lang) =>
      (c, spec.pagesOf(c, n, sd, lang))
    }
    // The number of pages, extra pages included. It can change without a
    // change of the page count (for example answer pages on or off).
    val total = sheets.map(_._2.size)
    val at = shown.signal.combineWith(total).map((i, n) => math.min(i, n - 1))
    def pagerButton(testId: String, label: String, isDisabled: Signal[Boolean], go: Int => Int): HtmlElement =
      Components.ghost(Val(label), shown.update(go), isDisabled).amend(
        typ := "button",
        cls := "sb-pager__btn",
        dataAttr("testid") := spec.testId(testId)
      )

    div(
      cls := "stack-lg",
      // Keep the URL in step with the form, so the page can be bookmarked
      // or shared. Replace, not push: each tap must not add a history entry.
      recipe.combineWith(pages.signal).changes --> { (c, n) =>
        Routing.replace(route.pageOf(spec.encode(c) + encodePages(n)))
      },
      // Ctrl+P and the browser menu print too, not only the Print button.
      windowEvents(_.onBeforePrint) --> (_ => printing.set(true)),
      windowEvents(_.onAfterPrint) --> (_ => printing.set(false)),
      // Write `shown` only when it is out of range: a write makes the
      // preview again, and `at` already clamps it for the render.
      total.changes --> (n => if shown.now() > n - 1 then shown.set(n - 1)),
      div(cls := "no-print", intro),
      when(showsPresets(spec))(div(cls := "no-print", presetPills(spec, config))),
      div(
        cls := "sb-builder no-print",
        previewBox(
          spec,
          sheets.combineWith(at).map((c, ps, i) => spec.page(c, ps(i))),
          // Flip through the pages; hidden for a single page.
          div(
            cls := "row sb-pager",
            cls("is-hidden") <-- total.map(_ == 1),
            pagerButton("page-prev", "‹", at.map(_ == 0), _ - 1),
            span(
              cls := "sb-pager__label",
              dataAttr("testid") := spec.testId("page-label"),
              child.text <-- at.combineWith(total).map((i, n) => s"${i + 1} / $n")
            ),
            pagerButton("page-next", "›", at.combineWith(total).map((i, n) => i >= n - 1), _ + 1)
          ),
          div(
            cls := "row sb-builder__actions",
            span(cls := "sb-form__label", child.text <-- s(_.printable.pages)),
            Components.stepper(
              pages.signal,
              pages.signal.map(_ > 1),
              pages.signal.map(_ < MaxPages),
              () => pages.update(_ - 1),
              () => pages.update(_ + 1),
              testId = spec.testId("pages")
            )
          ),
          if spec.colour then Pictures.bwToggle() else emptyNode,
          div(
            cls := "row sb-builder__actions",
            newButtonFor(spec, recipe, seed),
            Components.primary(s(_.printable.print), {
              // Mounted synchronously, so the pages are there before the
              // print snapshot; beforeprint does the same for Ctrl+P.
              printing.set(true)
              Printable.print()
            }).amend(dataAttr("testid") := spec.testId("print"))
          )
        ),
        spec.form(config)
      ),
      div(
        cls := "print-only",
        children <-- printing.signal.combineWith(sheets).map { (on, c, ps) =>
          if on then ps.map(p => spec.page(c, p)) else Nil
        }
      )
    )

  /** The editor of a workbook row: presets, the form and a live preview of
    * one page. `token` is a two-way view of the row's settings, so a change
    * from outside (a book preset) shows in the form at once. */
  def embedded[C, P](spec: Spec[C, P], token: Var[String]): HtmlElement =
    val config = token.zoomLazy(spec.decode)((_, c) => spec.encode(c))
    val seed = Var(Random.nextLong())
    val sheet = config.signal.distinct.combineWith(seed.signal, AppState.lang.signal.distinct)
      .map((c, sd, lang) => spec.page(c, spec.pagesOf(c, 1, sd, lang).head))
    div(
      cls := "sb-builder sb-builder--embedded",
      previewBox(spec, sheet, newButtonFor(spec, config.signal.distinct, seed, b => div(cls := "row sb-builder__actions", b))),
      div(cls := "stack sb-builder__form", when(showsPresets(spec))(presetPills(spec, config)), spec.form(config))
    )

  /** All `n` page bodies of a workbook row, from the same generator as the
    * print page. */
  def workbookPages[C, P](spec: Spec[C, P], token: String, n: Int, lang: Lang, rng: Random): Seq[HtmlElement] =
    val c = spec.decode(token)
    spec.pagesOf(c, n, rng.nextLong(), lang).map(spec.body(c, _))

  /** The name of the preset that is equal to `c`, if there is one. */
  def presetName[C](spec: Spec[C, ?], c: C): Option[Strings => String] =
    spec.presets.find(_.config == c).map(_.name)

  /** The recipe token of a preset (the first preset for an unknown id),
    * for workbook rows. */
  def presetToken[C](spec: Spec[C, ?], presetId: String): String =
    spec.encode(spec.presets.find(_.presetId == presetId).getOrElse(spec.presets.head).config)

  /** The workbook row label: the preset name, or "Custom". */
  def summary[C](spec: Spec[C, ?], token: String): Strings => String =
    presetName(spec, spec.decode(token)).getOrElse(_.printable.custom)

  // ---------- parts ----------

  /** The scaled-down live page, with action rows under it. A click (or
    * Enter) on the page enlarges it: see [[zoomView]]. */
  private def previewBox(spec: Spec[?, ?], sheet: Signal[HtmlElement], below: Modifier[HtmlElement]*): HtmlElement =
    val page = div(cls := "sb-preview__page", child <-- sheet)
    // The enlarged view is mounted on the document body, so that no
    // ancestor (a workbook row) can clip it or move it.
    var zoomed: Option[RootNode] = None
    def close(): Unit =
      zoomed.foreach(_.unmount())
      zoomed = None
    def open(): Unit =
      if zoomed.isEmpty then
        Option(page.ref.firstElementChild).foreach { printable =>
          val copy = printable.cloneNode(true).asInstanceOf[dom.html.Element]
          zoomed = Some(render(dom.document.body, zoomView(copy, () => close())))
        }
    div(
      cls := "sb-builder__preview stack",
      div(
        cls := "sb-preview",
        dataAttr("testid") := spec.testId("preview"),
        role := "button",
        tabIndex := 0,
        aria.label <-- s(_.printable.enlarge),
        page,
        span(cls := "sb-preview__zoom", aria.hidden := true, "🔍"),
        onClick --> (_ => open()),
        onKeyDown.filter(e => e.key == "Enter" || e.key == " ") --> { e => e.preventDefault(); open() },
        onUnmountCallback(_ => close())
      ),
      below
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

  private def newButton(spec: Spec[?, ?], seed: Var[Long]): HtmlElement =
    Components.ghost(s(spec.newLabel), seed.set(Random.nextLong())).amend(dataAttr("testid") := spec.testId("new"))

  /** The New button (in `wrap`), only while the recipe uses the seed. It
    * is not in the page otherwise. */
  private def newButtonFor[C](spec: Spec[C, ?], recipe: Signal[C], seed: Var[Long],
      wrap: HtmlElement => HtmlElement = identity): Modifier[HtmlElement] =
    child.maybe <-- recipe.map(spec.seeded).distinct.map(on => Option.when(on)(wrap(newButton(spec, seed))))

  /** The presets row. A preset is active only while the recipe is equal to
    * it (after `applyPreset`); after a change in the form, no preset is
    * active. */
  private def presetPills[C](spec: Spec[C, ?], config: Var[C]): HtmlElement =
    div(
      cls := "sb-presets",
      span(cls := "sb-form__label", child.text <-- s(_.printable.startFrom)),
      pills[Option[String]](
        spec.testId("preset"),
        config.signal.map(c => spec.presets.find(pr => spec.applyPreset(c, pr.config) == c).map(_.presetId)),
        spec.presets.map(pr => (Some(pr.presetId), pr.presetId, s(pr.name))),
        id => spec.presets.find(pr => id.contains(pr.presetId)).foreach(pr => config.update(c => spec.applyPreset(c, pr.config)))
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
