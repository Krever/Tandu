# Catalog sheet panel and print codes (design)

Date: 2026-12-29. Mockup: "A2" in the catalog mockups artifact.

## Intent

The print catalog has two actions for each card today: open the print page,
or open the add window. The owner wants one place for each sheet, where the
parent can print it or add it to the book. They also want replicability: the
same pages can be printed again, from the app or from the paper.

## Goals

- One sheet panel. A tap on a catalog card opens it. It has the settings,
  every page that will print, and two buttons: Print and Add to book.
- The preview shows all the pages, answer pages too. What the preview shows
  is what prints, in the catalog and in the book.
- Each sheet has a print code (the seed, 4 characters). The code is in the
  link and in the footer of each printed page. A typed code gives the same
  pages again (with the same settings).
- The book prints the pages that its preview shows. Its print window can
  give the whole book new pages (one book code) or take a code from an
  earlier print.

## Non-goals

- No "+" quick add on the cards (owner: "we aim for simplification").
- No "Last: …" code link in the book print window (owner: drop).
- The code does not hold the settings: there is no server.

## Decisions

### Print code

- A code is 4 Crockford base32 characters (0-9, A-Z without I, L, O, U):
  20 bits. Input is case-free; I/L read as 1, O as 0. The code is the seed
  of `Spec.pagesOf`.
- A new panel starts with a random code (as the print page did).
- The footer of each printed page shows, at the right: the settings summary
  (preset name or "Custom"), "Code 7K2Q" and "2/4" (page of the sheet).

### The sheet panel (replaces the print page and the add window)

- Route `/print/<id>/<token>`, `Page.PrintSheet(id, token)`. `id` is the
  print route id (activity id, or "paper"). The token is the recipe token,
  then `.p<n>` (pages) and `.k<code>` (the code). The print hub shows the
  catalog with the panel open. Close goes back to `/print`.
- Old links: `/activity/<id>/print[/<token>]` and `/tool/paper[/<token>]`
  open the panel (legacy routes, like `/catalog`; Main replaces the address).
  The "Also printable" link of a play page opens the panel too.
- Content: head (glyph, activity, sheet name and level, close), a small
  "How to play" fold (the rules card of the old print page) when the
  activity has one, "Also playable ›" when the activity has a play mode, the
  presets and the form, all pages (labelled "Page 2 of 4", "Answers"),
  then a foot: Pages stepper, black and white, code chip and New game,
  Print, and Add to book (when the workbook has the source).
- Pages column: two pages in a row on a computer; one column of pages on a
  phone, under the form. A tap on a page enlarges it (the zoom of today).
- Add to book: the row gets the settings, the page count and the code, so
  the book prints the same pages. The name field of a book with no name,
  "Change book" and the badge on the cards stay as in the cart.
- The page count goes to 10 in the panel and in the book (Workbook.MaxCount
  5 → 10), so the panel needs one stepper.

### The book

- `Row` gets `code: Int`. A row from before has no code in storage: it gets
  one on read, from the book id and the row index (the same on each read,
  until the next save writes it).
- The row editor on the workbook page shows all pages of the row, with the
  code chip and New game; they change the row code.
- New rows (the workbook add grid, presets) get random codes.
- Print the book opens a small window: "Print · N pages", "New pages" (a new
  book code; each row code comes from the book code and the row index; the
  preview changes at once), and a code field ("Book code"; a typed code does
  the same as New pages with that code). The cover shows the book code when
  every row has the code from it.
- The book JSON and the share link keep the codes ("k" on a row, "k" on the
  book).

## Approaches considered

- A: one panel (picked by the owner). B: a print tray, C: three-column
  studio, D: expand in place. B and D need more steps for one sheet; C costs
  the most and loses the picture grid.
- Book replicability: per-row codes plus an optional book code (picked), or
  one book code only (rows could not keep the pages of their preview), or
  fresh pages on each print (owner: the print must be the preview).

## Left to the builder

- Exact layout and CSS of the panel on a computer and a phone.
- Test ids: the panel keeps the spec test ids of the print page
  (`<prefix>-print`, `-preview`, `-pages`, `-new`, presets, form).
