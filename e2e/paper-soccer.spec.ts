import { test, expect } from "@playwright/test"
import { guardConsole } from "./helpers"

// Paper soccer: a print-only sheet of fields of dots in a thick wall, with
// a goal at each end and a big centre dot. The only setting is the field
// size; the fields on a page come from it. No code.

guardConsole(test, expect)

const english = (page) => page.addInitScript(() => localStorage.setItem("tandu.lang", "en"))

test("the catalog card opens the panel: 4 classic 8×10 fields; no code, no level", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await page.locator(".cat-card", { has: page.locator(".cat-card__name", { hasText: /^Paper soccer$/ }) }).locator(".cat-card__open").click()
  await expect(page.getByTestId("cat-sheet")).toBeVisible()
  await expect(page).toHaveURL(/\/print\/paper-soccer\/8x10(_|$)/)
  await expect(page.getByTestId("cat-sheet-title")).toHaveText("Paper soccer")
  await expect(page.getByTestId("psc-size-8x10")).toHaveClass(/is-active/)
  await expect(page.locator(".sb-level")).toHaveCount(0)
  await expect(page.getByTestId("psc-new")).toHaveCount(0)
  await expect(page.getByTestId("print-bw")).toHaveCount(0)
  const preview = page.getByTestId("psc-preview")
  await expect(preview.locator(".psc-board")).toHaveCount(4)
  const field = preview.locator(".psc-board").first()
  // 9 × 11 field dots and 3 at the back of each goal.
  await expect(field.locator(".psc-dot")).toHaveCount(99 + 6)
  await expect(field.locator(".psc-dot--centre")).toHaveCount(1)
  await expect(field.locator(".psc-wall")).toHaveCount(1)
  await expect(preview.locator(".psc-note").first()).toContainText("Score in the other goal")
  await expect(preview.getByTestId("page-mark")).toHaveCount(0)
})

test("the size changes the fields and the URL", async ({ page }) => {
  await english(page)
  await page.goto("/print/paper-soccer/8x10")
  const preview = page.getByTestId("psc-preview")
  await page.getByTestId("psc-size-6x8").click()
  await expect(preview.locator(".psc-board")).toHaveCount(4)
  await expect(preview.locator(".psc-board").first().locator(".psc-dot")).toHaveCount(63 + 6)
  await expect(page).toHaveURL(/\/print\/paper-soccer\/6x8(_|$)/)
  await page.getByTestId("psc-size-10x12").click()
  await expect(preview.locator(".psc-board")).toHaveCount(1)
  await expect(preview.locator(".psc-board").first().locator(".psc-dot")).toHaveCount(143 + 6)
})

test("print: every size fits one A4 page; the squares keep their size in mm", async ({ page }) => {
  await english(page)
  for (const [seg, w, cell] of [["6x8", 6, 9], ["8x10", 8, 7.5], ["10x12", 10, 14.5]] as const) {
    await page.emulateMedia({ media: "screen" })
    await page.setViewportSize({ width: 1280, height: 800 })
    await page.goto(`/print/paper-soccer/${seg}`)
    await expect(page.getByTestId("psc-preview").locator(".psc-board").first()).toBeVisible()
    await page.evaluate(() => window.dispatchEvent(new Event("beforeprint")))
    const board = page.locator(".print-only .psc-board").first()
    await expect(board).toBeAttached()
    expect(await board.getAttribute("style"), seg).toContain(`width: ${((w + 0.8) * cell).toFixed(2)}mm`)
    await page.emulateMedia({ media: "print" })
    const pdf = (await page.pdf({ format: "A4" })).toString("latin1")
    expect(pdf.match(/\/Type\s*\/Page[^s]/g)?.length, seg).toBe(1)
  }
})

test("add to a book: the book keeps the size and its list names it", async ({ page }) => {
  await english(page)
  await page.goto("/print/paper-soccer/6x8")
  await page.getByTestId("cat-add-name").fill("Ola")
  await page.getByTestId("cat-add-go").click()
  await expect(page.getByTestId("cat-sheet")).toHaveCount(0)
  const saved = await page.evaluate(() => JSON.parse(localStorage.getItem("tandu.workbook.books") || "[]"))
  expect(saved[0].rows[0].s).toBe("paper-soccer")
  expect(saved[0].rows[0].p).toBe("6x8")
  await page.getByTestId("cat-bar-open").click()
  await expect(page.getByTestId("wbk-row-summary").first()).toContainText("Paper soccer · 6×8 · 4 boards")
})

test("Polish: the texts follow the language", async ({ page }) => {
  await page.addInitScript(() => localStorage.setItem("tandu.lang", "pl"))
  await page.goto("/print/paper-soccer/8x10")
  await expect(page.getByTestId("cat-sheet-title")).toHaveText("Piłkarzyki")
  await expect(page.getByTestId("dab-preview")).toHaveCount(0)
  await expect(page.getByTestId("psc-preview").locator(".psc-note").first()).toContainText("bandy")
})
