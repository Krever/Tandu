# Dots and boxes print: design

## Intent

A print-only sheet of blank Dots and boxes boards, from the new prints
backlog (row 3a). Two players join dots with a pen; whoever closes a box
writes an initial in it and goes again; most boxes wins. The parent review
liked it, but found that the demo's boards sat so close that they looked
like one grid.

## Approaches

- **Full demo (size, shape, box marks, code).** Sizes, four shapes (square,
  heart, house, random) and star or numbered boxes, with a print code for
  the random parts. Rejected by the owner: too much for a pen-and-paper
  game.
- **Size and Square/Heart.** My recommendation after the owner asked how
  much of the complexity is worth it. Not picked.
- **Size only, square boards (picked by the owner).** One setting. No code,
  no "New boards" button, no black-and-white switch, like the Four in a row
  print.

## Design

- **Setting:** the board size, in boxes, as pills under "Board":
  - 5×5: 4 boards on a page, boxes of 15.5 mm.
  - 7×7 (default): 4 boards on a page, boxes of 11 mm.
  - 9×9: 1 board on a page, boxes of 16.5 mm.
  The boards on a page come from the size. (My call: the design said 2
  boards of 7×7, but 2 boards one over the other get about the same box
  size as 4 in 2 columns, with empty space at the sides; so 4.)
- **Page:** one rules line on top, then the boards with a 16 mm gap (the
  review problem). No name or score lines: the initials in the boxes are
  the score, and the Tic-tac-toe and Four in a row prints have none
  (owner's call).
- **No code:** the pages have no random part.
- **Where it shows:** a print-only sheet (`PrintOnly("dots-and-boxes")`),
  card 45 at the end of the catalog under "To play with", a book group and
  row ("Dots and boxes · 7×7 · 4 boards"). "How to play" is a rules card in
  the panel. All texts in the five languages.
- **Printed catalog:** card 45 is the tenth game, so the printed catalog
  gets a sixth page with one card (All), and the "To play with" print gets
  a second page.
