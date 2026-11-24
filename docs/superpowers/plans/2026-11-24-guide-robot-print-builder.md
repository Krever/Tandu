# Guide Robot Print Builder Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Give Guide Robot the sheet-builder print page with difficulty by measured program length, a new "Where does it stop?" task, a command key on every board, answer pages, and one workbook row kind with settings.

**Architecture:** A new `GuideRobotSheet` (solver, board generators, limits, recipe, codec, pages via `SheetBuilder.withAnswers`, body, form, workbook hooks) reuses the model of `GuideRobot` (`Dir`, `Cmd`, `Puzzle`, `simulate`) and its cell drawing. The in-app game does not change.

**Tech Stack:** Scala 3.8 / Scala.js, Laminar 17, scalatest on Node (`sbt test`), Playwright (`npx playwright test`).

**Spec:** `docs/superpowers/specs/2026-11-24-guide-robot-print-builder-design.md`

## Global Constraints

- Branch `guide-robot-print-builder` from `main`; one commit per task (prefix `guide-robot:`), ending with `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- `-Werror`; comments in ASD-STE100 (no "thus"); strings in all 5 languages.
- `sbt -batch fastLinkJS` before every Playwright run; e2e print specs use `guardConsole(test, expect)` from `e2e/helpers.ts`.
- The in-app Guide Robot behaves as before (same boards for the same seed).
- Seek & Find, Maze, Sudoku and Word Search do not change behaviour.
- Presets (4 per page, answers off): Easy 5×5 Arrows, 0 walls, no star, length 4, tasks Write + Stop; Medium 6×6 Turns, 6 walls, no star, length 8, Write; Hard 6×6 Turns, 5 walls, star, length 12, Write.
- Write boards: shortest program length in `[L, L+2]`; boxes = shortest + 2. Stop boards: exactly L commands, no crash, end ≠ start.

## Calls made in this plan (not in the spec)

- Limits (start values, tuned only by measurement with a ruling): size 4..8; walls 0..`size * size / 4`; length 3..`maxLength`, where `maxLength` = `2 * (size - 1)` for Arrows, `+ 3` for Turns, `+ (size - 1)` with the star.
- Stop programs ("natural"): Arrows — no step straight back onto the cell it came from; Turns — no ↺ right after ↻ (or the reverse), at most 2 equal turns in a row, the last command is a move.
- Board mm: 70 (4 per page), 85 (2), 150 (1). Answers: 16 per page (4 × 4), 36 mm boards.

## Review Focus

1. A setting at the form's limits (largest size, most walls, longest length, Turns, star) → a preview appears quickly with boards that meet the rules. (Task 1 unit: limits over seeds.)
2. Both tasks on, 1 per page → pages alternate Write / Stop. (Task 2 unit.)
3. A hand-edited URL (`s99`, `l99`, `w99`, `pp3`, unknown, empty) → a valid recipe within the limits; walls and length clamp after size. (Task 2 unit.)
4. A full answer page (16 answers) → fits on one A4 sheet. (Task 3 e2e.)
5. An old book with `guide-robot-medium` → summary "Medium", Write boards in Turns mode. (Task 4 e2e.)

---

### Task 1: Solver and board generators

**Files:** Create `src/main/scala/tandu/activities/GuideRobotSheet.scala` (logic part); Modify `GuideRobot.scala` (`variantSignal` lazy if the tests need it); Test `src/test/scala/tandu/activities/GuideRobotSheetSpec.scala`.

**Interfaces:**
- Consumes: `GuideRobot.{Dir, Cmd, Puzzle, simulate}`.
- Produces (in `GuideRobotSheet`):
  - `enum Task { case Write, Stop }`; `enum Commands { case Arrows, Turns }`.
  - `final case class Board(task: Task, puzzle: GuideRobot.Puzzle, program: Vector[GuideRobot.Cmd])` — Write: `program` is a shortest program (the answer); Stop: `program` is the printed program and `puzzle.goal` is where it stops (the answer, not drawn).
  - `def shortest(p: Puzzle, commands: Commands): Option[Vector[Cmd]]` — breadth-first over (cell, facing, star collected); Arrows uses `Step(d)` for the 4 directions, Turns uses `Forward`, `TurnLeft`, `TurnRight`; the star must be visited before the goal when `p.star` is set.
  - `val MinSize = 4`, `val MaxSize = 8`, `def maxWalls(size: Int): Int`, `val MinLength = 3`, `def maxLength(size: Int, commands: Commands, star: Boolean): Int` (values in "Calls").
  - `def writeBoard(size: Int, commands: Commands, walls: Int, star: Boolean, length: Int, rng: Random): Board`; `def stopBoard(size: Int, commands: Commands, walls: Int, length: Int, rng: Random): Board` — random start (and facing in Turns; `Dir.Right` in Arrows), walls, goal/star; bounded tries; Write keeps a board whose shortest length is in `[length, length + 2]`.

- [ ] Step 1: Failing tests:

```scala
test("shortest: arrows on an open board is the Manhattan distance") // 5×5, (0,0) → (4,4): 8 commands; simulate reaches the goal
test("shortest: turns count, and the start facing matters") // 3×3 open, start (1,1) facing Up, goal (1,2): [TurnRight, Forward]
test("shortest: walls make it longer; no path gives None")
test("shortest: the star is visited before the goal")
test("write boards: shortest length in [L, L+2], every preset and every limit corner, 20 seeds") {
  // corners: size MinSize/MaxSize × commands × walls 0/maxWalls × star × length MinLength/maxLength
  // assert shortest(p).get.size in L..L+2, board.program == a shortest program, simulate wins
}
test("stop boards: exactly L commands, no crash, end is not the start, natural; every limit corner, 20 seeds")
test("only the chosen kind of commands is used") // Arrows → only Step; Turns → no Step
```

- [ ] Step 2: `sbt -batch "testOnly tandu.activities.GuideRobotSheetSpec"` → compile error.
- [ ] Step 3: Implement. If a limit corner cannot be met, lower that limit by measurement (ruling with the numbers); do not weaken an assertion.
- [ ] Step 4: Run → pass; `sbt -batch test` → pass.
- [ ] Step 5: Commit `guide-robot: program-length solver and board generators` (with the spec and this plan).

---

### Task 2: Recipe, limits, codec and pages

**Files:** `GuideRobotSheet.scala` (model part), `GuideRobotSheetSpec.scala`.

**Interfaces:**
- Produces:
  - `enum PerPage(val n: Int, val boardMm: Int) { One(1, 150); Two(2, 85); Four(4, 70) }`.
  - `final case class SheetConfig(tasks: Set[Task], perPage: PerPage, size: Int, commands: Commands, walls: Int, star: Boolean, length: Int, answers: Boolean)`; extensions `clamped` (size, then walls, then length), `withSize`, `withWalls`, `withLength`, `withCommands`, `withStar`, `withTask(t)` (via `SheetBuilder.toggle`); every one returns a clamped recipe.
  - `val sheetPresets` (ids `easy`, `medium`, `hard`; names `_.guideRobot.easy.name` etc.).
  - `def encodeConfig(c): String` — e.g. `write-stop.pp4.s5.arrows.w0.l4`, plus `.star`, `.ans` (`SheetBuilder.encodeSet` for tasks); `def decodeConfig(token): SheetConfig` — tolerant fold over the first preset with flags off, then `clamped`.
  - `export SheetBuilder.{AnswerEntry, SheetPage}`; `val AnswersPerPage = 16`.
  - `def sheetPages(c: SheetConfig, n: Int, seed: Long): IndexedSeq[SheetPage[Board]]` — `SheetBuilder.withAnswers`; the task of each slot from `SheetBuilder.rounds(Task.values.filter(c.tasks), max(n, MaxPages) * per, new Random(seed))` (as `SudokuSheet.sheetPages`).
  - `def presetToken(id: String): String = SheetBuilder.presetToken(sheetSpec, id)` (`sheetSpec` comes in Task 3; until then encode the preset directly).

- [ ] Step 1: Failing tests: presets equal the Global Constraints values; codec round trip for presets and `SheetConfig(Set(Task.Stop), Two, 7, Turns, 5, star = true, 9, answers = true)`; `encodeConfig(easy) == "write-stop.pp4.s5.arrows.w0.l4"`; bad tokens (`""` → Easy; `"s99"` → size 8; `"s4.w99"` → walls 4; `"l99"` → length = maxLength; `"pp3.bogus"` → Easy; `"-"` keeps Easy's tasks); `withSize(4)` from Hard clamps walls and length; both tasks at 1 per page alternate over 4 pages; adding pages keeps page 0; answers: 4 per page × 5 pages → 20 boards → 2 answer pages, entries match boards in order with labels `k·j`.
- [ ] Step 2: Run → fail. Step 3: Implement. Step 4: Run → pass.
- [ ] Step 5: Commit `guide-robot: sheet recipe, limits, codec and pages`.

---

### Task 3: Print page: body, command key, answers, form

**Files:** `GuideRobotSheet.scala` (spec, body, form), `GuideRobot.scala` (print mode → `SheetBuilder.printPage`; `cellBody`/`facingArrow` → `private[activities]`; remove `renderOffline`, `printablePuzzle`, `printCells`, the `printSlot` use; keep `printSheetBody` until Task 4), `Strings.scala`, `styles.css`, Create `e2e/guide-robot.spec.ts`.

**Interfaces:**
- Produces: `GuideRobotSheet.sheetSpec` (`testIdPrefix = "gr"`, `title = _ => _.offline.guideRobot.printTitle`, `newLabel = _.guideRobot.newGame`); `Strings.GuideRobotForm(tasks, taskWrite, taskStop, perPage, size, commands, arrows, turns, walls, star, length, keyForward, keyLeft, keyRight, stopLabel)`; `GuideRobotOff.writeLabel` becomes "Write the program"; `sheetHint` and `rules` cover both tasks (5 languages).
- Test ids: `gr-task-write|stop` (chips), `gr-per-page-1|2|4`, `gr-size`, `gr-walls`, `gr-length` (steppers), `gr-commands-arrows|turns` (pills), `gr-star`, `gr-answers` (switches), plus the builder's `gr-preview`, `gr-preset-<id>`, `gr-pages`, `gr-page-label|prev|next`, `gr-print`.
- Classes: `.robot-print-sheet.robot-print-sheet--pp<n>`, `.robot-print-item.robot-print-item--write|stop`, `.robot-print-key`, `.robot-print-board`, `.robot-print-box` (Write), `.robot-print-program` with `.robot-print-cmd` per command (Stop), `.robot-print-stop` (the "mark where it stops" label); answers through `SheetBuilder.answersBody` (`.sb-answer`), with `.robot-answer-program` and the end cell marked `.robot-answer-end`.
- Command key: Arrows "↑ ↓ ← →"; Turns "↑ <keyForward> · ↺ <keyLeft> · ↻ <keyRight>".

- [ ] Step 1: Failing e2e tests (`guardConsole`):
  - presets: Easy → 4 boards of 25 cells, both kinds (`--write` and `--stop` items); Write items have boxes and a 🏁; Stop items have a program and no 🏁; the key shows `↑ ↓ ← →`; Medium → key mentions `↺` and `↻`; URL `/print/write.pp4.s6.turns.w6.l8`; print copies equal the preview.
  - limits: at size 8, `gr-walls` `+` up to its max; then size 4 → walls clamp (count shows 4).
  - URL read back: `/activity/guide-robot/print/stop.pp2.s7.turns.w5.l9.ans.p2` → Stop chip only, label `1 / 3`.
  - answers: on → answer page with `.sb-answer` items, Write answers show a program, Stop answers mark one end cell.
  - a full answer page (`write.pp4.s6.turns.w6.l8.ans.p4`, 16 answers) fits on A4 (height ≤ 275 mm, as in `e2e/word-search.spec.ts`).
- [ ] Step 2: `sbt -batch fastLinkJS && npx playwright test e2e/guide-robot.spec.ts` → fail.
- [ ] Step 3: Implement (board emoji font 0.6 × cell; walls grey as today; B&W toggle comes from the builder).
- [ ] Step 4: `sbt -batch test` and the e2e of guide-robot, word-search, sudoku, maze, seek-and-find, pictures → pass.
- [ ] Step 5: Commit `guide-robot: print page on the sheet builder, with the stop task and answers`.

---

### Task 4: Workbook row with settings; old rows migrate; cleanup

**Files:** `GuideRobotSheet.scala` (workbook hooks), `Workbook.scala`, `GuideRobot.scala` (remove `printSheetBody`, `Variant.perPage`, `Variant.writeBoxes`, old print CSS), `e2e/workbook.spec.ts`, local `PRINTING.md`.

**Interfaces:**
- Produces: `GuideRobotSheet.workbookPages(token, n, lang, rng)`, `settingsEditor(token: Var[String])`, `tokenSummary(token)` — preset name, else `"<n>×<n> · <Arrows|Turns label> · <length>"` (e.g. "6×6 · Turns · 8").
- Workbook: group `guide-robot` has one `Source("guide-robot", …, settings = Some(Settings(…)))`; `legacyRows ++ levels.map(p => s"guide-robot-$p" -> ("guide-robot", GuideRobotSheet.presetToken(p)))`; book presets use `settingsRow("guide-robot", GuideRobotSheet.presetToken(id))`.

- [ ] Step 1: In-app fingerprint before the cleanup: a temporary test hashes `GuideRobot.generate(v, new Random(s))` for every variant and seeds 1..20. Record it.
- [ ] Step 2: Failing tests: unit `tokenSummary` (preset → "Hard"; `write.pp4.s6.turns.w6.l9` → "6×6 · Turns · 9"); e2e: a Guide Robot row has its own form (summary, no variant select, a change shows the description, saved after reload, prints with answers); an old book with `guide-robot-medium` and `guide-robot-easy` → summaries "Medium", "Easy"; the Medium sheet's key mentions ↺.
- [ ] Step 3: Run → fail. Step 4: Implement and clean up. Run the fingerprint → same hash; delete the temporary test.
- [ ] Step 5: `sbt -batch test` and the full e2e → pass (name tests that need the internet).
- [ ] Step 6: Update local `PRINTING.md`. Commit `guide-robot: workbook row with settings; old rows migrate`.
