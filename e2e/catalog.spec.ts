import { test, expect } from "@playwright/test"
import { guardConsole, openSettings, printA4, startPrinting, stepperMinus, stepperPlus } from "./helpers"

// The print catalog: every kind of printable page as a numbered example.
// A tap on an example opens its sheet panel (Print and Add to book, for
// the current book in the book bar at the bottom); the catalog prints
// 3 × 3 per A4 page. sheet-panel.spec.ts tests the panel itself.

guardConsole(test, expect)

const N = 46
// The last worksheet (handwriting paper); the games ("to play with") come after it.
const PAPER = 35
// Squared paper, 5 mm: the card before the handwriting paper.
const SQUARED = 34
const MEMORY = 36
const TTT = 37
const BATTLESHIPS = 39
const CATEGORIES = 40
const mm = (px: number) => px / (96 / 25.4)
const english = (page) => page.addInitScript(() => localStorage.setItem("tandu.lang", "en"))
const card = (page, n: number) => page.getByTestId(`cat-card-${n}`)
/** Print the catalog: the print button opens the print window, and its
  * Print button prints. */
async function printCatalog(page) {
  await page.getByTestId("cat-print").click()
  await page.getByTestId("cat-print-go").click()
}

test("the page shows every entry with its number, and no number chips", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await expect(page.locator("[data-testid^=cat-card-]")).toHaveCount(N)
  await expect(page.locator(".cat-chips, [data-testid^=cat-chip-]")).toHaveCount(0)
  // The intro tells what a tap does now: it opens the print page.
  await expect(page.getByText("Everything Tandu can print. Tap a page to open it.")).toBeVisible()
  await expect(card(page, 1).locator(".cat-num")).toHaveText("1")
  await expect(card(page, 21).locator(".cat-num")).toHaveText("21")
  await expect(card(page, 21).locator(".cat-card__name")).toHaveText("Number pyramids")
  await expect(card(page, 21).locator(".cat-card__level")).toHaveText("Medium")
  await expect(card(page, 1).locator(".cat-card__level")).toHaveCount(0)
  await expect(page.locator(".cat-group__title").first()).toHaveText("Handwriting")
})

test("thumbnails are drawn when they come near the screen", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await expect(card(page, 1).locator(".printable")).toHaveCount(1)
  await expect(card(page, N).locator(".printable")).toHaveCount(0)
  await card(page, N).scrollIntoViewIfNeeded()
  await expect(card(page, N).locator(".printable")).toHaveCount(1)
})

// A drawn page gets a mark (a JS property); the same node keeps it.
const markPage = (page, n: number) => card(page, n).locator(".printable").evaluate((el, v) => { (el as any).__mark = v }, n)
const hasMark = (page, n: number) => card(page, n).locator(".printable").evaluate((el) => (el as any).__mark ?? null)

test("a filter change keeps the drawn pages: they are not made again", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await expect(card(page, 1).locator(".printable")).toHaveCount(1)
  await markPage(page, 1)
  await page.getByTestId("cat-filter-play").click()
  await expect(card(page, 1)).toBeHidden()
  await page.getByTestId("cat-filter-worksheets").click()
  await expect(card(page, 1).locator(".printable")).toBeVisible()
  expect(await hasMark(page, 1)).toBe(1)
})

test("back on the print hub, the pages drawn before are used again", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await expect(card(page, 1).locator(".printable")).toHaveCount(1)
  await markPage(page, 1)
  await page.getByTestId("switch-play").click()
  await expect(page).toHaveURL(/\/play$/)
  await page.getByTestId("switch-print").click()
  await expect(card(page, 1).locator(".printable")).toHaveCount(1)
  expect(await hasMark(page, 1)).toBe(1)
})

test("thumbnails that come into view together are drawn one at a time, not in one block", async ({ page }) => {
  await english(page)
  await page.addInitScript(() => localStorage.setItem("tandu.catalogFilter", "play"))
  await page.goto("/print")
  await expect(card(page, MEMORY).locator(".printable")).toHaveCount(1)
  // For each new page, note the animation frame it came in. Pages that
  // come in the same frame block the screen together.
  await page.evaluate(() => {
    const w = window as any
    w.__frame = 0
    const tick = () => { w.__frame++; requestAnimationFrame(tick) }
    requestAnimationFrame(tick)
    w.__perFrame = {} as Record<number, number>
    new MutationObserver((records) => {
      for (const r of records) for (const nd of Array.from(r.addedNodes))
        if (nd instanceof Element && nd.matches(".printable")) w.__perFrame[w.__frame] = (w.__perFrame[w.__frame] ?? 0) + 1
    }).observe(document.querySelector(".cat-body")!, { childList: true, subtree: true })
  })
  await page.getByTestId("cat-filter-worksheets").click()
  await expect(card(page, 3).locator(".printable")).toHaveCount(1, { timeout: 20_000 })
  const perFrame: Record<string, number> = await page.evaluate(() => (window as any).__perFrame)
  const counts = Object.values(perFrame)
  expect(counts.reduce((x, y) => x + y, 0)).toBeGreaterThanOrEqual(3)
  expect(Math.max(...counts)).toBe(1)
})

test("a change of the language draws the pages again", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  const title = card(page, 1).locator(".printable__title")
  await expect(title).toHaveText("Handwriting — worksheet")
  await card(page, 24).scrollIntoViewIfNeeded()
  const word = card(page, 24).locator(".printable__body")
  await expect(word).toHaveCount(1)
  const before = await word.textContent()
  await page.locator(".corner-menu__toggle").click()
  await page.locator('.corner-menu__lang[aria-label="Polski"]').click()
  await expect(title).toHaveText("Pisanie po śladzie — karta do druku")
  await expect(card(page, 24).locator(".printable__body")).not.toHaveText(before!)
})

test("phone width: two cards in a row, no side scroll", async ({ page }) => {
  await english(page)
  await page.setViewportSize({ width: 375, height: 800 })
  await page.goto("/print")
  const a = (await card(page, 1).boundingBox())!
  const b = (await card(page, 2).boundingBox())!
  expect(Math.abs(a.y - b.y)).toBeLessThan(2)
  expect(b.x).toBeGreaterThan(a.x + a.width - 1)
  expect(b.x + b.width).toBeLessThanOrEqual(375)
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(375)
})

// ---------- the filter chips ----------

// Hidden groups stay in the page (their pages stay drawn): count the
// cards that show.
const shownCards = (page) => page.locator("[data-testid^=cat-card-]:visible")
const shownNumbers = (page) => shownCards(page).evaluateAll((cs) =>
  cs.map((c) => Number(c.getAttribute("data-testid")!.replace("cat-card-", ""))))
const range = (a: number, b: number) => Array.from({ length: b - a + 1 }, (_, i) => a + i)

test("three filter chips: To play with shows the 5 games with their own numbers", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await expect(page.getByTestId("cat-filter-all")).toHaveClass(/is-active/)
  await expect(page.getByTestId("cat-filter-all")).toHaveText("All")
  await expect(page.getByTestId("cat-filter-worksheets")).toHaveText("✏️ Worksheets")
  await expect(page.getByTestId("cat-filter-play")).toHaveText("✂️ To play with")
  // All: the games are last, under their own heading.
  expect(await shownNumbers(page)).toEqual(range(1, N))
  const head = page.getByTestId("cat-play-head")
  await expect(head).toHaveText("✂️ To play with")
  const headY = (await head.boundingBox())!.y
  expect(headY).toBeGreaterThan((await card(page, PAPER).boundingBox())!.y)
  expect(headY).toBeLessThan((await card(page, MEMORY).boundingBox())!.y)

  await page.getByTestId("cat-filter-play").click()
  await expect(page.getByTestId("cat-filter-play")).toHaveClass(/is-active/)
  await expect(page.getByTestId("cat-filter-all")).not.toHaveClass(/is-active/)
  await expect(shownCards(page)).toHaveCount(N - MEMORY + 1)
  expect(await shownNumbers(page)).toEqual(range(MEMORY, N))
  await expect(head).toBeHidden()
  // The cards keep their Open links.
  await expect(page.getByTestId(`cat-open-${MEMORY}`)).toHaveAttribute("href", "/print/memory/n12")

  await page.getByTestId("cat-filter-worksheets").click()
  await expect(shownCards(page)).toHaveCount(PAPER)
  expect(await shownNumbers(page)).toEqual(range(1, PAPER))
  await expect(head).toBeHidden()

  await page.getByTestId("cat-filter-all").click()
  await expect(shownCards(page)).toHaveCount(N)
  await expect(head).toBeVisible()
})

test("the filter choice survives a reload", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await page.getByTestId("cat-filter-play").click()
  await page.reload()
  await expect(page.getByTestId("cat-filter-play")).toHaveClass(/is-active/)
  await expect(shownCards(page)).toHaveCount(N - MEMORY + 1)
})

test("an unknown stored filter opens All", async ({ page }) => {
  await english(page)
  await page.addInitScript(() => localStorage.setItem("tandu.catalogFilter", "zz"))
  await page.goto("/print")
  await expect(page.getByTestId("cat-filter-all")).toHaveClass(/is-active/)
  await expect(page.locator("[data-testid^=cat-card-]")).toHaveCount(N)
})

// ---------- a tap opens the print page ----------

const books = (page) => page.evaluate(() => JSON.parse(localStorage.getItem("tandu.workbook.books") ?? "[]"))

test("a tap on a card opens its sheet panel with the recipe", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await card(page, 21).locator(".cat-thumb").click()
  await expect(page).toHaveURL(/\/print\/math-practice\/pyramids\.n20_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("cat-sheet")).toBeVisible()
  await expect(page.locator(".sb-zoom")).toHaveCount(0)
})

test("each card is a link to its sheet panel, with an Open sign", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await expect(page.getByTestId("cat-open-21")).toHaveAttribute("href", "/print/math-practice/pyramids.n20")
  await expect(page.getByTestId("cat-open-21")).toContainText("Open")
  await expect(page.getByTestId(`cat-open-${MEMORY}`)).toHaveAttribute("href", "/print/memory/n12")
  await expect(page.getByTestId(`cat-open-${PAPER}`)).toHaveAttribute("href", "/print/paper/hand.m")
  await expect(card(page, 21).locator(".cat-thumb")).toHaveCSS("cursor", "pointer")
  // The keyboard: Enter on the focused link opens the page.
  await page.getByTestId("cat-open-21").focus()
  await page.keyboard.press("Enter")
  await expect(page).toHaveURL(/\/print\/math-practice\/pyramids\.n20_[0-9A-Z]{4}$/)
})

test("Tic-tac-toe and Gomoku open the panel with their token and add to a workbook", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await expect(page.getByTestId(`cat-open-${TTT}`)).toHaveAttribute("href", "/print/tic-tac-toe/ttt.pp20.s10")
  await expect(page.getByTestId(`cat-open-${TTT + 1}`)).toHaveAttribute("href", "/print/tic-tac-toe/gomoku.pp20.s10")
  // Thumbnails are drawn when they come near the screen.
  await card(page, TTT + 1).scrollIntoViewIfNeeded()
  await expect(card(page, TTT).locator(".tts-board")).toHaveCount(20)
  await expect(card(page, TTT + 1).locator(".tts-board")).toHaveCount(2)
  // A tap opens the Gomoku panel with its recipe, and Add to book.
  await page.getByTestId(`cat-open-${TTT + 1}`).click()
  await expect(page).toHaveURL(/\/print\/tic-tac-toe\/gomoku\.pp20\.s10_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("ttt-game-gomoku")).toHaveClass(/is-active/)
  await expect(page.getByTestId("ttt-preview").locator(".tts-board")).toHaveCount(2)
  await expect(page.getByTestId("cat-add-go")).toBeVisible()
  // Memory has a panel but no workbook row: no Add to book.
  await page.goto("/print")
  await page.getByTestId(`cat-open-${MEMORY}`).click()
  await expect(page.getByTestId("mem-print")).toBeVisible()
  await expect(page.getByTestId("cat-add-go")).toHaveCount(0)
})

test("Battleships opens the panel with its token and adds to a workbook", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await expect(page.getByTestId(`cat-open-${BATTLESHIPS}`)).toHaveAttribute("href", "/print/battleships/s10.n10")
  // Thumbnails are drawn when they come near the screen.
  await card(page, BATTLESHIPS).scrollIntoViewIfNeeded()
  await expect(card(page, BATTLESHIPS).locator(".bss-page")).toHaveCount(1)
  await page.getByTestId(`cat-open-${BATTLESHIPS}`).click()
  await expect(page).toHaveURL(/\/print\/battleships\/s10\.n10_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("bs-board-10")).toHaveClass(/is-active/)
  await expect(page.getByTestId("cat-add-go")).toBeVisible()
})

test("Categories opens the panel with its token and has no workbook button", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await expect(page.getByTestId(`cat-open-${CATEGORIES}`)).toHaveAttribute("href", "/print/categories/basic.r3")
  await card(page, CATEGORIES).scrollIntoViewIfNeeded()
  await expect(card(page, CATEGORIES).locator(".cgs-row--total")).toHaveCount(1)
  await page.getByTestId(`cat-open-${CATEGORIES}`).click()
  await expect(page).toHaveURL(/\/print\/categories\/basic\.r3_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("cg-set-basic")).toHaveClass(/is-active/)
  await expect(page.getByTestId("cat-add-go")).toHaveCount(0)
})

// ---------- the book cart ----------

const MAZE_ROW = { s: "maze", c: 1, p: "s11.winding.few.pp4" }
const SUDOKU_ROW = { s: "sudoku", c: 1, p: "g4.shapes.easy.pp6" }
const PAPER_ROW = { s: "paper", c: 1, p: "lined.m" }

/** Saved books and the current book, before the first load only (a
  * reload keeps what the test changed). */
const seed = (page, saved: any[], current?: string) =>
  page.addInitScript(([b, c]) => {
    if (localStorage.getItem("tandu.test.seeded")) return
    localStorage.setItem("tandu.test.seeded", "1")
    localStorage.setItem("tandu.workbook.books", JSON.stringify(b))
    if (c) localStorage.setItem("tandu.catalogBook", c)
  }, [saved, current] as const)
const book = (id: string, name: string, rows: any[] = []) => ({ id, cover: true, name, emoji: "🦊", rows })
const currentBook = (page) => page.evaluate(() => localStorage.getItem("tandu.catalogBook"))
const addWindow = (page) => page.getByTestId("cat-sheet")
/** The page stepper of the Sudoku panel (card 8). */
const PAGES = "sudoku-pages"
/** The rows of a saved book without their print codes. */
const noCodes = (rows: any[]) => rows.map(({ k, ...r }) => r)
/** The text of a card badge that shows (screen readers get another text). */
const badge = (page, n: number) => page.getByTestId(`cat-badge-${n}`).locator("[aria-hidden=true]")

test("the panel shows the card's settings in the form and the preview; a changed setting and page count go into the book", async ({ page }) => {
  await english(page)
  await seed(page, [book("b1", "Ola", [MAZE_ROW])], "b1")
  await page.goto("/print")
  await expect(page.getByTestId("cat-bar-name")).toHaveText("Ola")
  await expect(page.getByTestId("cat-bar-count")).toHaveText("1 sheet · 1 page")
  await expect(page.getByTestId("cat-bar-count")).not.toHaveClass(/is-bumped/)
  await page.getByTestId("cat-open-8").click()
  const win = addWindow(page)
  await expect(win).toHaveAttribute("role", "dialog")
  await expect(win).toHaveAttribute("aria-modal", "true")
  await expect(win).toBeFocused()
  await expect(win.locator(".cat-dlg__title")).toContainText("Sudoku")
  await expect(win.locator(".cat-dlg__title")).toContainText("Shapes 4×4 · Easy")
  // The form and the preview start from the card's settings.
  await expect(win.getByTestId("sudoku-size-4")).toHaveClass(/is-active/)
  await expect(win.getByTestId("sudoku-preview").locator(".sudoku-print-board--4")).toHaveCount(6)
  await expect(win.getByTestId("cat-add-go")).toHaveText("Add to “Ola”")
  await expect(win.getByTestId(PAGES)).toContainText("1")
  await expect(stepperMinus(page, PAGES)).toBeDisabled()
  // A change of the settings and of the pages.
  await openSettings(page, "sudoku")
  await win.getByTestId("sudoku-size-9").click()
  await expect(win.getByTestId("sudoku-preview").locator(".sudoku-print-board--4")).toHaveCount(0)
  await stepperPlus(page, PAGES).click()
  await stepperPlus(page, PAGES).click()
  await expect(win.getByTestId(PAGES)).toContainText("3")
  await win.getByTestId("cat-add-go").click()
  await expect(addWindow(page)).toHaveCount(0)
  const saved = await books(page)
  expect(saved).toHaveLength(1)
  expect(saved[0].rows).toHaveLength(2)
  expect(noCodes(saved[0].rows)[0]).toEqual(MAZE_ROW)
  expect(saved[0].rows[1].s).toBe("sudoku")
  expect(saved[0].rows[1].c).toBe(3)
  expect(saved[0].rows[1].p).toMatch(/^g9\./)
  // The bar count changes, with a highlight.
  await expect(page.getByTestId("cat-bar-count")).toHaveText("2 sheets · 4 pages")
  await expect(page.getByTestId("cat-bar-count")).toHaveClass(/is-bumped/)
  // A row with changed settings does not count for the card.
  await expect(page.getByTestId("cat-badge-8")).toHaveCount(0)
  // The focus is back on the card.
  await expect(page.getByTestId("cat-open-8")).toBeFocused()
})

test("the first add makes a new book that becomes the current book; it is kept after a reload; card badges", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await expect(page.getByTestId("cat-bar-name")).toHaveText("No book yet")
  await expect(page.getByTestId("cat-bar-open")).toHaveCount(0)
  await expect(page.getByTestId("cat-badge-21")).toHaveCount(0)
  // The keyboard opens the panel.
  await page.getByTestId("cat-open-21").focus()
  await page.keyboard.press("Enter")
  await expect(addWindow(page)).toContainText("Number pyramids")
  await expect(page.getByTestId("cat-add-go")).toHaveText("Add to a new book")
  await page.getByTestId("cat-add-go").click()
  await expect(addWindow(page)).toHaveCount(0)
  let saved = await books(page)
  expect(saved).toHaveLength(1)
  expect(noCodes(saved[0].rows)).toEqual([{ s: "math", c: 1, p: "pyramids.n20" }])
  expect(await currentBook(page)).toBe(saved[0].id)
  await expect(page.getByTestId("cat-bar-name")).toHaveText("Untitled")
  await expect(page.getByTestId("cat-bar-count")).toHaveText("1 sheet · 1 page")
  await expect(badge(page, 21)).toHaveText("✓ in book")
  // The second add goes to the same book.
  await page.getByTestId("cat-open-21").click()
  await expect(page.getByTestId("cat-add-go")).toHaveText("Add to “Untitled”")
  await page.getByTestId("cat-add-go").click()
  await expect(badge(page, 21)).toHaveText("✓ ×2")
  await expect(page.getByTestId("cat-badge-21").locator(".visually-hidden")).toHaveText("in book ×2")
  saved = await books(page)
  expect(saved).toHaveLength(1)
  expect(saved[0].rows).toHaveLength(2)
  // Other cards of the same kind have no badge.
  await expect(page.getByTestId("cat-badge-20")).toHaveCount(0)
  await page.reload()
  await expect(page.getByTestId("cat-bar-name")).toHaveText("Untitled")
  await expect(page.getByTestId("cat-bar-count")).toHaveText("2 sheets · 2 pages")
  await expect(badge(page, 21)).toHaveText("✓ ×2")
  await page.getByTestId("cat-bar-open").click()
  await expect(page).toHaveURL(new RegExp(`/workbook/${saved[0].id}$`))
  await expect(page.getByTestId("wbk-row-summary")).toHaveCount(2)
})

test("a deleted current book gives no book; the next add makes a new book", async ({ page }) => {
  await english(page)
  await seed(page, [book("b1", "Ola", [SUDOKU_ROW])], "gone")
  await page.goto("/print")
  await expect(page.getByTestId("cat-bar-name")).toHaveText("No book yet")
  await expect(page.getByTestId("cat-badge-8")).toHaveCount(0)
  await page.getByTestId("cat-open-8").click()
  await expect(page.getByTestId("cat-add-go")).toHaveText("Add to a new book")
  await page.getByTestId("cat-add-go").click()
  const saved = await books(page)
  expect(saved.map((b) => b.id)[0]).toBe("b1")
  expect(saved).toHaveLength(2)
  expect(noCodes(saved[1].rows)).toEqual([SUDOKU_ROW])
  expect(await currentBook(page)).toBe(saved[1].id)
  await expect(badge(page, 8)).toHaveText("✓ in book")
})

test("change book: from the bar, and from the panel to a new book", async ({ page }) => {
  await english(page)
  await seed(page, [book("b1", "Ola", [SUDOKU_ROW]), book("b2", "Tom")], "b1")
  await page.goto("/print")
  await expect(badge(page, 8)).toHaveText("✓ in book")
  await page.getByTestId("cat-bar-change").click()
  const chooser = page.getByTestId("cat-books")
  await expect(chooser).toBeFocused()
  await expect(page.getByTestId("cat-book-b1")).toHaveAttribute("aria-pressed", "true")
  await expect(page.getByTestId("cat-book-b2")).toHaveAttribute("aria-pressed", "false")
  await expect(page.getByTestId("cat-book-b1")).toContainText("1 sheet · 1 page")
  await page.getByTestId("cat-book-b2").click()
  await expect(chooser).toHaveCount(0)
  await expect(page.getByTestId("cat-bar-name")).toHaveText("Tom")
  expect(await currentBook(page)).toBe("b2")
  // Tom's book has no Sudoku.
  await expect(page.getByTestId("cat-badge-8")).toHaveCount(0)
  // In the panel: the choice opens over the panel, which stays.
  await page.getByTestId("cat-open-8").click()
  await stepperPlus(page, PAGES).click()
  await page.getByTestId("cat-add-change").click()
  await expect(chooser).toBeVisible()
  await page.getByTestId("cat-new-book").click()
  await expect(chooser).toHaveCount(0)
  await expect(addWindow(page)).toBeVisible()
  await expect(page.getByTestId(PAGES)).toContainText("2")
  await expect(page.getByTestId("cat-add-go")).toHaveText("Add to “Untitled”")
  await page.getByTestId("cat-add-go").click()
  const saved = await books(page)
  expect(saved).toHaveLength(3)
  expect(noCodes(saved[2].rows)).toEqual([{ ...SUDOKU_ROW, c: 2 }])
  expect(saved[1].rows).toEqual([])
  expect(await currentBook(page)).toBe(saved[2].id)
  await expect(page.getByTestId("cat-bar-name")).toHaveText("Untitled")
})

test("Esc, the close button and a tap outside close the panel without a change", async ({ page }) => {
  await english(page)
  await seed(page, [book("b1", "Ola", [MAZE_ROW])], "b1")
  await page.goto("/print")
  const before = await books(page)
  await page.getByTestId("cat-open-8").click()
  await stepperPlus(page, PAGES).click()
  await page.keyboard.press("Escape")
  await expect(addWindow(page)).toHaveCount(0)
  await expect(page.getByTestId("cat-open-8")).toBeFocused()
  await page.getByTestId("cat-open-8").click()
  // A new panel starts again from the card: one page.
  await expect(page.getByTestId(PAGES)).toContainText("1")
  await page.getByTestId("cat-sheet-close").click()
  await expect(addWindow(page)).toHaveCount(0)
  await page.getByTestId("cat-open-8").click()
  await page.mouse.click(5, 5)
  await expect(addWindow(page)).toHaveCount(0)
  // Esc on the enlarged preview closes only the page.
  await page.getByTestId("cat-open-8").click()
  await addWindow(page).getByTestId("sudoku-preview").locator(".sb-preview").first().click()
  await expect(page.locator(".sb-zoom")).toHaveCount(1)
  await page.keyboard.press("Escape")
  await expect(page.locator(".sb-zoom")).toHaveCount(0)
  await expect(addWindow(page)).toBeVisible()
  await page.keyboard.press("Escape")
  await expect(addWindow(page)).toHaveCount(0)
  expect(await books(page)).toEqual(before)
  await expect(page.getByTestId("cat-bar-count")).not.toHaveClass(/is-bumped/)
})

test("the list shows the rows with summaries; the page stepper and remove change the book, and the workbook shows it", async ({ page }) => {
  await english(page)
  await seed(page, [book("b1", "Ola", [SUDOKU_ROW, { ...MAZE_ROW, c: 2 }, PAPER_ROW])], "b1")
  await page.goto("/print")
  await expect(badge(page, 8)).toHaveText("✓ in book")
  await page.getByTestId("cat-bar-main").click()
  const list = page.getByTestId("cat-list")
  await expect(list).toBeFocused()
  await expect(list.locator(".cat-dlg__title")).toContainText("🦊")
  await expect(page.getByTestId("cat-list-name")).toHaveValue("Ola")
  await expect(list.locator(".cat-list__row")).toHaveCount(3)
  await expect(page.getByTestId("cat-list-row-0")).toContainText("Sudoku")
  await expect(page.getByTestId("cat-list-summary-0")).toHaveText("Easy")
  await expect(page.getByTestId("cat-list-row-2")).toContainText("Paper")
  await expect(page.getByTestId("cat-list-summary-2")).toHaveText("Lined · Medium")
  await expect(page.getByTestId("cat-list-total")).toHaveText("4 pages")
  // + on the Sudoku row.
  await stepperPlus(page, "cat-list-pages-0").click()
  await expect(page.getByTestId("cat-list-pages-0")).toContainText("2")
  await expect(page.getByTestId("cat-list-total")).toHaveText("5 pages")
  await expect(page.getByTestId("cat-bar-count")).toHaveText("3 sheets · 5 pages")
  // − at one removes the Paper row.
  await stepperMinus(page, "cat-list-pages-2").click()
  await expect(list.locator(".cat-list__row")).toHaveCount(2)
  // Remove takes out the Sudoku row; the card badge goes.
  await page.getByTestId("cat-list-remove-0").click()
  await expect(list.locator(".cat-list__row")).toHaveCount(1)
  await expect(page.getByTestId("cat-list-row-0")).toContainText("Maze")
  await expect(page.getByTestId("cat-list-total")).toHaveText("2 pages")
  await expect(page.getByTestId("cat-badge-8")).toHaveCount(0)
  expect(noCodes((await books(page))[0].rows)).toEqual([{ ...MAZE_ROW, c: 2 }])
  await page.getByTestId("cat-list-open").click()
  await expect(page).toHaveURL(/\/workbook\/b1$/)
  await expect(page.locator(".cat-dlg")).toHaveCount(0)
  await expect(page.getByTestId("wbk-row-summary")).toHaveCount(1)
})

test("the list of an empty book says how to add sheets; Esc and a tap outside close it", async ({ page }) => {
  await english(page)
  await seed(page, [book("b1", "Ola")], "b1")
  await page.goto("/print")
  await expect(page.getByTestId("cat-bar-count")).toHaveText("0 sheets · 0 pages")
  await page.getByTestId("cat-bar-main").click()
  await expect(page.getByTestId("cat-list-empty")).toBeVisible()
  await expect(page.getByTestId("cat-list-total")).toHaveText("0 pages")
  await page.keyboard.press("Escape")
  await expect(page.getByTestId("cat-list")).toHaveCount(0)
  await expect(page.getByTestId("cat-bar-main")).toBeFocused()
  await page.getByTestId("cat-bar-main").click()
  await page.mouse.click(5, 5)
  await expect(page.getByTestId("cat-list")).toHaveCount(0)
})

test("with no book, a tap on the bar opens the choice of book", async ({ page }) => {
  await english(page)
  await seed(page, [book("b1", "Ola")])
  await page.goto("/print")
  await expect(page.getByTestId("cat-bar-change")).toHaveText("Choose a book")
  await page.getByTestId("cat-bar-main").click()
  await page.getByTestId("cat-book-b1").click()
  await expect(page.getByTestId("cat-bar-name")).toHaveText("Ola")
  await expect(page.getByTestId("cat-bar-change")).toHaveText("Change book")
})

test("the bar does not cover the last cards; phone width: it fits, and Change book is in the list", async ({ page }) => {
  await english(page)
  await seed(page, [book("b1", "A book with a long name for the bar", [SUDOKU_ROW])], "b1")
  for (const width of [1280, 390]) {
    await page.setViewportSize({ width, height: 800 })
    await page.goto("/print")
    await page.evaluate(() => window.scrollTo(0, document.documentElement.scrollHeight))
    const bar = (await page.getByTestId("cat-bar").locator(".cat-bar__inner").boundingBox())!
    const last = (await card(page, N).boundingBox())!
    expect(last.y + last.height).toBeLessThanOrEqual(bar.y)
    expect(bar.x).toBeGreaterThanOrEqual(0)
    expect(bar.x + bar.width).toBeLessThanOrEqual(width)
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(width)
  }
  // On a phone the bar has the book and Open book; Change book is in the list.
  await expect(page.getByTestId("cat-bar-change")).toBeHidden()
  await expect(page.getByTestId("cat-bar-open")).toBeVisible()
  await page.getByTestId("cat-bar-main").click()
  await page.getByTestId("cat-list-change").click()
  await expect(page.getByTestId("cat-books")).toBeVisible()
  await page.getByTestId("cat-new-book").click()
  await expect(page.getByTestId("cat-list-empty")).toBeVisible()
})

test("rename: New book from the bar opens the list with the name field ready", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await page.getByTestId("cat-bar-main").click()
  await page.getByTestId("cat-new-book").click()
  await expect(page.getByTestId("cat-books")).toHaveCount(0)
  const name = page.getByTestId("cat-list-name")
  await expect(name).toBeFocused()
  await expect(name).toHaveValue("")
  await expect(name).toHaveAttribute("placeholder", "Book name")
  await page.keyboard.type("Summer")
  await expect(page.getByTestId("cat-bar-name")).toHaveText("Summer")
  expect((await books(page))[0].name).toBe("Summer")
  // Enter leaves the field; the list stays open.
  await page.keyboard.press("Enter")
  await expect(name).not.toBeFocused()
  await expect(page.getByTestId("cat-list")).toBeVisible()
  await page.keyboard.press("Escape")
  await expect(page.getByTestId("cat-list")).toHaveCount(0)
  await page.reload()
  await expect(page.getByTestId("cat-bar-name")).toHaveText("Summer")
})

test("rename: a named book's list has its name in the field, without the focus; a change saves and shows in the workbook", async ({ page }) => {
  await english(page)
  await seed(page, [book("b1", "Ola", [SUDOKU_ROW])], "b1")
  await page.goto("/print")
  await page.getByTestId("cat-bar-main").click()
  const name = page.getByTestId("cat-list-name")
  await expect(name).toHaveValue("Ola")
  await expect(name).not.toBeFocused()
  await name.fill("Ola's trip")
  await expect(page.getByTestId("cat-bar-name")).toHaveText("Ola's trip")
  await page.getByTestId("cat-list-open").click()
  await expect(page).toHaveURL(/\/workbook\/b1$/)
  await expect(page.locator(".wbk-name-input")).toHaveValue("Ola's trip")
})

test("rename: with no book, the panel asks for the name of the new book", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await page.getByTestId("cat-open-8").click()
  const name = page.getByTestId("cat-add-name")
  await expect(name).toBeVisible()
  // The settings form keeps the focus: the name is not required.
  await expect(name).not.toBeFocused()
  await name.fill("Tom")
  await expect(page.getByTestId("cat-add-go")).toHaveText("Add to “Tom”")
  await name.press("Enter")
  await expect(addWindow(page)).toHaveCount(0)
  const saved = await books(page)
  expect(saved).toHaveLength(1)
  expect(saved[0].name).toBe("Tom")
  expect(noCodes(saved[0].rows)).toEqual([SUDOKU_ROW])
  await expect(page.getByTestId("cat-bar-name")).toHaveText("Tom")
  // The book has a name now: the next panel has no name field.
  await page.getByTestId("cat-open-8").click()
  await expect(page.getByTestId("cat-add-go")).toHaveText("Add to “Tom”")
  await expect(page.getByTestId("cat-add-name")).toHaveCount(0)
})

test("rename: an untitled current book gets its name in the panel; the field stays while you type", async ({ page }) => {
  await english(page)
  await seed(page, [book("b1", "", [MAZE_ROW])], "b1")
  await page.goto("/print")
  await expect(page.getByTestId("cat-bar-name")).toHaveText("Untitled")
  await page.getByTestId("cat-open-8").click()
  const name = page.getByTestId("cat-add-name")
  await expect(page.getByTestId("cat-add-go")).toHaveText("Add to “Untitled”")
  await name.pressSequentially("Ada")
  await expect(name).toHaveValue("Ada")
  await expect(name).toBeFocused()
  await expect(page.getByTestId("cat-add-go")).toHaveText("Add to “Ada”")
  await expect(page.getByTestId("cat-bar-name")).toHaveText("Ada")
  // Close without an add: the name stays, no row is added.
  await page.keyboard.press("Escape")
  const saved = await books(page)
  expect(saved[0].name).toBe("Ada")
  expect(noCodes(saved[0].rows)).toEqual([MAZE_ROW])
})

test("nothing of the cart prints: no bar, no badge on the printed catalog; with a panel, only its sheet prints", async ({ page }) => {
  await english(page)
  await seed(page, [book("b1", "Ola", [SUDOKU_ROW])], "b1")
  await page.goto("/print")
  await expect(page.getByTestId("cat-badge-8")).toBeVisible()
  await page.getByTestId("cat-open-8").click()
  await startPrinting(page)
  await page.emulateMedia({ media: "print" })
  await expect(page.getByTestId("cat-bar")).toBeHidden()
  await expect(addWindow(page)).toBeHidden()
  await expect(page.locator(".print-only .sudoku-print-sheet")).toHaveCount(1)
  await expect(page.locator(".cat-print-page")).toHaveCount(0)
  // Without a panel, the catalog prints.
  await page.emulateMedia({ media: "screen" })
  await page.keyboard.press("Escape")
  await expect(addWindow(page)).toHaveCount(0)
  await page.evaluate(() => window.dispatchEvent(new Event("afterprint")))
  await startPrinting(page)
  await page.emulateMedia({ media: "print" })
  await expect(page.locator(".cat-print-page").first()).toBeVisible()
  await expect(page.locator(".print-only .cat-badge, .print-only .cat-add, .print-only .cat-bar")).toHaveCount(0)
})

// ---------- print ----------

test("black and white: the printed cell icons use the mono picture font", async ({ page }) => {
  await english(page)
  await page.addInitScript(() => localStorage.setItem("tandu.printBw", "true"))
  await page.goto("/print")
  await printCatalog(page)
  await printA4(page)
  const glyph = page.locator(".print-only .cat-cell__glyph").first()
  expect(await glyph.evaluate((el) => getComputedStyle(el).fontFamily)).toContain("Tandu Pictures Mono")
})

test("a printed cell names the activity and the kind of page", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await printCatalog(page)
  const cells = page.locator(".print-only .cat-cell")
  const label = async (i: number) => [
    (await cells.nth(i).locator(".cat-cell__activity").textContent())!.trim(),
    (await cells.nth(i).locator(".cat-cell__kind").textContent())!.trim(),
  ]
  expect(await label(0)).toEqual(["✍️Handwriting", "Small letters"])
  const all = await Promise.all(Array.from({ length: await cells.count() }, (_, i) => label(i)))
  expect(all.some(([a, k]) => a.endsWith("Maze") && k.startsWith("Circle"))).toBe(true)
  // No repeat when the page has the activity's own name.
  const battleships = all.find(([a]) => a.endsWith("Battleships"))!
  expect(battleships[1]).toBe("")
})

/** The printed pages: the cell numbers on each page. */
const printedNumbers = (page) => page.locator(".print-only .cat-print-page").evaluateAll((ps) =>
  ps.map((p) => Array.from(p.querySelectorAll(".cat-cell .cat-num")).map((n) => Number(n.textContent))))

/** Every printed page fits the A4 page inside the margins. */
async function pagesFit(page, n: number) {
  const pages = page.locator(".print-only .cat-print-page")
  await expect(pages).toHaveCount(n)
  await printA4(page)
  for (let i = 0; i < n; i++) {
    const box = (await pages.nth(i).boundingBox())!
    expect(mm(box.height)).toBeLessThanOrEqual(277)
    expect(mm(box.width)).toBeLessThanOrEqual(190.5)
  }
  // The real print: no empty page and no cell cut across pages.
  const pdf = (await page.pdf({ format: "A4" })).toString("latin1")
  expect(pdf.match(/\/Type\s*\/Page[^s]/g)?.length).toBe(n)
}

test("printing under All: 9 examples per page, the games last under their heading, every page fits", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await printCatalog(page)
  const pages = page.locator(".print-only .cat-print-page")
  await expect(pages).toHaveCount(6)
  const printed = await printedNumbers(page)
  expect(printed.map((p) => p.length)).toEqual([9, 9, 9, 8, 9, 2])
  expect(printed.flat()).toEqual(range(1, N))
  await expect(page.locator(".print-only .cat-cell .printable")).toHaveCount(N)
  await expect(page.locator(".print-only .cat-print__title")).toHaveCount(1)
  await expect(pages.first().locator(".cat-print__title")).toHaveText("What would you like to print?")
  await expect(pages.first().locator(".cat-cell__name").first()).toContainText("Small letters")
  // The heading is on paper too, once, before the first game.
  const head = page.getByTestId("cat-print-play-head")
  await expect(head).toHaveCount(1)
  await expect(pages.nth(4).getByTestId("cat-print-play-head")).toHaveText("✂️ To play with")
  await printA4(page)
  for (const id of ["cat-print", "cat-card-1"]) await expect(page.getByTestId(id)).toBeHidden()
  const headY = (await head.boundingBox())!.y
  const firstGame = page.locator(".print-only .cat-cell").filter({ has: page.locator(".cat-num", { hasText: new RegExp(`^${MEMORY}$`) }) })
  expect(headY).toBeLessThan((await firstGame.boundingBox())!.y)
  // Last: the PDF print ends the print (afterprint) and removes the pages.
  await pagesFit(page, 6)
})

test("printing under To play with: only the games, 9 on the first page", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await page.getByTestId("cat-filter-play").click()
  await printCatalog(page)
  expect(await printedNumbers(page)).toEqual([range(MEMORY, MEMORY + 8), range(MEMORY + 9, N)])
  await expect(page.locator(".print-only .cat-print__title")).toHaveCount(1)
  await expect(page.getByTestId("cat-print-play-head")).toHaveCount(0)
  await pagesFit(page, 2)
})

test("printing under Worksheets: 35 examples on 4 pages", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await page.getByTestId("cat-filter-worksheets").click()
  await printCatalog(page)
  const printed = await printedNumbers(page)
  expect(printed.map((p) => p.length)).toEqual([9, 9, 9, 8])
  expect(printed.flat()).toEqual(range(1, PAPER))
  await expect(page.getByTestId("cat-print-play-head")).toHaveCount(0)
  await pagesFit(page, 4)
})

test("the catalog is the same after a reload", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await startPrinting(page)
  const printed = page.locator(".print-only")
  await expect(printed.locator(".cat-cell .printable")).toHaveCount(N)
  const before = await printed.textContent()
  await page.reload()
  await startPrinting(page)
  await expect(printed.locator(".cat-cell .printable")).toHaveCount(N)
  expect(await printed.textContent()).toEqual(before)
})

// ---------- links ----------

test("desktop width: three cards in a row", async ({ page }) => {
  await english(page)
  await page.setViewportSize({ width: 1280, height: 900 })
  await page.goto("/print")
  const ys = []
  for (const n of [18, 19, 20, 21]) ys.push((await card(page, n).boundingBox())!.y)
  expect(ys[1]).toBeCloseTo(ys[0], 0)
  expect(ys[2]).toBeCloseTo(ys[0], 0)
  expect(ys[3]).toBeGreaterThan(ys[0] + 100)
})

// ---------- review fixes ----------

test("the print dialog does not build the print pages a second time", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await printCatalog(page)
  const first = page.locator(".print-only .cat-print-page").first()
  await expect(first).toBeAttached()
  await first.evaluate((el) => el.setAttribute("data-mark", "1"))
  // window.print fires beforeprint after the image wait.
  await page.evaluate(() => window.dispatchEvent(new Event("beforeprint")))
  await expect(page.locator(".print-only .cat-print-page[data-mark]")).toHaveCount(1)
})

test("the Dot-to-Dot example is drawn after the picture font, so it is the same everywhere", async ({ page }) => {
  await english(page)
  // A slow picture font: the first screen comes before it.
  await page.route("**/pictures-color.woff2", async (route) => {
    // Under the 2.5 s limit of the app, after which it draws anyway.
    await new Promise((r) => setTimeout(r, 1500))
    await route.continue()
  })
  await page.goto("/print", { waitUntil: "commit" })
  const thumb = card(page, 3).locator(".dts-board")
  await expect(thumb).toHaveCount(1, { timeout: 20_000 })
  // The picture and the dot places (the image layer has a data URL that can differ in bytes).
  const look = (els) => els.map((e) => e.getAttribute("data-emoji") + " " +
    Array.from(e.querySelectorAll("circle.dts-mark")).map((c) => `${c.getAttribute("cx")},${c.getAttribute("cy")}`).join(" "))
  const shown = await thumb.evaluateAll(look)
  await expect.poll(() => page.evaluate(() => document.fonts.check('16px "Tandu Pictures"', "🐶")), { timeout: 10_000 }).toBe(true)
  await startPrinting(page)
  const big = page.locator(".print-only .cat-cell").nth(2).locator(".dts-board")
  await expect(big).toHaveCount(1, { timeout: 20_000 })
  expect(await big.evaluateAll(look)).toEqual(shown)
})

test("Dot-to-Dot has numbers and a scene", async ({ page }) => {
  test.setTimeout(120_000)
  await english(page)
  await page.goto("/print")
  await expect(card(page, 3).locator(".cat-card__name")).toHaveText("Numbers")
  await expect(card(page, 4).locator(".cat-card__name")).toHaveText("Scene")
  await expect(card(page, 4).locator(".cat-card__level")).toHaveText("Hard")
  await expect(card(page, 4).locator(".dts-scene")).toHaveCount(1, { timeout: 60_000 })
  await expect(card(page, 4).locator(".dts-num").first()).toHaveText("1")
  await card(page, 4).locator(".cat-thumb").click()
  await expect(page).toHaveURL(/\/print\/dot-to-dot\/d45\.scene_[0-9A-Z]{4}$/)
})

test("the number circle does not cover the page, on the screen and on paper", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  const apart = (a, b) => a.x + a.width <= b.x + 0.5 || b.x + b.width <= a.x + 0.5 || a.y + a.height <= b.y + 0.5 || b.y + b.height <= a.y + 0.5
  for (const n of [1, 2]) {
    const num = (await card(page, n).locator(".cat-num").boundingBox())!
    const thumb = (await card(page, n).locator(".cat-thumb").boundingBox())!
    expect(apart(num, thumb), `card ${n}`).toBe(true)
  }
  await startPrinting(page)
  await printA4(page)
  const cell = page.locator(".print-only .cat-cell").first()
  const num = (await cell.locator(".cat-num").boundingBox())!
  const thumb = (await cell.locator(".cat-thumb").boundingBox())!
  expect(apart(num, thumb)).toBe(true)
  expect(num.height).toBeGreaterThanOrEqual(30) // about 8 mm: easy to read
})

// ---------- user review: nothing runs past the page ----------

/** The elements in each page that run past the left or right edge of the
  * page box (a thumbnail page is 190 mm wide, zoomed). The content of an
  * SVG is not checked: the SVG clips it to its own box. */
const overflowing = (pages) => pages.evaluateAll((els) =>
  els.flatMap((pg, i) => {
    const box = pg.getBoundingClientRect()
    return Array.from(pg.querySelectorAll("*"))
      .filter((c) => !c.parentElement?.closest("svg"))
      .filter((c) => { const r = c.getBoundingClientRect(); return r.width > 0 && (r.left < box.left - 1 || r.right > box.right + 1) })
      .slice(0, 3)
      .map((c) => { const r = c.getBoundingClientRect(); return `${i + 1}: ${c.tagName}.${c.getAttribute("class")} ${Math.round(box.left - r.left)}/${Math.round(r.right - box.right)}px` })
  }))

test("no thumbnail runs past its page, on the screen and on paper", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  for (let n = 1; n <= N; n++) {
    await card(page, n).scrollIntoViewIfNeeded()
    await expect(card(page, n).locator(".printable")).toHaveCount(1, { timeout: 20_000 })
  }
  expect(await overflowing(page.locator(".cat-card .cat-thumb__page"))).toEqual([])
  await startPrinting(page)
  await printA4(page)
  await expect(page.locator(".print-only .cat-cell .printable")).toHaveCount(N)
  expect(await overflowing(page.locator(".print-only .cat-thumb__page"))).toEqual([])
})

test("paper fits a narrower frame and keeps 10 mm lines and 5 mm squares", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await card(page, SQUARED).scrollIntoViewIfNeeded()
  const squared = card(page, SQUARED).locator(".wbk-paper--squared")
  await expect(squared).toBeVisible()
  // A frame 120 mm wide.
  await squared.evaluate((el) => { (el.parentElement as HTMLElement).style.width = "120mm" })
  const geometry = await squared.evaluate((el) => {
    const box = el.getBoundingClientRect()
    const z = box.width / el.offsetWidth // the thumbnail zoom
    const mm = (px) => px / z / (96 / 25.4)
    const lines = Array.from(el.querySelectorAll("line")).map((l) => l.getBoundingClientRect())
    const across = lines.filter((r) => r.height < 1).map((r) => r.top).sort((a, b) => a - b)
    // The lines across end at the frame; the SVG clips the lines down that are past it.
    const svgBox = el.querySelector("svg")!.getBoundingClientRect()
    const acrossRight = Math.max(...lines.filter((r) => r.height < 1).map((r) => r.right))
    return { width: mm(box.width), right: Math.max(acrossRight, svgBox.right) - box.right, step: mm(across[1] - across[0]),
      clips: getComputedStyle(el.querySelector("svg")!).overflow }
  })
  expect(geometry.width).toBeCloseTo(120, 0)
  expect(geometry.right).toBeLessThanOrEqual(1)
  expect(geometry.step).toBeCloseTo(5, 1)
  expect(geometry.clips).toBe("hidden")
})

/** At the moment of window.print: the size (mm) of each printed paper
  * sheet and the step (mm) of its lines across. */
const capturePaperAtPrint = (page) => page.addInitScript(() => {
  window.print = () => {
    const mm = (px) => px / (96 / 25.4)
    ;(window as any).__paper = Array.from(document.querySelectorAll(".print-only .wbk-paper")).map((el) => {
      const r = el.getBoundingClientRect()
      const ys = Array.from(el.querySelectorAll("line")).map((l) => l.getBoundingClientRect()).filter((b) => b.height < 1).map((b) => b.top).sort((a, b) => a - b)
      return { kind: el.className, w: Math.round(mm(r.width)), h: Math.round(mm(r.height)), step: ys.length > 1 ? Math.round(mm(ys[1] - ys[0]) * 10) / 10 : 0 }
    })
  }
})

test("the Paper tool and the workbook still print paper at full size", async ({ page }) => {
  await english(page)
  await capturePaperAtPrint(page)
  await page.setViewportSize({ width: 794, height: 1123 })
  await page.emulateMedia({ media: "print" })
  await page.goto("/tool/paper/squared.s")
  // Print media hides the buttons: send the click event directly.
  await page.getByTestId("paper-print").dispatchEvent("click")
  await expect.poll(() => page.evaluate(() => (window as any).__paper)).toEqual([{ kind: "wbk-paper wbk-paper--squared", w: 190, h: 235, step: 5 }])
  await page.evaluate(() => localStorage.setItem("tandu.workbook.books", JSON.stringify([
    { id: "p1", cover: false, name: "P", emoji: "🦊", rows: [{ s: "paper-lined", c: 1 }] },
  ])))
  await page.goto("/workbook/p1")
  await page.locator(".wbk-print-btn").dispatchEvent("click")
  await page.getByTestId("wbk-print-go").dispatchEvent("click")
  await expect.poll(() => page.evaluate(() => (window as any).__paper)).toEqual([{ kind: "wbk-paper wbk-paper--lined", w: 190, h: 235, step: 10 }])
})
