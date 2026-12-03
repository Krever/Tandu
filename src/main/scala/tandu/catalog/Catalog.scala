package tandu.catalog

import com.raquo.laminar.api.L.*
import tandu.Page
import tandu.activities.{Categories, DotToDotSheet, GuideRobotSheet, LetterTracingSheet, MathSheet, Maze, Memory, Registry, SeekAndFind, SudokuSheet, WordSearchSheet, WordSheet}
import tandu.i18n.{Lang, Strings}
import tandu.ui.{Pictures, Printable, SheetBuilder}
import tandu.workbook.Workbook

import scala.util.Random

/** The print catalog: one example page for each kind of printable page
  * that looks different, in a fixed order. The number of an example is its
  * position (from 1). Each example has a fixed seed, so its page is the
  * same on each visit and in each print (in one app language).
  *
  * The model has no DOM: a page element is made only when [[Entry.page]]
  * is called. */
object Catalog:

  /** How an example page is made, and where its actions go. */
  sealed trait Source:
    /** The title of the printed sheet. */
    def title: Strings => String
    /** The page body from the seed, in the language `lang`. */
    def body(lang: Lang, seed: Long): HtmlElement
    /** The print page of the activity; None when the activity has none. */
    def open: Option[Page]
    /** The workbook row with this recipe; None when the workbook has no
      * source for it. */
    def row: Option[Workbook.Row]

  /** A page of a sheet builder: a recipe token of `spec`. Open goes to the
    * print page with the token; the workbook row has the token too. */
  final case class Sheet[C, P](activityId: String, sourceId: String, spec: SheetBuilder.Spec[C, P], token: String, waitFont: Boolean = false) extends Source:
    def recipe: C = spec.decode(token)
    /** The token of the decoded recipe; equal to `token` for a good token. */
    def canonical: String = spec.encode(recipe)
    /** The page model of the first page from `seed`. */
    def model(lang: Lang, seed: Long): P = spec.pagesOf(recipe, 1, seed, lang).head
    def title: Strings => String = spec.title(recipe)
    /** With `waitFont`, the page is made when the picture font can draw
      * (pages traced from the pictures on a canvas). */
    def body(lang: Lang, seed: Long): HtmlElement =
      if waitFont then Pictures.whenDrawable(spec.body(recipe, model(lang, seed)))
      else spec.body(recipe, model(lang, seed))
    def open: Option[Page] = Some(Page.Activity(activityId, List("print", token)))
    def row: Option[Workbook.Row] = Some(Workbook.Row(sourceId, 1, Some(token)))

  /** A page that is not on the sheet builder (it has no recipe). */
  final case class Fixed(
      title: Strings => String,
      draw: (Lang, Random) => HtmlElement,
      open: Option[Page],
      row: Option[Workbook.Row]
  ) extends Source:
    def body(lang: Lang, seed: Long): HtmlElement = draw(lang, new Random(seed))

  /** One example. `groupId` is the activity id (or "paper" for the Paper
    * tool); `level` is a small tag such as "Medium". */
  final case class Entry(key: String, groupId: String, name: Strings => String, level: Option[Strings => String], source: Source):
    /** From the key, not from the number: a new entry does not change the
      * pages of the other entries. */
    def seed: Long = key.hashCode.toLong
    /** The whole printable page (title, body and footer). */
    def page(lang: Lang): HtmlElement = Printable.render(title = source.title, body = source.body(lang, seed))

  /** The header of a group of entries. */
  final case class Group(id: String, glyph: String, tint: String, name: Strings => String)

  // ---------- helpers ----------

  /** The entries of one sheet builder activity. */
  private final case class Builder[C, P](activityId: String, sourceId: String, spec: SheetBuilder.Spec[C, P], waitFont: Boolean = false):
    def preset(presetId: String): SheetBuilder.Preset[C] = spec.presets.find(_.presetId == presetId).get

    /** An entry from a preset, changed by `tweak`. With `tag`, the preset
      * name is the level tag. */
    def entry(key: String, name: Strings => String, presetId: String, tag: Boolean = true)(tweak: C => C): Entry =
      val p = preset(presetId)
      Entry(key, activityId, name, Option.when(tag)(p.name), Sheet(activityId, sourceId, spec, spec.encode(tweak(p.config)), waitFont))

    /** An entry from a token, without a level tag. */
    def token(key: String, name: Strings => String, token: String): Entry =
      Entry(key, activityId, name, None, Sheet(activityId, sourceId, spec, token, waitFont))

  /** A page of a workbook source that has no settings. */
  private def workbookPage(key: String, groupId: String, name: Strings => String, sourceId: String, open: Option[Page]): Entry =
    val src = Workbook.byId(sourceId).get._2
    Entry(key, groupId, name, None,
      Fixed(src.printTitle, (lang, rng) => src.render(Workbook.Ctx(lang, rng)), open, Some(Workbook.Row(sourceId, 1))))

  private def printPage(activityId: String): Option[Page] = Some(Page.Activity(activityId, List("print")))

  // ---------- the entries ----------

  private val letters = Builder("letter-tracing", "letter-tracing", LetterTracingSheet.sheetSpec)
  private val seek = Builder("seek-and-find", "seek-and-find", SeekAndFind.sheetSpec)
  private val sudoku = Builder("sudoku", "sudoku", SudokuSheet.sheetSpec)
  private val maze = Builder("maze", "maze", Maze.sheetSpec)
  private val robot = Builder("guide-robot", "guide-robot", GuideRobotSheet.sheetSpec)
  private val math = Builder("math-practice", "math", MathSheet.sheetSpec)
  private val word = Builder("word-builder", "word-builder", WordSheet.sheetSpec)
  private val wordSearch = Builder("word-search", "word-search", WordSearchSheet.sheetSpec)

  /** Dot-to-Dot pages are traced from the picture font on a canvas: wait
    * until it can draw, or the first trace uses another font and gives
    * other dots. */
  private val dots = Builder("dot-to-dot", "dot-to-dot", DotToDotSheet.sheetSpec, waitFont = true)

  val entries: Vector[Entry] =
    import MathSheet.PageType as M
    import WordSheet.PageType as W
    Vector(
      letters.entry("letters", _.letterTracing.lower, "medium", tag = false)(identity),
      letters.entry("picture-words", _.letterTracing.form.pictureWords, "easy", tag = false)(_.copy(items = "", words = true)),
      dots.entry("dtd-numbers", _.catalog.numbers, "easy")(identity),
      dots.entry("dtd-letters", _.catalog.letters, "medium")(_.copy(labels = DotToDotSheet.Labels.Abc)),
      seek.entry("snf-find", _.offline.seekAndFind.form.taskFind, "medium")(identity),
      seek.token("snf-count", _.catalog.countCircle, SeekAndFind.countSheetToken),
      seek.token("snf-count-write", _.catalog.countWrite,
        SeekAndFind.encodeConfig(SeekAndFind.decodeConfig(SeekAndFind.countSheetToken).copy(answer = SeekAndFind.Answer.Write))),
      sudoku.entry("sudoku-shapes-4", str => s"${str.offline.sudoku.form.symbolsShapes} 4×4", "easy")(identity),
      sudoku.entry("sudoku-shapes-6", str => s"${str.offline.sudoku.form.symbolsShapes} 6×6", "medium")(identity),
      sudoku.entry("sudoku-digits-9", str => s"${str.offline.sudoku.form.symbolsDigits} 9×9", "hard")(identity),
      maze.entry("maze-square", _.offline.maze.form.shapeSquare, "medium")(_.copy(shapes = Set(Maze.Shape.Square))),
      maze.entry("maze-circle", _.offline.maze.form.shapeCircle, "medium")(_.copy(shapes = Set(Maze.Shape.Circle))),
      maze.entry("maze-hex", _.offline.maze.form.shapeHex, "medium")(_.copy(shapes = Set(Maze.Shape.Hex))),
      maze.entry("maze-big", _.offline.maze.form.shapeSquare, "hard")(_.copy(shapes = Set(Maze.Shape.Square))),
      robot.entry("robot-arrows", str => s"${str.offline.guideRobot.form.taskWrite} · ${str.offline.guideRobot.form.arrows}", "easy")(
        _.copy(tasks = Set(GuideRobotSheet.Task.Write))),
      robot.entry("robot-turns", str => s"${str.offline.guideRobot.form.taskWrite} · ${str.offline.guideRobot.form.turns}", "medium")(identity),
      robot.entry("robot-stop", _.offline.guideRobot.form.taskStop, "easy")(_.copy(tasks = Set(GuideRobotSheet.Task.Stop))),
      math.entry("math-pictures", _.mathPractice.form.practice.name, "easy")(_.copy(types = Set(M.Practice))),
      math.entry("math-sums", _.mathPractice.form.practice.name, "medium")(_.copy(types = Set(M.Practice))),
      math.entry("math-secret", _.mathPractice.form.word.name, "medium")(_.copy(types = Set(M.Word))),
      math.entry("math-pyramids", _.mathPractice.form.pyramids.name, "medium")(_.copy(types = Set(M.Pyramids))),
      math.entry("math-path", _.mathPractice.form.path.name, "medium")(_.copy(types = Set(M.Path))),
      math.entry("math-scales", _.mathPractice.form.scales.name, "medium")(_.copy(types = Set(M.Scales))),
      word.entry("word-spell", _.wordBuilder.form.spell.name, "easy")(_.copy(types = Set(W.Spell))),
      word.entry("word-read", _.wordBuilder.form.read.name, "easy")(_.copy(types = Set(W.Read))),
      word.entry("word-match", _.wordBuilder.form.matchUp.name, "easy")(_.copy(types = Set(W.Match))),
      word.entry("word-secret", _.wordBuilder.form.secret.name, "easy")(_.copy(types = Set(W.Secret))),
      word.entry("word-missing", _.wordBuilder.form.missing.name, "medium")(_.copy(types = Set(W.Missing), mix = false)),
      word.entry("word-cross", _.wordBuilder.form.cross.name, "medium")(_.copy(types = Set(W.Cross), mix = false)),
      wordSearch.entry("word-search", _.wordSearch.name, "medium")(identity),
      wordSearch.entry("word-search-big", _.wordSearch.name, "hard")(identity),
      Entry("memory", "memory", _.memory.name, None,
        Fixed(_.offline.memory.printTitle, (_, _) => Memory.printSheetBody(), printPage("memory"), None)),
      workbookPage("tic-tac-toe", "tic-tac-toe", _.ticTacToe.name, "tic-tac-toe-grids", None),
      workbookPage("gomoku", "tic-tac-toe", _.ticTacToe.gomoku.name, "gomoku-grids", None),
      workbookPage("battleships", "battleships", _.battleships.name, "battleships", printPage("battleships")),
      Entry("categories", "categories", _.categoriesGame.name, None,
        Fixed(_.offline.categories.printTitle, (lang, _) => Categories.printSheetBody(lang), printPage("categories"), None)),
      workbookPage("paper-blank", "paper", _.workbook.paperBlank, "paper-blank", Some(Page.Tool("paper"))),
      workbookPage("paper-lined", "paper", _.workbook.paperLined, "paper-lined", Some(Page.Tool("paper"))),
      workbookPage("paper-squared", "paper", _.workbook.paperSquared, "paper-squared", Some(Page.Tool("paper")))
    )

  /** The entries with their numbers, from 1. */
  val numbered: Vector[(Int, Entry)] = entries.zipWithIndex.map((e, i) => (i + 1, e))

  private def groupOf(id: String): Group =
    if id == "paper" then Group("paper", "📄", "sky", _.workbook.paperName)
    else
      val a = Registry.byId(id).get
      Group(id, a.glyph, a.tint, a.name)

  /** The groups in the order of their first entry, each with its numbered
    * entries. */
  val groups: Vector[(Group, Vector[(Int, Entry)])] =
    numbered.map(_._2.groupId).distinct.map(id => (groupOf(id), numbered.filter(_._2.groupId == id)))
