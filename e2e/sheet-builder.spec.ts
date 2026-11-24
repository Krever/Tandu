import { test, expect } from "@playwright/test"
import { guardConsole } from "./helpers"

// The preview of every sheet builder can be enlarged: a click opens the
// page large, a click (or Esc) closes it.

guardConsole(test, expect)

test("hover shows the magnifier; a click enlarges the page; a click again closes it", async ({ page }) => {
  await page.goto("/activity/sudoku/print")
  const preview = page.getByTestId("sudoku-preview")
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
  const preview = page.getByTestId("maze-preview")
  await preview.focus()
  await page.keyboard.press("Enter")
  await expect(page.locator(".sb-zoom")).toBeVisible()
  await page.keyboard.press("Escape")
  await expect(page.locator(".sb-zoom")).toHaveCount(0)
})
