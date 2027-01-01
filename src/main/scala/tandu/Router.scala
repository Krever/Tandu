package tandu

import com.raquo.laminar.api.L
import com.raquo.laminar.api.L.*
import com.raquo.waypoint.*
import tandu.activities.Registry
import tandu.i18n.Strings
import tandu.tools.Tools

enum Page:
  case Home
  /** The play hub: every activity that has a way to play, and the play tools. */
  case Play
  /** The print hub: the workbook, the print catalog and paper. */
  case Print
  /** The print hub with the panel of one sheet open. `id` is the activity
    * id (or "paper"); `segment` is the URL segment of the sheet (see
    * SheetBuilder.encodeSegment), or empty for the default sheet. */
  case PrintSheet(id: String, segment: String = "")
  case Activity(id: String, path: List[String] = Nil)
  /** A tool. `path` is the rest of the URL after the tool id: the recipe
    * token of the Paper print page, or nothing. */
  case Tool(id: String, path: List[String] = Nil)
  case Workbook(book: Option[String] = None)
  /** A shared workbook recipe arriving as a link; `payload` is the encoded
    * recipe, imported on visit (see WorkbookPage). */
  case WorkbookShared(payload: String)

object Routing:

  // Use staticPartial (value-equality match) rather than static. With Scala 3
  // enum cases, ClassTag[Page.Home.type].runtimeClass is the erased enum class
  // (Page), so a Total route's `case p: Page.Home.type` matches every Page —
  // making routeHome swallow Activity/Tool pages during encode and pushState
  // would always set the URL to "/".
  private val routeHome: Route[Page.Home.type, Unit] =
    Route.staticPartial(Page.Home, root / endOfSegments)

  private val routeActivity: Route[Page.Activity, (String, List[String])] =
    Route[Page.Activity, (String, List[String])](
      encode = a => (a.id, a.path),
      decode = (id, path) => Page.Activity(id, path),
      pattern = root / "activity" / segment[String] / remainingSegments
    )

  // The books list is a value-equality static route (it must not swallow the
  // editor pages); the editor route is total over Page.Workbook, so order
  // matters: list first, editor as the fallback for Some(idx).
  private val routeWorkbookList: Route[Page.Workbook, Unit] =
    Route.staticPartial(Page.Workbook(None), root / "workbook" / endOfSegments)

  private val routeWorkbookEditor: Route[Page.Workbook, String] =
    Route[Page.Workbook, String](
      encode = _.book.getOrElse(""),
      decode = id => Page.Workbook(Some(id)),
      pattern = root / "workbook" / segment[String] / endOfSegments
    )

  private val routeWorkbookShared: Route[Page.WorkbookShared, String] =
    Route[Page.WorkbookShared, String](
      encode = _.payload,
      decode = p => Page.WorkbookShared(p),
      pattern = root / "workbook" / "shared" / segment[String] / endOfSegments
    )

  private val routePlay: Route[Page.Play.type, Unit] =
    Route.staticPartial(Page.Play, root / "play" / endOfSegments)

  private val routePrint: Route[Page.Print.type, Unit] =
    Route.staticPartial(Page.Print, root / "print" / endOfSegments)

  /** The old address of the print catalog: it opens the print hub. It comes
    * after [[routePrint]] in the route list, so the print hub encodes as
    * /print. Main then replaces /catalog in the address bar. */
  private val routeCatalogLegacy: Route[Page.Print.type, Unit] =
    Route.staticPartial(Page.Print, root / "catalog" / endOfSegments)

  /** The sheet panel: `/print/<id>/<segment>`, or `/print/<id>` for the
    * default sheet. */
  private val routePrintSheet: Route[Page.PrintSheet, (String, List[String])] =
    Route[Page.PrintSheet, (String, List[String])](
      encode = p => (p.id, if p.segment.isEmpty then Nil else List(p.segment)),
      decode = (id, rest) => Page.PrintSheet(id, rest.headOption.getOrElse("")),
      pattern = root / "print" / segment[String] / remainingSegments
    )

  /** The old print page of an activity, `/activity/<id>/print/<token>`:
    * it opens the sheet panel. Only for an activity with a sheet; for the
    * others the activity page shows (its chooser). It never encodes: Main
    * then replaces the address. */
  private val routeActivityPrintLegacy: Route[Page.PrintSheet, (String, List[String])] =
    Route.applyPF[Page.PrintSheet, (String, List[String])](
      matchEncode = PartialFunction.empty,
      decode = { case (id, rest) if Sides.printable(id) => Page.PrintSheet(id, rest.headOption.getOrElse("")) },
      pattern = root / "activity" / segment[String] / Sides.PrintMode / remainingSegments
    )

  /** The old Paper print page, `/tool/paper/<token>`: it opens the sheet
    * panel of Paper. */
  private val routePaperLegacy: Route[Page.PrintSheet, List[String]] =
    Route.applyPF[Page.PrintSheet, List[String]](
      matchEncode = PartialFunction.empty,
      decode = { case rest => Page.PrintSheet("paper", rest.headOption.getOrElse("")) },
      pattern = root / "tool" / "paper" / remainingSegments
    )

  /** The path of the old catalog address. */
  val LegacyCatalogPath: String = "/catalog"

  private val routeTool: Route[Page.Tool, (String, List[String])] =
    Route[Page.Tool, (String, List[String])](
      encode = t => (t.id, t.path),
      decode = (id, path) => Page.Tool(id, path),
      pattern = root / "tool" / segment[String] / remainingSegments
    )

  private def serialize(page: Page): String = page match
    case Page.Home               => "h"
    case Page.Play               => "p"
    case Page.Print              => "pr"
    case Page.PrintSheet(i, seg) => s"ps:$i/$seg"
    case Page.Activity(i, Nil)   => s"a:$i"
    case Page.Activity(i, path)  => s"a:$i/${path.mkString("/")}"
    case Page.Tool(i, Nil)       => s"t:$i"
    case Page.Tool(i, path)      => s"t:$i/${path.mkString("/")}"
    case Page.Workbook(None)     => "w"
    case Page.Workbook(Some(i))  => s"w:$i"
    case Page.WorkbookShared(p)  => s"ws:$p"

  private def deserialize(s: String): Page =
    if s == "h" then Page.Home
    else if s == "p" then Page.Play
    else if s == "w" then Page.Workbook(None)
    // "c" is the history state of the old catalog page.
    else if s == "pr" || s == "c" then Page.Print
    else if s.startsWith("ps:") then
      s.drop(3).split("/", 2).toList match
        case id :: seg :: _ => Page.PrintSheet(id, seg)
        case id :: Nil      => Page.PrintSheet(id)
        case Nil            => Page.Print
    else if s.startsWith("ws:") then Page.WorkbookShared(s.drop(3))
    else if s.startsWith("w:") then Page.Workbook(Option.when(s.drop(2).nonEmpty)(s.drop(2)))
    else if s.startsWith("a:") then
      val parts = s.drop(2).split("/").toList
      parts match
        case Nil       => Page.Home
        case id :: tail => Page.Activity(id, tail)
    else if s.startsWith("t:") then
      s.drop(2).split("/").toList match
        case Nil        => Page.Home
        case id :: tail => Page.Tool(id, tail)
    else Page.Home

  val router: Router[Page] = new Router[Page](
    routes = List(routeHome, routePlay, routePrint, routePrintSheet, routeCatalogLegacy, routeWorkbookList, routeWorkbookShared,
      routeWorkbookEditor, routeActivityPrintLegacy, routeActivity, routePaperLegacy, routeTool),
    serializePage = serialize,
    deserializePage = deserialize,
    getPageTitle = _ => "Tandu",
    routeFallback = _ => Page.Home,
    popStateEvents = L.windowEvents(_.onPopState),
    owner = L.unsafeWindowOwner
  )

  def go(page: Page): Unit = router.pushState(page)
  def replace(page: Page): Unit = router.replaceState(page)

  /** Document title for a page in the current language. Used by the
    * Main subscription so the browser tab and shared-link previews
    * reflect the activity/tool the user is on. */
  def title(page: Page, s: Strings): String = page match
    case Page.Home            => s.appTitle
    case Page.Play            => s"${s.sides.play} — ${s.appTitle}"
    case Page.Print           => s"${s.sides.print} — ${s.appTitle}"
    case Page.PrintSheet(id, _) =>
      Registry.byId(id).map(_.name(s)).orElse(Tools.byId(id).map(_.name(s)))
        .orElse(tandu.catalog.Catalog.printOnlyName(id).map(_(s)))
        .fold(s"${s.sides.print} — ${s.appTitle}")(n => s"$n — ${s.appTitle}")
    case Page.Activity(id, _) =>
      Registry.byId(id).map(a => s"${a.name(s)} — ${s.appTitle}").getOrElse(s.appTitle)
    case Page.Tool(id, _)     =>
      Tools.byId(id).map(t => s"${t.name(s)} — ${s.appTitle}").getOrElse(s.appTitle)
    case Page.Workbook(_)        => s"${s.workbook.name} — ${s.appTitle}"
    case Page.WorkbookShared(_)  => s"${s.workbook.name} — ${s.appTitle}"
