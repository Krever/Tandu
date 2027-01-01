import { test, expect, Page } from "@playwright/test"

const COLS = 7
const ROWS = 6

// Tap the top cell of a column; the disc drops to the lowest free cell.
const dropIn = (page: Page, col: number) =>
  page.locator(`.c4-cell[data-col="${col}"]`).first().click()

test("two players: discs stack and four in a column wins", async ({ page }) => {
  await page.goto("/activity/four-in-a-row/in-app/friend")
  const cells = page.locator(".c4-cell")
  await expect(cells).toHaveCount(COLS * ROWS)

  // First disc lands on the bottom row.
  await dropIn(page, 3)
  await expect(cells.nth((ROWS - 1) * COLS + 3).locator(".c4-disc--p1")).toBeVisible()

  // P1 stacks column 3, P2 answers in column 4: P1 completes four vertically.
  for (const col of [4, 3, 4, 3, 4, 3]) await dropIn(page, col)

  await expect(page.locator(".c4-board .c4-disc--p1")).toHaveCount(4)
  await expect(page.locator(".c4-board .c4-disc--p2")).toHaveCount(3)
  await expect(page.locator(".cell--win")).toHaveCount(4)
  await expect(page.getByTestId("c4-status")).toContainText("Player 1")

  // The board is locked once the game is over.
  await dropIn(page, 0)
  await expect(page.locator(".c4-board .c4-disc")).toHaveCount(7)

  await page.getByRole("button", { name: "Play again" }).click()
  await expect(page.locator(".c4-board .c4-disc")).toHaveCount(0)
})

test("vs computer: the computer replies to each move", async ({ page }) => {
  await page.goto("/activity/four-in-a-row/in-app/computer")
  await dropIn(page, 3)
  await expect(page.locator(".c4-board .c4-disc--p1")).toHaveCount(1)
  await expect(page.locator(".c4-board .c4-disc--p2")).toHaveCount(1)

  // A second tap while the computer is "thinking" is ignored.
  await dropIn(page, 0)
  await dropIn(page, 0)
  await expect(page.locator(".c4-board .c4-disc--p2")).toHaveCount(2)
  await expect(page.locator(".c4-board .c4-disc--p1")).toHaveCount(2)
})

test("offers in-app and paper modes", async ({ page }) => {
  await page.goto("/activity/four-in-a-row")
  await expect(page.getByTestId("mode-in-app")).toBeVisible()
  await page.getByTestId("mode-paper").click()
  await expect(page.getByText("Use a printed board, or draw a grid 7 squares wide and 6 tall.")).toBeVisible()
})

// ---------- the print page ----------

const mm = (px: number) => px / (96 / 25.4)
const englishP = (page) => page.addInitScript(() => localStorage.setItem("tandu.lang", "en"))

test.describe("print page", () => {
  test("the old print path opens the panel: 6 classic boards with column numbers; no code, no level", async ({ page }) => {
    await englishP(page)
    await page.goto("/activity/four-in-a-row/print")
    await expect(page.getByTestId("cat-sheet")).toBeVisible()
    await expect(page).toHaveURL(/\/print\/four-in-a-row\/7x6\.pp6/)
    const preview = page.getByTestId("c4s-preview")
    await expect(page.getByTestId("c4s-size-7x6")).toHaveClass(/is-active/)
    await expect(page.getByTestId("c4s-per-6")).toHaveClass(/is-active/)
    await expect(page.locator(".sb-level")).toHaveCount(0)
    await expect(page.getByTestId("c4s-new")).toHaveCount(0)
    await expect(page.getByTestId("print-bw")).toHaveCount(0)
    await expect(page.getByTestId("cat-sheet-title")).toHaveText("Four in a Row")
    await expect(preview.locator(".c4s-board")).toHaveCount(6)
    await expect(preview.locator(".c4s-board").first().locator(".c4s-hole")).toHaveCount(42)
    await expect(preview.locator(".c4s-board").first().locator(".c4s-num")).toHaveText(["1", "2", "3", "4", "5", "6", "7"])
    await expect(preview.getByTestId("page-mark")).toHaveCount(0)
  })

  test("board size and boards per page change the boards; the URL follows", async ({ page }) => {
    await englishP(page)
    await page.goto("/print/four-in-a-row/7x6.pp6")
    const preview = page.getByTestId("c4s-preview")
    await page.getByTestId("c4s-size-8x7").click()
    await expect(preview.locator(".c4s-board").first().locator(".c4s-hole")).toHaveCount(56)
    await page.getByTestId("c4s-per-2").click()
    await expect(preview.locator(".c4s-board")).toHaveCount(2)
    await expect(page).toHaveURL(/\/print\/four-in-a-row\/8x7\.pp2/)
    await page.getByTestId("c4s-size-6x5").click()
    await expect(preview.locator(".c4s-board").first().locator(".c4s-hole")).toHaveCount(30)
  })

  test("print: every size and count fits one A4 page", async ({ page }) => {
    await englishP(page)
    for (const seg of ["6x5.pp6", "7x6.pp6", "8x7.pp6", "8x7.pp2"]) {
      await page.emulateMedia({ media: "screen" })
      await page.setViewportSize({ width: 1280, height: 800 })
      await page.goto(`/print/four-in-a-row/${seg}`)
      await expect(page.getByTestId("c4s-preview").locator(".c4s-board").first()).toBeVisible()
      await page.evaluate(() => window.dispatchEvent(new Event("beforeprint")))
      await expect(page.locator(".print-only .c4s-board").first()).toBeAttached()
      await page.emulateMedia({ media: "print" })
      const pdf = (await page.pdf({ format: "A4" })).toString("latin1")
      expect(pdf.match(/\/Type\s*\/Page[^s]/g)?.length, seg).toBe(1)
    }
  })

  test("add to a book: the book keeps the settings and its list names them", async ({ page }) => {
    await englishP(page)
    await page.goto("/print/four-in-a-row/8x7.pp4")
    await page.getByTestId("cat-add-name").fill("Ola")
    await page.getByTestId("cat-add-go").click()
    await expect(page.getByTestId("cat-sheet")).toHaveCount(0)
    const saved = await page.evaluate(() => JSON.parse(localStorage.getItem("tandu.workbook.books") || "[]"))
    expect(saved[0].rows[0].s).toBe("four-in-a-row")
    expect(saved[0].rows[0].p).toBe("8x7.pp4")
    await page.getByTestId("cat-bar-open").click()
    await expect(page.getByTestId("wbk-row-summary").first()).toContainText("Four in a Row · 8×7 · 4 boards")
  })
})
