package tandu.activities

import org.scalatest.funsuite.AnyFunSuite
import tandu.i18n.Lang

import scala.scalajs.js

class WordBuilderBankSpec extends AnyFunSuite:
  import WordBuilderBank.*

  private def inRange(lang: Lang, lo: Int, hi: Int): Int = entriesFor(lang).count(e => e.length >= lo && e.length <= hi)

  test("every language has ≥ 90 words, ≥ 14 in each answer range and ≥ 20 in each crossword range") {
    for lang <- Lang.values do
      val _ = assert(entriesFor(lang).size >= 90, lang)
      for (lo, hi) <- List((3, 4), (4, 6), (5, 9)) do
        val _ = assert(inRange(lang, lo, hi) >= 14, s"$lang $lo-$hi")
      for (lo, hi) <- List((3, 5), (4, 6), (5, 7)) do
        assert(inRange(lang, lo, hi) >= 20, s"$lang crossword $lo-$hi")
  }

  test("words and emoji are unique per language") {
    for lang <- Lang.values do
      val es = entriesFor(lang)
      val _ = assert(es.map(_.word.toLowerCase).distinct.size == es.size, s"$lang words: ${es.map(_.word).diff(es.map(_.word).distinct)}")
      assert(es.map(_.emoji).distinct.size == es.size, s"$lang emoji: ${es.map(_.emoji).diff(es.map(_.emoji).distinct)}")
  }

  test("words are letters only; upper case keeps the length") {
    for lang <- Lang.values; e <- entriesFor(lang) do
      val _ = assert(e.word.forall(_.isLetter), s"$lang ${e.word}")
      assert(e.word.toUpperCase.length == e.word.length, s"$lang ${e.word}")
  }

  test("German nouns start with a capital; other languages are lower case") {
    for lang <- Lang.values; e <- entriesFor(lang) do
      if lang == Lang.De then assert(e.word.head.isUpper && e.word.tail == e.word.tail.toLowerCase, e.word)
      else assert(e.word == e.word.toLowerCase, s"$lang ${e.word}")
  }

  test("every emoji is in the picture font manifest") {
    val fs = js.Dynamic.global.process.getBuiltinModule("fs")
    val manifest = fs.readFileSync("fonts/pictures.txt", "utf8").asInstanceOf[String]
      .split('\n').filterNot(_.startsWith("#")).map(_.replace("️", "").trim).toSet
    for lang <- Lang.values; e <- entriesFor(lang) do
      assert(manifest(e.emoji.replace("️", "")), s"$lang ${e.word} ${e.emoji}")
  }

  test("pictures name what they show; no two pictures of one thing") {
    // A light bulb is not a lamp; 🍴 shows a fork and a knife.
    val wrong = Map(
      Lang.En -> Set("lamp", "fork", "hen", "cup", "gift"), Lang.Pl -> Set("lampa", "widelec", "ciasto", "morze", "woda"),
      Lang.Es -> Set("tenedor"), Lang.Fr -> Set("lampe"), Lang.De -> Set("Lampe", "Gabel", "Hemd"))
    // Pairs that make Read and circle ambiguous.
    for lang <- Lang.values do
      val pairs = List(("🐻", "🧸"), ("⏰", "⌚")) ++ (if lang == Lang.De then List(("✏️", "🖍️")) else Nil)
      val es = entriesFor(lang)
      val _ = assert(es.map(_.word).toSet.intersect(wrong(lang)).isEmpty, s"$lang ${es.map(_.word).toSet.intersect(wrong(lang))}")
      assert(pairs.forall((a, b) => !(es.exists(_.emoji == a) && es.exists(_.emoji == b))), lang)
  }

