# Print Catalog Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A `/catalog` page that shows every printable Tandu sheet as numbered example pages, on screen and as a 3 × 3 A4 print.

**Architecture:** A pure entry list (`catalog/Catalog.scala`) says, for each example, which activity, name, level tag, recipe and fixed seed it has, and where Open and Add to workbook go. `pages/CatalogPage.scala` draws the screen page (number chips, groups, lazy thumbnails, the large view from the sheet builder) and the print-only pages. The sheet builder's zoom view becomes public with an optional action bar.

**Tech Stack:** Scala 3.8, Scala.js, Laminar 17, ScalaTest (Node, no DOM), Playwright.

**Spec:** `docs/superpowers/specs/2026-12-03-print-catalog-design.md` (with its "Builder's decisions" section).

## Global Constraints

- Scala `-Werror`: no unused symbols; discard assertions with `val _ = assert(...)`.
- Comments and docstrings in ASD-STE100 (Simplified Technical English).
- Strings in all 5 languages (en, pl, es, fr, de) in `i18n/Strings.scala`, a new `catalog: Strings.Catalog` field at the end of `Strings`.
- Do not edit `activities/DotToDot.scala`; use only `DotToDot.printSheetBody(rng)`, in one place in the entry list.
- e2e: `sbt -batch fastLinkJS`, then `E2E_PORT=5175 npx playwright test <files>`.
- Never commit `package-lock.json`. Every commit ends with `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- Print: A4, `@page { margin: 10mm }`, 9 examples per page, title "What would you like to print?" on the first page only.

## Review Focus

- The app language changes while the catalog is open: thumbnails draw again in the new language (Task 3 e2e: switch language, a word page shows other text).
- No saved books, or unreadable saved books: the Add panel shows only "New book" and still works (Task 4 e2e "add to a new book" starts with empty storage).
- The large view is open and the user goes back or taps Open: the view must close, not stay over the next page (Task 4 e2e: after Open the `.sb-zoom` count is 0).
- Print before the thumbnails were scrolled into view: every print cell has a page (Task 5 e2e counts `.printable` in print cells = N).
- Phone width (375 px): two cards per row, no horizontal scroll (Task 3 e2e checks `scrollWidth <= clientWidth` and card x positions).

---

### Task 1: The entry list

**Files:**
- Create: `src/main/scala/tandu/catalog/Catalog.scala`
- Modify: `src/main/scala/tandu/activities/Memory.scala` (public `printSheetBody(): HtmlElement`), `src/main/scala/tandu/activities/Categories.scala` (public `printSheetBody(lang: Lang): HtmlElement`); their print sheets use them.
- Test: `src/test/scala/tandu/catalog/CatalogSpec.scala`

**Interfaces:**
- Produces:
  - `Catalog.Source` sealed trait: `title: Strings => String`, `body(lang: Lang, seed: Long): HtmlElement`, `open: Option[Page]`, `row: Option[Workbook.Row]`.
  - `Catalog.Sheet[C, P](activityId: String, sourceId: String, spec: SheetBuilder.Spec[C, P], token: String) extends Source` with `canonical: String` (= `spec.encode(spec.decode(token))`) and `model(lang: Lang, seed: Long): P`. Open = `Page.Activity(activityId, List("print", token))`; row = `Row(sourceId, 1, Some(token))`.
  - `Catalog.Fixed(title, draw: (Lang, Random) => HtmlElement, open: Option[Page], row: Option[Workbook.Row]) extends Source`.
  - `Catalog.Entry(key: String, groupId: String, name: Strings => String, level: Option[Strings => String], source: Source)` with `seed: Long` (from `key.hashCode`) and `page(lang: Lang): HtmlElement` (= `Printable.render(source.title, source.body(lang, seed))`).
  - `Catalog.Group(id: String, glyph: String, tint: String, name: Strings => String)`; `Catalog.entries: Vector[Entry]` (38, the order of the spec), `Catalog.numbered: Vector[(Int, Entry)]` (1…N), `Catalog.groups: Vector[(Group, Vector[(Int, Entry)])]` (in order of first entry), `Catalog.dotToDot: Entry` is the only place that uses `DotToDot`.
  - Group header data: `Registry.byId(groupId)` (glyph, tint, name); the Paper tool group is `Group("paper", "📄", "sky", _.workbook.paperName)`.

- [ ] **Step 1: Write the failing tests** in `CatalogSpec`:
  - `numbers are 1…N with no gaps`: `numbered.map(_._1) == (1 to entries.size)` and `entries.size == 38`; keys are distinct.
  - `every printable activity has an entry`: `NotPrintable` (a set in the test: the Registry ids with no print sheet) ∪ entry group ids == `Registry.all.map(_.id).toSet`, and the two sets do not overlap; `Workbook.groups.flatMap(_.sources.map(_.id)).toSet subsetOf entries.flatMap(_.source.row.map(_.sourceId)).toSet`.
  - `every sheet token round-trips`: for each `Sheet` source, `canonical == token`.
  - `fixed seeds give the same pages`: for each `Sheet` source, `model(Lang.En, e.seed) == model(Lang.En, e.seed)` (two separate calls); seeds are distinct.
  - `Memory and Categories have no workbook row; Tic-tac-toe and Gomoku have no Open`.
  - `groups keep entry order and each group is contiguous`.
- [ ] **Step 2:** `sbt -batch "testOnly tandu.catalog.CatalogSpec"` → FAIL (does not compile: `Catalog` missing).
- [ ] **Step 3:** Implement `Catalog.scala` with a small helper per sheet activity (`sheet(key, name, presetId, tag = true)(tweak: C => C)`; level tag = that preset's name). Recipes per the spec's entry list (for example Math pyramids = Medium preset with `types = Set(Pyramids)`; Seek & Find count = `countSheetToken`, count-and-write = same with `answer = Write`; Letter Tracing picture words = Easy preset with `words = true, items = ""`). Fixed sources: Dot-to-Dot (`DotToDot.printSheetBody(rng)`, Open `activity/dot-to-dot/print`, row `dot-to-dot`); TTT/Gomoku/Battleships/Paper through `Workbook.byId(id).render(Ctx(lang, rng))` and its `printTitle`; Memory and Categories with their new public bodies.
- [ ] **Step 4:** run the spec → PASS; run `sbt -batch test` → all pass.
- [ ] **Step 5:** commit `catalog: the entry list of the print catalog`.

### Task 2: A public zoom view with actions

**Files:**
- Modify: `src/main/scala/tandu/ui/SheetBuilder.scala` (`previewBox`, `zoomView`), `styles.css` (`.sb-zoom__actions`, `.sb-zoom--actions`).
- Test: `e2e/sheet-builder.spec.ts` (existing zoom tests keep passing).

**Interfaces:**
- Produces: `SheetBuilder.showZoom(page: HtmlElement, actions: (() => Unit) => Seq[HtmlElement] = _ => Nil): () => Unit` mounts the large view on `document.body` and returns the close function. The actions are in a bar fixed at the bottom of the screen; a click in the bar does not close the view.

- [ ] **Step 1:** Refactor `previewBox` to call `showZoom` with a page element that appends the clone on mount (no behavior change).
- [ ] **Step 2:** `sbt -batch fastLinkJS` and `E2E_PORT=5175 npx playwright test e2e/sheet-builder.spec.ts` → PASS (the actions are tested in Task 4).
- [ ] **Step 3:** commit `sheet-builder: public zoom view with an action bar`.

### Task 3: Route, strings and the screen page

**Files:**
- Modify: `Router.scala` (`case Catalog`, route `root / "catalog" / endOfSegments`, serialize `"c"`, title), `Main.scala`, `i18n/Strings.scala` (`Catalog` case class and 5 instances), `styles.css`.
- Create: `src/main/scala/tandu/pages/CatalogPage.scala`
- Test: `e2e/catalog.spec.ts`

**Interfaces:**
- Produces: `Strings.Catalog(title, intro, printTitle, printCatalog, jumpTo, open, addToWorkbook, newBook, added /* "{}" = book name */, openBook, homeDesc, countCircle, countWrite)`; `CatalogPage.render(): HtmlElement`.
- Test ids: `cat-chip-<n>`, `cat-card-<n>` (also element id `cat-<n>`), `cat-print`, card number `.cat-num`, name `.cat-card__name`, level `.cat-card__level`, thumbnail `.cat-thumb`.

- [ ] **Step 1: Write failing e2e tests:**
  - `the page shows every entry with its number`: `/catalog` has 38 chips and 38 cards; card 1 `.cat-num` = "1", card 20 name = "Number pyramids" (en), level = "Medium".
  - `a chip scrolls to its example and marks it`: click `cat-chip-30` → `cat-card-30` in viewport and has class `is-marked`; it loses it later.
  - `thumbnails are drawn when near the screen`: on load card 38 has no `.printable`; after a chip tap to 38 it has one.
  - `language switch draws pages again`: Polish → card 1 header title is the Polish title.
  - `phone width: two cards per row, no horizontal scroll` (375 × 800).
- [ ] **Step 2:** run → FAIL (no route).
- [ ] **Step 3:** Implement route, strings, page: header, print button + `Pictures.bwToggle()`, chips, groups with header (glyph, tint, name), cards. Thumbnail: `IntersectionObserver` with `rootMargin = "400px"`, then `child <-- AppState.lang.signal.distinct.map(entry.page)`. Mark: `Var[Option[Int]]`, cleared after 2000 ms.
- [ ] **Step 4:** run → PASS; commit `catalog: the screen page with number chips`.

### Task 4: Large view: Open and Add to workbook

**Files:** Modify `CatalogPage.scala`, `styles.css`. Test `e2e/catalog.spec.ts`.

**Interfaces:**
- Consumes: `SheetBuilder.showZoom`, `Catalog.Entry.source.open/row`, `Storage.loadWorkbookBooks/saveWorkbookBooks`, `Workbook.Codec`, `Workbook.freshRecipe`.
- Test ids: `cat-open`, `cat-add`, `cat-book-<id>`, `cat-new-book`, `cat-added`, `cat-open-book`.

- [ ] **Step 1: Write failing e2e tests:**
  - `Open goes to the print page with the recipe`: card 20 → `cat-open` → URL `/activity/math-practice/print/pyramids.n20`; no `.sb-zoom` left.
  - `Add to workbook: a saved book`: storage with one book "Ola" → card 7 → `cat-add` → `cat-book-<id>` → `cat-added` contains "Ola"; storage rows of that book end with `{s: "sudoku", c: 1, p: "g4.shapes.easy.pp6"}`; `cat-open-book` → `/workbook/<id>`.
  - `Add to workbook: a new book`: empty storage → `cat-new-book` → one book with one row; link opens it.
  - `Memory has no Add; Tic-tac-toe has no Open`; `Esc closes the large view`.
- [ ] **Step 2:** run → FAIL.
- [ ] **Step 3:** Implement: a card click calls `showZoom(entry.page(lang), close => actions)`; close it on page unmount.
- [ ] **Step 4:** run → PASS; commit `catalog: large view with Open and Add to workbook`.

### Task 5: Print layout

**Files:** Modify `CatalogPage.scala`, `styles.css`. Test `e2e/catalog.spec.ts`.

- [ ] **Step 1: Write failing e2e tests:**
  - `printing gives 9 per page on A4 and every page fits`: `startPrinting`, `printA4`; `.cat-print-page` count = 5; cells per page 9,9,9,9,2; each page height ≤ 277 mm; each cell has one `.printable` and a number; the title is in page 1 only; no chips or buttons visible.
  - `the catalog is the same after a reload`: print-only text before and after reload is equal.
- [ ] **Step 2:** run → FAIL.
- [ ] **Step 3:** Implement: `printing` Var set by the button (then `Printable.print()`), `beforeprint` and `afterprint`; pages from `numbered.grouped(9)`; cell = numbered thumbnail + glyph + name + level; CSS zoom ~0.26, `break-inside: avoid`, `.cat-print-page + .cat-print-page { break-before: page }`.
- [ ] **Step 4:** run → PASS; commit `catalog: print layout, 3 × 3 on A4`.

### Task 6: Links from home and the workbook

**Files:** Modify `pages/HomePage.scala` (tile under `workbookHero`, test id `home-catalog`), `pages/WorkbookPage.scala` (ghost button in `listView`, test id `wbk-catalog`). Test `e2e/catalog.spec.ts`.

- [ ] **Step 1:** failing e2e: each link opens `/catalog`.
- [ ] **Step 2:** run → FAIL. **Step 3:** implement. **Step 4:** run → PASS; full `sbt -batch test` and full e2e suite.
- [ ] **Step 5:** commit `catalog: links from home and the workbook`.

### Task 7: Visual check

- [ ] Screenshots (desktop 1280, phone 375, print A4 pages) to the scratchpad; read them; fix what looks wrong (small numbers, unreadable thumbnails, cut cells, empty pages); commit fixes with tests where a test can pin them.
