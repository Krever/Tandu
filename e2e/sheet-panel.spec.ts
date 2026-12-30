import { test, expect } from "@playwright/test"
import { guardConsole, startPrinting, stepperPlus } from "./helpers"

// The sheet panel of the print catalog: one place for each sheet, with all
// its pages, the print code, Print and Add to book. The code is in the
// address and in the footer of each page; the same code gives the same
// pages again, in the catalog and in the book.

guardConsole(test, expect)

const english = (page) => page.addInitScript(() => localStorage.setItem("tandu.lang", "en"))
const books = (page) => page.evaluate(() => JSON.parse(localStorage.getItem("tandu.workbook.books") ?? "[]"))
const cells = (board) => board.locator(".sudoku-print-cell").allTextContents()
const CODE = /_[0-9A-Z]{4}$/

test("a tap on a card opens the panel; the address keeps settings, pages and code; Close goes back", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  await page.getByTestId("cat-open-8").click()
  const panel = page.getByTestId("cat-sheet")
  await expect(panel).toBeVisible()
  await expect(panel).toHaveAttribute("role", "dialog")
  await expect(page.getByTestId("cat-sheet-title")).toHaveText("Shapes 4×4 · Easy")
  await expect(page).toHaveURL(/\/print\/sudoku\/g4\.shapes\.easy\.pp6_[0-9A-Z]{4}$/)
  const code = await page.getByTestId("sudoku-code-value").textContent()
  expect(page.url().endsWith(`_${code}`)).toBe(true)
  // One page now: one labelled page in the preview.
  await expect(page.getByTestId("sudoku-page-label-0")).toHaveText("Page 1 of 1")
  await stepperPlus(page, "sudoku-pages").click()
  await expect(page.getByTestId("sudoku-page-label-1")).toHaveText("Page 2 of 2")
  await expect(page).toHaveURL(new RegExp(`\\.p2_${code}$`))
  await expect(page.getByTestId("sudoku-print")).toHaveText("Print · 2 pages")
  // A changed setting: the title says Custom.
  await page.getByTestId("sudoku-settings").locator("summary").click()
  await page.getByTestId("sudoku-per-page-2").click()
  await expect(page.getByTestId("cat-sheet-title")).toHaveText("Shapes 4×4 · Custom")
  // Close: back to the catalog, the card has the focus.
  await page.getByTestId("cat-sheet-close").click()
  await expect(panel).toHaveCount(0)
  await expect(page).toHaveURL(/\/print$/)
  await expect(page.getByTestId("cat-open-8")).toBeFocused()
  // Close went back in the history: Forward opens the panel again, Back
  // closes it.
  await page.goForward()
  await expect(panel).toBeVisible()
  await page.goBack()
  await expect(panel).toHaveCount(0)
})

test("the same address gives the same pages; each page footer has the code; the print is the preview", async ({ page }) => {
  await english(page)
  await page.goto("/print/sudoku/g6.shapes.medium.pp6.p2_7K2Q")
  const preview = page.getByTestId("sudoku-preview")
  await expect(page.getByTestId("sudoku-code-value")).toHaveText("7K2Q")
  await expect(preview.locator(".sb-page")).toHaveCount(2)
  const marks = preview.locator("[data-testid=page-mark]")
  await expect(marks).toHaveText(["Medium · Code 7K2Q · 1/2", "Medium · Code 7K2Q · 2/2"])
  const first = await cells(preview.locator(".sudoku-print-board").first())
  await page.reload()
  await expect(page.getByTestId("sudoku-code-value")).toHaveText("7K2Q")
  await expect(preview.locator(".sudoku-print-board").first()).toBeVisible()
  expect(await cells(preview.locator(".sudoku-print-board").first())).toEqual(first)
  await startPrinting(page)
  await expect(page.locator(".print-only .printable")).toHaveCount(2)
  expect(await cells(page.locator(".print-only .sudoku-print-board").first())).toEqual(first)
  await expect(page.locator(".print-only [data-testid=page-mark]")).toHaveText(["Medium · Code 7K2Q · 1/2", "Medium · Code 7K2Q · 2/2"])
  // The catalog pages are not printed with the sheet.
  await expect(page.locator(".print-only .cat-print-page")).toHaveCount(0)
})

test("the code chip: a typed code gives its pages; a bad code shows a message; Esc keeps the old code", async ({ page }) => {
  await english(page)
  await page.goto("/print/sudoku/g6.shapes.medium.pp6_7K2Q")
  const preview = page.getByTestId("sudoku-preview")
  await expect(preview.locator(".sudoku-print-board").first()).toBeVisible()
  const a = await cells(preview.locator(".sudoku-print-board").first())
  // New game: another code and other pages.
  await page.getByTestId("sudoku-new").click()
  await expect(page.getByTestId("sudoku-code-value")).not.toHaveText("7K2Q")
  await expect.poll(() => cells(preview.locator(".sudoku-print-board").first())).not.toEqual(a)
  // A bad code.
  await page.getByTestId("sudoku-code").click()
  const field = page.getByTestId("sudoku-code-input")
  await expect(field).toBeFocused()
  await field.fill("7K2U")
  await field.press("Enter")
  await expect(page.getByTestId("sudoku-code-error")).toBeVisible()
  await expect(field).toHaveAttribute("aria-invalid", "true")
  // Esc closes the field, not the panel.
  await field.press("Escape")
  await expect(field).toHaveCount(0)
  await expect(page.getByTestId("cat-sheet")).toBeVisible()
  // A good code, in lower case: the pages of 7K2Q again.
  await page.getByTestId("sudoku-code").click()
  await field.fill("7k2q")
  await field.press("Enter")
  await expect(page.getByTestId("sudoku-code-value")).toHaveText("7K2Q")
  await expect(page).toHaveURL(/_7K2Q$/)
  await expect.poll(() => cells(preview.locator(".sudoku-print-board").first())).toEqual(a)
})

test("Answers on keeps the level; answer pages are labelled", async ({ page }) => {
  await english(page)
  await page.goto("/print/sudoku/g6.shapes.medium.pp6_7K2Q")
  await page.getByTestId("sudoku-settings").locator("summary").click()
  await page.getByTestId("sudoku-answers").click()
  await expect(page.getByTestId("sudoku-page-label-1")).toHaveText("Answers")
  await expect(page.getByTestId("sudoku-preset-custom")).toHaveCount(0)
  await expect(page.getByTestId("sudoku-preset-medium")).toHaveClass(/is-active/)
  await expect(page.getByTestId("cat-sheet-title")).toHaveText("Shapes 6×6 · Medium")
  await expect(page.getByTestId("sudoku-print")).toHaveText("Print · 2 pages")
})

test("old print addresses open the panel; the play page links to it", async ({ page }) => {
  await english(page)
  await page.goto("/activity/maze/print/s11.winding.few.pp4.p2")
  await expect(page.getByTestId("cat-sheet")).toBeVisible()
  await expect(page).toHaveURL(new RegExp(`/print/maze/s11\\.winding\\.few\\.pp4\\.p2${CODE.source}`))
  await expect(page.getByTestId("maze-preview").locator(".sb-page")).toHaveCount(2)
  await page.goto("/tool/paper/squared.s")
  await expect(page).toHaveURL(/\/print\/paper\/squared\.s_[0-9A-Z]{4}$/)
  // Paper does not use the code: no code chip, no code in the footer.
  await expect(page.getByTestId("paper-code")).toHaveCount(0)
  await expect(page.getByTestId("paper-preview").locator("[data-testid=page-mark]")).not.toContainText("Code")
  await page.goto("/activity/sudoku/print")
  await expect(page).toHaveURL(/\/print\/sudoku\/g4\.shapes\.easy\.pp6_[0-9A-Z]{4}$/)
  // An activity with no sheet keeps its own page.
  await page.goto("/activity/chess/print")
  await expect(page).toHaveURL(/\/activity\/chess\/print$/)
  await expect(page.getByTestId("cat-sheet")).toHaveCount(0)
  // From the play side: "Also printable" opens the panel.
  await page.goto("/activity/maze")
  await page.getByTestId("also-printable").click()
  await expect(page.getByTestId("cat-sheet")).toBeVisible()
  await expect(page).toHaveURL(/\/print\/maze\//)
})

test("How to play is a fold; Also playable opens the game", async ({ page }) => {
  await english(page)
  await page.goto("/print/battleships/s10.n10")
  const fold = page.getByTestId("cat-howto")
  await expect(fold.locator(".rules-card")).toBeHidden()
  await fold.locator("summary").click()
  await expect(fold.locator(".rules-card")).toBeVisible()
  await page.getByTestId("also-playable").click()
  await expect(page).toHaveURL(/\/activity\/battleships$/)
})

test("Add to book keeps the code: the book shows and prints the same pages", async ({ page }) => {
  await english(page)
  await page.goto("/print/sudoku/g6.shapes.medium.pp6.p2_7K2Q")
  const preview = page.getByTestId("sudoku-preview")
  await expect(preview.locator(".sudoku-print-board").first()).toBeVisible()
  const first = await cells(preview.locator(".sudoku-print-board").first())
  await page.getByTestId("cat-add-name").fill("Ola")
  await expect(page.getByTestId("cat-add-go")).toHaveText("Add to “Ola”")
  await page.getByTestId("cat-add-go").click()
  await expect(page.getByTestId("cat-sheet")).toHaveCount(0)
  await expect(page).toHaveURL(/\/print$/)
  const saved = await books(page)
  expect(saved[0].name).toBe("Ola")
  expect(saved[0].rows).toEqual([{ s: "sudoku", c: 2, p: "g6.shapes.medium.pp6", k: "7K2Q" }])
  await page.getByTestId("cat-bar-open").click()
  await page.getByTestId("wbk-row-summary").click()
  const row = page.locator(".wbk-settings")
  await expect(row.getByTestId("sudoku-code-value")).toHaveText("7K2Q")
  await expect(row.locator(".sb-page")).toHaveCount(2)
  await expect(row.locator(".sudoku-print-board").first()).toBeVisible()
  expect(await cells(row.locator(".sudoku-print-board").first())).toEqual(first)
})

test("print the book: the window prints the preview; New pages gives a book code; a typed book code gives its pages", async ({ page }) => {
  await english(page)
  await page.addInitScript(() => {
    if (localStorage.getItem("tandu.test.seeded")) return
    localStorage.setItem("tandu.test.seeded", "1")
    localStorage.setItem("tandu.workbook.books", JSON.stringify([
      { id: "b1", cover: true, name: "Ola", emoji: "🦊", rows: [{ s: "sudoku", c: 1, p: "g4.shapes.easy.pp6", k: "7K2Q" }] }
    ]))
  })
  await page.goto("/workbook/b1")
  await page.getByTestId("wbk-row-summary").click()
  const row = page.locator(".wbk-settings")
  await expect(row.locator(".sudoku-print-board").first()).toBeVisible()
  const first = await cells(row.locator(".sudoku-print-board").first())
  await page.locator(".wbk-print-btn").click()
  const dlg = page.getByTestId("wbk-print-dialog")
  await expect(dlg).toBeVisible()
  await expect(page.getByTestId("wbk-book-code-value")).toHaveText("––––")
  // Print: the pages of the preview.
  await page.getByTestId("wbk-print-go").click()
  await expect(dlg).toBeHidden()
  await expect(page.locator(".print-only .sudoku-print-board").first()).toBeAttached()
  expect(await cells(page.locator(".print-only .sudoku-print-board").first())).toEqual(first)
  await expect(page.locator(".print-only [data-testid=page-mark]")).toHaveText("Easy · Code 7K2Q")
  await expect(page.getByTestId("wbk-cover-code")).toHaveCount(0)
  // New pages: a book code, and the row changes at once.
  await page.locator(".wbk-print-btn").click()
  await page.getByTestId("wbk-new-pages").click()
  const bookCode = await page.getByTestId("wbk-book-code-value").textContent()
  expect(bookCode).toMatch(/^[0-9A-Z]{4}$/)
  await expect(row.getByTestId("sudoku-code-value")).not.toHaveText("7K2Q")
  const second = await cells(row.locator(".sudoku-print-board").first())
  await page.getByTestId("wbk-print-go").click()
  await expect(page.getByTestId("wbk-cover-code")).toHaveText(`Book code ${bookCode}`)
  // Another code, then the book code of before: its pages again.
  await page.locator(".wbk-print-btn").click()
  await page.getByTestId("wbk-new-pages").click()
  await expect(page.getByTestId("wbk-book-code-value")).not.toHaveText(bookCode!)
  await page.getByTestId("wbk-book-code").click()
  await page.getByTestId("wbk-book-code-input").fill(bookCode!)
  await page.getByTestId("wbk-book-code-input").press("Enter")
  await expect(page.getByTestId("wbk-book-code-value")).toHaveText(bookCode!)
  await expect.poll(() => cells(row.locator(".sudoku-print-board").first())).toEqual(second)
  // Esc closes the window.
  await page.keyboard.press("Escape")
  await expect(dlg).toBeHidden()
  const saved = await books(page)
  expect(saved[0].k).toBe(bookCode)
})

// ---------- the level choice and the settings fold ----------

test("the level comes first; the settings are in a fold, closed on a level, open on own settings", async ({ page }) => {
  await english(page)
  await page.goto("/print/sudoku/g6.shapes.medium.pp6_7K2Q")
  const level = page.locator(".cat-sheet .sb-level")
  await expect(level).toContainText("Level")
  await expect(page.getByTestId("sudoku-preset-medium")).toHaveClass(/is-active/)
  const fold = page.getByTestId("sudoku-settings")
  await expect(fold).not.toHaveAttribute("open")
  await expect(page.getByTestId("sudoku-size-9")).toBeHidden()
  // The order in the form column: the level, the fold, then How to play.
  const y = async (l) => (await l.boundingBox())!.y
  expect(await y(level)).toBeLessThan(await y(fold))
  expect(await y(fold)).toBeLessThan(await y(page.getByTestId("cat-howto")))
  // A change in the fold: no level is active, a Custom mark shows, and
  // the fold says that the settings are your own.
  await fold.locator("summary").click()
  await page.getByTestId("sudoku-size-9").click()
  await expect(page.locator("button[data-testid^=sudoku-preset-].is-active")).toHaveCount(0)
  await expect(page.getByTestId("sudoku-preset-custom")).toHaveText("Custom")
  await expect(fold.locator(".sb-settings__note")).toHaveText("Your own settings")
  await expect(page.getByTestId("cat-sheet-title")).toContainText("Custom")
  // A level again: the mark and the note go.
  await page.getByTestId("sudoku-preset-hard").click()
  await expect(page.getByTestId("sudoku-preset-custom")).toHaveCount(0)
  await expect(fold.locator(".sb-settings__note")).toHaveCount(0)
  // A reload on own settings opens with the fold open.
  await page.getByTestId("sudoku-per-page-1").click()
  await page.reload()
  await expect(page.getByTestId("sudoku-settings")).toHaveAttribute("open")
  await expect(page.getByTestId("sudoku-per-page-1")).toHaveClass(/is-active/)
  await expect(page.getByTestId("sudoku-preset-custom")).toBeVisible()
})

test("a sheet with one setup has no level and no fold", async ({ page }) => {
  await english(page)
  await page.goto("/print/paper/lined.m")
  await expect(page.getByTestId("cat-sheet")).toBeVisible()
  await expect(page.locator(".cat-sheet .sb-level")).toHaveCount(0)
  await expect(page.getByTestId("paper-settings")).toHaveCount(0)
  // The form shows at once.
  await expect(page.getByTestId("paper-kind-lined")).toBeVisible()
})

test("phone: the panel scrolls as one; Print and Add stay at the bottom", async ({ page }) => {
  await english(page)
  await page.setViewportSize({ width: 390, height: 844 })
  await page.goto("/print/sudoku/g6.shapes.medium.pp6_7K2Q")
  const print = page.getByTestId("sudoku-print")
  const add = page.getByTestId("cat-add-go")
  await expect(print).toBeInViewport()
  await expect(add).toBeInViewport()
  // Print and Add are side by side, at the bottom of the screen.
  const p = (await print.boundingBox())!, a = (await add.boundingBox())!
  expect(Math.abs(p.y - a.y)).toBeLessThan(2)
  expect(p.y + p.height).toBeGreaterThan(844 - 120)
  // The page count is in the scroll, after the form; at the end of the
  // scroll the buttons are still there, and nothing is under them.
  const stepper = page.getByTestId("sudoku-pages")
  await stepper.scrollIntoViewIfNeeded()
  await expect(stepper).toBeInViewport()
  const st = (await stepper.boundingBox())!
  const p2 = (await print.boundingBox())!
  expect(st.y + st.height).toBeLessThanOrEqual(p2.y)
  await expect(print).toBeInViewport()
  // No side scroll.
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(390)
})

// ---------- the print window of the catalog ----------

test("the catalog print button opens the print window: black and white, Close and Print", async ({ page }) => {
  await english(page)
  await page.goto("/print")
  // No toolbar row with a big button and a switch any more.
  await expect(page.getByTestId("print-bw")).toHaveCount(0)
  const open = page.getByTestId("cat-print")
  await expect(open).toContainText("Print the catalog")
  // The button is in the title row, at its end.
  const t = (await page.locator(".cat-head .h2").boundingBox())!, b = (await open.boundingBox())!
  expect(Math.abs((t.y + t.height / 2) - (b.y + b.height / 2))).toBeLessThan(12)
  expect(b.x).toBeGreaterThan(t.x + t.width)
  await open.click()
  const win = page.getByTestId("cat-print-window")
  await expect(win).toBeVisible()
  await expect(win).toHaveAttribute("role", "dialog")
  await expect(win).toContainText("9 on each A4 sheet")
  await expect(win).toContainText("Also for all other printing")
  // The switch is the one setting for all printing.
  await win.getByTestId("print-bw").click()
  expect(await page.evaluate(() => localStorage.getItem("tandu.printBw"))).toBe("true")
  await expect(page.locator("html")).toHaveClass(/print-bw/)
  // Close: no print.
  await page.getByTestId("cat-print-close").click()
  await expect(win).toHaveCount(0)
  await expect(open).toBeFocused()
  await expect(page.locator(".print-only .cat-print-page")).toHaveCount(0)
  // Esc closes it too.
  await open.click()
  await page.keyboard.press("Escape")
  await expect(win).toHaveCount(0)
  // Print: the window closes and the catalog pages are made for print.
  await open.click()
  await page.getByTestId("cat-print-go").click()
  await expect(win).toHaveCount(0)
  await expect(page.locator(".print-only .cat-print-page").first()).toBeAttached()
})

test("phone: the catalog title and its print button fit", async ({ page }) => {
  await english(page)
  await page.setViewportSize({ width: 360, height: 740 })
  await page.goto("/print")
  const open = page.getByTestId("cat-print")
  await expect(open).toBeInViewport()
  const b = (await open.boundingBox())!
  expect(b.x + b.width).toBeLessThanOrEqual(360)
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(360)
})
