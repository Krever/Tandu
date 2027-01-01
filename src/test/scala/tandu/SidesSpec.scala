package tandu

import org.scalatest.funsuite.AnyFunSuite
import tandu.activities.Registry

class SidesSpec extends AnyFunSuite:

  test("a mode with the id print is a print mode; other modes are ways to play") {
    val _ = assert(Sides.isPrintMode("print"))
    val _ = assert(!Sides.isPrintMode("paper"))
    val _ = assert(!Sides.isPrintMode("in-app"))
  }

  test("the printable activities are the fourteen with a print page") {
    val _ = assert(Sides.printable == Set(
      "battleships", "categories", "dot-to-dot", "four-in-a-row", "guide-robot", "letter-tracing", "math-practice",
      "maze", "memory", "seek-and-find", "sudoku", "tic-tac-toe", "word-builder", "word-search"
    ))
  }

  test("each printable activity is a registered activity") {
    val ids = Registry.all.map(_.id).toSet
    val _ = assert(Sides.printable.subsetOf(ids))
  }

  test("the side of each page kind") {
    import Side.*
    val _ = assert(Sides.sideOf(Page.Home).isEmpty)
    val _ = assert(Sides.sideOf(Page.Play).contains(Play))
    val _ = assert(Sides.sideOf(Page.Print).contains(Print))
    val _ = assert(Sides.sideOf(Page.Activity("chess")).contains(Play))
    val _ = assert(Sides.sideOf(Page.Activity("chess", List("in-app"))).contains(Play))
    val _ = assert(Sides.sideOf(Page.Activity("sudoku", List("print"))).contains(Print))
    val _ = assert(Sides.sideOf(Page.Activity("sudoku", List("print", "tok"))).contains(Print))
    // An activity with no print page: its "print" path is on the play side.
    val _ = assert(Sides.sideOf(Page.Activity("chess", List("print"))).contains(Play))
    val _ = assert(Sides.sideOf(Page.Tool("dice")).contains(Play))
    val _ = assert(Sides.sideOf(Page.Tool("paper")).contains(Print))
    val _ = assert(Sides.sideOf(Page.Tool("paper", List("hand.l"))).contains(Print))
    val _ = assert(Sides.sideOf(Page.Workbook(None)).contains(Print))
    val _ = assert(Sides.sideOf(Page.Workbook(Some("x"))).contains(Print))
    val _ = assert(Sides.sideOf(Page.WorkbookShared("p")).contains(Print))
  }

  test("each side has its hub") {
    val _ = assert(Sides.hub(Side.Play) == Page.Play)
    val _ = assert(Sides.hub(Side.Print) == Page.Print)
  }

  test("back goes to the side, the hubs go to Home, a book goes to the books list") {
    val _ = assert(Sides.backOf(Page.Home).isEmpty)
    val _ = assert(Sides.backOf(Page.Play).contains(Page.Home))
    val _ = assert(Sides.backOf(Page.Print).contains(Page.Home))
    val _ = assert(Sides.backOf(Page.Activity("chess", List("in-app"))).contains(Page.Play))
    val _ = assert(Sides.backOf(Page.Activity("maze")).contains(Page.Play))
    val _ = assert(Sides.backOf(Page.Activity("maze", List("print"))).contains(Page.Print))
    val _ = assert(Sides.backOf(Page.Activity("chess", List("print"))).contains(Page.Play))
    val _ = assert(Sides.backOf(Page.Tool("timer")).contains(Page.Play))
    val _ = assert(Sides.backOf(Page.Tool("paper")).contains(Page.Print))
    val _ = assert(Sides.backOf(Page.Tool("paper", List("squared.s"))).contains(Page.Print))
    val _ = assert(Sides.backOf(Page.Workbook(None)).contains(Page.Print))
    val _ = assert(Sides.backOf(Page.Workbook(Some("x"))).contains(Page.Workbook(None)))
    val _ = assert(Sides.backOf(Page.WorkbookShared("p")).contains(Page.Workbook(None)))
  }
