import { test, expect } from "@playwright/test"
import { guardConsole, printA4, startPrinting } from "./helpers"

// Roll and draw: a print-only sheet. A chart of 6 die faces × 6 creature
// parts, then a big frame to draw in. The only setting is the theme.

guardConsole(test, expect)

const mm = (px: number) => px / (96 / 25.4)
const english = (page) => page.addInitScript(() => localStorage.setItem("tandu.lang", "en"))
const ROWS = ["body", "eyes", "mouth", "arms", "legs", "top"]

test("the catalog has a card for each theme; a card opens the panel with its theme", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  for (const name of ["Monster", "Robot", "Alien"])
    await expect(page.locator(".cat-card__name", { hasText: new RegExp(`^${name}$`) })).toHaveCount(1)
  await page.locator(".cat-card", { has: page.locator(".cat-card__name", { hasText: /^Robot$/ }) }).locator(".cat-card__open").click()
  await expect(page.getByTestId("cat-sheet")).toBeVisible()
  await expect(page.getByTestId("cat-sheet-title")).toHaveText("Robot")
  await expect(page.getByTestId("rd-theme-robot")).toHaveClass(/is-active/)
  await expect(page).toHaveURL(/\/print\/roll-and-draw\/robot_[0-9A-Z]{4}$/)
})

test("the sheet: 6 rows of 6 parts under 6 die faces, the frame and the name line; no level and no Custom", async ({ page }) => {
  await english(page)
  await page.goto("/print/roll-and-draw/monster_HQ73")
  const preview = page.getByTestId("rd-preview")
  await expect(page.locator(".sb-level")).toHaveCount(0)
  await expect(page.getByTestId("print-bw")).toHaveCount(0)
  await expect(page.getByTestId("cat-sheet-title")).toHaveText("Monster")
  await expect(preview.locator(".printable__title")).toHaveText("Roll a monster")
  await expect(preview.locator(".rd-chart__face .rd-die")).toHaveCount(6)
  for (const r of ROWS) await expect(preview.getByTestId(`rd-row-${r}`).locator(".rd-part")).toHaveCount(6)
  await expect(preview.locator(".rd-frame__label")).toHaveText("Draw your monster here")
  await expect(preview.locator(".rd-frame__name")).toHaveText("My monster is called")
  await expect(preview.getByTestId("page-mark")).toHaveText("Code HQ73")
})

test("the theme changes the title and the parts; the same code gives the same chart again", async ({ page }) => {
  await english(page)
  await page.goto("/print/roll-and-draw/monster_HQ73")
  const preview = page.getByTestId("rd-preview")
  const chart = () => preview.locator(".rd-chart tbody").innerHTML()
  const monster = await chart()
  await page.getByTestId("rd-theme-alien").click()
  await expect(preview.locator(".printable__title")).toHaveText("Roll an alien")
  await expect(page).toHaveURL(/\/print\/roll-and-draw\/alien_HQ73$/)
  expect(await chart()).not.toEqual(monster)
  await page.getByTestId("rd-theme-monster").click()
  await expect(preview.locator(".printable__title")).toHaveText("Roll a monster")
  expect(await chart()).toEqual(monster)
  // New charts: another code and another chart.
  await page.getByTestId("rd-new").click()
  await expect(page).not.toHaveURL(/_HQ73$/)
  expect(await chart()).not.toEqual(monster)
})

test("print: each page fits one A4 sheet, and the pages of one print have different charts", async ({ page }) => {
  await english(page)
  await page.goto("/print/roll-and-draw/robot.p3_HQ73")
  await startPrinting(page)
  const printed = page.locator(".print-only .printable")
  await expect(printed).toHaveCount(3)
  await printA4(page)
  for (let i = 0; i < 3; i++) {
    const box = (await printed.nth(i).boundingBox())!
    expect(mm(box.height)).toBeLessThanOrEqual(277)
    const frame = (await printed.nth(i).locator(".rd-frame").boundingBox())!
    expect(frame.y + frame.height).toBeLessThanOrEqual(box.y + box.height + 0.5)
    // A big frame to draw in.
    expect(mm(frame.height)).toBeGreaterThan(80)
  }
  const charts = await printed.locator(".rd-chart tbody").evaluateAll(ts => ts.map(t => t.innerHTML))
  expect(new Set(charts).size).toBe(3)
  await expect(printed.nth(1).getByTestId("page-mark")).toHaveText("Code HQ73 · 2/3")
})

test("add to a book: the book keeps the theme and the code, and its list names the theme", async ({ page }) => {
  await english(page)
  await page.goto("/print/roll-and-draw/alien_HQ73")
  await page.getByTestId("cat-add-name").fill("Ola")
  await page.getByTestId("cat-add-go").click()
  await expect(page.getByTestId("cat-sheet")).toHaveCount(0)
  const saved = await page.evaluate(() => JSON.parse(localStorage.getItem("tandu.workbook.books") || "[]"))
  expect(saved[0].rows).toEqual([{ s: "roll-and-draw", c: 1, p: "alien", k: "HQ73" }])
  await page.getByTestId("cat-bar-open").click()
  await expect(page.getByTestId("wbk-row-summary").first()).toContainText("Roll and draw · Alien")
})
