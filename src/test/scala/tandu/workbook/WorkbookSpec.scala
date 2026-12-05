package tandu.workbook

import org.scalatest.funsuite.AnyFunSuite
import tandu.workbook.Workbook.Row

class WorkbookSpec extends AnyFunSuite:

  private def bookWith(rows: String): Vector[Row] =
    Workbook.Codec.booksFromJson(s"""[{"id":"b1","cover":false,"name":"","emoji":"🦊","rows":[$rows]}]""").head.rows

  test("old grid rows keep their pages: Tic-tac-toe 20 boards and Gomoku 10×10") {
    val rows = bookWith("""{"s":"tic-tac-toe-grids","c":1},{"s":"gomoku-grids","c":3}""")
    assert(rows == Vector(
      Row("tic-tac-toe", 1, Some("ttt.pp20.s10")),
      Row("tic-tac-toe", 3, Some("gomoku.pp20.s10"))
    ))
  }

  test("a Tic-tac-toe row with settings keeps them") {
    assert(bookWith("""{"s":"tic-tac-toe","c":2,"p":"gomoku.pp6.s15"}""") == Vector(Row("tic-tac-toe", 2, Some("gomoku.pp6.s15"))))
  }

  test("the grid kind has one source with settings") {
    val (group, source) = Workbook.byId("tic-tac-toe").get
    val _ = assert(group.sources.map(_.id) == List("tic-tac-toe"))
    val _ = assert(source.settings.map(_.default).contains("ttt.pp20.s10"))
    assert(Workbook.byId("tic-tac-toe-grids").isEmpty && Workbook.byId("gomoku-grids").isEmpty)
  }

  test("the Travel preset has a Tic-tac-toe 20 boards row") {
    val travel = Workbook.presets.find(_.id == "travel").get
    assert(travel.rows.contains(Row("tic-tac-toe", 1, Some("ttt.pp20.s10"))))
  }

  test("an old Battleships row keeps no params and prints the default") {
    val _ = assert(bookWith("""{"s":"battleships","c":2}""") == Vector(Row("battleships", 2, None)))
    val (_, source) = Workbook.byId("battleships").get
    val _ = assert(source.settings.map(_.default).contains("s10.n10"))
    assert(source.paramsOf(Row("battleships", 1)) == "s10.n10")
  }

  test("old Paper rows keep their pages: blank, lined 10 mm, squared 5 mm") {
    val rows = bookWith("""{"s":"paper-blank","c":1},{"s":"paper-lined","c":2},{"s":"paper-squared","c":3}""")
    assert(rows == Vector(
      Row("paper", 1, Some("blank.m")),
      Row("paper", 2, Some("lined.m")),
      Row("paper", 3, Some("squared.s"))
    ))
  }

  test("the Paper kind has one source with settings; a row without settings is lined") {
    val (group, source) = Workbook.byId("paper").get
    val _ = assert(group.sources.map(_.id) == List("paper"))
    val _ = assert(source.paramsOf(Row("paper", 1)) == "lined.m")
    val _ = assert(bookWith("""{"s":"paper","c":1,"p":"hand.s"}""") == Vector(Row("paper", 1, Some("hand.s"))))
    assert(List("paper-blank", "paper-lined", "paper-squared").forall(Workbook.byId(_).isEmpty))
  }
