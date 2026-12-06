# Catalog book cart — design

Date: 2026-12-05.

## Intent

Make it smooth to compose a workbook from the catalog, "like a shopping
cart a bit". Today "Add to workbook" opens a small bottom panel that
lists the books and adds the card's fixed settings without showing them,
so the author does not see what goes into the book.

The user's words and choices:
- "'Add to workbook' should place configuration in the popup, so the
  author knows what he's adding."
- Editable settings in the popup (not read-only).
- "The goal is to have smooth composing of the book from the catalogue.
  Like a shopping cart a bit."
- Build the book bar **with** the in-catalog list of the book's rows.

## Today

`src/main/scala/tandu/pages/CatalogPage.scala`: each card has a
`cat-add` button (only when `e.source.row` is defined) that opens
`addSheet`: a bottom sheet with the saved books and "New book"; a tap
adds the card's row (`Workbook.Row(sourceId, 1, Some(token))`) at the end
of the book and shows "Added to …" with "Open book". Books are loaded and
saved with `Storage.loadWorkbookBooks` / `saveWorkbookBooks` and
`Codec.booksFromJson` / `booksToJson`; `Workbook.freshRecipe(rows)` makes
a new book. Every workbook source that a catalog card can add has
`settings: Option[Workbook.Settings]` with `editor: Var[String] =>
HtmlElement` (the workbook row editor, `SheetBuilder.embedded`: presets,
form, live preview of one page) and `summary`.

## Design

### Current book

- The catalog has one **current book**. Its id is kept in local storage
  (new key, for example `tandu.catalogBook`, next to
  `tandu.catalogFilter`). If the saved id is no longer a saved book, there
  is no current book.
- With no current book, the first add goes to a new book (made at that
  moment), which becomes the current book.

### Book bar

- A bar fixed at the bottom of the catalog screen (no-print), always
  visible on the catalog. It shows the book's cover emoji and name, and a
  count: "6 sheets · 11 pages" (rows and total pages).
- With no current book, it says something like "No book yet" and offers
  the choice of book.
- Actions: **Change book** (a chooser with the saved books and "New
  book"), **Open book** (goes to `Page.Workbook(Some(id))`), and a tap on
  the bar (or a "▴" toggle) opens **the list**.
- After an add, the count changes with a short highlight (one purposeful
  motion, off under `prefers-reduced-motion`).
- The page leaves room at the bottom so the bar does not cover the last
  cards.

### The list (cart view)

- Opens from the bar as a panel over the catalog (a bottom sheet on a
  phone, a panel on a large screen). Esc, the close button or a tap
  outside closes it.
- One line per row of the current book, in book order: the group glyph
  and name, the settings summary (`settings.summary(token)`), a page
  count stepper (as the workbook row: − at one removes the row) and a
  remove button. A total line: "11 pages".
- Changes save at once to the stored books (the same storage as the
  workbook page), and the bar and the card badges follow.
- Empty state: a short line that says to add sheets from the catalog.
- "Open book" in the list too (reorder and print stay in the workbook
  editor).
- Not in scope: reorder in the list, editing a row's settings in the
  list.

### Add window

- "Add to workbook" on a card opens a window (full-screen sheet on a
  phone, centred dialog on a large screen) with:
  1. the title: the example name;
  2. the **editable settings**: the workbook source's `settings.editor`
     on a token `Var` that starts from the card's token (form + live
     preview, the same editor as a workbook row);
  3. **Pages**: a stepper, default 1;
  4. the main button **"Add to <book name>"** (or "Add to a new book"
     with no current book), and a small "Change book" link that opens the
     same chooser as the bar.
- After the add, the window closes, the row (with the edited token and
  the page count) is at the end of the current book, and the bar count
  highlights. If the save fails, the window stays open and shows the
  existing "save failed" text.
- Esc, the close button or a tap outside closes the window without a
  change.

### Card badge

- A card shows a small badge, for example "✓ in book" or "✓ ×2", when the
  current book has rows with the same source and the same settings token
  as the card. Rows with edited settings do not count for the card.

### Workbook page

- No change of behaviour. It reads the stored books when it opens, so
  changes from the catalog show there.

## Approaches

1. **Book bar + list + editable add window (chosen).** The book is
   chosen once; each add is one window and one tap.
2. Editable add window only, book chosen each time: still a step per add.
3. Read-only summary in the window: refused; the user wants it editable.

## Non-goals

Reorder or settings editing inside the list, printing from the catalog
bar, several current books, sync between devices.

## Tests

Unit where there is pure logic (add row to book, counts, badge match,
current-book fallback). e2e: add window shows the form and preview from
the card's settings; a changed setting and page count go into the book;
the bar count and highlight; first add makes a new book that becomes
current; change book; the current book is remembered after a reload; a
deleted book falls back to no book; card badges; the list shows rows with
summaries, page stepper and remove, and changes show in the workbook
editor; Esc/close/outside tap close without change; the bar does not
cover the last cards; nothing of it prints.

## Left to the builder

Exact layout and CSS, string names and translations (five languages),
how the bar and list are split into components, motion details.
