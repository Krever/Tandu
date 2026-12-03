# Letter Tracing print builder — design

## Intent

Redo the Letter Tracing print page to the shared sheet builder pattern
(`SheetBuilder`, as for Seek & Find, Maze, Sudoku, Word Search, Guide
Robot, Math and Word Builder): presets, a short form, a live preview, the
recipe in the URL, and one workbook row with settings.

Today the print page has three buttons (capitals, small letters, digits).
Each button prints the full set, 10 rows per page, in alphabet order, with
the letters drawn by the system font of the device. The workbook has four
sources (upper, lower, numbers, random).

The user's problems with the old print:
1. Only part of the page is used.
2. It always starts from "a".

The user wants **one kind of page** (rows of guide lines to trace and
write on). The choice is **what** the rows hold and **how much help** a row
gives. The letters must look the same on every device and like the
letters a school teaches. A two-column layout should let one page hold
the whole alphabet.

## Goals

- One page type: ruled rows that fill the page height. Each row: a dark
  model, then guide copies, then empty space to write (the amount set by
  the guide level).
- Form:
  - **What to trace** — a choice of two modes (user's choice after the
    first build): **Own text** or **Picture words**.
    - **Own text:** **Text** — one text field, like the pages box of a
      print dialog (below), with quick-fill buttons for the capitals, the
      small letters and the digits of the language. **Pairs** — a switch:
      each letter shows with its other case (`Aa`). **Random order** — a
      switch; off = the order of the field.
    - **Picture words:** rows of Word Builder words, each with its
      picture, always dealt at random. The text, pairs and random order
      rows are hidden in this mode (they do nothing there); their values
      are kept for when the mode is own text again.
  - **Guide** — Trace / Fade / Write (below).
  - **Size** — Big (8 rows), Medium (11 rows), Small (16 rows), per
    column.
  - **2 columns** — a switch: two columns of half-width rows.
  - **Pages** — the shared page stepper.
- Presets:
  - Easy: `A-`, Big, Trace, 1 column.
  - Medium: `a-`, Small, Fade, 2 columns (the whole alphabet of any of
    the 5 languages on one page: Polish capitals are the longest set, 32).
  - Hard: field empty, Picture words on, Small, Write, 1 column.
- Letters drawn with **Andika** (SIL, OFL), shipped in `fonts/`, so every
  printer prints the same shapes (one-storey a and g, clear I l 1).
- One workbook row with settings; old rows keep their sheets.

## Non-goals

- Answer pages (nothing to check).
- Dotted guide letters and stroke-order arrows. They need our own letter
  paths (centre lines), a separate project.
- Cursive or joined writing.
- Several page types (the user said one type is enough).

## Anti-goals

- A sheet that looks different on another computer.
- A page with a big empty part (the old print's problem).
- Rows that run off the page or a page that spills onto a second sheet.
- Old workbooks that lose their letter tracing pages.

## Approaches (font)

1. Keep the system font — no work; shapes differ per device and may not be
   the school shapes.
2. **Chosen:** ship a font made for beginning readers (Andika), cut down
   to the letters the app needs. Same shapes everywhere, small file.
3. Draw our own letter paths — the only way to dotted guides and stroke
   arrows; a large separate project.

The page structure has one sensible way (the sheet builder, like the other
activities), so there was no choice to make there.

## The "What to trace" field

Items are separated by commas; spaces around items are ignored; empty
items are dropped. The field text is at most 200 characters.

- **Range** `X-Y`, where X and Y are single characters of the same
  sequence of the language: the capitals, the small letters (both in the
  order of `HangmanBank.lettersFor`, so Polish `a-e` is a ą b c ć d e) or
  the digits 0–9. `Y-X` (backwards) gives the reverse order.
  - **Open ranges** as in a print dialog: `X-` runs to the end of X's
    sequence, `-Y` from its start. So `A-` is all capitals of the
    language, `a-` all small letters, `m-` from m to the end.
  - A range whose ends are not in one sequence (for example `a-Z`) is
    dropped.
- **Single character** (for example `m`): one row unit.
- **Longer item** (for example `Ola`, `mama`): a word unit, cut to 12
  characters. The limit is per word, not for the field.
- Case is as typed: `A-` gives capitals, `a-` small letters.
- **Pairs on:** every letter that has the other case becomes the pair
  capital + small (`A` or `a` → `Aa`). Characters with no other case
  (digits, ß) stay single. Words do not change.
- The field gives a list of **units** in its order. A unit fills one row
  (the model and its copies).
- Quick-fill buttons put `A-`, `a-` or `0-9` into the field (adding to
  the text after a comma when the field is not empty). Their labels show
  the first and last character of the language set (for example `A–Ż`).
- An empty field with Picture words off gives empty ruled rows (free
  writing). The form does not refill the field.

## The row

A row is a set of three guide lines (top, dashed middle, base line), as
today, and a sequence of **slots**. The first slot is the dark **model**.
The other slots are **guides** (grey), **faint** guides (lighter grey) or
**empty**.

| Guide | Slots after the model |
|---|---|
| Trace | all grey |
| Fade | about the first half grey, then one or two faint, then empty (today's row of 7 slots: 4 grey, 2 faint) |
| Write | one grey, then empty |

With only 2–3 slots in a row (long words, half-width rows): the model is
followed by grey slots; Fade makes the last slot faint when the row has 3
or more slots; Write keeps one grey slot.

The number of slots fills the row width (full width, or half width with
2 columns); a unit is never cut. A row always holds the model and at
least one more slot: when two units do not fit at the row's size, the
guide lines and glyphs of that row are drawn smaller (vertically centred
in the same row height) until two fit (my call; the page layout stays
the same).

- **Picture word rows:** the picture at the start of the row (not a
  slot), then the word as the unit. Words from `WordBuilderBank` (German
  nouns with their capital). Word length by size so that at least 2 units
  usually fit: Big 3–4 letters, Medium 3–5, Small 3–6. Unused words first
  within a sheet.

## Pages and rows

- Size gives the rows per column (8 / 11 / 16). Rows fill the printable
  page height exactly; the glyph size follows the row height.
- 2 columns: two columns of half-width rows; units go down the left
  column, then down the right column.
- The units walk through the list across pages: page 1 starts at the
  first unit, page 2 continues, wrapping to the start at the end of the
  list (so every page is full).
- Random order deals the units as a shuffled deck: every unit comes up
  once before any repeats.
- Picture words on: all rows are picture words (the field is ignored).
- One RNG from the seed makes the pages in order, so page k does not
  change when pages are added after it (as the other builders).

## Recipe and URL

`SheetConfig(items: String, pairs: Boolean, words: Boolean, guide: Guide, size: Size, columns2: Boolean, random: Boolean)`
(names are the builder's).

Token, one path segment, tolerant like the others, any order:
`t~<items>.<guide>.<size>[.cols2][.pairs][.words][.random]`, then the
shared `.pN`. Examples: `t~A-.trace.big`, `t~a-.fade.small.cols2`,
`words.write.small`.

- The items are escaped so the token cannot split: `.` `%` `/` `?` `#`
  and spaces are percent-encoded; letters (also Polish, German...),
  digits, `-` and `,` stay readable. The builder may choose another safe
  escape with the same property.
- No `t~` token = empty field.
- Bad or missing guide or size keep the first preset's value; flags are
  off when missing. An empty token gives the first preset.

## Font

- **Andika Bold** (today's glyphs are weight 600; bold is easier to trace
  inside). Source: the `google/fonts` repository (`ofl/andika`), OFL.
- Cut down to Basic Latin, Latin-1 Supplement and Latin Extended-A
  (U+0020–007E, U+00A0–017F): this covers the letters of all 5 languages
  (Polish ą ę ł ń ś ź ż, German ä ö ü ß, Spanish ñ, French accents) and
  most names.
- Kept as `fonts/tracing.woff2` with Andika's OFL text beside it, built by
  a script like `scripts/picture-fonts.mjs` (download, cut with uv +
  pyftsubset) and a `--check` that `prebuild` runs. The builder chooses
  whether this is a second script or a part of the existing one.
- CSS: an `@font-face` "Tandu Tracing", used by the print glyphs.
- Print waits for the font: printing must not start before
  `document.fonts` has the font (otherwise the first print may use the
  fallback font).
- Characters outside the cut-down font fall back to the system font
  (accepted).

## Workbook

- One `sheetSource("letter-tracing", …)` with `Settings`, as the others.
- Old rows map to recipes with the same content (fade, Small, 1 column,
  the field order):
  - `letter-tracing-upper` → `t~A-.fade.small`
  - `letter-tracing-lower` → `t~a-.fade.small`
  - `letter-tracing-numbers` → `t~0-9.fade.small`
  - `letter-tracing-random` → `t~A-,a-,0-9.fade.small.random`
  The row count stays the page count; pages start at the first unit
  (today `pageIndex` did the same). Small has 16 rows instead of 10 (the
  old page left space empty), and the last page is filled by wrapping
  (my call; the user asked for full pages).
- Book presets that use the old rows switch to the new row with a preset
  (like `wordBuilderRow` / `mathRow`), my call: the age 4–5 book gets
  Easy, the age 6–7 book gets Medium.
- `Workbook.Ctx.pageIndex` has no other user after this change; the
  builder removes it if nothing else needs it.
- Row summary: the preset name, else the field text (or the picture
  words label) and the size, as `WordSheet.tokenSummary`.

## Strings

New form labels in all 5 languages (what to trace, its placeholder with
an example such as `A-, m-p, Ola`, pairs, picture words, guide and its
three levels, size and its three levels, 2 columns, random order, "New
sheet"), in the style of `WordForm`. The old print hint and variant button
labels go if nothing else reads them (the in-app pills still use `upper` /
`lower` / `numbers` / `random`).

## In-app

The in-app tracing canvas stays as it is, with one change (my call): it
draws its guide letter in the same Andika font, so the letter shapes match
the printed sheet. It waits for the font before the first draw.

## Tests

- Unit: presets; field parsing (ranges, open ranges, backwards ranges,
  Polish ranges, bad ranges dropped, single characters, words cut to 12,
  pairs); codec round trips (items with `.`, spaces, commas and Polish
  letters) and bad tokens; rows per page by size and columns; slot
  pattern per guide; units walk across pages and wrap; random deals every
  unit once before repeats; picture words mix with field units; adding
  pages keeps earlier pages; word lengths by size; legacy row mapping.
- e2e: presets fill the form and URL; URL read back; quick-fill buttons;
  preview equals print; every size, with and without 2 columns and
  picture words, fits one A4 page (≤ 275 mm) and fills it (rows reach
  near the bottom); a Medium preset page holds the whole Polish alphabet;
  the tracing font is loaded (`document.fonts.check`); workbook row with
  settings saves and prints; old rows keep their sheets.

## Left to the builder

- Exact slot counts per unit and size, and the per-character width
  estimate used to fit units (check by e2e that rows do not overflow).
- Row and glyph geometry per size.
- The test-id prefix (`lt`), CSS class names (`lts-*`), and file layout
  (for example `LetterTracingSheet.scala` next to `LetterTracing.scala`).
