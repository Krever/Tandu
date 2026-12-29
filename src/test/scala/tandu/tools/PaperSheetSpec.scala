package tandu.tools

import org.scalatest.funsuite.AnyFunSuite
import tandu.Page
import tandu.i18n.{Lang, Strings}
import tandu.ui.SheetBuilder
import tandu.ui.SheetBuilder.PrintRoute

class PaperSheetSpec extends AnyFunSuite:
  import PaperSheet.*
  import PaperSheet.Kind.*
  import PaperSheet.Size.*

  private val all: List[SheetConfig] =
    for k <- Kind.values.toList; z <- Size.values.toList yield SheetConfig(k, z)

  // ---------- codec ----------

  test("codec: every recipe round trips, the size of blank paper too") {
    for c <- all do
      val _ = assert(decodeConfig(encodeConfig(c)) == c, c)
  }

  test("codec: tokens") {
    val _ = assert(defaultConfig == SheetConfig(Lined, Medium))
    val _ = assert(encodeConfig(defaultConfig) == "lined.m")
    val _ = assert(encodeConfig(SheetConfig(Squared, Small)) == "squared.s")
    val _ = assert(encodeConfig(SheetConfig(Handwriting, Large)) == "hand.l")
    assert(encodeConfig(SheetConfig(Blank, Medium)) == "blank.m")
  }

  test("codec: tolerant of order, bad and missing parts") {
    val _ = assert(decodeConfig("") == defaultConfig)
    val _ = assert(decodeConfig("zzz.q") == defaultConfig)
    val _ = assert(decodeConfig("blank") == SheetConfig(Blank, Medium))
    val _ = assert(decodeConfig("l") == SheetConfig(Lined, Large))
    val _ = assert(decodeConfig("s.hand") == SheetConfig(Handwriting, Small))
    assert(decodeConfig("squared.l.p3") == SheetConfig(Squared, Large))
  }

  // ---------- geometry ----------

  test("lined: the line spacing of each size; the medium page is the page of before") {
    val _ = assert(Size.values.toList.map(lineSpacing) == List(8.0, 10.0, 14.0))
    val _ = assert(linedYs(Medium) == (1 to 22).map(_ * 10.0).toVector)
    val _ = assert(linedYs(Small).size == 28 && linedYs(Small).last == 224.0)
    val _ = assert(linedYs(Large).size == 16 && linedYs(Large).last == 224.0)
    for z <- Size.values do
      val _ = assert(linedYs(z).last <= AreaHeightMm - 10, z)
  }

  test("squared: the square side of each size; the small page is the page of before") {
    val _ = assert(Size.values.toList.map(squareSide) == List(5.0, 7.0, 10.0))
    val _ = assert(grid(Small) == Grid(38, 47, 0.0))
    val _ = assert(grid(Medium) == Grid(27, 33, 0.5))
    val _ = assert(grid(Large) == Grid(19, 23, 0.0))
    for z <- Size.values do
      val g = grid(z)
      val _ = assert(2 * g.left + g.cols * squareSide(z) <= AreaWidthMm + 1e-9, z)
      val _ = assert(g.rows * squareSide(z) <= AreaHeightMm + 1e-9, z)
  }

  test("handwriting: rows with a gap for the letters below the line, all in the area") {
    val _ = assert(Size.values.toList.map(handRow) == List(HandRow(8, 5), HandRow(10, 6), HandRow(14, 8)))
    val _ = assert(Size.values.toList.map(handTops(_).size) == List(17, 14, 10))
    for z <- Size.values do
      val r = handRow(z)
      val tops = handTops(z)
      // The gap holds a letter that goes half the row height below the line.
      val _ = assert(r.gap > r.height / 2, z)
      val _ = assert(tops.head >= 1.5, z)
      val _ = assert(tops.last + r.pitch <= AreaHeightMm + 1e-9, z)
      // The rows are in the vertical centre.
      val _ = assert(math.abs(tops.head - (AreaHeightMm - (tops.last + r.pitch))) < 1e-9, z)
      val _ = assert(tops.zip(tops.tail).forall((a, b) => math.abs(b - a - r.pitch) < 1e-9), z)
  }

  // ---------- workbook ----------

  test("old workbook rows map to the sheets of before") {
    val _ = assert(decodeConfig(legacyTokens("paper-blank")).kind == Blank)
    val _ = assert(decodeConfig(legacyTokens("paper-lined")) == SheetConfig(Lined, Medium))
    val _ = assert(decodeConfig(legacyTokens("paper-squared")) == SheetConfig(Squared, Small))
    assert(legacyTokens.size == 3)
  }

  test("the row summary: kind and size, only the kind for blank paper") {
    val en = Strings.en
    val _ = assert(tokenSummary("lined.m")(en) == "Lined · Medium")
    val _ = assert(tokenSummary("hand.l")(en) == "Writing lines · Large")
    val _ = assert(tokenSummary("blank.s")(en) == "Blank")
    // Not the name of the Letter Tracing activity, in any language.
    for str <- List(Strings.en, Strings.pl, Strings.es, Strings.fr, Strings.de) do
      val _ = assert(str.workbook.paperHandwriting != str.letterTracing.name, str.workbook.paperHandwriting)
    succeed
  }

  // ---------- sheet builder ----------

  test("the spec: n pages, no presets row, no New button, no black-and-white switch") {
    val _ = assert(sheetSpec.pagesOf(defaultConfig, 3, 1L, Lang.En).size == 3)
    val _ = assert(sheetSpec.presets.map(_.config) == List(defaultConfig))
    val _ = assert(!SheetBuilder.showsPresets(sheetSpec))
    val _ = assert(all.forall(c => !sheetSpec.seeded(c)))
    assert(!sheetSpec.colour)
  }

  test("the panel of a sheet: /print/<id>/<segment>, for an activity and for Paper") {
    val _ = assert(PrintRoute.Tool("paper").pageOf("hand.l") == Page.PrintSheet("paper", "hand.l"))
    assert(PrintRoute.Activity("maze").pageOf("t") == Page.PrintSheet("maze", "t"))
  }

  test("the URL segment of a sheet keeps the token, the page count and the code") {
    val seg = SheetBuilder.encodeSegment("hand.l", 3, 12345)
    val _ = assert(seg == s"hand.l.p3_${tandu.ui.PrintCode.show(12345)}")
    val _ = assert(SheetBuilder.decodeCode(seg).contains(12345))
    val _ = assert(SheetBuilder.withoutCode(seg) == "hand.l.p3")
    val _ = assert(SheetBuilder.decodePages(SheetBuilder.withoutCode(seg)) == 3)
    val _ = assert(SheetBuilder.decodeCode("hand.l.p3").isEmpty)
    val _ = assert(SheetBuilder.decodeCode("hand.l_XYZ").isEmpty)
    val _ = assert(SheetBuilder.encodeSegment("hand.l", 1, 0) == "hand.l_0000")
    // A Letter Tracing token has '~': it is not the code mark.
    val lt = SheetBuilder.encodeSegment("t~a-.fade.small", 2, 7)
    val _ = assert(SheetBuilder.withoutCode(lt) == "t~a-.fade.small.p2")
    assert(SheetBuilder.decodeCode(lt).contains(7))
  }
