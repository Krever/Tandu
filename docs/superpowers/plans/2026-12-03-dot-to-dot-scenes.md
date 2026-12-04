# Dot-to-Dot Scenes Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A fourth dot level, Scene: one themed scene per page with 3–5
pictures, each with its own sequence and marker shape, a legend, and the
clarity rule across all pictures; a larger picture pool and 10 themes.

**Architecture:** `DotGeometry` gets multi-outline label placement and
clarity (one outline = today's behaviour). A new pure `DotScene.scala`
holds markers, size classes, the picture count and the random placement
with a gap. `DotThemes.scala` lists the themes. `DotToDot.scala` traces
scene pictures at a size and composes a scene (retries). `DotToDotSheet`
gets `Level.Scene`, scene pages, the scene body with a legend, and a
per-page title through a new optional `SheetBuilder.Spec.pageTitle`.

**Tech Stack:** Scala 3.8 / Scala.js / Laminar 17, ScalaTest on Node,
Playwright, `npm run fonts` (uv) for the picture fonts.

**Spec:** `docs/superpowers/specs/2026-12-03-dot-to-dot-scenes-design.md`
(with its "Builder's calls").

## Global Constraints

- Each picture starts from the first label (1, A, or the first count-by
  number); letters: at most the alphabet length of dots per picture.
- Markers in order circle, square, triangle, diamond, star; colour per
  picture in colour print, all black with the black-and-white switch.
- Clarity across the whole board: floors ratio 1.6, gap 1.2 mm (code keeps
  1.7 / 1.4); no label on a dot, ring or label; pictures ≥ 9 mm apart.
- At least 5 themes (target 10), each ≥ 6 pictures that trace at a scene
  size. Pool target ≥ 200 pictures that pass at least one level.
- Hard preset = `scene.n1.x1`; old rows without params = explicit
  `d45.n1.x2`; existing tokens keep their meaning.
- Page k stable when pages are added; themes dealt as a deck.
- Every page fits one A4 page (printable ≤ 275 mm in e2e).
- Scala `-Werror`; `val _ = assert(...)`; ASD-STE100 comments; never
  commit `package-lock.json`; e2e on `E2E_PORT=5176`; commit trailer
  `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>` and
  `Claude-Session: https://claude.ai/code/session_011LdiVhyienYWHXKvNGyBwx`.

## Review Focus

1. Letters on a 5-picture scene in Polish (32-letter cap per picture, wide
   letters): all labels clear across pictures → e2e Task 5.
2. Count-by-10 labels on a scene (three digits near another picture) →
   e2e Task 5 (`scene.by10`).
3. A theme whose pictures mostly fail a size: the scene still has ≥ 3
   pictures or degrades without a crash → unit test of the composer retry
   with a failing `make` (Task 4 pure part) and the lab e2e (Task 6).
4. Black-and-white switch: shapes stay distinct, colours go → e2e Task 5.
5. Old workbook row without params prints 2 boards, not a scene → e2e
   Task 5 (workbook test already exists; keep it green).

---

### Task 1: Multi-outline label placement and clarity

**Files:** Modify `src/main/scala/tandu/activities/DotGeometry.scala`; test `src/test/scala/tandu/activities/DotGeometrySpec.scala`.

**Interfaces (produces):**
- `final case class Bounds(w: Double, h: Double)`; `val Square = Bounds(View, View)`
- `Board.Scene` (mm per unit 1.0; font 3.8, dot 0.9, ring 2.4, gap 5.0)
- `def placeAll(outlines: Vector[Vector[Pt]], texts: Vector[Vector[String]], board: Board, bounds: Bounds): Vector[Vector[Dot]]`
- `def unclearAll(pics: Vector[Vector[Dot]], board: Board, bounds: Bounds): Vector[(Int, Int)]` (picture, dot)
- `placeLabels`, `unclear`, `clarity` keep their signatures (one outline, `Square`).

- [ ] Failing tests: two circles 9 mm apart on `Board.Scene` (bounds 186 × 225), labels `1..20` each → `unclearAll` empty and each picture's first text is "1"; a hand-made two-picture case where a label is nearer the other picture's dot → flagged; a label out of a non-square bounds → flagged.
- [ ] Implement: per-outline axis, segments, inside test and start ring (first dot of each outline); clarity "other" over all dots of all outlines; collisions with all labels.
- [ ] `sbt -batch test` green; commit `dot-to-dot: label placement over several outlines`.

### Task 2: DotScene — markers, sizes, placement

**Files:** Create `src/main/scala/tandu/activities/DotScene.scala`; test `src/test/scala/tandu/activities/DotSceneSpec.scala`.

**Interfaces (produces):**
- `enum Marker: Circle, Square, Triangle, Diamond, Star`; `def markerOf(i: Int): Marker`; `def markerPath(m: Marker, x: Double, y: Double, r: Double): String` (SVG path, box centred on (x, y))
- `enum SizeClass(val mm: Double, val recipe: DotRecipe)`: `Large(105, DotRecipe(20, 35, 0.94))`, `Medium(78, DotRecipe(14, 24, 0.92))`, `Small(58, DotRecipe(10, 18, 0.90))`
- `def sizePlan(k: Int): Vector[SizeClass]` (3: L M M; 4: L M S S; 5: L M M S S); `def pictureCount(rng: Random): Int` (3 / 4 / 5 with 1 : 2 : 1)
- `val GapMm = 9.0`; `val SceneArea = Bounds(186, 225)`
- `def polyDistance(a: Vector[Pt], b: Vector[Pt]): Double` (0 when they cross or one holds the other)
- `def place(polys: Vector[Vector[Pt]], area: Bounds, margin: Double, gap: Double, rng: Random, tries: Int = 300): Option[Vector[Pt]]` — offsets for polygons given around (0, 0); larger polygons first
- `def compose[A](k: Int, attempt: (Vector[SizeClass], Double) => Option[A]): Option[A]` — tries scale 1.0, 0.9, 0.8 for k, then k − 1 down to 3

- [ ] Failing tests: markers in order and the 6th wraps; marker paths have their box centre on the dot; for 200 seeds: `place` of 4 synthetic polygons (sizes of `sizePlan(4)`) succeeds, every pair `polyDistance ≥ gap`, all points inside the area with margin; `polyDistance` of crossing / nested / apart polygons; `compose` with an `attempt` that fails above 3 pictures → result with 3; with one that always fails → None.
- [ ] Implement; tests green; commit `dot-to-dot: scene markers, sizes and placement`.

### Task 3: Themes, strings and a larger pool

**Files:** Create `src/main/scala/tandu/activities/DotThemes.scala`; modify `DotToDot.scala` (pool), `src/main/scala/tandu/i18n/Strings.scala`; `fonts/*` (generated); test `src/test/scala/tandu/activities/DotThemesSpec.scala`.

**Interfaces (produces):**
- `final case class Theme(id: String, name: Strings.DotThemes => String, pictures: Vector[String])`; `val themes: Vector[Theme]` (sea, farm, forest, jungle, space, garden, town, sky, winter, dinosaurs)
- `Strings.DotThemes` (10 names) under `Strings.DotForm.themes`; `DotForm.scene`, `DotForm.legend` not needed (marker + label only).
- `DotToDot.pool` includes every theme picture plus new single pictures.

- [ ] Failing tests: ≥ 5 themes with ≥ 8 candidate pictures each, distinct ids, every theme picture in `DotToDot.pool`, no duplicates in the pool, theme names non-empty in all 5 languages.
- [ ] Implement; `npm run fonts`; record font sizes before/after; `npm run fonts:check` passes; commit `dot-to-dot: ten scene themes and a larger picture pool` (with `fonts/`).

### Task 4: Scene composer (canvas side)

**Files:** Modify `DotToDot.scala`.

**Interfaces (produces):**
- `final case class ScenePic(emoji: String, dots: Vector[Dot], marker: Marker, detailUrl: String, imgX: Double, imgY: Double, imgSize: Double)`
- `final case class Scene(theme: Theme, pics: Vector[ScenePic])`
- `def scenePicture(emoji: String, size: SizeClass, scale: Double, labels: Vector[String]): Option[(Vector[Pt], ImgFit)]` (local mm outline around (0, 0); cached like `sheetPuzzle`)
- `def makeScene(theme: Theme, deck: () => String, labels: Vector[String], rng: Random): Scene` — uses `DotScene.compose`, `place`, `placeAll`, `unclearAll`.

- [ ] `/lab/scenes` route draws one scene per theme with `data-testid=dtd-lab-scene-<id>`, `data-pics` and `data-clear` (true when `unclearAll` is empty). Failing e2e first: every theme shows a scene with ≥ 3 pictures and `data-clear=true`.
- [ ] Implement; e2e green; commit `dot-to-dot: scene composer and /lab/scenes`.

### Task 5: Scene level on the sheet

**Files:** `DotToDotSheet.scala`, `SheetBuilder.scala` (`pageTitle`), `Workbook.scala` (explicit legacy), `styles.css`, `e2e/dot-to-dot.spec.ts`, tests in `DotToDotSheetSpec.scala`.

**Interfaces:** `Level.Scene` (token `scene`); `legacyConfig = SheetConfig(D45, N1, X2, hint = false)`; `DotPage` gets `scene: Option[Scene]`; theme deck by `SheetBuilder.rounds`.

- [ ] Failing unit tests: Hard preset encodes `scene.n1.x1`; `legacyConfig` encodes `d45.n1.x2`; round trips with Scene; `decodeConfig("scene")` is Scene; page title for a scene page names the theme.
- [ ] Failing e2e: Scene preset → `/print/scene.n1.x1`, per-page row hidden; for `scene.n1.x1`, `scene.by10.x1`, `scene.abc.x1` (pl), `scene.n1.x1.hint`, `scene.by2.x1.p3`: one `.dts-scene` per page, 3–5 `.dts-pic`, legend entries = pictures, each picture's first label is the first label of the kind, print equals preview, ≤ 275 mm, clarity floors across all labels and all marks (bbox centres), no `.dts-pic` outlines closer than 6 mm (polygon from marks); black-and-white: all marks black and the shapes of picture 1 and 2 differ.
- [ ] Implement; e2e and workbook e2e green; commit `dot-to-dot: scene level on the sheet builder`.

### Task 6: Lab counts, pool pruning, tuning

- [ ] Failing e2e: `/lab/levels` shows `dtd-lab-count-scene-<size>` for large/medium/small and `dtd-lab-theme-<id>` per theme, each theme ≥ 6; pool passing ≥ 200 (`dtd-lab-pool-pass`).
- [ ] Implement; prune emoji that pass nothing; `npm run fonts`; tune sizes/gap; commit.

### Task 7: Visual check

- [ ] A4 PDF renders of a scene per theme, colour and black-and-white, into `shots-scenes/`; read them; fix what looks bad, test first where a test can show it.

## Amendment (user decision, see the spec's last section)

Task 5 also removes the Labels field and the Hint switch:
`SheetConfig(level: Level, perPage: PerPage)`; tolerant decode of
`n1`/`by2`/`by5`/`by10`/`abc`/`hint` (ignored); presets `d15.x1`,
`d30.x2`, `scene.x1`; `legacyConfig` encodes `d45.x2`; catalog entries
`dtd-numbers` (Easy) and `dtd-scene` (Hard) with CatalogSpec and
`e2e/catalog.spec.ts` updated; strings `printTitleLetters`,
`DotForm.labels`, `DotForm.hint`, `Catalog.letters` deleted; the legend
has no pictures. Tests that served only letters or count-by labels go.
Task 6's lab drops the per-label-kind columns. The Review Focus items 1
and 2 (letters, count-by on scenes) no longer apply; item 4 stays.
