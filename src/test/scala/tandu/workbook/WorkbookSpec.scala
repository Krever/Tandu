package tandu.workbook

import org.scalatest.funsuite.AnyFunSuite
import tandu.workbook.Workbook.Row

class WorkbookSpec extends AnyFunSuite:

  /** The rows of a stored book, without their codes (code 0), so they
    * compare with rows made in the test. */
  private def bookWith(rows: String): Vector[Row] =
    noCodes(Workbook.Codec.booksFromJson(s"""[{"id":"b1","cover":false,"name":"","emoji":"🦊","rows":[$rows]}]""").head.rows)

  private def noCodes(rows: Vector[Row]): Vector[Row] = rows.map(_.copy(code = 0))

  /** A row with code 0. */
  private def row(sourceId: String, count: Int, params: Option[String] = None): Row = Row(sourceId, count, params, 0)

  test("old grid rows keep their pages: Tic-tac-toe 20 boards and Gomoku 10×10") {
    val rows = bookWith("""{"s":"tic-tac-toe-grids","c":1},{"s":"gomoku-grids","c":3}""")
    assert(rows == Vector(
      row("tic-tac-toe", 1, Some("ttt.pp20.s10")),
      row("tic-tac-toe", 3, Some("gomoku.pp20.s10"))
    ))
  }

  test("a Tic-tac-toe row with settings keeps them") {
    assert(bookWith("""{"s":"tic-tac-toe","c":2,"p":"gomoku.pp6.s15"}""") == Vector(row("tic-tac-toe", 2, Some("gomoku.pp6.s15"))))
  }

  test("the grid kind has one source with settings") {
    val (group, source) = Workbook.byId("tic-tac-toe").get
    val _ = assert(group.sources.map(_.id) == List("tic-tac-toe"))
    val _ = assert(source.settings.map(_.default).contains("ttt.pp20.s10"))
    assert(Workbook.byId("tic-tac-toe-grids").isEmpty && Workbook.byId("gomoku-grids").isEmpty)
  }

  test("the Travel preset has a Tic-tac-toe 20 boards row") {
    val travel = Workbook.presets.find(_.id == "travel").get
    assert(noCodes(travel.rows).contains(row("tic-tac-toe", 1, Some("ttt.pp20.s10"))))
  }

  test("an old Battleships row keeps no params and prints the default") {
    val _ = assert(bookWith("""{"s":"battleships","c":2}""") == Vector(row("battleships", 2, None)))
    val (_, source) = Workbook.byId("battleships").get
    val _ = assert(source.settings.map(_.default).contains("s10.n10"))
    assert(source.paramsOf(row("battleships", 1)) == "s10.n10")
  }

  test("old Paper rows keep their pages: blank, lined 10 mm, squared 5 mm") {
    val rows = bookWith("""{"s":"paper-blank","c":1},{"s":"paper-lined","c":2},{"s":"paper-squared","c":3}""")
    assert(rows == Vector(
      row("paper", 1, Some("blank.m")),
      row("paper", 2, Some("lined.m")),
      row("paper", 3, Some("squared.s"))
    ))
  }

  test("the Paper kind has one source with settings; a row without settings is lined") {
    val (group, source) = Workbook.byId("paper").get
    val _ = assert(group.sources.map(_.id) == List("paper"))
    val _ = assert(source.paramsOf(row("paper", 1)) == "lined.m")
    val _ = assert(bookWith("""{"s":"paper","c":1,"p":"hand.s"}""") == Vector(row("paper", 1, Some("hand.s"))))
    assert(List("paper-blank", "paper-lined", "paper-squared").forall(Workbook.byId(_).isEmpty))
  }

  test("a row stored before codes gets the code of its position: the same on each read") {
    val json = """[{"id":"b1","cover":false,"name":"","emoji":"🦊","rows":[{"s":"maze","c":1},{"s":"maze","c":1}]}]"""
    val a = Workbook.Codec.booksFromJson(json).head.rows.map(_.code)
    val b = Workbook.Codec.booksFromJson(json).head.rows.map(_.code)
    val _ = assert(a == b)
    assert(a.distinct.size == 2)
  }

  test("the book JSON keeps the row codes and the book code") {
    val book = Workbook.withBookCode(Workbook.freshRecipe(Vector(Row("maze", 2), Row("sudoku", 1))), 4242)
    val back = Workbook.Codec.booksFromJson(Workbook.Codec.booksToJson(Vector(book))).head
    val _ = assert(back.rows == book.rows)
    val _ = assert(back.code.contains(4242))
    assert(back.bookCode.contains(4242))
  }

  test("a book code gives each row a code; a changed row code drops the book code") {
    val book = Workbook.withBookCode(Workbook.freshRecipe(Vector(Row("maze", 1), Row("maze", 1))), 7)
    val _ = assert(book.rows.map(_.code) == Vector(tandu.ui.PrintCode.ofRow(7, 0), tandu.ui.PrintCode.ofRow(7, 1)))
    val _ = assert(book.bookCode.contains(7))
    val _ = assert(Workbook.withBookCode(book, 7) == book)
    val changed = book.copy(rows = book.rows.updated(1, book.rows(1).copy(code = 99)))
    val _ = assert(changed.bookCode.isEmpty)
    assert(Workbook.freshRecipe().bookCode.isEmpty)
  }

  test("a preset applied twice gives the same rows with new codes") {
    val p = Workbook.presets.find(_.id == "age-6-7").get
    val (a, b) = (Workbook.freshCodes(p.rows), Workbook.freshCodes(p.rows))
    val _ = assert(Workbook.sameRows(a, p.rows) && Workbook.sameRows(b, p.rows))
    assert(a.map(_.code) != b.map(_.code))
  }
