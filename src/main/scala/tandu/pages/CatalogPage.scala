package tandu.pages

import com.raquo.laminar.api.L.*
import org.scalajs.dom
import tandu.{AppState, Page, Routing, Storage}
import tandu.catalog.Catalog
import tandu.catalog.Catalog.{Entry, Group}
import tandu.ui.{Components, Pictures, Printable, SheetBuilder}
import tandu.ui.Components.s
import tandu.workbook.Workbook
import tandu.workbook.Workbook.{Codec, Recipe, Row}

import scala.scalajs.js

/** The print catalog page: number chips, then the examples in groups. A
  * tap on a chip scrolls to that example and marks it. The numbers are
  * the same on the screen and on paper. */
object CatalogPage:

  /** How long a chip tap marks its example. */
  private val MarkMs = 2000

  /** A thumbnail is drawn when it comes this near the screen. */
  private val DrawMargin = "400px"

  def render(): HtmlElement =
    // The example that a chip tap marked, for a moment.
    val marked: Var[Option[Int]] = Var(None)
    def jump(n: Int): Unit =
      Option(dom.document.getElementById(s"cat-$n")).foreach { el =>
        val _ = el.asInstanceOf[js.Dynamic].scrollIntoView(js.Dynamic.literal(behavior = "smooth", block = "center"))
        marked.set(Some(n))
        val _ = js.timers.setTimeout(MarkMs)(if marked.now().contains(n) then marked.set(None))
      }
    // The large view is mounted on the document body: close it when the
    // page goes away (for example on Back).
    var closeLarge: Option[() => Unit] = None
    def openLarge(e: Entry): Unit =
      if closeLarge.isEmpty then
        closeLarge = Some(SheetBuilder.showZoom(
          div(child <-- AppState.lang.signal.distinct.map(e.page)),
          close => actions(e, close),
          onClose = () => closeLarge = None
        ))
    // The print copies exist only while printing, so the screen page
    // stays light.
    val printing = Var(false)
    div(
      cls := "app stack-lg",
      onUnmountCallback(_ => closeLarge.foreach(_())),
      // Ctrl+P and the browser menu print too, not only the button.
      windowEvents(_.onBeforePrint) --> (_ => printing.set(true)),
      windowEvents(_.onAfterPrint) --> (_ => printing.set(false)),
      Components.header(s(_.catalog.title), subtitle = Some(s(_.catalog.intro)), glyph = Some("🗂️"), tint = Some("sky")),
      div(
        cls := "row cat-toolbar no-print",
        Components.primary(s(_.catalog.printCatalog), {
          // Mounted synchronously, so the pages are there before the
          // print snapshot.
          printing.set(true)
          Printable.print()
        }).amend(dataAttr("testid") := "cat-print"),
        Pictures.bwToggle()
      ),
      chips(jump),
      Catalog.groups.map((g, es) => group(g, es, marked.signal, openLarge)),
      div(
        cls := "print-only",
        // Distinct: the beforeprint of the Print button's own dialog sets
        // true again, and must not build the pages again.
        children <-- printing.signal.distinct.map(on => if on then printPages() else Nil)
      )
    )

  /** The strip of number buttons, 1…N. */
  private def chips(jump: Int => Unit): HtmlElement =
    navTag(
      cls := "cat-chips no-print",
      aria.label <-- s(_.catalog.jumpTo),
      Catalog.numbered.map { (n, _) =>
        button(
          typ := "button",
          cls := "cat-chip",
          dataAttr("testid") := s"cat-chip-$n",
          n.toString,
          onClick --> (_ => jump(n))
        )
      }
    )

  private def group(g: Group, entries: Vector[(Int, Entry)], marked: Signal[Option[Int]], open: Entry => Unit): HtmlElement =
    sectionTag(
      cls := "cat-group no-print",
      h2(
        cls := "cat-group__head",
        span(cls := s"cat-group__glyph activity-card--${g.tint}", aria.hidden := true, g.glyph),
        span(cls := "cat-group__title", child.text <-- s(g.name))
      ),
      div(cls := "cat-grid", entries.map((n, e) => card(n, e, marked, open)))
    )

  private def card(n: Int, e: Entry, marked: Signal[Option[Int]], open: Entry => Unit): HtmlElement =
    div(
      cls := "cat-card",
      idAttr := s"cat-$n",
      dataAttr("testid") := s"cat-card-$n",
      role := "button",
      tabIndex := 0,
      aria.label <-- s(str => s"$n. ${e.name(str)}"),
      cls("is-marked") <-- marked.map(_.contains(n)),
      onClick --> (_ => open(e)),
      onKeyDown.filter(k => k.key == "Enter" || k.key == " ") --> { k => k.preventDefault(); open(e) },
      thumb(e, lazyDraw = true),
      caption(n, e)
    )

  /** The number of an example in a large circle. It is under the page, not
    * on it, so that it does not cover the page title. */
  private def number(n: Int): HtmlElement = span(cls := "cat-num", n.toString)

  /** The number, the name and the level tag of an example. */
  private def caption(n: Int, e: Entry): HtmlElement =
    div(
      cls := "cat-card__label",
      number(n),
      span(cls := "cat-card__name", child.text <-- s(e.name)),
      e.level.map(l => span(cls := "cat-card__level", child.text <-- s(l)))
    )

  /** The scaled-down page. With `lazyDraw`, the page is
    * made only when the thumbnail comes near the screen. The page is made
    * again when the app language changes. */
  private def thumb(e: Entry, lazyDraw: Boolean): HtmlElement =
    val drawn = Var(!lazyDraw)
    div(
      cls := "cat-thumb",
      div(
        cls := "cat-thumb__page",
        child <-- drawn.signal.combineWith(AppState.lang.signal.distinct).map { (on, lang) =>
          if on then e.page(lang) else emptyNode
        }
      ),
      if lazyDraw then whenNear(() => drawn.set(true)) else emptyMod
    )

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

  /** The examples on each printed page. */
  private val PerPage = 9

  private val groupOf: Map[Int, Group] =
    Catalog.groups.flatMap((g, es) => es.map((n, _) => n -> g)).toMap

  /** The printed catalog: A4 pages of 3 × 3 cells, the title on the first
    * page. A cell reads on its own: number, page, glyph, name and level. */
  private def printPages(): Vector[HtmlElement] =
    Catalog.numbered.grouped(PerPage).zipWithIndex.map { (chunk, i) =>
      div(
        cls := "cat-print-page",
        when(i == 0)(h1(cls := "cat-print__title", child.text <-- s(_.catalog.printTitle))),
        div(
          cls := "cat-print-grid",
          chunk.map { (n, e) =>
            div(
              cls := "cat-cell",
              thumb(e, lazyDraw = false),
              div(
                cls := "cat-cell__name",
                number(n),
                span(cls := "cat-cell__glyph", groupOf(n).glyph),
                span(child.text <-- s(e.name)),
                e.level.map(l => span(cls := "cat-card__level", child.text <-- s(l)))
              )
            )
          }
        )
      )
    }.toVector

  // ---------- the large view ----------

  /** What the action bar shows under its buttons. */
  private enum Panel:
    case Closed
    case Books(books: Vector[Recipe])
    /** The row was added to the book `id` (`saved` false: the save failed). */
    case Added(id: String, name: String, saved: Boolean)

  /** The buttons of the large view: Open and Add to workbook, when the
    * example has them; Add shows the saved books and "New book", then a
    * note with a link to the book. */
  private def actions(e: Entry, close: () => Unit): Seq[HtmlElement] =
    val panel = Var(Panel.Closed)
    def go(p: Page): Unit =
      close()
      Routing.go(p)
    val buttons = div(
      cls := "row cat-actions",
      e.source.open.map(p =>
        Components.primary(s(_.catalog.open), go(p)).amend(dataAttr("testid") := "cat-open")),
      e.source.row.map(_ =>
        Components.ghost(s(_.catalog.addToWorkbook), panel.set(Panel.Books(loadBooks())))
          .amend(dataAttr("testid") := "cat-add"))
    )
    val below = div(
      child <-- panel.signal.map {
        case Panel.Closed => emptyNode
        case Panel.Books(books) =>
          div(
            cls := "cat-books",
            books.map(b =>
              button(
                typ := "button",
                cls := "cat-book",
                dataAttr("testid") := s"cat-book-${b.id}",
                span(cls := "cat-book__emoji", b.coverEmoji),
                span(child.text <-- s(bookName(b))),
                onClick --> (_ => e.source.row.foreach(r => panel.set(add(r, Some(b.id)))))
              )),
            button(
              typ := "button",
              cls := "cat-book cat-book--new",
              dataAttr("testid") := "cat-new-book",
              span(cls := "cat-book__emoji", "＋"),
              span(child.text <-- s(_.catalog.newBook)),
              onClick --> (_ => e.source.row.foreach(r => panel.set(add(r, None))))
            )
          )
        case Panel.Added(id, name, saved) =>
          div(
            cls := "cat-added",
            p(
              dataAttr("testid") := "cat-added",
              child.text <-- s(str =>
                if saved then str.catalog.added.replace("{}", if name.trim.nonEmpty then name.trim else str.workbook.unnamedBook)
                else str.workbook.saveFailed)
            ),
            when(saved)(
              Components.ghost(s(_.catalog.openBook), go(Page.Workbook(Some(id)))).amend(dataAttr("testid") := "cat-open-book"))
          )
      }
    )
    Seq(buttons, below)

  private def bookName(b: Recipe): tandu.i18n.Strings => String =
    str => if b.name.trim.nonEmpty then b.name.trim else str.workbook.unnamedBook

  private def loadBooks(): Vector[Recipe] =
    Storage.loadWorkbookBooks().map(Codec.booksFromJson).getOrElse(Vector.empty)

  /** Add `row` at the end of the saved book `target`, or of a new book
    * when `target` is None (or no longer saved), and save the books. */
  private def add(row: Row, target: Option[String]): Panel =
    val books = loadBooks()
    val book = target.flatMap(id => books.find(_.id == id)) match
      case Some(b) => b.copy(rows = b.rows :+ row)
      case None    => Workbook.freshRecipe(Vector(row))
    val updated =
      if books.exists(_.id == book.id) then books.map(b => if b.id == book.id then book else b)
      else books :+ book
    Panel.Added(book.id, book.name, Storage.saveWorkbookBooks(Codec.booksToJson(updated)))
