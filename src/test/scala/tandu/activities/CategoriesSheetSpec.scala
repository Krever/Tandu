package tandu.activities

import org.scalatest.funsuite.AnyFunSuite
import tandu.i18n.Lang
import tandu.ui.SheetBuilder

class CategoriesSheetSpec extends AnyFunSuite:
  import CategoriesSheet.*

  private val all: List[SheetConfig] =
    for m <- List(false, true); r <- MinRounds to MaxRounds yield SheetConfig(m, r)

  // ---------- codec ----------

  test("codec: every recipe round trips") {
    for c <- all do
      val _ = assert(decodeConfig(encodeConfig(c)) == c, c)
  }

  test("codec: tokens") {
    val _ = assert(defaultConfig == SheetConfig(mixed = false, rounds = 3))
    val _ = assert(encodeConfig(defaultConfig) == "basic.r3")
    assert(encodeConfig(SheetConfig(mixed = true, rounds = 4)) == "mixed.r4")
  }

  test("codec: tolerant of order, bad parts and rounds out of range") {
    val _ = assert(decodeConfig("") == defaultConfig)
    val _ = assert(decodeConfig("zzz") == defaultConfig)
    val _ = assert(decodeConfig("r5.mixed") == SheetConfig(mixed = true, rounds = 5))
    val _ = assert(decodeConfig("mixed") == SheetConfig(mixed = true, rounds = 3))
    val _ = assert(decodeConfig("r9").rounds == MaxRounds)
    val _ = assert(decodeConfig("r0").rounds == MinRounds)
    val _ = assert(decodeConfig("r-3").rounds == MinRounds)
    val _ = assert(decodeConfig("rX").rounds == 3)
    assert(decodeConfig("basic.r4.p3") == SheetConfig(mixed = false, rounds = 4))
  }

  // ---------- categories ----------

  test("Basic gives the core list of the language, for each seed") {
    for lang <- Lang.values do
      val _ = assert(categoriesOf(defaultConfig, 1L, lang) == CategoryBank.coreCategoriesFor(lang), lang)
      val _ = assert(categoriesOf(defaultConfig, 2L, lang) == CategoryBank.coreCategoriesFor(lang), lang)
  }

  test("Mixed gives 10 different categories of the language, the same for a seed") {
    val mixed = SheetConfig(mixed = true, rounds = 3)
    for lang <- Lang.values; seed <- 0L until 20L do
      val cats = categoriesOf(mixed, seed, lang)
      val _ = assert(cats.size == CategoryCount, (lang, seed))
      val _ = assert(cats.distinct.size == CategoryCount, (lang, seed))
      val _ = assert(cats.forall(CategoryBank.categoriesFor(lang).contains), (lang, seed))
      val _ = assert(categoriesOf(mixed, seed, lang) == cats, (lang, seed))
    // Other seeds give other sets.
    assert((0L until 20L).map(categoriesOf(mixed, _, Lang.En)).distinct.size > 1)
  }

  test("all pages of one print have the same categories") {
    for c <- all do
      val pages = sheetPages(c, 4, 7L, Lang.Pl)
      val _ = assert(pages.size == 4, c)
      val _ = assert(pages.map(_.categories).distinct.size == 1, c)
  }

  // ---------- sheet builder ----------

  test("the spec: no presets row, New only with Mixed") {
    val _ = assert(sheetSpec.presets.map(_.config) == List(defaultConfig))
    val _ = assert(!SheetBuilder.showsPresets(sheetSpec))
    val _ = assert(!sheetSpec.seeded(defaultConfig))
    val _ = assert(sheetSpec.seeded(SheetConfig(mixed = true, rounds = 2)))
    assert(sheetSpec.pagesOf(defaultConfig, 3, 1L, Lang.En).size == 3)
  }
