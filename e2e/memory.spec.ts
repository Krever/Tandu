import { test, expect } from "@playwright/test"
import { guardConsole, openSettings, printA4, startPrinting, stepperPlus } from "./helpers"

// The Memory print page: decks of pairs to cut out, on the sheet builder,
// with an optional back page after each card page.

guardConsole(test, expect)

const mm = (px: number) => px / (96 / 25.4)
const english = (page) => page.addInitScript(() => localStorage.setItem("tandu.lang", "en"))
const emojis = (loc) => loc.locator(".ms-card").evaluateAll((cs) => cs.map((c) => c.getAttribute("data-emoji")))

test("presets fill the form and the URL; a preset keeps the back side as it is", async ({ page }) => {
  await english(page)
  await page.goto("/activity/memory/print")
  const preview = page.getByTestId("mem-preview")
  await expect(page.getByTestId("mem-preset-easy")).toHaveClass(/is-active/)
  await expect(preview.locator(".ms-card")).toHaveCount(12)

  await page.getByTestId("mem-preset-medium").click()
  await expect(page).toHaveURL(/\/print\/memory\/n12_[0-9A-Z]{4}$/)
  await expect(preview.locator(".ms-card")).toHaveCount(24)

  await openSettings(page, "mem")
  await stepperPlus(page, "mem-pairs").click()
  await expect(page).toHaveURL(/\/print\/memory\/n13_[0-9A-Z]{4}$/)
  await expect(page.locator("button[data-testid^=mem-preset-].is-active")).toHaveCount(0)
  await expect(page.getByTestId("mem-preset-custom")).toBeVisible()
  await page.getByTestId("mem-back").click()
  await expect(page).toHaveURL(/\/print\/memory\/n13\.back_[0-9A-Z]{4}$/)
  await expect(preview.locator(".sb-page")).toHaveCount(2)

  // The back side is a printer choice, not a level: a preset keeps it,
  // and the preset shows as active with the back side on.
  await page.getByTestId("mem-preset-hard").click()
  await expect(page).toHaveURL(/\/print\/memory\/n24\.back_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("mem-back")).toHaveClass(/is-on/)
  await expect(page.getByTestId("mem-preset-hard")).toHaveClass(/is-active/)
  await expect(preview.locator(".ms-card")).toHaveCount(48)
  await expect(stepperPlus(page, "mem-pairs")).toBeDisabled()
  await page.getByTestId("mem-back").click()
  await expect(page).toHaveURL(/\/print\/memory\/n24_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("mem-preset-hard")).toHaveClass(/is-active/)
})

test("the URL recipe is read back; page 2 is the back of page 1", async ({ page }) => {
  await english(page)
  await page.goto("/activity/memory/print/n8.back.p2")
  await expect(page.getByTestId("mem-pairs")).toContainText("8")
  await expect(page.getByTestId("mem-back")).toHaveClass(/is-on/)
  await expect(page.getByTestId("mem-preview").locator(".sb-page")).toHaveCount(4)
  await expect(page.getByTestId("mem-page-0").locator(".ms-page--front")).toHaveCount(1)
  const back = page.getByTestId("mem-page-1")
  await expect(back.locator(".ms-page--back")).toHaveCount(1)
  await expect(back.locator(".printable__title")).toHaveText("Memory — card backs")
})

for (const [token, pairs] of [["n6", 6], ["n12", 12], ["n24", 24]] as [string, number][]) {
  test(`${token}: print equals preview, the deck has its pairs, the page fits A4`, async ({ page }) => {
    await english(page)
    await page.goto(`/activity/memory/print/${token}`)
    const preview = page.getByTestId("mem-preview")
    await expect(preview.locator(".ms-card")).toHaveCount(2 * pairs)
    await startPrinting(page)
    const printed = page.locator(".print-only .printable")
    await expect(printed).toHaveCount(1)
    const deck = await emojis(printed)
    expect(deck).toEqual(await emojis(preview))
    expect(new Set(deck).size).toBe(pairs)
    for (const e of new Set(deck)) expect(deck.filter((d) => d === e)).toHaveLength(2)

    await printA4(page)
    const box = (await printed.boundingBox())!
    expect(mm(box.height)).toBeLessThanOrEqual(277)
    // Print emulation does not apply the @page margins to the width: the
    // grid must fit the 190 mm between them.
    expect(mm((await printed.locator(".ms-grid").boundingBox())!.width)).toBeLessThanOrEqual(190.5)
    for (const c of await printed.locator(".ms-card").evaluateAll((cs) => cs.map((c) => {
      const r = c.getBoundingClientRect()
      return { x: r.x, y: r.y, w: r.width, h: r.height }
    }))) {
      expect(Math.abs(c.w - c.h)).toBeLessThan(0.5)
      expect(c.x).toBeGreaterThanOrEqual(box.x - 0.5)
      expect(c.x + c.w).toBeLessThanOrEqual(box.x + box.width + 0.5)
      expect(c.y + c.h).toBeLessThanOrEqual(box.y + box.height + 0.5)
    }
  })
}

test("backs follow their fronts, line up mirrored, and use no solid fill", async ({ page }) => {
  await english(page)
  await page.goto("/activity/memory/print/n12.back.p3")
  await expect(page.getByTestId("mem-preview").locator(".sb-page")).toHaveCount(6)
  await startPrinting(page)
  const printed = page.locator(".print-only .printable")
  await expect(printed).toHaveCount(6)
  const kinds = await printed.evaluateAll((ps) => ps.map((p) => p.querySelector(".ms-page--back") ? "back" : "front"))
  expect(kinds).toEqual(["front", "back", "front", "back", "front", "back"])
  await printA4(page)

  // Each back sits behind its card: mirrored about the page centre, same height.
  const boxes = (sel: string, i: number) => printed.nth(i).evaluate((p, sel) => {
    const pg = p.getBoundingClientRect()
    return Array.from(p.querySelectorAll(sel)).map((c) => {
      const r = c.getBoundingClientRect()
      return { left: r.left - pg.left, right: pg.right - r.right, top: r.top - pg.top, w: r.width }
    })
  }, sel)
  const fronts = await boxes(".ms-card", 0)
  const backs = await boxes(".ms-back", 1)
  expect(backs).toHaveLength(24)
  for (let k = 0; k < 24; k++) {
    expect(mm(Math.abs(fronts[k].left - backs[k].right))).toBeLessThanOrEqual(0.5)
    expect(mm(Math.abs(fronts[k].top - backs[k].top))).toBeLessThanOrEqual(0.5)
    expect(mm(Math.abs(fronts[k].w - backs[k].w))).toBeLessThanOrEqual(0.5)
  }

  // No solid fill: no dark background, no SVG shape filled with a colour.
  const solid = await printed.nth(1).evaluate((p) => {
    const dark = (c: string) => {
      const m = c.match(/rgba?\(([\d.]+), ([\d.]+), ([\d.]+)(?:, ([\d.]+))?\)/)
      if (!m || (m[4] !== undefined && +m[4] === 0)) return false
      return Math.max(+m[1], +m[2], +m[3]) < 0xdd
    }
    const out: string[] = []
    for (const el of Array.from(p.querySelectorAll("*"))) {
      const cs = getComputedStyle(el)
      if (dark(cs.backgroundColor)) out.push(`bg ${el.tagName}.${el.getAttribute("class")}`)
      if (["rect", "circle", "ellipse", "path", "polygon"].includes(el.tagName) &&
        !(cs.fill === "none" || cs.fill === "rgb(255, 255, 255)" || cs.fill.startsWith("url(")))
        out.push(`fill ${el.tagName}.${el.getAttribute("class")} ${cs.fill}`)
    }
    return out
  })
  expect(solid).toEqual([])
  // The hatch also runs under the mark: no clear (white) disc behind the
  // middle of the card, where the front picture is.
  expect(await printed.nth(1).locator(".ms-backs circle").evaluateAll((cs) =>
    cs.filter((c) => getComputedStyle(c).fill !== "none").length)).toBe(0)

  await expect(printed.nth(1).locator(".ms-note")).toHaveText("Print on both sides, flip on the long edge.")
  await expect(printed.nth(0).locator(".ms-note")).toHaveCount(0)
  for (let i = 0; i < 6; i++) expect(mm((await printed.nth(i).boundingBox())!.height)).toBeLessThanOrEqual(277)
})

test("many decks with backs: every page fits A4", async ({ page }) => {
  await english(page)
  await page.goto("/activity/memory/print/n24.back.p3")
  await startPrinting(page)
  const printed = page.locator(".print-only .printable")
  await expect(printed).toHaveCount(6)
  await printA4(page)
  for (let i = 0; i < 6; i++) expect(mm((await printed.nth(i).boundingBox())!.height)).toBeLessThanOrEqual(277)
  const pdf = (await page.pdf({ format: "A4" })).toString("latin1")
  expect(pdf.match(/\/Type\s*\/Page[^s]/g)?.length).toBe(6)
})

test("New set changes the pictures, not the recipe", async ({ page }) => {
  await english(page)
  await page.goto("/activity/memory/print/n12")
  const preview = page.getByTestId("mem-preview")
  await expect(preview.locator(".ms-card")).toHaveCount(24)
  const before = await emojis(preview)
  await page.getByTestId("mem-new").click()
  await expect.poll(() => emojis(preview)).not.toEqual(before)
  await expect(page).toHaveURL(/\/print\/memory\/n12_[0-9A-Z]{4}$/)
})

test("Memory is not in the workbook", async ({ page }) => {
  await english(page)
  await page.goto("/workbook")
  await page.locator(".btn--hero").click()
  await expect(page).toHaveURL(/\/workbook\/[0-9a-f]+$/)
  await page.locator(".wbk-add-toggle").click()
  await expect(page.locator(".wbk-add-chip").first()).toBeVisible()
  const chips = await page.locator(".wbk-add-chip").allTextContents()
  expect(chips.filter((c) => c.includes("Memory"))).toEqual([])
})

test("the in-app game still opens", async ({ page }) => {
  await english(page)
  await page.goto("/activity/memory/in-app/easy")
  await expect(page.locator(".mem-card")).toHaveCount(12)
})
