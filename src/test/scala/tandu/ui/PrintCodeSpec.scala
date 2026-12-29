package tandu.ui

import org.scalatest.funsuite.AnyFunSuite

class PrintCodeSpec extends AnyFunSuite:

  test("a code shows as 4 characters and reads back as the same code") {
    val codes = List(0, 1, 31, 32, 12345, PrintCode.Count - 1) ++ List.fill(200)(PrintCode.random())
    codes.foreach { c =>
      val text = PrintCode.show(c)
      val _ = assert(text.length == 4, text)
      val _ = assert(PrintCode.parse(text).contains(c), text)
    }
    val _ = assert(PrintCode.show(0) == "0000")
    assert(PrintCode.show(PrintCode.Count - 1) == "ZZZZ")
  }

  test("typed codes: case, spaces and dashes do not matter; I and L read as 1, O as 0") {
    val c = PrintCode.parse("7K2Q").get
    val _ = assert(PrintCode.parse("7k2q").contains(c))
    val _ = assert(PrintCode.parse(" 7K-2Q ").contains(c))
    val _ = assert(PrintCode.parse("1O1O") == PrintCode.parse("IoLo"))
    assert(PrintCode.parse("1O1O") == PrintCode.parse("1010"))
  }

  test("text that is not 4 code characters is not a code") {
    List("", "7K2", "7K2QX", "7K2U", "7K2?", "ÄBCD").foreach(t => assert(PrintCode.parse(t).isEmpty, t))
  }

  test("next gives another code; ofRow gives the same codes for the same book code") {
    (1 to 200).foreach { _ =>
      val c = PrintCode.random()
      val n = PrintCode.next(c)
      val _ = assert(n != c && n >= 0 && n < PrintCode.Count)
    }
    val rows = (0 until 8).map(PrintCode.ofRow(4242, _))
    val _ = assert(rows == (0 until 8).map(PrintCode.ofRow(4242, _)))
    val _ = assert(rows.distinct.size == rows.size)
    assert(rows.forall(c => c >= 0 && c < PrintCode.Count))
  }
