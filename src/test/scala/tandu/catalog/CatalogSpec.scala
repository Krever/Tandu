package tandu.catalog

import org.scalatest.funsuite.AnyFunSuite
import tandu.activities.Registry
import tandu.i18n.{Lang, Strings}
import tandu.workbook.Workbook

class CatalogSpec extends AnyFunSuite:
  import Catalog.*

  /** The activities that have no print sheet. A new activity must go in
    * this list or get a catalog entry. */
  private val NotPrintable: Set[String] = Set(
    "solitaire", "memory-chain", "hangman", "checkers", "chess", "minesweeper",
    "freeze-dance", "hot-potato", "active-games", "word-association", "twenty-questions", "i-spy",
    "story-building", "last-letter", "would-you-rather", "clock", "reading", "jigsaw", "draw-and-guess"
  )

  private lazy val sheets: Vector[(Entry, Sheet[?, ?])] =
    entries.collect { e => e.source match { case s: Sheet[?, ?] => (e, s) } }

  private def entry(key: String): Entry = entries.find(_.key == key).get

  test("numbers are 1…N with no gaps; keys are distinct") {
    val _ = assert(entries.size == 46)
    val _ = assert(numbered.map(_._1) == (1 to entries.size).toVector)
    val _ = assert(numbered.map(_._2) == entries)
    assert(entries.map(_.key).distinct.size == entries.size)
  }

  test("every printable activity has an entry") {
    // Paper is a tool; Roll and draw, Dots and boxes and Paper soccer are
    // only on the Print side.
    val groupIds = entries.map(_.groupId).toSet - "paper" - "roll-and-draw" - "dots-and-boxes" - "paper-soccer"
    val _ = assert((groupIds intersect NotPrintable).isEmpty, groupIds intersect NotPrintable)
    assert(groupIds ++ NotPrintable == Registry.all.map(_.id).toSet,
      Registry.all.map(_.id).toSet -- groupIds -- NotPrintable)
  }

  test("every workbook page source is used by an entry") {
    val used = entries.flatMap(_.source.row.map(_.sourceId)).toSet
    val all = Workbook.groups.flatMap(_.sources.map(_.id)).toSet
    assert(all subsetOf used, all -- used)
  }

  test("every row names a workbook source") {
    for e <- entries; r <- e.source.row do
      val _ = assert(Workbook.byId(r.sourceId).isDefined, e.key)
      val _ = assert(r.count == 1, e.key)
  }

  test("every sheet token decodes to a recipe that encodes back to the same token") {
    val _ = assert(sheets.size == 46)
    for (e, s) <- sheets do
      val _ = assert(s.canonical == s.token, e.key)
  }

  test("fixed seeds give the same pages") {
    val _ = assert(entries.map(_.seed).distinct.size == entries.size)
    // Dot-to-Dot pages are traced on a canvas, which Node does not have.
    for (e, s) <- sheets if s.activityId != "dot-to-dot"; lang <- List(Lang.En, Lang.Pl) do
      val _ = assert(s.model(lang, e.seed) == s.model(lang, e.seed), e.key)
  }

  test("tokens of chosen examples") {
    def token(key: String) = entry(key).source.asInstanceOf[Sheet[?, ?]].token
    val _ = assert(token("math-pyramids") == "pyramids.n20")
    val _ = assert(token("sudoku-shapes-4") == "g4.shapes.easy.pp6")
    val _ = assert(token("letters") == "t~a-.fade.small.cols2")
    val _ = assert(token("dtd-numbers") == "d15.x1")
    val _ = assert(token("dtd-scene") == "d45.scene")
    val _ = assert(token("memory") == "n12")
    val _ = assert(token("categories") == "basic.r3")
    assert(token("maze-hex") == "s13.balanced.off.pp4.hex")
  }

  test("Open and the workbook row of each kind") {
    val _ = assert(entry("memory").source.row.isEmpty && entry("categories").source.row.isEmpty)
    val _ = assert(entry("tic-tac-toe").source.open.contains(tandu.Page.PrintSheet("tic-tac-toe", "ttt.pp20.s10")))
    val _ = assert(entry("gomoku").source.open.contains(tandu.Page.PrintSheet("tic-tac-toe", "gomoku.pp20.s10")))
    val _ = assert(entry("tic-tac-toe").source.row.map(_.copy(code = 0)).contains(tandu.workbook.Workbook.Row("tic-tac-toe", 1, Some("ttt.pp20.s10"), 0)))
    val _ = assert(entry("gomoku").source.row.map(_.copy(code = 0)).contains(tandu.workbook.Workbook.Row("tic-tac-toe", 1, Some("gomoku.pp20.s10"), 0)))
    val _ = assert(entry("battleships").source.open.contains(tandu.Page.PrintSheet("battleships", "s10.n10")))
    val _ = assert(entry("battleships").source.row.map(_.copy(code = 0)).contains(tandu.workbook.Workbook.Row("battleships", 1, Some("s10.n10"), 0)))
    val _ = assert(entry("categories").source.open.contains(tandu.Page.PrintSheet("categories", "basic.r3")))
    val _ = assert(entry("math-pyramids").source.open.contains(tandu.Page.PrintSheet("math-practice", "pyramids.n20")))
    val _ = assert(entry("paper-blank").source.open.contains(tandu.Page.PrintSheet("paper", "blank.m")))
    val _ = assert(entry("paper-lined").source.open.contains(tandu.Page.PrintSheet("paper", "lined.m")))
    val _ = assert(entry("paper-squared").source.open.contains(tandu.Page.PrintSheet("paper", "squared.s")))
    val _ = assert(entry("paper-handwriting").source.open.contains(tandu.Page.PrintSheet("paper", "hand.m")))
    val _ = assert(entry("paper-handwriting").source.row.map(_.copy(code = 0)).contains(tandu.workbook.Workbook.Row("paper", 1, Some("hand.m"), 0)))
    val _ = assert(entries.filter(_.groupId == "paper").map(_.key) ==
      Vector("paper-blank", "paper-lined", "paper-squared", "paper-handwriting"))
    val _ = assert(entry("roll-robot").source.open.contains(tandu.Page.PrintSheet("roll-and-draw", "robot")))
    val _ = assert(entry("roll-alien").source.row.map(_.copy(code = 0)).contains(tandu.workbook.Workbook.Row("roll-and-draw", 1, Some("alien"), 0)))
    val _ = assert(groupOf("roll-and-draw").name(Strings.en) == "Roll and draw")
    val _ = assert(entry("four-in-a-row").source.open.contains(tandu.Page.PrintSheet("four-in-a-row", "7x6.pp6")))
    val _ = assert(entry("four-in-a-row").source.row.map(_.copy(code = 0)).contains(tandu.workbook.Workbook.Row("four-in-a-row", 1, Some("7x6.pp6"), 0)))
    assert(entry("memory").source.open.contains(tandu.Page.PrintSheet("memory", "n12")))
  }

  test("level tags come from the preset names") {
    val en = Strings.en
    val _ = assert(entry("math-pyramids").level.map(_(en)).contains("Medium"))
    val _ = assert(entry("letters").level.isEmpty)
    val _ = assert(entry("dtd-numbers").level.map(_(en)).contains("Easy"))
    val _ = assert(entry("dtd-scene").level.map(_(en)).contains("Hard"))
    val _ = assert(entry("memory").level.map(_(en)).contains("Medium"))
    assert(entry("snf-count").level.isEmpty)
  }

  test("groups keep the entry order, and each group is in one place") {
    val _ = assert(groups.flatMap(_._2) == numbered)
    val _ = assert(groups.map(_._1.id).distinct.size == groups.size)
    for (g, es) <- groups do
      val _ = assert(es.forall(_._2.groupId == g.id), g.id)
    val _ = assert(groups.head._1.id == "letter-tracing" && groups.last._1.id == "paper-soccer")
    val ids = groups.map(_._1.id)
    assert(ids(ids.indexOf("memory") - 1) == "paper")
  }

  // ---------- kinds and the filter ----------

  test("to play with entries are last, after all worksheets") {
    val _ = assert(entries.size == 46)
    val _ = assert(numbered.filter(_._2.kind == Kind.ToPlay).map((n, e) => (n, e.key)) ==
      Vector(36 -> "memory", 37 -> "tic-tac-toe", 38 -> "gomoku", 39 -> "battleships", 40 -> "categories",
        41 -> "roll-monster", 42 -> "roll-robot", 43 -> "roll-alien", 44 -> "four-in-a-row", 45 -> "dots-and-boxes", 46 -> "paper-soccer"))
    val _ = assert(numbered.take(35).forall(_._2.kind == Kind.Worksheet))
    assert(numbered(34)._2.key == "paper-handwriting")
  }

  test("each group holds one kind") {
    for (g, es) <- groups do
      val _ = assert(es.map(_._2.kind).distinct.size == 1, g.id)
  }

  test("filters keep the numbers") {
    val _ = assert(groupsOf(Filter.ToPlay).flatMap(_._2).map(_._1) == (36 to 46).toVector)
    val _ = assert(groupsOf(Filter.Worksheets).flatMap(_._2).map(_._1) == (1 to 35).toVector)
    val _ = assert(groupsOf(Filter.All).flatMap(_._2) == numbered)
    // Group names are functions: compare the ids.
    assert(groupsOf(Filter.All).map((g, es) => (g.id, es)) == groups.map((g, es) => (g.id, es)))
  }

  test("filter keys; an unknown key gives All") {
    val _ = assert(Filter.values.map(_.key).toList == List("all", "worksheets", "play"))
    val _ = assert(Filter.decode("play") == Filter.ToPlay)
    val _ = assert(Filter.decode("zz") == Filter.All)
    val _ = assert(Filter.values.toList.map(f => Filter.decode(f.key)) == Filter.values.toList)
    val _ = assert(Filter.All.shows(Kind.ToPlay) && Filter.All.shows(Kind.Worksheet))
    assert(!Filter.Worksheets.shows(Kind.ToPlay) && !Filter.ToPlay.shows(Kind.Worksheet))
  }

  // ---------- the printed catalog ----------

  private def cellsPerPage(ps: Vector[PrintPage]): Vector[Int] = ps.map(_.blocks.map(_.cells.size).sum)
  private def numbersOf(ps: Vector[PrintPage]): Vector[Int] = ps.flatMap(_.blocks.flatMap(_.cells.map(_._1)))

  test("printed pages under All: the games last, under the heading") {
    val ps = printPages(Filter.All)
    val _ = assert(cellsPerPage(ps) == Vector(9, 9, 9, 8, 9, 2))
    val _ = assert(ps.map(_.title) == Vector(true, false, false, false, false, false))
    val _ = assert(numbersOf(ps) == (1 to 46).toVector)
    val _ = assert(ps.forall(_.blocks.forall(b => b.cells.nonEmpty && b.cells.size <= RowCells)))
    val headed = ps.flatMap(_.blocks).filter(_.heading)
    val _ = assert(headed.size == 1)
    val _ = assert(ps(4).blocks.head.heading)
    assert(ps(4).blocks.flatMap(_.cells.map(_._1)) == (36 to 44).toVector)
  }

  test("printed pages under Worksheets and To play with") {
    val ws = printPages(Filter.Worksheets)
    val _ = assert(cellsPerPage(ws) == Vector(9, 9, 9, 8))
    val _ = assert(numbersOf(ws) == (1 to 35).toVector)
    val _ = assert(!ws.exists(_.blocks.exists(_.heading)))
    val play = printPages(Filter.ToPlay)
    // 11 cards: 3 rows of 3 on the first page, the last 2 on a second.
    val _ = assert(cellsPerPage(play) == Vector(9, 2) && play.map(_.title) == Vector(true, false))
    val _ = assert(numbersOf(play) == (36 to 46).toVector)
    assert(!play.exists(_.blocks.exists(_.heading)))
  }

  test("a page holds 3 rows; 2 when it has both the title and the heading") {
    val row = numbered.take(3)
    val plain = Vector.fill(4)(Block(heading = false, row))
    val _ = assert(paginate(plain).map(_.blocks.size) == Vector(3, 1))
    val headed = Vector(Block(heading = false, row), Block(heading = true, row), Block(heading = false, row), Block(heading = false, row))
    val ps = paginate(headed)
    val _ = assert(ps.map(_.blocks.size) == Vector(2, 2))
    val _ = assert(ps.map(_.title) == Vector(true, false))
    // On a page without the title, the heading and 2 more rows fit.
    val later = Vector.fill(3)(Block(heading = false, row)) ++ Vector(Block(heading = true, row)) ++ Vector.fill(2)(Block(heading = false, row))
    assert(paginate(later).map(_.blocks.size) == Vector(3, 3))
  }
