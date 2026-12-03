# Dot-to-Dot print builder — design

## Intent

Redo the Dot-to-Dot print page to the shared sheet builder pattern
(`SheetBuilder`, as for Seek & Find, Maze, Sudoku, Word Search, Guide
Robot, Math, Word Builder and Letter Tracing): presets, a short form, a
live preview, the recipe in the URL, and one workbook row with settings.

Today the print page has one button: 2 puzzles per page, 18–44 dots, the
numbers 1…n. The picture decides the dot count. A 4-year-old meets numbers
up to 44, which is too much.

The user's choices:
- **Difficulty by dot count** (option A): Easy has few dots, so a young
  child only needs the numbers they know.
- **Other sequences:** count by 2, 5 or 10, and letters A–Z.
- **No picture groups.**
- **Better puzzles:** today a dot and a number are sometimes so close to
  another dot that the child must guess which dot a number belongs to.
  The builder must fix this with a measurable rule (below).

## Goals

- Form:
  - **Dots** — up to 15 / up to 30 / up to 45.
  - **Labels** — `1, 2, 3` / `2, 4, 6` / `5, 10, 15` / `10, 20, 30` /
    `A, B, C`.
  - **Puzzles per page** — 1 / 2 / 4.
  - **Hint picture** — a switch: a small picture of the answer in a
    corner of each board.
  - **Pages** — the shared page stepper; **New sheet** changes the seed.
- Presets:
  - Easy: up to 15, `1, 2, 3`, 1 per page, hint on.
  - Medium: up to 30, `1, 2, 3`, 2 per page, hint on.
  - Hard: up to 45, `1, 2, 3`, 2 per page, hint off.
- Every number on every sheet belongs clearly to one dot (the clarity
  rule below), on all three dot levels and all three board sizes.
- One workbook row with settings; old rows keep a sheet that looks like
  today's.

## Non-goals

- Picture groups or a picture picker (the user said no).
- Colouring pages (code exists in `DotToDot.scala` but is not shown; it
  stays as it is).
- Hand-drawn or authored outlines. The pictures stay traced emoji.
- In-app changes other than what the shared generator gives for free (the
  in-app board keeps its current dot range; it gets the clarity fix).

## Anti-goals

- A number that sits as near to a different dot as to its own dot.
- Numbers or dots too small to read on a 4-per-page board.
- A sheet that changes when pages are added after it, or between two
  prints of the same URL on the same device.
- Old workbooks that lose their dot-to-dot pages.

## Approaches

**Dot level** (how Easy gets few dots):
1. **Chosen:** one generator with a level: per level a maximum dot count
   and a lower outline-match target (Easy accepts a rougher outline).
   Pictures that cannot make a good puzzle at a level are skipped at that
   level. Runs in the browser as today.
2. Make all puzzles at build time and ship them as data. Fully
   reproducible and testable on the JVM, but the trace needs a browser
   canvas with the picture font; a large tooling change.
3. Keep the dot count and make Easy only "bigger" (1 per page plus hint).
   The user rejected this: a 4-year-old still meets numbers up to 44.

**Clarity** (numbers near the wrong dot):
1. **Chosen:** a hard rule in the label placement, checked by tests, plus
   a fallback when no placement meets it (more space between dots, then
   skip the picture).
2. Only tune the current costs. Cheaper, but nothing guarantees the
   result; the user's problem comes back on some pictures.

## Generator

- **Pool:** the current pool of about 120 emoji, no groups.
- **Levels** (the builder tunes the targets with the /lab page; the
  maximums are fixed):

  | Level | Most dots | Fewest dots | Outline match (IoU) |
  |---|---|---|---|
  | up to 15 | 15 | about 6 | lower, e.g. 0.85 |
  | up to 30 | 30 | about 12 | e.g. 0.91 |
  | up to 45 | 45 | about 18 | 0.94 (today) |

  With the letter labels the most dots is also limited by the letters of
  the alphabet (below).
- A picture that cannot meet a level (too many dots needed, or the
  clarity rule fails) is skipped for that level. The /lab page shows, per
  level, which pictures pass. Each level must keep enough pictures that a
  10-page sheet with 4 per page has no repeats within a page and few
  repeats on the sheet (target: at least 40 pictures per level; if a level
  has fewer, the builder reports it).
- **Sheet:** one `Random(seed)` makes the pages in order (page k does not
  change when pages are added after it). Pictures are dealt as a shuffled
  deck: no picture comes twice before all pictures came once. No repeats
  within a page.
- **Same sheet again:** with the shipped picture font, the trace is the
  same on the same device for the same seed. The cache of bad pictures
  must not change which pictures a page gets (it only saves work).

## Labels

- `1, 2, 3`: 1…n. `2, 4, 6`: 2, 4, …, 2n. `5, 10, 15` and `10, 20, 30` in
  the same way (up to 450 for 45 dots: three-digit labels).
- `A, B, C`: the capital letters of the language, in its alphabet order
  (as Letter Tracing's alphabet: Polish has 32, German A–Z plus Ä Ö Ü,
  Spanish adds Ñ). The most dots is then the smaller of the level maximum
  and the alphabet length.
- Label width follows the label text (letters and three-digit numbers are
  wider than today's digit estimate).
- The start ring on the first dot and the closing arrow stay.

## The clarity rule

For every label: let `own` be the distance from the label box to its own
dot, and `other` the distance from the label box to the nearest other
dot. The label is **clear** when `other ≥ own × 1.6` and
`other − own ≥ 1.2 mm` on paper (the builder may tune the numbers, but
not below these). Labels also must not touch a line that the child
draws, another label, or a dot, as today.

- The placement treats an unclear position as a collision (it never wins
  over a clear position).
- When no clear position exists for some label: make the puzzle again
  with more space between dots (larger minimum gap) and, if that fails,
  skip the picture for this level and board size.
- The rule is measured **in mm on paper**, so it holds on each board size.
  Labels and dots keep a minimum printed size: the builder sets label and
  dot sizes in mm per board size so a 4-per-page board stays readable
  (target: label text at least about 2.5 mm high).
- The label placement and the rule are pure geometry with no DOM: the
  builder moves them to a part that runs in JVM unit tests.

## Pages and boards

- 1 per page: one large board (the full body width). 2 per page: two
  boards stacked, as today but filling the page. 4 per page: a 2 × 2 grid.
- Each board: the dots, labels, start ring, closing arrow and detail
  layer, as today. Hint on: the colour picture, small (about 15–20% of the
  board width), in a corner that does not cover dots or labels (the
  builder picks the free corner). It follows the black-and-white switch.
- Every sheet fits one A4 page.

## Recipe and URL

`SheetConfig(level, labels, perPage, hint)`. One path segment, tolerant
like the others, any order; the builder picks the token words. Example
shape: `d15.n1.x1.hint`, `d45.by5.x2`, `d30.abc.x4`. Bad or missing parts
keep the first preset's values; an empty token gives the first preset.

## Workbook

- One `sheetSource("dot-to-dot", …)` with settings, as the others.
- Old rows have the same id and no params. They get a recipe that looks
  like today's sheet: up to 45, `1, 2, 3`, 2 per page, no hint (= Hard),
  not the first preset. The builder picks how (for example a default for
  rows without params).
- Book presets: age 4–5 gets Easy, age 6–7 gets Medium, travel gets
  Medium.
- Row summary as the others: the preset name, else a short summary
  (level and labels).

## Strings

New form labels in all 5 languages (dots, its three levels, labels, its
five choices, puzzles per page, hint picture, Easy/Medium/Hard, New
sheet), in the style of the other sheet forms. The old print hint and
button labels go if nothing else reads them.

## Tests

- Unit (JVM, pure geometry): the clarity rule holds on synthetic shapes
  (dense curves, two close parallel edges such as legs, sharp corners)
  for each board size; labels for each sequence (`2, 4, 6`, `10 … 450`,
  Polish letters); the letter limit on dots; codec round trips and bad
  tokens; presets; legacy row default; deck dealing (no repeats within a
  page).
- e2e: presets fill the form and URL; URL read back; each preset and each
  label kind prints a full sheet that fits one A4 page; preview equals
  print; **the clarity rule measured on the rendered sheets** (label and
  dot boxes from the DOM) for every level × board size; on the /lab page
  each level has enough passing pictures; workbook row with settings
  saves and prints; an old row without params prints 2 puzzles.
- Screenshots of each preset and of 4 per page for a visual check before
  the final review.

## Left to the builder

- The IoU targets and minimum dot counts per level, minimum gaps per
  board size, label and dot sizes in mm.
- The token words, the test-id prefix, CSS class names, file layout (for
  example `DotToDotSheet.scala` next to `DotToDot.scala`, and a pure
  geometry file).
- The exact clarity numbers, at or above the floors given.

## Builder's calls (builder check, 2026-12-03)

Decisions the spec leaves open, made by the builder before the plan. Each is
"builder's call" unless marked "ruling" (a guess at what the user wants).

- **Board cell and hint (ruling).** A board is the dashed cut-line cell.
  The cell is not square on any page layout (1 per page: 186 × 245 mm,
  2 per page: 186 × 120 mm, 4 per page: 91 × 120 mm), so the square dot
  area leaves a free strip in each cell. The hint picture goes in the
  corner of the cell that is in this strip. It then never covers a dot or
  a label, on every picture. Size: about 17% of the dot area width. It is
  text in the picture font (a content-picture class), so it follows the
  black-and-white switch.
- **Label size.** "Label text at least about 2.5 mm high" means the digit
  (cap) height on paper. Starting sizes (tuned with screenshots): label
  font 5.0 / 3.8 / 3.5 mm and dot radius 1.1 / 0.9 / 0.8 mm for 1 / 2 / 4
  per page. The labels use the app font (Outfit, shipped), weight 600.
- **Clarity distances.** `own` and `other` are distances from the label
  box (the text box as drawn: advance width × font box height) to the dot
  centre. Starting numbers: ratio 1.6, gap 1.2 mm (the floors). A label
  must also not cover a dot mark, the start ring or another label (hard,
  part of "clear"). Touching a drawn line stays a strong soft cost, as
  today.
- **Minimum gap per board** in mm on paper between two dots in a row,
  converted to raster px per picture; the fallback makes it 1.4 × larger.
- **Levels with letters.** Most dots = min(level maximum, alphabet
  length); the fewest dots and the IoU target stay those of the level.
- **Tokens.** Level `d15` / `d30` / `d45`; labels `n1` / `by2` / `by5` /
  `by10` / `abc`; per page `x1` / `x2` / `x4`; flag `hint`. A missing flag
  is off (as in the other sheets), so `d45.n1.x2` is Hard. Test id prefix
  `dtd`, CSS prefix `dts-`. Order on encode: level, labels, per page, hint.
- **Workbook default (ruling).** The dot-to-dot row default is the Hard
  recipe: a row without params (an old row) prints today's sheet. A new
  row from the add grid also starts as Hard (one default for both; the
  parent then picks a preset in the row form).
- **Title.** With letter labels the sheet title says "connect the letters"
  (one new string per language); otherwise the current title.
- **Print mode page.** The rules card and the sheet hint of the mode stay.
  `printSheetBody`, `renderOffline` and the old print CSS go.
- **Deck.** One shuffled deck of the whole pool per round; a picture that
  fails for the recipe is skipped. A new round never puts a picture on a
  page that already has it. With no usable picture at all (no font), the
  star puzzle fills the place.
- **Cache.** Per session: (picture, level, cap, board, labels) → puzzle or
  reason. Kept only when the picture font state is final. It saves work;
  the result is the same with or without it.
- **In-app.** Same dot range and IoU as today (18–44, 0.94); clarity on a
  virtual board where 1 view unit = 1 mm.
- **Lab.** `/lab/N` cards show, per level and board, pass/fail and the dot
  count; `/lab/levels` shows the number of passing pictures per level ×
  board (numbers) and per label kind on 4 per page.
