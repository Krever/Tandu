import { test, expect } from "@playwright/test"
import { guardConsole } from "./helpers"

// Each page in the preview of a sheet panel can be enlarged: a click opens
// the page large, a click (or Esc) closes it.

guardConsole(test, expect)

test("hover shows the magnifier; a click enlarges the page; a click again closes it", async ({ page }) => {
  await page.goto("/activity/sudoku/print")
  const preview = page.getByTestId("sudoku-preview").locator(".sb-preview").first()
  await expect(preview.locator(".sudoku-print-board").first()).toBeVisible()
  await expect(preview).toHaveCSS("cursor", "zoom-in")
  await preview.hover()
  await expect(preview.locator(".sb-preview__zoom")).toHaveCSS("opacity", "1")

  await preview.click()
  const zoom = page.locator(".sb-zoom")
  await expect(zoom).toBeVisible()
  await expect(zoom).toHaveCSS("cursor", "zoom-out")
  // The same page, much bigger than the preview.
  const small = (await preview.boundingBox())!.width
  const big = (await zoom.locator(".sb-zoom__page").boundingBox())!.width
  expect(big).toBeGreaterThan(2 * small)
  expect(await zoom.locator(".sudoku-print-cell").allTextContents())
    .toEqual(await preview.locator(".sudoku-print-cell").allTextContents())

  await zoom.click()
  await expect(zoom).toHaveCount(0)
})

test("the keyboard opens it (Enter) and closes it (Esc)", async ({ page }) => {
  await page.goto("/activity/maze/print")
  const preview = page.getByTestId("maze-preview").locator(".sb-preview").first()
  await expect(preview.locator(".printable")).toBeVisible()
  await preview.focus()
  await page.keyboard.press("Enter")
  await expect(page.locator(".sb-zoom")).toBeVisible()
  // Esc closes the enlarged page, not the panel.
  await page.keyboard.press("Escape")
  await expect(page.locator(".sb-zoom")).toHaveCount(0)
  await expect(page.getByTestId("cat-sheet")).toBeVisible()
})

// A sheet with no colour (only black and grey lines) has no black-and-white
// switch; a sheet with colour pictures keeps it.
for (const [id, prefix] of [["tic-tac-toe", "ttt"], ["battleships", "bs"], ["categories", "cg"]]) {
  test(`${id}: no black-and-white switch`, async ({ page }) => {
    await page.goto(`/activity/${id}/print`)
    await expect(page.getByTestId(`${prefix}-print`)).toBeVisible()
    await expect(page.getByTestId("print-bw")).toHaveCount(0)
  })
}

test("memory: the black-and-white switch shows", async ({ page }) => {
  await page.goto("/activity/memory/print")
  await expect(page.getByTestId("print-bw")).toBeVisible()
})
