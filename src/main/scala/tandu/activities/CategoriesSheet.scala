package tandu.activities

import com.raquo.laminar.api.L.*
import tandu.i18n.{Lang, Strings}
import tandu.ui.SheetBuilder
import tandu.ui.Components.s

import scala.util.Random

/** The printed Categories score sheet: one table on each A4 page. The
  * categories are down the left, then one empty column for each round
  * (the players write the letter of the round at the top), then a Score
  * column. A Total row is at the bottom. All pages of one print have the
  * same categories: each player gets a copy of the same sheet. */
object CategoriesSheet:

  /** The recipe: Basic (the core categories of the language) or Mixed
    * (random categories from the bank, from the seed), and the number of
    * rounds (letter columns). */
  final case class SheetConfig(mixed: Boolean, rounds: Int)

  val MinRounds = 2
  val MaxRounds = 5

  /** The number of categories on a sheet. */
  val CategoryCount = 10

  /** The sheet of before: the core categories and 3 rounds. */
  val defaultConfig: SheetConfig = SheetConfig(mixed = false, rounds = 3)

  // ---------- codec ----------

  /** The recipe as one URL path segment, for example `basic.r3` or
    * `mixed.r5`. */
  def encodeConfig(c: SheetConfig): String = s"${if c.mixed then "mixed" else "basic"}.r${c.rounds}"

  /** The recipe from a URL path segment. The order of tokens does not
    * matter. A bad or missing part keeps the value of [[defaultConfig]];
    * the rounds are clamped to [[MinRounds]] … [[MaxRounds]]. Other tokens
    * (for example the page count `p3`) are ignored. */
  def decodeConfig(token: String): SheetConfig =
    token.split('.').foldLeft(defaultConfig) { (c, t) =>
      if t == "basic" then c.copy(mixed = false)
      else if t == "mixed" then c.copy(mixed = true)
      else if t.startsWith("r") then
        t.drop(1).toIntOption.fold(c)(n => c.copy(rounds = SheetBuilder.clamp(n, MinRounds, MaxRounds)))
      else c
    }

  // ---------- pages ----------

  /** One page: the categories down the left. */
  final case class Sheet(categories: Vector[String])

  /** The categories of a recipe in `lang`: the core list, or
    * [[CategoryCount]] different categories of the bank in a random order
    * from the seed. */
  def categoriesOf(c: SheetConfig, seed: Long, lang: Lang): Vector[String] =
    if !c.mixed then CategoryBank.coreCategoriesFor(lang)
    else new Random(seed).shuffle(CategoryBank.categoriesFor(lang).distinct).take(CategoryCount)

  /** `n` copies of the same sheet. */
  def sheetPages(c: SheetConfig, n: Int, seed: Long, lang: Lang): IndexedSeq[Sheet] =
    val sheet = Sheet(categoriesOf(c, seed, lang))
    IndexedSeq.fill(n)(sheet)

  // ---------- body ----------

  private def label(f: Strings.CategoriesOff => String): Signal[String] = s(str => f(str.offline.categories))

  def body(c: SheetConfig, sheet: Sheet): HtmlElement =
    def letterCells(cell: () => HtmlElement): Seq[HtmlElement] = (0 until c.rounds).map(_ => cell())
    div(
      cls := "cgs-page",
      table(
        cls := s"cgs-table cgs-table--r${c.rounds}",
        thead(
          tr(
            th(cls := "cgs-th cgs-th--cat", child.text <-- label(_.categoriesLabel)),
            letterCells(() => th(cls := "cgs-th cgs-th--letter")),
            th(cls := "cgs-th cgs-th--score", child.text <-- label(_.scoresLabel))
          )
        ),
        tbody(
          sheet.categories.map { cat =>
            tr(
              cls := "cgs-row",
              td(cls := "cgs-td cgs-td--cat", cat),
              letterCells(() => td(cls := "cgs-td cgs-td--letter")),
              td(cls := "cgs-td cgs-td--score")
            )
          },
          // The letter cells of this row are empty too: the players can
          // write the points of each round there.
          tr(
            cls := "cgs-row cgs-row--total",
            td(cls := "cgs-td cgs-td--cat", child.text <-- label(_.totalLabel)),
            letterCells(() => td(cls := "cgs-td cgs-td--letter")),
            td(cls := "cgs-td cgs-td--score")
          )
        )
      )
    )

  // ---------- form ----------

  private def form(f: Strings.CategoriesForm => String): Strings => String = str => f(str.offline.categories.form)

  private def sheetForm(config: Var[SheetConfig]): HtmlElement =
    SheetBuilder.form(
      SheetBuilder.formRow(form(_.categories), SheetBuilder.pills(
        "cg-set", config.signal.map(_.mixed),
        List((false, "basic", s(form(_.basic))), (true, "mixed", s(form(_.mixed)))),
        m => config.update(_.copy(mixed = m)))),
      SheetBuilder.formRow(form(_.rounds), SheetBuilder.fieldStepper(
        config, "cg-rounds", _.rounds, _ => MinRounds, _ => MaxRounds, (c, v) => c.copy(rounds = v)))
    )

  // ---------- sheet builder ----------

  lazy val sheetSpec: SheetBuilder.Spec[SheetConfig, Sheet] = SheetBuilder.Spec(
    testIdPrefix = "cg",
    // One preset: the default recipe, with no presets row.
    presets = List(SheetBuilder.Preset("default", _.offline.categories.printTitle, defaultConfig)),
    encode = encodeConfig,
    decode = decodeConfig,
    title = _ => _.offline.categories.printTitle,
    pagesOf = sheetPages,
    body = body,
    form = sheetForm,
    newLabel = form(_.newSet),
    // The core list has no random part.
    seeded = _.mixed,
    // Only black and grey lines: no black-and-white switch.
    colour = false
  )
