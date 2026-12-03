import { test, expect } from "@playwright/test"
import { guardConsole, printA4, startPrinting } from "./helpers"

// The generator traces real emoji glyphs at runtime, so these tests double as
// a smoke check that the trace→simplify pipeline yields a playable puzzle on
// this platform's emoji font.

const mm = (px: number) => px / (96 / 25.4)
const polish = (page) => page.addInitScript(() => localStorage.setItem("tandu.lang", "pl"))
const english = (page) => page.addInitScript(() => localStorage.setItem("tandu.lang", "en"))

test("in-app puzzle generates, plays through, and reveals the picture", async ({ page }) => {
  await page.goto("/activity/dot-to-dot/in-app")
  const board = page.locator(".dots-svg")
  await expect(board).toBeVisible({ timeout: 15_000 })

  const dots = page.locator(".dots-dot")
  const n = await dots.count()
  expect(n).toBeGreaterThanOrEqual(10) // MinDots guard rail (18, star fallback 10)
  expect(n).toBeLessThanOrEqual(44)    // MaxDots guard rail

  // Tapping out of order must not advance the line.
  await dots.nth(Math.min(5, n - 1)).dispatchEvent("pointerdown")
  await expect(board).not.toHaveClass(/is-done/)

  // Tap every dot in numbering order (DOM order == numbering order).
  for (let i = 0; i < n; i++) {
    await dots.nth(i).dispatchEvent("pointerdown")
  }
  await expect(board).toHaveClass(/is-done/)
})

test.describe("print sheet", () => {
  guardConsole(test, expect)

  test("presets fill the form and the URL", async ({ page }) => {
    await english(page)
    await page.goto("/activity/dot-to-dot/print")
    await expect(page.getByTestId("dtd-level-d15")).toHaveClass(/is-active/)
    await expect(page.getByTestId("dtd-labels-n1")).toHaveClass(/is-active/)
    await expect(page.getByTestId("dtd-per-x1")).toHaveClass(/is-active/)
    await expect(page.getByTestId("dtd-hint")).toHaveAttribute("aria-pressed", "true")

    await page.getByTestId("dtd-preset-medium").click()
    await expect(page).toHaveURL(/\/print\/d30\.n1\.x2\.hint$/)
    await expect(page.getByTestId("dtd-preview").locator(".dts-board")).toHaveCount(2)

    await page.getByTestId("dtd-preset-hard").click()
    await expect(page).toHaveURL(/\/print\/d45\.n1\.x2$/)
    await expect(page.getByTestId("dtd-hint")).toHaveAttribute("aria-pressed", "false")
    await expect(page.getByTestId("dtd-preview").locator(".dts-hint")).toHaveCount(0)
  })

  test("the URL recipe is read back", async ({ page }) => {
    await english(page)
    await page.goto("/activity/dot-to-dot/print/x4.by5.d30.p2")
    await expect(page.getByTestId("dtd-level-d30")).toHaveClass(/is-active/)
    await expect(page.getByTestId("dtd-labels-by5")).toHaveClass(/is-active/)
    await expect(page.getByTestId("dtd-per-x4")).toHaveClass(/is-active/)
    await expect(page.getByTestId("dtd-hint")).toHaveAttribute("aria-pressed", "false")
    await expect(page.getByTestId("dtd-page-label")).toHaveText("1 / 2")
    const first = page.getByTestId("dtd-preview").locator(".dts-board").first()
    await expect(first.locator(".dts-num").first()).toHaveText("5")
  })

  // The labels and dots of every board of the printed sheet, in mm.
  async function measure(printed) {
    return printed.evaluate((el) => {
      const out: any[] = []
      for (const svg of el.querySelectorAll("svg.dts-svg")) {
        const k = (svg.getBoundingClientRect().width / (96 / 25.4)) / 100
        const dots = [...svg.querySelectorAll(".dts-mark")].map((c) => [+c.getAttribute("cx")!, +c.getAttribute("cy")!])
        const labels = [...svg.querySelectorAll(".dts-num")].map((t) => {
          const b = (t as SVGTextElement).getBBox()
          return { text: t.textContent, x0: b.x, y0: b.y, x1: b.x + b.width, y1: b.y + b.height, font: +getComputedStyle(t).fontSize.replace("px", "") }
        })
        out.push({ k, dots, labels })
      }
      return out
    })
  }

  const boxDist = (p: number[], l) =>
    Math.hypot(Math.max(l.x0 - p[0], 0, p[0] - l.x1), Math.max(l.y0 - p[1], 0, p[1] - l.y1))

  // [token, boards per page, language]
  const sheets: [string, number, string][] = [
    ["d15.n1.x1.hint", 1, "en"],
    ["d30.n1.x2.hint", 2, "en"],
    ["d45.n1.x2", 2, "en"],
    ["d45.by2.x2", 2, "en"],
    ["d30.by5.x2.hint", 2, "en"],
    ["d45.by10.x4", 4, "en"],
    ["d30.abc.x4.hint", 4, "pl"],
    ["d15.abc.x1", 1, "en"],
    ["d15.n1.x2", 2, "en"],
    ["d15.n1.x4", 4, "en"],
    ["d30.n1.x1", 1, "en"],
    ["d30.n1.x4", 4, "en"],
    ["d45.n1.x1", 1, "en"],
    ["d45.n1.x4", 4, "en"],
  ]

  for (const [token, boards, lang] of sheets) {
    test(`${token} (${lang}): full A4 page, print equals preview, every label clear`, async ({ page }) => {
      test.setTimeout(120_000)
      await (lang === "pl" ? polish(page) : english(page))
      await page.goto(`/activity/dot-to-dot/print/${token}`)
      const preview = page.getByTestId("dtd-preview")
      await expect(preview.locator(".dts-board")).toHaveCount(boards, { timeout: 60_000 })
      await startPrinting(page)
      const printed = page.locator(".print-only .printable").first()
      await expect(printed.locator(".dts-board")).toHaveCount(boards)
      const emoji = (loc) => loc.locator(".dts-board").evaluateAll((bs) => bs.map((b) => b.getAttribute("data-emoji")))
      expect(await emoji(printed)).toEqual(await emoji(preview))
      expect(await printed.locator(".dts-num").allTextContents()).toEqual(await preview.locator(".dts-num").allTextContents())
      expect(new Set(await emoji(printed)).size).toBe(boards)
      expect(await printed.locator(".dts-hint").count()).toBe(token.includes("hint") ? boards : 0)
      // Easy: the detail lines show only inside the dot outline.
      expect(await printed.locator("image.dots-detail[clip-path]").count()).toBe(
        token.startsWith("d15") ? await printed.locator("image.dots-detail").count() : 0)

      await printA4(page)
      const box = (await printed.boundingBox())!
      expect(mm(box.height)).toBeLessThanOrEqual(275)
      // The boards fill the page: the last board ends near the bottom.
      const last = (await printed.locator(".dts-board").last().boundingBox())!
      expect(mm(box.y + box.height - (last.y + last.height))).toBeLessThanOrEqual(25)
      // ... and the width of the page body.
      expect(mm(box.x + box.width - (last.x + last.width))).toBeLessThanOrEqual(1)

      for (const b of await measure(printed)) {
        expect(b.dots.length).toBe(b.labels.length)
        for (let i = 0; i < b.labels.length; i++) {
          const l = b.labels[i]
          // Inside the board.
          expect(l.x0 >= 0 && l.y0 >= 0 && l.x1 <= 100 && l.y1 <= 100, `${l.text} inside`).toBe(true)
          // The clarity rule, in mm on paper.
          const own = boxDist(b.dots[i], l) * b.k
          const other = Math.min(...b.dots.filter((_, j) => j !== i).map((p) => boxDist(p, l))) * b.k
          expect(other >= 1.6 * own && other - own >= 1.2, `${token} label ${l.text}: own ${own.toFixed(2)} other ${other.toFixed(2)}`).toBe(true)
          // Digit height (cap height 0.7 em) of at least about 2.5 mm.
          expect(l.font * 0.7 * b.k, `${l.text} height`).toBeGreaterThanOrEqual(2.44)
        }
      }
      await page.screenshot({ path: `/tmp/dtd-${token}-${lang}.png`, fullPage: true })
    })
  }

  test("ten pages of four: every page full, no picture twice on a page", async ({ page }) => {
    test.setTimeout(180_000)
    await english(page)
    await page.goto("/activity/dot-to-dot/print/d30.n1.x4.p10")
    await expect(page.getByTestId("dtd-page-label")).toHaveText("1 / 10", { timeout: 60_000 })
    await startPrinting(page)
    const pages = page.locator(".print-only .printable")
    await expect(pages).toHaveCount(10, { timeout: 120_000 })
    for (let i = 0; i < 10; i++) {
      const e = await pages.nth(i).locator(".dts-board").evaluateAll((bs) => bs.map((b) => b.getAttribute("data-emoji")))
      expect(e.length).toBe(4)
      expect(new Set(e).size).toBe(4)
    }
  })

  test("after the preview, the other pages are made in the background, so Print is quick", async ({ page }) => {
    test.setTimeout(180_000)
    await english(page)
    await page.goto("/activity/dot-to-dot/print/d30.n1.x4.p10")
    await expect(page.getByTestId("dtd-preview").locator(".dts-board")).toHaveCount(4, { timeout: 60_000 })
    // Time for the background work; the page stays usable meanwhile.
    await page.waitForTimeout(40_000)
    const ms = await page.evaluate(() => {
      const t = performance.now()
      window.dispatchEvent(new Event("beforeprint"))
      return performance.now() - t
    })
    await expect(page.locator(".print-only .dts-board")).toHaveCount(40)
    expect(ms).toBeLessThan(2500)
  })

  test("the letter labels follow the app language", async ({ page }) => {
    await polish(page)
    await page.goto("/activity/dot-to-dot/print/d45.abc.x2")
    const nums = page.getByTestId("dtd-preview").locator(".dts-board").first().locator(".dts-num")
    await expect(nums.first()).toHaveText("A")
    await expect(nums.nth(1)).toHaveText("Ą")
    await expect(page.locator(".printable__title").first()).toContainText("od A")
  })
})

test("the lab: every level keeps at least 40 pictures on every board and with every label kind", async ({ page }) => {
  test.setTimeout(400_000)
  await english(page)
  await page.goto("/activity/dot-to-dot/lab/levels")
  await expect(page.getByTestId("dtd-lab-done")).toBeVisible({ timeout: 380_000 })
  const ids: string[] = []
  for (const level of ["d15", "d30", "d45"]) {
    for (const board of ["one", "two", "four"]) ids.push(`${level}-${board}-n1`)
    for (const labels of ["by2", "by5", "by10", "abc"]) ids.push(`${level}-four-${labels}`)
  }
  const counts: Record<string, number> = {}
  for (const id of ids) counts[id] = Number(await page.getByTestId(`dtd-lab-count-${id}`).textContent())
  console.log(JSON.stringify(counts))
  await page.screenshot({ path: "/tmp/dtd-lab-levels.png", fullPage: true })
  for (const id of ids) expect(counts[id], id).toBeGreaterThanOrEqual(40)
})
