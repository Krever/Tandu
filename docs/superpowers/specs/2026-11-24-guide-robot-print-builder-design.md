# Guide Robot print sheet: builder, measured program length, "Where does it stop?"

Date: 2026-11-24 · Size: project (the sheet-builder pattern plus a solver
and a new task)

## Intent

Fifth activity on the shared sheet builder (`ui/SheetBuilder.scala`; see
Seek & Find, Maze, Sudoku, Word Search and the local `PRINTING.md`). The
parent sets up a Guide Robot sheet in a form, sees it in a live preview
and prints it; the workbook uses the same form per row.

Decided with the user:
- **Difficulty is the measured program length** (option A): a solver
  finds the shortest program of each board, and the form sets the target
  length. This is the same idea as Maze and Sudoku: difficulty that can
  be measured.
- **One new task type, "Where does it stop?"** (user: "where does it stop
  is nice, let's do just this one"). No loops, no numbered stars.
- **A command key on the sheet.** Today a printed sheet does not show
  which commands to write: the label is "Write the arrows" in both modes,
  and the meaning of ↑ ↺ ↻ is only in the on-screen rules card. The user
  asked whether the two modes are visible on the print; they are not
  (only a small facing arrow next to the robot in turn mode).

## Today

- Print: 3 buttons (easy, medium, hard), 4 boards per page, each with a
  row of empty boxes for the program.
  - Easy: 5×5, no walls, arrows (↑ ↓ ← →), start and goal at least 4
    apart (Manhattan), 10 boxes.
  - Medium: 6×6, 6 walls, turns (↑ forward, ↺ turn left, ↻ turn right),
    random start facing, 16 boxes.
  - Hard: 6×6, 5 walls, a star to collect before the flag, turns, 18
    boxes.
- Generation: random start, goal, star and walls; a board is kept when a
  path exists. The box count is fixed per tier, not related to the
  solution.
- Workbook: 3 sources `guide-robot-easy|medium|hard`.
- Model in `GuideRobot.scala`: `Dir`, `Cmd` (`Step(dir)`, `Forward`,
  `TurnLeft`, `TurnRight`), `Puzzle(size, start, startFacing, goal, star,
  walls)`, `simulate(puzzle, program): Run` (crash detection),
  `outcome`.

## Goals

- Print page on `SheetBuilder`: presets, form, live preview, pages, recipe
  in the URL, Print. Form, in this order:
  1. Tasks: chips **Write the program** and **Where does it stop?** (one
     or both; the last one cannot be turned off). With both, the boards
     alternate on the page and from page to page (like Sudoku's mixed
     symbols).
  2. Puzzles per page: 1, 2, 4.
  3. Grid size: 4 to 8.
  4. Commands: **Arrows** or **Turns** (pills).
  5. Walls: a stepper, 0 to a maximum that depends on the grid size.
  6. Star: a switch (it applies to Write boards only).
  7. Program length: a stepper; limits depend on the grid size, the
     commands, the walls and the star, so that every allowed setting can
     always make boards (see Tests).
  8. Answers: a switch, **off by default**.
  9. Pages (the builder's stepper).
- Every board shows a **command key**: Arrows "↑ ↓ ← →"; Turns "↑ forward
  · ↺ turn left · ↻ turn right" (in the language of the app).
- **Write the program** boards: the robot (with its facing arrow in Turns
  mode), the flag, walls, the star when on; boxes = shortest program
  length + 2 spares; the label asks to write the program.
- **Where does it stop?** boards: the robot (facing arrow in Turns mode)
  and walls, no flag and no star; the program is printed under the board;
  the label asks to mark the cell where the robot stops.
- **Answers** (off by default): compact answer pages after the puzzle
  pages, with the shared answer pages (`SheetBuilder.withAnswers`,
  `answersBody`). A Write answer shows its shortest program (and the path
  on the small board, if it is cheap to draw); a Stop answer shows the
  board with the end cell marked.
- **Presets** (they set the whole recipe; answers off; 4 per page):

  | Preset | Grid | Commands | Walls | Star | Length | Tasks |
  |---|---|---|---|---|---|---|
  | Easy | 5×5 | Arrows | 0 | no | 4 | both |
  | Medium | 6×6 | Turns | 6 | no | 8 | Write |
  | Hard | 6×6 | Turns | 5 | yes | 12 | Write |

  Easy has both tasks (my call): "Where does it stop?" is the gentler
  task for younger kids. A consequence: old Easy rows in saved books and
  the age 6–7 book preset also get Stop boards next to the Write boards.
- Workbook: Guide Robot is one row kind with settings, edited with the
  same form. Old rows `guide-robot-easy|medium|hard` map to the presets
  (the workbook maps them inline, as for Maze and Word Search). Book
  presets that use the old rows become settings rows of the new source.
- The rules card and the sheet hint (`offline.guideRobot.rules`,
  `sheetHint`) cover both tasks, in all 5 languages.

## Non-goals

- Loops (repeat counts), several numbered stars, "Find the bug" (offered;
  not picked).
- Changes to the in-app (playable) Guide Robot. Its generator and its
  variants stay; shared model code may be reused, and if it changes, the
  in-app game must behave the same. The variant fields that only the old
  print used (`perPage`, `writeBoxes`) go.

## Anti-goals

- A sheet that does not say which commands to use.
- A Write board whose shortest program is far from the chosen length, or
  boxes that are fewer than the shortest program.
- A Stop program that runs into a wall or off the board, or ends where it
  started.
- A form setting that cannot make boards (a stuck or empty preview).

## Approaches

- **Measured program length (picked).** A breadth-first solver over
  (cell, facing, star collected) with the commands of the mode gives the
  shortest program; generation keeps boards whose shortest length is in
  the target band. It also gives the answer key and the box count.
- Walls and minimum distance as today (rejected by the user): difficulty
  is loose, and a "hard" board can need 4 moves.

## Decided

### Program length

- Length = the number of commands. In Arrows mode one command moves one
  cell. In Turns mode a turn is a command too, and the start facing
  matters.
- With the star, the program must pass the star before the flag (as
  today: a run counts the star when the robot is on its cell).
- Write boards: the shortest program length is in `[L, L + 2]`, where L
  is the form's program length. Boxes = shortest + 2.
- Stop boards: the printed program has exactly L commands, never crashes
  (no wall, never off the board), and does not end on the start cell. In
  Turns mode it must contain at least one move after each turn sequence
  (no program of only turns); the builder may add more "natural program"
  rules (for example no ↺ right after ↻).

### Recipe and URL

- `SheetConfig(tasks: Set[Task], perPage, size, commands: Commands,
  walls, star: Boolean, length, answers: Boolean)`.
- URL token: tolerant, like the other sheets (for example
  `write-stop.pp4.s5.arrows.w0.l4`, plus `.star`, `.ans`). Missing or bad
  tokens keep the first preset's values; numbers are clamped to their
  limits (size first, then walls, then length).
- Row summary in the workbook: the preset name, otherwise a short
  description (for example "6×6 · Turns · 8"), as for Sudoku and Word
  Search.

### Pages

- Page k has its own seed (`SheetBuilder.withAnswers` gives it), so
  adding pages keeps the earlier pages; the preview makes only the page
  it shows. With both tasks, the boards alternate in rounds
  (`SheetBuilder.rounds` over the board slots, as Sudoku's symbols).

### Layout

- A board: the command key, the grid, then the boxes (Write) or the
  printed program and "mark where it stops" (Stop). Board size in mm per
  per-page value is left to the builder (today: 70 mm boards, 4 per page),
  with cells big enough for the emoji and a pen mark.
- B&W toggle: the builder's existing picture toggle applies.

## Tests

- Unit: the solver on hand-made boards (Arrows, Turns with start facing,
  with walls, with the star); for every preset and for the form's limits
  over many seeds: Write boards have their shortest length in `[L, L+2]`
  and a path exists; Stop programs have L commands, never crash, and end
  off the start; codec round trip and bad tokens; limits and clamping;
  tasks alternate; adding pages keeps pages; answers match their boards;
  the in-app generator unchanged (fingerprint) if shared code changes.
- e2e: presets and form, both tasks on one page, the command key in both
  modes, a Stop board shows a program and no flag, URL round trip,
  answers, pages, print matches preview, workbook row and old rows, no
  console errors.

## Constraints

- Scala.js; `-Werror`; comments in ASD-STE100.
- Strings in all 5 languages.
- e2e needs `sbt fastLinkJS` first.
- Seek & Find, Maze, Sudoku and Word Search must not change behaviour.
- Preview speed: one page in well under a second in the dev build (as
  the other sheets).

## Left to the builder

- The limits (walls by size; length by size, commands, walls and star;
  the same limits for both tasks) and how they are found (measured, with a test that every allowed
  setting makes boards).
- Board size in mm per per-page value; the answer layout.
- URL token spelling.
- The exact strings of the labels and the command key.
- Retry bounds; the "natural program" rules for Stop programs.
