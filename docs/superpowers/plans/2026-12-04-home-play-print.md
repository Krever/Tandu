# Home: Play or Print Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Split the app into a two-button Home, a Play hub and a Print hub, hide print modes on the play side, add cross links, a side switch and side-aware back targets, keep every old link working.

**Architecture:** A pure `Sides` helper classifies pages and modes; the router gets `Page.Play` and `Page.Print` (and `/catalog` decodes to Print). `ModeChooser` hides `print` tiles and opens the single way to play. The page header takes a reactive back target, a side switch and a cross-link row. HomePage becomes two cards; the old home body moves to `PlayPage`; `PrintPage` wraps the catalog body.

**Tech Stack:** Scala 3.8, Scala.js, Laminar 17, Waypoint 9, ScalaTest (node, no DOM), Playwright.

**Spec:** `docs/superpowers/specs/2026-12-04-home-play-print-design.md` (read its "Builder's calls" section: it fixes names, places and targets used below).

## Global Constraints

- `-Werror`: unused imports, symbols and values fail the build; discard assertions with `val _ = assert(...)`.
- ASD-STE100 for code comments and docstrings.
- All new labels in en, pl, es, fr, de. Page titles "Play — Tandu", "Print — Tandu" (and translated words).
- Activity routes, tool routes, `/workbook/…` and `/activity/<id>/print/<token>` unchanged; `/catalog` goes to `/print`.
- Stored filter state keeps its keys (tandu.kinds, tandu.favourites, tandu.favouritesOnly, tandu.hidden).
- e2e on port 5177: `sbt -batch fastLinkJS` then `E2E_PORT=5177 npx playwright test <files>`.
- Never commit `package-lock.json`. Commit trailer: both Co-Authored-By and Claude-Session lines.
- Keep the diff to `CatalogPage.scala`, `Strings.scala` and `styles.css` small and in separate places (another branch changes them): new strings go in a new `Strings.Sides` group placed right after `home`; new styles go in one new block after the header styles.

## Review Focus

1. A nested chooser under the single way to play (Memory, Sudoku variants): tapping a variant must not remount the outer body or show the chooser again — e2e "memory opens straight into its variants and a variant opens" in Task 2.
2. `/activity/<id>/print` of an activity with no print page (old or typed link): stays on the play side, back to `/play`, no "Also playable" — unit test in Task 1 (`sideOf`), e2e in Task 4.
3. Browser Back after `/catalog` → `/print` replace: one Back leaves the app page, no loop — e2e in Task 3 (`/catalog` lands on `/print` and history length does not grow).
4. Language switch on Home and hubs: labels change, no stale text — e2e in Task 5 (switch to Polish on Home).
5. Suggest from the Play hub lands on an activity page whose back goes to `/play`, not Home — e2e in Task 5.

---

### Task 1: Sides helper

**Files:**
- Create: `src/main/scala/tandu/Sides.scala`
- Test: `src/test/scala/tandu/SidesSpec.scala`

**Interfaces:**
- Consumes: `Page` (Task 3 adds `Page.Play`, `Page.Print`; do Task 3's enum change first inside this task so the code compiles: add the two cases and keep `Catalog` until Task 3 removes it).
- Produces:
  - `enum Side { case Play, Print }`
  - `Sides.PrintMode: String = "print"`; `Sides.isPrintMode(id: String): Boolean`
  - `Sides.printable: Set[String]` — activity ids whose catalog entries open `Page.Activity(id, "print" :: _)`
  - `Sides.sideOf(page: Page): Option[Side]` — Home → None; Play → Play; Print → Print; `Activity(id, "print" :: _)` → Print if `printable(id)` else Play; other Activity → Play; `Tool("paper")` → Print; other Tool → Play; Workbook / WorkbookShared → Print
  - `Sides.hub(side: Side): Page`
  - `Sides.backOf(page: Page): Option[Page]` — Home → None; Play / Print → Some(Home); `Workbook(Some(_))` and `WorkbookShared(_)` → Some(Workbook(None)); others → hub of side

- [ ] **Step 1: Write the failing tests** — `SidesSpec`:
  - `isPrintMode("print")` true; `"paper"`, `"in-app"` false.
  - `printable == Set("battleships","categories","dot-to-dot","guide-robot","letter-tracing","math-practice","maze","memory","seek-and-find","sudoku","word-builder","word-search")`.
  - every printable id is in `Registry.all`.
  - `sideOf`: Home None; `Activity("chess")` Play; `Activity("sudoku", List("print"))` Print; `Activity("sudoku", List("print","tok"))` Print; `Activity("chess", List("print"))` Play; `Tool("dice")` Play; `Tool("paper")` Print; `Workbook(None)` Print; `Workbook(Some("x"))` Print; `WorkbookShared("p")` Print.
  - `backOf`: Home None; Play → Home; Print → Home; `Activity("chess", List("in-app"))` → Play; `Activity("maze", List("print"))` → Print; `Tool("timer")` → Play; `Tool("paper")` → Print; `Workbook(None)` → Print; `Workbook(Some("x"))` → `Workbook(None)`.
- [ ] **Step 2:** `sbt -batch "testOnly tandu.SidesSpec"` → compile failure (no `Sides`).
- [ ] **Step 3:** Implement `Sides.scala`.
- [ ] **Step 4:** `sbt -batch "testOnly tandu.SidesSpec"` → PASS.
- [ ] **Step 5:** Commit `sides: classify pages and modes as play or print`.

### Task 2: Chooser hides print and opens the single way to play

**Files:**
- Modify: `src/main/scala/tandu/ui/Mode.scala` (`renderFor`, `chooser`)
- Test: `src/test/scala/tandu/ui/ModeChooserSpec.scala`, e2e `e2e/sides.spec.ts` (new)

**Interfaces:**
- Produces: `ModeChooser.shown(modes: List[Mode]): List[Mode]` (modes without print; all modes when none is left) and `ModeChooser.resolve(modes: List[Mode], segment: Option[String]): Option[Mode]` (the mode named by the segment, else the single shown mode, else None).

- [ ] **Step 1: Failing unit tests** (`Mode(id, _ => id, render = () => ???)` values; no DOM):
  - `shown` of in-app/print → in-app only; of seek/count/print → seek, count; of print only → print.
  - `resolve(inApp+print, None)` = in-app; `resolve(inApp+print, Some("print"))` = print; `resolve(inApp+print, Some("in-app"))` = in-app; `resolve(inApp+paper, None)` = None; `resolve(inApp+paper, Some("paper"))` = paper; `resolve(inApp+print, Some("bogus"))` = in-app; `resolve(inApp+paper, Some("bogus"))` = None.
- [ ] **Step 2:** run `testOnly tandu.ui.ModeChooserSpec` → fails to compile.
- [ ] **Step 3:** Implement; `renderFor` uses `resolve` on `path.lift(prefix.length)`, `.distinct`, and the chooser lists `shown(modes)`.
- [ ] **Step 4:** unit PASS.
- [ ] **Step 5: e2e** in `e2e/sides.spec.ts` (fails before Step 3 on the running build — link before and after):
  - for every activity id (the 33), `/activity/<id>`: `[data-testid="mode-print"]` count 0.
  - single way to play opens straight: for categories, dot-to-dot, guide-robot, letter-tracing, math-practice, maze, memory, sudoku, word-builder, word-search, jigsaw, minesweeper: `mode-in-app` count 0 and no top-level "How do you want to play?" heading. (Check what each one shows; Memory/Sudoku may show their variant chooser — that is the body.)
  - multi-way activities keep the chooser with only play tiles: chess shows `mode-in-app`, `mode-board`, `mode-lichess`; seek-and-find shows `mode-seek`, `mode-count`.
  - Review Focus 1: `/activity/memory` → tap the first variant tile → the game shows and the URL is `/activity/memory/in-app/<variant>`.
  - `/activity/sudoku/print` still shows the print page (sheet builder print button).
- [ ] **Step 6:** Commit `chooser: hide print modes and open the single way to play`.

### Task 3: Routes, titles, strings

**Files:**
- Modify: `Router.scala`, `Main.scala`, `i18n/Strings.scala` (new `Sides` group), `pages/WorkbookPage.scala` (catalog tile → `Page.Print`), `catalog` refs to `Page.Catalog`
- Create: `pages/PlayPage.scala`, `pages/PrintPage.scala` (stubs: header + title only; filled in Tasks 5 and 6)
- Test: `e2e/sides.spec.ts`

**Interfaces:**
- Produces: `Page.Play`, `Page.Print` (no `Page.Catalog`); routes `/play`, `/print`, legacy `/catalog` → `Page.Print` (listed after `/print` so encode gives `/print`); history state "p", "pr"; old "c" → Print. `Strings.Sides(play, print, playDesc, printDesc, alsoPrintable, alsoPlayable, switchLabel)`; `Strings.sides`.
- Main: when the page is Print and `window.location.pathname == "/catalog"`, `Routing.replace(Page.Print)`.

- [ ] **Step 1: e2e failing:** `/play` title "Play — Tandu"; `/print` title "Print — Tandu"; `/catalog` → URL `/print`, `history.length` unchanged by the replace (Review Focus 3); `/workbook` list loads; `/activity/sudoku/print/<a catalog token>` loads the print page; `/workbook` catalog tile → `/print`.
- [ ] **Step 2:** link + run → FAIL.
- [ ] **Step 3:** Implement. English: play "Play", print "Print", playDesc "Games and things to do together", printDesc "Worksheets and workbooks", alsoPrintable "Also printable", alsoPlayable "Also playable", switchLabel "Play or print". Translate for pl/es/fr/de.
- [ ] **Step 4:** unit + e2e PASS; fix `e2e/catalog.spec.ts` link test (home tile goes away in Task 5; for now only the `/catalog` URL expectations change to `/print`).
- [ ] **Step 5:** Commit `router: play and print pages, catalog link goes to print`.

### Task 4: Header back, switch, cross links

**Files:**
- Modify: `ui/Components.scala` (`header`), `pages/ActivityPage.scala`, `pages/ToolPage.scala`, `pages/WorkbookPage.scala`, `styles.css`
- Test: `e2e/sides.spec.ts`

**Interfaces:**
- Produces: `Components.header(title, back: Option[Signal[Page]], subtitle = None, brand = false, glyph = None, tint = None, switch: Option[Side] = None, links: Option[Signal[Option[(Signal[String], Page, String)]]] = None)` — the link tuple is (label, target, testid). Back button: `aria.label` "Back" (common.back), testid `header-back`. Switch: `nav` with two `a` elements `href="/play"`/`href="/print"`, testids `switch-play`, `switch-print`, the current one `aria-current="page"` and active class; clicks use `Routing.go` (preventDefault).
- ActivityPage: back = `Sides.backOf(currentPage)`; links: on play path of a printable activity → ("Also printable ›", `Activity(id, List("print"))`, `also-printable`); on print path of a printable activity → ("Also playable ›", `Activity(id)`, `also-playable`); the suggest bar only when not on a print path of a printable activity.
- ToolPage: back `Sides.backOf(Tool(id))`. Workbook list: `Some(Val(Page.Print))`; editor: books list.

- [ ] **Step 1: e2e failing:**
  - every printable activity: `/activity/<id>` shows `also-printable`; click → URL `/activity/<id>/print`; `also-playable` visible; `.activity-bar` count 0; click `also-playable` → `/activity/<id>`.
  - non-printable sample (chess, i-spy): `also-printable` count 0; `/activity/chess/print`: `also-playable` count 0, `header-back` → `/play` (Review Focus 2).
  - back targets: `/activity/chess/in-app` → `/play`; `/activity/maze/print` → `/print`; `/tool/dice`, `/tool/timer`, `/tool/paint` → `/play`; `/tool/paper` → `/print`; `/workbook` → `/print`.
- [ ] **Step 2:** FAIL. **Step 3:** implement (styles: `.side-switch`, `.side-links` in one block). **Step 4:** PASS + `sbt -batch test`. **Step 5:** commit `header: side back targets, cross links and the side switch`.

### Task 5: Home and Play hub

**Files:**
- Modify: `pages/HomePage.scala` (two cards), `pages/PlayPage.scala` (today's home activity section + tools Dice, Timer, Paint), `tools/Tool.scala` (`Tools.play` = Dice, Timer, Paint), `styles.css`, `Strings.scala` (drop strings nothing reads)
- Move tests: `e2e/move/smoke.spec.ts` home filter test → `/play`; `e2e/workbook.spec.ts` banner test → Print hub (Task 6; until then skip-free: go via `/workbook` directly); `e2e/catalog.spec.ts` link test → `home-print`.

**Interfaces:**
- Home: header `back=None, brand=true` + tagline; `nav.home-sides` with `a.home-side` testids `home-play`, `home-print`, each with glyph, word, desc, chevron.
- Play hub: header back Home, title `sides.play`, `switch = Some(Side.Play)`, then the activity section, then tools `Tools.play`.
- `HomePage.workbookHero()` moves to `PrintPage` (Task 6).

- [ ] **Step 1: e2e failing:** Home has exactly two `.home-side` links, `home-play` → `/play`, `home-print` → `/print`; Home has no `.activity-grid`, no `.workbook-hero`. Play hub: filter test (moved), favourites pill and Suggest card present, tool tiles Dice/Timer/Paint present and Paper absent, `switch-print` → `/print`, `header-back` → `/`. Review Focus 4: language switch on Home → Polish labels on both cards. Review Focus 5: Suggest on `/play` lands on `/activity/<x>` and `header-back` → `/play`.
- [ ] **Step 2:** FAIL. **Step 3:** implement (Home cards: full width stacked on phone, two columns from 640px, big glyph, friendly tint, focus ring). **Step 4:** PASS + `sbt -batch test`. **Step 5:** commit `home: play or print; play hub with activities and tools`.

### Task 6: Print hub

Before starting: `git log main --oneline -3`. If main has the catalog fixes, `git merge main` first and build on the fixed catalog page.

**Files:**
- Modify: `pages/CatalogPage.scala` (split `render()` into the header-free `content(): Seq[Modifier[HtmlElement]]` and remove its header), `pages/PrintPage.scala`, `Main.scala` (Print → `PrintPage.render()`), `styles.css`
- Test: `e2e/sides.spec.ts`, `e2e/catalog.spec.ts` (`/catalog` URLs → `/print`), `e2e/workbook.spec.ts` (banner test from the Print hub)

**Interfaces:**
- Print hub: header back Home, title `sides.print`, subtitle catalog intro, `switch = Some(Side.Print)`; then workbook hero (moved from HomePage, class `workbook-hero`, → `/workbook`); then `CatalogPage.content()`; then a Paper tile (testid `print-paper`) → `/tool/paper`.

- [ ] **Step 1: e2e failing:** `/print`: `.workbook-hero` is the first card after the header, catalog groups present, `print-paper` after the last catalog group; an example card opens its print page (per the fixed catalog); `switch-play` → `/play`; `header-back` → `/`.
- [ ] **Step 2:** FAIL. **Step 3:** implement. **Step 4:** PASS, full `sbt -batch test` and the full e2e suite (2 Battleships P2P tests need the internet). **Step 5:** commit `print: print hub with the workbook card, the catalog and paper`.

### Task 7: Visual check

- [ ] Screenshots at 390×844 and 1280×900 of `/`, `/play`, `/print`, `/activity/maze`, `/activity/chess`, `/activity/sudoku/print` into the scratchpad `shots-home/`; read each PNG; fix what looks unfinished (commit `style: …`).
