import { test, expect } from "@playwright/test"
import { guardConsole, openSettings, printA4, startPrinting, stepperMinus } from "./helpers"

// The Guide Robot print page is a sheet builder: presets fill a form, a
// live preview shows the page, and the print matches the preview.

guardConsole(test, expect)

const cells = (board) => board.locator(".robot-print-cell").allTextContents()

test("presets fill the form, the preview follows, print matches it", async ({ page }) => {
  await page.goto("/activity/guide-robot/print")
  const preview = page.getByTestId("gr-preview")
  // Easy: four 5×5 boards, both tasks.
  await expect(preview.locator(".robot-print-board")).toHaveCount(4)
  expect(await cells(preview.locator(".robot-print-board").first())).toHaveLength(25)
  const write = preview.locator(".robot-print-item--write")
  const stop = preview.locator(".robot-print-item--stop")
  await expect(write).toHaveCount(2)
  await expect(stop).toHaveCount(2)
  // Write: boxes and a flag. Stop: a printed program and no flag.
  await expect(write.first().locator(".robot-print-box").first()).toBeVisible()
  await expect(write.first().locator(".robot-print-cell", { hasText: "🏁" })).toHaveCount(1)
  await expect(stop.first().locator(".robot-print-cmd")).toHaveCount(4)
  await expect(stop.first().locator(".robot-print-cell", { hasText: "🏁" })).toHaveCount(0)
  // The command key says which commands to use.
  await expect(preview.locator(".robot-print-key").first()).toContainText("↑ ↓ ← →")

  await page.getByTestId("gr-preset-medium").click()
  await expect(preview.locator(".robot-print-item--stop")).toHaveCount(0)
  await expect(preview.locator(".robot-print-key").first()).toContainText("↺")
  await expect(preview.locator(".robot-print-key").first()).toContainText("↻")
  await expect(page).toHaveURL(/\/print\/guide-robot\/write\.pp4\.s6\.turns\.w6\.l8_[0-9A-Z]{4}$/)
  // The print copies are the preview (same seed).
  await startPrinting(page)
  expect(await cells(page.locator(".print-only .robot-print-board").first()))
    .toEqual(await cells(preview.locator(".robot-print-board").first()))
  await printA4(page)
  await page.screenshot({ path: "/tmp/guide-robot-print.png", fullPage: true })
})

test("a smaller grid clamps the walls", async ({ page }) => {
  await page.goto("/activity/guide-robot/print/write.pp4.s8.arrows.w16.l5")
  await expect(page.getByTestId("gr-walls")).toContainText("16")
  await openSettings(page, "gr")
  for (let i = 0; i < 4; i++) await stepperMinus(page, "gr-size").click()
  await expect(page.getByTestId("gr-size")).toContainText("4")
  await expect(page.getByTestId("gr-walls")).toContainText("4")
})

test("the URL recipe is read back", async ({ page }) => {
  await page.goto("/activity/guide-robot/print/stop.pp2.s7.turns.w5.l9.ans.p2")
  await expect(page.getByTestId("gr-task-stop")).toHaveClass(/is-active/)
  await expect(page.getByTestId("gr-task-write")).not.toHaveClass(/is-active/)
  await expect(page.getByTestId("gr-commands-turns")).toHaveClass(/is-active/)
  await expect(page.getByTestId("gr-answers")).toHaveAttribute("aria-pressed", "true")
  // Two pages of boards and one answer page.
  await expect(page.getByTestId("gr-preview").locator(".sb-page")).toHaveCount(3)
})

test("answers: Write answers show a program, Stop answers mark the end cell", async ({ page }) => {
  await page.goto("/activity/guide-robot/print")
  await openSettings(page, "gr")
  await page.getByTestId("gr-answers").click()
  const answerPage = page.getByTestId("gr-page-1")
  const answers = answerPage.locator(".sb-answer")
  await expect(answers).toHaveCount(4)
  await expect(answers.first().locator(".sb-answer__label")).toHaveText("1·1")
  await expect(answerPage.locator(".robot-answer-program")).toHaveCount(2)
  await expect(answerPage.locator(".robot-answer-end")).toHaveCount(2)
})

test("a full answer page (16 answers) fits on one A4 sheet", async ({ page }) => {
  await page.goto("/activity/guide-robot/print/write.pp4.s6.turns.w6.l8.ans.p4")
  await expect(page.getByTestId("gr-preview").locator(".sb-page")).toHaveCount(5)
  await startPrinting(page)
  await printA4(page)
  const answerPage = page.locator(".print-only .printable").last()
  await expect(answerPage.locator(".sb-answer")).toHaveCount(16)
  // A4 is 297 mm; the @page margins leave 277 mm. 96 px per inch.
  const heightMm = (await answerPage.boundingBox())!.height / (96 / 25.4)
  expect(heightMm).toBeLessThanOrEqual(275)
})
