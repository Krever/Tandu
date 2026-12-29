import { test, expect } from "@playwright/test"
import { guardConsole, printA4, startPrinting } from "./helpers"

// The Paper sheet panel: blank, lined, squared or writing-line sheets on
// the sheet builder, at /print/paper/<token>. The old address
// /tool/paper/<token> opens it too. No presets row, no New button, no
// black-and-white switch, no print code.

guardConsole(test, expect)

const mm = (px: number) => px / (96 / 25.4)
const english = (page) => page.addInitScript(() => localStorage.setItem("tandu.lang", "en"))

test("/tool/paper opens the default: lined, medium; no presets, no New, no b&w switch", async ({ page }) => {
  await english(page)
  await page.goto("/tool/paper")
  const preview = page.getByTestId("paper-preview")
  await expect(preview.locator(".wbk-paper--lined[data-size=m]")).toHaveCount(1)
  await expect(page.getByTestId("paper-kind-lined")).toHaveClass(/is-active/)
  await expect(page.getByTestId("paper-size-m")).toHaveClass(/is-active/)
  await expect(page.locator(".sb-presets")).toHaveCount(0)
  await expect(page.getByTestId("paper-new")).toHaveCount(0)
  await expect(page.getByTestId("print-bw")).toHaveCount(0)
  await expect(page.getByTestId("paper-print")).toBeVisible()
  await expect(page.getByTestId("paper-code")).toHaveCount(0)
  await expect(page.getByTestId("cat-sheet-title")).toContainText("Paper")
  await expect(preview.locator(".printable__title")).toHaveText("Paper")
  // The old address is replaced by the address of the panel.
  await expect(page).toHaveURL(/\/print\/paper\/lined\.m_[0-9A-Z]{4}$/)
})

test("the form: kind pills, the size row hidden for blank paper, the URL in step", async ({ page }) => {
  await english(page)
  await page.goto("/tool/paper")
  const preview = page.getByTestId("paper-preview")
  for (const [key, label] of [["blank", "Blank"], ["lined", "Lined"], ["squared", "Squared"], ["hand", "Writing lines"]]) {
    await expect(page.getByTestId(`paper-kind-${key}`)).toHaveText(label)
  }
  for (const [key, label] of [["s", "Small"], ["m", "Medium"], ["l", "Large"]]) {
    await expect(page.getByTestId(`paper-size-${key}`)).toHaveText(label)
  }

  await page.getByTestId("paper-size-s").click()
  await expect(page).toHaveURL(/\/print\/paper\/lined\.s_[0-9A-Z]{4}$/)
  await page.getByTestId("paper-kind-blank").click()
  await expect(page).toHaveURL(/\/print\/paper\/blank\.s_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("paper-size-s")).toBeHidden()
  await expect(preview.locator(".wbk-paper--blank line")).toHaveCount(0)

  // Back from blank paper: the size is kept.
  await page.getByTestId("paper-kind-hand").click()
  await expect(page).toHaveURL(/\/print\/paper\/hand\.s_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("paper-size-s")).toBeVisible()
  await expect(page.getByTestId("paper-size-s")).toHaveClass(/is-active/)
  await expect(preview.locator(".wbk-paper--handwriting[data-size=s]")).toHaveCount(1)

  // The page count goes to the URL too, and the page stays mounted.
  await page.getByTestId("paper-pages").locator("button").nth(1).click()
  await expect(page).toHaveURL(/\/print\/paper\/hand\.s\.p2_[0-9A-Z]{4}$/)
  await expect(preview.locator(".sb-page")).toHaveCount(2)
  await expect(page.getByTestId("paper-kind-hand")).toHaveClass(/is-active/)
})

test("the URL recipe is read back; a bad recipe gives a valid page", async ({ page }) => {
  await english(page)
  await page.goto("/tool/paper/squared.l.p3")
  await expect(page.getByTestId("paper-kind-squared")).toHaveClass(/is-active/)
  await expect(page.getByTestId("paper-size-l")).toHaveClass(/is-active/)
  await expect(page.getByTestId("paper-preview").locator(".sb-page")).toHaveCount(3)
  await page.goto("/tool/paper/zzz.q")
  await expect(page.getByTestId("paper-kind-lined")).toHaveClass(/is-active/)
  await expect(page.getByTestId("paper-size-m")).toHaveClass(/is-active/)
  await page.goto("/tool/paper/blank")
  await expect(page.getByTestId("paper-kind-blank")).toHaveClass(/is-active/)
})

/** The lines of a sheet, in mm from its top-left corner: across (y) and
  * down (x), and the dashed lines across. */
const linesOf = (sheet) => sheet.evaluate((el) => {
  const box = el.getBoundingClientRect()
  const toMm = (px) => px / (96 / 25.4)
  const lines = Array.from(el.querySelectorAll("line")) as SVGLineElement[]
  const across = lines.filter((l) => l.getBoundingClientRect().height < 1)
  const down = lines.filter((l) => l.getBoundingClientRect().height >= 1)
  return {
    w: toMm(box.width), h: toMm(box.height),
    ys: across.map((l) => toMm(l.getBoundingClientRect().top + l.getBoundingClientRect().height / 2 - box.top)),
    xs: down.map((l) => toMm(l.getBoundingClientRect().left + l.getBoundingClientRect().width / 2 - box.left)),
    bottom: Math.max(0, ...lines.map((l) => toMm(l.getBoundingClientRect().bottom - box.top))),
    dashed: across.filter((l) => getComputedStyle(l).strokeDasharray !== "none").length,
  }
})

const steps = (vs: number[]) => vs.slice(1).map((v, i) => Math.round((v - vs[i]) * 10) / 10)

// [token, kind class, lines across, step of the lines across (mm), lines down]
const RECIPES: [string, string, number, number, number][] = [
  ["blank.m", "blank", 0, 0, 0],
  ["lined.s", "lined", 28, 8, 0],
  ["lined.m", "lined", 22, 10, 0],
  ["lined.l", "lined", 16, 14, 0],
  ["squared.s", "squared", 48, 5, 39],
  ["squared.m", "squared", 34, 7, 28],
  ["squared.l", "squared", 24, 10, 20],
  ["hand.s", "handwriting", 51, 0, 0],
  ["hand.m", "handwriting", 42, 0, 0],
  ["hand.l", "handwriting", 30, 0, 0],
]

for (const [token, kind, across, step, down] of RECIPES) {
  test(`${token}: print equals preview, the sheet fits A4 with its lines`, async ({ page }) => {
    await english(page)
    await page.goto(`/tool/paper/${token}.p2`)
    await expect(page.getByTestId("paper-preview").locator(".sb-page")).toHaveCount(2)
    // The first page of the preview.
    const preview = page.getByTestId("paper-page-0")
    await expect(preview.locator(`.wbk-paper--${kind}`)).toHaveCount(1)

    await startPrinting(page)
    const printed = page.locator(".print-only .printable")
    await expect(printed).toHaveCount(2)
    expect(await printed.nth(0).locator(".wbk-paper").evaluate((e) => e.outerHTML))
      .toEqual(await preview.locator(".wbk-paper").evaluate((e) => e.outerHTML))

    await printA4(page)
    for (let i = 0; i < 2; i++) {
      const box = (await printed.nth(i).boundingBox())!
      expect(mm(box.height)).toBeLessThanOrEqual(277)
      const sheet = printed.nth(i).locator(".wbk-paper")
      const s = await linesOf(sheet)
      expect(Math.round(s.w)).toBe(190)
      expect(Math.round(s.h)).toBe(235)
      expect(s.ys.length).toBe(across)
      expect(s.xs.length).toBe(down)
      expect(s.bottom).toBeLessThanOrEqual(235.5)
      if (step > 0) for (const d of steps(s.ys.sort((a, b) => a - b))) expect(d).toBeCloseTo(step, 0)
      if (down > 0) for (const d of steps(s.xs.sort((a, b) => a - b))) expect(d).toBeCloseTo(step, 0)
      // Writing lines: one dashed middle line in each row of three lines.
      expect(s.dashed).toBe(kind === "handwriting" ? across / 3 : 0)
    }
    const pdf = (await page.pdf({ format: "A4" })).toString("latin1")
    expect(pdf.match(/\/Type\s*\/Page[^s]/g)?.length).toBe(2)
  })
}

test("writing lines: top line, dashed middle line at half height, baseline, then a gap", async ({ page }) => {
  await english(page)
  await printA4(page)
  // [token, row height, gap] in mm
  for (const [token, height, gap] of [["hand.s", 8, 5], ["hand.m", 10, 6], ["hand.l", 14, 8]] as [string, number, number][]) {
    await page.goto(`/tool/paper/${token}`)
    await startPrinting(page)
    const s = await linesOf(page.locator(".print-only .wbk-paper"))
    const ys = s.ys.sort((a, b) => a - b)
    expect(ys.length, token).toBeGreaterThanOrEqual(30)
    for (let k = 0; k + 2 < ys.length; k += 3) {
      expect(ys[k + 1] - ys[k], token).toBeCloseTo(height / 2, 0)
      expect(ys[k + 2] - ys[k], token).toBeCloseTo(height, 0)
      if (k + 3 < ys.length) expect(ys[k + 3] - ys[k + 2], token).toBeCloseTo(gap, 0)
    }
  }
})

test("Close goes to the print hub, also with a recipe in the URL", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await page.goto("/tool/paper/hand.l")
  await page.getByTestId("cat-sheet-close").click()
  await expect(page).toHaveURL(/\/print$/)
})
