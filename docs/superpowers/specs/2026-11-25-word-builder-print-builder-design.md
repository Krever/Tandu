# Word Builder print page: sheet builder with six page types

## Intent

The printed Word Builder sheet today is 12 random rows of two kinds (spell
a picture from mixed letters, or circle the picture of a word), chosen by
one of three level buttons. There is no form, no preview, and the words
exist only in Polish and English.

We redo it like the other printed activities (Seek & Find, Maze, Sudoku,
Word Search, Guide Robot, Math): presets fill a short form, a live preview
shows the page, the recipe is in the URL, and the workbook has one row with
settings. Like Math, the page becomes several kinds of puzzle page that
check themselves, not one drill with more settings.

The user picked the page types from a prototype
(claude.ai/artifact/JoXQfCFEKcBLMP6p2AAKCM): six types stay, "Label the
pictures" is dropped. The user also wanted to know if types should mix on
one page; the prototype showed both, and both are in (see Mixed pages).

Who uses it: a parent prints sheets for a child who is learning to read
and write (about 4 to 8 years old). The child works alone with a pencil.

## Today

- `WordBuilder.scala`: the in-app game (spell or read rounds) and the print
  mode (`renderPrint`, `printSheetBody`, `printableRow`, 3 level buttons,
  global `Random`, no seed).
- `WordBuilderBank.scala`: `Entry(word, emoji)`, 60 Polish and 62 English
  words. Spanish, French and German use the English words.
- Workbook: 3 sources `word-builder-easy|medium|hard`, one per level.
- Pictures are emoji drawn by our own picture fonts. The fonts hold only
  the emoji found in the Scala sources (`scripts/picture-fonts.mjs`).

## Goals

### Page types

One recipe chooses one or more types (chips, like Math). Counts are for a
full page; a mixed page uses smaller parts (see Mixed pages).

1. **Spell it.** A picture, its letters mixed up (plus extra letters that
   are not in the word at Medium and Long), and one box per letter.
   10 per page. The mixed order never spells the word.
2. **Missing letters.** A picture and its word in boxes; 1, 2 or 3 boxes
   are empty (by word length level, never all). The missing letters are
   printed small under the word, mixed up. 12 per page.
3. **Read and circle.** A word and 3 pictures; the child circles the
   picture of the word. The other 2 pictures are of other words. 11 per
   page.
4. **Match.** Words in a column on the left, their pictures mixed up on
   the right, a dot at each; the child draws lines. 7 per page.
5. **Secret word.** A row of pictures with a box under each; the first
   letters of the pictures spell a word; the child draws that word in a
   dashed box. Every letter of the secret word must start some other word
   of the bank. 5 per page.
6. **Picture crossword.** A small crossword. Clues are numbered pictures
   with → (across) or ↓ (down). About 8 words on a full page. Every word
   crosses another word, and no two words touch except where they cross.

All words on a page are different where the bank allows it.

### Mixed pages

A switch "Mix types on a page". Off (the default): one type per page, and
pages go through the chosen types in shuffled rounds (as in Math). On: each
page has three thirds. The thirds go to the chosen types in shuffled
rounds, so every chosen type comes up. A type that gets two thirds of one
page is one section with twice the part (my call: with two chosen types,
for example Spell it and Read and circle, one of them takes two thirds;
the page is never part empty). Each section has its own heading and
one-line instruction, and a dashed line separates sections. The parts:

| Type | Part (a third of the page) |
|---|---|
| Spell it | 4 |
| Missing letters | 4 |
| Read and circle | 4 |
| Match | 3 |
| Secret word | 2 |
| Picture crossword | always two thirds, 5 words |

With one type chosen, the switch does nothing (disabled, like the Math
switches).

### Form (short on purpose)

- Page types: six chips.
- Words: Short, Medium, Long. This sets the answer words of every type
  (my call; Secret word and the crossword are capped so the page fits):

  | | Short | Medium | Long |
  |---|---|---|---|
  | Spell it, Missing letters, Read and circle, Match | 3–4 letters | 4–6 | 5–9 |
  | Secret word (the hidden word) | 3–4 | 4–5 | 5–6 |
  | Picture crossword | 3–5 | 4–6 | 5–7 |
  | Extra letters in Spell it | 0 | 2 | 3 |
  | Empty boxes in Missing letters | 1 | 2 | 3 |

  The pictures that give the letters of a secret word, and the two wrong
  pictures in Read and circle, can be any words of the bank.
- Capitals: on or off.
- Mix types on a page: on or off.
- Answers: on or off.

### Presets (they set the whole recipe; answers off)

- Easy: Spell it, Read and circle, Match, Secret word; Short; capitals;
  not mixed.
- Medium: Spell it, Missing letters, Match, Secret word, Picture
  crossword; Medium; lowercase; mixed.
- Hard: Missing letters, Secret word, Picture crossword, Spell it; Long;
  lowercase; not mixed.

(Presets are my call; the user can tune them after seeing them.)

### Answers

As in Math: each puzzle page, solved, at small scale, 4 per answer page,
labelled with the page number. Solved means letters in the boxes, the right
picture circled, match lines drawn, the secret word written, the crossword
filled.

### Words

The bank grows to all five languages (pl, en, es, fr, de), about 100 words
each, from 3 to 9 letters, each with an emoji that a child names in one
clear way (a cat is a cat, not a kitten). The in-app game uses the same
bank and also gets the new words. Sheets use the words of the app language.
After the bank changes, the picture fonts are built again
(`node scripts/picture-fonts.mjs`, needs `uv`), so the new emoji draw with
our fonts.

### Workbook

One `word-builder` source with settings (as Math). Old rows
`word-builder-easy|medium|hard` keep their sheets (map to the presets).

## Non-goals

- No change to the in-app game, apart from the larger bank.
- No "Label the pictures" type.
- No handwriting lines or tracing (Letter Tracing does that).
- No custom word lists from the parent.

## Anti-goals

- A picture that a child can name in two ways (the answer looks wrong when
  it is right).
- A page that does not fit one A4 sheet, or a mixed page with a half-empty
  section.
- The same word twice on one page when other words are possible.
- A Spell it row whose mixed letters already spell the word.
- A secret word or crossword that cannot be solved from its pictures.

## Approaches

- **Layout.** (a) One type per page only, like Math: simplest. (b) Mixed
  pages only. (c) Both, with a switch, one type per page by default:
  chosen. Mixing gives a young child variety on one sheet; one type per
  page is calmer and holds more items. The cost is fixed part sizes per
  type.
- **Words.** (a) Keep the Polish and English banks; other languages print
  English words. (b) Grow the bank to all five languages: chosen (my
  call), because a sheet in the wrong language is not usable, and Secret
  word and the crossword need more words to choose from.
- **Code.** Follow the Math structure: a generator object (puzzles, each
  with a self-check proven by tests over many seeds), a sheet object
  (recipe, codec, pages, bodies, form) on `SheetBuilder`, the print mode
  through `SheetBuilder.printPage`, and a workbook row through
  `sheetSource` / `presetRows`. This is the one sensible way here; the
  other sheets all use it.

## Decided

- URL token: the chosen types in a fixed order, then the word length, then
  flags, for example `spell-read-match-secret.short.caps`, with `.mix` and
  `.ans` when on, and `.pN` for pages. Tolerant decode as in Math (empty
  token gives Easy; bad parts keep the first preset's value).
- Capitals use the upper case of the language (`toUpperCase` per locale).
  Bank words whose upper case changes length (German ß) are left out of
  the bank.
- German nouns keep a capital first letter when Capitals is off ("Hund",
  not "hund"), on the sheets and in the in-app game (my call: lowercase
  German nouns are spelled wrong). Spell it then has one capital tile;
  the extra letters are lowercase.
- The crossword grid always uses capitals (my call: the usual crossword
  style, and German first letters then match at crossings). Its clues are
  pictures, so the switch has nothing else to change there.
- Secret word boxes are compared by letter, not by case; the solved page
  writes the hidden word in the case of the recipe.
- Seeded pages: page k comes from the seed and k (`SheetBuilder.withAnswers`),
  so pages do not change when pages are added.

## Tests

- Unit, over many seeds, every type, every word length, both cases, every
  language: counts per page; no repeats when the bank allows; Spell it
  mixed order is not the word and holds exactly its letters plus the
  extra letters; Missing letters hides 1–3 letters, never all, and the
  hint holds exactly the hidden letters; Read and circle has the right
  picture once among 3 different pictures; Match is a permutation;
  Secret word first letters spell the word and no picture is of the
  secret word itself; crossword is connected, every placed word reads
  back from the grid, no unplanned letter runs, numbering in reading
  order.
- Bank: every language has enough words per length level for a full page
  of each type; words are unique; emoji are in the picture font manifest.
- Codec round trip and tolerant decode; presets; summary label.
- e2e: presets fill the form and URL; each type (and a mixed page) fits
  one A4 page and print equals preview; the URL recipe is read back;
  answers page fits; workbook row and old rows.

## Constraints

- Scala 3 / Scala.js / Laminar, `-Werror`. Comments in ASD-STE100.
- Every page fits one A4 page (≤ 275 mm high in the e2e print check).
- Five languages for all new strings.

## Left to the builder

- Exact sizes and fonts (the prototype is the guide).
- The crossword placement method and its retry bound.
- How a mixed page picks its sections from the chosen types (rounds, so
  every chosen type comes up).
- The new bank words and emoji, within the rules above.
