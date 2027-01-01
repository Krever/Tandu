import { test, expect } from "@playwright/test"
import { guardConsole } from "./helpers"

// Dots and boxes: a print-only sheet of square grids of dots. The only
// setting is the board size; the boards on a page come from it. No code.

guardConsole(test, expect)

const english = (page) => page.addInitScript(() => localStorage.setItem("tandu.lang", "en"))

test("the catalog card opens the panel: 4 boards of 7×7 boxes; no code, no level", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await page.locator(".cat-card", { has: page.locator(".cat-card__name", { hasText: /^Dots and boxes$/ }) }).locator(".cat-card__open").click()
  await expect(page.getByTestId("cat-sheet")).toBeVisible()
  await expect(page).toHaveURL(/\/print\/dots-and-boxes\/7x7(_|$)/)
  await expect(page.getByTestId("cat-sheet-title")).toHaveText("Dots and boxes")
  await expect(page.getByTestId("dab-size-7x7")).toHaveClass(/is-active/)
  await expect(page.locator(".sb-level")).toHaveCount(0)
  await expect(page.getByTestId("dab-new")).toHaveCount(0)
  await expect(page.getByTestId("print-bw")).toHaveCount(0)
  const preview = page.getByTestId("dab-preview")
  await expect(preview.locator(".dab-board")).toHaveCount(4)
  await expect(preview.locator(".dab-board").first().locator(".dab-dot")).toHaveCount(64)
  await expect(preview.locator(".dab-note").first()).toContainText("Most boxes wins")
  await expect(preview.getByTestId("page-mark")).toHaveCount(0)
})

test("the size changes the boards and the URL", async ({ page }) => {
  await english(page)
  await page.goto("/print/dots-and-boxes/7x7")
  const preview = page.getByTestId("dab-preview")
  await page.getByTestId("dab-size-5x5").click()
  await expect(preview.locator(".dab-board")).toHaveCount(4)
  await expect(preview.locator(".dab-board").first().locator(".dab-dot")).toHaveCount(36)
  await expect(page).toHaveURL(/\/print\/dots-and-boxes\/5x5(_|$)/)
  await page.getByTestId("dab-size-9x9").click()
  await expect(preview.locator(".dab-board")).toHaveCount(1)
  await expect(preview.locator(".dab-board").first().locator(".dab-dot")).toHaveCount(100)
})

test("print: every size fits one A4 page; the boxes keep their size in mm", async ({ page }) => {
  await english(page)
  for (const [seg, boxMm] of [["5x5", 15.5], ["7x7", 11], ["9x9", 16.5]] as const) {
    await page.emulateMedia({ media: "screen" })
    await page.setViewportSize({ width: 1280, height: 800 })
    await page.goto(`/print/dots-and-boxes/${seg}`)
    await expect(page.getByTestId("dab-preview").locator(".dab-board").first()).toBeVisible()
    await page.evaluate(() => window.dispatchEvent(new Event("beforeprint")))
    const board = page.locator(".print-only .dab-board").first()
    await expect(board).toBeAttached()
    expect(await board.getAttribute("style"), seg).toContain(`width: ${((Number(seg[0]) + 0.6) * boxMm).toFixed(2)}mm`)
    await page.emulateMedia({ media: "print" })
    const pdf = (await page.pdf({ format: "A4" })).toString("latin1")
    expect(pdf.match(/\/Type\s*\/Page[^s]/g)?.length, seg).toBe(1)
  }
})

test("add to a book: the book keeps the size and its list names it", async ({ page }) => {
  await english(page)
  await page.goto("/print/dots-and-boxes/5x5")
  await page.getByTestId("cat-add-name").fill("Ola")
  await page.getByTestId("cat-add-go").click()
  await expect(page.getByTestId("cat-sheet")).toHaveCount(0)
  const saved = await page.evaluate(() => JSON.parse(localStorage.getItem("tandu.workbook.books") || "[]"))
  expect(saved[0].rows[0].s).toBe("dots-and-boxes")
  expect(saved[0].rows[0].p).toBe("5x5")
  await page.getByTestId("cat-bar-open").click()
  await expect(page.getByTestId("wbk-row-summary").first()).toContainText("Dots and boxes · 5×5 · 4 boards")
})

test("Polish: the texts follow the language", async ({ page }) => {
  await page.addInitScript(() => localStorage.setItem("tandu.lang", "pl"))
  await page.goto("/print/dots-and-boxes/7x7")
  await expect(page.getByTestId("cat-sheet-title")).toHaveText("Kropki i kwadraty")
  await expect(page.getByTestId("dab-preview").locator(".dab-note").first()).toContainText("kwadrat")
})
