package tandu.workbook

import com.raquo.laminar.api.L.*
import org.scalajs.dom
import tandu.activities.{Battleships, DotToDotSheet, GuideRobotSheet, LetterTracingSheet, MathSheet, Maze, SeekAndFind, SudokuSheet, WordSearchSheet, WordSheet}
import tandu.i18n.{Lang, Strings}
import tandu.ui.SheetBuilder

import scala.scalajs.js
import scala.util.{Random, Try}

/** The workbook model: a recipe is a list of (page source, count) rows plus
  * book-level options (cover page, kid's name). Re-rendering the same recipe
  * always yields *fresh* puzzles — the regeneration loop is the point: the
  * book never runs out.
  */
object Workbook:

  /** One row of the composition list: print `count` pages of `sourceId`.
    * `params` holds the row's own settings for a source that has
    * [[Settings]] (an opaque token that only the source reads). None means
    * the source's default. */
  final case class Row(sourceId: String, count: Int, params: Option[String] = None)

  /** `name` and `coverEmoji` are the book's identity — they label it on the
    * books list and, when the cover page is on, land on the cover too. `id`
    * is the stable handle: the list is positional, but URLs, autosave and
    * share-dedup must survive a book's slot shifting (a deletion elsewhere,
    * an import), so they key off the id rather than the index. */
  final case class Recipe(
      id: String,
      rows: Vector[Row],
      cover: Boolean,
      name: String,
      coverEmoji: String
  )

  /** A fresh book id. 64 random bits, lowercase hex — unique enough for a
    * device-local list, and URL-safe with no escaping. */
  def freshId(): String = java.lang.Long.toHexString(Random.nextLong())

  /** Identity pictures offered alongside the name; one is drawn at random for
    * a fresh book. Kept modest in size on the printed cover — raster emoji
    * look bad rendered large. */
  val coverEmojis: Vector[String] =
    Vector("🦊", "🐰", "🦄", "🚀", "🐬", "🦖", "⭐", "🌈", "🐱", "⚽")

  def freshRecipe(rows: Vector[Row] = Vector.empty, name: String = ""): Recipe =
    Recipe(freshId(), rows, cover = true, name = name, coverEmoji = coverEmojis(Random.nextInt(coverEmojis.size)))

  // ---------- page sources ----------

  /** Everything a render needs besides the source itself. */
  final case class Ctx(lang: Lang, rng: Random)

  /** Settings that a parent can change per row, edited with the source's
    * own form. The token is opaque to the workbook: it is saved, shared and
    * handed back to the source unchanged.
    *   - `summary`: the short label on the row line (for example "Easy").
    *   - `title`: the print-sheet title, which can depend on the settings.
    *   - `pages`: all page bodies of a row at once, so the source can plan
    *     across them (Seek & Find: themes in rounds).
    *   - `editor`: the form with a live preview; `token` is a two-way view
    *     of the row's settings. */
  final case class Settings(
      default: String,
      summary: String => Strings => String,
      title: String => Strings => String,
      pages: (String, Int, Lang, Random) => Seq[HtmlElement],
      editor: Var[String] => HtmlElement
  )

  /** One concrete page variant within a kind: the variant-chip label, the
    * print-sheet title, and a generator producing one A4 page body. */
  final case class Source(
      id: String,
      variantLabel: Strings => String,
      printTitle: Strings => String,
      render: Ctx => HtmlElement,
      settings: Option[Settings] = None
  ):
    /** The token a row uses: its own, or the default. */
    def paramsOf(row: Row): String = settings.fold("")(st => row.params.getOrElse(st.default))

    /** The print-sheet title for a row. */
    def titleOf(row: Row): Strings => String = settings.fold(printTitle)(_.title(paramsOf(row)))

  /** A source whose rows have the settings of a print page made with the
    * sheet builder: the same form, pages and title as the print page. The
    * default settings (of a row without settings) are `default`, or the
    * first preset; `summary` labels a row. */
  private def sheetSource[C, P](
      id: String,
      name: Strings => String,
      spec: SheetBuilder.Spec[C, P],
      summary: String => Strings => String,
      default: Option[C] = None
  ): Source =
    val defaultConfig = default.getOrElse(spec.presets.head.config)
    val token = spec.encode(defaultConfig)
    val pages: (String, Int, Lang, Random) => Seq[HtmlElement] = SheetBuilder.workbookPages(spec, _, _, _, _)
    Source(id, name, spec.title(defaultConfig),
      ctx => pages(token, 1, ctx.lang, ctx.rng).head,
      settings = Some(Settings(
        default = token,
        summary = summary,
        title = token => spec.title(spec.decode(token)),
        pages = pages,
        editor = SheetBuilder.embedded(spec, _)
      )))

  /** One kind of page — the unit a parent picks. A row stores a concrete
    * variant (Source) but is presented as its kind, with the variant
    * switchable in place: parents don't know which difficulty fits until
    * they've seen the preview. */
  final case class Group(
      id: String,
      glyph: String,
      tint: String,
      name: Strings => String,
      sources: List[Source]
  )

  /** The catalog, roughly youngest-first: pre-reader pages, then literacy- and
    * number-gated worksheets, then the 2-player extras. (Coloring pages are
    * deliberately absent: DotToDot.coloringSheetBody exists but the outlines
    * aren't good enough yet — revisit before surfacing.) */
  val groups: List[Group] = List(
    // One source with its own form (the print page's form).
    Group("letter-tracing", "✍️", "peach", _.letterTracing.name, List(
      sheetSource("letter-tracing", _.letterTracing.name, LetterTracingSheet.sheetSpec, LetterTracingSheet.tokenSummary)
    )),
    // A row without settings (saved before the form) keeps the sheet of
    // that time: up to 45 dots, 2 per page (an explicit config, because
    // Hard is now the scene).
    Group("dot-to-dot", "✏️", "sky", _.dotToDot.name, List(
      sheetSource("dot-to-dot", _.dotToDot.name, DotToDotSheet.sheetSpec, DotToDotSheet.tokenSummary,
        default = Some(DotToDotSheet.legacyConfig))
    )),
    // One source with its own form (the print page's form): find or count,
    // themes, crowd, layout. Rows keep their settings in `params`.
    Group("seek-and-find", "👀", "vermilion", _.seekAndFind.name, List(
      sheetSource("seek-and-find", _.seekAndFind.name, SeekAndFind.sheetSpec, SeekAndFind.tokenSummary)
    )),
    // One source with its own form (the print page's form): size, symbols,
    // difficulty, puzzles per page, answers. Rows keep their settings in
    // `params`.
    Group("sudoku", "#", "plum", _.sudoku.name, List(
      sheetSource("sudoku", _.sudoku.name, SudokuSheet.sheetSpec, SudokuSheet.tokenSummary)
    )),
    // One source with its own form (the print page's form): size, loops,
    // mazes per page. Rows keep their settings in `params`.
    Group("maze", "🐭", "peach", _.maze.name, List(
      sheetSource("maze", _.maze.name, Maze.sheetSpec, Maze.tokenSummary)
    )),
    // The doc's "occasional variety page" — write-the-program robot sheets.
    // One source with its own form (the print page's form): tasks, boards
    // per page, size, commands, walls, star, program length, answers. Rows
    // keep their settings in `params`.
    Group("guide-robot", "🤖", "olive", _.guideRobot.name, List(
      sheetSource("guide-robot", _.guideRobot.name, GuideRobotSheet.sheetSpec, GuideRobotSheet.tokenSummary)
    )),
    // One source with its own form (the print page's form): page types,
    // numbers up to, crossing ten, pictures, answers. Rows keep their
    // settings in `params`.
    Group("math", "➕", "mustard", _.mathPractice.name, List(
      sheetSource("math", _.mathPractice.name, MathSheet.sheetSpec, MathSheet.tokenSummary)
    )),
    // One source with its own form (the print page's form): page types,
    // word length, capitals, mix, answers. Rows keep their settings in
    // `params`.
    Group("word-builder", "🔤", "teal", _.wordBuilder.name, List(
      sheetSource("word-builder", _.wordBuilder.name, WordSheet.sheetSpec, WordSheet.tokenSummary)
    )),
    // One source with its own form (the print page's form): puzzles per
    // page, size, words, directions, answers. Rows keep their settings in
    // `params`.
    Group("word-search", "🔎", "teal", _.wordSearch.name, List(
      sheetSource("word-search", _.wordSearch.name, WordSearchSheet.sheetSpec, WordSearchSheet.tokenSummary)
    )),
    // 2-player extras for the shared/travel book.
    Group("tic-tac-toe-grids", "⭕", "olive", _.ticTacToe.name, List(
      Source("tic-tac-toe-grids", _.ticTacToe.classic.name, _.ticTacToe.name,
        _ => ticTacToeSheetBody()),
      Source("gomoku-grids", _.ticTacToe.gomoku.name, _.ticTacToe.name,
        _ => gomokuSheetBody())
    )),
    Group("battleships", "⊕", "vermilion", _.battleships.name, List(
      Source("battleships", _.battleships.name, _.offline.battleships.printTitle,
        _ => Battleships.printSheetBody())
    )),
    // Generic paper — drawing, free writing, own sums. No generator at all.
    Group("paper", "📄", "sky", _.workbook.paperName, List(
      Source("paper-blank", _.workbook.paperBlank, _.workbook.paperName, _ => paperSheetBody("blank")),
      Source("paper-lined", _.workbook.paperLined, _.workbook.paperName, _ => paperSheetBody("lined")),
      Source("paper-squared", _.workbook.paperSquared, _.workbook.paperName, _ => paperSheetBody("squared"))
    ))
  )

  /** Resolve a stored source id to its kind and variant. */
  def byId(id: String): Option[(Group, Source)] =
    groups.iterator.flatMap(g => g.sources.find(_.id == id).map(g -> _)).nextOption()

  /** A page of blank tic-tac-toe boards — canonical travel-book filler. Pure
    * markup, no generation. Games are seconds long, so the page packs twenty. */
  private def ticTacToeSheetBody(): HtmlElement =
    div(
      cls := "wbk-ttt-sheet",
      (0 until 20).map(_ =>
        div(cls := "wbk-ttt-board", (0 until 9).map(_ => div(cls := "wbk-ttt-cell")))
      )
    )

  /** Two blank 10×10 gomoku boards — five in a row, the bigger sibling the
    * in-app tic-tac-toe graduates to. */
  private def gomokuSheetBody(): HtmlElement =
    div(
      cls := "wbk-gomoku-sheet",
      (0 until 2).map(_ =>
        div(cls := "wbk-gomoku-board", (0 until 100).map(_ => div(cls := "wbk-gomoku-cell")))
      )
    )

  // Paper geometry in mm: 10 mm ruling, 5 mm squares (the school-notebook
  // standards). SVG strokes, not CSS backgrounds, because browsers skip
  // backgrounds when printing by default. The SVG has no viewBox: the
  // lengths are true mm, and the sheet is as wide as its frame (190 mm on
  // a printed page, less in a preview or a catalog thumbnail). The lines
  // across use the full width; the SVG clips the lines that run past it.
  private val PaperW = 190
  private val PaperH = 235

  /** Public: the Paper tool prints the same sheets outside any book. */
  def paperSheetBody(kind: String): HtmlElement =
    div(
      cls := s"wbk-paper wbk-paper--$kind",
      kind match
        case "blank" => emptyNode
        case "lined" =>
          svg.svg(
            svg.cls := "wbk-paper-svg",
            (1 until PaperH / 10).map(i => paperLine("0", s"${i * 10}mm", "100%", s"${i * 10}mm"))
          )
        case _ =>
          svg.svg(
            svg.cls := "wbk-paper-svg",
            (0 to PaperH / 5).map(i => paperLine("0", s"${i * 5}mm", "100%", s"${i * 5}mm")) ++
              (0 to PaperW / 5).map(i => paperLine(s"${i * 5}mm", "0", s"${i * 5}mm", "100%"))
          )
    )

  private def paperLine(x1: String, y1: String, x2: String, y2: String): SvgElement =
    svg.line(svg.cls := "wbk-paper-line", svg.x1 := x1, svg.y1 := y1, svg.x2 := x2, svg.y2 := y2)

  // ---------- presets ----------

  /** A built-in starting point: age bands and scenario packs share one chip
    * mechanism. Rows only — cover settings belong to the parent's recipe. */
  final case class Preset(id: String, name: Strings => String, rows: Vector[Row])

  /** A one-page row of a source with settings, with the given token. */
  private def settingsRow(sourceId: String, token: String): Row = Row(sourceId, 1, Some(token))

  private def seekRow(token: String): Row = settingsRow("seek-and-find", token)

  /** A one-page Sudoku row with the sheet of an old Sudoku source id. */
  private def sudokuRow(oldId: String): Row = settingsRow("sudoku", SudokuSheet.legacyTokens(oldId))

  /** A one-page Word Search row with the settings of a preset. */
  private def wordSearchRow(presetId: String): Row = settingsRow("word-search", WordSearchSheet.presetToken(presetId))

  /** A one-page Math row with the settings of a preset. */
  private def mathRow(presetId: String): Row = settingsRow("math", MathSheet.presetToken(presetId))
  private def wordBuilderRow(presetId: String): Row = settingsRow("word-builder", WordSheet.presetToken(presetId))
  private def dotRow(presetId: String): Row = settingsRow("dot-to-dot", DotToDotSheet.presetToken(presetId))
  private def letterTracingRow(presetId: String): Row = settingsRow("letter-tracing", LetterTracingSheet.presetToken(presetId))

  /** A one-page Maze row with the settings of a preset. */
  private def mazeRow(presetId: String): Row = settingsRow("maze", Maze.presetToken(presetId))

  val presets: List[Preset] = List(
    // Pre-readers: pictures, pens and counting; no word puzzles yet.
    Preset("age-4-5", _.workbook.age45, Vector(
      letterTracingRow("easy"),
      dotRow("easy"),
      seekRow(SeekAndFind.presetToken("easy")),
      seekRow(SeekAndFind.countSheetToken),
      sudokuRow("sudoku-emoji4"),
      mathRow("easy"),
      mazeRow("easy")
    )),
    // Early readers: word builder and word search join in.
    Preset("age-6-7", _.workbook.age67, Vector(
      dotRow("medium"),
      letterTracingRow("medium"),
      seekRow(SeekAndFind.presetToken("medium")),
      sudokuRow("sudoku-emoji6"),
      wordBuilderRow("easy"),
      wordSearchRow("easy"),
      mathRow("medium"),
      mazeRow("medium"),
      settingsRow("guide-robot", GuideRobotSheet.presetToken("easy"))
    )),
    // Confident readers: mid/hard everything.
    Preset("age-8", _.workbook.age8plus, Vector(
      sudokuRow("sudoku-medium"),
      sudokuRow("sudoku-hard"),
      mazeRow("hard"),
      wordSearchRow("medium"),
      wordSearchRow("hard"),
      mathRow("hard"),
      wordBuilderRow("medium"),
      seekRow(SeekAndFind.presetToken("hard")),
      settingsRow("guide-robot", GuideRobotSheet.presetToken("medium"))
    )),
    // The whole book is understood as shared — game grids belong here.
    Preset("travel", _.workbook.travel, Vector(
      Row("tic-tac-toe-grids", 1),
      mazeRow("easy"),
      sudokuRow("sudoku-emoji6"),
      dotRow("medium"),
      seekRow(SeekAndFind.presetToken("medium")),
      wordSearchRow("easy"),
      mathRow("medium")
    )),
    Preset("math-boost", _.workbook.mathBoost, Vector(
      mathRow("easy"),
      mathRow("medium"),
      mathRow("hard"),
      seekRow(SeekAndFind.countSheetToken),
      sudokuRow("sudoku-emoji6"),
      sudokuRow("sudoku-easy")
    )),
    // Doubles as "empty the book" via the replace-with-preset panel.
    Preset("empty", _.workbook.emptyPreset, Vector.empty)
  )

  // ---------- persistence codec ----------

  /** Hand-rolled JSON via the host's JSON object — no library needed for one
    * small shape. Unknown source ids are dropped on read so a stored book
    * survives catalog changes. */
  object Codec:
    private def rowsToJs(rows: Vector[Row]): js.Array[js.Dynamic] =
      js.Array(rows.map { r =>
        val d = js.Dynamic.literal(s = r.sourceId, c = r.count)
        r.params.foreach(p => d.updateDynamic("p")(p))
        d
      }*)

    /** Old source ids of Seek & Find, Maze, Sudoku, Word Search, Guide
      * Robot, Math, Read & Spell and Letter Tracing, mapped to (new source id, settings token of the same sheet). Books saved before
      * these kinds got their forms keep their pages. */
    private val legacyRows: Map[String, (String, String)] =
      presetRows("seek-and-find", SeekAndFind.sheetSpec) +
        ("seek-and-find-count" -> ("seek-and-find", SeekAndFind.countSheetToken)) ++
        presetRows("maze", Maze.sheetSpec) ++
        SudokuSheet.legacyTokens.map((id, token) => id -> ("sudoku", token)) ++
        presetRows("word-search", WordSearchSheet.sheetSpec) ++
        presetRows("guide-robot", GuideRobotSheet.sheetSpec) ++
        presetRows("math", MathSheet.sheetSpec) ++
        presetRows("word-builder", WordSheet.sheetSpec) ++
        LetterTracingSheet.legacyTokens.map((id, token) => id -> ("letter-tracing", token))

    /** The old `<kind>-easy|medium|hard` source ids of a kind, mapped to
      * the kind and the token of the preset of the same name. */
    private def presetRows[C](kind: String, spec: SheetBuilder.Spec[C, ?]): Map[String, (String, String)] =
      List("easy", "medium", "hard").map(p => s"$kind-$p" -> (kind, SheetBuilder.presetToken(spec, p))).toMap

    private def migrate(row: Row): Row =
      legacyRows.get(row.sourceId).fold(row)((id, token) => row.copy(sourceId = id, params = Some(token)))

    private def recipeToJs(r: Recipe): js.Dynamic =
      js.Dynamic.literal(id = r.id, cover = r.cover, name = r.name, emoji = r.coverEmoji, rows = rowsToJs(r.rows))

    private def recipeFromJs(d: js.Dynamic): Recipe =
      val rows = d.rows.asInstanceOf[js.Array[js.Dynamic]].toVector
        .map(row => Row(row.s.asInstanceOf[String], row.c.asInstanceOf[Int], row.p.asInstanceOf[js.UndefOr[String]].toOption))
        .map(migrate)
        .filter(row => byId(row.sourceId).isDefined && row.count > 0)
      // Books stored before ids existed (or hand-edited) get one on read, so a
      // pre-id library keeps working — it's saved back with ids on next edit.
      val id = d.id.asInstanceOf[js.UndefOr[String]].toOption.filter(_.nonEmpty).getOrElse(freshId())
      Recipe(
        id,
        rows,
        cover = d.cover.asInstanceOf[Boolean],
        name = d.name.asInstanceOf[String],
        coverEmoji = d.emoji.asInstanceOf[String]
      )

    def booksToJson(books: Vector[Recipe]): String =
      js.JSON.stringify(js.Array(books.map(recipeToJs)*))

    def booksFromJson(json: String): Vector[Recipe] =
      Try {
        js.JSON.parse(json).asInstanceOf[js.Array[js.Dynamic]].toVector.map(recipeFromJs)
      }.getOrElse(Vector.empty)

    // A recipe as a URL-safe share payload: JSON → percent-encoding (keeps
    // btoa happy with emoji/diacritics) → base64url. Small enough that the
    // whole book travels in the link — no backend, works for "send grandma
    // a ready-to-print book".
    def recipeToShare(r: Recipe): String =
      val json = js.JSON.stringify(recipeToJs(r))
      dom.window.btoa(js.URIUtils.encodeURIComponent(json))
        .replace('+', '-').replace('/', '_').replace("=", "")

    def recipeFromShare(payload: String): Option[Recipe] =
      Try {
        val b64 = payload.replace('-', '+').replace('_', '/')
        val padded = b64 + "=" * ((4 - b64.length % 4) % 4)
        val json = js.URIUtils.decodeURIComponent(dom.window.atob(padded))
        recipeFromJs(js.JSON.parse(json).asInstanceOf[js.Dynamic])
      }.toOption
