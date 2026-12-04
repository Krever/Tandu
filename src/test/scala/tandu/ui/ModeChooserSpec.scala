package tandu.ui

import org.scalatest.funsuite.AnyFunSuite

class ModeChooserSpec extends AnyFunSuite:

  private def mode(id: String): Mode = Mode(id, _ => id, render = () => throw new IllegalStateException("not drawn"))

  private val inApp = mode("in-app")
  private val paper = mode("paper")
  private val print = mode("print")
  private val seek  = mode("seek")
  private val count = mode("count")

  test("the chooser never shows a print mode") {
    val _ = assert(ModeChooser.shown(List(inApp, print)) == List(inApp))
    val _ = assert(ModeChooser.shown(List(seek, count, print)) == List(seek, count))
    val _ = assert(ModeChooser.shown(List(inApp, paper)) == List(inApp, paper))
  }

  test("an activity with only a print mode keeps it") {
    val _ = assert(ModeChooser.shown(List(print)) == List(print))
  }

  test("with one way to play, the path with no mode opens it") {
    val _ = assert(ModeChooser.resolve(List(inApp, print), None).contains(inApp))
  }

  test("the print path still opens the print page") {
    val _ = assert(ModeChooser.resolve(List(inApp, print), Some("print")).contains(print))
  }

  test("a named mode opens that mode") {
    val _ = assert(ModeChooser.resolve(List(inApp, print), Some("in-app")).contains(inApp))
    val _ = assert(ModeChooser.resolve(List(inApp, paper), Some("paper")).contains(paper))
  }

  test("with several ways to play, the path with no mode shows the chooser") {
    val _ = assert(ModeChooser.resolve(List(inApp, paper), None).isEmpty)
    val _ = assert(ModeChooser.resolve(List(seek, count, print), None).isEmpty)
  }

  test("an unknown mode falls back like the path with no mode") {
    val _ = assert(ModeChooser.resolve(List(inApp, print), Some("bogus")).contains(inApp))
    val _ = assert(ModeChooser.resolve(List(inApp, paper), Some("bogus")).isEmpty)
  }
