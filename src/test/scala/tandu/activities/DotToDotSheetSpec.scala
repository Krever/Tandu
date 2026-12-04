package tandu.activities

import org.scalatest.funsuite.AnyFunSuite
import tandu.i18n.Strings

import scala.util.Random

class DotToDotSheetSpec extends AnyFunSuite:
  import DotToDotSheet.*

  private def preset(id: String) = sheetPresets.find(_.presetId == id).get.config
  private val easy = preset("easy")
  private val hard = preset("hard")

  test("presets and their tokens") {
    val _ = assert(easy == SheetConfig(Level.D15, PerPage.X1))
    val _ = assert(preset("medium") == SheetConfig(Level.D30, PerPage.X2))
    val _ = assert(hard == SheetConfig(Level.D45, PerPage.Scene))
    val _ = assert(encodeConfig(easy) == "d15.x1")
    val _ = assert(encodeConfig(preset("medium")) == "d30.x2")
    assert(encodeConfig(hard) == "d45.scene")
  }

  test("codec: every recipe round trips; every level works with every layout") {
    val _ = assert(Level.values.toSet == Set(Level.D15, Level.D30, Level.D45))
    val _ = assert(PerPage.values.toList == List(PerPage.X1, PerPage.X2, PerPage.X4, PerPage.Scene))
    for l <- Level.values; p <- PerPage.values do
      val c = SheetConfig(l, p)
      assert(decodeConfig(encodeConfig(c)) == c, c)
  }

  test("codec: tolerant of order, bad and missing parts") {
    val _ = assert(decodeConfig("") == easy)
    val _ = assert(decodeConfig("x4.d30") == SheetConfig(Level.D30, PerPage.X4))
    val _ = assert(decodeConfig("zz.d99") == easy)
    val _ = assert(decodeConfig("d15.scene") == SheetConfig(Level.D15, PerPage.Scene))
    val _ = assert(decodeConfig("scene.d30") == SheetConfig(Level.D30, PerPage.Scene))
    assert(decodeConfig("d45.x2.p3") == SheetConfig(Level.D45, PerPage.X2))
  }

  test("codec: old label and hint tokens decode to numbers without a hint") {
    val _ = assert(decodeConfig("d15.n1.x1.hint") == easy)
    val _ = assert(decodeConfig("d30.abc.x2.hint") == SheetConfig(Level.D30, PerPage.X2))
    val _ = assert(decodeConfig("d45.by10.x4") == SheetConfig(Level.D45, PerPage.X4))
    val _ = assert(decodeConfig("by2.by5") == easy)
    assert(decodeConfig("d45.n1.x2") == legacyConfig)
  }

  test("old workbook rows keep up to 45, two per page (not the Hard preset)") {
    val _ = assert(encodeConfig(legacyConfig) == "d45.x2")
    assert(legacyConfig != hard)
  }

  test("labels are the numbers from 1") {
    val _ = assert(numbers(3) == Vector("1", "2", "3"))
    assert(recipe(SheetConfig(Level.D45, PerPage.X2)).maxDots == 45)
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

  test("row summary: the preset name, else the level") {
    val en = Strings.en
    val _ = assert(tokenSummary("scene.x1")(en) == "Hard")
    val _ = assert(tokenSummary("d45.x2")(en) == "Up to 45")
    assert(tokenSummary("d30.x4")(en) == "Up to 30")
  }

  test("old scene tokens (Scene was a dot level) give Hard dots on the Scene layout") {
    for t <- Seq("scene", "scene.x1", "scene.x2", "scene.x4", "scene.x2.n1.hint") do
      val _ = assert(decodeConfig(t) == hard, t)
    assert(tokenSummary("scene.x4")(Strings.en) == "Hard")
  }

  test("row summary of a scene with other dots: the level and Scene") {
    assert(tokenSummary("d15.scene")(Strings.en) == "Up to 15 · Scene")
  }

  test("the sheet title says from 1; a scene page names its theme") {
    val c = SheetConfig(Level.D30, PerPage.X2)
    val _ = assert(sheetSpec.title(c)(Strings.pl).contains("od 1 "))
    val _ = assert(!sheetSpec.title(c)(Strings.en).contains("{}"))
    val sea = DotThemes.themes.find(_.id == "sea").get
    val page = DotPage(Vector.empty, Some(DotToDot.Scene(sea, Vector.empty)))
    val _ = assert(sheetSpec.pageTitleOf(SheetConfig(Level.D30, PerPage.Scene), page)(Strings.en) == "Dot to Dot — Under the sea")
    assert(sheetSpec.pageTitleOf(c, DotPage(Vector.empty, None))(Strings.en) == sheetSpec.title(c)(Strings.en))
  }
