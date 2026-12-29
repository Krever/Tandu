import { test, expect } from "@playwright/test"
import { guardConsole, printA4, startPrinting, stepperMinus, stepperPlus } from "./helpers"

// The Categories print page: the score sheet on the sheet builder, with
// Basic / Mixed categories and 2–5 rounds; no presets row. The letter
// roller, the timer and the rules card stay on the screen, in the
// "How to play" fold.

guardConsole(test, expect)

const mm = (px: number) => px / (96 / 25.4)
const english = (page) => page.addInitScript(() => localStorage.setItem("tandu.lang", "en"))
const BASIC = ["Animal", "Plant or tree", "Country", "City", "Food", "Drink", "First name", "Object at home", "Sport", "Profession"]
const openHowTo = (page) => page.getByTestId("cat-howto").locator("summary").click()
const categories = (loc) => loc.locator(".cgs-row:not(.cgs-row--total) .cgs-td--cat").allTextContents()

test("the bare page: Basic, 3 rounds, Total row, no presets row and no New button", async ({ page }) => {
  await english(page)
  await page.goto("/activity/categories/print")
  const preview = page.getByTestId("cg-preview")
  await expect(page.locator(".sb-presets")).toHaveCount(0)
  await expect(page.getByTestId("cg-new")).toHaveCount(0)
  await expect(page.getByTestId("cg-set-basic")).toHaveClass(/is-active/)
  await expect(page.getByTestId("cg-rounds")).toContainText("3")
  await expect(preview.locator(".cgs-th--letter")).toHaveCount(3)
  await expect(preview.locator(".cgs-th--letter")).toHaveText(["", "", ""])
  await expect(preview.locator(".cgs-th--cat")).toHaveText("Category")
  await expect(preview.locator(".cgs-th--score")).toHaveText("Score")
  expect(await categories(preview)).toEqual(BASIC)
  const total = preview.locator(".cgs-row--total")
  await expect(total).toHaveCount(1)
  await expect(total.locator(".cgs-td--cat")).toHaveText("Total")
  await expect(total.locator(".cgs-td--letter")).toHaveCount(3)
  await expect(total.locator(".cgs-td--score")).toHaveText("")
  await expect(preview.locator(".printable__title")).toHaveText("Categories — score sheet")
  await openHowTo(page)
  await expect(page.locator(".rules-card")).toBeVisible()
})

test("rounds stepper: 2 to 5 letter columns; the URL follows", async ({ page }) => {
  await english(page)
  await page.goto("/activity/categories/print")
  const preview = page.getByTestId("cg-preview")
  await stepperMinus(page, "cg-rounds").click()
  await expect(page).toHaveURL(/\/print\/categories\/basic\.r2_[0-9A-Z]{4}$/)
  await expect(preview.locator(".cgs-th--letter")).toHaveCount(2)
  await expect(stepperMinus(page, "cg-rounds")).toBeDisabled()
  for (const n of [3, 4, 5]) {
    await stepperPlus(page, "cg-rounds").click()
    await expect(page).toHaveURL(new RegExp(`/print/categories/basic\\.r${n}_[0-9A-Z]{4}$`))
    await expect(preview.locator(".cgs-th--letter")).toHaveCount(n)
    await expect(preview.locator(".cgs-row--total .cgs-td--letter")).toHaveCount(n)
  }
  await expect(stepperPlus(page, "cg-rounds")).toBeDisabled()
})

test("Mixed shows New; New makes another set; Basic hides New again", async ({ page }) => {
  await english(page)
  await page.goto("/activity/categories/print")
  const preview = page.getByTestId("cg-preview")
  await page.getByTestId("cg-set-mixed").click()
  await expect(page).toHaveURL(/\/print\/categories\/mixed\.r3_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("cg-new")).toHaveText("New set")
  await expect(preview.locator(".cgs-row--total")).toHaveCount(1)
  const first = await categories(preview)
  expect(first.length).toBe(10)
  expect(new Set(first).size).toBe(10)
  await page.getByTestId("cg-new").click()
  await expect.poll(() => categories(preview)).not.toEqual(first)
  await page.getByTestId("cg-set-basic").click()
  await expect(page).toHaveURL(/\/print\/categories\/basic\.r3_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("cg-new")).toHaveCount(0)
  expect(await categories(preview)).toEqual(BASIC)
})

test("the URL recipe is read back; all pages have the same categories", async ({ page }) => {
  await english(page)
  await page.goto("/activity/categories/print/mixed.r4.p3")
  const preview = page.getByTestId("cg-preview")
  await expect(page.getByTestId("cg-set-mixed")).toHaveClass(/is-active/)
  await expect(page.getByTestId("cg-rounds")).toContainText("4")
  await expect(preview.locator(".sb-page")).toHaveCount(3)
  const first = await categories(page.getByTestId("cg-page-0"))
  expect(first.length).toBe(10)
  await expect(page.getByTestId("cg-page-1").locator(".cgs-table")).toBeVisible()
  expect(await categories(page.getByTestId("cg-page-1"))).toEqual(first)

  await startPrinting(page)
  const printed = page.locator(".print-only .printable")
  await expect(printed).toHaveCount(3)
  for (let i = 0; i < 3; i++) expect(await categories(printed.nth(i))).toEqual(first)
})

test("a bad URL recipe gives a valid page", async ({ page }) => {
  await english(page)
  await page.goto("/activity/categories/print/zzz.r99")
  await expect(page.getByTestId("cg-set-basic")).toHaveClass(/is-active/)
  await expect(page.getByTestId("cg-preview").locator(".cgs-th--letter")).toHaveCount(5)
})

for (const token of ["basic.r2", "basic.r3", "mixed.r5"]) {
  test(`${token}: print equals preview, the sheet fits A4 on one page`, async ({ page }) => {
    await english(page)
    await page.goto(`/activity/categories/print/${token}.p2`)
    // The first page of the preview.
    const preview = page.getByTestId("cg-page-0")
    await expect(preview.locator(".cgs-table")).toBeVisible()
    await startPrinting(page)
    const printed = page.locator(".print-only .printable")
    await expect(printed).toHaveCount(2)
    expect(await printed.nth(0).locator(".cgs-page").innerHTML()).toEqual(await preview.locator(".cgs-page").innerHTML())

    await printA4(page)
    for (let i = 0; i < 2; i++) {
      const box = (await printed.nth(i).boundingBox())!
      expect(mm(box.height)).toBeLessThanOrEqual(277)
      const table = (await printed.nth(i).locator(".cgs-table").boundingBox())!
      expect(table.x).toBeGreaterThanOrEqual(box.x - 0.5)
      expect(table.x + table.width).toBeLessThanOrEqual(box.x + box.width + 0.5)
      expect(table.y + table.height).toBeLessThanOrEqual(box.y + box.height + 0.5)
      // The table fills the page width.
      expect(table.width).toBeGreaterThan(box.width - 2)
    }
    // A row is large enough to write in.
    const row = (await printed.nth(0).locator(".cgs-row").first().boundingBox())!
    expect(mm(row.height)).toBeGreaterThan(11)
    const pdf = (await page.pdf({ format: "A4" })).toString("latin1")
    expect(pdf.match(/\/Type\s*\/Page[^s]/g)?.length).toBe(2)
  })
}

for (const lang of ["en", "pl", "es", "fr", "de"]) {
  test(`${lang}: the title has no brand name; long categories stay in their cells`, async ({ page }) => {
    await page.addInitScript((l) => localStorage.setItem("tandu.lang", l), lang)
    await page.goto("/activity/categories/print/mixed.r5")
    await expect(page.getByTestId("cg-preview").locator(".printable__title")).not.toContainText("Scattergories")
    await startPrinting(page)
    await printA4(page)
    const cut = await page.locator(".print-only .cgs-table").evaluate((t) =>
      Array.from(t.querySelectorAll(".cgs-th, .cgs-td"))
        .filter((el) => el.scrollWidth > el.clientWidth + 1 || el.scrollHeight > el.clientHeight + 1)
        .map((el) => el.textContent))
    expect(cut).toEqual([])
  })
}

test("the letter roller and the timer are still on the screen", async ({ page }) => {
  await english(page)
  await page.goto("/activity/categories/print")
  await openHowTo(page)
  const letter = page.getByTestId("cg-letter")
  await expect(letter).toHaveText(/^[A-Z]$/)
  const before = await letter.textContent()
  // The roller does not give the same letter twice in a row.
  await page.getByTestId("cg-next-letter").click()
  await expect(letter).not.toHaveText(before!)
  await expect(page.locator(".timer").first()).toBeVisible()
  // They are not printed.
  await startPrinting(page)
  await expect(page.locator(".print-only [data-testid=cg-letter]")).toHaveCount(0)
})

test("the in-app game still opens", async ({ page }) => {
  await english(page)
  await page.goto("/activity/categories/in-app")
  await expect(page.locator(".cg-round")).toBeVisible()
})
