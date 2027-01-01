# Roll and draw: design

## Intent

A print-only sheet from the new-prints backlog (item 1). The parent
review named it the favourite: no preparation with a real die, little
ink, fun for one child, a playdate or a car trip.

The child rolls a die once for each row of a chart (body, eyes, mouth,
arms, legs, a thing on top), finds the column with the same dots and
draws that part in a big frame. At the end the child colours the
creature and names it.

## Decided by the owner

- No paper die to cut out: the family uses a real die.
- The only setting is the theme: Monster, Robot or Alien. Every sheet has
  all 6 rows (no row count, no levels).

## Approaches

1. **A form with one theme row, one preset (chosen).** The theme is not a
   level, so the panel shows no level band and no fold. The catalog has
   one card for each theme.
2. Three presets (one for each theme). Rejected: the level band would say
   "Level: Monster / Robot / Alien", which is wrong.
3. An activity on the Play side too. Rejected: there is nothing to play
   on the screen.

## Design

- `tandu.prints.RollAndDrawSheet` on the sheet builder. Token: the theme
  (`monster`, `robot`, `alien`).
- The parts are the line drawings of the demo sheet (print-demos, demo
  12), moved into `RollAndDrawParts` as data (tag and attributes), not
  raw SVG text. Each theme has at least 6 parts for each row.
- The seed picks 6 different parts for each row and their order. The
  pages of one print come from one random sequence, so each page has a
  different chart and page k does not change when pages are added.
- Page: a short note, the chart (die faces 1–6 across, rows down), then a
  frame "Draw your … here" with the line "My … is called ____". It fits
  one A4 page.
- No black-and-white switch (only black and grey lines). A new spec field
  `namesSettings = false` removes "Custom" from the panel title and the
  page footer, because the theme is not a level.
- A new print route `PrintOnly`: a sheet with no activity. The catalog
  group (🎲, plum) and the page title come from `Catalog.printOnlyName`.
- Catalog: three "To play with" cards at the end of the list, so the
  numbers of a printed catalog do not change. Workbook: a source
  `roll-and-draw` with the label "Roll and draw · Robot".
- "How to play" fold: the rules in 5 languages.

## Left to the builder (calls made)

- The texts and the theme names in the 5 languages.
- The sizes on the page (rows 22 mm, frame 96 mm).
