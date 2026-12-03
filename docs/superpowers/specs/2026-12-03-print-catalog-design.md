# Print catalog — design

## Intent

One page that shows everything Tandu can print, as example pages. It has
two readers:
- **A child** browses it (on screen or on paper) and picks what they want
  to do.
- **An adult** sees what is possible.

It works on screen, and it also prints. The printed catalog is for
**browsing, not solving**: small pictures of whole pages, many on one
sheet, each with a number and a name. Some activities show several
examples (one per kind of page).

The user's words on the hand-off from paper to screen: no typing; the
parent finds the example the child picked **on the same catalog page on
screen**.

## Goals

- A new page `/catalog`, reached from the home page (near the workbook)
  and from the workbook page.
- Examples grouped by activity (the activity's glyph, tint and name as the
  group header). Every example has:
  - a small picture of one whole A4 page (the real sheet, scaled down);
  - a **number** (1…N, one sequence through the whole catalog, in the
    order shown), large and easy to read;
  - a short **name** (the kind of page, for example "Pyramids"), and a
    small level tag where the level matters (Easy / Medium / Hard).
- The numbers on screen and on paper are the same.
- **Tapping an example** goes to that activity's print page with the same
  recipe (for sheet builder activities: `activity/<id>/print/<token>`).
- **Add to workbook** — a small button on each card, not part of the tap
  area: adds a row with this recipe to a workbook from a short list of the
  saved books plus "New book"; afterwards a short note with a link to that
  book.
- **Print catalog** button: prints the catalog as A4 pages, 9 examples per
  page (3 × 3), each with its number and name under the picture; a short
  title on the first page ("What would you like to print?" in the 5
  languages). The black-and-white switch applies.
- **Same catalog every time:** each example has a fixed seed, so the
  pictures do not change between visits or prints (they follow the
  language: words and alphabets are in the app language).

## Which examples

The rule: **one example for each kind of page that looks different**. The
level is a tag, not a reason for another example. Answer pages are not
shown.

The builder makes the list in one place (a catalog entry list). As a
starting point, about 35–40 entries:
- Seek & Find: find; count.
- Maze: square; circle; hex.
- Sudoku: pictures (4 × 4); digits (9 × 9).
- Word Search: one.
- Guide Robot: write the program; arrows and turns as needed to show the
  two looks.
- Math: practice; word problems; pyramids; path; scales.
- Word Builder: spell; missing letter; read; match; secret word; crossword.
- Letter Tracing: letters (Medium preset: the whole alphabet); picture
  words.
- Dot-to-Dot: numbers; letters (after the Dot-to-Dot builder lands; until
  then one entry from today's sheet).
- Memory cards; Tic-tac-toe grids; Gomoku grid; Battleships maps;
  Categories; Paper (blank, lined, squared).

Activities that are not on the sheet builder have no recipe token: their
**Open** goes to the activity's print page, and **Add to workbook** adds
their workbook row (the workbook already has a source for each, except
Memory and Categories: for those, no "Add to workbook").

A test checks that every printable activity has at least one entry, so a
new printable activity cannot be missed.

## Non-goals

- Typing a number, search, or filters (age, kind).
- Saving a child's picks on the device.
- New sheet types. The catalog only shows what exists.
- Answer pages.

## Anti-goals

- A printed catalog that is hard to browse: pictures too small to see what
  the sheet is, or numbers that a child cannot read.
- A catalog that is different each time (the child picked number 12, and
  number 12 is now something else).
- A slow page: dozens of full sheets render at once and the page freezes.

## Approaches

1. **Chosen:** a hand-made entry list in code (activity, name, level tag,
   how to draw the page, where Open and Add go). Sheet builder activities
   give a token; the page is drawn with `SheetBuilder.workbookPages`, which
   already makes a page from a token with no form. Other activities give a
   function that draws a page.
2. Generate the entries from every sheet builder's presets. No list to
   keep, but Easy/Medium/Hard often look alike and kinds of pages that no
   preset shows (Math's pyramids, Word Builder's crossword) would be
   missing.
3. Build the catalog from the workbook's groups and sources. They are
   close to a catalog, but they are one source per activity and do not
   know the kinds of pages.

## Screen layout

```
 [ Print catalog ]                       [B/W]

 ✍️ Handwriting
 ┌──────┐ ┌──────┐
 │ page │ │ page │
 │  ①   │ │  ②   │
 └──────┘ └──────┘
  Letters  Picture words

 ➕ Math
 ┌──────┐ ┌──────┐ ┌──────┐ …
```

- Cards in a responsive grid; on a phone 2 per row.
- The page pictures are drawn only when they come near the screen (lazy),
  so the page stays fast. Printing draws all of them, and waits for
  pictures and fonts as every print does.

## Print layout

- A4, 3 × 3 per page: each cell is the scaled page picture with a thin
  border, the number in a large circle at its top left, and the name
  under it.
- The group headers are not repeated per page; each cell shows the
  activity glyph beside its name instead, so a cell reads on its own.
- No buttons in print.

## Dot-to-Dot and parallel work

The Dot-to-Dot builder is built at the same time on another branch. The
catalog starts with today's Dot-to-Dot sheet (`DotToDot.printSheetBody`).
Whichever branch merges second updates the Dot-to-Dot entries (numbers
and letters, from the new builder's tokens).

## Strings

In all 5 languages: page title ("Print catalog"), the print title ("What
would you like to print?"), the names of the kinds of pages that do not
already have a label, Open, Add to workbook, New book, the "added" note,
the home and workbook links.

## Tests

- Unit: entry list — numbers are 1…N with no gaps, every printable
  activity has an entry, every sheet builder token decodes to a recipe
  that encodes back to the same token, fixed seeds give the same pages.
- e2e: the page shows all entries with their numbers; a tap on a card goes
  to the right print page with the recipe; Add to workbook adds a row to a
  chosen book and to a new book; printing gives 9 per page on A4 pages and
  every page fits; no element of a page picture is wider than the page; the
  catalog looks the same after a reload; the home and workbook links.
- Screenshots of the screen page and the print pages for a visual check
  before the final review.

## Left to the builder

- The final entry list within the rule above, and the names of the kinds
  of pages.
- The test-id prefix, CSS class names, file layout (for example
  `pages/CatalogPage.scala` and a catalog entry list), the route and
  router changes.
- How "Add to workbook" picks the book (within: saved books plus New
  book, then a note with a link).
- Card sizes and the lazy-drawing method.

## Builder's decisions

Decided by the builder (2026-12-03). Items marked **builder's call** are
inside the spec's "Left to the builder" list or follow from it. Items marked
**ruling** were a choice that the user could make differently; the builder
took the option closest to the intent above.

- **Route** (builder's call): `/catalog`, `Page.Catalog`. Code:
  `catalog/Catalog.scala` (the entry list, no DOM in the model) and
  `pages/CatalogPage.scala` (screen and print). Test-id prefix `cat-`.
- **Entry list** (builder's call), 38 entries, in this order:
  1 Small letters, 2 Picture words (Letter Tracing); 3 Dot-to-Dot (today's
  sheet); 4 Find and circle (Medium), 5 Count and circle, 6 Count and write
  (Seek & Find); 7 Shapes 4×4 (Easy), 8 Shapes 6×6 (Medium), 9 Digits 9×9
  (Hard) (Sudoku); 10 Square, 11 Circle, 12 Hex (Medium), 13 Square (Hard: one
  big maze) (Maze); 14 Write the program · Arrows (Easy), 15 Write the
  program · Turns (Medium), 16 Where does it stop? (Easy) (Guide the Robot);
  17 Practice rows (Easy: pictures), 18 Practice rows (Medium: sums),
  19 Secret word, 20 Number pyramids, 21 Math maze, 22 Balance scales
  (Medium) (Math); 23 Spell it, 24 Read and circle, 25 Match, 26 Secret word
  (Easy), 27 Missing letters, 28 Picture crossword (Medium) (Read & Spell);
  29 Word Search (Medium: four per page), 30 Word Search (Hard: one big
  grid); 31 Memory; 32 Tic-tac-toe, 33 Gomoku; 34 Battleships; 35
  Categories; 36 Blank, 37 Lined, 38 Squared (Paper).
  The rule "one per kind that looks different" also counts layouts that
  look different: picture sums vs plain sums, four vs one per page,
  count-and-circle vs count-and-write, 4×4 vs 6×6 vs 9×9.
- **Level tag** (builder's call): the name of the preset that the example
  starts from (the activity's own Easy / Medium / Hard label). No tag for
  Letter Tracing (the letters, not a level, make the page), Seek & Find
  counting, and all activities that are not on the sheet builder.
- **Names** (builder's call): the existing form labels of each kind of page
  (for example Math "Number pyramids"); new strings only for "Count and
  circle" and "Count and write". A single-entry activity uses its activity
  name.
- **Fixed seed** (builder's call): from the entry key (a stable text such as
  `math-pyramids`), not from its number, so that a new entry does not change
  the other pictures.
- **Tic-tac-toe and Gomoku have no Open** (ruling): the activity has no print
  page (the grids exist only in the workbook). Their cards are not links:
  no "Open ›", no hover lift; they show only "Add to workbook". Cost if wrong: a parent who wants to print one
  grid page must make a book.
- **Add to workbook** (builder's call): the small button on the card opens a
  panel at the bottom of the screen (a click outside it, ✕ or Esc closes
  it). The panel lists the saved books (picture and name, "Untitled" for no name) and "New book". A
  tap adds a one-page row with the example's recipe, saves, and shows "Added
  to <book>" with an "Open the book" link. "New book" makes an unnamed book
  that holds only that row.
- **Card sizes and lazy drawing** (builder's call): thumbnails 144 px wide
  on a phone (2 per row), 180 px on wider screens (3 per row); each thumbnail is drawn
  when it comes within 400 px of the screen (IntersectionObserver), and
  drawn again when the app language changes.
- **Print layout** (builder's call): each printed page is a 3 × 3 grid of
  cells; a cell does not break across pages; the first page has the title.
  The pictures are the same pages at a smaller zoom.
- **Links** (builder's call): on the home page a tile under the workbook card;
  on the workbook books list a button under "Create a book".
- **"Every printable activity has an entry"** (builder's call): the unit
  test lists the activities with no print sheet; every other activity in the
  registry must have an entry, and every workbook page source must be used
  by an entry. A new activity therefore fails the test until it is put in
  one of the two lists.
- **After the Dot-to-Dot builder merged** (ruling): entry 3 is "Numbers"
  (Easy preset, `d15.n1.x1.hint`) and entry 4 is "Letters"
  (`d30.abc.x2.hint`); the list has 39 entries, so the entries after 3 move
  up by one. The number circle is at the start of the name line under the
  page, not on the page: on the page it covered the page title. Cost if
  wrong: the number is a little further from the top-left corner.

## After the user review

The user said: "the numbers at the top are redundant but there is no way to
navigate to the print page for particular exercise. And last one with pages
- the grid/lines go outside the page".

- **No number chips** (ruling, user): the strip and its strings are removed.
  The numbers stay on the cards and on paper.
- **A tap opens the print page** (ruling, user): the whole card (picture and
  name line) is a link to the print page; a plain click goes there in the
  app, Ctrl/Cmd-click opens a new tab. The card lifts a little on hover and
  shows a focus ring; the name line ends with "Open ›". The large view is
  removed, and so is the action bar that the catalog added to the sheet
  builder zoom view (nothing else used it).
- **Add to workbook stays** (ruling, user): a small button under the card,
  reached with the keyboard, with the same book list, "New book" and
  "Added to …" note. Memory and Categories still have none.
- **Paper fits its frame** (builder's call): the lined and squared sheets
  were drawn 190 mm wide, so in a narrower frame the lines went past the
  page. The SVG now has no viewBox: its lines are at true millimetres (10 mm
  lines, 5 mm squares), the lines across go to 100 % of the width, and the
  SVG clips what is past its edge. The sheet is 100 % wide up to 190 mm. An
  e2e test checks that the Paper tool and the workbook still print a
  190 × 235 mm sheet with the same line steps.
- **Edge check** (builder's call): an e2e test checks every page picture on
  the screen and in print: no element is wider than the page box. Elements
  inside an SVG are not checked, because the SVG clips them (for example
  the pictures of Seek & Find).
