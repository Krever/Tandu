# Tic-tac-toe / Gomoku print page Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** One print page for Tic-tac-toe and Gomoku blank boards on the shared `SheetBuilder`, also used by one workbook source and by the two catalog entries.

**Architecture:** A new `TicTacToeSheet` object holds the recipe (`SheetConfig`), the codec, the board layout, the SVG page body and the form, and gives a `SheetBuilder.Spec`. `SheetBuilder` gets two small options (no presets row for a spec with fewer than two presets; no New button for a spec whose pages do not use the seed). `TicTacToe` gets a `print` mode; the workbook and the catalog use the same spec.

**Tech Stack:** Scala 3.8, Scala.js, Laminar 17, ScalaTest (Node), Playwright.

**Spec:** `docs/superpowers/specs/2026-12-04-tictactoe-print-design.md`

## Global Constraints

- No presets row on this page (user decision). Other builders do not change.
- Default recipe = Tic-tac-toe, 20 boards per page (today's workbook page).
- Tic-tac-toe boards per page: 6 / 12 / 20. Gomoku: 10×10 (two per page) or 15×15 (one per page).
- Rows that do not apply to the game are hidden; the hidden value is kept (also in the URL token and the workbook token).
- Old workbook rows: `tic-tac-toe-grids` → Tic-tac-toe 20 boards; `gomoku-grids` → Gomoku 10×10. The Travel book preset keeps its Tic-tac-toe page.
- Catalog entries stay "Tic-tac-toe" (20 boards) and "Gomoku" (10×10), kind To play, with Open › and Add to workbook. Entry keys stay `tic-tac-toe` and `gomoku` (numbers 36 and 37, seeds unchanged).
- Paper rules (mode `paper`) and the in-app game do not change.
- Strings in en, pl, es, fr, de; remove strings nothing reads. Comments in ASD-STE100.
- `-Werror`: discard asserts with `val _ = assert(...)`.

## Review Focus

1. A typed or old URL with bad parts (`/print/zzz`, `pp7`, `s99`, empty) → a valid recipe (default, or the nearest allowed number), no console error. Test: Task 2 codec tests.
2. Game switch Tic-tac-toe → Gomoku → Tic-tac-toe keeps "6 boards" in the form, the URL and a workbook row. Test: Task 2 round trip of hidden values; Task 3 e2e form test; Task 4 e2e row test.
3. Every recipe fits one A4 page in print, and the boards do not overflow the screen preview frame. Test: Task 2 layout test; Task 3 e2e per recipe.
4. A stored book with `gomoku-grids` × 3 keeps 3 pages of Gomoku 10×10. Test: Task 4 unit and e2e.
5. The Travel book preset still gives a Tic-tac-toe 20-boards row. Test: Task 4 e2e.

---

### Task 1: SheetBuilder options: no presets row, no New button

**Files:**
- Modify: `src/main/scala/tandu/ui/SheetBuilder.scala`
- Test: `src/test/scala/tandu/ui/SheetBuilderSpec.scala`

**Interfaces:**
- Produces: `SheetBuilder.showsPresets(spec: Spec[?, ?]): Boolean` (true when `spec.presets.size > 1`); `Spec.seeded: Boolean = true` (last field). `printPage` and `embedded` show the presets row only when `showsPresets`, and the New button only when `seeded`.

- [ ] **Step 1: Failing test** `showsPresets: a spec with one preset shows no presets row` — build two dummy `Spec[Int, Unit]` in the test (one preset; two presets; other fields are lambdas that are never called) and assert `!showsPresets(one)` and `showsPresets(two)`.
- [ ] **Step 2:** `sbt -batch "testOnly tandu.ui.SheetBuilderSpec"` → compile error (no `showsPresets`).
- [ ] **Step 3:** Implement `showsPresets` and `seeded`; wrap `presetPills` / `newButton` in `printPage` and `embedded` with `when(...)`.
- [ ] **Step 4:** Run the test → PASS.
- [ ] **Step 5:** Commit `sheet builder: no presets row for one preset; seeded option`.

### Task 2: TicTacToeSheet: recipe, codec, layout, body, form, strings

**Files:**
- Create: `src/main/scala/tandu/activities/TicTacToeSheet.scala`
- Modify: `src/main/scala/tandu/i18n/Strings.scala` (new `TttForm`, field `form` of `TicTacToe`, 5 languages), `styles.css` (new `tts-*` rules)
- Test: `src/test/scala/tandu/activities/TicTacToeSheetSpec.scala`

**Interfaces:**
- Consumes: Task 1 (`seeded`).
- Produces:
  - `enum Game { case TicTacToe, Gomoku }`; `final case class SheetConfig(game: Game, perPage: Int, size: Int)`
  - `val PerPageOptions = List(6, 12, 20)`, `val SizeOptions = List(10, 15)`, `val defaultConfig = SheetConfig(Game.TicTacToe, 20, 10)`
  - `encodeConfig(c): String` = `"<ttt|gomoku>.pp<perPage>.s<size>"` (all fields, also the hidden one), e.g. `ttt.pp20.s10`, `gomoku.pp20.s15`
  - `decodeConfig(token: String): SheetConfig` — any order; unknown parts ignored; start from `defaultConfig`; numbers snap to the nearest allowed value (tie → smaller)
  - `final case class Layout(cols: Int, rows: Int, side: Double, gap: Double)`; `layout(c): Layout`; `val AreaWidthMm = 190.0`, `val AreaHeightMm = 230.0`
  - `val legacyTokens: Map[String, String]` = `tic-tac-toe-grids` → `ttt.pp20.s10`, `gomoku-grids` → `gomoku.pp20.s10`
  - `def tokenSummary(token: String): Strings => String` — Tic-tac-toe: `"<classic.name> · <perPage> <form.boards>"` ("Classic · 20 boards"); Gomoku: `"<gomoku.name> <s>×<s>"` ("Gomoku 10×10")
  - `lazy val sheetSpec: SheetBuilder.Spec[SheetConfig, Unit]`, test-id prefix `ttt`, one preset `default` = `defaultConfig`, `seeded = false`, title: Tic-tac-toe → `_.ticTacToe.name`, Gomoku → `_.ticTacToe.gomoku.name`
  - Form test ids: `ttt-game-ttt`, `ttt-game-gomoku`, `ttt-per-6|12|20`, `ttt-size-10|15`. The boards-per-page row shows only for Tic-tac-toe; the board row only for Gomoku (`display: none`, as Letter Tracing).
  - Body classes: `.tts-page` (with `--ttt` / `--gomoku`), `.tts-board` (one SVG per board).
- Layout values: Tic-tac-toe cols × rows = 6 → 2×3, 12 → 3×4, 20 → 4×5; gap 8 mm; side = floor(min((W − (cols−1)·gap)/cols, (H − (rows−1)·gap)/rows)) → 71 / 51 / 39 mm. Gomoku 10×10: 1×2, cell 11 mm (side 110), gap 10; 15×15: 1×1, cell 12 mm (side 180).
- Lines: Tic-tac-toe `#` marks only (no outer border), black, width 0.016 × side, round caps. Gomoku: black outer square 0.6 mm, black inner lines 0.25 mm. SVG `viewBox` in mm, `width: <side>mm; max-width: 100%; height: auto`, grid columns `minmax(0, 1fr)` (PRINTING.md lesson).
- Strings (`TttForm(game, ticTacToe, gomoku, boardsPerPage, board, boards)`):
  - en: Game · Tic-tac-toe (3×3) · Gomoku (five in a row) · Boards per page · Board · boards
  - pl: Gra · Kółko i krzyżyk (3×3) · Gomoku (pięć w rzędzie) · Plansze na stronie · Plansza · plansz
  - es: Juego · Tres en raya (3×3) · Gomoku (cinco en línea) · Tableros por página · Tablero · tableros
  - fr: Jeu · Morpion (3×3) · Gomoku (cinq en ligne) · Grilles par page · Grille · grilles
  - de: Spiel · Tic-Tac-Toe (3×3) · Gomoku (fünf in einer Reihe) · Spielfelder pro Seite · Spielfeld · Spielfelder

- [ ] **Step 1: Failing tests** in `TicTacToeSheetSpec`:
  - `codec: every recipe round trips` — for all games × PerPageOptions × SizeOptions, `decodeConfig(encodeConfig(c)) == c`.
  - `codec: tokens` — `encodeConfig(defaultConfig) == "ttt.pp20.s10"`; `encodeConfig(SheetConfig(Gomoku, 6, 15)) == "gomoku.pp6.s15"`.
  - `codec: tolerant` — `decodeConfig("") == defaultConfig`; `"zzz"` → default; `"s15.gomoku"` → `SheetConfig(Gomoku, 20, 15)`; `"pp7"` → perPage 6; `"pp99"` → 20; `"s99"` → 15; `"s0"` → 10; `"ttt.pp12.s10.p3"` → `SheetConfig(TicTacToe, 12, 10)`.
  - `layout: every recipe fits the page body` — `cols*side + (cols-1)*gap <= AreaWidthMm` and the same for rows / height; `cols*rows` = boards on the page (6/12/20, Gomoku 2/1); exact sides 71/51/39/110/180.
  - `legacy rows map to the stated recipes` — `decodeConfig(legacyTokens("tic-tac-toe-grids")) == SheetConfig(TicTacToe, 20, 10)`; `decodeConfig(legacyTokens("gomoku-grids")) == SheetConfig(Gomoku, 20, 10)`.
  - `pages: n pages, one per page count` — `sheetSpec.pagesOf(defaultConfig, 3, 1L, Lang.En).size == 3`; `!showsPresets(sheetSpec)`; `!sheetSpec.seeded`.
- [ ] **Step 2:** `sbt -batch "testOnly tandu.activities.TicTacToeSheetSpec"` → compile error.
- [ ] **Step 3:** Implement `TicTacToeSheet`, the strings and the CSS.
- [ ] **Step 4:** Run the test → PASS.
- [ ] **Step 5:** Commit `tic-tac-toe: sheet recipe, layout and form for blank boards`.

### Task 3: Print mode, catalog and sides

**Files:**
- Modify: `src/main/scala/tandu/activities/TicTacToe.scala` (mode `print`: materials printer + paper/pen, `SheetBuilder.printPage(TicTacToeSheet.sheetSpec, id, div())`)
- Modify: `src/main/scala/tandu/catalog/Catalog.scala` (`Builder("tic-tac-toe", Some("tic-tac-toe"), TicTacToeSheet.sheetSpec)`; entries `token("tic-tac-toe", _.ticTacToe.name, "ttt.pp20.s10")` and `token("gomoku", _.ticTacToe.gomoku.name, "gomoku.pp20.s10")`, both `kind = ToPlay`), `src/main/scala/tandu/pages/CatalogPage.scala` (comment)
- Test: `src/test/scala/tandu/catalog/CatalogSpec.scala`, `src/test/scala/tandu/SidesSpec.scala`, new `e2e/tic-tac-toe.spec.ts`, `e2e/catalog.spec.ts`, `e2e/sides.spec.ts`

**Interfaces:**
- Consumes: Task 2 `sheetSpec`. The workbook source id `tic-tac-toe` comes in Task 4; until then the catalog row points to a source that does not exist, so Task 3 and Task 4 commit together if the catalog test needs the row (Ruling at execution).

- [ ] **Step 1: Failing tests:**
  - SidesSpec: printable set has thirteen ids, with `tic-tac-toe`.
  - CatalogSpec: `entry("tic-tac-toe").source.open == Some(Page.Activity("tic-tac-toe", List("print", "ttt.pp20.s10")))`, gomoku with `gomoku.pp20.s10`; both rows have source `tic-tac-toe` and their token.
  - e2e `tic-tac-toe.spec.ts`: no presets row (`.sb-presets` count 0) and no `ttt-new`; default shows 20 boards; Gomoku shows the board row and hides the boards row, URL `gomoku.pp20.s10`; 15×15 gives 1 board; back to Tic-tac-toe keeps 6 boards after a 6 pick (`ttt.pp6.s15`); URL `/print/gomoku.pp20.s15.p3` read back (pager `1 / 3`, 15×15 active); per recipe (ttt 6/12/20, gomoku 10/15): print copies = preview boards, every printed page ≤ 277 mm tall, boards inside the page box and ≤ 190.5 mm wide; boards inside the preview frame; paper mode still shows the rules; in-app game opens.
  - e2e `catalog.spec.ts`: replace "Tic-tac-toe has no print page" with "Tic-tac-toe and Gomoku cards open the print page with their token" (hrefs `/activity/tic-tac-toe/print/ttt.pp20.s10`, `/activity/tic-tac-toe/print/gomoku.pp20.s10`; Add to workbook visible).
  - e2e `sides.spec.ts`: add `tic-tac-toe` to `PRINTABLE`.
- [ ] **Step 2:** Run unit tests and the e2e files → FAIL as expected.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** `sbt -batch test`, `sbt -batch fastLinkJS`, then the three e2e files → PASS.
- [ ] **Step 5:** Commit `tic-tac-toe: print page; catalog cards open it`.

### Task 4: Workbook: one source with settings

**Files:**
- Modify: `src/main/scala/tandu/workbook/Workbook.scala` (group `tic-tac-toe`, glyph `⭕`, one `sheetSource("tic-tac-toe", _.ticTacToe.name, TicTacToeSheet.sheetSpec, TicTacToeSheet.tokenSummary)`; `legacyRows ++ TicTacToeSheet.legacyTokens.map((id, t) => id -> ("tic-tac-toe", t))`; Travel preset row `settingsRow("tic-tac-toe", "ttt.pp20.s10")`; remove `ticTacToeSheetBody`, `gomokuSheetBody`)
- Modify: `styles.css` (remove `.wbk-ttt-*`, `.wbk-gomoku-*`)
- Test: new `src/test/scala/tandu/workbook/WorkbookSpec.scala`, `e2e/workbook.spec.ts`

- [ ] **Step 1: Failing tests:**
  - WorkbookSpec `old grid rows keep their pages`: `Codec.booksFromJson` of a book with rows `tic-tac-toe-grids`×1 and `gomoku-grids`×3 gives `Row("tic-tac-toe", 1, Some("ttt.pp20.s10"))`, `Row("tic-tac-toe", 3, Some("gomoku.pp20.s10"))`.
  - WorkbookSpec `the Travel preset has a Tic-tac-toe 20 boards row`.
  - e2e: "a Tic-tac-toe row has its own settings form; they save and print" (summary `Classic · 20 boards`; Gomoku + 15×15 → `Gomoku 15×15`; reload keeps it; print gives `.tts-board` count 1); "books saved with the old grid rows keep their sheets" (summaries `Classic · 20 boards`, `Gomoku 10×10`; print 20 + 3×2 boards); Travel preset row summary. Change the variant-select step of "adding pages is by kind" to the Paper kind (Tic-tac-toe has one source now).
- [ ] **Step 2:** Run → FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** `sbt -batch test`, `fastLinkJS`, `e2e/workbook.spec.ts` → PASS.
- [ ] **Step 5:** Commit `workbook: one tic-tac-toe source with the print page's form`.

### Task 5: Verification and screenshots

- [ ] `sbt -batch test`; e2e `tic-tac-toe`, `catalog`, `workbook`, `sides`, `sheet-builder`, `memory` → all pass.
- [ ] Screenshots (print media, A4): ttt 6/12/20, gomoku 10/15; the form for each game; catalog cards 36 and 37 → scratchpad `shots-ttt/`. Check by eye.
