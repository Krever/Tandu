# Memory print page and "To play with" filter Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Memory's print page moves to the shared sheet builder (pairs 4–24, optional mirrored back pages with a low-ink hatch), and the print catalog gets single-select filter chips All / ✏️ Worksheets / ✂️ To play with, with the game entries last.

**Architecture:** A new `activities/MemorySheet.scala` holds the recipe, codec, card grid geometry, deck dealing, page model, the back pattern (one object with spacing, width, grey and the ink coverage), the page bodies and the form, and exposes `sheetSpec`. `Memory.scala` print mode calls `SheetBuilder.printPage`. `Catalog.scala` gets an entry kind, a filter and a pure pagination of the printed catalog; `CatalogPage.scala` draws the chips, the screen heading and the printed pages from that model.

**Tech Stack:** Scala 3.8, Scala.js, Laminar 17, ScalaTest (Node, no DOM), Playwright.

**Spec:** `docs/superpowers/specs/2026-12-04-memory-print-design.md` (its "Builder's calls" and "User decision" sections override the earlier parts).

## Global Constraints

- Scala `-Werror`: no unused symbols; discard asserts with `val _ = assert(...)`.
- Comments and docstrings in ASD-STE100; domain terms are fine.
- Strings in all 5 languages (en, pl, es, fr, de) in `i18n/Strings.scala`; remove strings that nothing reads.
- A new emoji in Scala sources: `npm run fonts`, commit the fonts; `npm run fonts:check` must pass (✏️ and ✂️ are already in the sources).
- e2e: `sbt -batch fastLinkJS`, own server `npx vite --port 5178 --strictPort`, `E2E_PORT=5178 npx playwright test <files>`.
- Never commit `package-lock.json`. Commit messages end with `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- Memory is not in the workbook: `Workbook.scala` does not change.
- In-app Memory does not change.
- Page body: 190 mm wide; the sheet content is 245 mm tall (as `.dts-page`); `@page` margin 10 mm.
- Back ink: at most 15% of each card's area, computed from the geometry, pinned by a unit test; no solid fills.

## Decisions (builder's, from "Left to the builder")

- Token: `n<pairs>` and `back`, for example `n12.back` (+ `.pN` from `SheetBuilder`). Default (empty or bad) = Easy `n6`. Pairs clamp to 4..24.
- Presets: Easy `n6`, Medium `n12`, Hard `n24`, all with the back off. Preset names reuse `_.memory.easy/medium/hard.name`.
- Back is part of the recipe: a preset sets back off (presets set the whole recipe, as in every builder).
- Grid: cards touch (gap 0, shared cut lines). Grid area 190 × 236 mm. For `n = 2 × pairs` cards: the column count `c` in 1..n that gives the largest card side `min(190 / c, 236 / ceil(n / c))`; tie: fewer empty slots, then fewer columns. Cards fill rows from the left; the grid is centred in the page body. Easy = 3 × 4 at 59 mm, Medium = 4 × 6 at 39.33 mm, Hard = 6 × 8 at 29.5 mm.
- Back page: the same cells mirrored (`x' = gridWidth − x − side`), the hatch on each card, light solid grid lines, and the note "Print on both sides, flip on the long edge." at the bottom of the 245 mm sheet. Back pages have their own title ("Memory — card backs") with the same one-line header, so the grid starts at the same height on both pages.
- Back pattern (`MemorySheet.BackPattern`, the one place to tune): cross-hatch at ±45°, spacing 2.0 mm, line width 0.14 mm, grey `#808080` (also in black and white); a mark in the middle of each card: two outline circles (radius 0.2 × side and 0.45 × that), stroke 0.3 mm, same grey; the hatch is cleared (white disc, no ink) within the outer radius + 1 mm. Coverage = (hatch area × 2 × width / spacing + circle lengths × mark width) / side²; about 13.4% at 29.5 mm, 12.9% at 59 mm.
- Front: emoji 0.6 × side; dashed cut lines `#888`, 0.3 mm, only around existing cards.
- Pictures: `DotToDotSheet.deal(Memory.Emojis, pairs, n, Random(seed), Some(_), …)` (distinct in a deck, every picture once per round); each deck's 2 × pairs cards are shuffled with `Random(seed + 1_000_003L * (k + 1))`.
- Catalog chips: `SheetBuilder.pills("cat-filter", …)` (the app's single-select pill look; the Play side's checkbox track means multi-select). Keys `all`, `worksheets`, `play`. Stored at `tandu.catalogFilter`.
- Printed catalog: rows of up to 3 cells; a heading block starts a new row; a page holds 3 rows, 2 when it has both the title and the heading. The heading stays with the row after it.

## Review Focus

- Back on, then a preset tap: back goes off and the preset is active (Task 2 e2e: back on → tap Medium → URL `n12`, back switch off).
- Pairs at the limits (4 and 24) and a token out of range (`n99`, `n0`, `nX`): clamp, no crash (Task 1 codec test; Task 2 e2e stepper disabled at 24).
- Many pages with backs (10 decks = 20 pages): every printed page fits one A4 page, backs right after their fronts (Task 2 e2e `n24.back.p3`, all pages ≤ 277 mm, order front/back).
- A stored filter value that is not known (old or corrupt `tandu.catalogFilter`): the catalog opens with All (Task 3 unit test `Filter.decode("zz") == All`).
- The filter is on "To play with" and the parent prints: only the 5 games, on one page, with the title (Task 4 e2e).

---

### Task 1: The Memory sheet model

**Files:**
- Create: `src/main/scala/tandu/activities/MemorySheet.scala` (model part only)
- Modify: `src/main/scala/tandu/activities/Memory.scala` (`Emojis` becomes public `val Emojis`)
- Test: `src/test/scala/tandu/activities/MemorySheetSpec.scala`

**Interfaces:**
- Produces (in `object MemorySheet`):
  - `final case class SheetConfig(pairs: Int, back: Boolean)`; `val MinPairs = 4`, `val MaxPairs = 24`.
  - `val sheetPresets: List[SheetBuilder.Preset[SheetConfig]]` (easy 6, medium 12, hard 24; back off).
  - `def encodeConfig(c: SheetConfig): String`; `def decodeConfig(token: String): SheetConfig`.
  - `final case class Grid(cols: Int, rows: Int, side: Double)` with `width: Double = cols * side`, `height: Double = rows * side`; `val GridWidthMm = 190.0`, `val GridHeightMm = 236.0`; `def grid(pairs: Int): Grid`.
  - `def cells(g: Grid, n: Int, mirrored: Boolean): Vector[(Double, Double)]` — top-left (x, y) in mm of card k.
  - `enum MemoryPage { case Cards(pictures: Vector[String]); case Backs }`.
  - `def decks(pairs: Int, n: Int, seed: Long): Vector[Vector[String]]` — n shuffled decks of 2 × pairs cards.
  - `def sheetPages(c: SheetConfig, n: Int, seed: Long): IndexedSeq[MemoryPage]` — Cards, then Backs after each when `c.back`.
  - `object BackPattern { val SpacingMm = 2.0; val WidthMm = 0.14; val Grey = "#808080"; val MarkWidthMm = 0.3; def outerR(side: Double): Double; def innerR(side: Double): Double; def clearR(side: Double): Double; def coverage(side: Double): Double }`.

- [ ] **Step 1: Write the failing tests** in `MemorySheetSpec`:
  - `presets and tokens`: presets are (6,false), (12,false), (24,false); tokens `n6`, `n12`, `n24`; `encodeConfig(SheetConfig(12, true)) == "n12.back"`.
  - `codec round trip`: for pairs 4..24 × back both: `decodeConfig(encodeConfig(c)) == c`.
  - `codec tolerant`: `decodeConfig("") == SheetConfig(6,false)`; `"back.n8" -> (8,true)`; `"n99" -> (24,false)`; `"n0" -> (4,false)`; `"nX.zz" -> (6,false)`; `"n12.back.p3" -> (12,true)`.
  - `grid: every pairs value holds its cards, square cards fit the page`: for p in 4..24: `g.cols * g.rows >= 2p`, `(g.cols * g.rows) - 2p < g.cols`, `g.width <= 190 + 1e-9`, `g.height <= 236 + 1e-9`.
  - `grid: fewer pairs never give smaller cards`: `grid(p).side >= grid(p + 1).side` for p in 4..23.
  - `grid: the presets`: `grid(6) == Grid(3, 4, 59.0)`, `grid(24) == Grid(6, 8, 29.5)`, `grid(12).cols == 4 && grid(12).rows == 6`.
  - `back mirrors the front`: for p in 4..24, k in 0 until 2p: front (x, y), back (x', y'): `y' == y` and `x' == g.width - x - g.side`; and for a full row, card i of row r on the front sits where card `cols − 1 − i` of row r sits on the back.
  - `a deck has pairs distinct pictures, each twice`: for p in {4, 6, 12, 24}: each deck of `decks(p, 3, 7L)` has size 2p, `groupBy` sizes all 2, `distinct.size == p`, all in `Memory.Emojis`.
  - `decks of one sheet do not repeat a picture while the pool lasts`: `decks(12, 4, 9L)`: the first 4 decks' distinct sets are pairwise disjoint (48 pictures / 12).
  - `pages are stable when pages are added`: `sheetPages(c, 2, s).take(2) == sheetPages(c, 5, s).take(2)` for back off; with back on, `sheetPages(SheetConfig(6,true), 2, s)` is `Cards, Backs, Cards, Backs` and its first 4 equal the first 4 of n = 3.
  - `back ink covers at most 15% of each card`: for p in 4..24: `BackPattern.coverage(grid(p).side) <= 0.15` and `> 0.08` (not too sparse); and the recomputation from the parts: hatch `2 * WidthMm / SpacingMm * (side² − π clearR²)` + `2π(outerR + innerR) * MarkWidthMm`, over side².
- [ ] **Step 2:** `sbt -batch "testOnly tandu.activities.MemorySheetSpec"` → FAIL (does not compile).
- [ ] **Step 3:** Implement the model in `MemorySheet.scala` (values in "Decisions"). `decks` uses `DotToDotSheet.deal` with `make = Some(_)` and a fallback that cannot be reached (the pool has 48 pictures ≥ 24); then shuffles each deck of doubled pictures with the per-page RNG.
- [ ] **Step 4:** run the spec → PASS.
- [ ] **Step 5:** commit `memory: the print sheet model (recipe, grid, decks, back pattern)`.

### Task 2: The Memory print page on the sheet builder

**Files:**
- Modify: `MemorySheet.scala` (bodies, form, `sheetSpec`), `Memory.scala` (print mode = `SheetBuilder.printPage(MemorySheet.sheetSpec, id, rules card)`; remove `printableSheet`, `printSheetBody`), `i18n/Strings.scala`, `styles.css` (remove `.mem-print-sheet`, `.mem-print-card`; add `.ms-*`), `catalog/Catalog.scala` (Memory entry becomes a sheet entry without a workbook row), `src/test/scala/tandu/catalog/CatalogSpec.scala`, `e2e/catalog.spec.ts` (Memory link).
- Create: `e2e/memory.spec.ts`

**Interfaces:**
- Consumes: Task 1.
- Produces:
  - `MemorySheet.sheetSpec: SheetBuilder.Spec[SheetConfig, MemoryPage]` (`testIdPrefix = "mem"`; form test ids `mem-pairs` (stepper), `mem-back` (switch); `pageTitle` gives the back title on `Backs`).
  - `Strings.MemoryOff` gets `form: MemoryForm`; `final case class MemoryForm(pairs: String, backSide: String, newSet: String, backTitle: String, backNote: String)`. en: "Pairs", "Back side", "New set", "Memory — card backs", "Print on both sides, flip on the long edge."
  - `Catalog.Sheet(activityId, sourceId: Option[String], spec, token, waitFont)`: `row` is `sourceId.map(Row(_, 1, Some(token)))`. The Memory entry: key `memory`, Medium preset, level tag "Medium", Open `/activity/memory/print/n12`, no row.
  - DOM: front body `div.ms-page.ms-page--front > div.ms-grid` (style width/height mm) with `div.ms-card` (absolute, `data-emoji`) and an `svg.ms-cuts`; back body `div.ms-page.ms-page--back > svg.ms-backs` (pattern, per card `g.ms-back`) and `p.ms-note`.

- [ ] **Step 1: Write the failing e2e** `e2e/memory.spec.ts` (with `guardConsole`, English):
  - `presets fill the form and the URL`: `/activity/memory/print` → `mem-preset-easy` active, preview 12 `.ms-card`; tap `mem-preset-medium` → URL `/print/n12$`, 24 cards; `mem-pairs` + → URL `n13`, no preset active; `mem-back` → URL `n13.back`, page label `1 / 2`; tap `mem-preset-hard` → URL `n24`, `mem-back` not `is-on`, 48 cards; at 24 the `+` is disabled.
  - `the URL recipe is read back`: `/activity/memory/print/n8.back.p2` → stepper shows 8, `mem-back` is on, label `1 / 4`; page 2 of the pager is a back page (`.ms-page--back`).
  - for each of `n6`, `n12`, `n24`: `print equals preview, the deck has pairs, every page fits A4`: printed first page `data-emoji` list equals the preview's; each picture twice, `pairs` distinct; after `printA4`, every `.print-only .printable` ≤ 277 mm tall and ≤ 190.5 mm wide; cards are square (|w − h| < 0.5 px) and inside the page box.
  - `backs follow their fronts, line up mirrored, and use no solid fill`: `n12.back.p3` printed → 6 printables, classes front, back, front, back, front, back; card boxes of page 2 = mirror of page 1 about the page centre (±0.5 mm), same y; in the back page no element has a computed background colour darker than #ddd and no SVG element has a fill other than `none`, white or `url(...)`; the note text "Print on both sides, flip on the long edge." is in each back page and not in a front page.
  - `New set changes the pictures, not the recipe`: tap `mem-new` → `data-emoji` list changes, URL stays.
  - `Memory is not in the workbook`: new book → `.wbk-add-toggle` → no `.wbk-add-chip` text contains "Memory".
  - `the in-app game still opens`: `/activity/memory/in-app/easy` shows 12 `.mem-card`.
- [ ] **Step 2:** `sbt -batch fastLinkJS` then the spec → FAIL (no `mem-preset-easy`).
- [ ] **Step 3: Implement.** In `CatalogSpec`: sheets count 32; Memory Open is `Page.Activity("memory", List("print", "n12"))`, row empty; level tag "Medium". In `e2e/catalog.spec.ts`: `cat-open-32` href `/activity/memory/print/n12`; the "no repeat of the activity's own name" check uses Battleships (Memory now has a level tag). Back pattern SVG: one `<pattern>` per page with a unique id (counter, as `DotToDotSheet.nextClipId`), `patternUnits="userSpaceOnUse"`, `patternTransform="rotate(45)"`, a d × d tile with one horizontal and one vertical line; each card is a `<g transform="translate(x y)">` so the hatch phase is the same on every card. CSS class `ms-card` goes into the picture-font list at the top of `styles.css`.
- [ ] **Step 4:** `sbt -batch test`; e2e `memory.spec.ts` and `catalog.spec.ts` → PASS.
- [ ] **Step 5:** commit `memory: print page on the sheet builder, with back pages`.

### Task 3: Catalog kinds, order and the filter chips on screen

**Files:**
- Modify: `catalog/Catalog.scala`, `pages/CatalogPage.scala`, `pages/PrintPage.scala` (doc comment), `Storage.scala`, `i18n/Strings.scala` (`Catalog`: `filterAll`, `worksheets`, `toPlay`), `styles.css`, `CatalogSpec.scala`, `e2e/catalog.spec.ts`.

**Interfaces:**
- Produces:
  - `Catalog.Kind` enum `Worksheet, ToPlay`; `Entry(..., kind: Kind = Kind.Worksheet)`.
  - `Catalog.Filter` enum `All, Worksheets, ToPlay` with `key: String` (`all`, `worksheets`, `play`), `shows(k: Kind): Boolean`, `Filter.decode(s: String): Filter` (unknown → All).
  - `Catalog.groupsOf(f: Filter): Vector[(Group, Vector[(Int, Entry)])]`.
  - `Storage.loadCatalogFilter(): Option[String]`, `Storage.saveCatalogFilter(key: String): Unit` (key `tandu.catalogFilter`).
  - Test ids `cat-filter-all|worksheets|play`; screen heading `h2.cat-kind-head` with test id `cat-play-head`.

- [ ] **Step 1: Write the failing tests.** `CatalogSpec`:
  - `to play with entries are last`: `entries.size == 39`; `numbered.filter(_._2.kind == Kind.ToPlay).map((n, e) => (n, e.key)) == Vector(35 -> "memory", 36 -> "tic-tac-toe", 37 -> "gomoku", 38 -> "battleships", 39 -> "categories")`; all entries before 35 are worksheets; entry 34 is `paper-squared`.
  - `filters keep the numbers`: `groupsOf(ToPlay).flatMap(_._2).map(_._1) == (35 to 39)`; `groupsOf(Worksheets)` numbers are 1..34; `groupsOf(All).flatMap(_._2) == numbered`.
  - `filter keys`: `Filter.decode("play") == ToPlay`, `decode("zz") == All`, `Filter.values.map(f => Filter.decode(f.key)) == Filter.values`.
  - update `groups...`: last group is `categories`; the Paper group comes right before `memory`.
  e2e `catalog.spec.ts` (renumber: Tic-tac-toe 33→36, Memory 32→35, Paper squared N→34, last card 39 is Categories):
  - `three filter chips; To play with shows the 5 games with their numbers`: All active by default; tap `cat-filter-play` → card numbers `35..39`; `cat-play-head` hidden; tap `cat-filter-worksheets` → 34 cards, 1..34; tap All → 39 cards and `cat-play-head` visible with text "✂️ To play with" before group of card 35.
  - `the filter survives a reload`: tap play, reload → `cat-filter-play` active, 5 cards.
- [ ] **Step 2:** run → FAIL.
- [ ] **Step 3:** Implement. Order of entries: all worksheets as today, Paper (3), then Memory, Tic-tac-toe, Gomoku, Battleships, Categories with `kind = ToPlay`. Screen: chips under the catalog head (`SheetBuilder.pills`); group sections are built once and shown with `children <--` from the filter (drawn thumbnails stay); under All the heading sits before the first ToPlay group.
- [ ] **Step 4:** `sbt -batch test`, e2e `catalog.spec.ts` → PASS.
- [ ] **Step 5:** commit `catalog: To play with filter chips, games last`.

### Task 4: The printed catalog follows the filter

**Files:**
- Modify: `catalog/Catalog.scala`, `pages/CatalogPage.scala`, `styles.css`, `CatalogSpec.scala`, `e2e/catalog.spec.ts`.

**Interfaces:**
- Consumes: Task 3 (`Filter`, `Kind`).
- Produces: `Catalog.Block(heading: Boolean, cells: Vector[(Int, Entry)])`, `Catalog.PrintPage(title: Boolean, blocks: Vector[Block])`, `Catalog.printPages(f: Filter): Vector[PrintPage]`, `val RowCells = 3`, `val PageRows = 3`. Printed heading `h2.cat-print__kind` (test id `cat-print-play-head`).

- [ ] **Step 1: Write the failing tests.** `CatalogSpec`:
  - `printed pages under All`: cells per page `Vector(9, 9, 9, 7, 5)`; only page 1 has the title; the heading is the first block of page 5 and is followed by cells 35..39; every row ≤ 3 cells; numbers in order 1..39.
  - `printed pages under Worksheets and To play with`: Worksheets `Vector(9, 9, 9, 7)` and no heading; ToPlay one page with the title, cells 35..39, no heading.
  - `a page with the title and the heading holds 2 rows`: a direct check of the pager rule on a short list (expose `paginate(blocks: Vector[Block]): Vector[PrintPage]`).
  e2e `catalog.spec.ts`: update `printing gives 9 examples per A4 page` → All: cell counts `[9, 9, 9, 7, 5]`, heading "✂️ To play with" on page 5 before the cell of 35, PDF 5 pages, each page ≤ 277 mm; new: `To play with prints only the games` (1 page, numbers 35..39, PDF 1 page); `Worksheets prints 34 cells on 4 pages`.
- [ ] **Step 2:** run → FAIL.
- [ ] **Step 3:** Implement `printPages` (rows of 3; a heading starts a new row; capacity 3 rows, 2 with title and heading together); `CatalogPage.printPages()` reads the current filter and draws the blocks (each block one grid; the heading spans the page).
- [ ] **Step 4:** `sbt -batch test`, e2e `catalog.spec.ts`, `memory.spec.ts`, `workbook.spec.ts` → PASS.
- [ ] **Step 5:** commit `catalog: the printed catalog prints what the filter shows`.
