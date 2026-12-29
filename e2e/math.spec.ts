import { test, expect } from "@playwright/test"
import { guardConsole, printA4, startPrinting } from "./helpers"

// The Math print page is a sheet builder with six kinds of puzzle page:
// presets fill a short form, a live preview shows the page, and the print
// matches the preview.

guardConsole(test, expect)

const mm = (px: number) => px / (96 / 25.4)

test("presets fill the form and the URL; switches that do not apply are disabled", async ({ page }) => {
  await page.goto("/activity/math-practice/print")
  const preview = page.getByTestId("mp-preview")
  // Easy: Math maze or Practice rows, with pictures, numbers up to 10.
  await expect(preview.locator(".mps-sheet--path, .mps-sheet--practice")).toHaveCount(1)
  await expect(page.getByTestId("mp-range-10")).toHaveClass(/is-active/)
  await expect(page.getByTestId("mp-pictures")).toHaveAttribute("aria-pressed", "true")
  await expect(page.getByTestId("mp-crossing")).toBeDisabled()

  await page.getByTestId("mp-preset-medium").click()
  await expect(page).toHaveURL(/\/print\/math-practice\/word-pyramids-path-scales\.n20_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("mp-pictures")).toBeDisabled()
  await expect(page.getByTestId("mp-crossing")).toBeEnabled()

  await page.getByTestId("mp-preset-hard").click()
  await expect(page).toHaveURL(/\/print\/math-practice\/word-pyramids-path-scales\.n100\.cross_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("mp-type-practice")).not.toHaveClass(/is-active/)
  await expect(page.getByTestId("mp-type-scales")).toHaveClass(/is-active/)
})

const kinds: [string, string, number][] = [
  ["practice.n20", ".mps-row", 36],
  ["practice.n10.pics", ".mps-row", 16],
  ["word.n20", ".mps-word", 4],
  ["word.n100.cross", ".mps-word", 4],
  ["pyramids.n20", ".mps-pyramid", 8],
  ["pyramids.n100.cross", ".mps-pyramid", 8],
  ["path.n100.cross", ".mps-gate", 14],
  ["path.n10.pics", ".mps-gate", 14],
  ["scales.n100.cross", ".mps-scale", 8],
]

for (const [token, item, count] of kinds) {
  test(`${token}: the page has its items, print equals preview, fits one A4 page`, async ({ page }) => {
    await page.goto(`/activity/math-practice/print/${token}`)
    const type = token.split(".")[0]
    const preview = page.getByTestId("mp-preview")
    await expect(preview.locator(`.mps-sheet--${type}`)).toHaveCount(1)
    await expect(preview.locator(item)).toHaveCount(count)
    await startPrinting(page)
    const printed = page.locator(".print-only .printable").first()
    expect(await printed.locator(item).allTextContents()).toEqual(await preview.locator(item).allTextContents())
    await printA4(page)
    expect(mm((await printed.boundingBox())!.height)).toBeLessThanOrEqual(275)
    await page.screenshot({ path: `/tmp/math-${token}.png`, fullPage: true })
  })
}

test("picture rows: take-away shows all things and the number to take; the child crosses out", async ({ page }) => {
  await page.goto("/activity/math-practice/print/practice.n10.pics")
  const preview = page.getByTestId("mp-preview")
  const takeAways: string[] = []
  // A few new sheets, so some take-away rows come up.
  for (let i = 0; i < 4; i++) {
    await expect(preview.locator(".mps-row")).toHaveCount(16)
    await expect(preview.locator(".mps-gone")).toHaveCount(0)
    const rows = await preview.locator(".mps-row").allTextContents()
    takeAways.push(...rows.filter(r => r.includes("−")))
    await page.getByTestId("mp-new").click()
  }
  expect(takeAways.length).toBeGreaterThan(0)
  for (const r of takeAways) expect(r).toMatch(/−\s*\d+\s*=/)
})

test("math maze: a maze to draw in, gates with things to count, no coloured boxes", async ({ page }) => {
  await page.goto("/activity/math-practice/print/path.n10.pics")
  const preview = page.getByTestId("mp-preview")
  await expect(preview.locator(".mps-maze svg")).toHaveCount(1)
  await expect(preview.locator(".mps-cell")).toHaveCount(0)
  const things = await preview.locator(".mps-gate").evaluateAll(gs => gs.map(g => g.querySelectorAll(".mps-gate__thing").length))
  expect(things.length).toBe(14)
  expect(things.every(n => n >= 1 && n <= 10)).toBe(true)
})

test("balance scales: the missing weight is an empty box to write in", async ({ page }) => {
  await page.goto("/activity/math-practice/print/scales.n20")
  const texts = await page.getByTestId("mp-preview").locator(".mps-scale").allTextContents()
  expect(texts.join("")).not.toContain("?")
})

test("the URL recipe is read back", async ({ page }) => {
  await page.goto("/activity/math-practice/print/practice-scales.n20.cross.ans.p2")
  for (const t of ["practice", "scales"]) await expect(page.getByTestId(`mp-type-${t}`)).toHaveClass(/is-active/)
  for (const t of ["word", "pyramids", "path"]) await expect(page.getByTestId(`mp-type-${t}`)).not.toHaveClass(/is-active/)
  await expect(page.getByTestId("mp-range-20")).toHaveClass(/is-active/)
  await expect(page.getByTestId("mp-crossing")).toHaveAttribute("aria-pressed", "true")
  await expect(page.getByTestId("mp-answers")).toHaveAttribute("aria-pressed", "true")
  await expect(page.getByTestId("mp-preview").locator(".sb-page")).toHaveCount(3)
})

test("answers: the solved page, small, with its page number", async ({ page }) => {
  await page.goto("/activity/math-practice/print/word.n20.ans")
  const answers = page.getByTestId("mp-page-1").locator(".sb-answer")
  await expect(answers).toHaveCount(1)
  await expect(answers.first().locator(".sb-answer__label")).toHaveText("1")
  const boxes = await answers.first().locator(".mps-letter__box").allTextContents()
  expect(boxes.length).toBeGreaterThan(0)
  expect(boxes.every(b => b.trim().length === 1)).toBe(true)
})

test("a full answer page (4 answers) fits on one A4 sheet", async ({ page }) => {
  await page.goto("/activity/math-practice/print/word-pyramids-path-scales.n20.ans.p4")
  await expect(page.getByTestId("mp-preview").locator(".sb-page")).toHaveCount(5)
  await startPrinting(page)
  await printA4(page)
  const answerPage = page.locator(".print-only .printable").last()
  await expect(answerPage.locator(".sb-answer")).toHaveCount(4)
  expect(mm((await answerPage.boundingBox())!.height)).toBeLessThanOrEqual(275)
  await page.screenshot({ path: "/tmp/math-answers-print.png", fullPage: true })
})

test("the in-app game still shows a task", async ({ page }) => {
  await page.goto("/activity/math-practice/in-app")
  await expect(page.locator(".mp-stem")).toBeVisible()
})
