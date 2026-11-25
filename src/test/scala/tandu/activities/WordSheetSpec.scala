package tandu.activities

import org.scalatest.funsuite.AnyFunSuite
import tandu.i18n.Lang

import scala.util.Random

class WordSheetSpec extends AnyFunSuite:
  import WordSheet.*
  import PageType.*
  import WordPuzzles.WordLength

  private def preset(id: String) = sheetPresets.find(_.presetId == id).get.config

  test("presets") {
    val _ = assert(preset("easy") == SheetConfig(Set(Spell, Read, Match, Secret), WordLength.Short, caps = true, mix = false, answers = false))
    val _ = assert(preset("medium") == SheetConfig(Set(Spell, Missing, Match, Secret, Cross), WordLength.Medium, caps = false, mix = true, answers = false))
    assert(preset("hard") == SheetConfig(Set(Spell, Missing, Secret, Cross), WordLength.Long, caps = false, mix = false, answers = false))
  }

  test("codec: preset tokens and round trips") {
    val _ = assert(encodeConfig(preset("easy")) == "spell-read-match-secret.short.caps")
    val _ = assert(encodeConfig(preset("medium")) == "spell-missing-match-secret-cross.medium.mix")
    val _ = assert(encodeConfig(preset("hard")) == "spell-missing-secret-cross.long")
    val other = SheetConfig(Set(Read, Cross), WordLength.Long, caps = true, mix = true, answers = true)
    for c <- sheetPresets.map(_.config) :+ other do
      val _ = assert(decodeConfig(encodeConfig(c)) == c, c)
  }

  test("codec: bad tokens give a valid recipe") {
    val easy = preset("easy")
    val _ = assert(decodeConfig("") == easy)
    val _ = assert(decodeConfig("bogus.long") == easy.copy(length = WordLength.Long, caps = false))
    val _ = assert(!decodeConfig("read.mix").mix)
    val _ = assert(decodeConfig("-.short").types == easy.types)
    assert(decodeConfig("cross.medium.ans.p3") == SheetConfig(Set(Cross), WordLength.Medium, false, false, answers = true))
  }

  test("withType keeps one type; one type turns mix off") {
    val one = preset("medium").copy(types = Set(Spell, Read))
    val _ = assert(one.withType(Spell).types == Set(Read))
    val _ = assert(!one.withType(Spell).mix)
    assert(one.withType(Spell).withType(Read).types == Set(Read))
  }

  private def chosen(ts: PageType*) = preset("medium").copy(types = ts.toSet, mix = true)

  test("layout: not mixed, one type per page, types in rounds") {
    val c = preset("hard")
    for seed <- 1 to 20 do
      val l = layout(c, 8, new Random(seed))
      val _ = assert(l.forall(p => p.size == 1 && p.head._2 == 3), seed)
      assert(l.take(4).map(_.head._1).toSet == c.types, seed)
  }

  test("layout: mixed pages have 3 thirds; the crossword takes 2; every type comes up; two types fill the page") {
    for ts <- List(Seq(Spell, Read), Seq(Cross, Match), Seq(Spell, Missing, Read, Match, Secret, Cross), Seq(Cross, Secret, Read)); seed <- 1 to 30 do
      val l = layout(chosen(ts*), 10, new Random(seed))
      val clue = s"$ts $seed $l"
      val _ = assert(l.size == 10, clue)
      val _ = assert(l.forall(_.map(_._2).sum == 3), clue)
      val _ = assert(l.forall(p => p.map(_._1).distinct.size == p.size), clue)
      val _ = assert(l.flatten.filter(_._1 == Cross).forall(_._2 == 2), clue)
      assert(l.take(ts.size).flatten.map(_._1).toSet == ts.toSet, clue)
  }

  private def puzzlePages(c: SheetConfig, n: Int, seed: Long, lang: Lang = Lang.En): Vector[WordPage] =
    sheetPages(c, n, seed, lang).take(n).map {
      case SheetPage.Puzzles(Vector(p)) => p
      case other                        => fail(s"not one page: $other")
    }.toVector

  /** The items of a part: puzzles, or words of a crossword or match. */
  private def items(p: Part): Int = p match
    case Part.SpellP(xs)   => xs.size
    case Part.MissingP(xs) => xs.size
    case Part.ReadP(xs)    => xs.size
    case Part.MatchP(m)    => m.words.size
    case Part.SecretP(xs)  => xs.size
    case Part.CrossP(c)    => c.words.size

  test("pages: full pages have the full counts") {
    for t <- PageType.values; seed <- 1L to 10L do
      val page = puzzlePages(preset("hard").copy(types = Set(t)), 1, seed).head
      val n = items(page.parts.head)
      val _ = assert(page.parts.size == 1 && page.parts.head.pageType == t, s"$t $seed")
      if t == Cross then assert(n >= 6 && n <= 8, s"$t $seed $n")
      else assert(n == Map(Spell -> 10, Missing -> 12, Read -> 11, Match -> 7, Secret -> 5)(t), s"$t $seed $n")
  }

  test("pages: mixed parts have a third or two thirds of the items") {
    val third = Map(Spell -> 4, Missing -> 4, Read -> 4, Match -> 3, Secret -> 2)
    for seed <- 1L to 10L; page <- puzzlePages(chosen(Spell, Missing, Read, Match, Secret, Cross), 6, seed) do
      for part <- page.parts do
        val n = items(part)
        part.pageType match
          case Cross => assert(n >= 4 && n <= 5, s"$seed $n")
          case t     => assert(n == third(t) || n == third(t) * 2, s"$t $seed $n")
  }

  test("pages: adding pages keeps the earlier pages") {
    val m = preset("medium")
    assert(puzzlePages(m, 3, 11) == puzzlePages(m, 5, 11).take(3))
  }

  test("answers: 4 per page, labelled with the page number, matching the pages") {
    val c = preset("easy").copy(answers = true)
    val pages = sheetPages(c, 5, 3, Lang.Pl)
    val _ = assert(pages.size == 7)
    val entries = pages.drop(5).flatMap {
      case SheetPage.Answers(es) => es
      case p                     => fail(p.toString)
    }
    val _ = assert(entries.map(_.label) == Vector("1", "2", "3", "4", "5"))
    assert(entries.map(_.puzzle) == puzzlePages(c, 5, 3, Lang.Pl))
  }

  test("every type builds in every language and word length") {
    for lang <- Lang.values; t <- PageType.values; len <- WordLength.values do
      val page = puzzlePages(SheetConfig(Set(t), len, caps = false, mix = false, answers = false), 1, 9, lang).head
      assert(page.parts.head.pageType == t, s"$lang $t $len")
  }
