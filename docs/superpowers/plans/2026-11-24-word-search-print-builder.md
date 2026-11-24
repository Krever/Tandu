# Word Search Print Builder Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Give Word Search the sheet-builder print page (presets, form, live preview, pages, URL, Print, answers) and one workbook row kind with settings, with grids where every word is found exactly once.

**Architecture:** The shared builder passes the language to `pagesOf` (and the workbook passes it to row pages). A placement core is pulled out of the in-app generator unchanged; a new `WordSearchSheet` (recipe, limits, codec, quality-checked generator, lazy pages, body, form, workbook hooks) plugs into `ui/SheetBuilder`, as `SudokuSheet` does.

**Tech Stack:** Scala 3.8 / Scala.js, Laminar 17, scalatest on Node (`sbt test`), Playwright (`npx playwright test`).

**Spec:** `docs/superpowers/specs/2026-11-24-word-search-print-builder-design.md`

## Global Constraints

- Branch `word-search-print-builder` from `main`; one commit per task (prefix `word-search:`), ending with `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- `-Werror`; comments in ASD-STE100 (no "thus"); strings in all 5 languages (en, pl, es, fr, de).
- Run `sbt -batch fastLinkJS` before every Playwright run.
- The in-app Word Search behaves exactly as before (same puzzles for the same seed).
- Seek & Find, Maze and Sudoku do not change behaviour; their e2e pass unchanged.
- Diagonal = ↘ and ↗; Backwards = the reverse of every direction that is on. Presets: Easy 8×8, 6 words, → ↓, 4 per page; Medium 11×11, 8 words, → ↓ ↘ ↗, 4 per page; Hard 13×13, 10 words, all 8, 1 per page; answers off.
- Every asked word is placed; every word occurs exactly once (an occurrence is a set of cells); no word is part of another on the same puzzle, forwards or reversed; no word twice on a page.

## Calls made in this plan (not in the spec)

- Word length is 3..size−1 (as today: a word is shorter than the grid side), not 3..size.
- The row summary is "11×11 · Words 8", not "11×11 · 8 words": the label form avoids plural rules in 5 languages.
- Limits: 1 per page up to 15, 2 per page up to 13, 4 per page up to 12 (cells ≥ 7 mm at 150 / 95 / 84 mm); words 3..size. Today's print title "Word Search — find the hidden words" stays (it names no count).

## Review Focus

1. 1 per page at size 15, then 4 per page → size clamps to 12 and words to at most 12; the `+` is disabled. (Task 3 unit, Task 4 e2e.)
2. The language changes while the print page is open → the preview shows new pages in the new language. (Task 4 e2e.)
3. A hand-edited URL (`s99`, `w99`, `pp3`, `s2`, unknown tokens, empty) → a valid recipe within the limits. (Task 3 unit.)
4. The form's limits (minimum size with the most words, maximum size with the most words, all directions) → all words placed, each exactly once, in all 5 languages. (Task 2 unit.)
5. An old book with `word-search-hard` → summary "Hard", one puzzle per page. (Task 5 e2e.)

---

### Task 1: The builder passes the language

**Files:** `src/main/scala/tandu/ui/SheetBuilder.scala`, `src/main/scala/tandu/workbook/Workbook.scala` (`Settings.pages`, the three settings sources), `src/main/scala/tandu/pages/WorkbookPage.scala:492`, `SeekAndFind.scala`, `Maze.scala`, `SudokuSheet.scala` (spec and `workbookPages`).

**Interfaces:**
- Produces: `SheetBuilder.Spec.pagesOf: (C, Int, Long, Lang) => IndexedSeq[P]`; `SheetBuilder.workbookPages(spec, token: String, n: Int, lang: Lang, rng: Random): Seq[HtmlElement]`; `Workbook.Settings.pages: (String, Int, Lang, Random) => Seq[HtmlElement]`; each activity's `workbookPages(token, n, lang, rng)`.
- `printPage` and `embedded` combine `AppState.lang.signal` into the recipe signal, so a language change makes new pages; `WorkbookPage.buildBook` passes its `lang`. Seek & Find, Maze, Sudoku: `pagesOf = (c, n, seed, _) => …` (they ignore the language).

- [ ] Step 1: Make the change (a refactor with no behaviour change; the existing tests are the gate).
- [ ] Step 2: Run `sbt -batch test` → all pass; `sbt -batch fastLinkJS && npx playwright test e2e/seek-and-find.spec.ts e2e/maze.spec.ts e2e/sudoku.spec.ts e2e/workbook.spec.ts e2e/pictures.spec.ts` → all pass.
- [ ] Step 3: Commit `word-search: the sheet builder passes the language` (with the spec and this plan).

---

### Task 2: Placement core and the quality-checked sheet generator

**Files:** Modify `src/main/scala/tandu/activities/WordSearch.scala` (pull out the core); Create `src/main/scala/tandu/activities/WordSearchSheet.scala` (generator part); Test `src/test/scala/tandu/activities/WordSearchSheetSpec.scala`.

**Interfaces:**
- Produces (in `WordSearch`): `val Across: Vector[Dir] = Vector(E, S)`, `val Diagonals: Vector[Dir] = Vector(SE, NE)`, `def reverse(d: Dir): Dir`; `def build(size: Int, dirs: Vector[Dir], pool: Iterator[String], wordCount: Int, rng: Random): Puzzle` — the current placement + filler code, taking words from `pool` in order. `generate(v, lang, rng)` becomes the pool line plus `build(...)`, with the same calls on `rng` in the same order.
- Produces (in `WordSearchSheet`): `def directions(diagonal: Boolean, backwards: Boolean): Vector[Dir]`; `def occurrences(p: Puzzle, word: String): Int` (distinct cell sets in all 8 directions); `def pagePuzzles(size: Int, words: Int, dirs: Vector[Dir], count: Int, lang: Lang, rng: Random): Vector[Puzzle]` — `count` puzzles for one page from one shuffled bank (length 3..size−1, `WordSearch.normalize`, distinct): a word goes into a puzzle only when it is not on the page yet and is not part of (and does not contain) a word of that puzzle, forwards or reversed; after `build`, a puzzle in which some word does not occur exactly once gets new filler (up to 20 times), then is made again (bounded).

- [ ] Step 1: Fingerprint the in-app generator before the refactor: a temporary test prints the hash of `WordSearch.generate(v, lang, new Random(s))` grids for every variant, language and seeds 1..10. Record it.
- [ ] Step 2: Write the failing tests in `WordSearchSheetSpec`:

```scala
private val Limits = List((6, 6), (8, 6), (12, 12), (15, 15)) // (size, words), the form's corners
test("all asked words are placed, each exactly once, in every language and at the limits") {
  for lang <- Lang.values; (size, words) <- Limits; diag <- List(false, true); back <- List(false, true); s <- 1 to 5 do
    val ps = pagePuzzles(size, words, directions(diag, back), 2, lang, new Random(s))
    for p <- ps do
      val _ = assert(p.words.size == words, s"$lang $size $words $diag $back $s")
      val _ = assert(p.words.forall(occurrences(p, _) == 1))
}
test("no word is part of another on a puzzle, forwards or reversed; no word twice on a page") { /* for presets × langs × seeds */ }
test("only allowed directions; each allowed direction appears over 5 pages") { /* Easy, Medium, Hard direction sets */ }
test("directions") {
  assert(directions(false, false).toSet == Set(Dir(0, 1), Dir(1, 0)))
  assert(directions(true, true).size == 8)
}
```

- [ ] Step 3: Run `sbt -batch "testOnly tandu.activities.WordSearchSheetSpec"` → compile error (not found).
- [ ] Step 4: Implement. Run the spec → pass. Run the fingerprint test → the same hash; then delete the temporary test. If the word limit cannot be met at size 6, lower the limit for small grids by measurement (ruling with the numbers); do not weaken an assertion.
- [ ] Step 5: Commit `word-search: placement core and a sheet generator with one copy of each word`.

---

### Task 3: Recipe, limits, codec and lazy pages

**Files:** `WordSearchSheet.scala` (model part), `WordSearchSheetSpec.scala`.

**Interfaces:**
- Consumes: Task 2 (`directions`, `pagePuzzles`).
- Produces:
  - `enum PerPage(val n: Int, val gridMm: Int, val maxSize: Int) { One(1, 150, 15); Two(2, 95, 13); Four(4, 84, 12) }`; `val MinSize = 6`, `val MinWords = 3`.
  - `final case class SheetConfig(perPage: PerPage, size: Int, words: Int, diagonal: Boolean, backwards: Boolean, answers: Boolean)`; extensions `clamped: SheetConfig` (size in `MinSize..perPage.maxSize`, words in `MinWords..size`), `withPerPage(p)`, `withSize(n)`, `withWords(n)` (each clamps).
  - `val sheetPresets` (ids `easy`, `medium`, `hard`; names `_.wordSearch.easy.name` etc.; values from Global Constraints).
  - `def encodeConfig(c): String` — `pp4.s8.w6` plus `.diag`, `.back`, `.ans` when on; `def decodeConfig(token): SheetConfig` — tolerant fold over the first preset with flags off, then `clamped`; `.pN` is ignored.
  - `def presetToken(id: String): String`; `lazy val legacyTokens: Map[String, String]` — literal `word-search-easy|medium|hard` → preset tokens.
  - `final case class AnswerEntry(label: String, puzzle: Puzzle)`; `enum SheetPage { Puzzles(puzzles: Vector[Puzzle]); Answers(entries: Vector[AnswerEntry]) }`; `val AnswersPerPage = 20` (4 columns × 5 rows).
  - `def sheetPages(c: SheetConfig, n: Int, seed: Long, lang: Lang): IndexedSeq[SheetPage]` — via `SheetBuilder.lazyPages`; puzzle page k uses `new Random(seed + 1_000_003L * k)`; answer pages read only the puzzle pages they show (as `SudokuSheet.sheetPages`).

- [ ] Step 1: Failing tests: codec round trip for presets and `SheetConfig(Two, 10, 9, true, false, true)`; `encodeConfig(hard) == "pp1.s13.w10.diag.back"`; bad tokens (`""` → Easy; `"s99"` → size 12 at 4 per page; `"pp1.s99"` → 15; `"s2"` → 6; `"w99"` → words = size; `"pp3.bogus"` → Easy); `withPerPage(Four)` from (One, 15, 15) → (Four, 12, 12); adding pages keeps page 0; each page has `perPage.n` puzzles; answers: 10 pages at 4 per page → 40 puzzles → 2 answer pages, entries match puzzles in order with labels `"k·j"`; `legacyTokens("word-search-hard") == presetToken("hard")`.
- [ ] Step 2: Run → fail. Step 3: Implement. Step 4: Run → pass.
- [ ] Step 5: Commit `word-search: sheet recipe, limits, codec and pages`.

---

### Task 4: Print page: body, answers, form

**Files:** `WordSearchSheet.scala` (spec, body, form), `WordSearch.scala` (print mode → `SheetBuilder.printPage`; remove the old batch print code and `.word-search-print-actions` CSS; keep `printSheetBody` only until Task 5), `Strings.scala` (`WordSearchOff.form: WordSearchForm`), `styles.css`, Create `e2e/word-search.spec.ts`.

**Interfaces:**
- Produces: `WordSearchSheet.sheetSpec` (`testIdPrefix = "ws"`, `title = _ => _.offline.wordSearch.printTitle`, `newLabel = _.wordSearch.newGame`); `Strings.WordSearchForm(perPage, size, words, diagonal, backwards, answers)`; test ids `ws-per-page-1|2|4`, `ws-size` (stepper), `ws-words` (stepper), `ws-diagonal`, `ws-backwards` (chips), `ws-answers` (switch), plus the builder's `ws-preview`, `ws-preset-<id>`, `ws-pages`, `ws-page-label|prev|next`, `ws-print`.
- Layout: a puzzle = grid (`perPage.gridMm` square, letters 0.55 × cell) + its word list under it (title `wordsLabel`), as today; 4 per page in 2 columns, 2 and 1 per page in one column. Answer page: an "Answers" heading (`form.answers`) in the page, 4 columns of 44 mm grids, each placed word marked by a rounded translucent stroke (SVG line over the cells, round caps), label `k·j`.
- Print title: today's `printTitle` stays (it names no count).

- [ ] Step 1: Failing e2e tests (console-error guard and `window.print` stub as in `e2e/sudoku.spec.ts`):
  - presets: Easy → 4 grids of 64 cells; Hard → 1 grid of 169 cells, URL ends `/print/pp1.s13.w10.diag.back`; print copies equal the preview (cell text of grid 1).
  - limits: pick 1 per page, `+` on `ws-size` up to 15, then 4 per page → `ws-size` shows 12 and its `+` is disabled.
  - URL read back: `/activity/word-search/print/pp2.s10.w9.diag.ans.p2` → per page 2 active, Diagonal active, answers on, label `1 / 3`.
  - answers: off by default (pager hidden); on → `1 / 2`, the answer page has 4 `.ws-answer` grids with labels `1·1`…, and one mark per word of puzzle 1.
  - language: switch the app language to Polish (as other e2e tests do) → the preview's word list changes and is in Polish words.
- [ ] Step 2: `sbt -batch fastLinkJS && npx playwright test e2e/word-search.spec.ts` → fail.
- [ ] Step 3: Implement (strings en: perPage "Puzzles per page", size "Size", words "Words", diagonal "Diagonal", backwards "Backwards", answers "Answers"; translate).
- [ ] Step 4: `sbt -batch test` and the e2e of word-search, sudoku, maze, seek-and-find, pictures → pass.
- [ ] Step 5: Commit `word-search: print page on the sheet builder, with answers`.

---

### Task 5: Workbook row with settings; old rows migrate

**Files:** `WordSearchSheet.scala` (workbook hooks), `Workbook.scala`, `WordSearch.scala` (remove `printSheetBody`), `e2e/workbook.spec.ts`, local `PRINTING.md`.

**Interfaces:**
- Produces: `WordSearchSheet.workbookPages(token, n, lang, rng)`, `settingsEditor(token: Var[String])`, `tokenSummary(token): Strings => String` — preset name, else `"<n>×<n> · <form.words> <count>"` (for example "11×11 · Words 8").
- Workbook: group `word-search` has one `Source("word-search", …, settings = Some(Settings(default = presetToken("easy"), summary = tokenSummary, title = _ => _.offline.wordSearch.printTitle, pages = workbookPages, editor = settingsEditor)))`; `legacyRows ++ WordSearchSheet.legacyTokens.map((id, t) => id -> ("word-search", t))`; book presets use `settingsRow("word-search", WordSearchSheet.legacyTokens("word-search-…"))`.

- [ ] Step 1: Failing tests: unit `tokenSummary` (preset → "Hard"; `pp2.s10.w9` → "10×10 · Words 9"); e2e: a Word Search row has its own form (summary "Easy", no variant select; a change shows the description; saved after reload; prints with answers); an old book with `word-search-hard` and `word-search-easy` → summaries "Hard", "Easy", first sheet has 1 grid, second 4.
- [ ] Step 2: Run → fail. Step 3: Implement. Step 4: `sbt -batch test` and the full e2e → pass (except tests that need the internet; name them).
- [ ] Step 5: Update the local `PRINTING.md` (Word Search done, with notes). Commit `word-search: workbook row with settings; old rows migrate`.
