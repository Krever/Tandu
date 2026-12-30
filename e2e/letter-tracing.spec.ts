import { test, expect } from "@playwright/test"
import { guardConsole, openSettings, printA4, startPrinting } from "./helpers"

// The Letter Tracing print page is a sheet builder with one kind of page:
// ruled rows that fill the page. A "What to trace" field (ranges, letters,
// words) and switches set what the rows hold; presets fill the form.

guardConsole(test, expect)

const mm = (px: number) => px / (96 / 25.4)
const polish = (page) => page.addInitScript(() => localStorage.setItem("tandu.lang", "pl"))
const english = (page) => page.addInitScript(() => localStorage.setItem("tandu.lang", "en"))

test("presets fill the form and the URL", async ({ page }) => {
  await english(page)
  await page.goto("/activity/letter-tracing/print")
  await expect(page.getByTestId("lt-items")).toHaveValue("A-")
  await expect(page.getByTestId("lt-mode-text")).toHaveClass(/is-active/)
  await expect(page.getByTestId("lt-guide-trace")).toHaveClass(/is-active/)
  await expect(page.getByTestId("lt-size-big")).toHaveClass(/is-active/)

  await page.getByTestId("lt-preset-medium").click()
  await expect(page).toHaveURL(/\/print\/letter-tracing\/t~a-\.fade\.small\.cols2_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("lt-cols2")).toHaveAttribute("aria-pressed", "true")

  await page.getByTestId("lt-preset-hard").click()
  await expect(page).toHaveURL(/\/print\/letter-tracing\/words\.write\.small_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("lt-mode-words")).toHaveClass(/is-active/)
  await expect(page.getByTestId("lt-items")).toBeHidden()
})

test("the URL recipe is read back", async ({ page }) => {
  await english(page)
  await page.goto("/activity/letter-tracing/print/t~m-p,Ola.write.medium.pairs.random.p2")
  await expect(page.getByTestId("lt-items")).toHaveValue("m-p,Ola")
  await expect(page.getByTestId("lt-guide-write")).toHaveClass(/is-active/)
  await expect(page.getByTestId("lt-size-medium")).toHaveClass(/is-active/)
  for (const f of ["pairs", "random"]) await expect(page.getByTestId(`lt-${f}`)).toHaveAttribute("aria-pressed", "true")
  await expect(page.getByTestId("lt-cols2")).toHaveAttribute("aria-pressed", "false")
  await expect(page.getByTestId("lt-mode-text")).toHaveClass(/is-active/)
  await expect(page.getByTestId("lt-preview").locator(".sb-page")).toHaveCount(2)
})

test("odd signs in the field survive the URL", async ({ page }) => {
  await english(page)
  await page.goto("/activity/letter-tracing/print")
  await openSettings(page, "lt")
  await page.getByTestId("lt-items").fill("a.b / 100%, Zoë")
  await expect(page).toHaveURL(/t~a%252Eb/)
  await page.reload()
  await expect(page.getByTestId("lt-items")).toHaveValue("a.b / 100%, Zoë")
  await expect(page.getByTestId("lt-preview").locator(".lts-row").first()).toContainText("a.b / 100%")
})

test("picture words mode hides what it does not use; own text comes back after", async ({ page }) => {
  await english(page)
  await page.goto("/activity/letter-tracing/print/t~m-p.trace.big")
  await openSettings(page, "lt")
  await page.getByTestId("lt-mode-words").click()
  await expect(page).toHaveURL(/t~m-p\.words\.trace\.big_[0-9A-Z]{4}$/)
  for (const id of ["lt-items", "lt-fill-upper", "lt-pairs", "lt-random"]) await expect(page.getByTestId(id)).toBeHidden()
  for (const id of ["lt-guide-trace", "lt-size-big", "lt-cols2"]) await expect(page.getByTestId(id)).toBeVisible()
  const rows = page.getByTestId("lt-preview").locator(".lts-row")
  await expect(rows.locator(".lts-pic")).toHaveCount(8)
  await page.getByTestId("lt-mode-text").click()
  for (const id of ["lt-items", "lt-fill-upper", "lt-pairs", "lt-random"]) await expect(page.getByTestId(id)).toBeVisible()
  await expect(page.getByTestId("lt-items")).toHaveValue("m-p")
  await expect(rows.first().locator(".lts-glyph--model")).toHaveText("m")
})

test("quick-fill buttons add the language sets", async ({ page }) => {
  await polish(page)
  await page.goto("/activity/letter-tracing/print/.trace.big")
  await expect(page.getByTestId("lt-items")).toHaveValue("")
  await expect(page.getByTestId("lt-fill-upper")).toHaveText("A–Ż")
  await openSettings(page, "lt")
  await page.getByTestId("lt-fill-upper").click()
  await expect(page.getByTestId("lt-items")).toHaveValue("A-")
  await page.getByTestId("lt-fill-digits").click()
  await expect(page.getByTestId("lt-items")).toHaveValue("A-, 0-9")
})

test("the Medium preset holds the whole Polish alphabet on one page", async ({ page }) => {
  await polish(page)
  await page.goto("/activity/letter-tracing/print/t~a-.fade.small.cols2")
  const models = page.getByTestId("lt-preview").locator(".lts-row .lts-glyph--model")
  await expect(models).toHaveCount(32)
  await expect(models.first()).toHaveText("a")
  await expect(models.last()).toHaveText("ż")
})

// [token, rows, columns]
const sheets: [string, number, number][] = [
  ["t~A-.trace.big", 8, 1],
  ["t~a-.fade.medium", 11, 1],
  ["t~a-.fade.small.cols2", 16, 2],
  ["t~Konstantynop.trace.big.cols2", 8, 2],
  ["words.write.small", 16, 1],
  ["words.fade.big.cols2", 8, 2],
  ["t~A-.fade.medium.words.pairs", 11, 1],
  [".trace.big", 8, 1],
]

for (const [token, rows, cols] of sheets) {
  test(`${token}: full page of rows, print equals preview, fits one A4 page`, async ({ page }) => {
    await english(page)
    await page.goto(`/activity/letter-tracing/print/${token}`)
    const preview = page.getByTestId("lt-preview")
    await expect(preview.locator(".lts-row")).toHaveCount(rows * cols)
    await startPrinting(page)
    const printed = page.locator(".print-only .printable").first()
    expect(await printed.locator(".lts-row").allTextContents()).toEqual(await preview.locator(".lts-row").allTextContents())
    await printA4(page)
    const box = (await printed.boundingBox())!
    expect(mm(box.height)).toBeLessThanOrEqual(275)
    // The rows fill the page: the last row ends near the bottom.
    const last = (await printed.locator(".lts-row").last().boundingBox())!
    expect(mm(box.y + box.height - (last.y + last.height))).toBeLessThanOrEqual(25)
    // No row is wider than its column, and no glyph runs out of its row.
    const over = await printed.evaluate((el) => {
      let n = 0
      for (const row of el.querySelectorAll(".lts-row")) {
        const r = row.getBoundingClientRect()
        const col = (row.parentElement as HTMLElement).getBoundingClientRect()
        if (r.right > col.right + 1) n++
        for (const g of row.querySelectorAll("text")) if (g.getBoundingClientRect().right > r.right + 1) n++
      }
      return n
    })
    expect(over).toBe(0)
    await page.screenshot({ path: `/tmp/lt-${token}.png`, fullPage: true })
  })
}

test("the letters use the tracing font", async ({ page }) => {
  await english(page)
  await page.goto("/activity/letter-tracing/print")
  const glyph = page.getByTestId("lt-preview").locator(".lts-glyph--model").first()
  await expect(glyph).toBeVisible()
  expect(await glyph.evaluate((el) => getComputedStyle(el).fontFamily)).toContain("Tandu Tracing")
  await expect.poll(() => page.evaluate(() => document.fonts.check('700 40px "Tandu Tracing"', "A"))).toBe(true)
})

test("the in-app mode still shows the canvas", async ({ page }) => {
  await page.goto("/activity/letter-tracing/in-app")
  await expect(page.locator(".lt-canvas")).toBeVisible()
})

test("form controls keep to the right, also when they wrap below the label", async ({ page }) => {
  await polish(page)
  await page.goto("/activity/letter-tracing/print/t~a-.fade.small.cols2")
  await openSettings(page, "lt")
  await expect(page.getByTestId("lt-guide-fade")).toBeVisible()
  const off = await page.locator(".sb-form__row").evaluateAll((rows) =>
    rows
      .filter((r) => (r as HTMLElement).offsetParent !== null)
      .map((r) => {
        const control = r.lastElementChild!.getBoundingClientRect()
        return Math.abs(r.getBoundingClientRect().right - control.right)
      })
      .filter((d) => d > 1),
  )
  expect(off).toEqual([])
})
