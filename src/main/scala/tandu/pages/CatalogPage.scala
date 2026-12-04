package tandu.pages

import com.raquo.laminar.api.L.*
import org.scalajs.dom
import tandu.{AppState, Page, Routing, Storage}
import tandu.catalog.Catalog
import tandu.catalog.Catalog.{Entry, Group}
import tandu.ui.{Components, Pictures, Printable}
import tandu.ui.Components.s
import tandu.workbook.Workbook
import tandu.workbook.Workbook.{Codec, Recipe, Row}


/** The print catalog page: the examples in groups, each with its number.
  * A tap on an example opens its print page; a small button under it adds
  * it to a workbook. The numbers are the same on the screen and on paper. */
object CatalogPage:

  /** A thumbnail is drawn when it comes this near the screen. */
  private val DrawMargin = "400px"

  /** The catalog without a page header: the print hub puts it under its
    * own header and the workbook card. */
  def body(): HtmlElement =
    // The example that the "Add to workbook" panel is open for.
    val adding: Var[Option[Entry]] = Var(None)
    // The print copies exist only while printing, so the screen page
    // stays light.
    val printing = Var(false)
    sectionTag(
      cls := "stack-lg cat-body",
      // Ctrl+P and the browser menu print too, not only the button.
      windowEvents(_.onBeforePrint) --> (_ => printing.set(true)),
      windowEvents(_.onAfterPrint) --> (_ => printing.set(false)),
      div(
        cls := "cat-head no-print",
        h2(cls := "h2", child.text <-- s(_.catalog.title)),
        p(cls := "muted", child.text <-- s(_.catalog.intro))
      ),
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
      Catalog.groups.map((g, es) => group(g, es, e => adding.set(Some(e)))),
      child <-- adding.signal.map(_.fold(emptyNode)(e => addSheet(e, () => adding.set(None)))),
      div(
        cls := "print-only",
        // Distinct: the beforeprint of the Print button's own dialog sets
        // true again, and must not build the pages again.
        children <-- printing.signal.distinct.map(on => if on then printPages() else Nil)
      )
    )

  private def group(g: Group, entries: Vector[(Int, Entry)], add: Entry => Unit): HtmlElement =
    sectionTag(
      cls := "cat-group no-print",
      h2(
        cls := "cat-group__head",
        span(cls := s"cat-group__glyph activity-card--${g.tint}", aria.hidden := true, g.glyph),
        span(cls := "cat-group__title", child.text <-- s(g.name))
      ),
      div(cls := "cat-grid", entries.map((n, e) => card(n, e, add)))
    )

  /** One example: a link to its print page (the page picture, the number
    * and the name), then the "Add to workbook" button, outside the link.
    * Tic-tac-toe and Gomoku have no print page: their card is not a link. */
  private def card(n: Int, e: Entry, add: Entry => Unit): HtmlElement =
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
              Routing.go(p)
            },
            body
          )
        case None => div(cls := "cat-card__body", body),
      e.source.row.map(_ =>
        button(
          typ := "button",
          cls := "cat-add",
          dataAttr("testid") := s"cat-add-$n",
          child.text <-- s(str => s"＋ ${str.catalog.addToWorkbook}"),
          onClick --> (_ => add(e))
        ))
    )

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
          }
        )
      )
    }.toVector

  // ---------- add to workbook ----------

  /** What the "Add to workbook" panel shows. */
  private enum Panel:
    case Books(books: Vector[Recipe])
    /** The row was added to the book `id` (`saved` false: the save failed). */
    case Added(id: String, name: String, saved: Boolean)

  /** The "Add to workbook" panel of one example, at the bottom of the
    * screen: the saved books and "New book", then a note with a link to
    * the book. A tap outside the panel, the close button or Esc closes it. */
  private def addSheet(e: Entry, close: () => Unit): HtmlElement =
    val panel = Var[Panel](Panel.Books(loadBooks()))
    div(
      cls := "cat-sheet-backdrop no-print",
      onClick --> (_ => close()),
      documentEvents(_.onKeyDown).filter(_.key == "Escape") --> (_ => close()),
      div(
        cls := "cat-sheet",
        dataAttr("testid") := "cat-sheet",
        role := "dialog",
        htmlAttr("aria-modal", com.raquo.laminar.codecs.StringAsIsCodec) := "true",
        onClick.stopPropagation --> (_ => ()),
        div(
          cls := "row cat-sheet__head",
          span(cls := "cat-sheet__title", child.text <-- s(str => s"${str.catalog.addToWorkbook}: ${e.name(str)}")),
          button(typ := "button", cls := "btn btn--ghost btn--icon", aria.label <-- s(_.common.close), "✕", onClick --> (_ => close()))
        ),
        child <-- panel.signal.map {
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
                Components.ghost(s(_.catalog.openBook), { close(); Routing.go(Page.Workbook(Some(id))) })
                  .amend(dataAttr("testid") := "cat-open-book"))
            )
        }
      )
    )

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
