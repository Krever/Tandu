package tandu.pages

import com.raquo.laminar.api.L.*
import org.scalajs.dom
import tandu.{AppState, Page, Routing, Storage}
import tandu.catalog.{Cart, Catalog}
import tandu.catalog.Catalog.{Entry, Filter, Group, Kind}
import tandu.activities.Registry
import tandu.ui.{Components, Pictures, Printable, SheetBuilder}
import tandu.ui.Components.s
import tandu.workbook.Workbook
import tandu.i18n.Lang
import tandu.workbook.Workbook.{Codec, Recipe, Row}


/** The print catalog page: the filter chips, then the examples in groups,
  * each with its number. A tap on an example opens its sheet panel: the
  * settings, all pages that will print, Print and Add to book. The book
  * bar at the bottom shows the current book. The numbers are the same on
  * the screen and on paper, with each filter. */
object CatalogPage:

  /** A thumbnail is drawn when it comes this near the screen. */
  private val DrawMargin = "400px"

  /** The catalog without a page header: the print hub puts it under its
    * own header and the workbook card. */
  def body(): HtmlElement =
    // The current book, the saved books and the open windows.
    val cart = CartState()
    // The sheet panel that the address opens.
    val sheet = SheetState()
    // The print copies exist only while printing, so the screen page
    // stays light.
    val printing = Var(false)
    // The filter chip; it is kept for the next visit.
    val filter = Var(Storage.loadCatalogFilter().fold(Filter.All)(Filter.decode))
    // The group sections are made once and stay in the page: a change of
    // the filter only shows or hides them, so their drawn pages stay.
    val sections = Catalog.groups.map((g, es) => (g, es.head._2.kind, group(g, es, cart, sheet)))
    val playHead = kindHead(dataAttr("testid") := "cat-play-head", cls := "cat-kind-head no-print")
    sectionTag(
      cls := "stack-lg cat-body",
      // Ctrl+P and the browser menu print too, not only the button. While
      // a sheet panel is open, they print the sheet (the panel does it).
      windowEvents(_.onBeforePrint) --> (_ => if sheet.open.now().isEmpty then printing.set(true)),
      windowEvents(_.onAfterPrint) --> (_ => printing.set(false)),
      Routing.router.currentPageSignal --> (sheet.follow(_)),
      div(
        cls := "cat-head no-print",
        div(
          cls := "cat-head__row",
          h2(cls := "h2", child.text <-- s(_.catalog.title)),
          // A quiet button: the print of the catalog is not the main
          // action of the page. It opens the print window.
          button(
            typ := "button",
            cls := "btn btn--ghost cat-head__print",
            dataAttr("testid") := "cat-print",
            span(cls := "cat-head__print-icon", aria.hidden := true, "🖨️"),
            span(child.text <-- s(_.catalog.printCatalog)),
            onClick --> (_ => cart.open(Layer.Print))
          )
        ),
        p(cls := "muted", child.text <-- s(_.catalog.intro))
      ),
      div(
        cls := "cat-filter no-print",
        SheetBuilder.pills(
          "cat-filter",
          filter.signal,
          List(
            (Filter.All, Filter.All.key, s(_.catalog.filterAll)),
            (Filter.Worksheets, Filter.Worksheets.key, s(str => s"✏️ ${str.catalog.worksheets}")),
            (Filter.ToPlay, Filter.ToPlay.key, s(str => s"✂️ ${str.catalog.toPlay}"))
          ),
          f => { filter.set(f); Storage.saveCatalogFilter(f.key) }
        )
      ),
      // Under All, the pages to play with have their own heading above
      // their groups (the games are the last groups).
      sections.flatMap { (_, kind, el) =>
        val shown = el.amend(display <-- filter.signal.map(f => if f.shows(kind) then "" else "none"))
        if sections.find(_._2 == Kind.ToPlay).exists(_._3 eq el) then
          Vector(playHead.amend(display <-- filter.signal.map(f => if f == Filter.All then "" else "none")), shown)
        else Vector(shown)
      },
      bookBar(cart),
      // Before the windows: the choice of book opens over the panel.
      child <-- sheet.open.signal.distinct.map(_.fold(emptyNode)(sheetPanel(cart, sheet, _))),
      layersView(cart, sheet, printing),
      div(
        cls := "print-only",
        // Distinct: the beforeprint of the Print button's own dialog sets
        // true again, and must not build the pages again.
        children <-- printing.signal.distinct.map(on => if on then printPages(filter.now()) else Nil)
      )
    )

  /** The heading of the pages to play with, on the screen and on paper. */
  private def kindHead(mods: Modifier[HtmlElement]*): HtmlElement =
    h2(mods, child.text <-- s(str => s"✂️ ${str.catalog.toPlay}"))

  private def group(g: Group, entries: Vector[(Int, Entry)], cart: CartState, sheet: SheetState): HtmlElement =
    sectionTag(
      cls := "cat-group no-print",
      h2(
        cls := "cat-group__head",
        span(cls := s"cat-group__glyph activity-card--${g.tint}", aria.hidden := true, g.glyph),
        span(cls := "cat-group__title", child.text <-- s(g.name))
      ),
      div(cls := "cat-grid", entries.map((n, e) => card(n, e, cart, sheet)))
    )

  /** One example: a link to its sheet panel (the page picture, the number
    * and the name), then the badge when the current book has the sheet. An
    * entry with no panel has a card that is not a link. */
  private def card(n: Int, e: Entry, cart: CartState, sheet: SheetState): HtmlElement =
    val body = Seq(thumb(e, lazyDraw = true), caption(n, e, opens = e.source.open.isDefined))
    div(
      cls := "cat-card",
      idAttr := s"cat-$n",
      dataAttr("testid") := s"cat-card-$n",
      e.source.open match
        case Some(p) =>
          a(
            cls := "cat-card__open",
            dataAttr("testid") := s"cat-open-$n",
            href := Routing.router.relativeUrlForPage(p),
            // A plain click stays in the app; a click with a modifier key
            // (a new tab) is the browser's.
            onClick.filter(ev => ev.button == 0 && !(ev.ctrlKey || ev.metaKey || ev.shiftKey || ev.altKey)) --> { ev =>
              ev.preventDefault()
              sheet.openFrom(p)
            },
            body
          )
        case None => div(cls := "cat-card__body", body),
      e.source.row.map(row => div(cls := "cat-card__actions", badge(n, row, cart)))
    )

  /** "✓ in book", or "✓ ×2" for two rows: the rows of the current book
    * with the source and the settings of the example. A row with other
    * settings does not count. */
  private def badge(n: Int, row: Row, cart: CartState): Modifier[HtmlElement] =
    child <-- cart.current.map(_.fold(0)(Cart.matches(_, row))).distinct.map { k =>
      if k == 0 then emptyNode
      else
        span(
          cls := "cat-badge",
          dataAttr("testid") := s"cat-badge-$n",
          span(aria.hidden := true, child.text <-- s(str => if k == 1 then s"✓ ${str.catalog.inBook}" else s"✓ ×$k")),
          span(cls := "visually-hidden", child.text <-- s(str => if k == 1 then str.catalog.inBook else s"${str.catalog.inBook} ×$k"))
        )
    }

  /** The number of an example in a large circle. It is under the page, not
    * on it, so that it does not cover the page title. */
  private def number(n: Int): HtmlElement = span(cls := "cat-num", n.toString)

  /** The number, the name and the level tag of an example; "Open ›" when
    * the card opens a print page. */
  private def caption(n: Int, e: Entry, opens: Boolean): HtmlElement =
    div(
      cls := "cat-card__label",
      number(n),
      span(cls := "cat-card__name", child.text <-- s(e.name)),
      e.level.map(l => span(cls := "cat-card__level", child.text <-- s(l))),
      when(opens)(span(cls := "cat-card__go", child.text <-- s(str => s"${str.catalog.open} ›")))
    )

  /** The scaled-down page. With `lazyDraw`, the page is made only when
    * the thumbnail comes near the screen, through [[DrawQueue]], and is
    * kept in [[drawnPages]]. The page is made again when the app language
    * changes. */
  private def thumb(e: Entry, lazyDraw: Boolean): HtmlElement =
    val drawn = Var(!lazyDraw || drawnPages.contains((e.key, AppState.lang.now())))
    div(
      cls := "cat-thumb",
      div(
        cls := "cat-thumb__page",
        child <-- drawn.signal.combineWith(AppState.lang.signal.distinct).map { (on, lang) =>
          if !on then emptyNode
          else if lazyDraw then drawnPages.getOrElseUpdate((e.key, lang), e.page(lang))
          else e.page(lang)
        }
      ),
      if lazyDraw then whenNear(() => DrawQueue.add(() => drawn.set(true))) else emptyMod
    )

  /** The screen thumbnail pages that were made, by entry key and language.
    * A page is made once in a visit of the app: a filter change or a
    * return to the print hub shows the same element again. Only screen
    * thumbnails use it; one element is in one place at a time. */
  private val drawnPages = scala.collection.mutable.Map.empty[(String, Lang), HtmlElement]

  /** Draws thumbnails one at a time, one in each animation frame, so that
    * many thumbnails that come into view together (after a filter change
    * or a fast scroll) do not stop the screen for the sum of their times. */
  private object DrawQueue:
    private val waiting = scala.collection.mutable.Queue.empty[() => Unit]
    private var running = false

    def add(draw: () => Unit): Unit =
      waiting.enqueue(draw)
      if !running then
        running = true
        next()

    private def next(): Unit =
      val _ = dom.window.requestAnimationFrame { _ =>
        if waiting.isEmpty then running = false
        else
          waiting.dequeue()()
          next()
      }

  /** Run `draw` once, when the element comes within [[DrawMargin]] of the
    * screen. */
  private def whenNear(draw: () => Unit): Modifier[HtmlElement] =
    var observer: Option[dom.IntersectionObserver] = None
    def stop(): Unit =
      observer.foreach(_.disconnect())
      observer = None
    Seq(
      onMountCallback { ctx =>
        val o = new dom.IntersectionObserver(
          (items, _) => if items.exists(_.isIntersecting) then { stop(); draw() },
          new dom.IntersectionObserverInit { rootMargin = DrawMargin }
        )
        o.observe(ctx.thisNode.ref)
        observer = Some(o)
      },
      onUnmountCallback(_ => stop())
    )

  // ---------- print ----------

  private val groupOf: Map[Int, Group] =
    Catalog.groups.flatMap((g, es) => es.map((n, _) => n -> g)).toMap

  /** The printed catalog with filter `f` (see [[Catalog.printPages]]): A4
    * pages of rows of 3 cells, the title on the first page, and under All
    * the heading of the pages to play with. A cell reads on its own:
    * number, page, glyph, name and level. */
  private def printPages(f: Filter): Vector[HtmlElement] =
    Catalog.printPages(f).map { pg =>
      div(
        cls := "cat-print-page",
        when(pg.title)(h1(cls := "cat-print__title", child.text <-- s(_.catalog.printTitle))),
        pg.blocks.map { b =>
          div(
            cls := "cat-print-block",
            when(b.heading)(kindHead(cls := "cat-print__kind", dataAttr("testid") := "cat-print-play-head")),
            div(cls := "cat-print-grid", b.cells.map(printCell))
          )
        }
      )
    }

  private def printCell(n: Int, e: Entry): HtmlElement =
    div(
      cls := "cat-cell",
      thumb(e, lazyDraw = false),
      div(
        cls := "cat-cell__name",
        number(n),
        // On paper there is no group header. Thus the cell gives the
        // activity on line 1 and the kind of page and level on line 2.
        // The kind is not repeated when it is the activity's own name
        // ("Memory", not "Memory / Memory").
        div(
          cls := "cat-cell__text",
          div(
            cls := "cat-cell__activity",
            span(cls := "cat-cell__glyph", groupOf(n).glyph),
            span(child.text <-- s(groupOf(n).name))
          ),
          div(
            cls := "cat-cell__kind",
            span(child.text <-- s(st => if e.name(st) == groupOf(n).name(st) then "" else e.name(st))),
            e.level.map(l => span(cls := "cat-card__level", child.text <-- s(l)))
          )
        )
      )
    )


  // ---------- the book cart ----------

  /** The windows over the catalog. */
  private enum Layer:
    /** The rows of the current book. */
    case Book
    /** The choice of the current book: the saved books and "New book". */
    case Chooser
    /** The print window of the catalog: black and white, and Print. */
    case Print

  /** The book cart of one visit of the catalog: the saved books, the
    * current book and the open windows. Each change saves the books at
    * once, to the same storage as the workbook page. */
  private final class CartState:
    val books: Var[Vector[Recipe]] = Var(loadBooks())
    /** The id of the current book, as it is kept in local storage. */
    val savedId: Var[Option[String]] = Var(Storage.loadCatalogBook())
    /** None when no id is kept, or when the book with that id is deleted. */
    val current: Signal[Option[Recipe]] = books.signal.combineWith(savedId.signal).map(Cart.current).distinct
    /** The open windows; the last one is on top. */
    val layers: Var[List[Layer]] = Var(Nil)
    /** The number of adds in this visit. Each add starts the highlight of
      * the bar count again. */
    val adds: Var[Int] = Var(0)
    /** The element with the focus when each window opened, the last one
      * first. The focus goes back to it when the window closes. */
    private var openers: List[Option[dom.HTMLElement]] = Nil

    def open(l: Layer): Unit =
      if !layers.now().contains(l) then
        openers = Option(dom.document.activeElement).collect { case h: dom.HTMLElement => h } :: openers
        layers.update(_ :+ l)

    /** Close the window on top. */
    def close(): Unit =
      if layers.now().nonEmpty then
        layers.update(_.init)
        val back = openers.headOption.flatten
        openers = openers.drop(1)
        back.filter(el => dom.document.body.contains(el)).foreach(_.focus())

    /** Save `next` as the saved books. Only when the save lands, the
      * screen shows them; gives false when the save fails. */
    def save(next: Vector[Recipe]): Boolean =
      val ok = Storage.saveWorkbookBooks(Codec.booksToJson(next))
      if ok then books.set(next)
      ok

    /** Make the book `id` the current book, and keep it for the next
      * visit. */
    def choose(id: String): Unit =
      savedId.set(Some(id))
      Storage.saveCatalogBook(id)

    /** The id of the current book now, if there is one. */
    def currentId: Option[String] = Cart.current(books.now(), savedId.now()).map(_.id)

    /** Give the book `id` the name `name`; gives false when the save fails. */
    def rename(id: String, name: String): Boolean = save(Cart.rename(books.now(), id, name))

    /** True when the saved book `id` has no name now. */
    def unnamed(id: String): Boolean = books.now().find(_.id == id).forall(_.name.trim.isEmpty)

    /** The name of the current book as it is typed (not trimmed). */
    val currentName: Signal[String] = current.map(_.fold("")(_.name))

    /** True when a sheet panel is open under the windows. */
    def overPanel(): Boolean = dom.document.querySelector(".cat-dlg--sheet") != null

  private def bookName(b: Recipe): tandu.i18n.Strings => String =
    str => if b.name.trim.nonEmpty then b.name.trim else str.workbook.unnamedBook

  private def loadBooks(): Vector[Recipe] =
    Storage.loadWorkbookBooks().map(Codec.booksFromJson).getOrElse(Vector.empty)

  /** The name field of a book. Each key changes the name. With `focus`,
    * the field gets the focus when it shows (after the window that holds
    * it takes the focus). */
  private def nameField(text: Signal[String], set: String => Unit, testId: String, focus: Boolean,
      enter: dom.HTMLInputElement => Unit): HtmlElement =
    input(
      typ := "text",
      cls := "wbk-input cat-name",
      dataAttr("testid") := testId,
      placeholder <-- s(_.workbook.namePlaceholder),
      aria.label <-- s(_.workbook.namePlaceholder),
      controlled(value <-- text, onInput.mapToValue --> (n => set(n))),
      inContext(el => onKeyDown.filter(_.key == "Enter") --> { ev => ev.preventDefault(); enter(el.ref) }),
      onMountCallback { ctx =>
        if focus then
          val _ = dom.window.setTimeout(() => ctx.thisNode.ref.focus(), 0)
      }
    )

  /** "6 sheets · 11 pages". */
  private def bookCount(b: Recipe): tandu.i18n.Strings => String =
    str => s"${str.catalog.sheetCount(b.rows.size)} · ${str.catalog.pageCount(Cart.pages(b))}"

  /** The open windows, and the key and the scroll rules for them: Esc
    * closes the window on top (not when an enlarged preview page is open:
    * Esc closes that page), and the page under a window does not scroll. */
  private def layersView(cart: CartState, sheet: SheetState, printing: Var[Boolean]): Modifier[HtmlElement] =
    def lock(on: Boolean): Unit =
      val _ = dom.document.documentElement.classList.toggle("cat-modal-open", on)
    Seq(
      children <-- cart.layers.signal.split(identity) { (l, _, _) =>
        l match
          case Layer.Book    => bookList(cart)
          case Layer.Chooser => chooser(cart)
          case Layer.Print   => printWindow(cart, printing)
      },
      // This handler starts with the catalog. The Esc handler of an
      // enlarged page starts later, so it runs after this one: at this
      // time the enlarged page is still in the document.
      documentEvents(_.onKeyDown).filter(ev => ev.key == "Escape" && (cart.layers.now().nonEmpty || sheet.open.now().isDefined)) --> { _ =>
        if dom.document.querySelector(".sb-zoom") == null then
          if cart.layers.now().nonEmpty then cart.close() else sheet.close()
      },
      cart.layers.signal.combineWith(sheet.open.signal).map((ls, o) => ls.nonEmpty || o.isDefined).distinct --> (on => lock(on)),
      onUnmountCallback(_ => lock(false))
    )

  /** A window: a title, the close button, the body (it scrolls) and the
    * foot. It gets the focus when it opens. A click on the dimmed screen
    * around it closes it (a press that starts in the window and ends
    * outside it does not). */
  private def dialog(close: () => Unit, kind: String, testId: String, title: Modifier[HtmlElement], body: Modifier[HtmlElement],
      foot: Modifier[HtmlElement]): HtmlElement =
    val titleId = s"cat-dlg-title-$kind"
    var pressedOutside = false
    div(
      cls := s"cat-dlg-backdrop cat-dlg-backdrop--$kind no-print",
      onMouseDown --> (ev => pressedOutside = ev.target == ev.currentTarget),
      onClick.filter(ev => ev.target == ev.currentTarget && pressedOutside) --> (_ => close()),
      div(
        cls := s"cat-dlg cat-dlg--$kind",
        dataAttr("testid") := testId,
        role := "dialog",
        htmlAttr("aria-modal", com.raquo.laminar.codecs.StringAsIsCodec) := "true",
        aria.labelledBy := titleId,
        tabIndex := -1,
        onMountCallback(ctx => ctx.thisNode.ref.focus()),
        div(
          cls := "cat-dlg__head",
          h2(cls := "cat-dlg__title", idAttr := titleId, title),
          button(
            typ := "button",
            cls := "btn btn--ghost btn--icon cat-dlg__close",
            dataAttr("testid") := s"$testId-close",
            aria.label <-- s(_.common.close),
            "✕",
            onClick --> (_ => close())
          )
        ),
        div(cls := "cat-dlg__body", body),
        div(cls := "cat-dlg__foot", foot)
      )
    )

  /** The print window of the catalog: what prints, the black-and-white
    * switch (one setting for all printing), Close and Print. Print closes
    * the window first, so the window is not in the print. */
  private def printWindow(cart: CartState, printing: Var[Boolean]): HtmlElement =
    dialog(
      () => cart.close(), "print", "cat-print-window",
      title = span(child.text <-- s(_.catalog.printCatalog)),
      body = div(
        cls := "cat-printwin stack",
        div(
          cls := "cat-printwin__sheets",
          aria.hidden := true,
          (1 to 3).map(_ => div(cls := "cat-printwin__sheet", (1 to 9).map(i => span(cls := s"cat-printwin__cell cat-printwin__cell--${i % 3}"))))
        ),
        p(cls := "muted cat-printwin__text", child.text <-- s(_.catalog.printCatalogText)),
        Pictures.bwToggle(hint = true).amend(cls := "cat-printwin__bw")
      ),
      foot = div(
        cls := "cat-dlg__actions cat-printwin__actions",
        button(typ := "button", cls := "btn btn--ghost", dataAttr("testid") := "cat-print-close", child.text <-- s(_.common.close), onClick --> (_ => cart.close())),
        Components.primary(s(_.printable.print), {
          cart.close()
          // Mounted synchronously, so the pages are there before the
          // print snapshot.
          printing.set(true)
          Printable.print()
        }).amend(dataAttr("testid") := "cat-print-go")
      )
    )

  /** The book bar at the bottom of the screen: the current book with its
    * count of sheets and pages, Change book and Open book. A tap on the
    * book opens its list; with no current book, it opens the choice of
    * book. After an add, the count is highlighted for a short time. */
  private def bookBar(cart: CartState): HtmlElement =
    div(
      cls := "cat-bar no-print",
      dataAttr("testid") := "cat-bar",
      div(
        cls := "cat-bar__inner",
        button(
          typ := "button",
          cls := "cat-bar__main",
          dataAttr("testid") := "cat-bar-main",
          htmlAttr("aria-haspopup", com.raquo.laminar.codecs.StringAsIsCodec) := "dialog",
          title <-- cart.current.combineWith(AppState.strings).map((b, str) => if b.isDefined then str.catalog.showBook else str.catalog.chooseBook),
          onClick --> (_ => cart.open(if cart.currentId.isDefined then Layer.Book else Layer.Chooser)),
          span(cls := "cat-bar__emoji", aria.hidden := true, child.text <-- cart.current.map(_.fold("📖")(_.coverEmoji))),
          span(
            cls := "cat-bar__text",
            span(
              cls := "cat-bar__name",
              dataAttr("testid") := "cat-bar-name",
              child.text <-- cart.current.combineWith(AppState.strings).map((b, str) => b.fold(str.catalog.noBook)(bookName(_)(str)))
            ),
            // A new element on each add starts the highlight again.
            child <-- cart.adds.signal.map { n =>
              span(
                cls := "cat-bar__count",
                cls("is-bumped") := n > 0,
                dataAttr("testid") := "cat-bar-count",
                child.text <-- cart.current.combineWith(AppState.strings).map((b, str) => b.fold("")(bookCount(_)(str)))
              )
            }
          ),
          child <-- cart.current.map(_.isDefined).distinct.map(on => if on then span(cls := "cat-bar__up", aria.hidden := true, "▴") else emptyNode)
        ),
        // On a phone, with a current book, Change book is in the list (the
        // book name needs the room).
        button(
          typ := "button",
          cls := "btn btn--ghost cat-bar__btn cat-bar__change",
          cls("has-book") <-- cart.current.map(_.isDefined),
          dataAttr("testid") := "cat-bar-change",
          child.text <-- changeLabel(cart),
          onClick --> (_ => cart.open(Layer.Chooser))
        ),
        child <-- cart.current.map(_.map(_.id)).distinct.map {
          case None => emptyNode
          case Some(id) =>
            button(
              typ := "button",
              cls := "btn cat-bar__btn cat-bar__open",
              dataAttr("testid") := "cat-bar-open",
              child.text <-- s(_.catalog.openBook),
              onClick --> (_ => Routing.go(Page.Workbook(Some(id))))
            )
        }
      )
    )

  /** "Change book", or "Choose a book" when there is no current book. */
  private def changeLabel(cart: CartState): Signal[String] =
    cart.current.combineWith(AppState.strings).map((b, str) => if b.isDefined then str.catalog.changeBook else str.catalog.chooseBook)

  /** The small "Change book" button of a window: it opens the choice of
    * book over the window. */
  private def changeLink(cart: CartState, testId: String): HtmlElement =
    button(
      typ := "button",
      cls := "cat-dlg__link",
      dataAttr("testid") := testId,
      child.text <-- changeLabel(cart),
      onClick --> (_ => cart.open(Layer.Chooser))
    )

  /** The list of the current book: one line for each row, in book order,
    * with its page stepper and a remove button; the total of pages,
    * Change book and Open book under it. */
  private def bookList(cart: CartState): HtmlElement =
    val failed = Var(false)
    val rows = cart.current.map(_.fold(Vector.empty[Row])(_.rows))
    def change(f: (Vector[Recipe], String) => Vector[Recipe]): Unit =
      cart.currentId.foreach(id => failed.set(!cart.save(f(cart.books.now(), id))))
    dialog(
      () => cart.close(), "list", "cat-list",
      title = Seq[Modifier[HtmlElement]](
        span(cls := "cat-dlg__emoji", aria.hidden := true, child.text <-- cart.current.map(_.fold("📖")(_.coverEmoji))),
        // The name of the book is a field: a new book gets its name here.
        // A new field for each book: it gets the focus when the book has
        // no name.
        child <-- cart.current.map(_.map(_.id)).distinct.map {
          case None => span(child.text <-- s(_.catalog.noBook))
          case Some(id) =>
            nameField(cart.currentName, n => failed.set(!cart.rename(id, n)), "cat-list-name", focus = cart.unnamed(id), enter = _.blur())
        }
      ),
      body = Seq[Modifier[HtmlElement]](
        child <-- rows.map(_.isEmpty).distinct.map { empty =>
          if empty then p(cls := "muted cat-list__empty", dataAttr("testid") := "cat-list-empty", child.text <-- s(_.catalog.bookEmpty))
          else emptyNode
        },
        // By index: a change of one row changes that line in place, so a
        // stepper button keeps the focus.
        div(
          cls := "cat-list",
          children <-- rows.map(_.zipWithIndex).split(_._2) { (idx, _, sig) =>
            listRow(idx, sig.map(_._1), d => change(Cart.bump(_, _, idx, d)), () => change(Cart.remove(_, _, idx)))
          }
        )
      ),
      foot = Seq[Modifier[HtmlElement]](
        child <-- failed.signal.map(on => if on then p(cls := "cat-dlg__error", child.text <-- s(_.workbook.saveFailed)) else emptyNode),
        div(
          cls := "cat-dlg__actions",
          span(
            cls := "cat-list__total",
            dataAttr("testid") := "cat-list-total",
            child.text <-- cart.current.combineWith(AppState.strings).map((b, str) => str.catalog.pageCount(b.fold(0)(Cart.pages)))
          ),
          changeLink(cart, "cat-list-change"),
          child <-- cart.current.map(_.map(_.id)).distinct.map {
            case None => emptyNode
            case Some(id) =>
              Components.primary(s(_.catalog.openBook), Routing.go(Page.Workbook(Some(id))))
                .amend(cls := "cat-dlg__main", dataAttr("testid") := "cat-list-open")
          }
        )
      )
    )

  /** One line of the list: the group glyph and name, the settings summary,
    * the page stepper (− at one removes the row) and the remove button. */
  private def listRow(idx: Int, row: Signal[Row], bump: Int => Unit, remove: () => Unit): HtmlElement =
    val count = row.map(_.count).distinct
    div(
      cls := "cat-list__row",
      dataAttr("testid") := s"cat-list-row-$idx",
      child <-- row.map(_.sourceId).distinct.map { id =>
        Workbook.byId(id) match
          case None => emptyNode
          case Some((g, _)) => span(cls := s"wbk-row__glyph activity-card--${g.tint}", aria.hidden := true, g.glyph)
      },
      div(
        cls := "cat-list__text",
        span(cls := "wbk-row__name", child.text <-- row.combineWith(AppState.strings).map((r, str) => Workbook.byId(r.sourceId).fold("")(_._1.name(str)))),
        span(
          cls := "cat-list__summary",
          dataAttr("testid") := s"cat-list-summary-$idx",
          child.text <-- row.combineWith(AppState.strings).map { (r, str) =>
            Workbook.byId(r.sourceId).fold("") { (_, src) =>
              src.settings.fold(src.variantLabel(str))(_.summary(src.paramsOf(r))(str))
            }
          }
        )
      ),
      div(
        cls := "cat-list__end",
        // − at one removes the row, so it is never disabled.
        Components.stepper(count, Val(true), count.map(_ < Workbook.MaxCount), () => bump(-1), () => bump(1), testId = s"cat-list-pages-$idx"),
        button(
          typ := "button",
          cls := "cat-list__remove",
          dataAttr("testid") := s"cat-list-remove-$idx",
          aria.label <-- s(_.catalog.remove),
          "✕",
          onClick --> (_ => remove())
        )
      )
    )

  /** The choice of the current book: the saved books, then "New book" (an
    * empty book that becomes the current book). */
  private def chooser(cart: CartState): HtmlElement =
    val failed = Var(false)
    def pick(id: String): Unit =
      cart.choose(id)
      cart.close()
    dialog(
      () => cart.close(), "books", "cat-books",
      title = span(child.text <-- s(_.catalog.chooseBook)),
      body = div(
        cls := "cat-books",
        children <-- cart.books.signal.combineWith(cart.current.map(_.map(_.id))).map { (books, cur) =>
          books.map { b =>
            button(
              typ := "button",
              cls := "cat-book",
              cls("is-current") := cur.contains(b.id),
              aria.pressed := cur.contains(b.id).toString,
              dataAttr("testid") := s"cat-book-${b.id}",
              span(cls := "cat-book__emoji", aria.hidden := true, b.coverEmoji),
              span(cls := "cat-book__name", child.text <-- s(bookName(b))),
              span(cls := "cat-book__count", child.text <-- s(bookCount(b))),
              onClick --> (_ => pick(b.id))
            )
          }
        },
        button(
          typ := "button",
          cls := "cat-book cat-book--new",
          dataAttr("testid") := "cat-new-book",
          span(cls := "cat-book__emoji", aria.hidden := true, "＋"),
          span(cls := "cat-book__name", child.text <-- s(_.catalog.newBook)),
          onClick --> { _ =>
            val (next, id) = Cart.newBook(cart.books.now())
            if cart.save(next) then
              pick(id)
              // From the bar, the list opens, so the new book gets its name
              // at once. Over the list or a sheet panel, that window shows
              // the name field of the new book.
              if cart.layers.now().isEmpty && !cart.overPanel() then cart.open(Layer.Book)
            else failed.set(true)
          }
        )
      ),
      foot = child <-- failed.signal.map(on => if on then p(cls := "cat-dlg__error", child.text <-- s(_.workbook.saveFailed)) else emptyNode)
    )

  // ---------- the sheet panel ----------

  /** The sheet panel that is open: the panel id, the URL segment that
    * opened it, and a number that is new for each opened panel. */
  private final case class OpenSheet(id: String, segment: String, n: Int)

  /** The sheet panel of the address: `/print/<id>/<segment>` opens it,
    * `/print` closes it. The panel writes its own segment to the address
    * on each change; that does not open a new panel. */
  private final class SheetState:
    val open: Var[Option[OpenSheet]] = Var(None)
    /** The last segment that the panel wrote to the address. */
    private var written: Option[String] = None
    /** True when the panel opened with a new history entry (a tap on a
      * card): then Close goes back in the history. */
    private var pushed = false
    /** The element with the focus when the panel opened. */
    private var opener: Option[dom.HTMLElement] = None
    private var count = 0

    def follow(page: Page): Unit = page match
      case Page.PrintSheet(id, seg) if Catalog.sheets.contains(id) =>
        if !open.now().exists(o => o.id == id && (written.contains(seg) || o.segment == seg)) then
          count += 1
          written = None
          open.set(Some(OpenSheet(id, seg, count)))
      // No sheet with that id: the print hub.
      case Page.PrintSheet(_, _) => Routing.replace(Page.Print)
      case _ =>
        pushed = false
        written = None
        if open.now().isDefined then
          open.set(None)
          opener.filter(el => dom.document.body.contains(el)).foreach(_.focus())
          opener = None

    /** Open the panel of `p` (a tap on a card). */
    def openFrom(p: Page): Unit =
      opener = Option(dom.document.activeElement).collect { case h: dom.HTMLElement => h }
      pushed = true
      Routing.go(p)

    /** Keep the segment of the open panel in the address. Replace, not
      * push: each change must not add a history entry. */
    def write(id: String, seg: String): Unit =
      written = Some(seg)
      Routing.replace(Page.PrintSheet(id, seg))

    def close(): Unit =
      if pushed then
        pushed = false
        dom.window.history.back()
      else Routing.replace(Page.Print)

  /** The sheet panel: the "How to play" fold, the link to play on the
    * screen, the presets and the form, all pages that will print; under
    * them, the page count, black and white, the code and New, Print, and
    * Add to book (when the workbook has the sheet). Add puts the sheet (its
    * settings, page count and code, thus the same pages) at the end of the
    * current book (of a new book when there is none) and closes the panel.
    * When the save fails, the panel stays open. */
  private def sheetPanel(cart: CartState, sheet: SheetState, o: OpenSheet): HtmlElement =
    val kind = Catalog.sheets(o.id)
    val panel = kind.panel(o.segment)
    val g = Catalog.groupOf(o.id)
    val token = kind.canonical(SheetBuilder.withoutCode(o.segment))
    // The catalog example of the same settings, for its name.
    val entry = Catalog.entries.find(_.source match
      case sh: Catalog.Sheet[?, ?] => sh.activityId == o.id && sh.canonical == token)
    val failed = Var(false)
    /** The name of the new book, when there is no current book. */
    val newName = Var("")
    def add(): Unit = kind.sourceId.foreach { src =>
      val row = Row(src, panel.count(), Some(panel.token()), panel.currentCode())
      val (next, id) = Cart.add(cart.books.now(), cart.currentId, row, newName.now())
      if cart.save(next) then
        cart.choose(id)
        cart.adds.update(_ + 1)
        sheet.close()
      else failed.set(true)
    }
    div(
      // The address keeps the sheet: settings, pages and code.
      panel.segment --> (seg => sheet.write(o.id, seg)),
      // Ctrl+P and the browser menu print the sheet too.
      windowEvents(_.onBeforePrint) --> (_ => panel.printing.set(true)),
      windowEvents(_.onAfterPrint) --> (_ => panel.printing.set(false)),
      dialog(
        () => sheet.close(), "sheet", "cat-sheet",
        title = Seq[Modifier[HtmlElement]](
          span(cls := s"cat-group__glyph activity-card--${g.tint}", aria.hidden := true, g.glyph),
          span(
            cls := "cat-dlg__titles",
            span(cls := "cat-dlg__kicker", child.text <-- s(g.name)),
            span(
              dataAttr("testid") := "cat-sheet-title",
              child.text <-- panel.title.combineWith(panel.settings, AppState.strings).map { (t, set, str) =>
                List(entry.fold(t)(_.name)(str), set(str)).filter(_.nonEmpty).mkString(" · ")
              }
            )
          )
        ),
        body = div(
          cls := "cat-sheet",
          div(
            cls := "cat-sheet__side stack",
            panel.form,
            kind.intro.map(intro =>
              detailsTag(
                cls := "cat-sheet__howto",
                dataAttr("testid") := "cat-howto",
                summaryTag(child.text <-- s(_.printable.howToPlay)),
                div(cls := "cat-sheet__howto-body", intro())
              )),
            when(Registry.byId(o.id).isDefined)(Components.crossLink(_.sides.alsoPlayable, Page.Activity(o.id), "also-playable"))
          ),
          div(cls := "cat-sheet__pages", panel.pages)
        ),
        foot = Seq[Modifier[HtmlElement]](
          child <-- failed.signal.map(on =>
            if on then p(cls := "cat-dlg__error", dataAttr("testid") := "cat-add-failed", child.text <-- s(_.workbook.saveFailed)) else emptyNode),
          div(
            cls := "cat-sheet__controls",
            div(
              cls := "cat-dlg__pages",
              span(cls := "cat-dlg__label", child.text <-- s(_.printable.pages)),
              panel.pageCount
            ),
            if panel.colour then Pictures.bwToggle() else emptyNode,
            panel.code
          ),
          // A book with no name (a new book, or an untitled current book)
          // gets its name here. The field stays while the panel shows the
          // same book, also after the first letter.
          when(kind.sourceId.isDefined)(
            child <-- cart.current.map(_.map(_.id)).distinct.map { cur =>
              if cur.exists(id => !cart.unnamed(id)) then emptyNode
              else
                label(
                  cls := "cat-dlg__name",
                  span(cls := "cat-dlg__label", child.text <-- s(_.workbook.namePlaceholder)),
                  cur match
                    case Some(id) => nameField(cart.currentName, n => failed.set(!cart.rename(id, n)), "cat-add-name", focus = false, enter = _ => add())
                    case None     => nameField(newName.signal, newName.set, "cat-add-name", focus = false, enter = _ => add())
                )
            }
          ),
          div(
            cls := "cat-dlg__actions cat-sheet__actions",
            panel.print.amend(cls := "btn--lg cat-dlg__main cat-sheet__print"),
            when(kind.sourceId.isDefined)(
              changeLink(cart, "cat-add-change"),
              button(
                typ := "button",
                cls := "btn btn--lg cat-dlg__main cat-sheet__add",
                dataAttr("testid") := "cat-add-go",
                child.text <-- cart.current.combineWith(newName.signal, AppState.strings).map { (b, typed, str) =>
                  b.map(bookName(_)(str)).orElse(Option(typed.trim).filter(_.nonEmpty)) match
                    case Some(name) => str.catalog.addTo.replace("{}", name)
                    case None       => str.catalog.addToNewBook
                },
                onClick --> (_ => add())
              )
            )
          )
        )
      ),
      panel.printCopies
    )
