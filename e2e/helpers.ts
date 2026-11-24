// Helpers shared by the sheet-builder (print page) tests.

/** The "−" and "+" buttons of a stepper. */
export const stepperMinus = (page, testId: string) => page.getByTestId(testId).locator("button").first()
export const stepperPlus = (page, testId: string) => page.getByTestId(testId).locator("button").nth(1)

/** The print copies are built only while printing; this starts that, as
  * Ctrl+P does. */
export const startPrinting = (page) => page.evaluate(() => window.dispatchEvent(new Event("beforeprint")))

/** Errors that Airstream catches go to the console and do not fail a step.
  * This makes each test of the file (or of the describe block) fail on a
  * console error, and stubs `window.print`. */
export function guardConsole(test, expect) {
  let consoleErrors: string[] = []
  test.beforeEach(async ({ page }) => {
    consoleErrors = []
    page.on("console", m => { if (m.type() === "error") consoleErrors.push(m.text()) })
    page.on("pageerror", e => consoleErrors.push(e.message))
    await page.addInitScript(() => { window.print = () => {} })
  })
  test.afterEach(() => {
    expect(consoleErrors).toEqual([])
  })
}
