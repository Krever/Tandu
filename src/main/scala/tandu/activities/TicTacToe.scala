package tandu.activities

import com.raquo.laminar.api.L.*
import tandu.{AppState, Page, Routing}
import tandu.i18n.Strings
import tandu.ui.{Components, Mode, ModeChooser, RulesCard, SheetBuilder}
import tandu.ui.Components.s

object TicTacToe extends Activity:
  val id = "tic-tac-toe"
  def name(s: Strings): String = s.ticTacToe.name
  def description(s: Strings): String = s.ticTacToe.description
  val minPlayers: Int = 2
  val maxPlayers: Int = 2
  val glyph: String = "✕"
  val tint: String = "rose"

  enum Mark:
    case X, O
    def next: Mark = this match { case X => O; case O => X }
    def label: String = this match { case X => "X"; case O => "O" }
    def num: Int = this match { case X => 1; case O => 2 }

  final case class Variant(
      id: String,
      size: Int,
      winLen: Int,
      dense: Boolean,
      nameKey: Strings => String,
      descKey: Strings => String
  )

  val variants: List[Variant] = List(
    Variant("classic", 3, 3, dense = false, _.ticTacToe.classic.name, _.ticTacToe.classic.description),
    Variant("gomoku", 10, 5, dense = true, _.ticTacToe.gomoku.name, _.ticTacToe.gomoku.description)
  )

  private case class CellView(mark: Option[Mark], isWin: Boolean)

  private case class State(
      board: Vector[Option[Mark]],
      turn: Mark,
      winner: Option[Mark],
      winLine: Set[Int]
  ):
    def isDraw: Boolean = winner.isEmpty && board.forall(_.isDefined)
    def finished: Boolean = winner.isDefined || isDraw
    def activeMark: Option[Mark] = winner.orElse(Option.when(!isDraw)(turn))

  private object State:
    def empty(size: Int): State =
      State(Vector.fill(size * size)(None), Mark.X, None, Set.empty)

  private val Dirs: List[(Int, Int)] = List((1, 0), (0, 1), (1, 1), (1, -1))

  private def checkWin(
      board: Vector[Option[Mark]],
      size: Int,
      winLen: Int
  ): (Option[Mark], Set[Int]) =
    def at(x: Int, y: Int): Option[Mark] = board(y * size + x)
    val winning =
      for
        y <- 0 until size
        x <- 0 until size
        (dx, dy) <- Dirs
        ex = x + dx * (winLen - 1)
        ey = y + dy * (winLen - 1)
        if ex >= 0 && ex < size && ey >= 0 && ey < size
        cells = (0 until winLen).map(i => (x + dx * i, y + dy * i))
        marks = cells.map((cx, cy) => at(cx, cy))
        if marks.head.isDefined && marks.forall(_ == marks.head)
      yield (marks.head, cells.map((cx, cy) => cy * size + cx).toSet)
    winning.headOption.getOrElse((None, Set.empty))

  def render(): HtmlElement =
    ModeChooser.render(id, List(
      Mode(
        id = "in-app",
        label = _.mode.inApp,
        render = () => renderPlay()
      ),
      Mode(
        id = "paper",
        label = _.mode.offline,
        materials = List(_.offline.materials.paperPen),
        render = () => renderOffline()
      ),
      // The print page: blank Tic-tac-toe or Gomoku boards. The chooser on
      // the play side does not show it.
      Mode(
        id = "print",
        label = _.mode.offline,
        materials = List(_.offline.materials.printer, _.offline.materials.paperPen),
        render = () => SheetBuilder.printPage(TicTacToeSheet.sheetSpec, id, div())
      )
    ))

  private def renderOffline(): HtmlElement =
    div(
      cls := "stack-lg",
      RulesCard.render(List(
        RulesCard.fromRules(_.offline.ticTacToe.rules),
        RulesCard.Section(_.offline.ticTacToe.gomokuTipTitle, s => List(s.offline.ticTacToe.gomokuTip))
      ))
    )

  private def renderPlay(): HtmlElement =
    ModeChooser.render(
      activityId = id,
      prefix = List("in-app"),
      heading = _.ticTacToe.chooseVariant,
      modes = variants.map { v =>
        Mode(
          id = v.id,
          label = v.nameKey,
          description = Some(v.descKey),
          testIdPrefix = "variant",
          render = () => gameView(v)
        )
      }
    )

  private def gameView(v: Variant): HtmlElement =
    val state = Var(State.empty(v.size))

    def play(i: Int): Unit =
      val cur = state.now()
      if cur.winner.isDefined || cur.board(i).isDefined then ()
      else
        val nextBoard = cur.board.updated(i, Some(cur.turn))
        val (winner, line) = checkWin(nextBoard, v.size, v.winLen)
        state.set(State(nextBoard, cur.turn.next, winner, line))

    def reset(): Unit = state.set(State.empty(v.size))

    val labelSignal: Signal[String] =
      state.signal.combineWith(AppState.strings).map { (st, str) =>
        st.winner match
          case Some(w) => s"${Player.labelOf(w.num, str)} — ${str.ticTacToe.wins}"
          case None if st.isDraw => str.common.draw
          case None => s"${Player.labelOf(st.turn.num, str)} — ${str.ticTacToe.turn}"
      }
    val indicatorSignal: Signal[String] =
      state.signal.map(_.activeMark.map(_.label).getOrElse(""))
    val activeMark = state.signal.map(_.activeMark)
    val finished = state.signal.map(_.finished)

    val cellViews: Signal[Vector[CellView]] =
      state.signal.map { st =>
        Vector.tabulate(v.size * v.size)(i => CellView(st.board(i), st.winLine.contains(i)))
      }

    div(
      cls := "player-page stack-lg",
      cls("player-page--p1") <-- activeMark.map(_.contains(Mark.X)),
      cls("player-page--p2") <-- activeMark.map(_.contains(Mark.O)),
      div(
        cls := "center",
        div(
          cls := "player-badge",
          span(child.text <-- labelSignal),
          span(child.text <-- indicatorSignal)
        )
      ),
      div(
        cls := "board ttt-board",
        cls("board--dense") := v.dense,
        styleAttr := s"grid-template-columns: repeat(${v.size}, 1fr);",
        (0 until v.size * v.size).map: i =>
          val cv = cellViews.map(_(i)).distinct
          div(
            cls := "cell cell--btn",
            cls("cell--x") <-- cv.map(_.mark.contains(Mark.X)),
            cls("cell--o") <-- cv.map(_.mark.contains(Mark.O)),
            cls("cell--win") <-- cv.map(_.isWin),
            child.text <-- cv.map(_.mark.map(_.label).getOrElse("")),
            onClick --> (_ => play(i))
          )
      ),
      div(
        cls := "row no-print",
        styleAttr := "justify-content: center;",
        Components.ghost(s(_.ticTacToe.changeVariant), Routing.go(Page.Activity(id, List("in-app")))),
        Components.replayButton(s(_.common.playAgain), reset(), finished)
      )
    )
