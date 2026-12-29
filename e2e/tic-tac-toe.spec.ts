import { test, expect } from "@playwright/test"
import { guardConsole, printA4, startPrinting } from "./helpers"

// The Tic-tac-toe / Gomoku print page: blank boards on the sheet builder,
// with no presets row and no New button.

guardConsole(test, expect)

const mm = (px: number) => px / (96 / 25.4)
const english = (page) => page.addInitScript(() => localStorage.setItem("tandu.lang", "en"))

test("no presets row, no New button; the default is 20 Tic-tac-toe boards", async ({ page }) => {
  await english(page)
  await page.goto("/activity/tic-tac-toe/print")
  const preview = page.getByTestId("ttt-preview")
  await expect(preview.locator(".tts-board")).toHaveCount(20)
  await expect(page.locator(".sb-presets")).toHaveCount(0)
  await expect(page.getByTestId("ttt-new")).toHaveCount(0)
  await expect(page.getByTestId("ttt-print")).toBeVisible()
  await expect(page.getByTestId("ttt-game-ttt")).toHaveClass(/is-active/)
  await expect(page.getByTestId("ttt-per-20")).toHaveClass(/is-active/)
  await expect(preview.locator(".printable__title")).toHaveText("Tic-tac-toe")
  // Other builders keep their presets row.
  await page.goto("/activity/memory/print")
  await expect(page.locator(".sb-presets")).toHaveCount(1)
  await expect(page.getByTestId("mem-new")).toBeVisible()
})

test("the form shows the rows of the chosen game and keeps the hidden value", async ({ page }) => {
  await english(page)
  await page.goto("/activity/tic-tac-toe/print")
  const preview = page.getByTestId("ttt-preview")
  await expect(page.getByTestId("ttt-per-6")).toBeVisible()
  await expect(page.getByTestId("ttt-size-10")).toBeHidden()

  await page.getByTestId("ttt-per-6").click()
  await expect(page).toHaveURL(/\/print\/tic-tac-toe\/ttt\.pp6\.s10_[0-9A-Z]{4}$/)
  await expect(preview.locator(".tts-board")).toHaveCount(6)

  await page.getByTestId("ttt-game-gomoku").click()
  await expect(page).toHaveURL(/\/print\/tic-tac-toe\/gomoku\.pp6\.s10_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("ttt-per-6")).toBeHidden()
  await expect(page.getByTestId("ttt-size-10")).toBeVisible()
  await expect(preview.locator(".tts-board")).toHaveCount(2)
  await expect(preview.locator(".printable__title")).toHaveText("Gomoku")

  await page.getByTestId("ttt-size-15").click()
  await expect(page).toHaveURL(/\/print\/tic-tac-toe\/gomoku\.pp6\.s15_[0-9A-Z]{4}$/)
  await expect(preview.locator(".tts-board")).toHaveCount(1)

  // Back to Tic-tac-toe: 6 boards, as before.
  await page.getByTestId("ttt-game-ttt").click()
  await expect(page).toHaveURL(/\/print\/tic-tac-toe\/ttt\.pp6\.s15_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("ttt-per-6")).toHaveClass(/is-active/)
  await expect(preview.locator(".tts-board")).toHaveCount(6)
})

test("the URL recipe is read back, with the pages", async ({ page }) => {
  await english(page)
  await page.goto("/activity/tic-tac-toe/print/gomoku.pp20.s15.p3")
  await expect(page.getByTestId("ttt-game-gomoku")).toHaveClass(/is-active/)
  await expect(page.getByTestId("ttt-size-15")).toHaveClass(/is-active/)
  await expect(page.getByTestId("ttt-preview").locator(".sb-page")).toHaveCount(3)
  await expect(page.getByTestId("ttt-page-label-1")).toHaveText("Page 2 of 3")
  await expect(page.getByTestId("ttt-pages")).toContainText("3")
})

test("a bad URL recipe gives a valid page", async ({ page }) => {
  await english(page)
  await page.goto("/activity/tic-tac-toe/print/zzz.pp99.s0")
  await expect(page.getByTestId("ttt-preview").locator(".tts-board")).toHaveCount(20)
  await expect(page.getByTestId("ttt-per-20")).toHaveClass(/is-active/)
})

const RECIPES: [string, number][] = [
  ["ttt.pp6.s10", 6], ["ttt.pp12.s10", 12], ["ttt.pp20.s10", 20], ["gomoku.pp20.s10", 2], ["gomoku.pp20.s15", 1],
]

for (const [token, boards] of RECIPES) {
  test(`${token}: print equals preview, the boards fit the preview and A4`, async ({ page }) => {
    await english(page)
    await page.goto(`/activity/tic-tac-toe/print/${token}.p2`)
    // The first page of the preview.
    const preview = page.getByTestId("ttt-page-0").locator(".sb-preview")
    await expect(page.getByTestId("ttt-preview").locator(".sb-page")).toHaveCount(2)
    await expect(preview.locator(".tts-board")).toHaveCount(boards)
    // The boards stay in the preview frame.
    const frame = (await preview.boundingBox())!
    for (const b of await preview.locator(".tts-board").evaluateAll((bs) => bs.map((b) => {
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
    await expect(printed.nth(0).locator(".tts-board")).toHaveCount(boards)
    expect(await printed.nth(0).locator(".tts-page").innerHTML()).toEqual(await preview.locator(".tts-page").innerHTML())

    await printA4(page)
    for (let i = 0; i < 2; i++) {
      const box = (await printed.nth(i).boundingBox())!
      expect(mm(box.height)).toBeLessThanOrEqual(277)
      for (const b of await printed.nth(i).locator(".tts-board").evaluateAll((bs) => bs.map((b) => {
        const r = b.getBoundingClientRect()
        return { x: r.x, y: r.y, w: r.width, h: r.height }
      }))) {
        expect(Math.abs(b.w - b.h)).toBeLessThan(0.5)
        expect(b.x).toBeGreaterThanOrEqual(box.x - 0.5)
        expect(b.x + b.w).toBeLessThanOrEqual(box.x + box.width + 0.5)
        expect(b.y + b.h).toBeLessThanOrEqual(box.y + box.height + 0.5)
      }
    }
    // Print emulation does not apply the @page margins to the width: the
    // boards (with their gaps) must fit the 190 mm between them.
    const span = await printed.nth(0).locator(".tts-board").evaluateAll((bs) => {
      const rs = bs.map((b) => b.getBoundingClientRect())
      return Math.max(...rs.map((r) => r.right)) - Math.min(...rs.map((r) => r.left))
    })
    expect(mm(span)).toBeLessThanOrEqual(190.5)
    const pdf = (await page.pdf({ format: "A4" })).toString("latin1")
    expect(pdf.match(/\/Type\s*\/Page[^s]/g)?.length).toBe(2)
  })
}

test("the paper mode still shows the rules, and the in-app game opens", async ({ page }) => {
  await english(page)
  await page.goto("/activity/tic-tac-toe/paper")
  await expect(page.locator(".rules-card")).toBeVisible()
  await page.goto("/activity/tic-tac-toe/in-app/classic")
  await expect(page.locator(".ttt-board .cell")).toHaveCount(9)
})

test("the play side shows the two ways to play, no print tile", async ({ page }) => {
  await english(page)
  await page.goto("/activity/tic-tac-toe")
  await expect(page.getByTestId("mode-in-app")).toBeVisible()
  await expect(page.getByTestId("mode-paper")).toBeVisible()
  await expect(page.getByTestId("mode-print")).toHaveCount(0)
  await expect(page.getByTestId("also-printable")).toBeVisible()
})
