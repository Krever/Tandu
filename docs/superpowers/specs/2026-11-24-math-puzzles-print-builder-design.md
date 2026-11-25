# Math print sheet: six puzzle page types on the builder

Date: 2026-11-24 · Size: project

## Intent

Sixth activity on the shared sheet builder (`ui/SheetBuilder.scala`; see
the local `PRINTING.md`). The user did not like the first proposal (today's
drill rows with more settings) and asked for a rethink from scratch. Ten
ideas were scored against criteria (fun, checks itself, practice per page,
ages, measurable difficulty, content cost, its own thing); a mix was
proposed, a throwaway prototype of six page types was built
(https://claude.ai/artifact/6jtV1HczB4Aj6pVxvMQUrH), and the user kept all
six: "keep all six, write it up. The tricky bit is to make it a simple
enough experience when generating. But hopefully good presets will be
enough."

So the goal is two things at once: **puzzle pages that a child enjoys and
that check themselves**, and **a form that stays simple**, with presets
that do most of the work.

## Today

- Print: 3 level buttons (easy: pictures, count/compare/add/subtract to
  10; medium: numbers, compare/add/subtract to 10; hard: add/subtract/
  missing number to 20), 14 rows per page, one task per row. Tasks use the
  global random generator (not seedable).
- Workbook: 3 sources `math-easy|medium|hard`.
- The in-app math game uses the same model (`TaskKind`, `Stem`, `Choice`,
  `Task`, `Level`) and generator.

## Goals

### Page types (chosen with chips, like Maze shapes; one type per page; pages go through the chosen types in shuffled rounds)

1. **Practice rows**: today's drill. With pictures (up to 10): count,
   add with two groups, take away (crossed out), one column, 12 rows.
   With numbers: add, subtract, missing number, compare (< > =), two
   columns, 30 tasks.
2. **Secret word**: three hidden words per page. A word comes from the
   word bank of the app language. Each letter box has a sum under it; the
   key (number = letter) holds the word's letters and decoy letters, so
   guessing does not work. Checks itself: the letters make a word.
3. **Number pyramids**: six pyramids per page (3 rows up to 10, 4 rows
   above). Each brick is the sum of the two under it; some bricks are
   blank; each pyramid can be solved brick by brick and has one solution.
   Blanks above given bricks force subtraction. Checks itself: the bricks
   add up.
4. **Math path**: a 5 × 6 grid; colour every box that makes the target
   number; the coloured boxes make one path from START to the flag. Other
   boxes are near misses (target ± 1 or 2). With pictures (up to 10), the
   boxes show groups of things and the child colours the boxes with the
   target number of things. Checks itself: the boxes make a path.
5. **Colour by answer**: a 10 × 10 pixel picture; each square has a sum;
   the key gives a colour for each answer; a picture appears. Checks
   itself: the picture.
6. **Balance scales**: eight scales per page; both pans weigh the same;
   one weight is missing. Checks itself partly: both sides must match.

### The form (short on purpose)

1. Page types: the six chips (at least one stays on).
2. Numbers up to: 10, 20, 100.
3. Crossing ten: a switch; applies from 20 up (disabled at 10). Off: no
   sum crosses a ten (12 + 3, 15 − 4; at 100: 34 + 25). On: at least half
   of the sums cross a ten where the answer allows it (7 + 5, 13 − 6,
   34 + 28).
4. Pictures: a switch; applies up to 10 (disabled above); used by
   Practice rows and Math path.
5. Answers: a switch, off by default (see Answers).
6. Pages (the builder's stepper).

Everything else is fixed per page type (amounts, layout, the operations:
+ and − together, never a negative result). The user's worry is
simplicity; presets carry the rest.

### Presets (they set the whole recipe; answers off)

| Preset | Page types | Numbers | Crossing | Pictures |
|---|---|---|---|---|
| Easy (4–5) | Math path, Practice rows | 10 | – | on |
| Medium (6–7) | Secret word, Number pyramids, Math path, Colour by answer | 20 | off | off |
| Hard (8+) | Secret word, Number pyramids, Math path, Balance scales | 100 | on | off |

### Answers

When on, the sheet ends with answer pages: each puzzle page again, solved
(the letters in the boxes, the bricks filled, the path coloured, the
picture coloured, the weights written, the answers written), small, four
on a page (2 × 2), labelled with the page number. Built on
`SheetBuilder.withAnswers` / `answersBody` (one entry per puzzle page).

### Workbook

Math is one row kind with settings, built with `Workbook.sheetSource`. Old
rows `math-easy|medium|hard` map to the presets (`presetRows`).

## Non-goals

- Changes to the in-app math game (its generator may get a random
  generator parameter; the game keeps random tasks).
- Other operations (×, ÷), money, clocks, number lines, bingo.
- A setting for every amount (rows, words per page, grid size).

## Anti-goals

- A form that needs explaining (the user's main worry).
- A self-checking page that does not check itself: a secret word whose
  answers are not all in the key, a pyramid with two solutions or one that
  cannot be solved brick by brick, a math path with a second path or a gap,
  a colour key with two colours for one answer.
- A negative number, a number above the range, or crossing ten when it is
  off.
- Text too small to write in, or a page that spills onto a second sheet.

## Approaches

- **One Math sheet with six page types (picked).** One activity, one
  workbook row, one form; the types share the number settings.
- Six separate print activities: rejected, too many entries and forms for
  a parent.
- Drill rows with more settings (the first proposal): rejected by the
  user ("I generally don't like this one too much").

## Decided

### Sums

- One generator of sums for an answer: + or − at random, both numbers ≥ 1,
  everything within the range, the crossing rule above 10 (off: never; on:
  preferred, at least half where the answer allows it). Every page type
  uses it.
- No sum twice on a page where the range allows it.
- **Crossing a ten** (my call after the builder check): a sum crosses a ten
  when its ones step goes past the next ten, not when it lands on one or
  starts from one. Addition `a + b` crosses when `a % 10 + b % 10 > 10`;
  subtraction `a − b` crosses when `a % 10 ≠ 0` and `a % 10 < b % 10`.
  Whole tens never cross (34 + 25, 60 + 40). So 7 + 5, 13 − 6, 34 + 28
  cross; 3 + 7, 12 + 8, 20 − 5, 10 − 3, 60 + 40 do not ("making ten" and
  "from a ten" are the easier steps before real crossing).
- **The rule covers every sum the child works out** (my call), also the
  hidden ones: the brick sums of a pyramid that the child fills in, and
  the pan totals and the missing weight of a scale. Off: none of them
  crosses. On: at least half of the printed sums, and at least one
  computed sum per pyramid and per scale, where the numbers allow it.

### Language

- Secret word uses the word bank of the app language (letters only, upper
  case, as Word Search's `normalize`; length 4 to 7) and decoy letters from
  that language's letters. The builder already passes the language to
  `pagesOf`.
- Colour names in the colour key are strings (5 languages), with a colour
  swatch next to each (the sheet may print in black and white).

### Colour by answer pictures

- A small built-in library of 10 × 10 pixel pictures (at least 8; for
  example fish, heart, house, cat, tree, boat, star, flower), each with at
  most 5 colours (one may be "leave white"). Pictures go through the
  pages in rounds.

### Pages

- Page k has its own seed (`SheetBuilder.withAnswers` gives it), so adding
  pages keeps earlier pages; the preview makes only the page it shows.

### Recipe, URL

- `SheetConfig(types: Set[PageType], range: Int, crossing: Boolean,
  pictures: Boolean, answers: Boolean)`.
- URL token: tolerant (for example `practice-path.n10.pics`, plus
  `.cross`, `.ans`). Missing or bad tokens keep the first preset's values.
- Row summary in the workbook: the preset name, otherwise a short
  description (for example "Up to 20 · 3 page types").

## Tests

- Unit: the sum generator (answer, range, no negatives, crossing off never
  crosses, crossing on crosses at least half where possible; the edge
  cases above); pyramids and scales follow the rule for their computed
  sums; for every
  page type, every range and setting, many seeds: the self-check holds
  (secret word: all answers in the key, values distinct, word from the
  bank of that language; pyramid: one solution, solvable brick by brick;
  path: exactly one path, decoys never the target; colour: every square's
  sum equals its colour's number, numbers distinct; scales: missing weight
  ≥ 1); codec and bad tokens; types in rounds; adding pages keeps pages;
  answers match; old workbook rows; 5 languages.
- e2e: presets and form, the disabled switches (crossing at 10, pictures
  above 10), URL round trip, answers, pages, print matches preview, every
  type fits one A4 page (height check as in Word Search), workbook row and
  old rows, no console errors.

## Constraints

- Scala.js; `-Werror`; comments in ASD-STE100; strings in 5 languages.
- e2e needs `sbt fastLinkJS` first.
- Other sheets do not change behaviour.

## Left to the builder

- Exact sizes and fonts per page type (the prototype is the guide).
- The pixel pictures (designs and colours).
- The rule for how many pyramid bricks are blank, and which.
- URL token spelling; retry bounds.
- Whether the new code reuses the in-app model or has its own small model.

## Changes after the first look at the built pages

- **Colour by answer is dropped.** The user did not like it. Five page
  types stay. Medium is now Secret word, Number pyramids, Math path and
  Balance scales up to 20.
- **Take-away picture rows:** with things already crossed out, a child
  counts what is left and does not subtract. Now the row shows all the
  things and "− k"; the child crosses out k, then counts. The picture
  instruction says so.
- **Picture Math path:** in rows of five, every path box had the same
  shape, and the dot strip next to the target showed that shape, so a
  child matched shapes without counting. Now the things sit at random
  spots (a 5 × 3 grid, each spot moved a little) and the dot strip is
  gone. Sum paths do not change.
- **Balance scales:** the missing weight is an empty dashed box (no "?",
  so there is room to write), and the weights are centred on their pans.

## Changes after the second look

- **Math path becomes Math maze** (the URL token stays `path`). Big
  coloured boxes took too much crayon and ink. Now it is a maze, built
  by the Maze page's carving (8 × 7 cells, 6 × 5 with pictures), and the
  child draws one line. 14 gates are dashed doors across a passage, each
  with a sum (or things to count, scattered):
  - 5 open gates (the target) along the route and 2 in dead ends;
  - 7 shut gates (target ± 1 or 2) on extra passages that make loops.
  With the shut gates closed there is one way through. With all gates
  open, the shortest way goes through a shut gate, so a way found only
  by looking fails.
- **More per page:** Practice rows 36 (pictures 16), Secret word 4 words,
  Number pyramids 8.
