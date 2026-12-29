package tandu

import tandu.catalog.Catalog
import tandu.ui.SheetBuilder

/** The two sides of the app. A visitor comes to play or to print, almost
  * never both at the same time. */
enum Side:
  case Play, Print

/** Which side a page or a mode is on, and where Back goes. */
object Sides:

  /** The id of the mode that is the print page of an activity. */
  val PrintMode: String = "print"

  /** True when the mode is a print page. Every other mode is a way to play. */
  def isPrintMode(id: String): Boolean = id == PrintMode

  /** The activities that have a sheet panel (a print page): the sheet
    * kinds of the catalog, so a panel and its catalog entries cannot go
    * out of step. Paper is a tool, not an activity. */
  val printable: Set[String] =
    Catalog.sheets.values.map(_.route).collect { case SheetBuilder.PrintRoute.Activity(id) => id }.toSet

  /** The side of a page. Home is on no side. The print path of an activity
    * with no print page is on the play side (the chooser shows there). */
  def sideOf(page: Page): Option[Side] = page match
    case Page.Home                                  => None
    case Page.Play                                  => Some(Side.Play)
    case Page.Print | Page.PrintSheet(_, _)         => Some(Side.Print)
    case Page.Activity(id, PrintMode :: _) if printable(id) => Some(Side.Print)
    case Page.Activity(_, _)                        => Some(Side.Play)
    case Page.Tool(id, _)                           => Some(if id == "paper" then Side.Print else Side.Play)
    case Page.Workbook(_) | Page.WorkbookShared(_)  => Some(Side.Print)

  /** The hub page of a side. */
  def hub(side: Side): Page = side match
    case Side.Play  => Page.Play
    case Side.Print => Page.Print

  /** Where the Back button of a page goes. The hubs go to Home; a book (and
    * a shared book that arrives) goes to the books list; every other page
    * goes to the hub of its side. */
  def backOf(page: Page): Option[Page] = page match
    case Page.Home                                     => None
    case Page.Play | Page.Print                        => Some(Page.Home)
    case Page.PrintSheet(_, _)                         => Some(Page.Print)
    case Page.Workbook(Some(_)) | Page.WorkbookShared(_) => Some(Page.Workbook(None))
    case other                                         => sideOf(other).map(hub)
