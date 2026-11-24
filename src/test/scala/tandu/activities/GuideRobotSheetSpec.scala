package tandu.activities

import org.scalatest.funsuite.AnyFunSuite

import scala.util.Random

class GuideRobotSheetSpec extends AnyFunSuite:
  import GuideRobot.{Cmd, Dir, Puzzle, simulate}
  import GuideRobotSheet.*

  private def open(size: Int, start: (Int, Int), facing: Dir, goal: (Int, Int)): Puzzle =
    Puzzle(size, start, facing, goal, None, Set.empty)

  test("shortest: arrows on an open board is the Manhattan distance") {
    val p = open(5, (0, 0), Dir.Right, (4, 4))
    val prog = shortest(p, Commands.Arrows).get
    val _ = assert(prog.size == 8)
    val run = simulate(p, prog)
    assert(!run.crashed && run.end == (4, 4))
  }

  test("shortest: turns count, and the start facing matters") {
    val p = open(3, (1, 1), Dir.Up, (1, 2))
    val _ = assert(shortest(p, Commands.Turns).get == Vector(Cmd.TurnRight, Cmd.Forward))
    assert(shortest(p.copy(startFacing = Dir.Right), Commands.Turns).get == Vector(Cmd.Forward))
  }

  test("shortest: walls make it longer; no path gives None") {
    // A wall right of the start: around it takes 4 steps, not 2.
    val p = Puzzle(3, (0, 0), Dir.Right, (0, 2), None, Set((0, 1)))
    val _ = assert(shortest(p, Commands.Arrows).get.size == 4)
    val blocked = Puzzle(3, (0, 0), Dir.Right, (0, 2), None, Set((0, 1), (1, 1), (2, 1)))
    assert(shortest(blocked, Commands.Arrows).isEmpty)
  }

  test("shortest: the star is visited before the goal") {
    val p = Puzzle(5, (0, 0), Dir.Right, (0, 2), Some((4, 0)), Set.empty)
    val prog = shortest(p, Commands.Arrows).get
    val run = simulate(p, prog)
    val _ = assert(run.end == (0, 2) && run.gotStar(p.star))
    assert(prog.size == 4 + 6) // down 4 to the star, then up 4 and right 2
  }

  /** The corners of the form: smallest and largest size, no and most
    * walls, both kinds of commands, with and without the star, shortest
    * and longest length. */
  private val Corners =
    for
      size <- List(MinSize, MaxSize)
      commands <- Commands.values.toList
      walls <- List(0, maxWalls(size))
      star <- List(false, true)
      length <- List(MinLength, maxLength(size, commands, star))
    yield (size, commands, walls, star, length)

  private val Presets = sheetPresets.map(_.config).map(c => (c.size, c.commands, c.walls, c.star, c.length))

  test("write boards: shortest length in [L, L+2], for the presets and the form's corners") {
    for (size, commands, walls, star, length) <- Presets ++ Corners; s <- 1 to 10 do
      val b = writeBoard(size, commands, walls, star, length, new Random(s))
      val best = shortest(b.puzzle, commands)
      val tag = s"$size $commands w$walls star=$star L$length seed $s"
      val _ = assert(best.isDefined, tag)
      val _ = assert(best.get.size >= length && best.get.size <= length + 2, s"$tag: ${best.get.size}")
      val _ = assert(b.program.size == best.get.size, tag)
      val _ = assert(b.puzzle.walls.size == walls, tag)
      val _ = assert(b.puzzle.star.isDefined == star, tag)
      val run = simulate(b.puzzle, b.program)
      val _ = assert(!run.crashed && run.end == b.puzzle.goal && run.gotStar(b.puzzle.star), tag)
  }

  test("stop boards: exactly L commands, no crash, end is not the start, natural; the form's corners") {
    for (size, commands, walls, _, length) <- (Presets ++ Corners).distinct; s <- 1 to 10 do
      val b = stopBoard(size, commands, walls, length, new Random(s))
      val tag = s"$size $commands w$walls L$length seed $s"
      val run = simulate(b.puzzle, b.program)
      val _ = assert(b.program.size == length, tag)
      val _ = assert(!run.crashed, tag)
      val _ = assert(run.end == b.puzzle.goal && run.end != b.puzzle.start, tag)
      val _ = assert(b.puzzle.star.isEmpty && b.puzzle.walls.size == walls, tag)
      if commands == Commands.Turns then
        val _ = assert(b.program.last == Cmd.Forward, s"$tag: ends with a turn")
        val _ = assert(!b.program.sliding(2).exists(w => w.toSet == Set(Cmd.TurnLeft, Cmd.TurnRight)), s"$tag: ${b.program}")
        val _ = assert(!b.program.sliding(3).exists(w => w.size == 3 && w.distinct.size == 1 && w.head != Cmd.Forward), s"$tag: ${b.program}")
  }

  test("only the chosen kind of commands is used") {
    for s <- 1 to 10 do
      val a = writeBoard(6, Commands.Arrows, 4, false, 6, new Random(s))
      val _ = assert(a.program.forall { case Cmd.Step(_) => true; case _ => false })
      val t = stopBoard(6, Commands.Turns, 4, 8, new Random(s))
      val _ = assert(t.program.forall { case Cmd.Step(_) => false; case _ => true })
  }

  // ---------- recipe, codec, pages ----------

  private def preset(id: String): SheetConfig = sheetPresets.find(_.presetId == id).get.config

  test("presets") {
    val _ = assert(preset("easy") == SheetConfig(Set(Task.Write, Task.Stop), PerPage.Four, 5, Commands.Arrows, 0, star = false, 4, answers = false))
    val _ = assert(preset("medium") == SheetConfig(Set(Task.Write), PerPage.Four, 6, Commands.Turns, 6, star = false, 8, answers = false))
    assert(preset("hard") == SheetConfig(Set(Task.Write), PerPage.Four, 6, Commands.Turns, 5, star = true, 12, answers = false))
  }

  test("codec round trip and tokens") {
    for c <- sheetPresets.map(_.config) :+ SheetConfig(Set(Task.Stop), PerPage.Two, 7, Commands.Turns, 5, star = true, 9, answers = true) do
      val _ = assert(decodeConfig(encodeConfig(c)) == c)
    assert(encodeConfig(preset("easy")) == "write-stop.pp4.s5.arrows.w0.l4")
  }

  test("bad tokens keep the first preset's values; numbers are clamped (size, then walls, then length)") {
    val easy = preset("easy")
    val _ = assert(decodeConfig("") == easy)
    val _ = assert(decodeConfig("pp3.bogus") == easy)
    val _ = assert(decodeConfig("s99").size == MaxSize)
    val _ = assert(decodeConfig("s4.w99").walls == maxWalls(4))
    val _ = assert(decodeConfig("l99").length == maxLength(5, Commands.Arrows, star = false))
    val _ = assert(decodeConfig("s99999999999") == easy)
    val _ = assert(decodeConfig("-").tasks == easy.tasks)
    // The page count is not part of the recipe.
    assert(decodeConfig("write-stop.pp4.s5.arrows.w0.l4.p3") == easy)
  }

  test("a smaller grid clamps the walls and the length") {
    val small = preset("hard").withSize(4)
    val _ = assert(small.walls == maxWalls(4))
    val _ = assert(small.length == maxLength(4, Commands.Turns, star = true))
    // The last task cannot be turned off.
    assert(preset("medium").withTask(Task.Write).tasks == Set(Task.Write))
  }

  test("both tasks at 1 per page: the pages alternate") {
    val c = preset("easy").copy(perPage = PerPage.One)
    val tasks = sheetPages(c, 4, 3L).collect { case SheetPage.Puzzles(bs) => bs.map(_.task) }.flatten
    assert(tasks.sliding(2).forall(w => w(0) != w(1)), tasks)
  }

  test("adding pages keeps the earlier pages; each page has perPage boards") {
    val c = preset("medium")
    val one = sheetPages(c, 1, 42L)
    val three = sheetPages(c, 3, 42L)
    val _ = assert(three.head == one.head && three.size == 3)
    assert(three.forall { case SheetPage.Puzzles(bs) => bs.size == 4; case _ => false })
  }

  test("answers: extra pages at the end, labelled page·board, matching the boards") {
    val c = preset("medium").copy(answers = true)
    val ps = sheetPages(c, 5, 7L)
    val _ = assert(ps.size == 7) // 20 boards, 16 per answer page
    val boards = ps.take(5).zipWithIndex.flatMap {
      case (SheetPage.Puzzles(bs), k) => bs.zipWithIndex.map((b, j) => AnswerEntry(s"${k + 1}·${j + 1}", b))
      case _                          => Nil
    }
    val answers = ps.drop(5).flatMap { case SheetPage.Answers(es) => es; case _ => Nil }
    assert(answers == boards)
  }

  test("summary: preset name, else size, commands and length") {
    val en = tandu.i18n.Strings.en
    val _ = assert(tokenSummary(presetToken("hard"))(en) == "Hard")
    assert(tokenSummary("write.pp4.s6.turns.w6.l9")(en) == "6×6 · Turns · 9")
  }

  /** The cells that a program visits, start first (turns stay in place). */
  private def path(b: Board): Vector[(Int, Int)] =
    simulate(b.puzzle, b.program).states.map(_.cell).foldLeft(Vector.empty[(Int, Int)])((acc, c) =>
      if acc.lastOption.contains(c) then acc else acc :+ c)

  test("stop programs read naturally: no step back, a turn then a move, few revisits") {
    for (size, commands, walls, length) <- List((6, Commands.Turns, 6, 8), (6, Commands.Turns, 0, 12), (5, Commands.Arrows, 0, 4), (8, Commands.Turns, 16, 23)) do
      val boards = (1 to 100).map(s => stopBoard(size, commands, walls, length, new Random(s)))
      for b <- boards do
        val cells = path(b)
        // Never back onto the cell just left.
        val _ = assert(!cells.sliding(3).exists(w => w.size == 3 && w(0) == w(2)), s"$size $commands L$length: ${b.program}")
        // After the first move, a turn is followed by a move.
        val afterFirstMove = b.program.dropWhile(_ != Cmd.Forward).drop(1)
        val _ = assert(!afterFirstMove.sliding(2).exists(w => w.size == 2 && w.forall(_ != Cmd.Forward)), s"$size $commands L$length: ${b.program}")
      val revisits = boards.count(b => path(b).distinct.size < path(b).size)
      val _ = assert(revisits <= 10, s"$size $commands w$walls L$length: $revisits of 100 visit a cell twice")
  }
