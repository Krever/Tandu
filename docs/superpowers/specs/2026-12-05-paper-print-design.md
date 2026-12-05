# Paper print page — design

Date: 2026-12-05. PRINTING.md row 13 (the last row).

## Intent

Move the Paper tool to the shared `SheetBuilder` print page, so it
looks and works like the other print pages, and add one new kind of
paper: handwriting rows for children who learn to write.

The user's words and choices:
- Approved the proposal: one print page, kind and size settings, no
  presets, no black-and-white switch; workbook rows merged into one row
  with settings; catalog cards open the page with their kind.
- "Go with handwriting."

## Today

- `tools/Paper.scala`: three buttons (blank / lined / squared), each
  prints one page with `Printable.printSlot`. Route `/tool/paper`
  (`Page.Tool(id)`, no sub-path).
- `Workbook.paperSheetBody(kind)`: blank; lined, a line every 10 mm;
  squared, a 5 mm grid. Area 190 × 235 mm. CSS `.wbk-paper*`.
- Workbook: three sources `paper-blank`, `paper-lined`, `paper-squared`
  in group `paper`.
- Catalog: three `workbookPage` cards (`paper-blank`, `paper-lined`,
  `paper-squared`) that open `Page.Tool("paper")`.

## Design

- **Settings:**
  - **Kind:** Blank / Lined / Squared / Handwriting. Pills.
  - **Size:** Small / Medium / Large. Pills. Hidden (or disabled) for
    Blank, because blank paper has no size.
    - Lined: line spacing 8 / 10 / 14 mm.
    - Squared: square side 5 / 7 / 10 mm.
    - Handwriting: three-line rows (top line, dashed middle line,
      baseline), with a gap between rows for descenders. Row height (top
      line to baseline) about 8 / 10 / 14 mm; the builder picks the gap
      and the exact values so that rows are easy to write in for each
      size.
  - Default: Lined, Medium (10 mm, today's lined page).
- **No presets row** (one preset), **no "New" button** (`seeded = _ =>
  false`), **no black-and-white switch** (`colour = false`).
- **Lines:** the light grey of today (`.wbk-paper-line`). The dashed
  middle line of handwriting is lighter or dashed so the child sees the
  difference.
- **Page:** one sheet per page; the page count of the builder makes
  copies. The sheet fills the printable area as today. Title as today
  (the paper name), unless the builder finds a better per-kind title.
- **Token:** for example `lined.m`, `squared.s`, `hand.l`, `blank`
  (plus `.pN`). Tolerant decode: bad or missing parts keep the default.
- **Route:** Paper is a tool, and `SheetBuilder.printPage` reads and
  writes `Page.Activity(id, "print" :: token)`. The builder makes the
  print page work for the tool too (for example `/tool/paper/<token>`,
  or a generalised page/route parameter in `printPage`), and keeps
  `/tool/paper` working (it opens the default). Sides (`Sides.scala`)
  must still put Paper on the Print side.
- **Workbook:** one source `paper` with settings (as the other sheet
  sources). Old rows `paper-blank`, `paper-lined`, `paper-squared` map to
  it with the token of today's sheet (blank; lined 10 mm; squared 5 mm),
  the same way as `TicTacToeSheet.legacyTokens` and `legacyRows`.
  Workbook presets that use the old ids are updated.
- **Catalog:** four cards, one per kind (Blank, Lined, Squared,
  Handwriting). The first three show today's sheets (blank; lined
  Medium = 10 mm; squared Small = 5 mm), Handwriting shows Medium; each
  opens the print page with its token. They stay worksheets ("paper to write on"), in the paper group.

## Approaches

1. **SheetBuilder page (chosen).** Same as every other print page.
2. Keep the three buttons and add a fourth: no settings, not in line
   with the rest. Refused.

## Non-goals

Dotted paper, music staves, coloured lines, margins settings, presets.

## Tests

Unit: codec round trip and tolerant decode; legacy workbook ids map to
today's sheets; line counts / spacings per kind and size. e2e: form
(kind pills, size hidden for Blank), URL round trip on the tool route,
`/tool/paper` still opens, every kind and size fits A4, print = preview,
no New button, no b&w switch, workbook row with settings and an old row
printing today's page, catalog cards open the right token, Paper stays
on the Print side.

## Left to the builder

Exact handwriting geometry, CSS, string names and translations (five
languages), the route shape for the tool, file layout (for example
`tools/PaperSheet.scala`).
