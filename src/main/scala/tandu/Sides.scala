package tandu

import tandu.catalog.Catalog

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

  /** The activities that have a print page. The catalog links to each print
    * page, so a print page and its catalog entry cannot go out of step. */
  val printable: Set[String] =
    Catalog.entries.flatMap(_.source.open).collect {
      case Page.Activity(id, PrintMode :: _) => id
    }.toSet

  /** The side of a page. Home is on no side. The print path of an activity
    * with no print page is on the play side (the chooser shows there). */
  def sideOf(page: Page): Option[Side] = page match
    case Page.Home                                  => None
    case Page.Play                                  => Some(Side.Play)
    case Page.Print                                 => Some(Side.Print)
    case Page.Activity(id, PrintMode :: _) if printable(id) => Some(Side.Print)
    case Page.Activity(_, _)                        => Some(Side.Play)
    case Page.Tool(id)                              => Some(if id == "paper" then Side.Print else Side.Play)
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
    case Page.Workbook(Some(_)) | Page.WorkbookShared(_) => Some(Page.Workbook(None))
    case other                                         => sideOf(other).map(hub)
