# Four in a row print: design

## Intent

Backlog item 3b. The game is on the Play side already; its "On paper"
mode only told the family to draw a 7 × 6 grid. The owner asked for a
print page set up like the Tic-tac-toe print. The parent review called
it the best value of the pen-game pads: 6 boards a page, for the car or a
restaurant.

## Approaches

1. **Its own sheet, like Tic-tac-toe (chosen, approved).** A hidden
   "print" mode in the game's chooser opens the sheet panel; a catalog
   card; a workbook source.
2. A third game on the Tic-tac-toe sheet. Rejected: Four in a row is its
   own activity, with its own "Also playable" link and rules.

## Design

- `FourInARowSheet` on the sheet builder. Token: `7x6.pp6` (size, boards
  per page).
- Settings: board 6×5, 7×6 (classic, the default) or 8×7; boards on a
  page 2, 4 or 6 (default 6). 2 boards are in one column, else 2 columns.
  The cells are as large as the area allows; a circle is at least 6.5 mm.
- A board: a light grey frame of empty circles, the column numbers on top
  and two small feet, like the real game.
- No code and no "New" button (no random part), no black-and-white switch
  (only black and grey), no "Custom" (`namesSettings = false`).
- "How to play": the game's paper rules. Their first line now says "Use a
  printed board, or draw a grid 7 squares wide and 6 tall", in 5
  languages, so the same rules fit the On paper mode and the print.
- Catalog: a "To play with" card at the end (number 44), so the numbers
  of a printed catalog do not change. Workbook row label: "Four in a Row
  · 7×6 · 6 boards".

## Calls made

- The circle size: in the approved design I said about 8 mm for 8×7.
  The real size is about 6.7 mm at 8×7 with 6 boards (7.6 mm at 7×6).
- The form labels are the Tic-tac-toe labels ("Board", "Boards per
  page"), so no new texts.
