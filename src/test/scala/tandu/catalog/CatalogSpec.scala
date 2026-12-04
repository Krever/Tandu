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
    "solitaire", "four-in-a-row", "memory-chain", "hangman", "checkers", "chess", "minesweeper",
    "freeze-dance", "hot-potato", "active-games", "word-association", "twenty-questions", "i-spy",
    "story-building", "last-letter", "would-you-rather", "clock", "reading", "jigsaw", "draw-and-guess"
  )

  private lazy val sheets: Vector[(Entry, Sheet[?, ?])] =
    entries.collect { e => e.source match { case s: Sheet[?, ?] => (e, s) } }

  private def entry(key: String): Entry = entries.find(_.key == key).get

  test("numbers are 1…N with no gaps; keys are distinct") {
    val _ = assert(entries.size == 39)
    val _ = assert(numbered.map(_._1) == (1 to entries.size).toVector)
    val _ = assert(numbered.map(_._2) == entries)
    assert(entries.map(_.key).distinct.size == entries.size)
  }

  test("every printable activity has an entry") {
    val groupIds = entries.map(_.groupId).toSet - "paper"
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
    val _ = assert(sheets.size == 31)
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
    assert(token("maze-hex") == "s13.balanced.off.pp4.hex")
  }

  test("Open and the workbook row of each kind") {
    val _ = assert(entry("memory").source.row.isEmpty && entry("categories").source.row.isEmpty)
    val _ = assert(entry("tic-tac-toe").source.open.isEmpty && entry("gomoku").source.open.isEmpty)
    val _ = assert(entry("math-pyramids").source.open.contains(tandu.Page.Activity("math-practice", List("print", "pyramids.n20"))))
    val _ = assert(entry("paper-lined").source.open.contains(tandu.Page.Tool("paper")))
    assert(entry("memory").source.open.contains(tandu.Page.Activity("memory", List("print"))))
  }

  test("level tags come from the preset names") {
    val en = Strings.en
    val _ = assert(entry("math-pyramids").level.map(_(en)).contains("Medium"))
    val _ = assert(entry("letters").level.isEmpty)
    val _ = assert(entry("dtd-numbers").level.map(_(en)).contains("Easy"))
    val _ = assert(entry("dtd-scene").level.map(_(en)).contains("Hard"))
    assert(entry("snf-count").level.isEmpty)
  }

  test("groups keep the entry order, and each group is in one place") {
    val _ = assert(groups.flatMap(_._2) == numbered)
    val _ = assert(groups.map(_._1.id).distinct.size == groups.size)
    for (g, es) <- groups do
      val _ = assert(es.forall(_._2.groupId == g.id), g.id)
    assert(groups.head._1.id == "letter-tracing" && groups.last._1.id == "paper")
  }
