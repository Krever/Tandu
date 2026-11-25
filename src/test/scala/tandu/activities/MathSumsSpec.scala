package tandu.activities

import org.scalatest.funsuite.AnyFunSuite

import scala.util.Random

class MathSumsSpec extends AnyFunSuite:
  import MathSums.*

  test("crossing edges") {
    for s <- List(Sum(7, true, 5), Sum(13, false, 6), Sum(34, true, 28)) do
      val _ = assert(s.crosses, s.text)
    for s <- List(Sum(3, true, 7), Sum(12, true, 8), Sum(20, false, 5), Sum(10, false, 3), Sum(60, true, 40)) do
      val _ = assert(!s.crosses, s.text)
    assert(Sum(13, false, 6).text == "13 − 6" && Sum(7, true, 5).text == "7 + 5")
  }

  test("all: value, range, no negatives, both numbers ≥ 1") {
    for range <- Ranges; t <- 1 to range do
      val sums = all(t, range)
      val _ = assert(sums.nonEmpty, s"$t in $range")
      for s <- sums do
        val _ = assert(s.value == t && s.a >= 1 && s.b >= 1 && s.a <= range && s.b <= range, s.text)
  }

  test("canCross") {
    val _ = assert(!canCross(10, 20) && !canCross(20, 20))
    val _ = assert(canCross(11, 20) && canCross(5, 20))
    assert((1 to 10).forall(t => !canCross(t, 10)))
  }

  private def pageAnswers(range: Int, n: Int, rng: Random): Vector[Int] =
    Vector.fill(n)(1 + rng.nextInt(range))

  test("sums: off never crosses; on crosses at least half of the crossable") {
    for range <- List(20, 100); seed <- 1 to 200 do
      val rng = new Random(seed)
      val answers = pageAnswers(range, 30, rng)
      val off = sums(answers, range, crossing = false, rng)
      val _ = assert(off.map(_.value) == answers)
      val _ = assert(!off.exists(_.crosses), s"$range/$seed")
      val on = sums(answers, range, crossing = true, rng)
      val _ = assert(on.map(_.value) == answers)
      val crossable = on.filter(s => canCross(s.value, range))
      assert(crossable.count(_.crosses) * 2 >= crossable.size, s"$range/$seed")
  }

  test("sums: at 10 never crosses, even when crossing is on") {
    val rng = new Random(3)
    assert(!sums(pageAnswers(10, 30, rng), 10, crossing = true, rng).exists(_.crosses))
  }

  test("sums: no repeats when enough sums exist") {
    for seed <- 1 to 50 do
      val rng = new Random(seed)
      val answers = Vector.fill(30)(11 + rng.nextInt(9))
      for crossing <- List(false, true) do
        val s = sums(answers, 20, crossing, rng)
        val _ = assert(s.distinct.size == s.size, s"$seed $crossing")
  }

  test("sums: 100 answers at 100 take < 50 ms") {
    val rng = new Random(1)
    val answers = Vector.fill(100)(2 + rng.nextInt(5) * 20)
    val _ = sums(answers, 100, crossing = true, rng) // warm up
    val t0 = System.nanoTime()
    val _ = sums(answers, 100, crossing = true, rng)
    assert((System.nanoTime() - t0) / 1e6 < 50)
  }

  test("sums: few different answers, crossing on → still at least half cross") {
    for range <- List(20, 100); seed <- 1 to 200 do
      val rng = new Random(seed)
      val few = Vector.fill(4)(2 + rng.nextInt(range - 1))
      val answers = Vector.fill(100)(few(rng.nextInt(4)))
      val on = sums(answers, range, crossing = true, rng)
      val _ = assert(on.map(_.value) == answers)
      val crossable = on.filter(s => canCross(s.value, range))
      assert(crossable.count(_.crosses) * 2 >= crossable.size, s"$range/$seed")
  }
