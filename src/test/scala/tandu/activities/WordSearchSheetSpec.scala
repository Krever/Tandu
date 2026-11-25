package tandu.activities

import org.scalatest.funsuite.AnyFunSuite
import tandu.i18n.Lang

import scala.util.Random

class WordSearchSheetSpec extends AnyFunSuite:
  import WordSearch.{Dir, Puzzle}
  import WordSearchSheet.*

  /** The direction of a placed word: from its first cell to its second. */
  private def dirOf(cells: Vector[(Int, Int)]): Dir =
    val ((r0, c0), (r1, c1)) = (cells(0), cells(1))
    Dir(r1 - r0, c1 - c0)

  // (size, words, diagonal, backwards, puzzles per page) of the presets.
  private val Presets = List((8, 6, false, false, 4), (11, 8, true, false, 4), (13, 10, true, true, 1))

  test("directions") {
    val _ = assert(directions(false, false).toSet == Set(Dir(0, 1), Dir(1, 0)))
    val _ = assert(directions(true, false).toSet == Set(Dir(0, 1), Dir(1, 0), Dir(1, 1), Dir(-1, 1)))
    val _ = assert(directions(false, true).toSet == Set(Dir(0, 1), Dir(1, 0), Dir(0, -1), Dir(-1, 0)))
    assert(directions(true, true).toSet.size == 8)
  }

  // The form's corners: the smallest and the largest grid, with the most words.
  private val Limits = List((6, 6), (8, 6), (12, 12), (15, 15))

  test("all asked words are placed, each exactly once, in every language and at the limits") {
    for lang <- Lang.values; (size, words) <- Limits; diag <- List(false, true); back <- List(false, true); s <- 1 to 3 do
      for p <- pagePuzzles(size, words, directions(diag, back), 2, lang, new Random(s)) do
        val _ = assert(p.words.size == words, s"$lang $size $words $diag $back $s: ${p.words}")
        val _ = assert(p.words.forall(occurrences(p, _) == 1), s"$lang $size $diag $back $s: ${p.words.map(w => w -> occurrences(p, w))}")
  }

  test("no word is part of another on a puzzle, forwards or reversed; no word twice on a page") {
    for lang <- Lang.values; (size, words, diag, back, per) <- Presets; s <- 1 to 5 do
      val page = pagePuzzles(size, words, directions(diag, back), per, lang, new Random(s))
      val all = page.flatMap(_.words)
      val _ = assert(all.distinct.size == all.size, s"$lang $size $s: $all")
      for p <- page; a <- p.words; b <- p.words if a != b do
        val _ = assert(!a.contains(b) && !a.contains(b.reverse), s"$lang: $a contains $b")
  }

  test("only allowed directions; each allowed direction appears over 5 pages") {
    for (size, words, diag, back, per) <- Presets do
      val allowed = directions(diag, back).toSet
      val used = (1 to 5).flatMap(s => pagePuzzles(size, words, directions(diag, back), per, Lang.En, new Random(s)))
        .flatMap(_.placements.map(pl => dirOf(pl.cells))).toSet
      val _ = assert(used == allowed, s"$size: used $used, allowed $allowed")
  }

  test("occurrences counts cell sets: a word written once is found once") {
    val grid = Vector("CATX", "XXXX", "XXXX", "XXXX").map(_.toVector)
    val p = Puzzle(4, grid, Vector(WordSearch.Placement("CAT", Vector((0, 0), (0, 1), (0, 2)))))
    val _ = assert(occurrences(p, "CAT") == 1)
    val _ = assert(occurrences(p, "TAC") == 1) // the same cells read backwards
    assert(occurrences(p, "DOG") == 0)
  }

  // ---------- recipe, codec, pages ----------

  private def preset(id: String): SheetConfig = sheetPresets.find(_.presetId == id).get.config

  test("presets") {
    val _ = assert(preset("easy") == SheetConfig(PerPage.Four, 8, 6, diagonal = false, backwards = false, answers = false))
    val _ = assert(preset("medium") == SheetConfig(PerPage.Four, 11, 8, diagonal = true, backwards = false, answers = false))
    assert(preset("hard") == SheetConfig(PerPage.One, 13, 10, diagonal = true, backwards = true, answers = false))
  }

  test("codec round trip and tokens") {
    for c <- sheetPresets.map(_.config) :+ SheetConfig(PerPage.Two, 10, 9, diagonal = true, backwards = false, answers = true) do
      val _ = assert(decodeConfig(encodeConfig(c)) == c)
    val _ = assert(encodeConfig(preset("hard")) == "pp1.s13.w10.diag.back")
    assert(encodeConfig(preset("easy")) == "pp4.s8.w6")
  }

  test("bad tokens keep the first preset's values and are clamped to the limits") {
    val easy = preset("easy")
    val _ = assert(decodeConfig("") == easy)
    val _ = assert(decodeConfig("pp3.bogus") == easy)
    val _ = assert(decodeConfig("s99").size == 12)
    val _ = assert(decodeConfig("pp1.s99").size == 15)
    val _ = assert(decodeConfig("s2").size == MinSize)
    val _ = assert(decodeConfig("s10.w99").words == 10)
    val _ = assert(decodeConfig("s99999999999") == easy)
    // The page count is not part of the recipe.
    assert(decodeConfig("pp4.s8.w6.p3") == easy)
  }

  test("a smaller per-page limit clamps the size and the words") {
    val big = SheetConfig(PerPage.One, 15, 15, diagonal = false, backwards = false, answers = false)
    val _ = assert(big.withPerPage(PerPage.Four) == big.copy(perPage = PerPage.Four, size = 12, words = 12))
    val _ = assert(big.withSize(7).words == 7)
    assert(big.withWords(1).words == MinWords)
  }

  test("adding pages keeps the earlier pages; each page has perPage puzzles") {
    val c = preset("medium")
    val one = sheetPages(c, 1, 42L, Lang.En)
    val three = sheetPages(c, 3, 42L, Lang.En)
    val _ = assert(three.head == one.head && three.size == 3)
    assert(three.forall { case SheetPage.Puzzles(ps) => ps.size == 4; case _ => false })
  }

  test("answers: extra pages at the end, labelled page·puzzle, matching the puzzles") {
    val c = preset("easy").copy(answers = true)
    val ps = sheetPages(c, 10, 7L, Lang.En)
    val _ = assert(ps.size == 12) // 40 puzzles, 20 per answer page
    val puzzles = ps.take(10).zipWithIndex.flatMap {
      case (SheetPage.Puzzles(xs), k) => xs.zipWithIndex.map((p, j) => AnswerEntry(if xs.size == 1 then s"${k + 1}" else s"${k + 1}·${j + 1}", p))
      case _                          => Nil
    }
    val answers = ps.drop(10).flatMap { case SheetPage.Answers(es) => es; case _ => Nil }
    val _ = assert(answers == puzzles)
    assert(sheetPages(c.copy(answers = false), 10, 7L, Lang.En).size == 10)
  }


  test("summary: preset name, else size and words") {
    val en = tandu.i18n.Strings.en
    val _ = assert(tokenSummary(presetToken("hard"))(en) == "Hard")
    assert(tokenSummary("pp2.s10.w9")(en) == "10×10 · Words 9")
  }
