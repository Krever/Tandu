package tandu.tools

import com.raquo.laminar.api.L.*
import tandu.i18n.Strings
import tandu.ui.SheetBuilder

/** Quick paper printing: blank, lined, squared or handwriting sheets on the
  * sheet builder, for the parent who needs squared paper now, with no book.
  * The recipe is in the URL: `/tool/paper/<token>` (see [[PaperSheet]]). */
object Paper extends Tool:
  val id = "paper"
  val glyph = "📄"
  def name(s: Strings): String = s.workbook.paperName
  def description(s: Strings): String = s.workbook.paperDescription

  def render(): HtmlElement =
    SheetBuilder.printPage(PaperSheet.sheetSpec, SheetBuilder.PrintRoute.Tool(id), div())
