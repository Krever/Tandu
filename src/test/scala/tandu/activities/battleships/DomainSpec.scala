package tandu.activities.battleships

import org.scalatest.funsuite.AnyFunSuite
import tandu.activities.battleships.Domain.*

import scala.util.Random

object DomainSpec:
  /** Problems of a fleet on a board of side `size` with ships of `sizes`:
    * wrong sizes, cells outside, ships that are not one straight line,
    * ships that touch (also at corners). Empty when the fleet is good. */
  def problems(fleet: Fleet, size: Int, sizes: List[Int]): List[String] =
    val sized = if fleet.ships.map(_.cells.size) == sizes then Nil else List(s"sizes ${fleet.ships.map(_.cells.size)}")
    val outside = fleet.occupied.filterNot(c => c.x >= 0 && c.x < size && c.y >= 0 && c.y < size).toList.map(c => s"outside $c")
    val bent = fleet.ships.filterNot { s =>
      val xs = s.cells.map(_.x)
      val ys = s.cells.map(_.y)
      (xs.size == 1 && ys.max - ys.min == s.cells.size - 1) || (ys.size == 1 && xs.max - xs.min == s.cells.size - 1)
    }.map(s => s"not straight ${s.cells}")
    val touching = for
      (a, i) <- fleet.ships.zipWithIndex
      (b, j) <- fleet.ships.zipWithIndex
      if i < j && withNeighbors(a.cells).intersect(b.cells).nonEmpty
    yield s"touch ${a.cells} ${b.cells}"
    sized ++ outside ++ bent ++ touching

class DomainSpec extends AnyFunSuite:
  import DomainSpec.problems

  private val boards = List(6 -> List(3, 2, 2, 1, 1), 8 -> List(4, 3, 2, 2, 1, 1, 1), 10 -> FleetSizes)

  test("placeFleet: ships have the sizes, stay inside, do not overlap or touch") {
    for (size, list) <- boards; k <- 1 to list.size; seed <- 1 to 500 do
      val sizes = list.take(k)
      val fleet = placeFleet(size, sizes, new Random(seed))
      val _ = assert(problems(fleet, size, sizes).isEmpty, s"$size $sizes seed $seed")
  }

  test("placeFleet: the same seed gives the same fleet") {
    assert(placeFleet(8, List(4, 3, 2), new Random(7)) == placeFleet(8, List(4, 3, 2), new Random(7)))
  }

  test("randomFleet: today's fleet on 10×10") {
    for _ <- 1 to 50 do
      val _ = assert(problems(randomFleet(), Size, FleetSizes).isEmpty)
  }
