package tandu.pages

import com.raquo.laminar.api.L.*
import tandu.{Page, Routing, Side}
import tandu.ui.Components
import tandu.ui.Components.s

/** The print hub: the workbook card on top, then the print catalog. The
  * catalog shows the worksheets first (Paper last among them), then the
  * pages to play with. */
object PrintPage:

  def render(): HtmlElement =
    div(
      cls := "app stack-lg",
      Components.header(
        s(_.sides.print),
        back = Some(Val(Page.Home)),
        switch = Some(Side.Print)
      ),
      workbookHero(),
      CatalogPage.body()
    )

  /** The workbook card: a paper-fan motif and a call to action, so that
    * "make a book" is the first thing on the print side. The whole card is
    * the button; the pill is an affordance, not a separate target. */
  private def workbookHero(): HtmlElement =
    button(
      cls := "workbook-hero no-print",
      span(
        cls := "workbook-hero__fan",
        aria.hidden := true,
        span(), span(), span()
      ),
      div(
        cls := "workbook-hero__body",
        div(cls := "workbook-hero__title", child.text <-- s(_.workbook.bannerTitle)),
        div(cls := "workbook-hero__desc", child.text <-- s(_.workbook.bannerSubtitle))
      ),
      span(cls := "workbook-hero__go", child.text <-- s(str => s"${str.workbook.createBook} ›")),
      onClick --> (_ => Routing.go(Page.Workbook()))
    )
