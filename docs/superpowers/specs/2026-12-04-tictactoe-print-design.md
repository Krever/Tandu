# Tic-tac-toe / Gomoku print page — design (short)

## Intent

Part of the print redo (PRINTING.md row 10). Tic-tac-toe has no print page
today: its "paper" mode shows only the rules, and the grids live only in
the workbook (two fixed sources: `tic-tac-toe-grids`, 20 small 3×3 boards;
`gomoku-grids`, two 10×10 boards). The catalog shows both under "To play
with", with no page to open. The user approved the design below and said:
"we don't need presets here. rest is fine".

## Goals

- **One print page for both games**, `/activity/tic-tac-toe/print[/<token>]`,
  on `SheetBuilder` (form, live preview, URL token, pages, print = preview).
  The activity gets a `print` mode, so the Play side shows "Also printable ›"
  and the print page "Also playable ›" (see `Sides`).
- **Form:**
  - Game: Tic-tac-toe (3×3) or Gomoku (five in a row).
  - Tic-tac-toe: boards per page 6 (large) / 12 / 20 (small, as today).
  - Gomoku: board 10×10 (two per page, as today) or 15×15 (one per page).
  - Pages: the usual page count stepper.
  - Rows that do not apply to the chosen game are hidden (as Letter Tracing
    hides rows; the hidden value is kept).
- **No presets** (user decision). `SheetBuilder` gets a way to show no
  presets row (for example: a spec with exactly one preset shows no presets
  row; that preset is the default recipe). The default recipe is
  Tic-tac-toe, 20 boards (today's page). Other builders do not change.
- **Workbook:** the two sources become one source with settings
  (`Workbook.Settings`, editor = the same form). Old rows keep their pages:
  `tic-tac-toe-grids` → Tic-tac-toe 20 boards, `gomoku-grids` → Gomoku
  10×10 (`Workbook.Codec.legacyRows` or the builder's equivalent). The
  "Starter" workbook preset that uses `tic-tac-toe-grids` keeps its page.
- **Catalog:** the two entries stay ("Tic-tac-toe": 20 boards; "Gomoku":
  10×10), kind "to play with", with "Open ›" to the print page with their
  token, and "Add to workbook".
- Boards are blank grids, clear black lines, fit one A4 page; the paper
  rules (mode `paper`) and the in-app game do not change.

## Non-goals

New games (four in a row, dots and boxes), presets, pictures on the boards.

## Tests

Unit: codec round trip and tolerant decode; every recipe gives boards that
fit the page body; old workbook rows map to the stated recipes. e2e
(`e2e/tic-tac-toe.spec.ts` or a new print spec): form shows/hides rows by
game, URL round trip, pager, print = preview, every page fits A4, no
presets row, catalog cards open the print page with their token, workbook
row with settings and the old-row mapping (`e2e/workbook.spec.ts`), the
mode chooser on the Play side shows no print tile (existing sides tests).
Screenshots of each recipe, checked by eye.

## Left to the builder

Token words, file layout (for example `TicTacToeSheet.scala`), line widths,
margins, strings in 5 languages (remove strings nothing reads).
