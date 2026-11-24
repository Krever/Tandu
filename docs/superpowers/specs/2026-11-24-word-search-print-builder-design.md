# Word Search print sheet: builder

Date: 2026-11-24 · Size: project (a repeat of the sheet-builder pattern)

## Intent

Fourth activity on the shared sheet builder (`ui/SheetBuilder.scala`; see
Seek & Find, Maze, Sudoku and the local `PRINTING.md`). The parent sets up
a Word Search sheet in a form, sees it in a live preview and prints it;
the workbook uses the same form per row.

The user chose to keep today's words (one mixed bank of about 90 everyday
words per language, `WordBank`): "A is good enough. This is too hard for
younger kids anyway." So no themes and no pictures; the work is the form,
the builder and the quality of the grids.

## Goals

- Print page on `SheetBuilder`: presets, form, live preview, pages, recipe
  in the URL, Print. Form, in this order (agreed):
  1. Puzzles per page: 1, 2, 4. It comes first, because it limits the
     grid size (as in Maze).
  2. Grid size: a stepper. Its maximum depends on puzzles per page, so
     that a cell is at least about 7 mm (letters big enough to circle).
  3. Words: a stepper, from 3 to a maximum that grows with the grid size.
     Every word that is asked for must fit (see Tests).
  4. Directions: two chips, **Diagonal** and **Backwards**. Across and
     down are always on. Diagonal turns on both left-to-right diagonals
     (down-right and up-right). Backwards adds the reverse of every
     direction that is on (right-to-left, bottom-to-top, and the two
     right-to-left diagonals when Diagonal is on). My call after the
     builder check: so Hard keeps all 8 directions, as today.
  5. Answers: a switch, **off by default**. When on, the sheet ends with
     compact answer pages: small grids with the words outlined, labelled
     page·puzzle (as in Sudoku).
  6. Pages (the builder's stepper).
- Presets set the whole recipe (agreed):

  | Preset | Grid | Words | Directions | Per page |
  |---|---|---|---|---|
  | Easy | 8×8 | 6 | across/down | 4 |
  | Medium | 11×11 | 8 | + diagonal | 4 |
  | Hard | 13×13 | 10 | + diagonal + backwards | 1 |

  Answers off. Direction sets: Easy → ↓; Medium → ↓ ↘ ↗; Hard all 8
  (as today). (Today's Medium is → ↓ ↘ plus straight backwards; the new
  Medium has both diagonals and no backwards, so each step adds one
  thing.)
- Workbook: Word Search is one row kind with settings, edited with the
  same form. Old rows `word-search-easy|medium|hard` map to the presets.

## Non-goals

- New words, themes or pictures (user: option A).
- Changes to the in-app (playable) Word Search. Its generator path stays
  as it is (or behaves the same after a refactor).
- Lower-case letters, or words in two languages on one sheet.

## Anti-goals

- A hidden word that can be found twice (the filler spells it again, or
  one hidden word is part of another, like ICE in ICECREAM). A child who
  finds the wrong copy is confused.
- A sheet with fewer words than the form asks for.
- An allowed direction that almost never appears (the in-app generator
  already had this problem with diagonals and fixed it by trying
  directions in turn).
- Letters too small to circle.

## Approaches

One sensible way: the same sheet-builder pattern as Seek & Find, Maze and
Sudoku (recipe case class, tolerant URL codec, `pagesOf`, sheet body,
form, workbook `Settings`). The other ways do not fit: keeping the variant
buttons is what this work replaces; a Word-Search-only print page would
copy the builder.

## Decided

### Language

Unlike Maze and Sudoku, the puzzles depend on the language (the words and
the filler letters). Today the print uses the app language at print time.
The sheet keeps that: the words follow the app language. The shared
builder passes the language to the page generator, and a language change
makes new pages (my call: a language switch is rare, and a sheet in the
old language would be wrong). How the builder gets the language is left
to the builder (for example `pagesOf` gets a `Lang`; Seek & Find, Maze and
Sudoku ignore it).

### Recipe and URL

- `SheetConfig(perPage, size, words, diagonal: Boolean, backwards:
  Boolean, answers: Boolean)`.
- URL token: tolerant, like the other sheets (for example
  `pp4.s8.w6`, plus `.diag`, `.back`, `.ans` when on). Missing or bad
  tokens keep the first preset's values; size and words are clamped to
  their limits.
- Row summary in the workbook: the preset name, otherwise a short
  description (for example "11×11 · 8 words"), as in Sudoku.

### Generation

- Words come from `WordBank` for the language, normalized as today
  (`normalize`: letters only, upper case), length 3..size.
- Placement as today (directions in turn, random starts), only in the
  allowed directions. Words may cross on a shared letter.
- No hidden word is part of another hidden word on the same puzzle,
  forwards or reversed (the bank has ICE/ICECREAM, BALL/BALLOON,
  ROCK/ROCKET and some words twice).
- A word is not used twice on the same page; it can come back on another
  page.
- After the filler, every hidden word must occur exactly once in the grid
  in any of the 8 directions (an occurrence is a set of cells, so a
  palindrome read both ways counts once); a puzzle that fails gets new filler (or is
  made again), with a bound. Filler letters come from the placed words,
  as today.
- Page k has its own seed (from the sheet seed and k), so adding pages
  keeps the earlier pages, and the preview makes only the page it shows
  (as in Sudoku; `SheetBuilder.lazyPages` is there if it helps).

### Sheet layout

- Each puzzle: the grid, with its word list under it (as today). Grid
  size in mm per per-page value is left to the builder, with cells at
  least about 7 mm and today's boards as a guide (84 mm for 4 per page,
  150 mm for 1 per page).
- Answer pages: after the puzzle pages, titled "Answers" (in the page,
  as in Sudoku), small grids with each placed word outlined (for example
  a rounded line over its cells), labelled page·puzzle. The pager shows
  them as the last pages; the pages stepper counts puzzle pages only. In
  a workbook row with answers on, they follow the row's pages.

### Workbook migration

`word-search-easy|medium|hard` map to the Easy/Medium/Hard preset tokens
(the activity owns this map with literal ids, like
`SudokuSheet.legacyTokens`). Book presets use the new row.

## Tests

- Unit: codec round trip and bad tokens; limits (size by per page, words
  by size); for every preset and for the limits of the form, over many
  seeds: all asked words are placed, only allowed directions are used,
  each allowed direction appears on a sheet of several pages, every
  hidden word occurs exactly once, no hidden word is part of another;
  adding pages keeps earlier pages; answer pages match their puzzles;
  migration of old rows. In all 5 languages.
- e2e: presets and form, the size limit follows per page, URL round trip,
  answers switch adds the answer page, pages, print matches preview,
  workbook row and old rows, no console errors. The old print test (if
  any) is rewritten for the builder.

## Constraints

- Scala.js; `-Werror`; comments in ASD-STE100.
- Strings in all 5 languages.
- e2e needs `sbt fastLinkJS` first.
- Seek & Find, Maze and Sudoku must not change behaviour; their e2e pass
  unchanged.

## Left to the builder

- The size and word limits (within the 7 mm rule), grid mm per per-page
  value, the 2-per-page layout.
- How the builder passes the language.
- The URL token spelling.
- The answer-page layout and how the words are outlined.
- The retry bounds.
