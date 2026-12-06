package tandu.catalog

import tandu.workbook.Workbook
import tandu.workbook.Workbook.{MaxCount, Recipe, Row}

/** The book cart of the catalog: the current book and the changes that the
  * catalog makes to the saved books. This object has no DOM and no
  * storage: each change takes the saved books and gives the new books. */
object Cart:

  /** The current book: the saved book with the id `saved`. None when no
    * id is saved, or when no saved book has that id (the book was
    * deleted). */
  def current(books: Vector[Recipe], saved: Option[String]): Option[Recipe] =
    saved.flatMap(id => books.find(_.id == id))

  /** Add `row` at the end of the book `target`. When `target` is None or
    * is not a saved book, a new book with the name `newName` and the row
    * goes at the end of the list. Gives the books and the id of the book
    * that has the row. */
  def add(books: Vector[Recipe], target: Option[String], row: Row, newName: String = ""): (Vector[Recipe], String) =
    current(books, target) match
      case Some(b) => (update(books, b.id)(r => r.copy(rows = r.rows :+ row)), b.id)
      case None =>
        val b = Workbook.freshRecipe(Vector(row), newName)
        (books :+ b, b.id)

  /** Give the book `bookId` the name `name`. */
  def rename(books: Vector[Recipe], bookId: String, name: String): Vector[Recipe] =
    update(books, bookId)(_.copy(name = name))

  /** A new empty book at the end of the list, and its id. */
  def newBook(books: Vector[Recipe]): (Vector[Recipe], String) =
    val b = Workbook.freshRecipe()
    (books :+ b, b.id)

  /** All the pages of the rows of a book (the cover page is not
    * included). */
  def pages(book: Recipe): Int = book.rows.map(_.count).sum

  /** The number of rows of `book` with the source and the settings of
    * `row`. A row without settings has the default settings of its
    * source. */
  def matches(book: Recipe, row: Row): Int =
    val key = settingsOf(row)
    book.rows.count(r => r.sourceId == row.sourceId && settingsOf(r) == key)

  private def settingsOf(row: Row): Option[String] =
    Workbook.byId(row.sourceId).flatMap((_, src) => src.settings.map(_ => src.paramsOf(row))).orElse(row.params)

  /** Change the page count of the row `idx` of the book `bookId` by
    * `delta`. As on the workbook page, − at one removes the row, and +
    * stops at [[Workbook.MaxCount]]. */
  def bump(books: Vector[Recipe], bookId: String, idx: Int, delta: Int): Vector[Recipe] =
    update(books, bookId) { r =>
      r.rows.lift(idx).fold(r) { row =>
        val next = row.count + delta
        if next > 0 then r.copy(rows = r.rows.updated(idx, row.copy(count = math.min(MaxCount, next))))
        else r.copy(rows = r.rows.patch(idx, Nil, 1))
      }
    }

  /** Remove the row `idx` of the book `bookId`. */
  def remove(books: Vector[Recipe], bookId: String, idx: Int): Vector[Recipe] =
    update(books, bookId)(r => if r.rows.isDefinedAt(idx) then r.copy(rows = r.rows.patch(idx, Nil, 1)) else r)

  private def update(books: Vector[Recipe], bookId: String)(f: Recipe => Recipe): Vector[Recipe] =
    books.map(b => if b.id == bookId then f(b) else b)
