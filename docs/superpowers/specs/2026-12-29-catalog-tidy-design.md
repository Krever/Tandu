# Catalog tidy-up: the print window and the level choice

## Why

The owner found three parts of the print side cumbersome:

- On the catalog page, a big orange "Print the catalog" button and a
  "Black and white" switch sit in a row under the title. The row looks like
  the main action of the page, but printing the catalog is rare. The switch
  changes only how printing looks, so on the screen it seems to do nothing.
- In the sheet panel, "Start from Easy / Medium / Hard" looks like one more
  settings row. Most parents only pick a level and print.
- (Found in review) On a phone, the foot of the panel takes almost half of
  the screen.

## Approaches

Mockups: artifact "Tandu catalog toolbar and preset mockups".

- Catalog top: 1A a quiet button in the title row that opens a print window
  with the switch; 1B the switch in the ☰ menu and a text link; 1C a button
  in the filter row. **Picked: 1A.**
- Levels: 2A level cards in a band with "Fine-tune" under them; 2B a level
  pill in a band and the settings in a closed fold; 2C pick a level by its
  page. **Picked: a mix of 2A and 2B**: 2A's place (the top of the form
  column; under the pages on a phone), 2B's look (a tinted band with
  "Level" and big pills, a "Custom" mark), and the settings folded by
  default.

## Design

- **Catalog title row:** the title at the left, a ghost button
  "🖨️ Print the catalog" at the right (`cat-print`). It opens the print
  window (`cat-print-window`): three small 3 × 3 sheets (they go grey with
  black and white on), one line of text, the black-and-white switch with
  the hint "Also for all other printing", Close and Print. Print closes the
  window, then prints. Ctrl+P prints the catalog as before. The toolbar row
  is gone.
- **Level band** (`.sb-level`): "Level" and the preset pills, bigger than
  the settings pills, on a light sky tint. When the settings are not a
  preset, a "Custom" mark (`<p>-preset-custom`) shows at the end of the
  pills. The workbook row editor gets the same band (no fold there: the
  row editor opens on purpose).
- **Settings fold** (`<p>-settings`, a `<details>`): "Change the settings",
  with "Your own settings" when the settings are not a preset. Closed when
  the panel opens on a preset; open when it opens on own settings (a link
  or a reload). Sheets with one preset (Paper, Tic-tac-toe, Categories)
  have no band and no fold.
- **Panel order:** the form (band and fold), then "How to play", then
  "Also playable".
- **Phone (≤ 560 px):** the whole panel scrolls, the title sticks at the
  top, and Print and Add sit side by side in a bar at the bottom, with
  "Change book" over them. The page count, black and white, the code and
  the book name field come after the form, in a box. A long book name
  wraps to two lines on the Add button.

## Calls made in the build

- The fold has no short summary of the settings (such as "6×6 · shapes"):
  the sheets have no text for that, and the title already names the level.
- On a phone, Add still adds at once (no extra window for the book name);
  the name field is in the scroll, as before.
- The "Custom" mark is not a button: a tap on it does nothing.
