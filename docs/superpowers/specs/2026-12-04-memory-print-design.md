# Memory print page, and "To play with" in the print catalog — design

## Intent

Part of the print redo (PRINTING.md row 9): every printable activity gets
a print page on the shared sheet builder (`tandu/ui/SheetBuilder.scala`),
as Seek & Find, Maze, Sudoku, Word Search, Guide Robot, Math, Word Builder,
Letter Tracing and Dot-to-Dot already have.

Memory is different from those sheets: the page is not solved on paper.
The cards are cut out and played with. The user's words and choices:
- "We need to make sure it's not in workbook."
- The print catalog should set it apart, "similar to battleships,
  tictactoe etc.", taking inspiration from the filter on the Play side.
  The user picked **filter chips** on the Print side.
- "We don't need more variations here, a single config for num of cards
  is probably enough." (Same picture twice, as today; no pair kinds, no
  themes.)
- "Back side prints are a nice idea, as long as we can limit amount of
  ink it takes."

## Today

- `Memory.scala` print mode: rules card, black-and-white switch, Print
  button, one fixed page: 24 pairs (48 cards, 6 × 8 grid, dashed cut
  lines), always the first 24 emoji of `Memory.Emojis`, each pair side by
  side. `Memory.printSheetBody()` is also used by the catalog entry.
- Memory is not in the workbook.
- The catalog (`tandu/catalog/Catalog.scala`, shown on `/print` by
  `PrintPage` + `CatalogPage`) lists 39 entries in activity groups. Game
  materials are mixed in with the worksheets: Memory, Tic-tac-toe and
  Gomoku grids, Battleships, Categories.

## Goals

### Memory print page (sheet builder)

- **One setting: pairs.** A stepper (range 4–24). The card size follows
  from the count: the deck fills one A4 page with the largest square cards
  that fit (fewer pairs, bigger cards). Presets:
  - Easy: 6 pairs (12 large cards);
  - Medium: 12 pairs (24 cards);
  - Hard: 24 pairs (48 cards, as today's page).
- **Pictures:** each deck is a random choice of distinct pictures from
  `Memory.Emojis` (the in-app pool), dealt by the page seed. "New set"
  (the builder's new button) changes the seed. The two cards of a pair
  are identical. The cards are laid out in a random order on the page
  (no need to keep pairs side by side; the parent shuffles after cutting
  anyway, my call).
- **Pages:** the usual page count stepper; each page is another deck with
  other pictures (decks of one sheet do not repeat a picture while the
  pool lasts, then they may).
- **Back side switch** (off by default). When on, each card page is
  followed by its back page:
  - The back page has the same grid, mirrored left to right, so each back
    lines up with its card when the sheet is printed on both sides and
    flipped on the long edge.
  - **Little ink:** no solid fills. A hatch pattern with a small Tandu
    mark (the "◉" glyph or the wordmark) in outline in the middle of each
    card, dense enough that the picture on the front does not show through
    ordinary paper, within the ink limit of the user decision below.
    Black and white mode uses the same grey.
  - A one-line note on the back page (small, at the bottom, not on the
    cards): "Print on both sides, flip on the long edge." in 5 languages.
- **Cut lines:** dashed, as today, on the front; the back has the same
  grid lines (thin, light), so either side can be cut.
- **Not in the workbook:** the spec gets no workbook source; nothing in
  `Workbook.scala` changes for Memory.
- **URL:** the recipe is a token after `/activity/memory/print/`, for
  example `n12.back.p2` (token words are the builder's call; `pN` is the
  page count of `SheetBuilder.decodePages`, so pairs need another letter).
  Old link `/activity/memory/print` (no token) opens the first preset
  (Easy), as in every other builder. Tolerant decode as in the other builders.
- **In-app Memory is unchanged.**

### Catalog: "To play with" filter

- Each catalog entry gets a **kind**: worksheet or "to play with". "To
  play with" = Memory, Tic-tac-toe grids, Gomoku grids, Battleships,
  Categories. Paper (blank, lined, squared) counts as worksheet (it is
  paper to write on, my call). All other entries are worksheets.
- **Filter chips** at the top of the Print catalog, in the style of the
  Play side's kind chips: `All` · `✏️ Worksheets` · `✂️ To play with`. One
  is active at a time; `All` by default. The choice is remembered (local
  storage), as the Play side remembers its filters.
- Entries keep their numbers under the filter (no renumbering), so a
  number on the printed catalog always finds the same card on screen.
- **Order:** the "to play with" entries move to the end of the catalog,
  after all worksheets (Paper included), so the numbers run worksheets
  first, games last. Under `All`,
  the games sit under one extra heading "✂️ To play with" above their
  groups.
- **Printed catalog:** prints the entries the filter shows. Under `All`
  the "To play with" heading appears on paper too, before the first game
  cell (it may start a new row of the grid; the A4 fit rule holds).
- **The Memory catalog entry** becomes a sheet-builder entry (Medium
  preset, front page only), so the catalog card opens
  `/activity/memory/print/<token>`. It has no "Add to workbook" button.
  Battleships and Tic-tac-toe keep theirs (they stay in the workbook).

## Non-goals

- Pair kinds (picture and word, number and dots ...), themes, card shapes.
- Memory in the workbook.
- Changing the Battleships, Tic-tac-toe, Gomoku or Categories print pages
  (their own redo comes later in PRINTING.md).
- A filter by activity or by age on the Print side.

## Anti-goals

- A back side that uses a lot of ink (solid or dark fills, large dark
  marks).
- Backs that do not line up with their fronts on a both-sides print.
- Cards a child can tell apart from the back (the picture showing
  through, or backs that differ from card to card).
- A filter that renumbers entries, or hides the catalog cards' "Open"
  links.
- A preview that differs from the print.

## Approaches (catalog)

1. **Chosen: filter chips** at the top of Print (`All` / `Worksheets` /
   `To play with`), like the Play side. One tap answers "I want to print a
   game".
2. Two sections without a filter: simpler, but a parent scrolls past all
   worksheets to find the games.
3. Only a badge on game cards: light, but does not help to find them.

The Memory page itself has one sensible way: a sheet-builder spec, as the
other print pages.

## Tests

- Unit: codec round trip (pairs × back × pages), clamping, old/empty
  token → default; card grid: for every pairs value 4–24 the grid holds
  2 × pairs cards, cards are square and fit the page body, fewer pairs
  never give smaller cards; a deck has `pairs` distinct pictures, each
  twice; back page mirrors the front grid (card i of row r on the front
  is card (cols − 1 − i) on the back); pages of one seed are stable when
  pages are added.
- e2e (`e2e/memory.spec.ts` or the existing Memory spec): form, presets,
  URL round trip, pager, print = preview, every page fits one A4 page,
  back switch adds a back page after each card page, back has no solid
  fill (measure: no element with a dark background), catalog card opens
  the print page; Memory is not in the workbook's add list.
- e2e (`e2e/catalog.spec.ts`): the three chips; `To play with` shows only
  the 5 game entries with their original numbers; the choice survives a
  reload; the printed catalog under `All` has the heading and the games
  last; under `To play with` it prints only the games; all pages fit A4.
- Screenshots of Easy, Medium, Hard fronts and one back page, colour and
  black and white, checked by eye.

## Left to the builder

- Token words, file layout (for example `MemorySheet.scala`), the exact
  hatch (angle, spacing, grey) and mark, the card margins and gaps, chip
  styles within the app's look, strings in 5 languages.

## Builder's calls (builder check, 2026-12-04)

- The catalog's `Sheet` source always has a workbook row today; Memory
  needs a sheet entry without one (no "Add to workbook" button).
- The printed catalog's fixed 9-per-page grid changes so that the "To play
  with" heading fits and every page stays on one A4 page.
- The Print chips are single-select (the Play chips are multi-select; only
  their look is borrowed).
- All 48 `Memory.Emojis` are already in both picture fonts.
- `@page` margins are 10 mm on all sides, so a back mirrored left to right
  lines up with its front.

## User decision (2026-12-04, after the builder check)

Hiding the front wins, within an ink limit (option B):
- The back pattern may be denser and darker than a sparse light hatch
  (for example a cross-hatch in mid grey), but it covers **at most about
  15% of each card's area** with ink, and has no solid fills. The builder
  computes the coverage from the pattern geometry (line width × line
  length / card area) and a unit test pins it at ≤ 15%.
- The e2e "no dark background" check stays (no solid fills).
- Show-through cannot be tested: before the pattern is final, the user
  prints one sheet on both sides and holds it to the light. The builder
  makes the pattern easy to tune (one place for spacing, width, grey) and
  reports the values it chose.
