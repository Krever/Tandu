package tandu.pages

import com.raquo.laminar.api.L.*
import tandu.{AppState, Kind, Page, Routing, Side, Sides}
import tandu.activities.{Activity, Players, Registry}
import tandu.ui.{Components, SuggestSpin}
import tandu.ui.Components.s

object ActivityPage:

  def render(id: String): HtmlElement =
    Registry.byId(id) match
      case Some(activity) => renderActivity(activity)
      case None =>
        div(
          cls := "app stack-lg",
          Components.header(s(_.appTitle), back = Some(Val(Page.Play))),
          div(cls := "card", "Unknown activity.")
        )

  private def renderActivity(a: Activity): HtmlElement =
    // Holds the in-flight slot-reel spin; cleared once it lands and navigates.
    val spin = Var(Option.empty[SuggestSpin.Reel])
    // The page is not mounted again when the path changes (a mode, the print
    // page), so the side follows the path.
    val page: Signal[Page] = Routing.router.currentPageSignal.map {
      case p @ Page.Activity(id, _) if id == a.id => p
      case _                                      => Page.Activity(a.id)
    }
    val onPrint: Signal[Boolean] = page.map(p => Sides.sideOf(p).contains(Side.Print)).distinct
    val printable = Sides.printable(a.id)
    div(
      cls := "app stack-lg",
      Components.header(
        s(a.name),
        back = Some(page.map(p => Sides.backOf(p).getOrElse(Page.Play))),
        glyph = Some(a.glyph),
        tint = Some(a.tint)
      ),
      // The other side of the same activity, in one quiet link.
      child <-- onPrint.map {
        case _ if !printable => emptyNode
        case true  => Components.crossLink(_.sides.alsoPlayable, Page.Activity(a.id), "also-playable")
        case false => Components.crossLink(_.sides.alsoPrintable, Page.Activity(a.id, List(Sides.PrintMode)), "also-printable")
      },
      a.render(),
      // "Suggest another" is for play; a print page has none.
      child <-- onPrint.map(if _ then emptyNode else suggestBar(spin)),
      // Last: the overlay is fixed on the screen when open, and an empty
      // first child would push the header down by a stack gap.
      SuggestSpin.overlay(spin, picked => { spin.set(None); Routing.replace(Page.Activity(picked.id)) })
    )

  /** The "give me the next one" loop control — a sticky bar docked to the bottom
    * of every activity, always one tap away as you play. Vermilion (ties it to
    * the home Suggest hero) with a shuffle glyph that reads as "another", and
    * the active filters shown beneath so the draw's scope is clear. */
  private def suggestBar(spin: Var[Option[SuggestSpin.Reel]]): HtmlElement =
    val filtersLabel: Signal[String] =
      AppState.players.signal
        .combineWith(AppState.kinds.signal)
        .combineWith(AppState.strings)
        .map { case (ps, ks, str) =>
          // Name a filter only when narrowed; all-selected is the neutral scope.
          def narrowed[A](sel: Set[A], all: Seq[A], label: A => String): Option[String] =
            if sel.size == all.size then None
            else Some(all.filter(sel.contains).map(label).mkString(", "))
          val parts = List(
            narrowed(ps, Players.values.toIndexedSeq, _.label(str)),
            narrowed(ks, Kind.values.toIndexedSeq, _.label(str))
          ).flatten
          parts.mkString(" · ")
        }
    div(
      cls := "activity-bar no-print",
      hr(cls := "activity-bar__rule"),
      button(
        cls := "activity-resuggest",
        onClick --> { _ =>
          val pool = Registry.filtered(
            AppState.players.now(),
            AppState.kinds.now(),
            AppState.favouritesOnly.now(),
            AppState.favourites.now(),
            AppState.hidden.now()
          )
          val pick = Registry.pickRandom(pool)
          spin.set(Some(SuggestSpin.build(pool, pick)))
        },
        span(
          cls := "activity-resuggest__main",
          span(cls := "activity-resuggest__chev", "›"),
          span(cls := "activity-resuggest__word", child.text <-- s(_.home.suggestAnother)),
          span(cls := "activity-resuggest__chev", "‹")
        ),
        span(
          cls := "activity-resuggest__sub",
          cls("is-hidden") <-- filtersLabel.map(_.isEmpty),
          child.text <-- filtersLabel
        )
      )
    )
