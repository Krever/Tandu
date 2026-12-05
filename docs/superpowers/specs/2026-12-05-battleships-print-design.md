# Battleships print page — design (short)

## Intent

Part of the print redo (PRINTING.md row 11). Today the Battleships print
mode has two buttons, "Print maps" and "Print rules" (`Printable.printSlot`).
The maps page puts both players on one sheet: per player a 10×10 "my
fleet" grid, an "enemy waters" grid and a list of the ships. The workbook
has the same page as a fixed source `battleships`. The goal is a print
page that also suits younger children.

The user's words and choices:
- "Don't need presets, num of ships can be a setting."
- "Already placed is a good, orthogonal setting."
- "I don't know if we need printed rules if we add ships to be placed
  alongside the player board."
- After the first review: "name label is redundant, we could get presets
  in the end to compose size of grid with num of ships." Labels stay
  Easy / Medium / Hard (a smaller board is easier for a young child).

## Goals

- **One print page** on `SheetBuilder` (form, live preview, URL token,
  pages, print = preview), with **three presets**, each a board with its
  full fleet: Easy 6×6 · 5 ships, Medium 8×8 · 7, Hard 10×10 · 10. A
  preset keeps "ships already placed". The bare page opens on Easy (as
  other print pages); the catalog card and old workbook rows use Hard
  (today's page).
- **Form, three independent settings:**
  - **Board:** 6×6 / 8×8 / 10×10.
  - **Ships:** a stepper, the number of ships. The fleet is the first N
    ships of a per-board list, largest first. The classic 10×10 list is
    today's `Domain.FleetSizes` (4, 3, 3, 2, 2, 2, 1, 1, 1, 1). Lists for
    6×6 and 8×8 are the builder's call (ships not longer than about half
    the board; all ships must always fit with the no-touch rule). The
    stepper range depends on the board (at least 2 ships; at most the list
    length); changing the board clamps the count.
  - **Ships already placed** (switch, off by default): each player's fleet
    is drawn on their own "my fleet" grid at a random place (seeded; ships
    never touch, also not at corners, as the game rule in `Domain`). The
    two players get different fleets. "New" (the builder's new button)
    makes new placements; with the switch off, nothing is random (hide the
    New button then, or show it only when placed: builder's call).
- **Sheet:** one A4 page per game, two halves (player 1, player 2) with a
  dashed cut line between them, so that each player keeps their half
  hidden. Each half: "Player N" (no name line), "my fleet" grid, "enemy
  waters" grid (both with A–J / 1–10 style coordinates for the board
  size), and the **fleet drawn as ship shapes** next to the grids (the
  ships to place, and to tick off when sunk). Pages = more games (each with
  new placements when placed).
- **Rules:** no separate rules print (my call, from the user's doubt). The
  print page keeps the rules card on the screen. The sheet carries only a
  very short line if it fits (for example "Place your ships. Ships do not
  touch. Take turns: call a square."), builder's call; never a full page.
- **Default recipe** = today's page: 10×10, 10 ships, not placed.
- **Workbook:** the `battleships` source gets settings (`Workbook.Settings`,
  editor = the same form). Old rows (no params) print the default recipe.
- **Catalog:** the Battleships entry ("to play with") opens the print page
  with its token and keeps "Add to workbook".
- In-app and P2P Battleships do not change. The "Print rules" button and
  its page go.

## Non-goals

Other ship shapes, a printed full rules page, salvo or other
variants.

## Tests

Unit: codec round trip and tolerant decode (clamped ship count per
board); fleets per board and count; placement never overlaps, never
touches (also diagonally), stays inside the board, differs between the
two players, is stable for a seed and does not change page k when pages
are added; every recipe fits the page body. e2e (`e2e/battleships/` or a
new print spec): form (board change clamps ships), URL round trip, presets
(keep placed), placed switch draws the ships on both "my fleet" grids and
not on "enemy waters", pager, print = preview, every page fits A4, the cut
line, no "Print rules" button; catalog opens the print page; workbook row
with settings and the old-row default (`e2e/workbook.spec.ts`).
Screenshots of each board size with and without placed ships, checked by
eye.

## Left to the builder

Token words, file layout (for example `BattleshipsSheet.scala`), fleet
lists for 6×6 and 8×8, ship shape drawing, the short line on the sheet,
strings in 5 languages (remove strings nothing reads, such as the print
maps / print rules labels if unused).
