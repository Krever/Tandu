# Battleships print page Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** One Battleships print page on the shared `SheetBuilder` (board size, number of ships, ships already placed), also used by the workbook `battleships` source and the catalog entry.

**Architecture:** `Domain` gets a seeded placement for any board size and ship list (`placeFleet`); the in-app game calls it with today's values. A new `BattleshipsSheet` object holds the recipe, the codec, the fleets per board, the pages (two seeded fleets per page when placed), the SVG body (two halves with a cut line) and the form. `SheetBuilder.Spec.seeded` becomes a function of the recipe, so the New button shows only when ships are placed. `Battleships` print mode, the workbook and the catalog use the spec.

**Tech Stack:** Scala 3.8, Scala.js, Laminar 17, ScalaTest (Node), Playwright.

**Spec:** `docs/superpowers/specs/2026-12-05-battleships-print-design.md`

## Global Constraints

- No presets row (one preset = the default recipe). Default recipe = 10×10, 10 ships, not placed; token `s10.n10`.
- Boards 6×6 / 8×8 / 10×10. Fleet = first N of the board list, largest first:
  6×6 `3,2,2,1,1`; 8×8 `4,3,2,2,1,1,1`; 10×10 `4,3,3,2,2,2,1,1,1,1` (= `Domain.FleetSizes`).
  Ships stepper 2..list length; a board change clamps the count.
- Placed: random, seeded, ships never overlap or touch (also at corners), inside the board; the two players differ; page k does not change when pages are added.
- One A4 page per game: two halves (player 1, player 2), dashed cut line between. Each half: player label + name line, "my fleet" and "enemy waters" grids with letters A.. across and numbers 1.. down, the fleet drawn as ship shapes (same cell size as the grid), one short rule line.
- No "Print rules" button, no rules print; the rules card stays on the screen (without the classic-fleet section, because the fleet now depends on the form).
- Workbook source id stays `battleships`; it gets settings; old rows (no params) print the default.
- Catalog entry key stays `battleships` (number 38, kind To play), Open › goes to `/activity/battleships/print/s10.n10`, Add to workbook stays.
- In-app and P2P games do not change (`randomFleet()` keeps the same sizes and rules).
- Strings in en, pl, es, fr, de; remove `printable.printMaps`, `printable.printRules`, `offline.battleships.fleetTitle`, `offline.battleships.fleetLine`. Comments in ASD-STE100. `-Werror`: `val _ = assert(...)`. No new emoji.

## Review Focus

1. A bad or old URL (`/print/zzz`, `s7`, `n99`, `n1`, `s6.n10`, empty) → a valid recipe (nearest board, ships clamped for that board in any token order). Test: Task 3 codec tests.
2. Board 10 → 6 → 10 with 10 ships: the count becomes 5 and stays 5 (clamp, no restore); the URL follows. Test: Task 3 `withBoard`, Task 4 e2e form test.
3. Placement on the densest recipe (6×6, 5 ships) never fails or loops for many seeds. Test: Task 1 property test over 500 seeds per board/count.
4. Every recipe fits one A4 page in print and the grids do not overflow the preview frame. Test: Task 3 layout test; Task 4 e2e per board.
5. A stored book with an old `battleships` row (no `p`) still prints one default page. Test: Task 5 unit and e2e.

---

### Task 1: Domain: seeded placement for any board and fleet

**Files:**
- Modify: `src/main/scala/tandu/activities/battleships/Domain.scala`
- Test (create): `src/test/scala/tandu/activities/battleships/DomainSpec.scala`

**Interfaces:**
- Produces: `Domain.FleetSizes: List[Int]` (public now); `Domain.placeFleet(size: Int, shipSizes: List[Int], rng: scala.util.Random): Fleet` (ships in `shipSizes` order); `randomFleet(): Fleet = placeFleet(Size, FleetSizes, Random)`.

- [ ] **Step 1: Failing tests** in `DomainSpec`:
  - `placeFleet: ships have the sizes, stay inside, do not overlap or touch` — for boards `(6, List(3,2,2,1,1))`, `(8, List(4,3,2,2,1,1,1))`, `(10, FleetSizes)`, every prefix of length ≥ 1 and seeds 1..500: `ships.map(_.cells.size) == sizes`; every cell `0 <= x,y < size`; each ship is one straight line of consecutive cells; for each pair `a != b`: `withNeighbors(a.cells).intersect(b.cells).isEmpty`.
  - `placeFleet: the same seed gives the same fleet` — two `new Random(7)` → equal fleets.
  - `randomFleet: today's fleet on 10×10` — sizes `== FleetSizes`, inside `Size`.
- [ ] **Step 2:** `sbt -batch "testOnly tandu.activities.battleships.DomainSpec"` → compile error (no `placeFleet`).
- [ ] **Step 3:** Implement `placeFleet`: for each ship size, list every free placement (horizontal and, for size > 1, vertical) whose cells are not in `withNeighbors(placed cells)`; pick one with `rng.nextInt`; when a ship has no free placement, start the whole fleet again with the same `rng`. `randomFleet()` delegates.
- [ ] **Step 4:** Run the test → PASS. Also `sbt -batch test` (nothing else breaks).
- [ ] **Step 5:** Commit `battleships: seeded fleet placement for any board size`.

### Task 2: SheetBuilder: New button per recipe

**Files:**
- Modify: `src/main/scala/tandu/ui/SheetBuilder.scala`, `src/main/scala/tandu/activities/TicTacToeSheet.scala`
- Test: `src/test/scala/tandu/ui/SheetBuilderSpec.scala`, `src/test/scala/tandu/activities/TicTacToeSheetSpec.scala`

**Interfaces:**
- Produces: `Spec.seeded: C => Boolean = (_: C) => true`. `printPage` and `embedded` show the New button only while `seeded(current recipe)` (`child.maybe`, so the button is not in the DOM otherwise). TicTacToe: `seeded = _ => false`.

- [ ] **Step 1: Failing test** — change `seeded: a spec uses the seed unless it says otherwise` to `val _ = assert(one.seeded(1)); assert(!one.copy(seeded = (k: Int) => k > 1).seeded(1) && one.copy(seeded = (k: Int) => k > 1).seeded(2))`; TicTacToe test: `assert(!sheetSpec.seeded(defaultConfig))`.
- [ ] **Step 2:** `sbt -batch "testOnly tandu.ui.SheetBuilderSpec tandu.activities.TicTacToeSheetSpec"` → compile error.
- [ ] **Step 3:** Implement as stated.
- [ ] **Step 4:** Run → PASS.
- [ ] **Step 5:** Commit `sheet builder: the New button can depend on the recipe`.

### Task 3: BattleshipsSheet: recipe, codec, fleets, pages, layout, body, form, strings

**Files:**
- Create: `src/main/scala/tandu/activities/BattleshipsSheet.scala`
- Modify: `src/main/scala/tandu/i18n/Strings.scala` (`BattleshipsOff`: add `form: BattleshipsForm`, `nameLine`, `sheetRule`), `styles.css` (`bss-*` rules)
- Test (create): `src/test/scala/tandu/activities/BattleshipsSheetSpec.scala`

**Interfaces:**
- Consumes: Task 1 `placeFleet`, `FleetSizes`; Task 2 `seeded`.
- Produces:
  - `final case class SheetConfig(board: Int, ships: Int, placed: Boolean)`; `BoardOptions = List(6, 8, 10)`; `MinShips = 2`; `fleetSizes(board: Int): List[Int]`; `maxShips(board: Int): Int`; `fleetOf(c: SheetConfig): List[Int]`; `withBoard(c: SheetConfig, board: Int): SheetConfig` (clamps ships); `defaultConfig = SheetConfig(10, 10, false)`.
  - `encodeConfig(c): String` (`s10.n10`, `s6.n3.placed`); `decodeConfig(token: String): SheetConfig` (any order; board = nearest offered, tie → smaller; ships clamped to the decoded board after the fold; bad parts keep the default; other tokens such as `p3` ignored).
  - `final case class Sheet(fleets: Option[(Fleet, Fleet)])`; `sheetPages(c: SheetConfig, n: Int, seed: Long): IndexedSeq[Sheet]` — not placed: `n` × `Sheet(None)`; placed: page k from `new Random(seed + 1_000_003L * k)`, player 2's fleet drawn again (same rng) while its `occupied` equals player 1's.
  - `final case class Layout(cell: Double, gridMm: Double, fleetWidthMm: Double, halfHeightMm: Double)`; `layout(c): Layout`; constants `GridMm = 76.0`, `ShipGapMm = 3.0`, `AreaWidthMm = 190.0`, `AreaHeightMm = 230.0`, `HalfMm = 110.0`, `CutMm = 10.0`. `cell = GridMm / (board + 1)`; `fleetWidthMm = sum(fleet) * cell + (ships − 1) * ShipGapMm`; `halfHeightMm` = sum of the fixed parts of a half (header, labels, grid, fleet row at `cell`, rule line, gaps).
  - `tokenSummary(token): Strings => String` → `"10×10 · Ships: 10"`, `+ " · placed"` when placed (from `form.ships`, `form.placedShort`).
  - `body(c: SheetConfig, s: Sheet): HtmlElement`; `lazy val sheetSpec: SheetBuilder.Spec[SheetConfig, Sheet]` (prefix `bs`, one preset `default` = `defaultConfig`, title `_.offline.battleships.printTitle`, `newLabel = form.newPlacement`, `seeded = _.placed`).
  - DOM / test ids: page `.bss-page`, halves `.bss-half.bss-half--p1|p2`, cut `.bss-cut`, grids `svg.bss-grid.bss-grid--own|enemy` (placed ships as `.bss-ship` inside the own grid), fleet row `.bss-fleet` with one `.bss-fleet-ship` per ship; form pills `bs-board-6|8|10`, stepper `bs-ships`, switch `bs-placed`.
  - Strings: `BattleshipsForm(board, ships, placed, placedShort, newPlacement)`; `nameLine` ("Name"); `sheetRule` (en: "Ships go across or down and never touch, not even at the corners. Take turns: call a square, for example B3.").

- [ ] **Step 1: Failing tests** in `BattleshipsSheetSpec`:
  - `fleets per board`: `fleetSizes(6) == List(3,2,2,1,1)`, `fleetSizes(8) == List(4,3,2,2,1,1,1)`, `fleetSizes(10) == Domain.FleetSizes`; each list sorted largest first; longest ship ≤ board / 2; `fleetOf(SheetConfig(8, 3, false)) == List(4,3,2)`.
  - `codec: round trip` for all boards × ships 2..max × placed.
  - `codec: tokens` — `encodeConfig(defaultConfig) == "s10.n10"`, `encodeConfig(SheetConfig(6, 3, true)) == "s6.n3.placed"`.
  - `codec: tolerant` — `""`, `"zzz"` → default; `"s7"` → board 6 (tie → smaller) ships 5; `"s9"` → board 8, ships 7; `"n99"` → 10 ships; `"n1"` → 2 ships; `"n10.s6"` → `SheetConfig(6, 5, false)`; `"placed.s8.n4.p3"` → `SheetConfig(8, 4, true)`.
  - `withBoard clamps`: `withBoard(defaultConfig, 6) == SheetConfig(6, 5, false)`; then back to 10 → 5 ships.
  - `pages: placed fleets fit the recipe` — for every board × ships × seeds 1..30: each page has two fleets with sizes `fleetOf(c)`, inside the board, no touching (reuse the Task 1 check), and `p1.occupied != p2.occupied`.
  - `pages: stable` — same seed → equal pages; `sheetPages(c, 3, s).take(2) == sheetPages(c, 2, s)`; not placed → all `Sheet(None)`.
  - `layout: every recipe fits` — `2 * gridMm + gap <= AreaWidthMm`, `fleetWidthMm <= AreaWidthMm`, `halfHeightMm <= HalfMm`, `2 * HalfMm + CutMm <= AreaHeightMm`.
  - `summary` (with `Strings.en` or the project's English strings value): `"10×10 · Ships: 10"`, `"6×6 · Ships: 3 · placed"`.
  - `the spec: no presets row; New only when placed` — `!showsPresets(sheetSpec)`, `!sheetSpec.seeded(defaultConfig)`, `sheetSpec.seeded(defaultConfig.copy(placed = true))`, `pagesOf(defaultConfig, 3, 1L, Lang.En).size == 3`.
- [ ] **Step 2:** `sbt -batch "testOnly tandu.activities.BattleshipsSheetSpec"` → compile error.
- [ ] **Step 3:** Implement the object, the strings (5 languages) and the CSS. Body: SVG grids with width in mm + `max-width: 100%` (Maze lesson); coordinates A.. across, 1.. down, in the header row/column; a ship = rounded rect over its cells with thin cell dividers, light grey fill; form = board pills, ships `fieldStepper` (lo 2, hi `maxShips`), placed `flag`.
- [ ] **Step 4:** Run → PASS; `sbt -batch test` green.
- [ ] **Step 5:** Commit `battleships: sheet recipe, fleets, pages and body`.

### Task 4: Print mode on the sheet builder; old print goes

**Files:**
- Modify: `src/main/scala/tandu/activities/Battleships.scala` (print mode = `SheetBuilder.printPage(BattleshipsSheet.sheetSpec, id, rules card)`; remove `PrintKind`, `renderOffline`, `printSheetBody`, `printableMaps`, `printableRules`, `printPlayerGrids`, `printGrid`, `PrintColumnLetters`; rules card without the fleet section), `src/main/scala/tandu/i18n/Strings.scala` (remove `printMaps`, `printRules`, `fleetTitle`, `fleetLine`), `styles.css` (remove `.bs-print-*`)
- Test (create): `e2e/battleships/print.spec.ts`

**Interfaces:**
- Consumes: Task 3 `sheetSpec`, DOM classes and test ids.
- Note: Workbook still calls `Battleships.printSheetBody()` until Task 5; do Task 5's Workbook source switch in this task if the build needs it (the e2e of the workbook is Task 5).

- [ ] **Step 1: Failing e2e** (`guardConsole`, English):
  - `no presets row, no New button, no Print rules; default 10×10 with 10 ships` — `/activity/battleships/print`: `.sb-presets` count 0, `bs-new` count 0, rules card visible, button text "Print rules" count 0; preview has 2 `.bss-half`, 4 `svg.bss-grid`, 1 `.bss-cut`, 20 `.bss-fleet-ship`, 0 `.bss-ship`.
  - `board change clamps ships; URL follows` — click `bs-board-6` → URL `/print/s6.n5$`, `bs-ships` contains "5", 10 `.bss-fleet-ship`; `bs-board-10` → `/print/s10.n5$`; stepper minus → `s10.n4`; minus to 2 then minus disabled.
  - `placed draws ships on both my-fleet grids only; New changes them` — `/print/s8.n7` click `bs-placed` → URL `s8.n7.placed`; `bs-new` visible; `.bss-grid--own .bss-ship` count 14, `.bss-grid--enemy .bss-ship` count 0; HTML of the preview changes after `bs-new`; switch off → `bs-new` count 0.
  - `URL round trip with pages and pager` — `/print/s6.n3.placed.p3` → `bs-board-6` active, `bs-page-label` "1 / 3", next → "2 / 3".
  - For each of `s6.n5`, `s8.n7`, `s10.n10` (with `.placed`): print equals preview (`startPrinting`, `.print-only .printable` count 2, first `.bss-page` innerHTML equals the preview's), `printA4`, every printed page height ≤ 277 mm, grids inside the page box, PDF has 2 pages.
- [ ] **Step 2:** `sbt -batch fastLinkJS`; dev server on 5181; `E2E_PORT=5181 npx playwright test e2e/battleships/print.spec.ts` → FAIL (old print page).
- [ ] **Step 3:** Implement the changes above.
- [ ] **Step 4:** `sbt -batch test fastLinkJS`; run the e2e → PASS; also `e2e/battleships/pass-and-play.spec.ts`.
- [ ] **Step 5:** Commit `battleships: print page on the sheet builder; no rules print`.

### Task 5: Workbook settings and catalog entry

**Files:**
- Modify: `src/main/scala/tandu/workbook/Workbook.scala` (source = `sheetSource("battleships", _.battleships.name, BattleshipsSheet.sheetSpec, BattleshipsSheet.tokenSummary)`), `src/main/scala/tandu/catalog/Catalog.scala` (`Builder("battleships", Some("battleships"), BattleshipsSheet.sheetSpec)`, entry `token("battleships", _.battleships.name, "s10.n10").copy(kind = Kind.ToPlay)`)
- Test: `src/test/scala/tandu/workbook/WorkbookSpec.scala`, `src/test/scala/tandu/catalog/CatalogSpec.scala`, `e2e/workbook.spec.ts`, `e2e/catalog.spec.ts`

**Interfaces:**
- Consumes: Task 3 `sheetSpec`, `tokenSummary`, `encodeConfig`.

- [ ] **Step 1: Failing tests**:
  - WorkbookSpec `an old Battleships row keeps no params and prints the default` — `bookWith("""{"s":"battleships","c":2}""") == Vector(Row("battleships", 2, None))`; `byId("battleships").get._2.settings.map(_.default).contains("s10.n10")`.
  - CatalogSpec — sheet count 35; `entry("battleships").source.open.contains(Page.Activity("battleships", List("print", "s10.n10")))`, `row.contains(Row("battleships", 1, Some("s10.n10")))`.
  - e2e workbook `a Battleships row has its own settings form; they save and print` — row `{s: "battleships", c: 1, p: "s10.n10"}`: summary "10×10 · Ships: 10"; open; no `.sb-presets`, no `bs-new`; `bs-board-6` → "6×6 · Ships: 5"; `bs-placed` → "6×6 · Ships: 5 · placed", `bs-new` visible; reload keeps it; print → `.print-only .bss-grid--own .bss-ship` count 10.
  - e2e workbook `an old Battleships row prints the default page` — `{s: "battleships", c: 1}` → summary "10×10 · Ships: 10"; print → 1 `.print-only .bss-page`, 20 `.bss-fleet-ship`, 0 `.bss-ship`.
  - e2e catalog `Battleships opens the print page with its token and adds to a workbook` — `cat-open-38` href `/activity/battleships/print/s10.n10`; `cat-add-38` visible; thumbnail has `.bss-page`; click → URL ends `/print/s10.n10`, `bs-board-10` active.
- [ ] **Step 2:** `sbt -batch test` → FAIL (count 34, open `print` without token); e2e → FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** `sbt -batch test fastLinkJS`; e2e `workbook`, `catalog`, `sides`, `sheet-builder`, `battleships/` → PASS (P2P tests may fail offline only).
- [ ] **Step 5:** Commit `battleships: workbook settings and catalog print page`.
