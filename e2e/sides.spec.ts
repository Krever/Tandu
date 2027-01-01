import { test, expect } from "@playwright/test"
import { guardConsole } from "./helpers"

// Home: Play or Print. The app has two sides; these tests check the hubs,
// the mode chooser on the play side, the cross links, Back and old links.

guardConsole(test, expect)

const english = (page) => page.addInitScript(() => localStorage.setItem("tandu.lang", "en"))

const ALL = [
  "battleships", "solitaire", "tic-tac-toe", "four-in-a-row", "memory", "memory-chain", "hangman",
  "checkers", "chess", "sudoku", "minesweeper", "maze", "word-search", "guide-robot", "freeze-dance",
  "hot-potato", "active-games", "word-association", "categories", "twenty-questions", "i-spy",
  "story-building", "last-letter", "would-you-rather", "word-builder", "math-practice", "clock",
  "reading", "jigsaw", "draw-and-guess", "dot-to-dot", "letter-tracing", "seek-and-find",
]

const PRINTABLE = [
  "battleships", "categories", "dot-to-dot", "four-in-a-row", "guide-robot", "letter-tracing", "math-practice",
  "maze", "memory", "seek-and-find", "sudoku", "tic-tac-toe", "word-builder", "word-search",
]

// One way to play (with or without a print page): the activity opens
// straight into it.
const SINGLE_PLAY = [
  "categories", "dot-to-dot", "guide-robot", "letter-tracing", "math-practice", "maze", "memory",
  "sudoku", "word-builder", "word-search", "jigsaw", "minesweeper",
]

// The loops below visit many pages; give them more time than one page.
const LOOP_TIMEOUT = 240_000

// A full page load fetches hundreds of small modules; in a loop over all
// activities that is slow and can stall the dev server. This changes the
// route in the open app, as a tap on a link does.
// A print address (`/activity/<id>/print`, `/tool/paper`) moves on to
// the sheet panel; give its new address as `url`.
async function visit(page, path: string, url?: RegExp) {
  if (!page.url().startsWith("http")) await page.goto("/")
  await page.evaluate((p) => {
    history.pushState(null, "", p)
    window.dispatchEvent(new PopStateEvent("popstate"))
  }, path)
  await expect(page).toHaveURL(url ?? new RegExp(`${path.replace(/[/]/g, "\\/")}$`))
}

/** The Print button of the sheet panel. */
const printButton = (page) => page.getByTestId("cat-sheet").getByRole("button", { name: /^Print/ }).first()
/** The panel address of a sheet, with any recipe and a print code. */
const panelUrl = (id: string) => new RegExp(`/print/${id}/[^/]*_[0-9A-Z]{4}$`)

// ---------- the chooser on the play side ----------

test("no activity shows a print tile on the play side", async ({ page }) => {
  test.setTimeout(LOOP_TIMEOUT)
  await english(page)
  for (const id of ALL) {
    await visit(page, `/activity/${id}`)
    await expect(page.locator(".header h1")).toBeVisible()
    await expect(page.getByTestId("mode-print"), id).toHaveCount(0)
  }
})

test("an activity with one way to play opens straight into it", async ({ page }) => {
  test.setTimeout(LOOP_TIMEOUT)
  await english(page)
  for (const id of SINGLE_PLAY) {
    await visit(page, `/activity/${id}`)
    await expect(page.locator(".header h1")).toBeVisible()
    await expect(page.getByTestId("mode-in-app"), id).toHaveCount(0)
    await expect(page.getByRole("heading", { name: "How do you want to play?" }), id).toHaveCount(0)
  }
})

test("an activity with several ways to play keeps the chooser, with ways to play only", async ({ page }) => {
  await english(page)
  await page.goto("/activity/chess")
  await expect(page.getByTestId("mode-in-app")).toBeVisible()
  await expect(page.getByTestId("mode-board")).toBeVisible()
  await expect(page.getByTestId("mode-lichess")).toBeVisible()
  await page.goto("/activity/seek-and-find")
  await expect(page.getByTestId("mode-seek")).toBeVisible()
  await expect(page.getByTestId("mode-count")).toBeVisible()
  await expect(page.locator(".mode-chooser .tile")).toHaveCount(2)
})

test("memory opens straight into its variants and a variant opens", async ({ page }) => {
  await english(page)
  await page.goto("/activity/memory")
  const variant = page.locator("[data-testid^=variant-]").first()
  await expect(variant).toBeVisible()
  await variant.click()
  await expect(page).toHaveURL(/\/activity\/memory\/in-app\/[a-z0-9-]+$/)
  await expect(page.locator("[data-testid^=variant-]")).toHaveCount(0)
})

test("the old print path opens the sheet panel", async ({ page }) => {
  test.setTimeout(LOOP_TIMEOUT)
  await english(page)
  for (const id of PRINTABLE) {
    await visit(page, `/activity/${id}/print`, panelUrl(id))
    await expect(printButton(page), id).toBeVisible()
    await expect(page.getByTestId("mode-in-app"), id).toHaveCount(0)
  }
})

// ---------- routes and old links ----------

test("the hubs have their own addresses and titles", async ({ page }) => {
  await english(page)
  await page.goto("/play")
  await expect(page).toHaveTitle("Play — Tandu")
  await page.goto("/print")
  await expect(page).toHaveTitle("Print — Tandu")
})

test("the old catalog address opens the print hub, with no extra history entry", async ({ page }) => {
  await english(page)
  await page.goto("/")
  const before = await page.evaluate(() => history.length)
  await page.goto("/catalog")
  await expect(page).toHaveURL(/\/print$/)
  await expect(page).toHaveTitle("Print — Tandu")
  // One entry for the load of /catalog; the move to /print replaces it.
  expect(await page.evaluate(() => history.length)).toBe(before + 1)
  await page.goBack()
  await expect(page).toHaveURL(/localhost:\d+\/$/)
})

test("old links to print pages, modes and the workbook still work", async ({ page }) => {
  await english(page)
  await page.goto("/activity/math-practice/print/pyramids.n20")
  await expect(page).toHaveURL(/\/print\/math-practice\/pyramids\.n20_[0-9A-Z]{4}$/)
  await expect(printButton(page)).toBeVisible()
  await page.goto("/tool/paper/hand.l")
  await expect(page).toHaveURL(/\/print\/paper\/hand\.l_[0-9A-Z]{4}$/)
  await expect(printButton(page)).toBeVisible()
  await page.goto("/activity/chess/board")
  await expect(page.locator(".rules-card")).toBeVisible()
  await page.goto("/workbook")
  await expect(page.locator(".btn--hero")).toBeVisible()
})

test("the workbook list links to the print hub", async ({ page }) => {
  await english(page)
  await page.goto("/workbook")
  await page.getByTestId("wbk-catalog").click()
  await expect(page).toHaveURL(/\/print$/)
})

// ---------- cross links ----------

test("a printable activity links to its sheet panel and back", async ({ page }) => {
  test.setTimeout(LOOP_TIMEOUT)
  await english(page)
  for (const id of PRINTABLE) {
    await visit(page, `/activity/${id}`)
    await expect(page.getByTestId("also-printable"), id).toContainText("Also printable")
    await page.getByTestId("also-printable").click()
    await expect(page, id).toHaveURL(panelUrl(id))
    await expect(printButton(page), id).toBeVisible()
    await expect(page.getByTestId("also-playable"), id).toContainText("Also playable")
    await expect(page.getByTestId("also-printable"), id).toHaveCount(0)
    // No "Suggest another" on the print side.
    await expect(page.locator(".activity-bar"), id).toHaveCount(0)
    await page.getByTestId("also-playable").click()
    await expect(page, id).toHaveURL(new RegExp(`/activity/${id}$`))
    await expect(page.locator(".activity-bar"), id).toBeVisible()
  }
})

test("an activity with no print page has no cross link", async ({ page }) => {
  await english(page)
  for (const id of ["chess", "i-spy", "jigsaw"]) {
    await visit(page, `/activity/${id}`)
    await expect(page.locator(".header h1")).toBeVisible()
    await expect(page.getByTestId("also-printable"), id).toHaveCount(0)
  }
  // An old or typed print address of such an activity stays on the play side.
  await visit(page, "/activity/chess/print")
  await expect(page.getByTestId("mode-in-app")).toBeVisible()
  await expect(page.getByTestId("also-playable")).toHaveCount(0)
  await page.getByTestId("header-back").click()
  await expect(page).toHaveURL(/\/play$/)
})

// ---------- back ----------

const BACK: [string, RegExp][] = [
  ["/activity/chess", /\/play$/],
  ["/activity/chess/in-app", /\/play$/],
  ["/activity/i-spy", /\/play$/],
  ["/tool/dice", /\/play$/],
  ["/tool/timer", /\/play$/],
  ["/tool/paint", /\/play$/],
  ["/workbook", /\/print$/],
]

test("back goes to the side of the page", async ({ page }) => {
  test.setTimeout(LOOP_TIMEOUT)
  await english(page)
  for (const [from, to] of BACK) {
    await visit(page, from)
    await expect(page.getByTestId("header-back"), from).toHaveAccessibleName("Back")
    await page.getByTestId("header-back").click()
    await expect(page, from).toHaveURL(to)
  }
})

test("Close on a sheet panel goes to the print hub", async ({ page }) => {
  await english(page)
  for (const [from, id] of [["/activity/maze/print", "maze"], ["/activity/math-practice/print/pyramids.n20", "math-practice"], ["/tool/paper", "paper"], ["/tool/paper/hand.l", "paper"]]) {
    await visit(page, from, panelUrl(id))
    await page.getByTestId("cat-sheet-close").click()
    await expect(page, from).toHaveURL(/\/print$/)
    await expect(page.getByTestId("cat-sheet"), from).toHaveCount(0)
  }
})

test("back from a book goes to the books list", async ({ page }) => {
  await english(page)
  await page.goto("/workbook")
  await page.locator(".btn--hero").click()
  await expect(page).toHaveURL(/\/workbook\/[0-9a-f]+$/)
  await page.getByTestId("header-back").click()
  await expect(page).toHaveURL(/\/workbook$/)
})

// ---------- Home ----------

test("home shows the two sides and nothing else", async ({ page }) => {
  await english(page)
  await page.goto("/")
  await expect(page.locator(".home-side")).toHaveCount(2)
  await expect(page.getByTestId("home-play")).toContainText("Play")
  await expect(page.getByTestId("home-play")).toContainText("Games and things to do together")
  await expect(page.getByTestId("home-print")).toContainText("Print")
  await expect(page.getByTestId("home-print")).toContainText("Worksheets and workbooks")
  await expect(page.getByTestId("home-play")).toHaveAttribute("href", "/play")
  await expect(page.getByTestId("home-print")).toHaveAttribute("href", "/print")
  await expect(page.locator(".activity-grid")).toHaveCount(0)
  await expect(page.locator(".workbook-hero")).toHaveCount(0)
  await expect(page.locator(".tile")).toHaveCount(0)
  await expect(page.getByTestId("header-back")).toHaveCount(0)
  await expect(page.locator(".corner-menu__toggle")).toBeVisible()
})

test("each home card opens its hub", async ({ page }) => {
  await english(page)
  await page.goto("/")
  await page.getByTestId("home-play").click()
  await expect(page).toHaveURL(/\/play$/)
  await page.getByTestId("header-back").click()
  await expect(page).toHaveURL(/localhost:\d+\/$/)
  await page.getByTestId("home-print").click()
  await expect(page).toHaveURL(/\/print$/)
})

test("home follows the language", async ({ page }) => {
  await english(page)
  await page.goto("/")
  await page.locator(".corner-menu__toggle").click()
  await page.getByRole("button", { name: "Polski" }).click()
  await expect(page.getByTestId("home-play")).toContainText("Zabawa")
  await expect(page.getByTestId("home-print")).toContainText("Wydruki")
})

// ---------- the play hub ----------

test("the play hub has the activities, the filters and the play tools", async ({ page }) => {
  await english(page)
  await page.goto("/play")
  await expect(page.locator(".header h1")).toHaveText("Play")
  await expect(page.locator(".activity-grid")).toBeVisible()
  await expect(page.locator(".activity-card:not(.activity-card--suggest)")).toHaveCount(ALL.length)
  await expect(page.getByRole("button", { name: "Favourites", exact: true })).toBeVisible()
  await expect(page.getByRole("button", { name: /Suggest/ }).first()).toBeVisible()
  for (const name of ["Dice", "Timer", "Paint"]) {
    await expect(page.locator(".tile", { hasText: name }).first(), name).toBeVisible()
  }
  await expect(page.locator(".tile", { hasText: "Paper" })).toHaveCount(0)
  await expect(page.locator(".workbook-hero")).toHaveCount(0)
  await expect(page.locator("[data-testid=home-catalog]")).toHaveCount(0)
})

test("the play hub switches to print and goes back home", async ({ page }) => {
  await english(page)
  await page.goto("/play")
  await expect(page.getByTestId("switch-play")).toHaveAttribute("aria-current", "page")
  await page.getByTestId("switch-print").click()
  await expect(page).toHaveURL(/\/print$/)
  await page.goto("/play")
  await page.getByTestId("header-back").click()
  await expect(page).toHaveURL(/localhost:\d+\/$/)
})

test("suggest on the play hub opens an activity whose back goes to play", async ({ page }) => {
  await english(page)
  await page.goto("/play")
  await page.locator(".activity-grid").getByRole("button", { name: /Suggest/ }).first().click()
  await expect(page).toHaveURL(/\/activity\/[a-z-]+$/, { timeout: 20_000 })
  await page.getByTestId("header-back").click()
  await expect(page).toHaveURL(/\/play$/)
})

// ---------- the print hub ----------

test("the print hub: the workbook card first, the catalog, paper last among the worksheets", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await expect(page.locator(".header h1")).toHaveText("Print")
  // The workbook card is the first thing under the header.
  const first = page.locator(".app > :not(.header):not(.print-only)").first()
  await expect(first).toHaveClass(/workbook-hero/)
  await expect(page.locator(".cat-group").first()).toBeVisible()
  await expect(page.getByTestId("cat-print")).toBeVisible()
  // Paper (blank, lined, squared, writing lines) is the last worksheet
  // group, right before the pages to play with; a card opens the Paper
  // panel with its recipe.
  const paper = page.locator(".cat-group:has(+ .cat-kind-head)")
  await expect(page.locator(".cat-group").last().locator(".cat-group__title")).toHaveText("Dots and boxes")
  await expect(paper.locator(".cat-group__title")).toHaveText("Paper")
  await expect(paper.locator(".cat-card")).toHaveCount(4)
  await paper.locator(".cat-card__open").first().click()
  await expect(page).toHaveURL(/\/print\/paper\/blank\.m_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("paper-kind-blank")).toHaveClass(/is-active/)
  await page.getByTestId("cat-sheet-close").click()
  await expect(page).toHaveURL(/\/print$/)
})

test("the print hub: an example opens its sheet panel; the workbook card opens the books", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await page.getByTestId("cat-open-21").click()
  await expect(page).toHaveURL(/\/print\/math-practice\/pyramids\.n20_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("also-playable")).toBeVisible()
  await page.getByTestId("cat-sheet-close").click()
  await expect(page).toHaveURL(/\/print$/)
  await page.locator(".workbook-hero").click()
  await expect(page).toHaveURL(/\/workbook$/)
})

test("the print hub switches to play and goes back home", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await expect(page.getByTestId("switch-print")).toHaveAttribute("aria-current", "page")
  await page.getByTestId("switch-play").click()
  await expect(page).toHaveURL(/\/play$/)
  await page.goto("/print")
  await page.getByTestId("header-back").click()
  await expect(page).toHaveURL(/localhost:\d+\/$/)
})

// ---------- review fixes ----------

// Every activity with a print page has a catalog entry (PRINTABLE is the set
// that Sides.printable reads from the catalog; SidesSpec checks it), so
// "Also printable" never points to nothing and no print page is unreachable.
test("a print page exists exactly for the printable activities", async ({ page }) => {
  test.setTimeout(LOOP_TIMEOUT)
  await english(page)
  for (const id of ALL) {
    await visit(page, `/activity/${id}/print`, PRINTABLE.includes(id) ? panelUrl(id) : undefined)
    await expect(page.locator(".header h1")).toBeVisible()
    if (PRINTABLE.includes(id)) await expect(printButton(page), id).toBeVisible()
    else await expect(page.getByTestId("also-playable"), id).toHaveCount(0)
    // A print page of an activity that is not in PRINTABLE would show a
    // print button with no way to reach it from the hubs.
    if (!PRINTABLE.includes(id)) {
      await expect(page.locator(".sb-builder, .printable"), id).toHaveCount(0)
    }
  }
})

// The hub header (Back, the side switch, the menu) fits a small phone in
// every language, with nothing on top of anything else.
const LANGS = ["en", "pl", "es", "fr", "de"]

test("the hub header fits a 360px phone in every language", async ({ page }) => {
  test.setTimeout(LOOP_TIMEOUT)
  await page.setViewportSize({ width: 360, height: 740 })
  for (const lang of LANGS) {
    await page.addInitScript((l) => localStorage.setItem("tandu.lang", l), lang)
    for (const hub of ["/play", "/print"]) {
      await page.goto(hub)
      const header = page.locator(".header")
      await expect(header).toBeVisible()
      const fits = await header.evaluate((h) => h.scrollWidth <= h.clientWidth)
      expect(fits, `${lang} ${hub}: header overflows`).toBe(true)
      const parts = [
        page.getByTestId("header-back"),
        page.locator(".header .side-switch"),
        page.locator(".header .corner-menu__toggle"),
      ]
      const h1 = page.locator(".header h1")
      if (await h1.isVisible()) parts.push(h1)
      const boxes = []
      for (const p of parts) boxes.push((await p.boundingBox())!)
      for (const b of boxes) expect(b.x + b.width, `${lang} ${hub}: off screen`).toBeLessThanOrEqual(360)
      for (let i = 0; i < boxes.length; i++)
        for (let j = i + 1; j < boxes.length; j++) {
          const a = boxes[i], b = boxes[j]
          const overlap = a.x < b.x + b.width && b.x < a.x + a.width && a.y < b.y + b.height && b.y < a.y + a.height
          expect(overlap, `${lang} ${hub}: parts ${i} and ${j} overlap`).toBe(false)
        }
    }
  }
})
