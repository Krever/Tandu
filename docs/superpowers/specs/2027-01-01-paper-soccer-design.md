# Paper soccer print: design

## Intent

A print-only sheet of blank Paper soccer fields, from the new prints
backlog (row 3c). The parent review found gaps in the demo's rules (no move
left, moving along the wall) and a wrong goal rule ("score in the goal with
your number").

## Approaches

- **Demo-like, with goal labels.** Fields with "Goal of ____" name lines and
  a full rules list. Rejected by the owner: which goal is yours is
  pointless to mark, and the rules must be short.
- **Set up like Dots and boxes (picked).** One setting, the field size; the
  fields on a page come from it. No code: the fields have no random part.

## Design

- **Setting:** the field size, in squares, as pills under "Field":
  - 6×8: 4 fields, squares of 9 mm.
  - 8×10 (default, the usual field): 4 fields, squares of 7.5 mm. (My
    call: 2 fields side by side leave half of the page empty; the game is
    often played on 5 mm squared paper.)
  - 10×12: 1 field, squares of 14.5 mm.
- **Field:** a dot at each grid point, a thick wall, a goal 2 squares wide
  at each end (3 dots at its back), a big centre dot where the ball starts.
- **Rules (short, the non-obvious ones only):** move to any next dot (slanted
  too); never on a line or along the wall; a used dot or the wall: move
  again; score in the other goal; no move left: you lose. One line on the
  page; 4 short lines in "How to play".
- **Where it shows:** a print-only sheet (`PrintOnly("paper-soccer")`),
  card 46 at the end of the catalog under "To play with", a book group and
  row ("Paper soccer · 8×10 · 4 boards"). Texts in the five languages.
