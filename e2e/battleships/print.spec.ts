import { test, expect } from "@playwright/test"
import { guardConsole, openSettings, printA4, startPrinting, stepperMinus } from "../helpers"

// The Battleships sheet panel: one game per A4 page on the sheet builder,
// with presets (a board with its full fleet), board, ships and "ships
// already placed"; no name line, no rules print. Old /activity/.../print
// addresses open the panel at /print/battleships/...; a print code is
// only there when the ships are placed (else the pages do not use it).

guardConsole(test, expect)

const mm = (px: number) => px / (96 / 25.4)
const english = (page) => page.addInitScript(() => localStorage.setItem("tandu.lang", "en"))

test("the bare page opens on Easy: 6×6 with 5 ships", async ({ page }) => {
  await english(page)
  await page.goto("/activity/battleships/print")
  await expect(page.getByTestId("bs-preset-easy")).toHaveClass(/is-active/)
  await expect(page.getByTestId("bs-board-6")).toHaveClass(/is-active/)
  await expect(page.getByTestId("bs-preview").locator(".bss-fleet-ship")).toHaveCount(10)
})

test("presets, no New button, no Print rules, no name line; Hard is 10×10 with 10 ships", async ({ page }) => {
  await english(page)
  await page.goto("/activity/battleships/print/s10.n10")
  const preview = page.getByTestId("bs-preview")
  await expect(preview.locator(".sb-page")).toHaveCount(1)
  await expect(preview.locator(".bss-half")).toHaveCount(2)
  await expect(preview.locator("svg.bss-grid")).toHaveCount(4)
  await expect(preview.locator(".bss-cut")).toHaveCount(1)
  await expect(preview.locator(".bss-fleet-ship")).toHaveCount(20)
  await expect(preview.locator(".bss-ship")).toHaveCount(0)
  await expect(preview.locator(".bss-grid--own .bss-grid__coord")).toHaveCount(40)
  await expect(page.getByTestId("bs-preset-hard")).toHaveClass(/is-active/)
  await expect(preview.locator(".bss-head")).toHaveText(["Player 1", "Player 2"])
  await expect(page.getByTestId("bs-new")).toHaveCount(0)
  await expect(page.getByTestId("bs-code")).toHaveCount(0)
  await expect(page.getByRole("button", { name: "Print rules" })).toHaveCount(0)
  // The rules are in the How to play fold.
  await page.getByTestId("cat-howto").locator("summary").click()
  await expect(page.locator(".rules-card")).toBeVisible()
  await expect(page.getByTestId("bs-board-10")).toHaveClass(/is-active/)
  await expect(page.getByTestId("bs-ships")).toContainText("10")
  await expect(preview.locator(".printable__title")).toHaveText("Battleships — boards for two players")
})

test("a board change clamps the ships; the URL follows", async ({ page }) => {
  await english(page)
  await page.goto("/activity/battleships/print/s10.n10")
  const preview = page.getByTestId("bs-preview")
  await openSettings(page, "bs")
  await page.getByTestId("bs-board-6").click()
  await expect(page).toHaveURL(/\/print\/battleships\/s6\.n5_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("bs-ships")).toContainText("5")
  await expect(preview.locator(".bss-fleet-ship")).toHaveCount(10)
  await expect(preview.locator(".bss-grid--own .bss-grid__coord")).toHaveCount(24)
  await page.getByTestId("bs-board-10").click()
  await expect(page).toHaveURL(/\/print\/battleships\/s10\.n5_[0-9A-Z]{4}$/)
  await stepperMinus(page, "bs-ships").click()
  await expect(page).toHaveURL(/\/print\/battleships\/s10\.n4_[0-9A-Z]{4}$/)
  await stepperMinus(page, "bs-ships").click()
  await stepperMinus(page, "bs-ships").click()
  await expect(page).toHaveURL(/\/print\/battleships\/s10\.n2_[0-9A-Z]{4}$/)
  await expect(stepperMinus(page, "bs-ships")).toBeDisabled()
  await expect(preview.locator(".bss-fleet-ship")).toHaveCount(4)
})

test("placed ships are on both My fleet grids only; New makes new places", async ({ page }) => {
  await english(page)
  await page.goto("/activity/battleships/print/s8.n7")
  const preview = page.getByTestId("bs-preview")
  await openSettings(page, "bs")
  await page.getByTestId("bs-placed").click()
  await expect(page).toHaveURL(/\/print\/battleships\/s8\.n7\.placed_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("bs-new")).toBeVisible()
  await expect(page.getByTestId("bs-code")).toBeVisible()
  await expect(preview.locator("[data-testid=page-mark]")).toContainText("Code")
  await expect(preview.locator(".bss-grid--own .bss-ship")).toHaveCount(14)
  await expect(preview.locator(".bss-half--p1 .bss-grid--own .bss-ship")).toHaveCount(7)
  await expect(preview.locator(".bss-grid--enemy .bss-ship")).toHaveCount(0)
  const before = await preview.locator(".bss-page").innerHTML()
  await page.getByTestId("bs-new").click()
  await expect.poll(() => preview.locator(".bss-page").innerHTML()).not.toEqual(before)
  await page.getByTestId("bs-placed").click()
  await expect(page).toHaveURL(/\/print\/battleships\/s8\.n7_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("bs-new")).toHaveCount(0)
  await expect(preview.locator(".bss-ship")).toHaveCount(0)
})

test("the URL recipe is read back, with all its pages in the preview", async ({ page }) => {
  await english(page)
  await page.goto("/activity/battleships/print/s6.n3.placed.p3")
  await expect(page.getByTestId("bs-board-6")).toHaveClass(/is-active/)
  await expect(page.getByTestId("bs-placed")).toHaveClass(/is-on/)
  await expect(page.getByTestId("bs-preview").locator(".sb-page")).toHaveCount(3)
  await expect(page.getByTestId("bs-page-label-1")).toHaveText("Page 2 of 3")
  await expect(page.getByTestId("bs-page-1").locator(".bss-grid--own .bss-ship")).toHaveCount(6)
})

test("a bad URL recipe gives a valid page", async ({ page }) => {
  await english(page)
  await page.goto("/activity/battleships/print/zzz.s99.n0")
  await expect(page.getByTestId("bs-board-10")).toHaveClass(/is-active/)
  await expect(page.getByTestId("bs-preview").locator(".bss-fleet-ship")).toHaveCount(4)
})

for (const token of ["s6.n5", "s8.n7", "s10.n10"]) {
  test(`${token}.placed: print equals preview, every page fits the preview and A4`, async ({ page }) => {
    await english(page)
    await page.goto(`/activity/battleships/print/${token}.placed.p2`)
    const preview = page.getByTestId("bs-page-0").locator(".sb-preview")
    await expect(preview.locator(".bss-grid--own .bss-ship").first()).toBeVisible()
    const frame = (await preview.boundingBox())!
    for (const b of await preview.locator("svg.bss-grid, .bss-fleet__ships").evaluateAll((bs) => bs.map((b) => {
      const r = b.getBoundingClientRect()
      return { x: r.x, y: r.y, w: r.width, h: r.height }
    }))) {
      expect(b.x).toBeGreaterThanOrEqual(frame.x - 0.5)
      expect(b.x + b.w).toBeLessThanOrEqual(frame.x + frame.width + 0.5)
      expect(b.y + b.h).toBeLessThanOrEqual(frame.y + frame.height + 0.5)
    }

    await startPrinting(page)
    const printed = page.locator(".print-only .printable")
    await expect(printed).toHaveCount(2)
    expect(await printed.nth(0).locator(".bss-page").innerHTML()).toEqual(await preview.locator(".bss-page").innerHTML())

    await printA4(page)
    for (let i = 0; i < 2; i++) {
      const box = (await printed.nth(i).boundingBox())!
      expect(mm(box.height)).toBeLessThanOrEqual(277)
      for (const b of await printed.nth(i).locator("svg.bss-grid, .bss-fleet__ships, .bss-rule").evaluateAll((bs) => bs.map((b) => {
        const r = b.getBoundingClientRect()
        return { x: r.x, y: r.y, w: r.width, h: r.height }
      }))) {
        expect(b.x).toBeGreaterThanOrEqual(box.x - 0.5)
        expect(b.x + b.w).toBeLessThanOrEqual(box.x + box.width + 0.5)
        expect(b.y + b.h).toBeLessThanOrEqual(box.y + box.height + 0.5)
      }
      // The rule line is not cut off by its half.
      const rule = printed.nth(i).locator(".bss-rule").first()
      expect(await rule.evaluate((el) => el.scrollHeight <= el.clientHeight + 1)).toBe(true)
    }
    // The grids keep their full size on paper (74 mm).
    const w = (await printed.nth(0).locator("svg.bss-grid").first().boundingBox())!.width
    expect(mm(w)).toBeGreaterThan(73)
    const pdf = (await page.pdf({ format: "A4" })).toString("latin1")
    expect(pdf.match(/\/Type\s*\/Page[^s]/g)?.length).toBe(2)
  })
}

for (const lang of ["en", "pl", "es", "fr", "de"]) {
  test(`${lang}: the texts of a half are not cut off in print`, async ({ page }) => {
    await page.addInitScript((l) => localStorage.setItem("tandu.lang", l), lang)
    await page.goto("/activity/battleships/print/s6.n5.placed")
    await expect(page.getByTestId("bs-preview").locator(".bss-ship").first()).toBeVisible()
    await startPrinting(page)
    await printA4(page)
    const halves = page.locator(".print-only .bss-half")
    await expect(halves).toHaveCount(2)
    for (let i = 0; i < 2; i++) {
      const cut = await halves.nth(i).evaluate((half) => {
        const box = half.getBoundingClientRect()
        return Array.from(half.querySelectorAll(".bss-rule, .bss-head, .bss-board__label, .bss-fleet__label"))
          .filter((el) => el.scrollHeight > el.clientHeight + 1 || el.scrollWidth > el.clientWidth + 1 ||
            el.getBoundingClientRect().bottom > box.bottom + 0.5)
          .map((el) => el.className)
      })
      expect(cut).toEqual([])
    }
  })
}

test("the in-app game still opens", async ({ page }) => {
  await english(page)
  await page.goto("/activity/battleships/in-app")
  await expect(page.getByTestId("bs-game")).toBeVisible()
})

test("a preset sets the board and the ships and keeps the ships placed", async ({ page }) => {
  await english(page)
  await page.goto("/activity/battleships/print")
  const preview = page.getByTestId("bs-preview")
  await openSettings(page, "bs")
  await page.getByTestId("bs-placed").click()
  await page.getByTestId("bs-preset-easy").click()
  await expect(page).toHaveURL(/\/print\/battleships\/s6\.n5\.placed_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("bs-preset-easy")).toHaveClass(/is-active/)
  await expect(preview.locator(".bss-grid--own .bss-grid__coord")).toHaveCount(24)
  await expect(page.getByTestId("bs-new")).toBeVisible()
  await page.getByTestId("bs-preset-medium").click()
  await expect(page).toHaveURL(/\/print\/battleships\/s8\.n7\.placed_[0-9A-Z]{4}$/)
  // A ship count that is not the full fleet matches no preset: the
  // Custom mark shows.
  await stepperMinus(page, "bs-ships").click()
  await expect(page.locator("button[data-testid^=bs-preset-].is-active")).toHaveCount(0)
  await expect(page.getByTestId("bs-preset-custom")).toBeVisible()
})
