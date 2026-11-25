# Math Puzzles Print Builder Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the Math drill print with a sheet-builder page of six self-checking puzzle page types (Practice rows, Secret word, Number pyramids, Math path, Colour by answer, Balance scales), a five-control form, three presets, answer pages and one workbook row kind with settings.

**Architecture:** One sum generator (`MathSums`) with the crossing-ten rule feeds six page generators (`MathPuzzles`, pictures in `MathArt`). `MathSheet` holds the recipe, codec, pages (one puzzle page per sheet page, via `SheetBuilder.withAnswers`), print bodies, form and the builder spec. The in-app math game does not change.

**Tech Stack:** Scala 3.8 / Scala.js, Laminar 17, scalatest on Node (`sbt test`), Playwright (`npx playwright test`).

**Spec:** `docs/superpowers/specs/2026-11-24-math-puzzles-print-builder-design.md`

**Prototype (the guide for layout and sizes):** `/private/tmp/claude-501/-Users-krever-Projects-priv-tandu/b9301b88-c11f-4436-bfdd-ae84ada5c38a/scratchpad/math-puzzles/index.html` (https://claude.ai/artifact/6jtV1HczB4Aj6pVxvMQUrH).

## Global Constraints

- Branch `math-puzzles-print-builder` from `main`; one commit per task (prefix `math:`), ending with `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- `-Werror`; comments in ASD-STE100; strings in all 5 languages (en, pl, es, fr, de).
- `sbt -batch fastLinkJS` before every Playwright run; e2e print specs use `guardConsole(test, expect)` and `printA4` from `e2e/helpers.ts`.
- Objects that read the router at start use `lazy val`.
- The in-app math game behaves as before. Other sheets do not change behaviour.
- Operations: + and − together, both numbers ≥ 1, never a negative result, nothing above the range.
- Crossing a ten: `a + b` crosses when `a % 10 + b % 10 > 10`; `a − b` when `a % 10 ≠ 0` and `a % 10 < b % 10` (the ones step goes past the next ten). 7 + 5, 13 − 6, 34 + 28 cross; 3 + 7, 12 + 8, 20 − 5, 10 − 3, 60 + 40 do not.
- Crossing off: no printed or computed sum crosses. On: at least half of the printed sums whose answer allows it, and at least one computed sum per pyramid and per scale where the numbers allow it.
- Presets (answers off): Easy = Math path + Practice rows, 10, pictures on; Medium = Secret word + Number pyramids + Math path + Colour by answer, 20, crossing off; Hard = Secret word + Number pyramids + Math path + Balance scales, 100, crossing on.

## Calls made in this plan (not in the spec)

- Sum choice is exhaustive, not random tries: list every `a ± b` for the answer inside the range, keep the ones that match the wanted crossing (fall back to all), drop the ones already on the page (fall back), pick one. A non-crossing sum always exists (`(t−1) + 1`, or `2 − 1` for 1).
- Crossing on: on a page, `ceil(3/4)` of the sums whose answer can cross are asked to cross (chosen at random), the rest are asked not to. This gives "at least half" and still some variety.
- Pyramid crossing: a relation `x + y = z` "crosses any way" when `x + y` or `y + x` crosses; "crosses every way" when both do. Off: no relation crosses any way. On: at least one relation with a blank brick crosses every way.
- Pyramid blanks: as the prototype — blank bricks in shuffled order while the pyramid stays solvable brick by brick (a brick is found when it is the only unknown of a triangle). Top in `[range/2, range]`, base bricks ≥ 1.
- Scales: left pan `[a, ?]` (order random), right pan `[T]` or `[b, c]`; the missing weight is on the left or the right at random (mirror). `T` in `[max(5, range/2), range]`.
- Math path targets: pictures 4..8; 10 → 6..10; 20 → 11..19; 100 → 30..95. Decoys are `T ± 1` or `T ± 2` within `1..range` (`1..10` for pictures). Grid 5 columns × 6 rows; START top left, 🏁 bottom right; the path is self-avoiding, one cell wide (no path cell touches an earlier one except its predecessor), at least `rows + cols + 2` cells.
- Secret word decoy letters come from the letters of that language's word bank (no new alphabet data). Values per word are distinct in `2..range`; up to 5 decoys while values remain.
- Colour by answer: colour values distinct in `2..range`; colours are an enum `Paint` (white, red, pink, orange, yellow, green, lightBlue, blue, purple, brown, grey, black) with names in strings; "white" shows as "leave white".
- Answer page: each puzzle page rendered solved at scale 0.45 inside a 2 × 2 grid (`AnswersPerPage = 4`).
- Source id in the workbook: `math`; old rows `math-easy|medium|hard` map through `presetRows("math", MathSheet.sheetSpec)`.

## Review Focus

1. Crossing off at 20 or 100 on pyramids and scales → no hidden sum crosses (child never meets a crossing they were not asked for). (Task 3 unit: every relation and pan total over seeds.)
2. Crossing on at 100 with Colour by answer (100 sums, few distinct answers) → page still built quickly, at least half cross. (Task 2 unit: time and ratio over seeds.)
3. A hand-edited URL (`n15`, `pics` with `n100`, `cross` with `n10`, empty types `-`, unknown parts) → a valid recipe: range snaps to 10/20/100, pictures off above 10, crossing off at 10, at least one type. (Task 4 unit.)
4. Polish/German word banks with letters like Ł, Ż, Ä, ß → Secret word letters are single upper-case letters that appear in the key. (Task 2 unit with `Lang.Pl` and `Lang.De`.)
5. Every page type at every range fits one A4 page, solved answer pages too. (Task 5 e2e height check per type.)

---

### Task 1: Sums with the crossing rule

**Files:** Create `src/main/scala/tandu/activities/MathSums.scala`; Test `src/test/scala/tandu/activities/MathSumsSpec.scala`.

**Interfaces:**
- Produces (in `MathSums`):
  - `final case class Sum(a: Int, plus: Boolean, b: Int)` with `def value: Int`, `def crosses: Boolean`, `def text: String` (`"7 + 5"`, `"13 − 6"` with U+2212).
  - `def all(answer: Int, range: Int): Vector[Sum]`; `def canCross(answer: Int, range: Int): Boolean`.
  - `def sumFor(answer: Int, range: Int, cross: Boolean, used: Set[Sum], rng: Random): Sum` (the exhaustive pick in "Calls").
  - `def sums(answers: Vector[Int], range: Int, crossing: Boolean, rng: Random): Vector[Sum]` — page level: no repeats where possible; crossing plan as in "Calls"; at range 10 never crossing.
  - `val Ranges: Vector[Int] = Vector(10, 20, 100)`.

- [ ] Step 1: Failing tests:

```scala
test("crossing edges") // Sum(7,true,5), Sum(13,false,6), Sum(34,true,28) cross; Sum(3,true,7), Sum(12,true,8), Sum(20,false,5), Sum(10,false,3), Sum(60,true,40) do not
test("all: value, range, no negatives, both numbers ≥ 1") // every answer 1..range, every range
test("canCross") // canCross(10, 20) == false, canCross(20, 20) == false, canCross(11, 20), canCross(5, 20) (12 − 7), !canCross(t, 10) for all t
test("sums: off never crosses; on crosses at least half of the crossable") // ranges 20, 100; 200 seeds; 30 random answers per page
test("sums: no repeats when enough sums exist") // 30 answers in 11..19 at 20
test("sums: 100 answers at 100 take < 50 ms") // Review Focus 2
```

- [ ] Step 2: `sbt -batch "testOnly tandu.activities.MathSumsSpec"` → compile error.
- [ ] Step 3: Implement.
- [ ] Step 4: Run → pass; `sbt -batch test` → pass.
- [ ] Step 5: Commit `math: sums with the crossing-ten rule` (with the spec and this plan).

---

### Task 2: Practice rows, Secret word, Math path, Colour by answer

**Files:** Create `src/main/scala/tandu/activities/MathPuzzles.scala`, `src/main/scala/tandu/activities/MathArt.scala`; Test `src/test/scala/tandu/activities/MathPuzzlesSpec.scala`.

**Interfaces:**
- Consumes: `MathSums.{Sum, sums, sumFor}`; `WordSearch.normalize`, `WordBank.forLang(lang)`.
- Produces (in `MathPuzzles`; every generator takes `(range: Int, crossing: Boolean, …, rng: Random)` and the caller passes `crossing = false` at 10):
  - `enum Row { case Count(emoji: String, n: Int); case PicAdd(emoji: String, a: Int, b: Int); case TakeAway(emoji: String, total: Int, removed: Int); case Calc(sum: Sum); case Missing(sum: Sum); case Compare(a: Int, b: Int) }` with `def answer: String`.
  - `def practice(range, crossing, pictures: Boolean, rng): Vector[Row]` — pictures (only at 10): 12 rows of Count/PicAdd/TakeAway; numbers: 30 rows of Calc (both signs)/Missing/Compare.
  - `final case class Word(word: String, sums: Vector[Sum], key: Vector[(Int, Char)])` (key sorted by number); `def secretWords(range, crossing, lang: Lang, rng): Vector[Word]` — 3 different words, 4..7 letters.
  - `final case class PathCell(value: Int, sum: Option[Sum], emoji: Option[String])`, `final case class MathPath(target: Int, cells: Vector[Vector[PathCell]], path: Set[(Int, Int)])`; `def mathPath(range, crossing, pictures, rng): MathPath` (sizes in "Calls").
  - In `MathArt`: `enum Paint(val hex: String)` (values in "Calls"); `final case class Art(id: String, rows: Vector[String], paints: Map[Char, Paint])`; `val library: Vector[Art]` (≥ 8: fish, heart, house, cat, tree, boat, star, flower; 10 × 10; ≤ 5 paints).
  - `final case class Mosaic(art: Art, values: Map[Char, Int], sums: Vector[Vector[Sum]])`; `def colourByAnswer(range, crossing, art: Art, rng): Mosaic`.

- [ ] Step 1: Failing tests (every range 10/20/100, crossing off and on above 10, 100 seeds unless stated):

```scala
test("practice: 12 picture rows at 10 with pictures, 30 number rows otherwise; answers in range, no negatives")
test("practice: crossing off never crosses (Calc and Missing)")
test("secret word: 3 different words of 4..7 letters from the bank of the language; each letter's sum equals its key number; key numbers distinct; every word letter is in the key") // Lang.En, Lang.Pl, Lang.De (Review Focus 4)
test("secret word: at least one decoy letter not in the word")
test("math path: the target cells are exactly the path; the path joins START and the flag, one cell wide (ends have 1 path neighbour, others 2); decoys are T±1 or T±2 and never T")
test("math path with pictures: values in 1..10, emoji count equals the value")
test("art library: ≥ 8 pictures, 10 × 10, ≤ 5 paints, every letter has a paint")
test("colour by answer: every square's sum equals its paint's value; values distinct; crossing rule holds")
```

- [ ] Step 2: `sbt -batch "testOnly tandu.activities.MathPuzzlesSpec"` → compile error.
- [ ] Step 3: Implement. Draw the pixel pictures by hand (rows of letters, as the prototype's `ART`).
- [ ] Step 4: Run → pass; `sbt -batch test` → pass.
- [ ] Step 5: Commit `math: practice rows, secret word, math path, colour by answer`.

---

### Task 3: Number pyramids and Balance scales

**Files:** `MathPuzzles.scala`, `MathPuzzlesSpec.scala`.

**Interfaces:**
- Produces:
  - `final case class Pyramid(bricks: Vector[Vector[Int]], given: Vector[Vector[Boolean]])` (row 0 is the top); `def pyramid(range, crossing, rng): Pyramid` — 3 rows at 10, 4 rows above; `def pyramids(range, crossing, rng): Vector[Pyramid]` — 6.
  - `def solvableByBricks(p: Pyramid): Boolean` (also used by the tests).
  - `final case class Scale(left: Vector[Int], right: Vector[Int], missingLeft: Boolean, missingAt: Int)` with `def answer: Int`; `def scales(range, crossing, rng): Vector[Scale]` — 8.

- [ ] Step 1: Failing tests (every range, crossing off/on above 10, 200 seeds):

```scala
test("pyramid: every brick is the sum of the two under it; bricks ≥ 1; top in [range/2, range]")
test("pyramid: solvable brick by brick, at least one blank above a given brick")
test("pyramid: crossing off → no relation crosses any way; on → a relation with a blank crosses every way") // Review Focus 1
test("scales: both pans weigh the same; missing weight ≥ 1; everything within the range")
test("scales: crossing off → no pan total or missing-weight sum crosses; on → at least one per scale where possible")
test("six pyramids and eight scales per page in < 30 ms")
```

- [ ] Step 2: Run → fail. Step 3: Implement (bounded retries; a test, not a weaker assertion, decides any limit). Step 4: Run → pass; `sbt -batch test` → pass.
- [ ] Step 5: Commit `math: number pyramids and balance scales`.

---

### Task 4: Recipe, codec and pages

**Files:** Create `src/main/scala/tandu/activities/MathSheet.scala` (model part); Test `src/test/scala/tandu/activities/MathSheetSpec.scala`.

**Interfaces:**
- Produces:
  - `enum PageType { case Practice, Word, Pyramids, Path, Colour, Scales }` (URL names: `practice`, `word`, `pyramids`, `path`, `colour`, `scales`).
  - `final case class SheetConfig(types: Set[PageType], range: Int, crossing: Boolean, pictures: Boolean, answers: Boolean)`; extension `clamped` (range in `Ranges` — else the nearest; `crossing && range > 10`; `pictures && range == 10`; types non-empty, else the first preset's), `withRange`, `withType(t)` (`SheetBuilder.toggle`, keeps one), `withCrossing`, `withPictures`.
  - `enum MathPage { case PracticeP(rows: Vector[Row]); case WordP(words: Vector[Word]); case PyramidsP(p: Vector[Pyramid]); case PathP(path: MathPath); case ColourP(m: Mosaic); case ScalesP(s: Vector[Scale]) }` with `def pageType: PageType`.
  - `val sheetPresets` (ids `easy`, `medium`, `hard`; names `_.mathPractice.easy.name` etc.; values in Global Constraints).
  - `def encodeConfig(c): String` — e.g. Easy `practice-path.n10.pics`, plus `.cross`, `.ans` (types in `PageType` order via `SheetBuilder.encodeSet`); `def decodeConfig(token): SheetConfig` — tolerant fold over the first preset with flags off, then `clamped`.
  - `export SheetBuilder.{AnswerEntry, SheetPage}`; `val AnswersPerPage = 4`.
  - `def sheetPages(c: SheetConfig, n: Int, seed: Long, lang: Lang): IndexedSeq[SheetPage[MathPage]]` — `withAnswers(n, 1, AnswersPerPage, c.answers, seed)`; page k's type from `SheetBuilder.rounds(types in PageType order, max(n, MaxPages), new Random(seed))`; Colour pictures go through `MathArt.library` in rounds the same way.

- [ ] Step 1: Failing tests: presets equal Global Constraints; `encodeConfig(easy) == "practice-path.n10.pics"`; round trip of presets and `SheetConfig(Set(Colour, Scales), 20, true, false, true)`; bad tokens (`""` → Easy; `"n15"` → 20; `"word.n100.pics"` → pictures off; `"word.n10.cross"` → crossing off; `"-"` → Easy's types; `"bogus.n20"` → Easy's types at 20) (Review Focus 3); `withType` cannot remove the last type; 4 types over 4 pages → each once; 3 pages then 5 pages → page 0 the same; answers on, 5 pages → 2 answer pages with 4 + 1 entries labelled `1`…`5` matching the pages; every page type builds in every language.
- [ ] Step 2: Run → fail. Step 3: Implement. Step 4: Run → pass; `sbt -batch test` → pass.
- [ ] Step 5: Commit `math: sheet recipe, codec and pages`.

---

### Task 5: Print page: bodies, answers, form, strings, styles

**Files:** `MathSheet.scala` (spec, bodies, form), `MathPractice.scala` (print mode → `SheetBuilder.printPage(MathSheet.sheetSpec, id, intro)`; remove `renderPrint`), `Strings.scala`, `styles.css`, Create `e2e/math.spec.ts`.

**Interfaces:**
- Produces: `MathSheet.sheetSpec` (`testIdPrefix = "mp"`, `title = _ => _.mathPractice.printTitle`, `newLabel = _.mathPractice.nextProblem` or the closest existing "new" label), `def body(page: MathPage, solved: Boolean): HtmlElement`; `Strings.MathForm(types, practice, word, pyramids, path, colour, scales, numbers, upTo, crossing, pictures, + per type a heading and a one-line instruction, keyLabel, start, paints: MathPaints)` and `Strings.MathPaints(white, red, pink, orange, yellow, green, lightBlue, blue, purple, brown, grey, black)`, 5 languages.
- Test ids: `mp-type-<name>` (chips), `mp-range-10|20|100` (pills), `mp-crossing`, `mp-pictures`, `mp-answers` (switches; crossing disabled at 10, pictures disabled above 10), plus the builder's `mp-preview`, `mp-preset-<id>`, `mp-pages`, `mp-page-label|prev|next`, `mp-print`.
- Classes: `.mp-sheet.mp-sheet--<type>`, `.mp-sheet__head` (heading + instruction); `.mp-row`, `.mp-slot`; `.mp-word`, `.mp-letter`, `.mp-key`; `.mp-pyramid`, `.mp-brick.is-blank`; `.mp-path`, `.mp-cell.is-on` (solved); `.mp-mosaic`, `.mp-px`, `.mp-swatch`; `.mp-scale` (inline SVG as the prototype); answers through `SheetBuilder.answersBody` with `.mp-answer-page` (scale 0.45).

- [ ] Step 1: Failing e2e tests (`guardConsole`):
  - presets: Easy → preview page 1 is a Math path or Practice page with pictures; URL `/print/practice-path.n10.pics`; `mp-crossing` disabled; Medium → `mp-pictures` disabled, URL `/print/word-pyramids-path-colour.n20`; Hard → `.cross`.
  - each type alone (URL `<type>.n20` and `<type>.n100`, and `path.n10.pics`, `practice.n10.pics`): the body has its class and its item count (12/30 rows, 3 words, 6 pyramids, 30 cells, 100 squares, 8 scales); print copies equal the preview; the printed page height ≤ 275 mm (Review Focus 5).
  - URL read back: `/activity/math-practice/print/colour-scales.n20.cross.ans.p2` → chips Colour + Scales only, range 20, crossing and answers on, label `1 / 3`.
  - answers: `word.n20.ans` page 2 → one `.sb-answer` whose letter boxes are filled; an answer page with 4 entries ≤ 275 mm.
  - the in-app mode still shows a task (`/activity/math-practice/in-app`).
- [ ] Step 2: `sbt -batch fastLinkJS && npx playwright test e2e/math.spec.ts` → fail.
- [ ] Step 3: Implement (sizes from the prototype; colour key shows a swatch and the paint name).
- [ ] Step 4: `sbt -batch test` and the e2e of math, guide-robot, word-search, sudoku, maze, seek-and-find, pictures → pass.
- [ ] Step 5: Commit `math: print page on the sheet builder with six puzzle page types`.

---

### Task 6: Workbook row with settings; old rows migrate; cleanup

**Files:** `MathSheet.scala` (`tokenSummary`), `Workbook.scala`, `MathPractice.scala` (remove `printSheetBody`, `printableRow`, `printStem`, `WorksheetRows`), `styles.css` (remove unused `.mp-print-*`), `Strings.scala` (remove strings no longer used), `e2e/workbook.spec.ts`, local `PRINTING.md`.

**Interfaces:**
- Produces: `MathSheet.tokenSummary(token): Strings => String` — preset name, else `"<upTo> <range> · <n> <types label>"` (e.g. "Up to 20 · 3 page types"); `presetToken(id)`.
- Workbook: group `math` has `sheetSource("math", _.mathPractice.name, MathSheet.sheetSpec, MathSheet.tokenSummary)`; `legacyRows` adds `presetRows("math", MathSheet.sheetSpec)`; book presets use `settingsRow("math", MathSheet.presetToken(id))`.

- [ ] Step 1: Failing tests: unit `tokenSummary` (Medium token → "Medium"; `word-path.n20.cross` → "Up to 20 · 2 page types"); e2e: a Math row has its own form (summary, change shows the description, saved after reload, prints); an old book with `math-easy` and `math-hard` → summaries "Easy", "Hard"; the Hard sheet shows a Hard page type.
- [ ] Step 2: Run → fail. Step 3: Implement and clean up (grep that no `.mp-print-` class or removed string is still used).
- [ ] Step 4: `sbt -batch test` and the full e2e → pass (name the Battleships tests that need the internet).
- [ ] Step 5: Update local `PRINTING.md`. Commit `math: workbook row with settings; old rows migrate`.
