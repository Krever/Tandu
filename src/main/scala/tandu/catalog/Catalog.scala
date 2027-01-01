package tandu.catalog

import com.raquo.laminar.api.L.*
import tandu.Page
import tandu.activities.{BattleshipsSheet, CategoriesSheet, DotToDotSheet, FourInARowSheet, GuideRobotSheet, LetterTracingSheet, MathSheet, Maze, MemorySheet, Registry, SeekAndFind, SudokuSheet, TicTacToeSheet, WordSearchSheet, WordSheet}
import tandu.i18n.{Lang, Strings}
import tandu.tools.PaperSheet
import tandu.prints.{DotsAndBoxesSheet, PaperSoccerSheet, RollAndDrawSheet}
import tandu.ui.{Pictures, Printable, RulesCard, SheetBuilder}
import tandu.workbook.Workbook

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
    /** The sheet panel of the activity; None when the activity has none. */
    def open: Option[Page]
    /** The workbook row with this recipe; None when the workbook has no
      * source for it. */
    def row: Option[Workbook.Row]

  /** A page of a sheet builder: a recipe token of `spec`. Open goes to the
    * sheet panel at `route` with the token; the workbook row (of the
    * workbook source `sourceId`; None when the workbook has no source for
    * the activity) has the token too. */
  final case class Sheet[C, P](route: SheetBuilder.PrintRoute, sourceId: Option[String], spec: SheetBuilder.Spec[C, P], token: String,
      waitFont: Boolean = false) extends Source:
    /** The activity id (or the tool id) of the print page. */
    def activityId: String = route.id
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
    def open: Option[Page] = Some(route.pageOf(token))
    def row: Option[Workbook.Row] = sourceId.map(Workbook.Row(_, 1, Some(token)))

  /** What a page is for: a worksheet to do on paper (paper to write on
    * included), or material to cut out or to play a game with. */
  enum Kind:
    case Worksheet, ToPlay

  /** The filter chips of the catalog. `key` is the stored value and the
    * test id suffix. */
  enum Filter(val key: String):
    case All extends Filter("all")
    case Worksheets extends Filter("worksheets")
    case ToPlay extends Filter("play")

    def shows(k: Kind): Boolean = this match
      case All        => true
      case Worksheets => k == Kind.Worksheet
      case ToPlay     => k == Kind.ToPlay

  object Filter:
    /** The filter of a stored key; an unknown key gives All. */
    def decode(key: String): Filter = values.find(_.key == key).getOrElse(All)

  /** One example. `groupId` is the activity id (or "paper" for the Paper
    * tool); `level` is a small tag such as "Medium". */
  final case class Entry(key: String, groupId: String, name: Strings => String, level: Option[Strings => String], source: Source,
      kind: Kind = Kind.Worksheet):
    /** From the key, not from the number: a new entry does not change the
      * pages of the other entries. */
    def seed: Long = key.hashCode.toLong
    /** The whole printable page (title, body and footer). */
    def page(lang: Lang): HtmlElement = Printable.render(title = source.title, body = source.body(lang, seed))

  /** The header of a group of entries. */
  final case class Group(id: String, glyph: String, tint: String, name: Strings => String)

  // ---------- helpers ----------

  /** One sheet builder activity (or tool): the panel id and route, the
    * workbook source (None when the workbook has no source for it), the
    * spec, and the "How to play" part of its panel (None when it has
    * none). */
  final case class SheetKind[C, P](route: SheetBuilder.PrintRoute, sourceId: Option[String], spec: SheetBuilder.Spec[C, P],
      waitFont: Boolean = false, intro: Option[() => HtmlElement] = None):
    def activityId: String = route.id

    def preset(presetId: String): SheetBuilder.Preset[C] = spec.presets.find(_.presetId == presetId).get

    /** The token of the recipe of `token` (unknown parts dropped); for an
      * empty token, the token of the first preset (the panel's default). */
    def canonical(token: String): String =
      spec.encode(if token.isEmpty then spec.presets.head.config else spec.decode(token))

    /** The sheet panel parts, from a URL segment. */
    def panel(segment: String): SheetBuilder.Panel = SheetBuilder.panel(spec, segment)

    /** An entry from a preset, changed by `tweak`. With `tag`, the preset
      * name is the level tag. */
    def entry(key: String, name: Strings => String, presetId: String, tag: Boolean = true)(tweak: C => C): Entry =
      val p = preset(presetId)
      Entry(key, activityId, name, Option.when(tag)(p.name), Sheet(route, sourceId, spec, spec.encode(tweak(p.config)), waitFont))

    /** An entry from a token, without a level tag. */
    def token(key: String, name: Strings => String, token: String): Entry =
      Entry(key, activityId, name, None, Sheet(route, sourceId, spec, token, waitFont))

  /** The sheet kind of the print page of an activity, with the rules card
    * of `rules` as its "How to play". */
  private def activity[C, P](id: String, sourceId: Option[String], spec: SheetBuilder.Spec[C, P], waitFont: Boolean = false,
      rules: Option[Strings => Strings.Rules] = None): SheetKind[C, P] =
    SheetKind(SheetBuilder.PrintRoute.Activity(id), sourceId, spec, waitFont,
      rules.map(r => () => RulesCard.render(List(RulesCard.fromRules(r)))))

  // ---------- the entries ----------

  private val letters = activity("letter-tracing", Some("letter-tracing"), LetterTracingSheet.sheetSpec)
  private val seek = activity("seek-and-find", Some("seek-and-find"), SeekAndFind.sheetSpec, rules = Some(_.offline.seekAndFind.rules))
  private val sudoku = activity("sudoku", Some("sudoku"), SudokuSheet.sheetSpec, rules = Some(_.offline.sudoku.rules))
  private val maze = activity("maze", Some("maze"), Maze.sheetSpec, rules = Some(_.offline.maze.rules))
  private val robot = activity("guide-robot", Some("guide-robot"), GuideRobotSheet.sheetSpec, rules = Some(_.offline.guideRobot.rules))
  private val math = activity("math-practice", Some("math"), MathSheet.sheetSpec)
  private val word = activity("word-builder", Some("word-builder"), WordSheet.sheetSpec)
  /** Memory is not in the workbook: its catalog card has no workbook row. */
  private val memory = activity("memory", None, MemorySheet.sheetSpec, rules = Some(_.offline.memory.rules))
  private val wordSearch = activity("word-search", Some("word-search"), WordSearchSheet.sheetSpec, rules = Some(_.offline.wordSearch.rules))
  private val grids = activity("tic-tac-toe", Some("tic-tac-toe"), TicTacToeSheet.sheetSpec)
  private val fourInARow = activity("four-in-a-row", Some("four-in-a-row"), FourInARowSheet.sheetSpec,
    rules = Some(_.offline.fourInARow.rules))
  private val battleships = activity("battleships", Some("battleships"), BattleshipsSheet.sheetSpec, rules = Some(_.offline.battleships.rules))
  /** Categories is not in the workbook: its catalog card has no workbook
    * row. */
  private val categories =
    activity("categories", None, CategoriesSheet.sheetSpec).copy(intro = Some(() => tandu.activities.Categories.printIntro()))

  /** Dot-to-Dot pages are traced from the picture font on a canvas: wait
    * until it can draw, or the first trace uses another font and gives
    * other dots. */
  private val dots = activity("dot-to-dot", Some("dot-to-dot"), DotToDotSheet.sheetSpec, waitFont = true, rules = Some(_.offline.dotToDot.rules))

  /** Paper is a tool: its cards open `/tool/paper/<token>`. */
  private val paper = SheetKind(SheetBuilder.PrintRoute.Tool("paper"), Some("paper"), PaperSheet.sheetSpec)

  /** Roll and draw is only on the Print side: it has no activity. */
  private val rollAndDraw = SheetKind(SheetBuilder.PrintRoute.PrintOnly("roll-and-draw"), Some("roll-and-draw"),
    RollAndDrawSheet.sheetSpec, intro = Some(() => RulesCard.render(List(RulesCard.fromRules(_.rollAndDraw.rules)))))

  /** Dots and boxes is only on the Print side: it has no activity. */
  private val dotsAndBoxes = SheetKind(SheetBuilder.PrintRoute.PrintOnly("dots-and-boxes"), Some("dots-and-boxes"),
    DotsAndBoxesSheet.sheetSpec, intro = Some(() => RulesCard.render(List(RulesCard.fromRules(_.dotsAndBoxes.rules)))))

  /** Paper soccer is only on the Print side: it has no activity. */
  private val paperSoccer = SheetKind(SheetBuilder.PrintRoute.PrintOnly("paper-soccer"), Some("paper-soccer"),
    PaperSoccerSheet.sheetSpec, intro = Some(() => RulesCard.render(List(RulesCard.fromRules(_.paperSoccer.rules)))))

  /** The groups of the sheets that are only on the Print side, by id. */
  private val printOnlyGroups: Map[String, Group] = Map(
    "roll-and-draw" -> Group("roll-and-draw", "🎲", "plum", _.rollAndDraw.name),
    "dots-and-boxes" -> Group("dots-and-boxes", "⁘", "olive", _.dotsAndBoxes.name),
    "paper-soccer" -> Group("paper-soccer", "⚽", "sky", _.paperSoccer.name)
  )

  /** The name of a sheet that is only on the Print side, for the page
    * title. */
  def printOnlyName(id: String): Option[Strings => String] = printOnlyGroups.get(id).map(_.name)

  val entries: Vector[Entry] =
    import MathSheet.PageType as M
    import WordSheet.PageType as W
    Vector(
      letters.entry("letters", _.letterTracing.lower, "medium", tag = false)(identity),
      letters.entry("picture-words", _.letterTracing.form.pictureWords, "easy", tag = false)(_.copy(items = "", words = true)),
      dots.entry("dtd-numbers", _.catalog.numbers, "easy")(identity),
      dots.entry("dtd-scene", _.dotToDot.form.scene, "hard")(identity),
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
      // Paper to write on: the sheets of before (blank; lined, 10 mm;
      // squared, 5 mm), then handwriting rows.
      paper.token("paper-blank", _.workbook.paperBlank, PaperSheet.legacyTokens("paper-blank")),
      paper.token("paper-lined", _.workbook.paperLined, PaperSheet.legacyTokens("paper-lined")),
      paper.token("paper-squared", _.workbook.paperSquared, PaperSheet.legacyTokens("paper-squared")),
      paper.token("paper-handwriting", _.workbook.paperHandwriting,
        PaperSheet.encodeConfig(PaperSheet.SheetConfig(PaperSheet.Kind.Handwriting, PaperSheet.Size.Medium))),
      // To play with: material for games, after all worksheets.
      memory.entry("memory", _.memory.name, "medium")(identity).copy(kind = Kind.ToPlay),
      grids.token("tic-tac-toe", _.ticTacToe.name, "ttt.pp20.s10").copy(kind = Kind.ToPlay),
      grids.token("gomoku", _.ticTacToe.gomoku.name, "gomoku.pp20.s10").copy(kind = Kind.ToPlay),
      battleships.token("battleships", _.battleships.name, BattleshipsSheet.encodeConfig(BattleshipsSheet.defaultConfig)).copy(kind = Kind.ToPlay),
      categories.token("categories", _.categoriesGame.name, CategoriesSheet.encodeConfig(CategoriesSheet.defaultConfig)).copy(kind = Kind.ToPlay),
      // New entries go at the end: the numbers of a printed catalog do not
      // change.
      rollAndDraw.token("roll-monster", RollAndDrawSheet.themeOf(RollAndDrawSheet.Theme.Monster)(_).name, "monster").copy(kind = Kind.ToPlay),
      rollAndDraw.token("roll-robot", RollAndDrawSheet.themeOf(RollAndDrawSheet.Theme.Robot)(_).name, "robot").copy(kind = Kind.ToPlay),
      rollAndDraw.token("roll-alien", RollAndDrawSheet.themeOf(RollAndDrawSheet.Theme.Alien)(_).name, "alien").copy(kind = Kind.ToPlay),
      fourInARow.token("four-in-a-row", _.fourInARow.name, FourInARowSheet.encodeConfig(FourInARowSheet.defaultConfig)).copy(kind = Kind.ToPlay),
      dotsAndBoxes.token("dots-and-boxes", _.dotsAndBoxes.name, DotsAndBoxesSheet.encodeConfig(DotsAndBoxesSheet.defaultConfig))
        .copy(kind = Kind.ToPlay),
      paperSoccer.token("paper-soccer", _.paperSoccer.name, PaperSoccerSheet.encodeConfig(PaperSoccerSheet.defaultConfig))
        .copy(kind = Kind.ToPlay)
    )

  /** The sheet kinds by panel id: each activity (and Paper) with a sheet
    * panel. */
  val sheets: Map[String, SheetKind[?, ?]] =
    List(letters, seek, sudoku, maze, robot, math, word, memory, wordSearch, grids, fourInARow, battleships, categories, dots, paper, rollAndDraw, dotsAndBoxes, paperSoccer)
      .map(k => k.activityId -> k).toMap

  /** The entries with their numbers, from 1. */
  val numbered: Vector[(Int, Entry)] = entries.zipWithIndex.map((e, i) => (i + 1, e))

  /** The group header of the activity (or "paper") `id`. */
  def groupOf(id: String): Group =
    if id == "paper" then Group("paper", "📄", "sky", _.workbook.paperName)
    else if printOnlyGroups.contains(id) then printOnlyGroups(id)
    else
      val a = Registry.byId(id).get
      Group(id, a.glyph, a.tint, a.name)

  /** The groups that filter `f` shows, in the order of their first entry,
    * each with its numbered entries. The numbers do not change. */
  def groupsOf(f: Filter): Vector[(Group, Vector[(Int, Entry)])] =
    val shown = numbered.filter((_, e) => f.shows(e.kind))
    shown.map(_._2.groupId).distinct.map(id => (groupOf(id), shown.filter(_._2.groupId == id)))

  /** All groups (the filter All). */
  val groups: Vector[(Group, Vector[(Int, Entry)])] = groupsOf(Filter.All)

  // ---------- the printed catalog ----------

  /** The cells in a row of the printed catalog, and the rows on a page. */
  val RowCells = 3
  val PageRows = 3

  /** One row of the printed catalog. With `heading`, the heading of the
    * pages to play with comes above the row, so that it is never alone at
    * the bottom of a page. */
  final case class Block(heading: Boolean, cells: Vector[(Int, Entry)])

  /** One printed A4 page; the first page has the title. */
  final case class PrintPage(title: Boolean, blocks: Vector[Block])

  /** The printed catalog with filter `f`: the entries that the filter
    * shows, in rows of [[RowCells]]. Under All, the pages to play with
    * start a new row under their heading. */
  def printPages(f: Filter): Vector[PrintPage] =
    def rows(es: Vector[(Int, Entry)]): Vector[Vector[(Int, Entry)]] = es.grouped(RowCells).toVector
    val shown = numbered.filter((_, e) => f.shows(e.kind))
    val blocks =
      if f != Filter.All then rows(shown).map(Block(heading = false, _))
      else
        val (worksheets, play) = shown.partition(_._2.kind == Kind.Worksheet)
        rows(worksheets).map(Block(heading = false, _)) ++
          rows(play).zipWithIndex.map((r, i) => Block(heading = i == 0, r))
    paginate(blocks)

  /** The rows on pages: [[PageRows]] rows on a page, but only
    * `PageRows − 1` on a page that has both the title and the heading (the
    * two together take the place of about one row). */
  def paginate(blocks: Vector[Block]): Vector[PrintPage] =
    blocks.foldLeft(Vector.empty[PrintPage]) { (pages, b) =>
      pages.lastOption match
        case Some(p) =>
          val headed = b.heading || p.blocks.exists(_.heading)
          val room = if p.title && headed then PageRows - 1 else PageRows
          if p.blocks.size < room then pages.init :+ p.copy(blocks = p.blocks :+ b)
          else pages :+ PrintPage(title = false, Vector(b))
        case None => Vector(PrintPage(title = true, Vector(b)))
    }
