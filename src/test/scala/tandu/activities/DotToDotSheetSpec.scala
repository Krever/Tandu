package tandu.activities

import org.scalatest.funsuite.AnyFunSuite
import tandu.i18n.{Lang, Strings}

import scala.util.Random

class DotToDotSheetSpec extends AnyFunSuite:
  import DotToDotSheet.*

  private def preset(id: String) = sheetPresets.find(_.presetId == id).get.config
  private val easy = preset("easy")
  private val hard = preset("hard")

  test("presets and their tokens") {
    val _ = assert(easy == SheetConfig(Level.D15, Labels.N1, PerPage.X1, hint = true))
    val _ = assert(preset("medium") == SheetConfig(Level.D30, Labels.N1, PerPage.X2, hint = true))
    val _ = assert(hard == SheetConfig(Level.D45, Labels.N1, PerPage.X2, hint = false))
    val _ = assert(encodeConfig(easy) == "d15.n1.x1.hint")
    val _ = assert(encodeConfig(preset("medium")) == "d30.n1.x2.hint")
    assert(encodeConfig(hard) == "d45.n1.x2")
  }

  test("codec: every recipe round trips") {
    for l <- Level.values; k <- Labels.values; p <- PerPage.values; h <- List(true, false) do
      val c = SheetConfig(l, k, p, h)
      assert(decodeConfig(encodeConfig(c)) == c, c)
  }

  test("codec: tolerant of order, bad and missing parts") {
    val _ = assert(decodeConfig("") == easy)
    val _ = assert(decodeConfig("x4.abc") == SheetConfig(Level.D15, Labels.Abc, PerPage.X4, hint = false))
    val _ = assert(decodeConfig("zz.d99.by5") == SheetConfig(Level.D15, Labels.By5, PerPage.X1, hint = false))
    val _ = assert(decodeConfig("hint.x2.by10.d45") == SheetConfig(Level.D45, Labels.By10, PerPage.X2, hint = true))
    assert(decodeConfig("d45.n1.x2.p3") == hard)
  }

  test("old workbook rows get the Hard recipe") {
    assert(legacyConfig == hard)
  }

  test("label sequences") {
    val _ = assert(labelTexts(Labels.N1, Lang.En, 3) == Vector("1", "2", "3"))
    val _ = assert(labelTexts(Labels.By2, Lang.En, 3) == Vector("2", "4", "6"))
    val _ = assert(labelTexts(Labels.By5, Lang.En, 3) == Vector("5", "10", "15"))
    val _ = assert(labelTexts(Labels.By10, Lang.En, 45).last == "450")
    val _ = assert(labelTexts(Labels.Abc, Lang.Pl, 32).last == "Ż")
    val _ = assert(labelTexts(Labels.Abc, Lang.De, 29).last == "Ü")
    val es = labelTexts(Labels.Abc, Lang.Es, 27)
    val _ = assert(es(es.indexOf("N") + 1) == "Ñ")
    assert(labelTexts(Labels.Abc, Lang.En, 26).mkString == ('A' to 'Z').mkString)
  }

  test("letters limit the dots to the alphabet") {
    def rc(l: Level, k: Labels, lang: Lang) = recipe(SheetConfig(l, k, PerPage.X2, hint = false), lang)
    val _ = assert(rc(Level.D45, Labels.Abc, Lang.En).maxDots == 26)
    val _ = assert(rc(Level.D45, Labels.Abc, Lang.Pl).maxDots == 32)
    val _ = assert(rc(Level.D30, Labels.Abc, Lang.De).maxDots == 29)
    val _ = assert(rc(Level.D15, Labels.Abc, Lang.Pl).maxDots == 15)
    val _ = assert(rc(Level.D45, Labels.N1, Lang.En).maxDots == 45)
    assert(rc(Level.D15, Labels.By10, Lang.En) == DotGeometry.DotRecipe(Level.D15.fewest, 15, Level.D15.iou))
  }

  // ---------- deck ----------

  private val pool = (1 to 30).map(i => s"p$i").toVector
  private def passEven(a: String): Option[String] = Option.when(a.drop(1).toInt % 2 == 0)(a)

  test("deal: no repeat within a page, and failing pictures never come") {
    val pages = deal(pool, 4, 10, new Random(7), passEven, () => "star")
    val _ = assert(pages.size == 10 && pages.forall(_.size == 4))
    val _ = assert(pages.forall(p => p.distinct.size == p.size))
    assert(pages.flatten.forall(a => passEven(a).isDefined))
  }

  test("deal: no picture twice before all passing pictures came once") {
    val flat = deal(pool, 4, 10, new Random(3), passEven, () => "star").flatten
    assert(flat.take(15).distinct.size == 15)
  }

  test("deal: page k does not change when pages are added after it") {
    val three = deal(pool, 2, 3, new Random(11), passEven, () => "star")
    val five = deal(pool, 2, 5, new Random(11), passEven, () => "star")
    assert(five.take(3) == three)
  }

  test("deal: with no passing picture, the fallback fills every place") {
    assert(deal(pool, 4, 2, new Random(1), _ => None, () => "star") == Vector.fill(2)(Vector.fill(4)("star")))
  }

  test("deal: two passing pictures and four per page ends, with fallbacks") {
    val two = deal(pool, 4, 3, new Random(5), a => Option.when(a == "p1" || a == "p2")(a), () => "star")
    val _ = assert(two.forall(p => p.count(_ == "star") == 2))
    assert(two.forall(p => p.toSet.contains("p1") && p.toSet.contains("p2")))
  }

  // ---------- summary ----------

  test("row summary: the preset name, else level and labels") {
    val en = Strings.en
    val _ = assert(tokenSummary("d45.n1.x2")(en) == "Hard")
    assert(tokenSummary("d30.by2.x4")(en) == "Up to 30 · 2, 4, 6")
  }

  test("the sheet title names the first label") {
    def title(k: Labels, str: Strings) = sheetSpec.title(SheetConfig(Level.D30, k, PerPage.X2, hint = false))(str)
    val _ = assert(title(Labels.By5, Strings.pl).contains("od 5 "), title(Labels.By5, Strings.pl))
    val _ = assert(title(Labels.By10, Strings.de).contains("von 10 "))
    val _ = assert(title(Labels.By2, Strings.fr).contains("du 2 "))
    val _ = assert(title(Labels.N1, Strings.es).contains("del 1 "))
    val _ = assert(title(Labels.Abc, Strings.pl).contains("od A "))
    assert(!title(Labels.By10, Strings.en).contains("{}"))
  }

