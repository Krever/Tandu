# Letter Tracing Print Builder Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Letter Tracing print page on the shared sheet builder: a "What to trace" field (ranges, letters, words), pairs, picture words, guide level, size, 2 columns, random order, Andika font, one workbook row with settings.

**Architecture:** A new `LetterTracingSheet.scala` holds the recipe, codec, field parsing, row/page model and Laminar bodies, and supplies a `SheetBuilder.Spec`. `LetterTracing.scala` keeps the in-app canvas and uses `SheetBuilder.printPage` for print. A cut-down Andika Bold font is built by a script like the picture fonts and loaded at start.

**Tech Stack:** Scala 3.8 / Scala.js, Laminar 17, scalatest (`sbt -batch test`), Playwright (`sbt -batch fastLinkJS` first), fonttools via `uvx`.

**Spec:** `docs/superpowers/specs/2026-11-26-letter-tracing-print-builder-design.md`

## Global Constraints

- `-Werror`: no unused params or symbols; discard assertions as `val _ = assert(...)` except the last.
- Comments and docs in ASD-STE100 style (short, simple sentences).
- Test-id prefix `lt`; CSS classes `lts-*`; new strings in all 5 languages (pl, en, es, fr, de).
- Size rows per column: Big 8, Medium 11, Small 16.
- Presets: Easy `t~A-.trace.big`; Medium `t~a-.fade.small.cols2`; Hard `words.write.small`.
- Field: at most 200 characters; a word unit at most 12 characters.
- Picture word lengths: Big 3–4, Medium 3–5, Small 3–6.
- Every printed page ≤ 275 mm high (e2e `printA4`).
- Font: Andika Bold, U+0020–007E and U+00A0–017F, `fonts/tracing.woff2`, family "Tandu Tracing".
- Legacy tokens: upper → `t~A-.fade.small`, lower → `t~a-.fade.small`, numbers → `t~0-9.fade.small`, random → `t~A-,a-,0-9.fade.small.random`.
- Commit attribution line: `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

## Review Focus

1. Polish `A-` must include Ź and Ż (open ranges run to the end of `HangmanBank.lettersFor`, not to Z) — Task 2 test.
2. Items with `.`, `%`, spaces or `/` must survive the real URL (router path segment) — Task 4 e2e.
3. A long word (12 letters) on Big rows with 2 columns must not overflow its row (shrink rule) — Task 3 unit + Task 4 e2e.
4. Empty field with picture words off must give empty ruled rows, not a crash or a blank page — Task 3 unit + Task 4 e2e.
5. A language change with field `A-` gives that language's alphabet (pages depend on lang) — Task 3 unit.

---

### Task 1: Tracing font

**Files:**
- Create: `scripts/tracing-font.mjs`, `fonts/tracing.woff2`, `fonts/tracing.txt` (hash manifest), `fonts/Andika-OFL.txt`
- Modify: `package.json` (scripts `fonts:tracing`, `fonts:tracing:check`; `prebuild` runs both checks), `styles.css` (`@font-face "Tandu Tracing"` after the picture fonts), `src/main/scala/tandu/ui/Printable.scala` (wait for `document.fonts.ready`), `src/main/scala/tandu/Main.scala` (preload)
- Create: `src/main/scala/tandu/ui/TracingFont.scala`

**Interfaces:**
- Produces: CSS family `"Tandu Tracing"`; `TracingFont.Family: String = "Tandu Tracing"`; `TracingFont.preload(): Unit`; `TracingFont.ready: js.Promise[Any]` (settles when the font is loaded or failed).

- [ ] **Step 1:** Run `node scripts/tracing-font.mjs --check` before the script exists. Expected: FAIL (module not found).
- [ ] **Step 2:** Write `scripts/tracing-font.mjs` in the style of `picture-fonts.mjs`: download `https://github.com/google/fonts/raw/main/ofl/andika/Andika-Bold.ttf` and `.../ofl/andika/OFL.txt` to `node_modules/.cache/tracing-font`, `uvx --from fonttools[woff] pyftsubset --unicodes=U+0020-007E,U+00A0-017F --flavor=woff2 --layout-features=*`, write `fonts/tracing.woff2`, copy the licence to `fonts/Andika-OFL.txt`, write `fonts/tracing.txt` with `# tracing.woff2 sha256 <hash>` and the unicode ranges. `--check` compares the manifest with the file hash. If the URL fails, use the SIL release of Andika and record a ruling.
- [ ] **Step 3:** Run `node scripts/tracing-font.mjs` then `--check`. Expected: "Tracing font is up to date"; woff2 under 60 KB.
- [ ] **Step 4:** `@font-face { font-family: "Tandu Tracing"; src: url("./fonts/tracing.woff2") format("woff2"); font-weight: 700; font-display: block; }`. `TracingFont.preload()` calls `document.fonts.load('700 16px "Tandu Tracing"', "Aa")` once (keeps the promise in `ready`; a missing `document.fonts` gives a resolved promise); `Main` calls it next to `Pictures.preload()`. `Printable.print` waits for `document.fonts.ready` together with the image decodes, with the same timeout.
- [ ] **Step 5:** `sbt -batch test` (Expected: all pass) and `npm run build` is not needed; commit `letter-tracing: Andika tracing font, loaded at start; print waits for fonts`.

### Task 2: Recipe, field parsing and codec

**Files:**
- Create: `src/main/scala/tandu/activities/LetterTracingSheet.scala`
- Test: `src/test/scala/tandu/activities/LetterTracingSheetSpec.scala`

**Interfaces:**
- Produces (in `object LetterTracingSheet`):
  - `enum Guide { case Trace, Fade, Write }`
  - `enum Size(val rows: Int) { case Big extends Size(8); case Medium extends Size(11); case Small extends Size(16) }`
  - `final case class SheetConfig(items: String, pairs: Boolean, words: Boolean, guide: Guide, size: Size, cols2: Boolean, random: Boolean)`
  - `val MaxItems = 200`, `val MaxWord = 12`
  - `def units(items: String, pairs: Boolean, lang: Lang): Vector[String]`
  - `def sequences(lang: Lang): List[Vector[Char]]` — capitals (`HangmanBank.lettersFor(lang).filter(_.isUpper)`), small letters (`lettersFor(lang).map(_.toLower).distinct`), digits `'0' to '9'`
  - `val sheetPresets: List[SheetBuilder.Preset[SheetConfig]]` (ids easy/medium/hard, names from `_.letterTracing.form.easy|medium|hard` — added in Task 4; until then use `_.letterTracing.name`)
  - `def encodeConfig(c: SheetConfig): String`, `def decodeConfig(token: String): SheetConfig`
  - `val legacyTokens: Map[String, String]` (old source id → token)

- [ ] **Step 1: Write the failing tests**

```scala
test("ranges follow the language alphabet; open and backwards ranges") {
  val _ = assert(units("a-e", false, Lang.Pl) == "aąbcćde".map(_.toString).toVector)
  val _ = assert(units("A-", false, Lang.Pl).takeRight(2) == Vector("Ź", "Ż"))
  val _ = assert(units("A-", false, Lang.Pl).size == 32)
  val _ = assert(units("-c", false, Lang.En) == Vector("a", "b", "c"))
  val _ = assert(units("e-a", false, Lang.En) == Vector("e", "d", "c", "b", "a"))
  val _ = assert(units("0-9", false, Lang.De) == ('0' to '9').map(_.toString).toVector)
  assert(units("a-Z, x-ż", false, Lang.En).isEmpty)
}
test("single characters, words, spaces and empty items") {
  val _ = assert(units(" m , Ola,,mama ", false, Lang.En) == Vector("m", "Ola", "mama"))
  val _ = assert(units("Konstantynopolitańczyk", false, Lang.Pl) == Vector("Konstantynop"))
  val _ = assert(units("Anna-Maria", false, Lang.En) == Vector("Anna-Maria"))
  assert(units("", false, Lang.En).isEmpty)
}
test("pairs: letters with the other case become pairs; digits, ß and words stay") {
  val _ = assert(units("A-C", true, Lang.En) == Vector("Aa", "Bb", "Cc"))
  val _ = assert(units("a, 7, ß, Ola", true, Lang.De) == Vector("Aa", "7", "ß", "Ola"))
}
test("presets and their tokens") {
  val _ = assert(encodeConfig(preset("easy")) == "t~A-.trace.big")
  val _ = assert(encodeConfig(preset("medium")) == "t~a-.fade.small.cols2")
  assert(encodeConfig(preset("hard")) == "words.write.small")
}
test("codec: round trips with dots, percent, spaces, commas and Polish letters") {
  for items <- List("A-, m-p, Ola", "a.b", "100%", "Zoë / Łukasz", "ą-ż", "") do
    val c = preset("easy").copy(items = items, pairs = true, words = true, cols2 = true, random = true)
    val _ = assert(decodeConfig(encodeConfig(c)) == c, items)
  val _ = assert(encodeConfig(preset("easy").copy(items = "a.b, Zoë")) == "t~a%2Eb,%20Zoë.trace.big")
  assert(encodeConfig(preset("easy").copy(items = "ą-ż")) == "t~ą-ż.trace.big")
}
test("codec: bad tokens give a valid recipe; field cut to 200") {
  val easy = preset("easy")
  val _ = assert(decodeConfig("") == easy)
  val _ = assert(decodeConfig("bogus.write") == easy.copy(items = "", guide = Guide.Write))
  val _ = assert(decodeConfig("t~%ZZ.big").items == "%ZZ") // a bad escape keeps the raw text
  assert(decodeConfig("t~" + "a" * 300).items.length == MaxItems)
}
test("legacy tokens") {
  assert(legacyTokens == Map(
    "letter-tracing-upper" -> "t~A-.fade.small", "letter-tracing-lower" -> "t~a-.fade.small",
    "letter-tracing-numbers" -> "t~0-9.fade.small", "letter-tracing-random" -> "t~A-,a-,0-9.fade.small.random"))
}
```

(`preset(id)` = `sheetPresets.find(_.presetId == id).get.config`.)

- [ ] **Step 2:** `sbt -batch "testOnly tandu.activities.LetterTracingSheetSpec"`. Expected: FAIL (does not compile: `LetterTracingSheet` not found).
- [ ] **Step 3:** Implement. Parsing: split on `,`, trim, drop empty; an item matches a range when it is `X-Y`, `X-` or `-Y` with X, Y single characters (length 3 / 2 / 2 with `-`); both ends must be in one of `sequences(lang)`; take the slice (reverse when Y comes before X); a non-range single character is one unit; longer items are words (`take(MaxWord)`); bad ranges are dropped. Pairs: a single-character unit `c` with `c.toUpper != c.toLower` and `c.toUpper.toString.length == 1` becomes `s"${c.toUpper}${c.toLower}"`. Codec: escape `%` `.` `/` `?` `#` space (and any char `encodeURIComponent` would escape that is not a letter, digit, `-` or `,`) as `%XX` UTF-8; decode with `js.URIComponent.decode` inside a try (failure → the raw text). Flags `cols2`, `pairs`, `words`, `random`; guide and size by `SheetBuilder.named`; text cut to `MaxItems` on decode. Empty token → first preset; otherwise start from the first preset with `items = ""` and all flags off.
- [ ] **Step 4:** Run the spec. Expected: PASS.
- [ ] **Step 5:** Commit `letter-tracing: sheet recipe, field parsing and codec`.

### Task 3: Rows and pages

**Files:**
- Modify: `src/main/scala/tandu/activities/LetterTracingSheet.scala`
- Test: `src/test/scala/tandu/activities/LetterTracingSheetSpec.scala`

**Interfaces:**
- Consumes: Task 2 types; `WordBuilderBank.entriesInRange(lang, lo, hi)`; `SheetBuilder.rounds`, `SheetBuilder.lazyPages`.
- Produces:
  - `enum Slot { case Model, Grey, Faint, Empty }`
  - `final case class TraceRow(unit: Option[String], picture: Option[String], slots: Vector[Slot], scale: Double)` — `unit = None` is an empty ruled row; `scale` ≤ 1 is the shrink of lines and glyphs.
  - `final case class TracePage(columns: Vector[Vector[TraceRow]])` (1 or 2 columns, `size.rows` rows each)
  - `def slotsFor(guide: Guide, n: Int): Vector[Slot]` (n ≥ 2 slots in total, model first)
  - `def fit(unit: String, c: SheetConfig, picture: Boolean): (Int, Double)` — slots that fit and the scale
  - `def wordRange(size: Size): (Int, Int)` — Big (3,4), Medium (3,5), Small (3,6)
  - `def sheetPages(c: SheetConfig, n: Int, seed: Long, lang: Lang): IndexedSeq[TracePage]`

- [ ] **Step 1: Write the failing tests**

```scala
test("slot patterns per guide") {
  import Slot.*
  val _ = assert(slotsFor(Guide.Trace, 7) == Vector(Model) ++ Vector.fill(6)(Grey))
  val _ = assert(slotsFor(Guide.Fade, 7) == Vector(Model, Grey, Grey, Grey, Grey, Faint, Faint))
  val _ = assert(slotsFor(Guide.Write, 7) == Vector(Model, Grey) ++ Vector.fill(5)(Empty))
  val _ = assert(slotsFor(Guide.Fade, 3) == Vector(Model, Grey, Faint))
  val _ = assert(slotsFor(Guide.Fade, 2) == Vector(Model, Grey))
  assert(slotsFor(Guide.Write, 2) == Vector(Model, Grey))
}
test("rows per page by size and columns; pages are full") {
  for size <- Size.values; cols2 <- List(false, true) do
    val c = preset("easy").copy(size = size, cols2 = cols2)
    val page = sheetPages(c, 1, 1, Lang.En).head
    val _ = assert(page.columns.size == (if cols2 then 2 else 1), s"$size $cols2")
    assert(page.columns.forall(_.size == size.rows), s"$size $cols2")
}
test("units walk across pages and wrap; page 1 starts at the first unit") {
  val c = preset("easy").copy(items = "m-p", size = Size.Big)
  val rows = sheetPages(c, 2, 1, Lang.En).flatMap(_.columns.flatten).map(_.unit.get)
  assert(rows == Vector("M", "N", "O", "P").pipe(u => Iterator.continually(u).flatten.take(16).toVector))
}
test("medium preset: the whole Polish small alphabet on one page, in order") {
  val rows = sheetPages(preset("medium"), 1, 1, Lang.Pl).head.columns.flatten.map(_.unit.get)
  assert(rows == units("a-", false, Lang.Pl))
}
test("random deals every unit once before repeats") {
  for seed <- 1L to 20L do
    val c = preset("easy").copy(items = "a-", random = true, size = Size.Small)
    val rows = sheetPages(c, 2, seed, Lang.En).flatMap(_.columns.flatten).map(_.unit.get)
    assert(rows.take(26).sorted == units("a-", false, Lang.En).sorted, seed)
}
test("picture words: in the length range, with a picture, mixed with field units") {
  for size <- Size.values; seed <- 1L to 10L do
    val c = preset("hard").copy(size = size)
    val rows = sheetPages(c, 1, seed, Lang.De).head.columns.flatten
    val (lo, hi) = wordRange(size)
    assert(rows.forall(r => r.picture.nonEmpty && r.unit.exists(u => u.length >= lo && u.length <= hi)), s"$size $seed")
  val mixed = sheetPages(preset("easy").copy(words = true), 1, 3, Lang.En).head.columns.flatten
  val _ = assert(mixed.exists(_.picture.nonEmpty) && mixed.exists(_.picture.isEmpty))
}
test("empty field without picture words gives empty ruled rows") {
  val page = sheetPages(preset("easy").copy(items = ""), 1, 1, Lang.En).head
  assert(page.columns.flatten.forall(r => r.unit.isEmpty && r.picture.isEmpty) && page.columns.flatten.size == Size.Big.rows)
}
test("every row holds at least two slots; long words shrink instead") {
  for size <- Size.values; cols2 <- List(false, true) do
    val c = preset("easy").copy(items = "Konstantynop, W, Ola", size = size, cols2 = cols2)
    for r <- sheetPages(c, 1, 1, Lang.Pl).head.columns.flatten do
      val _ = assert(r.slots.size >= 2 && r.slots.head == Slot.Model, s"$size $cols2 $r")
      assert(r.scale > 0 && r.scale <= 1, s"$size $cols2 $r")
}
test("pages depend on the language; adding pages keeps earlier pages") {
  val c = preset("easy")
  val _ = assert(sheetPages(c, 1, 1, Lang.Pl).head != sheetPages(c, 1, 1, Lang.En).head)
  val m = preset("hard").copy(items = "a-", random = true)
  assert(sheetPages(m, 3, 11, Lang.Fr).take(3) == sheetPages(m, 5, 11, Lang.Fr).take(3))
}
```

(Add `import scala.util.chaining.*` for `pipe`.)

- [ ] **Step 2:** Run the spec. Expected: FAIL (does not compile).
- [ ] **Step 3:** Implement.
  - `slotsFor`: Trace all grey; Write `Model, Grey, Empty…`; Fade with n−1 copies: `g = max(1, ceil((n−1)/2.0 + 0.5))`-style rule that gives 4 grey + 2 faint for n=7, `Model, Grey, Faint` for n=3, `Model, Grey` for n=2 — the tests pin these; for other n: grey ≈ the first half (at least 1), faint up to 2, rest empty.
  - Geometry constants (mm): page body height `PageH` (set so the page with its title is ≤ 275 mm, e.g. 250), row width 186 (1 column) or 90 (2 columns), row height `PageH / size.rows`, glyph cap height ≈ 0.55 × row height, slot gap ≈ 0.35 em, picture width ≈ 1 row height. Width estimate per character, conservative for Andika Bold: capitals and digits 0.72 em, small letters 0.60 em, other 0.5 em; a pair is the sum. `fit` returns `(slots, 1.0)` when ≥ 2 fit, else `(2, scale)` with the scale that makes 2 fit.
  - Pages: the field units (or `random`: a deck — shuffle the units, deal them, shuffle again when used up) and, when `words`, a picture word stream from `WordBuilderBank.entriesInRange(lang, lo, hi)` shuffled with unused words first. Both on: per page, `SheetBuilder.rounds(Vector(Field, Words), rowsOnPage, rng)` picks the stream for each row. Each stream keeps its place across pages, so build all pages in one pass over `max(n, SheetBuilder.MaxPages)` pages with one `Random(seed)` and return `take(n)` (cheap: at most 320 rows).
  - Columns: rows fill the left column top to bottom, then the right.
- [ ] **Step 4:** Run the spec. Expected: PASS.
- [ ] **Step 5:** Commit `letter-tracing: rows and pages`.

### Task 4: Print page, form, strings, CSS, in-app font

**Files:**
- Modify: `src/main/scala/tandu/activities/LetterTracingSheet.scala` (bodies, form, `sheetSpec`, `presetToken`, `tokenSummary`)
- Modify: `src/main/scala/tandu/activities/LetterTracing.scala` (print mode = `SheetBuilder.printPage(LetterTracingSheet.sheetSpec, id, div())`; delete `renderPrint`, `printSheetBody`, `printRow`, `printVariants`, row constants; the canvas draws with `700 …px "Tandu Tracing", system-ui, sans-serif` and redraws when `TracingFont.ready` settles)
- Modify: `src/main/scala/tandu/i18n/Strings.scala` (`LetterTracing`: remove `printHint`, add `form: TraceForm`; new `TraceForm(what, placeholder, pairs, pictureWords, guide, trace, fade, write, size, big, medium, small, cols2, random, easy, medium?, …)` — names the builder's — in 5 languages)
- Modify: `styles.css` (remove `.lt-print-*`; add `.lts-*`; glyph font `"Tandu Tracing"`)
- Create: `e2e/letter-tracing.spec.ts`

**Interfaces:**
- Consumes: Tasks 2–3; `SheetBuilder.{Spec, printPage, form, formRow, pills, flag, presetToken, presetName}`; `TracingFont.Family`.
- Produces: `LetterTracingSheet.sheetSpec: SheetBuilder.Spec[SheetConfig, TracePage]` (prefix `lt`, newLabel "New sheet"); `presetToken(presetId: String): String`; `tokenSummary(token: String): Strings => String` (preset name, else `"<items or picture words> · <size name>"`).
- Test ids: `lt-items` (text input), `lt-fill-upper`, `lt-fill-lower`, `lt-fill-digits`, `lt-pairs`, `lt-words`, `lt-guide-trace|fade|write`, `lt-size-big|medium|small`, `lt-cols2`, `lt-random`; shared `lt-preset-*`, `lt-preview`, `lt-page-*`, `lt-pages`, `lt-print`.

- [ ] **Step 1: Write the failing e2e tests** in `e2e/letter-tracing.spec.ts` (pattern of `e2e/word-builder.spec.ts`, `guardConsole`):
  - presets fill the form and URL (`/print/t~A-.trace.big` default; Medium → `t~a-.fade.small.cols2`; Hard → `words.write.small`);
  - URL read back: `/activity/letter-tracing/print/t~m-p,Ola.write.medium.pairs.random.p2` sets the field to `m-p,Ola`, the pills and switches, page label `1 / 2`;
  - typing `a.b / 100%` in `lt-items` and reloading the URL gives the same field text (Review Focus 2);
  - quick-fill: on Polish (`?lang=pl` or the app's language switch as other tests do) `lt-fill-upper` on an empty field gives `A-`, a second tap on `lt-fill-digits` gives `A-, 0-9`; the button label is `A–Ż`;
  - for each of `t~A-.trace.big`, `t~a-.fade.medium`, `t~a-.fade.small.cols2`, `t~Konstantynop.trace.big.cols2`, `words.write.small`, `words.fade.big.cols2`, `.trace.big` (empty field): preview row count = rows × columns, print equals preview (`.lts-row` text), printed page ≤ 275 mm, and the last row's bottom is within 25 mm of the page body's bottom (the page is filled), no `.lts-row` is wider than its column;
  - Medium preset on Polish: 32 rows, first `a`, last `ż`;
  - the font: `await page.evaluate(() => document.fonts.check('700 40px "Tandu Tracing"', "A"))` is true after the preview shows, and the computed `font-family` of a glyph contains `Tandu Tracing`;
  - the in-app mode still shows the canvas.
- [ ] **Step 2:** `sbt -batch fastLinkJS && npx playwright test e2e/letter-tracing.spec.ts`. Expected: FAIL (old print page; no `lt-*` test ids).
- [ ] **Step 3:** Implement. Each row is one SVG with a viewBox in mm-like units (lines at top, dashed middle, base; glyph `<text>` per slot with class `lts-glyph--model|grey|faint`, empty slots draw nothing; the picture as `span.lts-pic` or SVG text in the picture font; `scale` shrinks lines and glyphs around the row centre). Page: `div.lts-page` with `lts-page--cols2`, columns as CSS grid. Form: `formRow(what, div(input(typ := "text", maxLength := MaxItems, placeholder, controlled value, onInput updates items), quick-fill buttons))`, flags for pairs / picture words / 2 columns / random, pills for guide and size. Quick-fill label `s"${seq.head}–${seq.last}"` from `sequences(lang)` (reactive on the app language).
- [ ] **Step 4:** Run the e2e spec and `sbt -batch test`. Expected: PASS. Look at the screenshots (`/tmp/lt-*.png`) for overlap and empty space.
- [ ] **Step 5:** Commit `letter-tracing: print page on the sheet builder`.

### Task 5: Workbook row and old rows

**Files:**
- Modify: `src/main/scala/tandu/workbook/Workbook.scala` (group `letter-tracing` → one `sheetSource("letter-tracing", _.letterTracing.name, LetterTracingSheet.sheetSpec, LetterTracingSheet.tokenSummary)`; `legacyRows ++ LetterTracingSheet.legacyTokens.map((id, t) => id -> ("letter-tracing", t))`; book presets: age 4–5 `letterTracingRow("easy")`, age 6–7 `letterTracingRow("medium")`; remove `Ctx.pageIndex` and its two call sites in `WorkbookPage.scala`)
- Modify: `e2e/workbook.spec.ts`
- Test: `src/test/scala/...` — if a Workbook codec spec exists, add the migration case there; otherwise the e2e covers it.

- [ ] **Step 1: Write the failing e2e tests** (pattern of the Read & Spell tests): "a Handwriting row has its own settings form; they save and print" (add the row, change the size to Small and 2 columns in its form, print shows 32 rows); "books saved with the old Handwriting sets keep their sheets" (a saved book with `letter-tracing-upper` count 2 and `letter-tracing-numbers` prints 2 pages starting with `A` and 1 page starting with `0`).
- [ ] **Step 2:** `npx playwright test e2e/workbook.spec.ts -g Handwriting`. Expected: FAIL.
- [ ] **Step 3:** Implement as listed.
- [ ] **Step 4:** `sbt -batch test`, `sbt -batch fastLinkJS && npx playwright test e2e/workbook.spec.ts e2e/letter-tracing.spec.ts e2e/pictures.spec.ts`. Expected: PASS (the existing book-preset print tests may need new page counts; update them only to the new expected sheets).
- [ ] **Step 5:** Commit `letter-tracing: workbook row with settings; old rows migrate`.
