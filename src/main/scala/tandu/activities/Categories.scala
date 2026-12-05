package tandu.activities

import com.raquo.laminar.api.L.*
import tandu.{AppState, Kind}
import tandu.audio.Speech
import tandu.i18n.{Lang, Strings}
import tandu.tools.Timer
import tandu.ui.{Components, Mode, ModeChooser, RulesCard, SheetBuilder}
import tandu.ui.Components.s

object Categories extends Activity:
  val id = "categories"
  def name(s: Strings): String = s.categoriesGame.name
  def description(s: Strings): String = s.categoriesGame.description
  val minPlayers: Int = 2
  val maxPlayers: Int = Int.MaxValue
  override val kind: Kind = Kind.OnTheGo
  val glyph: String = "◫"
  val tint: String = "olive"

  final case class Round(prompt: String, letter: Char)

  def render(): HtmlElement =
    ModeChooser.render(id, List(
      Mode(
        id = "in-app",
        label = _.mode.inApp,
        render = () => renderInApp()
      ),
      Mode(
        id = "print",
        label = _.mode.offline,
        materials = List(_.offline.materials.printer, _.offline.materials.paperPen),
        hint = Some(_.offline.categories.curatedNote),
        render = () => renderOffline()
      )
    ))

  /** The print page: the rules card, the letter roller and the timer (for
    * the game on paper) on the screen, then the sheet builder (categories
    * and rounds). */
  private def renderOffline(): HtmlElement =
    val letterRoller = new Roller[Char]
    val letter: Var[Char] = Var(letterRoller.next(CategoryBank.lettersFor(AppState.lang.now())))

    def nextLetter(): Unit =
      letter.set(letterRoller.next(CategoryBank.lettersFor(AppState.lang.now())))

    val intro = div(
      cls := "stack-lg",
      AppState.lang.signal.changes --> (_ => nextLetter()),
      RulesCard.render(List(RulesCard.fromRules(_.offline.categories.rules))),
      div(
        cls := "cg-letter-helper",
        div(
          cls := "wa-card wa-card--letter cg-letter-helper__card",
          dataAttr("testid") := "cg-letter",
          child.text <-- letter.signal.map(_.toString)
        ),
        button(
          cls := "btn",
          dataAttr("testid") := "cg-next-letter",
          child.text <-- s(_.categoriesGame.next),
          onClick --> (_ => nextLetter())
        )
      ),
      Timer.render(180)
    )
    SheetBuilder.printPage(CategoriesSheet.sheetSpec, id, intro)

  private def renderInApp(): HtmlElement =
    val promptRoller = new Roller[String]
    val letterRoller = new Roller[Char]
    def pickRound(lang: Lang): Round =
      Round(
        promptRoller.next(CategoryBank.categoriesFor(lang)),
        letterRoller.next(CategoryBank.lettersFor(lang))
      )

    val round: Var[Round] = Var(pickRound(AppState.lang.now()))

    def next(): Unit = round.set(pickRound(AppState.lang.now()))

    val langChange = AppState.lang.signal.changes --> { lang =>
      round.set(pickRound(lang))
    }

    div(
      cls := "stack-lg",
      langChange,
      p(cls := "muted center", child.text <-- s(_.categoriesGame.hint)),
      div(
        cls := "cg-round",
        div(
          cls := "wa-card wa-card--phrase",
          child.text <-- round.signal.map(_.prompt)
        ),
        div(
          cls := "wa-card wa-card--letter",
          child.text <-- round.signal.map(_.letter.toString)
        )
      ),
      div(
        cls := "row no-print",
        styleAttr := "justify-content: center;",
        Components.speakBtn(
          round.signal.combineWith(AppState.strings).map { (r, str) =>
            s"${r.prompt} ${str.categoriesGame.startingWith} ${Speech.spokenLetter(r.letter)}"
          }
        ),
        button(
          cls := "btn btn--lg",
          child.text <-- s(_.categoriesGame.next),
          onClick --> (_ => next())
        )
      )
    )
