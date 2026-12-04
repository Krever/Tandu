# Dot-to-Dot scenes — design

## Intent

The user printed sheets of the old Dot-to-Dot (18–44 dots) and found them
quite easy for their child. The new Hard level (22–45 dots) is not much
harder. More dots on one outline make it crowded and ugly, so the user
asked for **composite pictures**: a few pictures together, with no grid,
forming a bigger scene.

The user's words and choices:
- **Each picture starts from 1** (its own sequence), not one long sequence
  through the scene.
- **A few layouts (themes) with changing pictures**, for example under
  water: fish, whale, crab. At least 5 themes; more is better.
- **Placement may be random.**
- **Enlarge the set of pictures**: the more the better.

## Goals

- A new dot level **Scene** in the Dot-to-Dot sheet builder: one scene per
  page that fills the board.
- A scene: one theme, 3–5 pictures of that theme, in different sizes (one
  large, the others smaller), placed at random, never overlapping, each
  picture a closed outline with its own sequence from the first label
  (1, or A, or the first number of the count-by labels).
- The child must always know which dots belong to which picture (the
  marker rule below).
- At least 5 themes, target 8–10. Each theme has at least 6 pictures that
  trace well, so scenes of one theme change from page to page.
- A larger picture pool: new emoji added to the pool and to the picture
  fonts, for all levels (not only scenes). Target: at least 200 pictures
  in the pool that trace well on at least one level.
- **Hard preset becomes a scene** (my call: the user found the old Hard
  easy). Easy and Medium stay as they are.

## Non-goals

- One long numbering through the whole scene (the user chose a sequence
  per picture).
- Hand-drawn backgrounds (ground, waves, sky). A scene is only its
  pictures (plus the faint detail lines of each picture, as today).
- Scene composition by meaning (a crab on the sea floor, a sun at the
  top). Placement is random; the builder may add simple preferences (for
  example, a picture tagged "sky" goes to the upper half) only if cheap.
- In-app scenes. The in-app board stays one picture.

## Anti-goals

- A dot or label that a child can take for part of another picture.
- Two pictures that touch or interlock, so their outlines mix.
- A scene that looks empty (a few small pictures on a big board) or
  crowded (labels piled up).
- Old workbook rows that change: rows without params must keep today's
  Hard-like recipe (up to 45, `1, 2, 3`, 2 per page, no hint), not the new
  Hard preset.

## Approaches

1. **Chosen:** scenes made at print time from the traced pictures: pick a
   theme, deal 3–5 of its pictures, choose sizes, place them at random
   with no overlap (try many positions, keep the first that fits; retry
   with smaller sizes or fewer pictures), then label each picture with its
   own sequence and run the clarity rule over the whole board.
2. Hand-made scene layouts (fixed slots per theme, pictures swap). The
   look is controlled, but every theme needs layout work and the result
   repeats. The user said placement might be random.
3. One large traced emoji per theme with many dots. Not composite; the
   user asked for several pictures.

## The marker rule (which dots belong to which picture)

- Each picture in a scene has its own **dot marker shape**: circle,
  square, triangle, diamond, star (in that order of use). Shapes work in
  black and white.
- In colour print, each picture's markers and labels also get their own
  colour (dark, high-contrast colours). With the black-and-white switch
  on, all are black and only the shape differs.
- The start ring of each picture's first dot stays, drawn around its
  marker.
- A **legend strip** at the bottom of the board: for each picture, its
  marker shape and the first label ("● 1", "■ 1" ...). With the hint on,
  the small colour picture stands beside its marker. The legend tells
  the child how many pictures to find.
- The clarity rule (from the Dot-to-Dot builder) holds across the whole
  board: a label is clear only if it is near enough to its own dot and
  far enough from **every other dot of every picture**. Pictures keep a
  gap between their outlines (target: at least 6 mm on paper, the builder
  tunes).

## Scene sizes

- The scene level gives the dot range per picture by its size on the
  board, for example large 20–35 dots, small 10–18 dots (builder tunes).
  A scene has about 60–120 dots in total.
- The board is the full printable body (one per page); the legend strip
  takes a small band at the bottom. The puzzles-per-page choice is not
  used on the Scene level (the form shows that it does not apply, as other
  builders do for fields that do not apply).
- Labels: all label kinds work, per picture (each picture `A, B, C` …, or
  `2, 4, 6` …). With letters, a picture has at most the alphabet length of
  dots.

## Themes

The builder makes the theme list (name in 5 languages + its pictures).
Starting ideas, each needs at least 6 pictures that trace well:
- Under the sea: fish, tropical fish, whale, dolphin, crab, octopus,
  shark, shell, jellyfish, lobster.
- Farm: cow, pig, horse, chicken, sheep, goat, tractor, rooster.
- Forest: deer, hedgehog, fox, owl, mushroom, tree, squirrel, snail.
- Jungle: elephant, lion, monkey, giraffe, snake, parrot, crocodile, palm.
- Space: rocket, moon, planet, UFO, star, satellite, comet.
- Garden: flower, butterfly, snail, bee, ladybird, tulip, watering can.
- Town: car, bus, house, bicycle, tree, scooter, fire engine.
- Sky: sun, cloud, bird, airplane, balloon, helicopter, kite.
- Winter: snowman, penguin, fir tree, polar bear, sledge, mitten.

The theme name is the sheet title ("Dot to Dot — Under the sea").

## Picture pool

- Add new emoji to the pool (the themes need many; add more for the
  normal levels too). Run `npm run fonts` so the picture fonts include
  them (the script scans the Scala sources; it needs `uv`). Check the font
  size growth and report it.
- The /lab page shows, per level (Easy, Medium, Hard-old, Scene sizes),
  which pictures pass, and per theme how many pass.
- A picture that fails a level is only skipped at that level (as today).

## Recipe and URL

- The level gets a fourth value, `scene` (token word chosen by the
  builder). Existing tokens keep their meaning.
- The Hard preset becomes: Scene, `1, 2, 3`, hint off.
- Old workbook rows without params keep the recipe `up to 45, 1 2 3,
  2 per page, no hint`, written as an explicit token, not "the Hard
  preset".
- Sheets are stable for a seed (one RNG; page k does not change when pages
  are added after it); themes are dealt as a shuffled deck across pages,
  so 10 pages show many themes before one repeats.

## Strings

Theme names, the Scene level name, legend wording if needed, in all 5
languages.

## Tests

- Unit (pure geometry): placement never overlaps and keeps the gap;
  retries give a valid scene for each theme and seed (many seeds); labels
  per picture start at the first label; the clarity rule across pictures
  on synthetic scenes; marker shapes assigned in order; codec for the new
  level; old-row token unchanged; theme deck dealing.
- e2e: the Scene preset prints one full scene per page that fits one A4
  page; preview equals print; the clarity rule measured on the rendered
  scene (all labels against all dots) for several seeds and label kinds;
  each theme can make a scene (the lab or a test route); the legend shows
  one entry per picture; black and white keeps the shapes; the workbook
  old row still prints 2 puzzles; the catalog (if present on main at
  build time) is not broken.
- Screenshots of scenes from each theme, in colour and black and white,
  checked by eye for: recognisable pictures, no mixed outlines, no
  crowded labels, no big empty areas.

## Left to the builder

- The dot ranges per picture size, the gap between pictures, the number
  of pictures per scene (3–5) by theme and board.
- The marker colours, legend layout, theme list and pictures (within the
  rules above), token words, file layout.
- Simple placement preferences (for example sky pictures up), only if
  cheap.

## Builder's calls (builder check, 2026-12-03)

"Builder's call" unless marked "ruling" (a guess at what the user wants).

- **Title per page (ruling).** A sheet has many themes, so the theme name
  is a per-page title: `SheetBuilder.Spec` gets an optional `pageTitle`
  (default: the sheet title), and the Scene pages use "Dot to Dot — Under
  the sea". A workbook row keeps one title per row ("Dot to Dot — connect
  the numbers"); the theme name is also in the legend strip, so the
  workbook page still names it.
- **Board.** One scene board per page, 186 × 225 mm, units in mm; the
  legend strip (about 16 mm) is under it. Label font 3.8 mm, dot marker
  "radius" 0.9 mm, start ring 2.4 mm.
- **Pictures per scene (ruling).** 3, 4 or 5, chosen by the page RNG
  (4 most often). Sizes by the longest side: one large (about 105 mm),
  medium (about 78 mm), small (about 58 mm). Dot ranges: large 20–35,
  medium 14–24, small 10–18 (tuned with the lab). Placement: random
  positions, no overlap, at least 9 mm between outlines (dot polygons).
  When no layout fits: new positions, then all sizes ×0.9, then ×0.8,
  then one picture fewer (never under 3, else the scene keeps the
  pictures that fit).
- **Labels across pictures.** The label placement and the clarity rule
  work on several outlines at once: each label is clear against every dot
  of every picture, and no label touches any dot, ring or label. A scene
  whose labels are not all clear is laid out again (as above).
- **Markers.** Shapes in order: circle, square, triangle, diamond, star,
  each with the same visual size; centre of the shape box = the dot.
  Colours (colour print): dark blue #1f4e9c, red #b3261e, green #1b6e3a,
  purple #6a3d9a, brown #8a5200; markers, labels and start ring of a
  picture share its colour. Black-and-white switch on: all black.
- **Legend.** Theme name, then per picture its marker and first label
  ("● 1"); with the hint on, the colour picture stands beside its marker
  (scenes have no corner hint). The hint switch stays on the form.
- **Form.** The dots row gets a fourth pill "Scene"; the per-page row is
  hidden on Scene (the value is kept), as Letter Tracing hides rows that
  do not apply. Token word: `scene`. Hard preset = `scene.n1.x1`.
- **Old rows.** The workbook default (rows without params) becomes the
  explicit recipe `d45.n1.x2` (no longer "the Hard preset"). New rows from
  the add grid get it too (as before).
- **Themes.** 10 themes: under the sea, farm, forest, jungle, space,
  garden, town, sky, winter, dinosaurs (or another theme when one of
  these cannot get 6 pictures that trace well). Themes are dealt as a
  shuffled deck across pages (`SheetBuilder.rounds`); the pictures of a
  theme as a per-theme deck, so pages of the same theme change.
- **Pool.** New emoji go in the pool and the themes. After the lab run,
  emoji that pass no level and no scene size are taken out again (they
  only make the fonts bigger).
- **Lab.** `/lab/levels` gets scene-size columns and per-theme counts;
  `/lab/scenes` draws one scene for each theme (for e2e and screenshots).

## User decision (2026-12-03, after the builder check)

"Switcher for labels is unnecessary, it makes sense only in theory. Hint
picture is also redundant and it spoils the fun." Thus:

- The **Labels** field goes: labels are always numbers 1, 2, 3 (each scene
  picture from 1). Letter and count-by code, strings and tests go. Old
  tokens with `by2`, `by5`, `by10` or `abc` decode to numbers.
- The **Hint picture** switch and its drawing go. Old tokens with `hint`
  decode to no hint. The scene legend shows the theme name and, per
  picture, only its marker shape and "1".
- Presets: Easy = up to 15, 1 per page; Medium = up to 30, 2 per page;
  Hard = Scene. The old-row recipe is `d45.x2` (up to 45, 2 per page).
- Print catalog: the Dot-to-Dot entries are Numbers (the Easy token) and
  Scene (the Hard token); the Letters entry goes.
- Strings that nothing reads any more go, in all 5 languages.

This replaces the parts of the spec and of the builder's calls above that
speak of label kinds, letters, count-by labels or the hint picture.

## User decision (2026-12-04)

"Scene could be a toggle, or a 4th value in 'puzzles per page'. It could
compose with dots, not replace it." Thus:

- **Scene is a layout, not a dot level.** The "Puzzles per page" field has
  four values: 1 / 2 / 4 / Scene. The dots field goes back to the three
  levels (up to 15 / 30 / 45). Both rows always show, and every level
  works with every layout.
- **Composition.** In a scene, the dot level sets the dots of each
  picture (`DotScene.sceneRecipe`): the large picture takes the range of
  the level; a medium picture the lower 60 % of the range (fewest 0.9 ×
  the fewest of the level); a small picture the lower 30 % (fewest 0.75 ×
  the fewest of the level), with a little rougher outlines. The existing
  fallbacks (wider gap, smaller pictures, fewer pictures) apply when the
  clarity rule cannot fit a dense level.
- **Anchor.** A theme with an anchor picture (🦕 for dinosaurs) has a
  scene only with the anchor in it. 🦕 needs about 40 dots, so dinosaur
  scenes come only on the "up to 45" level; on the other levels the next
  theme is used.
- **Token.** Level, then layout: `d30.scene`. Old tokens where Scene was a
  level (`scene`, `scene.x1`, `scene.x2`, `scene.x4`) decode to up to 45
  dots on the Scene layout. `scene` wins over a count per page.
- **Presets.** Easy = `d15.x1`, Medium = `d30.x2`, Hard = `d45.scene`. The
  old-row recipe `d45.x2` stays.
- **Catalog.** Two Dot-to-Dot entries stay: Numbers (Easy) and Scene
  (Hard).
- **Strings.** The "Scene" label moves from the dots field to the layout
  field.

This replaces the parts above that speak of Scene as a dot level.
