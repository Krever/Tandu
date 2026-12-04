package tandu.pages

import com.raquo.laminar.api.L.*
import tandu.{Side, Sides}
import tandu.i18n.Strings
import tandu.ui.Components
import tandu.ui.Components.s

/** Home: the wordmark, and two large cards, Play and Print. A visitor comes
  * with one of the two goals; the card narrows the app down to it. */
object HomePage:

  def render(): HtmlElement =
    div(
      cls := "app stack-lg home",
      Components.header(
        s(_.appTitle),
        back = None,
        subtitle = Some(s(_.tagline)),
        brand = true
      ),
      navTag(
        cls := "home-sides",
        sideCard(Side.Play, "🎲", "vermilion", _.sides.play, _.sides.playDesc),
        sideCard(Side.Print, "🖨️", "sky", _.sides.print, _.sides.printDesc)
      )
    )

  /** One large card: a link to the hub of the side, with a glyph, the word
    * and one line. */
  private def sideCard(side: Side, glyph: String, tint: String, word: Strings => String, line: Strings => String): HtmlElement =
    val name = side.toString.toLowerCase
    a(
      cls := s"home-side home-side--$name",
      dataAttr("testid") := s"home-$name",
      Components.linkTo(Sides.hub(side)),
      span(cls := s"home-side__glyph activity-card--$tint", aria.hidden := true, glyph),
      span(
        cls := "home-side__text",
        span(cls := "home-side__word", child.text <-- s(word)),
        span(cls := "home-side__line", child.text <-- s(line))
      ),
      span(cls := "home-side__chev", aria.hidden := true, "›")
    )
