package tandu.ui

import org.scalatest.funsuite.AnyFunSuite

import scala.util.Random

class SheetBuilderSpec extends AnyFunSuite:
  private val ids = Vector("a", "b", "c")

  test("rounds: each id once per round") {
    for seed <- 1 to 20 do
      val r = SheetBuilder.rounds(ids, 9, new Random(seed))
      val _ = assert(r.size == 9)
      for round <- r.grouped(3) do
        val _ = assert(round.sorted == ids, s"seed $seed: $r")
  }

  test("rounds: no id twice in a row at a round boundary") {
    for seed <- 1 to 20 do
      val r = SheetBuilder.rounds(ids, 9, new Random(seed))
      val _ = assert(r.sliding(2).forall(p => p(0) != p(1)), s"seed $seed: $r")
  }

  test("rounds: one id repeats") {
    assert(SheetBuilder.rounds(Vector("x"), 4, new Random(1)) == Vector.fill(4)("x"))
  }

  test("rounds: no ids give no values (and do not loop forever)") {
    assert(SheetBuilder.rounds(Vector.empty[String], 5, new Random(1)) == Vector.empty)
  }

  /** A spec with these presets; the other fields are never called. */
  private def specWith(presets: List[SheetBuilder.Preset[Int]]): SheetBuilder.Spec[Int, Unit] =
    SheetBuilder.Spec[Int, Unit](
      testIdPrefix = "t",
      presets = presets,
      encode = _.toString,
      decode = _ => 0,
      title = _ => _.appTitle,
      pagesOf = (_, n, _, _) => IndexedSeq.fill(n)(()),
      body = (_, _) => ???,
      form = _ => ???,
      newLabel = _.appTitle
    )

  test("showsPresets: a spec with one preset shows no presets row") {
    val one = specWith(List(SheetBuilder.Preset("a", _.appTitle, 1)))
    val two = specWith(List(SheetBuilder.Preset("a", _.appTitle, 1), SheetBuilder.Preset("b", _.appTitle, 2)))
    val _ = assert(!SheetBuilder.showsPresets(one))
    assert(SheetBuilder.showsPresets(two))
  }

  test("seeded: a spec uses the seed unless it says otherwise, per recipe") {
    val one = specWith(List(SheetBuilder.Preset("a", _.appTitle, 1)))
    val _ = assert(one.seeded(1))
    val some = one.copy(seeded = (k: Int) => k > 1)
    assert(!some.seeded(1) && some.seeded(2))
  }
