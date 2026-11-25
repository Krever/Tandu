package tandu.activities

import org.scalatest.funsuite.AnyFunSuite
import tandu.i18n.Lang

class MathSheetSpec extends AnyFunSuite:
  import MathSheet.*
  import PageType.*

  private def preset(id: String) = sheetPresets.find(_.presetId == id).get.config

  test("presets") {
    val _ = assert(preset("easy") == SheetConfig(Set(Path, Practice), 10, crossing = false, pictures = true, answers = false))
    val _ = assert(preset("medium") == SheetConfig(Set(Word, Pyramids, Path, Scales), 20, crossing = false, pictures = false, answers = false))
    assert(preset("hard") == SheetConfig(Set(Word, Pyramids, Path, Scales), 100, crossing = true, pictures = false, answers = false))
  }

  test("codec: preset tokens and round trips") {
    val _ = assert(encodeConfig(preset("easy")) == "practice-path.n10.pics")
    val _ = assert(encodeConfig(preset("medium")) == "word-pyramids-path-scales.n20")
    val _ = assert(encodeConfig(preset("hard")) == "word-pyramids-path-scales.n100.cross")
    val other = SheetConfig(Set(Practice, Scales), 20, crossing = true, pictures = false, answers = true)
    for c <- sheetPresets.map(_.config) :+ other do
      val _ = assert(decodeConfig(encodeConfig(c)) == c, c)
  }

  test("codec: a token with a page type that no longer exists gives the first preset's types") {
    assert(decodeConfig("colour-scales.n20").types == preset("easy").types)
  }

  test("codec: bad tokens give a valid recipe") {
    val easy = preset("easy")
    val _ = assert(decodeConfig("") == easy)
    val _ = assert(decodeConfig("n15").range == 20)
    val _ = assert(decodeConfig("n5").range == 10)
    val _ = assert(decodeConfig("n999999999999").range == easy.range)
    val _ = assert(decodeConfig("n500").range == 100)
    val _ = assert(!decodeConfig("word.n100.pics").pictures)
    val _ = assert(!decodeConfig("word.n10.cross").crossing)
    val _ = assert(decodeConfig("-.n20").types == easy.types)
    val _ = assert(decodeConfig("bogus.n20") == easy.copy(range = 20, pictures = false))
    assert(decodeConfig("scales.n20.ans.p3") == SheetConfig(Set(Scales), 20, false, false, answers = true))
  }

  test("withType keeps one type; withRange clamps the switches") {
    val one = preset("easy").copy(types = Set(Path))
    val _ = assert(one.withType(Path).types == Set(Path))
    val _ = assert(one.withType(Word).types == Set(Path, Word))
    val _ = assert(!preset("easy").withRange(20).pictures)
    assert(!preset("hard").withRange(10).crossing)
  }

  private def puzzlePages(c: SheetConfig, n: Int, seed: Long, lang: Lang = Lang.En): Vector[MathPage] =
    sheetPages(c, n, seed, lang).take(n).map {
      case SheetPage.Puzzles(Vector(p)) => p
      case other                        => fail(s"not one puzzle: $other")
    }.toVector

  test("pages: types in rounds, one type per page") {
    val medium = preset("medium")
    for seed <- 1L to 20L do
      val _ = assert(puzzlePages(medium, 4, seed).map(_.pageType).toSet == medium.types, seed)
      assert(puzzlePages(medium, 8, seed).map(_.pageType).groupBy(identity).values.forall(_.size == 2), seed)
  }

  test("pages: adding pages keeps the earlier pages") {
    val hard = preset("hard")
    assert(puzzlePages(hard, 3, 11) == puzzlePages(hard, 5, 11).take(3))
  }

  test("answers: 4 per page, labelled with the page number, matching the pages") {
    val c = preset("medium").copy(answers = true)
    val pages = sheetPages(c, 5, 3, Lang.En)
    val _ = assert(pages.size == 7)
    val entries = pages.drop(5).flatMap {
      case SheetPage.Answers(es) => es
      case p                     => fail(p.toString)
    }
    val _ = assert(pages.drop(5).map { case SheetPage.Answers(es) => es.size; case _ => 0 } == Vector(4, 1))
    val _ = assert(entries.map(_.label) == Vector("1", "2", "3", "4", "5"))
    assert(entries.map(_.puzzle) == puzzlePages(c, 5, 3))
  }

  test("every page type builds at every range, in every language") {
    for lang <- Lang.values; t <- PageType.values; range <- MathSums.Ranges; crossing <- List(false, true) do
      val c = SheetConfig(Set(t), range, crossing, pictures = true, answers = false).clamped
      val page = puzzlePages(c, 1, 9, lang).head
      assert(page.pageType == t, s"$lang $t $range")
  }

  test("summary: preset name, else the range and the page types") {
    val en = tandu.i18n.Strings.en
    val _ = assert(tokenSummary(presetToken("medium"))(en) == "Medium")
    assert(tokenSummary("word-path.n20.cross")(en) == "Up to 20 · Secret word, Math maze")
  }
