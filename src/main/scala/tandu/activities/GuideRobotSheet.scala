package tandu.activities

import com.raquo.laminar.api.L.*
import tandu.i18n.Strings
import tandu.ui.SheetBuilder
import tandu.ui.Components.s

import scala.collection.mutable
import scala.util.Random

/** The printed Guide Robot sheet. The difficulty of a board is the length
  * of its shortest program, measured by a breadth-first solver. */
object GuideRobotSheet:
  import GuideRobot.{Bot, Cmd, Dir, Puzzle}

  /** Write the program to the flag, or follow a printed program and mark
    * where the robot stops. */
  enum Task:
    case Write, Stop

  /** Arrows: one command moves one cell in that direction. Turns: forward,
    * turn left, turn right; the facing of the robot matters. */
  enum Commands:
    case Arrows, Turns

  /** A board of the sheet. Write: `program` is a shortest program (the
    * answer). Stop: `program` is the printed program, and `puzzle.goal` is
    * the cell where it stops (the answer, not drawn). */
  final case class Board(task: Task, puzzle: Puzzle, program: Vector[Cmd])

  // ---------- limits ----------

  val MinSize = 4
  val MaxSize = 8
  def maxWalls(size: Int): Int = size * size / 4
  val MinLength = 3

  /** The longest program length that the generators can always reach. */
  def maxLength(size: Int, commands: Commands, star: Boolean): Int =
    2 * (size - 1) + (if commands == Commands.Turns then 2 else 0) + (if star then size - 1 else 0)

  // ---------- recipe ----------

  /** Boards per page and the board side in mm. */
  enum PerPage(val n: Int, val boardMm: Int):
    case One extends PerPage(1, 150)
    case Two extends PerPage(2, 85)
    case Four extends PerPage(4, 70)

  /** The recipe of a sheet. With both tasks, the boards alternate. The
    * star applies to Write boards only. When `answers` is on, the sheet
    * ends with pages of the answers. */
  final case class SheetConfig(
      tasks: Set[Task],
      perPage: PerPage,
      size: Int,
      commands: Commands,
      walls: Int,
      star: Boolean,
      length: Int,
      answers: Boolean
  )

  extension (c: SheetConfig)
    /** The size, then the walls, then the length, each in its limits
      * (the later limits depend on the earlier values). */
    def clamped: SheetConfig =
      val size = SheetBuilder.clamp(c.size, MinSize, MaxSize)
      c.copy(
        size = size,
        walls = SheetBuilder.clamp(c.walls, 0, maxWalls(size)),
        length = SheetBuilder.clamp(c.length, MinLength, maxLength(size, c.commands, c.star))
      )
    def withSize(n: Int): SheetConfig = c.copy(size = n).clamped
    def withWalls(n: Int): SheetConfig = c.copy(walls = n).clamped
    def withLength(n: Int): SheetConfig = c.copy(length = n).clamped
    def withCommands(k: Commands): SheetConfig = c.copy(commands = k).clamped
    def withStar(on: Boolean): SheetConfig = c.copy(star = on).clamped
    /** Turn one task on or off; the last task stays on. */
    def withTask(t: Task): SheetConfig = c.copy(tasks = SheetBuilder.toggle(c.tasks, t))

  val sheetPresets: List[SheetBuilder.Preset[SheetConfig]] = List(
    SheetBuilder.Preset("easy", _.guideRobot.easy.name,
      SheetConfig(Set(Task.Write, Task.Stop), PerPage.Four, 5, Commands.Arrows, 0, star = false, 4, answers = false)),
    SheetBuilder.Preset("medium", _.guideRobot.medium.name,
      SheetConfig(Set(Task.Write), PerPage.Four, 6, Commands.Turns, 6, star = false, 8, answers = false)),
    SheetBuilder.Preset("hard", _.guideRobot.hard.name,
      SheetConfig(Set(Task.Write), PerPage.Four, 6, Commands.Turns, 5, star = true, 12, answers = false))
  )

  /** The settings token of a preset (the first preset for an unknown id),
    * for workbook rows. */
  def presetToken(presetId: String): String = SheetBuilder.presetToken(sheetSpec, presetId)

  // ---------- workbook ----------



  /** The workbook row label: the preset name, otherwise the size, the
    * commands and the program length (for example "6×6 · Turns · 8"). */
  def tokenSummary(token: String): Strings => String =
    val c = decodeConfig(token)
    SheetBuilder.presetName(sheetSpec, c).getOrElse { str =>
      s"${c.size}×${c.size} · ${commandsLabel(c.commands)(str)} · ${c.length}"
    }

  // ---------- codec ----------

  /** The recipe as one URL path segment, for example
    * `write-stop.pp4.s5.arrows.w0.l4`, with `.star` and `.ans` when they are
    * on. */
  def encodeConfig(c: SheetConfig): String =
    def flag(on: Boolean, t: String) = if on then s".$t" else ""
    s"${SheetBuilder.encodeSet(Task.values, c.tasks)}.pp${c.perPage.n}.s${c.size}.${c.commands.toString.toLowerCase}" +
      s".w${c.walls}.l${c.length}" + flag(c.star, "star") + flag(c.answers, "ans")

  private val PerPageToken = "pp(\\d+)".r
  private val SizeToken = "s(\\d+)".r
  private val WallsToken = "w(\\d+)".r
  private val LengthToken = "l(\\d+)".r

  /** The recipe from a URL path segment. The order of tokens does not
    * matter. A missing or bad token keeps the value of the first preset;
    * flags are off when missing. The numbers are clamped to their limits.
    * Therefore an edited or old link always gives a valid recipe. */
  def decodeConfig(token: String): SheetConfig =
    val start = sheetPresets.head.config
    token.split('.').foldLeft(start) { (c, t) =>
      SheetBuilder.named(Commands.values, t).map(k => c.copy(commands = k)).getOrElse(t match
        case "star"          => c.copy(star = true)
        case "ans"           => c.copy(answers = true)
        case PerPageToken(n) => PerPage.values.find(p => n.toIntOption.contains(p.n)).fold(c)(p => c.copy(perPage = p))
        // toIntOption: a digit run too long for an Int must not throw.
        case SizeToken(n)    => n.toIntOption.fold(c)(v => c.copy(size = v))
        case WallsToken(n)   => n.toIntOption.fold(c)(v => c.copy(walls = v))
        case LengthToken(n)  => n.toIntOption.fold(c)(v => c.copy(length = v))
        case _               => SheetBuilder.namedSet(Task.values, t).fold(c)(v => c.copy(tasks = v))
      )
    }.clamped

  // ---------- pages ----------

  // The pages: boards, then answers (see SheetBuilder.withAnswers).
  export SheetBuilder.{AnswerEntry, SheetPage}

  /** Answers are small: 4 columns × 4 rows on a page. */
  val AnswersPerPage = 16

  /** `n` pages of boards from one seed, then the answer pages when answers
    * are on (see [[SheetBuilder.withAnswers]]). With both tasks, the boards
    * go through them in shuffled rounds (with two tasks: they alternate),
    * on a page and from page to page; the rounds are made for
    * [[SheetBuilder.MaxPages]] pages, so they do not change when pages are
    * added. */
  def sheetPages(c: SheetConfig, n: Int, seed: Long): IndexedSeq[SheetPage[Board]] =
    val per = c.perPage.n
    val tasks = SheetBuilder.rounds(Task.values.toVector.filter(c.tasks), math.max(n, SheetBuilder.MaxPages) * per, new Random(seed))
    SheetBuilder.withAnswers(n, per, AnswersPerPage, c.answers, seed) { (k, rng) =>
      Vector.tabulate(per) { j =>
        tasks(k * per + j) match
          case Task.Write => writeBoard(c.size, c.commands, c.walls, c.star, c.length, rng)
          case Task.Stop  => stopBoard(c.size, c.commands, c.walls, c.length, rng)
      }
    }

  // ---------- solver ----------

  private def commandsOf(commands: Commands): Vector[Cmd] = commands match
    case Commands.Arrows => Dir.values.toVector.map(Cmd.Step(_))
    case Commands.Turns  => Vector(Cmd.Forward, Cmd.TurnLeft, Cmd.TurnRight)

  /** The robot after one command, or None when the command crashes (the
    * model's movement rule: [[GuideRobot.step]]). */
  private def next(p: Puzzle, cell: (Int, Int), facing: Dir, cmd: Cmd): Option[((Int, Int), Dir)] =
    GuideRobot.step(p, Bot(cell, facing), cmd).map(b => (b.cell, b.facing))

  /** The shortest program from the start to every cell that it can
    * reach (over the star first, when there is one): the length for each
    * cell (`r * size + c`; -1 when it cannot reach it), and a way to get
    * the program. Breadth-first over (cell, facing, star collected); in
    * Arrows mode the facing does not matter, so it is not part of the
    * state. A state is one Int, `((cell * 4 + facing) << 1) | star`, and
    * the search uses flat arrays: the generator calls it on every try, so
    * this is the hot path. The goal of `p` is not used. */
  private def explore(p: Puzzle, commands: Commands): (Array[Int], Int => Vector[Cmd]) =
    val n = p.size
    val cmds = commandsOf(commands)
    val arrows = commands == Commands.Arrows
    def key(cell: (Int, Int), facing: Dir, star: Boolean): Int =
      (((cell._1 * n + cell._2) * 4 + (if arrows then 0 else facing.ordinal)) << 1) | (if star then 1 else 0)
    val states = n * n * 8
    val depth = Array.fill(states)(-1)
    val parent = Array.fill(states)(-1)
    val parentCmd = new Array[Int](states)
    // The first state that reaches each cell with the star collected (or
    // with no star on the board): breadth-first, so it is a shortest one.
    val reached = Array.fill(n * n)(-1)
    val queue = new Array[Int](states)
    var head = 0
    var tail = 0
    val first = key(p.start, p.startFacing, p.star.contains(p.start))
    depth(first) = 0
    queue(tail) = first
    tail += 1
    while head < tail do
      val s = queue(head)
      head += 1
      val star = (s & 1) == 1
      val cellIndex = s >> 3
      if (star || p.star.isEmpty) && reached(cellIndex) < 0 then reached(cellIndex) = s
      val bot = Bot((cellIndex / n, cellIndex % n), Dir.fromOrdinal((s >> 1) & 3))
      var i = 0
      while i < cmds.length do
        GuideRobot.step(p, bot, cmds(i)).foreach { b =>
          val k = key(b.cell, b.facing, star || p.star.contains(b.cell))
          if depth(k) < 0 then
            depth(k) = depth(s) + 1
            parent(k) = s
            parentCmd(k) = i
            queue(tail) = k
            tail += 1
        }
        i += 1
    val lengths = reached.map(s => if s < 0 then -1 else depth(s))
    def programTo(cellIndex: Int): Vector[Cmd] =
      Iterator.unfold(reached(cellIndex))(s => Option.when(parent(s) >= 0)((cmds(parentCmd(s)), parent(s)))).toVector.reverse
    (lengths, programTo)

  /** A shortest program from the start to the goal (over the star first,
    * when there is one), or None when there is no way. */
  def shortest(p: Puzzle, commands: Commands): Option[Vector[Cmd]] =
    val (lengths, programTo) = explore(p, commands)
    val goal = p.goal._1 * p.size + p.goal._2
    Option.when(lengths(goal) >= 0)(programTo(goal))

  // ---------- generators ----------

  /** The board tries of a generator before it keeps its best try. */
  private val Tries = 5000

  /** `count` random cells that are not in `reserved`. */
  private def randomCells(size: Int, count: Int, reserved: Set[(Int, Int)], rng: Random): Set[(Int, Int)] =
    rng.shuffle(GuideRobot.allCells(size).filterNot(reserved)).take(count).toSet

  private def startFacing(commands: Commands, rng: Random): Dir = GuideRobot.randomFacing(commands == Commands.Turns, rng)

  /** A one-move board, for the case that no try of a generator works
    * (never seen within the form's limits; the limit tests guard this). */
  private def fallback(task: Task, size: Int): Board =
    Board(task, Puzzle(size, (0, 0), Dir.Right, (0, 1), None, Set.empty), Vector(Cmd.Step(Dir.Right)))

  /** A Write board: a random start, star and walls, then a goal whose
    * shortest program is `length` to `length + 2` commands long (picked
    * from all the cells with such a program, so a long length does not
    * need many tries). If no try gets there, the nearest try is kept. */
  def writeBoard(size: Int, commands: Commands, walls: Int, star: Boolean, length: Int, rng: Random): Board =
    def distance(n: Int): Int = if n < length then length - n else if n > length + 2 then n - length - 2 else 0
    def once(): Option[Board] =
      val start = (rng.nextInt(size), rng.nextInt(size))
      val starCell = Option.when(star)(randomCells(size, 1, Set(start), rng).head)
      val wallCells = randomCells(size, walls, Set(start) ++ starCell, rng)
      val p = Puzzle(size, start, startFacing(commands, rng), start, starCell, wallCells)
      val (lengths, programTo) = explore(p, commands)
      def cellOf(i: Int) = (i / size, i % size)
      val goals = lengths.indices.filter(i => lengths(i) >= 0 && cellOf(i) != start && !starCell.contains(cellOf(i)))
      Option.when(goals.nonEmpty) {
        val best = goals.map(i => distance(lengths(i))).min
        val picks = goals.filter(i => distance(lengths(i)) == best)
        val pick = picks(rng.nextInt(picks.size))
        Board(Task.Write, p.copy(goal = cellOf(pick)), programTo(pick))
      }
    val tries = Iterator.continually(once()).take(Tries).flatten
    var best: Option[Board] = None
    while tries.hasNext && !best.exists(b => distance(b.program.size) == 0) do
      val b = tries.next()
      if best.forall(o => distance(b.program.size) < distance(o.program.size)) then best = Some(b)
    best.getOrElse(fallback(Task.Write, size))

  /** A Stop board: a random start and walls, and a random "natural"
    * program of exactly `length` commands that never crashes and does not
    * end on the start. Natural: a move never goes back to the cell it came
    * from; Turns: a turn is never followed by the opposite turn, at most
    * two equal turns come first (to face the right way), after the first
    * move each turn is followed by a move, and the last command is a move.
    * The first tries also do not visit a cell twice; if they all fail
    * (a long program on a small or crowded board), that rule is dropped. */
  def stopBoard(size: Int, commands: Commands, walls: Int, length: Int, rng: Random): Board =
    // The program and the cell where it stops.
    def program(p: Puzzle, fresh: Boolean): Option[(Vector[Cmd], (Int, Int))] =
      val out = mutable.ArrayBuffer.empty[Cmd]
      var cell = p.start
      var facing = p.startFacing
      var previous: Option[(Int, Int)] = None
      val visited = mutable.Set(p.start)
      var ok = true
      def allowedMove(to: (Int, Int)): Boolean = !previous.contains(to) && !(fresh && visited(to))
      while ok && out.size < length do
        val last = out.size == length - 1
        val moved = previous.isDefined
        val options = commands match
          case Commands.Arrows => commandsOf(Commands.Arrows)
          case Commands.Turns =>
            val bothTurns = Vector(Cmd.TurnLeft, Cmd.TurnRight)
            val turns =
              if last then Vector.empty
              else if moved then
                // After the first move: one turn, then a move.
                if out.lastOption.contains(Cmd.Forward) then bothTurns else Vector.empty
              else
                // Before the first move: up to two equal turns to face the
                // right way, never a turn and its opposite.
                bothTurns.filter(t => out.isEmpty || (out.size == 1 && out.head == t))
            // A move is likelier than a turn, so programs look natural.
            Vector.fill(3)(Cmd.Forward) ++ turns
        val possible = options.flatMap { cmd =>
          next(p, cell, facing, cmd).filter((to, _) => to == cell || allowedMove(to)).map(cmd -> _)
        }
        if possible.isEmpty then ok = false
        else
          val (cmd, (to, f)) = possible(rng.nextInt(possible.size))
          out += cmd
          if to != cell then
            previous = Some(cell)
            visited += to
          cell = to
          facing = f
      Option.when(ok && cell != p.start)((out.toVector, cell))
    def once(fresh: Boolean): Option[Board] =
      val start = (rng.nextInt(size), rng.nextInt(size))
      val p0 = Puzzle(size, start, startFacing(commands, rng), start, None, randomCells(size, walls, Set(start), rng))
      program(p0, fresh).map((prog, end) => Board(Task.Stop, p0.copy(goal = end), prog))
    (Iterator.continually(once(fresh = true)).take(Tries / 2) ++ Iterator.continually(once(fresh = false)).take(Tries / 2))
      .flatten.nextOption()
      .getOrElse(fallback(Task.Stop, size))

  // ---------- sheet builder ----------

  lazy val sheetSpec: SheetBuilder.Spec[SheetConfig, SheetPage[Board]] = SheetBuilder.Spec(
    testIdPrefix = "gr",
    presets = sheetPresets,
    encode = encodeConfig,
    decode = decodeConfig,
    title = _ => _.offline.guideRobot.printTitle,
    pagesOf = (c, n, seed, _) => sheetPages(c, n, seed),
    body = sheetBody,
    form = sheetForm,
    newLabel = _.guideRobot.newGame,
    // Answers are not a level: a preset keeps them on or off, so
    // Answers on does not make the level "Custom".
    applyPreset = (cur, preset) => preset.copy(answers = cur.answers)
  )

  /** A label of the sheet form. */
  private def form(f: Strings.GuideRobotForm => String): Strings => String = str => f(str.offline.guideRobot.form)

  private def commandsLabel(k: Commands): Strings => String = k match
    case Commands.Arrows => form(_.arrows)
    case Commands.Turns  => form(_.turns)

  /** The board side in mm of one answer, and the answers in a row. */
  private val AnswerMm = 36
  private val AnswerColumns = 4

  /** The commands to use, above each board: a printed sheet must say it. */
  private def key(commands: Commands): HtmlElement =
    div(
      cls := "robot-print-key",
      commands match
        case Commands.Arrows => "↑ ↓ ← →"
        case Commands.Turns  => child.text <-- s(form(f => s"↑ ${f.keyForward} · ↺ ${f.keyLeft} · ↻ ${f.keyRight}"))
    )

  /** One board, `mm` wide. A Stop board hides where the program stops,
    * except in its answer (`showEnd`), which marks that cell. */
  private def board(b: Board, commands: Commands, mm: Int, showEnd: Boolean): HtmlElement =
    val p = b.puzzle
    val n = p.size
    val stop = b.task == Task.Stop
    div(
      cls := "robot-print-board",
      styleAttr := s"--robot-size: $n; " + SheetBuilder.boardStyle(mm, n, 0.6),
      for r <- 0 until n; c <- 0 until n yield
        val cell = (r, c)
        val end = stop && showEnd && cell == p.goal
        div(
          cls := "robot-cell robot-print-cell",
          cls("robot-cell--wall") := p.walls.contains(cell),
          cls("robot-answer-end") := end,
          if end then Seq(span("✕"))
          // A Stop board shows no flag: where it stops is the question.
          else GuideRobot.cellBody(p, cell, cell == p.start, p.startFacing, showStar = true, commands == Commands.Turns, showGoal = !stop)
        )
    )

  private def item(c: SheetConfig, b: Board): HtmlElement =
    div(
      cls := s"robot-print-item robot-print-item--${b.task.toString.toLowerCase}",
      key(c.commands),
      board(b, c.commands, c.perPage.boardMm, showEnd = false),
      div(
        cls := "robot-print-write",
        b.task match
          case Task.Write =>
            Seq(
              span(cls := "robot-print-write__label", child.text <-- s(_.offline.guideRobot.writeLabel)),
              // Boxes: the shortest program and two spares.
              div(cls := "robot-print-write__boxes", (0 until b.program.size + 2).map(_ => span(cls := "robot-print-box")))
            )
          case Task.Stop =>
            Seq(
              div(cls := "robot-print-program", b.program.map(cmd => span(cls := "robot-print-cmd", cmd.arrow))),
              span(cls := "robot-print-stop", child.text <-- s(form(_.stopLabel)))
            )
      )
    )

  def sheetBody(c: SheetConfig, page: SheetPage[Board]): HtmlElement =
    page match
      case SheetPage.Puzzles(bs) =>
        div(cls := s"robot-print-sheet robot-print-sheet--pp${c.perPage.n}", bs.map(item(c, _)))
      case SheetPage.Answers(entries) =>
        SheetBuilder.answersBody(entries, AnswerColumns) { b =>
          div(
            cls := "robot-answer",
            board(b, c.commands, AnswerMm, showEnd = true),
            when(b.task == Task.Write)(div(cls := "robot-answer-program", b.program.map(_.arrow).mkString(" ")))
          )
        }

  /** The form rows: tasks, boards per page, size, commands, walls, star,
    * program length, answers. */
  private def sheetForm(config: Var[SheetConfig]): HtmlElement =
    val c = config.signal
    SheetBuilder.form(
      SheetBuilder.formRow(form(_.tasks), div(
        cls := "sb-chips",
        List((Task.Write, form(_.taskWrite)), (Task.Stop, form(_.taskStop))).map { (t, label) =>
          SheetBuilder.chip(s"gr-task-${t.toString.toLowerCase}", c.map(_.tasks(t)), s(label), () => config.update(_.withTask(t)))
        }
      )),
      SheetBuilder.formRow(form(_.perPage), SheetBuilder.pills(
        "gr-per-page", c.map(_.perPage),
        PerPage.values.toList.map(p => (p, p.n.toString, Val(p.n.toString))),
        p => config.update(_.copy(perPage = p)))),
      SheetBuilder.formRow(form(_.size),
        SheetBuilder.fieldStepper(config, "gr-size", _.size, _ => MinSize, _ => MaxSize, (k, v) => k.withSize(v))),
      SheetBuilder.formRow(form(_.commands), SheetBuilder.pills(
        "gr-commands", c.map(_.commands),
        Commands.values.toList.map(k => (k, k.toString.toLowerCase, s(commandsLabel(k)))),
        k => config.update(_.withCommands(k)))),
      SheetBuilder.formRow(form(_.walls),
        SheetBuilder.fieldStepper(config, "gr-walls", _.walls, _ => 0, k => maxWalls(k.size), (k, v) => k.withWalls(v))),
      SheetBuilder.flag(config, "gr-star", form(_.star), _.star, k => k.withStar(!k.star)),
      SheetBuilder.formRow(form(_.length),
        SheetBuilder.fieldStepper(config, "gr-length", _.length, _ => MinLength, k => maxLength(k.size, k.commands, k.star), (k, v) => k.withLength(v))),
      SheetBuilder.flag(config, "gr-answers", _.printable.answers, _.answers, k => k.copy(answers = !k.answers))
    )
