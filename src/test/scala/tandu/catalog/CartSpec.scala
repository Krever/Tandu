package tandu.catalog

import org.scalatest.funsuite.AnyFunSuite
import tandu.workbook.Workbook.{Recipe, Row}

class CartSpec extends AnyFunSuite:

  private def book(id: String, rows: Row*): Recipe = Recipe(id, rows.toVector, cover = true, name = id, coverEmoji = "🦊")

  private val sudoku = Row("sudoku", 1, Some("g4.shapes.easy.pp6"))
  private val maze = Row("maze", 2, Some("s11.winding.few.pp4"))
  private val books = Vector(book("a", maze), book("b"))

  test("the current book is the saved book with the saved id; a deleted book gives no book") {
    val _ = assert(Cart.current(books, Some("b")).map(_.id).contains("b"))
    val _ = assert(Cart.current(books, Some("gone")).isEmpty)
    assert(Cart.current(books, None).isEmpty)
  }

  test("add puts the row at the end of the target book, and keeps the other books") {
    val (after, id) = Cart.add(books, Some("a"), sudoku)
    val _ = assert(id == "a")
    val _ = assert(after.map(_.id) == Vector("a", "b"))
    val _ = assert(after(0).rows == Vector(maze, sudoku))
    assert(after(1) == books(1))
  }

  test("add with no current book (or a deleted one) makes a new book at the end") {
    for target <- List(None, Some("gone")) do
      val (after, id) = Cart.add(books, target, sudoku)
      val _ = assert(after.size == 3 && after.take(2) == books)
      val _ = assert(after(2).id == id && !books.exists(_.id == id))
      assert(after(2).rows == Vector(sudoku))
  }

  test("a new empty book goes at the end") {
    val (after, id) = Cart.newBook(books)
    val _ = assert(after.size == 3 && after.last.id == id)
    assert(after.last.rows.isEmpty)
  }

  test("pages are the sum of the row counts") {
    val _ = assert(Cart.pages(book("x")) == 0)
    assert(Cart.pages(book("x", maze, sudoku, sudoku.copy(count = 3))) == 6)
  }

  test("a card matches rows with its source and its settings, whatever the page count") {
    val b = book("x", sudoku, maze, sudoku.copy(count = 4), sudoku.copy(params = Some("g9.digits.hard.pp1")))
    val _ = assert(Cart.matches(b, sudoku) == 2)
    val _ = assert(Cart.matches(b, maze.copy(count = 1)) == 1)
    assert(Cart.matches(b, Row("paper", 1, Some("lined.m"))) == 0)
  }

  test("a row without settings matches the card with the default settings") {
    val b = book("x", Row("paper", 1), Row("paper", 1, Some("squared.s")))
    val _ = assert(Cart.matches(b, Row("paper", 1, Some("lined.m"))) == 1)
    assert(Cart.matches(b, Row("paper", 1, Some("blank.m"))) == 0)
  }

  test("the page stepper: − at one removes the row, + stops at the max") {
    val max = tandu.workbook.Workbook.MaxCount
    val bs = Vector(book("x", sudoku, maze.copy(count = max)))
    val _ = assert(Cart.bump(bs, "x", 0, 1).head.rows == Vector(sudoku.copy(count = 2), maze.copy(count = max)))
    val _ = assert(Cart.bump(bs, "x", 1, 1).head.rows == bs.head.rows)
    val _ = assert(Cart.bump(bs, "x", 1, -1).head.rows == Vector(sudoku, maze.copy(count = max - 1)))
    val _ = assert(Cart.bump(bs, "x", 0, -1).head.rows == Vector(maze.copy(count = max)))
    assert(Cart.bump(bs, "y", 0, -1) == bs)
  }

  test("remove takes out one row; an unknown row changes nothing") {
    val bs = Vector(book("x", sudoku, maze))
    val _ = assert(Cart.remove(bs, "x", 0).head.rows == Vector(maze))
    assert(Cart.remove(bs, "x", 5) == bs)
  }

  test("a new book from an add gets the typed name; an add to a saved book keeps its name") {
    val (after, id) = Cart.add(books, None, sudoku, "Summer")
    val _ = assert(after.find(_.id == id).map(_.name).contains("Summer"))
    assert(Cart.add(books, Some("a"), sudoku, "Summer")._1.head.name == "a")
  }

  test("rename changes the name of one book only") {
    val after = Cart.rename(books, "b", "Holiday")
    val _ = assert(after.map(_.name) == Vector("a", "Holiday"))
    assert(Cart.rename(books, "gone", "X") == books)
  }
