package tandu

import com.raquo.laminar.api.L.*
import org.scalajs.dom
import tandu.pages.{ActivityPage, HomePage, PlayPage, PrintPage, ToolPage, WorkbookPage}

@main def main(): Unit =
  Pwa.init()

  // Drive document.title from (route × language) so deep links and lang
  // switches both update the tab — Waypoint's getPageTitle only fires on
  // route changes.
  val _ = Routing.router.currentPageSignal
    .combineWith(AppState.strings)
    .map((p, s) => Routing.title(p, s))
    .foreach(t => dom.document.title = t)(using unsafeWindowOwner)

  // The old catalog address opens the print hub, and the old print page
  // addresses open the sheet panel; show their own addresses.
  val _ = Routing.router.currentPageSignal.foreach {
    case Page.Print if dom.window.location.pathname == Routing.LegacyCatalogPath => Routing.replace(Page.Print)
    case p: Page.PrintSheet if !dom.window.location.pathname.startsWith("/print/") => Routing.replace(p)
    case _ => ()
  }(using unsafeWindowOwner)

  val container = dom.document.getElementById("app")
  val app = div(
    // Drop the path before .distinct so navigating within an activity doesn't
    // remount its body — sub-choosers subscribe to the path themselves.
    child <-- Routing.router.currentPageSignal
      .map {
        case Page.Home            => Page.Home
        case Page.Play            => Page.Play
        case Page.Print           => Page.Print
        // The panel of a sheet is in the print hub: the hub stays.
        case Page.PrintSheet(_, _) => Page.Print
        case Page.Activity(id, _) => Page.Activity(id, Nil)
        // Drop the path too: the Paper print page writes its recipe to
        // the URL on each change, and must not mount again.
        case Page.Tool(id, _)     => Page.Tool(id)
        // List ↔ editor ↔ shared-import stay within one mount; the page
        // subscribes to the sub-route itself (same idea as activity
        // sub-choosers).
        case Page.Workbook(_)       => Page.Workbook(None)
        case Page.WorkbookShared(_) => Page.Workbook(None)
      }
      .distinct
      .map {
        case Page.Home              => HomePage.render()
        case Page.Play              => PlayPage.render()
        case Page.Print             => PrintPage.render()
        case Page.PrintSheet(_, _)  => PrintPage.render()
        case Page.Activity(id, _)   => ActivityPage.render(id)
        case Page.Tool(id, _)       => ToolPage.render(id)
        case Page.Workbook(_)       => WorkbookPage.render()
        case Page.WorkbookShared(_) => WorkbookPage.render()
      }
  )
  tandu.ui.Pictures.preload()
  tandu.ui.TracingFont.preload()
  val _ = render(container, app)
