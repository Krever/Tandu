# Categories print page — design

Date: 2026-12-05. PRINTING.md row 12.

## Intent

Move the Categories score sheet to the shared `SheetBuilder` print page
(as Memory, Tic-tac-toe and Battleships), with a small number of
settings. Categories is a game "to play with", not a worksheet.

The user's words and choices:
- "Do we need all those options? 1 or 2 sheets is probably redundant."
  No sheets-per-page setting (also not for Battleships).
- The Total row is always on the sheet (not a setting).
- "Printing letter upfront changes game dynamics, don't do it." The
  letter headers stay empty; the players write the letter of the round.
- No presets (as Tic-tac-toe).

## Today

`Categories.scala`, mode "print": a Print button, the on-screen letter
roller, a 3-minute timer and a hidden print sheet. The sheet is one A4
table: the 10 core categories of the language (`CategoryBank.coreCategoriesFor`)
down the left, 3 empty letter columns, a Score column. Not in the
workbook. Catalog entry `categories` (kind To play), `Fixed` page.

## Design

- **Settings (two, independent):**
  - **Categories:** Basic (the 10 core categories, as today) or Mixed
    (10 random categories from `CategoryBank.categoriesFor(lang)`, from
    the seed). Pills.
  - **Rounds:** 2–5 empty letter columns, default 3. Stepper.
- **"New set"** button only with Mixed (`seeded = _.mixed`).
- **Pages:** all pages of one print have the **same** categories (each
  player needs the same sheet; the page count is the number of players'
  copies). "New set" changes the set for all pages.
- **Sheet:** one per A4 page. Header row: "Category", N empty letter
  cells, "Score". One row per category, then a **Total** row (label in
  the category column, empty score cell; the letter cells of that row are
  empty too). Row height large enough to write in (about 12 mm); the
  table fills the page width; text that is too long wraps.
- **Default and token:** default Basic, 3 rounds. Token like `basic.r3` or
  `mixed.r4` (plus `.pN` from the builder). Tolerant decode: bad or
  missing parts keep the default; rounds clamped to 2–5.
- **Screen:** the mode "print" renders `SheetBuilder.printPage` with an
  intro that keeps the letter roller and the timer (used during the
  game) and the rules card (as Battleships). The old Print button and the
  hidden print sheet go away.
- **Title:** "Scattergories" is a brand name. English "Scattergories
  sheet" becomes "Categories — score sheet"; Spanish "Hoja de
  Scattergories" becomes "Categorías — hoja de juego". The other
  languages already use generic names (Państwa-Miasta, Petit Bac,
  Stadt-Land-Fluss).
- **Catalog:** the card stays a To play card; it shows the default page
  and opens `/activity/categories/print/basic.r3`.
- **Workbook:** not in the workbook (no change).

## Approaches

1. **SheetBuilder page with two settings (chosen).** Same pattern as the
   other print pages; small.
2. More settings (category count, sheets per page, printed letters):
   refused by the user as not needed or bad for the game.

## Non-goals

Pick-your-own categories, category count, printed letters, sheets per
page, presets, workbook rows.

## Tests

Unit: codec round trip and tolerant decode; Basic gives the core list;
Mixed gives 10 distinct categories of the language, stable for a seed,
the same on every page; the spec has no presets row and New only with
Mixed. e2e: form (pills, stepper bounds), URL round trip, column count
follows rounds, Total row present, Mixed shows New and the same
categories on all pages, page fits A4, print = preview, the title has no
"Scattergories", catalog card opens the print page, letter roller and
timer still on the screen.

## Left to the builder

Exact CSS sizes, string names and translations of new labels (Basic,
Mixed, Rounds, Total, New set) in all five languages, file layout
(`CategoriesSheet.scala` next to the other sheets).
