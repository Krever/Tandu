import { test, expect } from "@playwright/test"
import { guardConsole, openSettings, printA4, startPrinting, stepperPlus } from "./helpers"

// The Word Search print page is a sheet builder: presets fill a form, a
// live preview shows the page, and the print matches the preview.

guardConsole(test, expect)

const cells = (grid) => grid.locator(".word-search-print-cell").allTextContents()
const words = (scope) => scope.locator(".word-search-print-list li").allTextContents()

test("presets fill the form, the preview follows, print matches it", async ({ page }) => {
  await page.goto("/activity/word-search/print")
  const preview = page.getByTestId("ws-preview")
  const grids = preview.locator(".word-search-print-grid")
  // Easy: four 8×8 grids.
  await expect(grids).toHaveCount(4)
  expect(await cells(grids.first())).toHaveLength(64)
  await page.getByTestId("ws-preset-hard").click()
  await expect(grids).toHaveCount(1)
  expect(await cells(grids.first())).toHaveLength(169)
  await expect(page).toHaveURL(/\/print\/word-search\/pp1\.s13\.w10\.diag\.back_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("ws-diagonal")).toHaveClass(/is-active/)
  await expect(page.getByTestId("ws-backwards")).toHaveClass(/is-active/)
  // The print copies are the preview (same seed).
  await startPrinting(page)
  expect(await cells(page.locator(".print-only .word-search-print-grid").first())).toEqual(await cells(grids.first()))
  await printA4(page)
  await page.screenshot({ path: "/tmp/word-search-print-hard.png", fullPage: true })
})

test("the size limit follows puzzles per page", async ({ page }) => {
  await page.goto("/activity/word-search/print")
  await openSettings(page, "ws")
  await page.getByTestId("ws-per-page-1").click()
  for (let i = 8; i < 15; i++) await stepperPlus(page, "ws-size").click()
  await expect(page.getByTestId("ws-size")).toContainText("15")
  await page.getByTestId("ws-per-page-4").click()
  await expect(page.getByTestId("ws-size")).toContainText("12")
  await expect(stepperPlus(page, "ws-size")).toBeDisabled()
})

test("the URL recipe is read back", async ({ page }) => {
  await page.goto("/activity/word-search/print/pp2.s10.w9.diag.ans.p2")
  await expect(page.getByTestId("ws-per-page-2")).toHaveClass(/is-active/)
  await expect(page.getByTestId("ws-diagonal")).toHaveClass(/is-active/)
  await expect(page.getByTestId("ws-backwards")).not.toHaveClass(/is-active/)
  await expect(page.getByTestId("ws-answers")).toHaveAttribute("aria-pressed", "true")
  // Two puzzle pages and one answer page.
  await expect(page.getByTestId("ws-preview").locator(".sb-page")).toHaveCount(3)
})

test("answers: off by default; on adds an answer page with every word marked", async ({ page }) => {
  await page.goto("/activity/word-search/print")
  const preview = page.getByTestId("ws-preview")
  await expect(preview.locator(".sb-page")).toHaveCount(1)
  await openSettings(page, "ws")
  await page.getByTestId("ws-answers").click()
  await expect(preview.locator(".sb-page")).toHaveCount(2)
  const puzzles = page.getByTestId("ws-page-0")
  const first = await cells(puzzles.locator(".word-search-print-grid").first())
  const firstWords = await words(puzzles.locator(".word-search-print-board").first())
  const answers = page.getByTestId("ws-page-1").locator(".sb-answer")
  await expect(answers).toHaveCount(4)
  await expect(answers.first().locator(".sb-answer__label")).toHaveText("1·1")
  // The same grid, with one mark for each word.
  expect(await cells(answers.first())).toEqual(first)
  await expect(answers.first().locator(".ws-answer__mark")).toHaveCount(firstWords.length)
})

test("pages with answers print the puzzle pages and the answer page", async ({ page }) => {
  await page.goto("/activity/word-search/print")
  await openSettings(page, "ws")
  await page.getByTestId("ws-answers").click()
  await stepperPlus(page, "ws-pages").click()
  await expect(page.getByTestId("ws-preview").locator(".sb-page")).toHaveCount(3)
  await startPrinting(page)
  await expect(page.locator(".print-only .word-search-print-sheet")).toHaveCount(2)
  await expect(page.locator(".print-only .sb-answer")).toHaveCount(8)
})

test("a change of the app language makes new pages in that language", async ({ page }) => {
  await page.addInitScript(() => localStorage.setItem("tandu.lang", "en"))
  await page.goto("/activity/word-search/print")
  const board = page.getByTestId("ws-preview").locator(".word-search-print-board").first()
  const before = await words(board)
  expect(before.length).toBe(6)
  // The sheet panel is a modal window over the corner menu: the clicks go
  // to the menu buttons directly.
  await page.locator(".corner-menu__toggle").dispatchEvent("click")
  await page.locator('.corner-menu__lang[aria-label="Polski"]').dispatchEvent("click")
  await expect.poll(async () => (await words(board)).join(",")).not.toBe(before.join(","))
  await expect(page.getByTestId("ws-preview").locator(".printable__title")).not.toHaveText(/Word Search/)
})

test("a full answer page (20 answers) fits on one A4 sheet", async ({ page }) => {
  await page.goto("/activity/word-search/print/pp4.s12.w12.diag.back.ans.p5")
  await expect(page.getByTestId("ws-preview").locator(".sb-page")).toHaveCount(6)
  await startPrinting(page)
  await printA4(page)
  const answerPage = page.locator(".print-only .printable").last()
  await expect(answerPage.locator(".sb-answer")).toHaveCount(20)
  // A4 is 297 mm; the @page margins leave 277 mm. 96 px per inch.
  const heightMm = (await answerPage.boundingBox())!.height / (96 / 25.4)
  expect(heightMm).toBeLessThanOrEqual(275)
})
