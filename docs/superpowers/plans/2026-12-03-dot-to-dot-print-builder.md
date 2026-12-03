# Dot-to-Dot Print Builder Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Put the Dot-to-Dot print page on the shared sheet builder (dot
level, label sequence, puzzles per page, hint picture, pages) and make every
label clearly belong to one dot, by a rule measured in mm on paper.

**Architecture:** A new pure file `DotGeometry.scala` holds everything that
needs no DOM: outline simplification, dot choice (the IoU measure is passed
in as a function), view transform, label sizes, label placement and the
clarity rule. `DotToDot.scala` keeps the canvas work (raster, mask, contour,
detail layer) and makes puzzles per (picture, recipe, board, labels) with a
session cache. `DotToDotSheet.scala` is the sheet builder spec: recipe,
codec, presets, deck dealing, page body and form. The workbook row uses the
same spec.

**Tech Stack:** Scala 3.8 / Scala.js / Laminar 17, ScalaTest on Node
(`sbt -batch test`), Playwright e2e.

**Spec:** `docs/superpowers/specs/2026-12-03-dot-to-dot-print-builder-design.md`
(read the "Builder's calls" section at its end too).

## Global Constraints

- Dots: up to 15 / up to 30 / up to 45. Labels: `1, 2, 3` / `2, 4, 6` /
  `5, 10, 15` / `10, 20, 30` / `A, B, C`. Puzzles per page: 1 / 2 / 4.
- Presets: Easy = up to 15, `1, 2, 3`, 1 per page, hint on. Medium = up to
  30, `1, 2, 3`, 2 per page, hint on. Hard = up to 45, `1, 2, 3`, 2 per
  page, hint off.
- Clarity: `other ≥ own × 1.6` and `other − own ≥ 1.2 mm` on paper (may be
  tuned up, never below), plus no label on a dot, the start ring or another
  label. It must hold on rendered sheets for every level × board size.
- Label text at least about 2.5 mm high (digit cap height) on every board.
- Letters: the capitals of the app language (`LetterTracingSheet.alphabet`);
  most dots = min(level maximum, alphabet length).
- Page k does not change when pages are added; no picture repeats within a
  page; deck: no picture twice before all passing pictures came once.
- Every sheet fits one A4 page (printable ≤ 275 mm high in the e2e check).
- Old workbook rows (`dot-to-dot`, no params) print the Hard recipe.
- Book presets: age 4–5 Easy, age 6–7 Medium, travel Medium.
- At least 40 passing pictures per level (report if not met).
- Scala `-Werror`; discard assertions with `val _ = assert(...)`.
- ASD-STE100 for comments and docstrings.
- e2e: `sbt -batch fastLinkJS` first, then `E2E_PORT=5174 npx playwright test <files>`.
- Never commit `package-lock.json`. Commit messages end with
  `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

## Review Focus

1. Polish letter labels (32 letters, wide `Ą`, `Ł`, `Ż`) on a 4-per-page
   board: all labels clear and inside the board → e2e in Task 6.
2. Three-digit labels (`10, 20, 30` up to 450) on a 4-per-page board: no
   label runs out of the board square → e2e in Task 6 (label boxes inside
   the svg box).
3. A change of app language while `A, B, C` is on gives that alphabet →
   unit test in Task 4 (`labelTexts` per language).
4. A stored or shared book with a `dot-to-dot` row without params → Hard
   (2 puzzles, no hint) → e2e in Task 7.
5. 10 pages × 4 per page: generation ends, every page is full, no repeat in
   a page → e2e in Task 6 and unit test of `deal` in Task 4.

---

## File structure

- Create `src/main/scala/tandu/activities/DotGeometry.scala` — pure geometry.
- Create `src/main/scala/tandu/activities/DotToDotSheet.scala` — sheet spec.
- Modify `src/main/scala/tandu/activities/DotToDot.scala` — tracing uses
  `DotGeometry`; puzzle cache; print mode = `SheetBuilder.printPage`; lab.
- Modify `src/main/scala/tandu/activities/LetterTracingSheet.scala` —
  `alphabet` becomes public.
- Modify `src/main/scala/tandu/i18n/Strings.scala` — `DotForm`,
  `printTitleLetters`.
- Modify `src/main/scala/tandu/workbook/Workbook.scala` — sheet source with a
  default, book presets.
- Modify `styles.css` — `dts-*` sheet rules replace `.dots-print-*`.
- Tests: `src/test/scala/tandu/activities/DotGeometrySpec.scala`,
  `src/test/scala/tandu/activities/DotToDotSheetSpec.scala`,
  `e2e/dot-to-dot.spec.ts` (rewrite), `e2e/workbook.spec.ts` (add).

---

### Task 1: DotGeometry — outline, dots, view

**Files:**
- Create: `src/main/scala/tandu/activities/DotGeometry.scala`
- Modify: `src/main/scala/tandu/activities/DotToDot.scala` (delete the moved code, call `DotGeometry`)
- Test: `src/test/scala/tandu/activities/DotGeometrySpec.scala`

**Interfaces:**
- Produces:
  - `type Pt = (Double, Double)`; `val View = 100.0`; `val Pad = 9.0`
  - `rdp`, `rdpClosed`, `simplifyToCount(pts, target, maxTol)`, `spaceOut(pts, minGap)`, `inside(poly, x, y)` (moved, unchanged behaviour)
  - `final case class DotRecipe(minDots: Int, maxDots: Int, iou: Double)`
  - `def chooseDots(contour: Vector[Pt], recipe: DotRecipe, gapPx: Double, iouOf: Vector[Pt] => Double): Option[Vector[Pt]]`
  - `final case class ViewFit(pts: Vector[Pt], imgX: Double, imgY: Double, imgSize: Double)`
  - `def toView(raster: Vector[Pt], rasterSide: Double): ViewFit`
  - `def viewScale(raster: Vector[Pt]): Double` (view units per raster px)

- [ ] **Step 1: Write failing tests** `DotGeometrySpec`:
  - `"spaceOut keeps every gap at least minGap, also the closing pair"`.
  - `"chooseDots: the coarsest outline that meets the IoU, never more than maxDots"`:
    a 400-point circle contour, `iouOf = p => if p.size >= 12 then 0.95 else 0.5`,
    recipe `DotRecipe(6, 15, 0.9)`, gap 5 → `Some(d)` with `12 <= d.size && d.size <= 15`;
    same with `maxDots = 10` → `None`.
  - `"chooseDots tops a simple outline up to minDots"`: `iouOf = _ => 1.0`,
    `DotRecipe(18, 45, 0.94)` → size ≥ 18 (for a contour long enough).
  - `"toView fits the outline in the padded view, centred"`: all points in
    `[Pad, View − Pad]`, longer side spans `View − 2·Pad`.
- [ ] **Step 2:** `sbt -batch "testOnly tandu.activities.DotGeometrySpec"` → FAIL (not found).
- [ ] **Step 3:** Move the code from `DotToDot.scala` (rdp … chooseDots,
  inside, the view part of `assemble`); `chooseDots` takes the recipe, the gap
  and `iouOf` instead of the constants and `polygonIoU`.
- [ ] **Step 4:** Tests pass; `sbt -batch fastLinkJS`; `E2E_PORT=5174 npx playwright test e2e/dot-to-dot.spec.ts -g in-app` passes.
- [ ] **Step 5:** Commit `dot-to-dot: pure outline and dot choice in DotGeometry`.

### Task 2: DotGeometry — boards, labels, placement, clarity rule

**Files:**
- Modify: `src/main/scala/tandu/activities/DotGeometry.scala`, `DotToDot.scala` (use it)
- Test: `src/test/scala/tandu/activities/DotGeometrySpec.scala`

**Interfaces:**
- Produces:
  - `enum Board(val squareMm: Double, val fontMm: Double, val dotRMm: Double, val ringMm: Double, val gapMm: Double)`:
    `One(180, 5.0, 1.1, 3.0, 7.0)`, `Two(112, 3.8, 0.9, 2.4, 5.5)`,
    `Four(86, 3.5, 0.8, 2.2, 5.0)`, `InApp(100, 3.2, 1.4, 2.6, 4.3)`
    (starting values; Task 9 tunes). `def mm: Double` (mm per view unit),
    `def font`, `dotR`, `ringR` in view units.
  - `val ClearRatio = 1.6`, `val ClearGapMm = 1.2`
  - `final case class Dot(x: Double, y: Double, text: String, lx: Double, ly: Double, hw: Double, hh: Double)` (label centre and half box, view units)
  - `def labelBox(text: String, board: Board): (Double, Double)` — half width, half height
  - `def placeLabels(pts: Vector[Pt], texts: Vector[String], board: Board): Vector[Dot]`
  - `final case class Clarity(own: Double, other: Double)` (mm); `def clarity(dots: Vector[Dot], i: Int, board: Board): Clarity`
  - `def unclear(dots: Vector[Dot], board: Board): Vector[Int]` — indices that break the rule or touch a dot, the start ring or a label
  - `def startIndex(view: Vector[Pt], board: Board): Int` (topmost ring-clear dot, as today)

- [ ] **Step 1: Calibrate the label box.** Scratch Playwright script on the
  dev server: an SVG `<text font-weight=600>` in the app font, font-size 10,
  `getBBox()` of each of `0-9`, `A-Z`, `ĄĆĘŁŃÓŚŹŻÄÖÜÑ`. Write the advance
  table (em per char, wide/narrow classes) and the box height in em into
  `labelBox` so the model box equals the DOM box within 5%.
- [ ] **Step 2: Write failing tests.** Shapes in view units:
  dense circle (45 points, r 40), "legs" (a U with two parallel edges 4 mm
  apart on paper), a 10-point star with sharp spikes, a zig-zag. For each
  `Board` in `One, Two, Four` and each label set — `1..45`,
  `10, 20 … 450`, Polish letters `"AĄBCĆDEĘFGHIJKLŁMNŃOÓPRSŚTUWYZŹŻ"` — after
  `spaceOut(shape, board.gapMm / board.mm)`: `unclear(placeLabels(...)) == Vector()`.
  Plus `"unclear flags a label as near another dot as its own"` (hand-made
  `Dot` vector), `"clarity in mm scales with the board"` and
  `"labelBox: three digits and W are wider than one digit"`.
- [ ] **Step 3:** Run → FAIL.
- [ ] **Step 4: Implement.** Candidates: 24 angles × 6 gaps; for angle θ the
  box centre is the dot plus the direction × (gap + hw·|cosθ| + hh·|sinθ|),
  gap_k = dot clearance + k·0.18·font. Costs as today (collision 1000,
  off-board 10 000, on line 40, inside 30, farther 3, off-axis 3); a
  position that breaks the clarity rule costs a collision. Three passes.
  Ring of dot 0 = `ringR`.
- [ ] **Step 5:** Tests pass. `DotToDot` places labels with `Board.InApp`
  (in-app board draws `d.text`). Commit `dot-to-dot: label placement with a
  clarity rule in mm`.

### Task 3: DotToDot — puzzles per recipe, board and labels

**Files:** Modify `src/main/scala/tandu/activities/DotToDot.scala`

**Interfaces:**
- Consumes: Task 1 and 2.
- Produces:
  - `final case class Puzzle(emoji: String, dots: Vector[DotGeometry.Dot], imageUrl: String, detailUrl: String, imgX: Double, imgY: Double, imgSize: Double)`
  - `val pool: Vector[String]` (the emoji list, public)
  - `def sheetPuzzle(emoji: String, recipe: DotRecipe, board: Board, labels: Vector[String]): Either[String, Puzzle]` — cached per session (only when `Pictures.colorFontFinal`); `labels.size >= recipe.maxDots`; tries gap ×1, then ×1.4; `Left` when no gap gives `unclear == empty`. `imageUrl` is "" (print does not use it).
  - `def starPuzzle(board: Board, labels: Vector[String]): Puzzle`
  - `makePuzzle(rng, avoid)` (in-app) = recipe `DotRecipe(18, 44, 0.94)`, `Board.InApp`, labels 1..n.

- [ ] **Step 1:** Split the trace into `prepare(emoji): Either[String, Prepared]` (raster, comp, contour, detail URL) and `dotsFor(prepared, recipe, board, gapFactor)`; the gap in px = `board.gapMm / board.mm / viewScale(contour) × gapFactor`.
- [ ] **Step 2:** `sbt -batch fastLinkJS` and the in-app e2e passes (dots 15…60).
- [ ] **Step 3:** Commit `dot-to-dot: puzzles per recipe, board and labels`.

### Task 4: DotToDotSheet — recipe, codec, presets, labels, deck

**Files:**
- Create `src/main/scala/tandu/activities/DotToDotSheet.scala`
- Modify `LetterTracingSheet.scala` (`def alphabet(lang: Lang): String` public)
- Test `src/test/scala/tandu/activities/DotToDotSheetSpec.scala`

**Interfaces:**
- Produces:
  - `enum Level(val most: Int, val fewest: Int, val iou: Double)`: `D15(15, 6, 0.85)`, `D30(30, 12, 0.91)`, `D45(45, 18, 0.94)`
  - `enum Labels`: `N1, By2, By5, By10, Abc` (tokens `n1 by2 by5 by10 abc`)
  - `enum PerPage(val n: Int, val board: Board)`: `X1(1, One)`, `X2(2, Two)`, `X4(4, Four)`
  - `final case class SheetConfig(level: Level, labels: Labels, perPage: PerPage, hint: Boolean)`
  - `val sheetPresets` (ids `easy`, `medium`, `hard`), `encodeConfig`, `decodeConfig`, `presetToken(id)`, `tokenSummary(token)`
  - `val legacyConfig: SheetConfig` (= Hard)
  - `def labelTexts(labels: Labels, lang: Lang, n: Int): Vector[String]`
  - `def recipe(c: SheetConfig, lang: Lang): DotRecipe` (cap by alphabet length for `Abc`)
  - `def deal[A, B](pool: Vector[A], perPage: Int, pages: Int, rng: Random, make: A => Option[B], fallback: () => B): Vector[Vector[B]]`

- [ ] **Step 1: Write failing tests:**
  - presets encode to `d15.n1.x1.hint`, `d30.n1.x2.hint`, `d45.n1.x2`; round trip of all 3 × 5 × 3 × 2 configs.
  - tolerant decode: `""` → Easy; `"x4.abc"` → Easy with Abc, X4, hint off; `"zz.d99.by5"` → D15 By5 X1 hint off; any order.
  - `legacyConfig == hard`.
  - `labelTexts(By10, En, 45).last == "450"`, `By2 … "2","4"`, `labelTexts(Abc, Pl, 32).last == "Ż"`, De ends `"Ü"`, Es contains `"Ñ"` after `"N"`.
  - `recipe(D45 + Abc, En).maxDots == 26`, `recipe(D45 + Abc, Pl).maxDots == 32`, `recipe(D15 + Abc, Pl).maxDots == 15`, numbers `D45 → 45`.
  - deal: no repeat within a page; first `pool-pass` dealt items are distinct; failing items never appear; `deal(..., 3, …)` pages equal the first 3 of `deal(..., 5, …)` with the same seed; all-failing pool → fallback fills every slot; 2 passing items with 4 per page → ends, 2 fallbacks per page.
  - `tokenSummary("d30.by2.x4")` (English) == `"Up to 30 · 2, 4, 6"`; preset token → preset name.
- [ ] **Step 2:** Run → FAIL.
- [ ] **Step 3:** Implement (strings of Task 5 needed for the summary: add `DotForm` here, all 5 languages — fields `dots, upTo15, upTo30, upTo45, labels, perPage, hint, presetEasy, presetMedium, presetHard, newSheet`, plus `DotToDotOff.printTitleLetters`).
- [ ] **Step 4:** Tests pass. Commit `dot-to-dot: sheet recipe, codec, presets and deck`.

### Task 5: (folded into Task 4 — strings)

### Task 6: Sheet pages, body, form, print mode

**Files:** `DotToDotSheet.scala`, `DotToDot.scala`, `styles.css`, `e2e/dot-to-dot.spec.ts`

**Interfaces:**
- Produces: `final case class DotPage(puzzles: Vector[DotToDot.Puzzle])`;
  `lazy val sheetSpec: SheetBuilder.Spec[SheetConfig, DotPage]` (prefix `dtd`,
  title `printTitleLetters` for Abc else `printTitle`).
- Page layout: body 186 × 245 mm; cells `dts-board` (dashed cut line) in a
  grid: X1 one cell, X2 two rows, X4 2 × 2; inside, the square `dts-svg`
  (`squareMm`) and, when hint on, `dts-hint` (picture-font text, about 17% of
  `squareMm`) in the cell corner of the free strip. Labels `dts-num`
  (font-size = `board.font` view units), marks `dts-mark`, ring `dts-start`,
  arrow `dts-close`, detail layer `dots-detail`. Add `.dts-hint` to the
  content-picture list.

- [ ] **Step 1: Write failing e2e** (`guardConsole`, English unless stated):
  - presets fill the form and URL (`dtd-preset-medium` → `/print/d30.n1.x2.hint$`; Hard → `d45.n1.x2$`, hint switch off).
  - URL read back: `/print/d30.by5.x4.p2` → pills active, page label `1 / 2`.
  - for tokens `d15.n1.x1.hint`, `d30.n1.x2.hint`, `d45.n1.x2`, `d45.by2.x2`, `d30.by5.x2`, `d45.by10.x4`, `d30.abc.x4` (Polish), `d15.abc.x1`: boards count = per page; printed page 1 emoji and label texts equal the preview; printable ≤ 275 mm; last board ends ≤ 25 mm from the printable bottom; every label box inside its svg box; no emoji twice in a page; screenshot `/tmp/dtd-<token>.png`.
  - clarity on rendered sheets for every level × per page (9 tokens, `n1`): for each label, `own`/`other` from `getBBox()` and circle centres, × (svg width mm / 100): `other ≥ 1.6·own` and `other − own ≥ 1.2`; label font cap height (`font-size × 0.7` in mm) ≥ 2.4.
  - `d30.n1.x4.p10`: 10 printed pages, 4 boards each, no repeat in a page.
- [ ] **Step 2:** Run → FAIL.
- [ ] **Step 3:** Implement pages (`deal` + `sheetPuzzle` + `starPuzzle`), body, form (rows: dots, labels, per page pills; hint `flag`), print mode `SheetBuilder.printPage(sheetSpec, id, RulesCard…)`; delete `printSheetBody`, `renderOffline`, `printablePuzzle`, old `.dots-print-*` CSS.
- [ ] **Step 4:** e2e passes. Commit `dot-to-dot: print page on the sheet builder`.

### Task 7: Workbook row

**Files:** `Workbook.scala`, `e2e/workbook.spec.ts`

- [ ] **Step 1: Write failing e2e:** a book with `{ s: "dot-to-dot", c: 1 }` (no `p`) prints one sheet with 2 `.dts-board` and no `.dts-hint`; a row with `p: "d15.n1.x1.hint"` shows summary "Easy" and prints 1 board with a hint; the row editor shows the `dtd-` form. The default book still lists "Dot to Dot".
- [ ] **Step 2:** Run → FAIL.
- [ ] **Step 3:** `sheetSource(..., default: Option[C] = None)`; dot-to-dot uses `DotToDotSheet.sheetSpec` with `Some(legacyConfig)`; presets: age 4–5 `dotRow("easy")`, age 6–7 and travel `dotRow("medium")`.
- [ ] **Step 4:** e2e passes (`e2e/workbook.spec.ts`). Commit `workbook: dot-to-dot row with settings`.

### Task 8: Lab per level and pool tuning

**Files:** `DotToDot.scala`, `e2e/dot-to-dot.spec.ts`

- [ ] **Step 1: Write failing e2e:** `/activity/dot-to-dot/lab/levels` shows
  `[data-testid=dtd-lab-count-<level>-<board>-<labels>]` for every level ×
  board with `n1` and every level × labels on `four`; each count ≥ 40
  (timeout 240 s).
- [ ] **Step 2:** Run → FAIL.
- [ ] **Step 3:** Implement the summary page (loop pictures outside, reuse
  `prepare` per picture) and per-level rows on the `/lab/N` cards. Tune the
  IoU targets and fewest dots per level until each count ≥ 40, or report the
  shortfall.
- [ ] **Step 4:** e2e passes. Commit `dot-to-dot: lab per level; tuned levels`.

### Task 9: Visual check

- [ ] Screenshots of the presets, of 4 per page and of each label kind; read
  them; fix what looks wrong (label sizes, empty space, overflow) with a
  test first where a test can show it. Commit each fix.
