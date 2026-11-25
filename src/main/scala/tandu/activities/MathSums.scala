package tandu.activities

import scala.util.Random

/** Sums for the math print sheet: `a + b` or `a − b` for a given answer,
  * inside a range, with or without crossing a ten. Every page type gets its
  * sums from here, so they all follow the same rule. */
object MathSums:

  /** The number ranges of the sheet ("numbers up to"). */
  val Ranges: Vector[Int] = Vector(10, 20, 100)

  /** Crossing a ten applies above 10 only. */
  def crossingApplies(range: Int): Boolean = range > 10

  /** Pictures apply at 10 only. */
  def picturesApply(range: Int): Boolean = range == 10

  /** `a + b` (plus) or `a − b`. Both numbers are 1 or more. */
  final case class Sum(a: Int, plus: Boolean, b: Int):
    def value: Int = if plus then a + b else a - b
    /** The ones step goes past the next ten: 7 + 5, 34 + 28, 13 − 6.
      * Landing on a ten (3 + 7, 12 + 8) or starting from one (20 − 5,
      * 10 − 3) does not cross, and whole tens (60 + 40, 34 + 25) do not
      * cross either. */
    def crosses: Boolean =
      if plus then a % 10 + b % 10 > 10
      else a % 10 != 0 && a % 10 < b % 10
    def text: String = s"$a ${if plus then "+" else "−"} $b"

  /** Every sum for `answer` with all numbers inside the range. */
  def all(answer: Int, range: Int): Vector[Sum] =
    val adds = (1 until answer).map(a => Sum(a, true, answer - a))
    val subs = (1 to range - answer).map(b => Sum(answer + b, false, b))
    (adds ++ subs).toVector

  def canCross(answer: Int, range: Int): Boolean = all(answer, range).exists(_.crosses)

  /** One sum for `answer`, not one of `used` when possible. With `cross`
    * false it never crosses a ten (a sum that does not cross always
    * exists). With `cross` true it crosses when possible; when every
    * crossing sum is used, a new sum that does not cross comes before a
    * repeat. */
  def sumFor(answer: Int, range: Int, cross: Boolean, used: Set[Sum], rng: Random): Sum =
    val (crossing, plain) = all(answer, range).partition(_.crosses)
    val order =
      if cross then Vector(crossing.filterNot(used), plain.filterNot(used), crossing, plain)
      else Vector(plain.filterNot(used), plain)
    val from = order.find(_.nonEmpty).get
    from(rng.nextInt(from.size))

  /** One sum per answer, for one page. Crossing off: no sum crosses. On
    * (above 10): three quarters of the sums whose answer can cross are
    * asked to cross, the others not. No sum comes twice when another is
    * possible, but at least half of the sums that can cross do cross: when
    * a page has few different answers, crossing sums come back before that
    * share drops under half. */
  def sums(answers: Vector[Int], range: Int, crossing: Boolean, rng: Random): Vector[Sum] =
    val on = crossing && crossingApplies(range)
    val crossable = if on then answers.indices.filter(i => canCross(answers(i), range)).toVector else Vector.empty
    val wanted = rng.shuffle(crossable).take((crossable.size * 3 + 3) / 4).toSet
    var used = Set.empty[Sum]
    val first = answers.indices.map { i =>
      val s = sumFor(answers(i), range, wanted(i), used, rng)
      used += s
      s
    }.toVector
    // Second pass: wanted sums that did not cross (their crossing sums were
    // all used) now cross, until half of the crossable sums cross.
    val missing = (crossable.size + 1) / 2 - crossable.count(first(_).crosses)
    val change = rng.shuffle(wanted.filterNot(first(_).crosses).toVector).take(math.max(0, missing))
    change.foldLeft(first) { (page, i) =>
      val crossingSums = all(answers(i), range).filter(_.crosses)
      val fresh = crossingSums.filterNot(page.contains)
      val from = if fresh.nonEmpty then fresh else crossingSums
      page.updated(i, from(rng.nextInt(from.size)))
    }
