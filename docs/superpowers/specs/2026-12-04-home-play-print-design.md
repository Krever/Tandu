# Home: Play or Print — design

## Intent

The user's words: people come to the app with **one of two goals**,
almost never both at the same time: they want to **play**, or they want to
**print** something. So the app should narrow things down at once. Today:
- it is not easy to find all the prints;
- the workbook is hidden at the bottom of the home page;
- every activity opens a "How do you want to play?" screen that mixes
  playing and printing.

"The variant of play does not matter, as long as you are not printing."
Play means every way to do an activity that is not printing: on-screen
games, games played aloud with the app's prompts, and rules for a real
board, deck or pen and paper.

The user approved this shape (a text sketch with the proposals below) and
asked to write the design and build it.

## Goals

- **Home** (`/`): two big buttons, **Play** and **Print**, and the corner
  menu (language, install, about). Nothing else.
- **Play** (`/play`): every activity that has at least one way to play
  that is not printing. It keeps today's search, filters (kind, players),
  favourites, hidden activities and "Suggest". At the bottom the on-screen
  tools: Dice, Timer, Paint.
- **Print** (`/print`): the print catalog (examples grouped by activity,
  tap an example to open its print page with that recipe, "Add to
  workbook", "Print the catalog"), with the **workbook as a big card at
  the top** and **Paper** (blank, lined, squared) at the bottom.
- **Picking an activity on the Play side**: the print mode is never shown.
  - Only one way to play left: the activity opens straight into it.
  - Several ways to play left (Chess on screen / on a real board /
    Lichess; Seek & Find seek / count; Battleships one device / two
    devices; Active Games' four games; Clock's two games): the chooser
    stays, with those choices only. They are different games.
  - Activity has a print page: a small **"Also printable ›"** link on the
    activity page goes to its print page.
- **Print page** (`/activity/<id>/print[/<token>]`): a small **"Also
  playable ›"** link when the activity has ways to play.
- **One-tap switch** between the sides in the header of Play and Print
  (for example a small "Play | Print" toggle), so a wrong first tap costs
  one tap.
- **Back goes to the side**, not to Home:
  - activity play pages and Dice, Timer, Paint → `/play`;
  - print pages, the workbook pages and Paper → `/print`;
  - `/play` and `/print` → Home.

## Non-goals

- New activities, new print sheets, new game modes.
- Remembering the last side and skipping Home (Home is one tap; keep it
  simple). The builder may suggest it later.
- Changing how a game or a print page works inside.
- Accounts, onboarding, age filters.

## Anti-goals

- A dead end: any page with no obvious way back or across.
- Old links that break: bookmarks and shared links to
  `/activity/<id>/<mode>`, `/activity/<id>/print/<token>`, `/workbook/…`,
  `/catalog` must keep working (`/catalog` goes to `/print`).
- Play getting slower than today: Home → Play → activity → playing is two
  taps to the game for single-mode activities, as today (Home cards →
  activity → mode).
- A print option that appears on the Play side, or a play option that
  takes space on the Print side (beyond the small cross links).
- A Home page that looks empty or unfinished: two big buttons must look
  intentional (large, friendly, with a glyph and a one-line description
  each, in the app's style).

## Approaches

1. **Chosen:** two hub pages plus a small Home. Activity URLs stay as
   they are. A mode with id `print` is a print mode; every other mode is a
   way to play. The activity's mode chooser hides print modes; the Print
   hub reaches print pages directly by their URLs.
2. A global "current side" state (Play or Print) that filters the chooser.
   The same URL would show different things depending on a hidden state;
   deep links and the back button get confusing.
3. Separate URL trees (`/play/<id>`, `/print/<id>`). Clean, but every
   existing link and test changes, for no gain over approach 1.

## Details

### Which side an activity is on

- A mode is a **print mode** when its id is `print` (today: Battleships,
  Memory, Sudoku, Maze, Word Search, Guide Robot, Categories, Word
  Builder, Math, Dot-to-Dot, Letter Tracing, Seek & Find). Every other
  mode is a way to play (in-app, p2p, paper, board, deck, lichess,
  word-picker, seek, count, match, the Active Games games …). Activities
  with no mode chooser (I Spy, Freeze Dance, Twenty Questions …) are
  Play only.
- An activity is on the Play side when it has at least one way to play.
  All 33 activities are today.
- The Print side lists catalog entries (by activity). Tic-tac-toe and
  Gomoku grids exist only as workbook sheets: they stay in the Print hub
  with "Add to workbook" only (as the catalog does).

### Play hub

- Today's home activity section moves here unchanged in behaviour:
  search, kind and player filters, favourites, hidden, Suggest card,
  grouped cards. Its stored filter state keeps its keys.
- Tools: Dice, Timer, Paint (Paper moves to Print).
- The workbook hero and the catalog tile leave this page.

### Print hub

- Built from the catalog page (after the catalog fixes now in progress:
  no number chips, card tap opens the print page, small Add to workbook
  button per card, paper pages fit their frame).
- On top: the workbook card (books list entry, "Create a book").
- At the bottom: Paper, blank / lined / squared (the Paper tool's page).
- "Print the catalog" stays: the printed catalog for a child to browse.

### Activity page on the Play side

- The chooser shows only ways to play; with one left it opens the body
  (as the chooser already does for a single mode).
- "Also printable ›" sits in a quiet place (for example under the title
  or near the rules card), not as a mode tile.
- The "Suggest another" bar stays (Play only).

### Print page

- "Also playable ›" to `/activity/<id>` (the play side of that activity).
- No "Suggest another" bar on print pages.

### Header, back and the switch

- `Components.header` gets the side switch on the two hubs (and the
  builder decides if it also helps on activity and print pages; keep it
  quiet there).
- Back targets as in Goals. Workbook pages are on the Print side.

### Home

- Two large buttons (full width on a phone, side by side on a wide
  screen), each with a glyph, the word (Play / Print) and one line (for
  example "Games and things to do together" / "Worksheets and
  workbooks"). The app's wordmark and tagline stay. Corner menu stays.
- Keyboard and screen reader friendly (buttons are links with clear
  names).

### Routes and titles

- New `Page.Play`, `Page.Print` (or the builder's names), paths `/play`,
  `/print`. `/catalog` decodes to the Print page. Page titles in 5
  languages ("Play — Tandu", "Print — Tandu").
- Tool routes stay `/tool/<id>`; activity routes unchanged.

### Strings

All new labels in en, pl, es, fr, de: Play, Print, the two one-line
descriptions, "Also printable", "Also playable", the switch labels, hub
titles. Remove strings that nothing reads after the change (for example
the old home section labels, if unused).

## Tests

- Unit: mode classification (print vs play) for every registered
  activity; every activity is on at least one side; every activity with a
  print mode has a catalog entry (so "Also printable" never points to
  nothing) and vice versa.
- e2e:
  - Home shows exactly the two buttons; each goes to its hub.
  - Play hub: filters, favourites, Suggest still work (move the existing
    home tests here); tools Dice / Timer / Paint present, Paper absent.
  - Print hub: workbook card first, catalog examples, Paper at the
    bottom; an example opens its print page.
  - For every activity: on the Play side no `mode-print` tile ever
    appears; single-play-mode activities open straight into play;
    activities with a print page show "Also printable" and it works;
    print pages show "Also playable" when the activity can be played.
  - Back targets per page kind; the switch on both hubs.
  - Old links: `/catalog` → `/print`; `/activity/<id>/print/<token>`,
    `/activity/<id>/<mode>` and `/workbook` still work.
  - Phone width and desktop screenshots of Home, Play, Print, one
    activity, one print page, for a visual check.

## Left to the builder

- Glyphs, exact wording, card and button styles (within the app's design
  language), the switch's look.
- Where "Also printable / Also playable" sit on the page.
- File layout (for example `pages/PlayPage.scala`, `pages/PrintPage.scala`,
  a small `Sides` helper for classification).
- Whether the side switch also shows on activity and print pages.

## Builder's calls

Decided by the builder before the plan (each one is in the spirit of the
intent above; a user can overrule any of them cheaply).

- **Classification** lives in `tandu/Sides.scala`: `enum Side { Play,
  Print }`, `Sides.isPrintMode(id)` (id `print`), `Sides.printable`
  (activities that have a print page, read from the catalog's print-page
  links, so a print page and its catalog entry cannot drift apart),
  `Sides.sideOf(page)`, `Sides.hub(side)`, `Sides.backOf(page)`. builder's call.
- **The chooser** hides tiles with id `print` everywhere (the Print side
  reaches print pages by URL only). With exactly one way to play left, the
  path without a mode opens that way to play; `/activity/<id>/print` still
  opens the print page; a mode segment that the activity does not have
  falls back as before. builder's call.
- **Cross links** sit in one quiet row right under the page header, at the
  right ("Also printable ›" on the play side of a printable activity, "Also
  playable ›" on its print page). The page header owns them, so every
  activity gets the same place without a change to the activity files.
  builder's call.
- **The side switch** shows on the two hubs only. Activity, tool, print and
  workbook pages keep a quiet header (back + menu) and use the cross links.
  builder's call.
- **Back targets**: activity play pages, Dice, Timer, Paint and the
  unknown-activity / unknown-tool pages → `/play`; print pages, Paper and
  the workbook books list → `/print`; a book's editor → the books list (a
  book lives in the list, and the list then goes to `/print`); `/play` and
  `/print` → Home. `/activity/<id>/print` of an activity with no print page
  is on the Play side. builder's call.
- **Old link `/catalog`** opens the Print hub and the address bar is
  replaced with `/print`. History entries saved as the old catalog page
  open the Print hub too. builder's call.
- **Home**: the wordmark and tagline, then two large cards, Play (🎲,
  "Games and things to do together") and Print (🖨️, "Worksheets and
  workbooks"), full width and stacked on a phone, side by side from tablet
  width. Each card is a link (`<a href="/play">`) with the glyph, the word,
  the line and a chevron. builder's call.
- **Play hub** header: back to Home, title "Play", the switch. Then today's
  activity section and the tools Dice, Timer, Paint. builder's call.
- **Print hub**: back to Home, title "Print", the switch; the workbook card
  (today's workbook hero) first; then the catalog body (toolbar with "Print
  the catalog", the groups); at the bottom a Paper tile to `/tool/paper`.
  The workbook list's catalog tile now goes to `/print`. builder's call.
- **Header back button** gets an accessible name ("Back") and a test id.
  builder's call.
