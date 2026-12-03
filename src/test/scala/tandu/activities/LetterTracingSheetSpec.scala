package tandu.activities

import org.scalatest.funsuite.AnyFunSuite
import tandu.i18n.Lang

import scala.util.chaining.*

class LetterTracingSheetSpec extends AnyFunSuite:
  import LetterTracingSheet.*

  private def preset(id: String) = sheetPresets.find(_.presetId == id).get.config

  test("ranges follow the language alphabet; open and backwards ranges") {
    val _ = assert(units("a-e", false, Lang.Pl) == "aąbcćde".map(_.toString).toVector)
    val _ = assert(units("A-", false, Lang.Pl).takeRight(2) == Vector("Ź", "Ż"))
    val _ = assert(units("A-", false, Lang.Pl).size == 32)
    val _ = assert(units("-c", false, Lang.En) == Vector("a", "b", "c"))
    val _ = assert(units("e-a", false, Lang.En) == Vector("e", "d", "c", "b", "a"))
    val _ = assert(units("0-9", false, Lang.De) == ('0' to '9').map(_.toString).toVector)
    assert(units("a-Z, x-ż", false, Lang.En).isEmpty)
  }

  test("A- and a- give the full alphabet of each language") {
    val az = ('A' to 'Z').mkString
    val alphabets = Map(
      Lang.En -> az, Lang.Fr -> az,
      Lang.Es -> az.patch(az.indexOf('N') + 1, "Ñ", 0),
      Lang.De -> (az + "ÄÖÜ"),
      Lang.Pl -> "AĄBCĆDEĘFGHIJKLŁMNŃOÓPRSŚTUWYZŹŻ")
    for (lang, upper) <- alphabets do
      val _ = assert(units("A-", false, lang).mkString == upper, lang)
      val lower = upper.toLowerCase + (if lang == Lang.De then "ß" else "")
      val _ = assert(units("a-", false, lang).mkString == lower, lang)
      assert(units("a-", false, lang).size <= 32, lang) // the Medium preset holds it on one page
  }

  test("single characters, words, spaces and empty items") {
    val _ = assert(units(" m , Ola,,mama ", false, Lang.En) == Vector("m", "Ola", "mama"))
    val _ = assert(units("Konstantynopolitańczyk", false, Lang.Pl) == Vector("Konstantynop"))
    val _ = assert(units("Anna-Maria", false, Lang.En) == Vector("Anna-Maria"))
    assert(units("", false, Lang.En).isEmpty)
  }

  test("pairs: letters with the other case become pairs; digits, ß and words stay") {
    val _ = assert(units("A-C", true, Lang.En) == Vector("Aa", "Bb", "Cc"))
    assert(units("a, 7, ß, Ola", true, Lang.De) == Vector("Aa", "7", "ß", "Ola"))
  }

  test("presets and their tokens") {
    val _ = assert(encodeConfig(preset("easy")) == "t~A-.trace.big")
    val _ = assert(encodeConfig(preset("medium")) == "t~a-.fade.small.cols2")
    assert(encodeConfig(preset("hard")) == "words.write.small")
  }

  test("codec: round trips with dots, percent, spaces, commas and Polish letters") {
    for items <- List("A-, m-p, Ola", "a.b", "100%", "Zoë / Łukasz", "ą-ż", "") do
      val c = preset("easy").copy(items = items, pairs = true, words = true, cols2 = true, random = true)
      val _ = assert(decodeConfig(encodeConfig(c)) == c, items)
    val _ = assert(encodeConfig(preset("easy").copy(items = "a.b, Zoë")) == "t~a%2Eb,%20Zoë.trace.big")
    assert(encodeConfig(preset("easy").copy(items = "ą-ż")) == "t~ą-ż.trace.big")
  }

  test("codec: bad tokens give a valid recipe; field cut to 200") {
    val easy = preset("easy")
    val _ = assert(decodeConfig("") == easy)
    val _ = assert(decodeConfig("bogus.write") == easy.copy(items = "", guide = Guide.Write))
    val _ = assert(decodeConfig("t~%ZZ.big").items == "%ZZ") // a bad escape keeps the raw text
    assert(decodeConfig("t~" + "a" * 300).items.length == MaxItems)
  }

  test("legacy tokens") {
    assert(legacyTokens == Map(
      "letter-tracing-upper" -> "t~A-.fade.small", "letter-tracing-lower" -> "t~a-.fade.small",
      "letter-tracing-numbers" -> "t~0-9.fade.small", "letter-tracing-random" -> "t~A-,a-,0-9.fade.small.random"))
  }

  test("slot patterns per guide") {
    import Slot.*
    val _ = assert(slotsFor(Guide.Trace, 7) == Vector(Model) ++ Vector.fill(6)(Grey))
    // The approved sketch: model, grey copies, one faint, then space to write.
    val _ = assert(slotsFor(Guide.Fade, 7) == Vector(Model, Grey, Grey, Grey, Faint, Empty, Empty))
    val _ = assert(slotsFor(Guide.Fade, 8) == Vector(Model, Grey, Grey, Grey, Grey, Faint, Empty, Empty))
    val _ = assert(slotsFor(Guide.Write, 7) == Vector(Model, Grey) ++ Vector.fill(5)(Empty))
    val _ = assert(slotsFor(Guide.Fade, 3) == Vector(Model, Grey, Faint))
    val _ = assert(slotsFor(Guide.Fade, 2) == Vector(Model, Grey))
    assert(slotsFor(Guide.Write, 2) == Vector(Model, Grey))
  }

  test("rows per page by size and columns; pages are full") {
    for size <- Size.values; cols2 <- List(false, true) do
      val c = preset("easy").copy(size = size, cols2 = cols2)
      val page = sheetPages(c, 1, 1, Lang.En).head
      val _ = assert(page.columns.size == (if cols2 then 2 else 1), s"$size $cols2")
      assert(page.columns.forall(_.size == size.rows), s"$size $cols2")
  }

  test("units walk across pages and wrap; page 1 starts at the first unit") {
    val c = preset("easy").copy(items = "m-p", size = Size.Big)
    val rows = sheetPages(c, 2, 1, Lang.En).flatMap(_.columns.flatten).map(_.unit.get)
    assert(rows == Vector("m", "n", "o", "p").pipe(u => Iterator.continually(u).flatten.take(16).toVector))
  }

  test("medium preset: the whole Polish small alphabet on one page, in order") {
    val rows = sheetPages(preset("medium"), 1, 1, Lang.Pl).head.columns.flatten.map(_.unit.get)
    assert(rows == units("a-", false, Lang.Pl))
  }

  test("random deals every unit once before repeats") {
    for seed <- 1L to 20L do
      val c = preset("easy").copy(items = "a-", random = true, size = Size.Small)
      val rows = sheetPages(c, 2, seed, Lang.En).flatMap(_.columns.flatten).map(_.unit.get)
      assert(rows.take(26).sorted == units("a-", false, Lang.En).sorted, seed)
  }

  test("picture words: in the length range, with a picture; the field is ignored") {
    for size <- Size.values; seed <- 1L to 10L do
      val c = preset("hard").copy(size = size)
      val rows = sheetPages(c, 1, seed, Lang.De).head.columns.flatten
      val (lo, hi) = wordRange(size)
      assert(rows.forall(r => r.picture.nonEmpty && r.unit.exists(u => u.length >= lo && u.length <= hi)), s"$size $seed")
    val both = sheetPages(preset("easy").copy(words = true), 1, 3, Lang.En).head.columns.flatten
    assert(both.forall(_.picture.nonEmpty))
  }

  test("empty field without picture words gives empty ruled rows") {
    val page = sheetPages(preset("easy").copy(items = ""), 1, 1, Lang.En).head
    assert(page.columns.flatten.forall(r => r.unit.isEmpty && r.picture.isEmpty) && page.columns.flatten.size == Size.Big.rows)
  }

  test("every row holds at least two slots; long words shrink instead") {
    for size <- Size.values; cols2 <- List(false, true) do
      val c = preset("easy").copy(items = "Konstantynop, W, Ola", size = size, cols2 = cols2)
      for r <- sheetPages(c, 1, 1, Lang.Pl).head.columns.flatten do
        val _ = assert(r.slots.size >= 2 && r.slots.head == Slot.Model, s"$size $cols2 $r")
        assert(r.scale > 0 && r.scale <= 1, s"$size $cols2 $r")
  }

  test("all rows of a page share one scale, so the letter size does not jump") {
    for size <- Size.values; cols2 <- List(false, true) do
      val c = preset("easy").copy(items = "Konstantynop, W, Ola, mama", size = size, cols2 = cols2)
      val scales = sheetPages(c, 1, 1, Lang.Pl).head.columns.flatten.map(_.scale).distinct
      val _ = assert(scales.size == 1, s"$size $cols2 $scales")
    for seed <- 1L to 10L do
      val scales = sheetPages(preset("hard").copy(size = Size.Big, cols2 = true), 1, seed, Lang.En).head.columns.flatten.map(_.scale)
      assert(scales.distinct.size == 1, s"$seed $scales")
  }

  test("pages depend on the language; adding pages keeps earlier pages") {
    val c = preset("easy")
    val _ = assert(sheetPages(c, 1, 1, Lang.Pl).head != sheetPages(c, 1, 1, Lang.En).head)
    val m = preset("hard").copy(items = "a-", random = true)
    assert(sheetPages(m, 3, 11, Lang.Fr).take(3) == sheetPages(m, 5, 11, Lang.Fr).take(3))
  }
