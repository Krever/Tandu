package tandu.ui

import com.raquo.laminar.api.L.*
import tandu.{AppState, Page, Routing, Sides}
import tandu.i18n.Strings

/** A choice at one level of an activity's URL path. The top level is usually
  * mode (in-app/paper/print/...); nested levels are typically variants
  * (classic/gomoku, easy/medium/hard). */
final case class Mode(
    id: String,
    label: Strings => String,
    description: Option[Strings => String] = None,
    materials: List[Strings => String] = Nil,
    hint: Option[Strings => String] = None,
    experimental: Boolean = false,
    testIdPrefix: String = "mode",
    render: () => HtmlElement
)

object ModeChooser:

  /** Render a chooser for an Activity page. */
  def render(
      activityId: String,
      modes: List[Mode],
      prefix: List[String] = Nil,
      heading: Strings => String = _.mode.choose
  ): HtmlElement =
    renderFor(
      modes,
      pageOf = path => Page.Activity(activityId, path),
      currentPath = Routing.router.currentPageSignal.map {
        case Page.Activity(id, p) if id == activityId => p
        case _ => Nil
      },
      prefix,
      heading
    )

  /** The modes that the chooser shows as tiles: never a print mode (the
    * print side opens a print page by its URL). When only print modes are
    * there, they stay, so that the activity is not empty. */
  def shown(modes: List[Mode]): List[Mode] =
    modes.filterNot(m => Sides.isPrintMode(m.id)) match
      case Nil  => modes
      case play => play

  /** The mode to open for the path segment at this level. A segment that
    * names a mode opens it (also a print mode). With no segment, or with a
    * segment that names no mode, the single shown mode opens; with several
    * shown modes the result is None, and the chooser shows. */
  def resolve(modes: List[Mode], segment: Option[String]): Option[Mode] =
    segment.flatMap(id => modes.find(_.id == id)).orElse:
      shown(modes) match
        case single :: Nil => Some(single)
        case _             => None

  /** Generic core. `pageOf` builds the page to push when a mode is selected;
    * `currentPath` reflects the URL's path segments for this activity. With a
    * single mode the chooser collapses to the body. */
  private def renderFor(
      modes: List[Mode],
      pageOf: List[String] => Page,
      currentPath: Signal[List[String]],
      prefix: List[String],
      heading: Strings => String
  ): HtmlElement =
    modes match
      case Nil           => div(cls := "card", "No options available.")
      case single :: Nil => bodyOnly(single)
      case _ =>
        // Distinct by mode: the path with no mode and the path that names
        // the single way to play show the same body, so a step deeper (a
        // nested chooser) does not draw the body again.
        val current: Signal[Option[Mode]] =
          currentPath.map(p => resolve(modes, p.lift(prefix.length))).distinct
        div(
          cls := "stack-lg",
          child <-- current.map {
            case None    => chooser(shown(modes), pageOf, prefix, heading)
            case Some(m) => bodyOnly(m)
          }
        )

  private def chooser(
      modes: List[Mode],
      pageOf: List[String] => Page,
      prefix: List[String],
      heading: Strings => String
  ): HtmlElement =
    sectionTag(
      cls := "stack mode-chooser",
      h2(cls := "h2", child.text <-- Components.s(heading)),
      div(
        cls := "stack",
        modes.map { m =>
          val subText: Signal[String] = AppState.strings.map { str =>
            m.description.map(_(str)).getOrElse {
              m.materials.map(_(str)) match
                case Nil  => ""
                case list => list.mkString(" · ")
            }
          }
          button(
            cls := "tile",
            dataAttr("testid") := s"${m.testIdPrefix}-${m.id}",
            div(
              cls := "stack",
              div(
                cls := "tile__name",
                span(child.text <-- AppState.strings.map(m.label)),
                if m.experimental then
                  span(cls := "tile__badge", child.text <-- Components.s(_.mode.experimentalBadge))
                else emptyNode
              ),
              child.maybe <-- subText.map(t =>
                Option.when(t.nonEmpty)(div(cls := "tile__desc", t))
              )
            ),
            div(cls := "tile__chev", "›"),
            onClick --> (_ => Routing.go(pageOf(prefix :+ m.id)))
          )
        }
      )
    )

  private def bodyOnly(m: Mode): HtmlElement =
    div(
      cls := "stack-lg",
      if m.experimental then
        Components.banner("warn", Components.s(_.mode.experimentalWarning))
      else emptyNode
      ,
      m.hint.map: hintFn =>
        p(cls := "muted center no-print", child.text <-- AppState.strings.map(hintFn))
      ,
      m.render()
    )
