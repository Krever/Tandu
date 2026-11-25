# Word Builder Print Builder Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the Word Builder level-button print with a sheet-builder page of six self-checking page types (Spell it, Missing letters, Read and circle, Match, Secret word, Picture crossword), one type per page or mixed, a five-control form, three presets, answer pages and one workbook row kind with settings.

**Architecture:** A larger five-language `WordBuilderBank` feeds six generators in `WordPuzzles` (each self-checking, proven by tests over many seeds). `WordSheet` holds the recipe, codec, page layout (one type per page, or thirds for mixed pages), print bodies, form and the builder spec. The in-app game keeps its code and gets the new words.

**Tech Stack:** Scala 3.8 / Scala.js, Laminar 17, scalatest on Node (`sbt test`), Playwright (`npx playwright test`).

**Spec:** `docs/superpowers/specs/2026-11-25-word-builder-print-builder-design.md`

**Prototype (layout and sizes guide):** `/private/tmp/claude-501/-Users-krever-Projects-priv-tandu/b9301b88-c11f-4436-bfdd-ae84ada5c38a/scratchpad/wb-proto.src.html` (https://claude.ai/artifact/JoXQfCFEKcBLMP6p2AAKCM).

## Global Constraints

- Branch `word-builder-print-builder`; one commit per task (prefix `word-builder:`), ending with `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- `-Werror` (unused params and discarded assertions are errors; use `val _ = assert(...)`); comments in ASD-STE100; strings in all 5 languages (en, pl, es, fr, de).
- `sbt -batch fastLinkJS` before every Playwright run; print e2e specs use `guardConsole(test, expect)`, `startPrinting`, `printA4` from `e2e/helpers.ts`; a printed page is ≤ 275 mm high.
- Objects that read the router at start use `lazy val`.
- Other sheets do not change behaviour. The in-app game changes only by the larger bank.
- Word lengths (letters):

  | | Short | Medium | Long |
  |---|---|---|---|
  | Spell, Missing, Read, Match answers | 3–4 | 4–6 | 5–9 |
  | Secret word (hidden word) | 3–4 | 4–5 | 5–6 |
  | Crossword words | 3–5 | 4–6 | 5–7 |
  | Extra letters in Spell it | 0 | 2 | 3 |
  | Empty boxes in Missing letters | 1 | 2 | 3 |

- Items: full page Spell 10, Missing 12, Read 11, Match 7, Secret 5, Crossword 8 words (at least 6). Mixed part (one third) Spell 4, Missing 4, Read 4, Match 3, Secret 2; two thirds doubles it; the crossword part is always two thirds, 5 words (at least 4).
- Presets (answers off): Easy = Spell, Read, Match, Secret; Short; capitals; not mixed. Medium = Spell, Missing, Match, Secret, Crossword; Medium; lowercase; mixed. Hard = Spell, Missing, Secret, Crossword; Long; lowercase; not mixed.
- Casing: the bank holds the written form (German nouns with a capital first letter, other words lower case). Capitals on → `toUpperCase`; off → the bank form. The crossword grid is always upper case.

## Calls made in this plan (not in the spec)

- `WordPicker`: one per page; it hands out words not yet used on the page first, then repeats. All generators of one page share it, so mixed pages do not repeat words either.
- Spell it: extra letters come from `HangmanBank.lettersFor(lang)`, minus the word's letters compared case-insensitively, in the case of the recipe (lower case when capitals are off). The mixed order is not the word (reverse when a shuffle gives the word; a word of one repeated letter is not in the bank).
- Missing letters: hidden positions are random, at most `length − 1`; the hint is the hidden letters, shuffled.
- Read and circle: the 2 wrong pictures come from any bank words with a different emoji.
- Secret word: candidates are bank words in the secret range whose every letter (case-insensitive) is the first letter of another bank word; each letter gets a picture of such a word (not the secret word, not repeating on the line where possible). If no candidate exists, the generator takes the shortest words of the bank that qualify at any length (never fails).
- Crossword: greedy placement on an unbounded grid. Start with a random word across; for each next word, collect every placement that crosses at least one placed letter with the same letter (upper case), keeps one empty cell before and after the word, and touches no other letter side by side; pick one at random. Stop at the target count; try up to 40 starts and keep the best. Numbers go in reading order of start cells; a start cell with an across and a down word has one number.
- Mixed layout: a stream of types in shuffled rounds (as Math). A page has 3 thirds. Take the next type: the crossword needs 2 thirds, so when only one third is left it waits and starts the next page, and the next other type fills the third. A type already on the page grows (one part of two thirds, double items). With a single chosen type the mix flag is off (clamped).
- Answers: the solved page at scale 0.45, 4 per answer page (as Math), labelled with the page number.
- Source id in the workbook: `word-builder`; old rows `word-builder-easy|medium|hard` map through `presetRows("word-builder", WordSheet.sheetSpec)`.

## Review Focus

1. German nouns in Spell it with capitals off ("Hund"): extra letters never repeat a word letter in another case (no extra "h"). (Task 2 unit, `Lang.De`.)
2. Short words in Polish (few 3–4 letter words): Secret word and the crossword still give a full page, never fail, never hang. (Task 2 unit, every language × length, count and time < 50 ms.)
3. Mixed with two types, or crossword plus one type, or a hand-edited `.mix` with one type → every page exactly 3 thirds, crossword always 2 thirds, mix off for one type. (Task 3 unit.)
4. Two bank words with the same emoji (Read and circle shows the right picture twice; Match is ambiguous) → emoji unique per language. (Task 1 unit.)
5. Capitals with Polish and German letters (ą → Ą, ä → Ä) and no ß in the bank → upper case keeps the length. (Task 1 unit.)

---

### Task 1: Five-language word bank

**Files:** Modify `src/main/scala/tandu/activities/WordBuilderBank.scala`; Create `src/test/scala/tandu/activities/WordBuilderBankSpec.scala`; Modify `fonts/` (rebuilt).

**Interfaces:**
- Produces: `WordBuilderBank.Entry(word: String, emoji: String)` (unchanged), `def entriesFor(lang: Lang): Vector[Entry]` for all 5 languages (no English fallback), `entriesInRange` unchanged.

- [ ] **Step 1: Write the failing test** `WordBuilderBankSpec`:
  - `"every language has ≥ 90 words and ≥ 14 words in each answer range"` — for each `Lang`, `entriesFor(lang).size >= 90`, and for `(3,4)`, `(4,6)`, `(5,9)`: count ≥ 14; crossword ranges `(3,5)`, `(4,6)`, `(5,7)`: count ≥ 20.
  - `"words and emoji are unique per language"`.
  - `"words are letters only; upper case keeps the length"` — `w.forall(_.isLetter)`, `w.toUpperCase.length == w.length`.
  - `"German nouns start with a capital, other languages are lower case"` — `de`: `w.head.isUpper && w.tail == w.tail.toLowerCase`; others: `w == w.toLowerCase`.
  - `"every emoji is in the picture font manifest"` — read `fonts/pictures.txt` (Node `fs` via `scala.scalajs.js.Dynamic.global.require("fs")`), each emoji (without U+FE0F) is listed.
- [ ] **Step 2: Run** `sbt -batch "testOnly tandu.activities.WordBuilderBankSpec"` — Expected: FAIL (es/fr/de fall back to English, sizes < 90).
- [ ] **Step 3: Write the banks.** About 100 entries per language, 3–9 letters, pictures a child names one way; keep the existing pl/en entries that satisfy the rules. Then `npm run fonts` to rebuild the picture fonts.
- [ ] **Step 4: Run** the spec, then `sbt -batch test` — Expected: PASS.
- [ ] **Step 5: Commit** `word-builder: word bank in five languages`.

### Task 2: Puzzle generators

**Files:** Create `src/main/scala/tandu/activities/WordPuzzles.scala`; Test `src/test/scala/tandu/activities/WordPuzzlesSpec.scala`.

**Interfaces:**
- Consumes: `WordBuilderBank`, `HangmanBank.lettersFor`.
- Produces (in `WordPuzzles`):
  - `enum WordLength(val answer: (Int, Int), val secret: (Int, Int), val cross: (Int, Int), val extra: Int, val blanks: Int)`: `Short`, `Medium`, `Long` with the table values.
  - `def cased(word: String, caps: Boolean): String`.
  - `final class WordPicker(lang: Lang, rng: Random)` with `def take(n: Int, len: (Int, Int)): Vector[Entry]` (unused first) and `def any(n: Int, avoid: Set[String]): Vector[Entry]`.
  - `final case class Spell(entry: Entry, word: String, letters: Vector[Char])`
  - `final case class Missing(entry: Entry, word: String, hidden: Set[Int], hint: Vector[Char])`
  - `final case class Read(word: String, pictures: Vector[String], answer: Int)`
  - `final case class MatchUp(words: Vector[String], pictures: Vector[String], pictureOf: Vector[Int])` (`pictures(pictureOf(i))` is the picture of `words(i)`)
  - `final case class Secret(word: String, clues: Vector[Entry])`
  - `final case class Placed(entry: Entry, word: String, x: Int, y: Int, across: Boolean, number: Int)` and `final case class Crossword(width: Int, height: Int, words: Vector[Placed])` with `def cells: Map[(Int, Int), Char]`.
  - `def spells(n: Int, len: WordLength, caps: Boolean, p: WordPicker, rng: Random): Vector[Spell]`, and likewise `missings`, `reads`, `matchUp(n, …): MatchUp`, `secrets(n, len, caps, p, rng)`, `crossword(n: Int, len, p, rng): Crossword`.

- [ ] **Step 1: Write the failing tests** (every `Lang` × `WordLength` × caps, seeds 1..30 unless named):
  - spells: size n; `letters` sorted equals word letters plus `extra` letters; extras not in the word case-insensitively (Review Focus 1); `letters.mkString != word`; word length in `answer` range.
  - missings: `1 <= hidden.size <= min(blanks, length − 1)`; `hint.sorted == hidden.map(word(_)).sorted`.
  - reads: 3 different pictures, `pictures(answer)` is the entry's emoji, only once.
  - matchUp: `pictureOf` is a permutation; pictures distinct.
  - secrets: `clues.map(_.word.head.toLower).mkString == word.toLowerCase`; no clue is the secret word; secret length in `secret` range when a candidate exists.
  - crossword: ≥ 6 words for n = 8 and ≥ 4 for n = 5; every word reads back from `cells` at its place; every word shares a cell with another word; every maximal run of letters in a row or column is a placed word (no unplanned runs); numbers 1.. in reading order of start cells; words in `cross` range.
  - one page: a shared `WordPicker` over `spells(10)` + `reads(11)` gives no repeated word when the range has enough words.
  - time: each generator for a full page < 50 ms (Review Focus 2).
- [ ] **Step 2: Run** `sbt -batch "testOnly tandu.activities.WordPuzzlesSpec"` — Expected: FAIL (does not compile).
- [ ] **Step 3: Implement** the generators as in "Calls".
- [ ] **Step 4: Run** the spec — Expected: PASS.
- [ ] **Step 5: Commit** `word-builder: puzzle generators`.

### Task 3: Recipe, codec and page layout

**Files:** Create `src/main/scala/tandu/activities/WordSheet.scala` (model part); Test `src/test/scala/tandu/activities/WordSheetSpec.scala`.

**Interfaces:**
- Consumes: Task 2.
- Produces (in `WordSheet`):
  - `enum PageType: case Spell, Missing, Read, Match, Secret, Cross` (form and URL order; tokens `spell missing read match secret cross`).
  - `final case class SheetConfig(types: Set[PageType], length: WordLength, caps: Boolean, mix: Boolean, answers: Boolean)` with `clamped` (at least one type; `mix` only with ≥ 2 types) and `withType`.
  - `val sheetPresets` (easy, medium, hard), `def encodeConfig(c): String` (`spell-read-match-secret.short.caps`, `.mix`, `.ans`), `def decodeConfig(t): SheetConfig` (empty → Easy; tolerant, clamped), `def presetToken(id)`, `def tokenSummary(token): Strings => String` (preset name, else e.g. "Medium words · Spell it, Match").
  - `enum Part: SpellP(Vector[Spell]), MissingP(…), ReadP(…), MatchP(MatchUp), SecretP(…), CrossP(Crossword)` with `pageType`; `final case class WordPage(parts: Vector[Part])`.
  - `def layout(c: SheetConfig, n: Int, rng: Random): Vector[Vector[(PageType, Int)]]` — per page, (type, thirds) with thirds summing to 3; one type per page gives `Vector((t, 3))`.
  - `def sheetPages(c, n, seed, lang): IndexedSeq[SheetBuilder.SheetPage[WordPage]]` via `SheetBuilder.withAnswers(n, 1, 4, c.answers, seed)`.
- [ ] **Step 1: Write the failing tests:** preset values and tokens (`spell-read-match-secret.short.caps`, `spell-missing-match-secret-cross.medium.mix`, `spell-missing-secret-cross.long`); round trip; tolerant decode (`""` → Easy, `bogus.long` → Easy types at Long, `read.mix` → mix off); layout: thirds sum to 3, `Cross` always 2, every chosen type appears in the first `types.size` pages, two types → one grows (Review Focus 3); full page counts from Global Constraints; parts counts on a mixed page (third and two thirds); adding pages keeps earlier pages; answers labelled `1..n`, 4 per page.
- [ ] **Step 2: Run** `sbt -batch "testOnly tandu.activities.WordSheetSpec"` — Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run** — Expected: PASS.
- [ ] **Step 5: Commit** `word-builder: sheet recipe, codec and page layout`.

### Task 4: Print page on the sheet builder

**Files:** Modify `WordSheet.scala` (bodies, form, `lazy val sheetSpec`, prefix `wb`, `newLabel` "New words"), `WordBuilder.scala` (print mode → `SheetBuilder.printPage(WordSheet.sheetSpec, id, div())`; remove `renderPrint`, `printSheetBody`, `printableRow`, `WorksheetRows`), `Strings.scala` (`WordBuilder.form: WordForm`, `WordPageText(name, how)`; `printHint` rewritten; 5 languages), `styles.css` (`.wbs-*` rules from the prototype, emoji classes in the picture-font list; remove `.wb-print-*`); Create `e2e/word-builder.spec.ts`.

**Interfaces:**
- Consumes: Task 3.
- Produces: test ids `wb-type-<token>`, `wb-length-short|medium|long`, `wb-caps`, `wb-mix` (disabled with one type), `wb-answers`; classes `.wbs-sheet--<type>`, `.wbs-part`, items `.wbs-spell`, `.wbs-missing`, `.wbs-read`, `.wbs-match-word`, `.wbs-secret`, `.wbs-cross-word` (clue).
- [ ] **Step 1: Write the failing e2e** `e2e/word-builder.spec.ts`: presets fill form and URL; `wb-mix` disabled with one type; for each type (full page) and two mixed tokens (`spell-read.short.mix`, `spell-cross.medium.mix`): item counts, print equals preview, ≤ 275 mm, screenshot `/tmp/wb-<token>.png`; URL recipe read back; answer page fits (4 answers); solved Spell boxes hold one letter each; in-app game still shows a round.
- [ ] **Step 2: Run** `sbt -batch fastLinkJS && npx playwright test e2e/word-builder.spec.ts` — Expected: FAIL.
- [ ] **Step 3: Implement** bodies (prototype layout; Secret dashed box "draw it"; crossword grid upper case, numbers, clue list with → / ↓), solved rendering (letters in boxes, circle on the right picture, match lines as SVG, secret word in the dashed box, filled grid), form, strings, CSS.
- [ ] **Step 4: Run** the e2e and `sbt -batch test` — Expected: PASS. Look at the screenshots.
- [ ] **Step 5: Commit** `word-builder: print page on the sheet builder with six page types`.

### Task 5: Workbook row with settings

**Files:** Modify `src/main/scala/tandu/workbook/Workbook.scala` (`sheetSource("word-builder", …)`, `wordBuilderRow(presetId)` in book presets, `presetRows("word-builder", WordSheet.sheetSpec)` in `legacyRows`), `e2e/workbook.spec.ts`.

- [ ] **Step 1: Write the failing e2e:** a Word Builder row has its own form; settings save and print; old rows `word-builder-easy|medium|hard` keep their sheets.
- [ ] **Step 2: Run** — Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run** `npx playwright test e2e/workbook.spec.ts e2e/word-builder.spec.ts` and `sbt -batch test` — Expected: PASS.
- [ ] **Step 5: Commit** `word-builder: workbook row with settings; old rows migrate`.
