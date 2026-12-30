import { test, expect } from "@playwright/test"
import { guardConsole, openSettings, printA4, startPrinting } from "./helpers"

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
    await expect(page.getByTestId("dtd-per-x1")).toHaveClass(/is-active/)
    // No label kinds and no hint picture any more.
    await expect(page.locator("[data-testid^=dtd-labels-]")).toHaveCount(0)
    await expect(page.getByTestId("dtd-hint")).toHaveCount(0)

    await page.getByTestId("dtd-preset-medium").click()
    await expect(page).toHaveURL(/\/print\/dot-to-dot\/d30\.x2_[0-9A-Z]{4}$/)
    await expect(page.getByTestId("dtd-preview").locator(".dts-board")).toHaveCount(2, { timeout: 60_000 })

    // Scene is a layout: it goes with any dot level.
    await openSettings(page, "dtd")
    await page.getByTestId("dtd-per-scene").click()
    await expect(page).toHaveURL(/\/print\/dot-to-dot\/d30\.scene_[0-9A-Z]{4}$/)
    await expect(page.getByTestId("dtd-level-d30")).toHaveClass(/is-active/)
    await expect(page.getByTestId("dtd-preview").locator(".dts-scene")).toHaveCount(1, { timeout: 60_000 })

    await page.getByTestId("dtd-preset-hard").click()
    await expect(page).toHaveURL(/\/print\/dot-to-dot\/d45\.scene_[0-9A-Z]{4}$/)
    await expect(page.getByTestId("dtd-level-d45")).toHaveClass(/is-active/)
    await expect(page.getByTestId("dtd-per-scene")).toHaveClass(/is-active/)
    // Both rows always show: three dot levels, four layouts.
    await expect(page.locator("[data-testid^=dtd-level-]")).toHaveCount(3)
    await expect(page.locator("[data-testid^=dtd-per-]")).toHaveCount(4)
    await expect(page.getByTestId("dtd-per-x1")).toBeVisible()
    await expect(page.getByTestId("dtd-preview").locator(".dts-scene")).toHaveCount(1, { timeout: 60_000 })
  })

  test("old scene tokens (Scene was a dot level) open as Hard dots on the Scene layout", async ({ page }) => {
    await english(page)
    await page.goto("/activity/dot-to-dot/print/scene.x1")
    await expect(page.getByTestId("dtd-level-d45")).toHaveClass(/is-active/)
    await expect(page.getByTestId("dtd-per-scene")).toHaveClass(/is-active/)
    await expect(page.getByTestId("dtd-preset-hard")).toHaveClass(/is-active/)
    await expect(page.getByTestId("dtd-preview").locator(".dts-scene")).toHaveCount(1, { timeout: 60_000 })
  })

  test("the URL recipe is read back; old label and hint tokens give numbers, no hint", async ({ page }) => {
    await english(page)
    await page.goto("/activity/dot-to-dot/print/x4.d30.p2")
    await expect(page.getByTestId("dtd-level-d30")).toHaveClass(/is-active/)
    await expect(page.getByTestId("dtd-per-x4")).toHaveClass(/is-active/)
    await expect(page.getByTestId("dtd-preview").locator(".sb-page")).toHaveCount(2)
    await page.goto("/activity/dot-to-dot/print/d30.by5.x2.hint")
    const preview = page.getByTestId("dtd-preview")
    await expect(preview.locator(".dts-board")).toHaveCount(2, { timeout: 60_000 })
    await expect(preview.locator(".dts-board").first().locator(".dts-num").first()).toHaveText("1")
    await expect(preview.locator(".dts-hint")).toHaveCount(0)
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

  // [token, boards per page]
  const sheets: [string, number][] = [
    ["d15.x1", 1], ["d15.x2", 2], ["d15.x4", 4],
    ["d30.x1", 1], ["d30.x2", 2], ["d30.x4", 4],
    ["d45.x1", 1], ["d45.x2", 2], ["d45.x4", 4],
  ]

  for (const [token, boards] of sheets) {
    test(`${token}: full A4 page, print equals preview, every label clear`, async ({ page }) => {
      test.setTimeout(120_000)
      await english(page)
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
      await page.screenshot({ path: `/tmp/dtd-${token}.png`, fullPage: true })
    })
  }

  // The marks (bbox centres) and labels of every picture of a scene, in mm.
  async function measureScene(printed) {
    return printed.evaluate((el) => {
      const svg = el.querySelector("svg.dts-scene__board") as SVGSVGElement
      const k = (svg.getBoundingClientRect().width / (96 / 25.4)) / svg.viewBox.baseVal.width
      return {
        k,
        pics: [...svg.querySelectorAll(".dts-pic")].map((g) => ({
          marks: [...g.querySelectorAll(".dts-mark")].map((m) => {
            const b = (m as SVGGraphicsElement).getBBox()
            return [b.x + b.width / 2, b.y + b.height / 2]
          }),
          labels: [...g.querySelectorAll(".dts-num")].map((t) => {
            const b = (t as SVGTextElement).getBBox()
            return { text: t.textContent, x0: b.x, y0: b.y, x1: b.x + b.width, y1: b.y + b.height }
          }),
          shape: g.querySelector(".dts-mark")!.getAttribute("class"),
          fill: getComputedStyle(g.querySelector(".dts-mark")!).fill,
        })),
      }
    })
  }

  // The distance between two closed outlines (0 when they cross or nest).
  function polyDistance(a: number[][], b: number[][]): number {
    const seg = (p: number[], q: number[], r: number[]) => {
      const dx = r[0] - q[0], dy = r[1] - q[1], l2 = dx * dx + dy * dy
      const t = l2 === 0 ? 0 : Math.max(0, Math.min(1, ((p[0] - q[0]) * dx + (p[1] - q[1]) * dy) / l2))
      return Math.hypot(p[0] - q[0] - t * dx, p[1] - q[1] - t * dy)
    }
    const inside = (poly: number[][], p: number[]) => {
      let c = false
      for (let i = 0, j = poly.length - 1; i < poly.length; j = i++) {
        const [xi, yi] = poly[i], [xj, yj] = poly[j]
        if ((yi > p[1]) !== (yj > p[1]) && p[0] < ((xj - xi) * (p[1] - yi)) / (yj - yi) + xi) c = !c
      }
      return c
    }
    if (inside(b, a[0]) || inside(a, b[0])) return 0
    let d = Infinity
    for (const p of a) for (let i = 0; i < b.length; i++) d = Math.min(d, seg(p, b[i], b[(i + 1) % b.length]))
    for (const p of b) for (let i = 0; i < a.length; i++) d = Math.min(d, seg(p, a[i], a[(i + 1) % a.length]))
    return d
  }

  test("Scene with Easy dots: every picture has at most 15 dots", async ({ page }) => {
    test.setTimeout(120_000)
    await english(page)
    await page.goto("/activity/dot-to-dot/print/d15.scene.p3")
    await expect(page.getByTestId("dtd-preview").locator(".sb-page")).toHaveCount(3)
    for (let k = 0; k < 3; k++) {
      const tile = page.getByTestId(`dtd-page-${k}`)
      await expect(page.getByTestId(`dtd-page-label-${k}`)).toHaveText(`Page ${k + 1} of 3`)
      await expect(tile.locator(".dts-scene")).toHaveCount(1, { timeout: 60_000 })
      const m = await measureScene(tile)
      expect(m.pics.length).toBeGreaterThanOrEqual(3)
      for (const p of m.pics) {
        expect(p.marks.length).toBeLessThanOrEqual(15)
        expect(p.marks.length).toBeGreaterThanOrEqual(7)
      }
    }
  })

  for (const [token, lang] of [["d45.scene", "en"], ["d30.scene.p3", "pl"]] as const) {
    test(`${token} (${lang}): one scene a page, own sequences, legend, clear labels across pictures`, async ({ page }) => {
      test.setTimeout(150_000)
      await (lang === "pl" ? polish(page) : english(page))
      await page.goto(`/activity/dot-to-dot/print/${token}`)
      // The first page of the preview.
      const preview = page.getByTestId("dtd-page-0")
      await expect(preview.locator(".dts-scene")).toHaveCount(1, { timeout: 60_000 })
      await startPrinting(page)
      const printed = page.locator(".print-only .printable")
      await expect(printed).toHaveCount(token.endsWith("p3") ? 3 : 1, { timeout: 90_000 })
      const first = printed.first()
      // Print equals preview.
      const emoji = (loc) => loc.locator(".dts-pic").evaluateAll((gs) => gs.map((g) => g.getAttribute("data-emoji")))
      expect(await emoji(first)).toEqual(await emoji(preview))
      expect(await first.locator(".dts-num").allTextContents()).toEqual(await preview.locator(".dts-num").allTextContents())
      await printA4(page)
      for (let i = 0; i < await printed.count(); i++) {
        const sheet = printed.nth(i)
        await expect(sheet.locator(".dts-scene")).toHaveCount(1)
        const pics = await sheet.locator(".dts-pic").count()
        expect(pics).toBeGreaterThanOrEqual(3)
        expect(pics).toBeLessThanOrEqual(5)
        // The legend: one entry for each picture, each "1".
        expect(await sheet.locator(".dts-legend__label").allTextContents()).toEqual(Array(pics).fill("1"))
        // The page title names the theme of the scene.
        const theme = (await sheet.locator(".dts-legend__theme").textContent())!
        await expect(sheet.locator(".printable__title")).toContainText(theme)
        const box = (await sheet.boundingBox())!
        expect(mm(box.height)).toBeLessThanOrEqual(275)
        const m = await measureScene(sheet)
        const allMarks = m.pics.flatMap((p) => p.marks)
        for (const p of m.pics) {
          expect(p.labels[0].text).toBe("1")
          expect(p.marks.length).toBe(p.labels.length)
          p.labels.forEach((l, i) => {
            expect(l.text).toBe(String(i + 1))
            const own = boxDist(p.marks[i], l) * m.k
            const other = Math.min(...allMarks.filter((q) => q !== p.marks[i]).map((q) => boxDist(q, l))) * m.k
            expect(other >= 1.6 * own && other - own >= 1.2, `${token} label ${l.text}: own ${own.toFixed(2)} other ${other.toFixed(2)}`).toBe(true)
          })
        }
        // Pictures keep apart: at least 6 mm between outlines.
        for (let a = 0; a < m.pics.length; a++)
          for (let b = a + 1; b < m.pics.length; b++)
            expect(polyDistance(m.pics[a].marks, m.pics[b].marks) * m.k).toBeGreaterThanOrEqual(6)
        // Each picture has its own marker shape.
        expect(new Set(m.pics.map((p) => p.shape)).size).toBe(pics)
      }
      await page.screenshot({ path: `/tmp/dtd-${token}-${lang}.png`, fullPage: true })
    })
  }

  test("black and white keeps the marker shapes and drops the colours", async ({ page }) => {
    test.setTimeout(120_000)
    await english(page)
    await page.addInitScript(() => localStorage.setItem("tandu.printBw", "true"))
    await page.goto("/activity/dot-to-dot/print/d45.scene")
    const preview = page.getByTestId("dtd-preview")
    await expect(preview.locator(".dts-scene")).toHaveCount(1, { timeout: 60_000 })
    const m = await measureScene(preview)
    expect(new Set(m.pics.map((p) => p.fill))).toEqual(new Set(["rgb(0, 0, 0)"]))
    expect(m.pics[0].shape).not.toBe(m.pics[1].shape)
    // In colour, the pictures have different colours.
    await page.getByTestId("print-bw").click()
    const c = await measureScene(preview)
    expect(new Set(c.pics.map((p) => p.fill)).size).toBe(c.pics.length)
  })

  test("ten scene pages show many themes", async ({ page }) => {
    test.setTimeout(240_000)
    await english(page)
    await page.goto("/activity/dot-to-dot/print/d45.scene.p10")
    await expect(page.getByTestId("dtd-preview").locator(".sb-page")).toHaveCount(10, { timeout: 60_000 })
    await startPrinting(page)
    const scenes = page.locator(".print-only .dts-scene")
    await expect(scenes).toHaveCount(10, { timeout: 200_000 })
    const themes = await scenes.evaluateAll((ss) => ss.map((s) => s.getAttribute("data-theme")))
    expect(new Set(themes).size).toBeGreaterThanOrEqual(8)
  })

  test("scene pages are made in the background too, so Print is quick", async ({ page }) => {
    test.setTimeout(180_000)
    await english(page)
    await page.goto("/activity/dot-to-dot/print/d45.scene.p10")
    await expect(page.getByTestId("dtd-page-0").locator(".dts-scene")).toHaveCount(1, { timeout: 60_000 })
    // Time for the background work; the page stays usable meanwhile.
    await page.waitForTimeout(40_000)
    const ms = await page.evaluate(() => {
      const t = performance.now()
      window.dispatchEvent(new Event("beforeprint"))
      return performance.now() - t
    })
    await expect(page.locator(".print-only .dts-scene")).toHaveCount(10)
    expect(ms).toBeLessThan(2500)
  })

  test("ten pages of four: every page full, no picture twice on a page", async ({ page }) => {
    test.setTimeout(180_000)
    await english(page)
    await page.goto("/activity/dot-to-dot/print/d30.x4.p10")
    await expect(page.getByTestId("dtd-preview").locator(".sb-page")).toHaveCount(10, { timeout: 60_000 })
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
    await page.goto("/activity/dot-to-dot/print/d30.x4.p10")
    await expect(page.getByTestId("dtd-page-0").locator(".dts-board")).toHaveCount(4, { timeout: 60_000 })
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

})

test("the lab: every level keeps at least 40 pictures on every board, every theme at least 6", async ({ page }) => {
  test.setTimeout(700_000)
  await english(page)
  await page.goto("/activity/dot-to-dot/lab/levels")
  await expect(page.getByTestId("dtd-lab-done")).toBeVisible({ timeout: 680_000 })
  const ids: string[] = []
  for (const level of ["d15", "d30", "d45"]) {
    for (const board of ["one", "two", "four"]) ids.push(`${level}-${board}`)
  }
  const counts: Record<string, number> = {}
  for (const id of ids) counts[id] = Number(await page.getByTestId(`dtd-lab-count-${id}`).textContent())
  console.log(JSON.stringify(counts))
  await page.screenshot({ path: "/tmp/dtd-lab-levels.png", fullPage: true })
  for (const id of ids) expect(counts[id], id).toBeGreaterThanOrEqual(40)
  // Scene sizes, themes and the pool.
  const scene: Record<string, number> = {}
  const themes: Record<string, number> = {}
  for (const level of ["d15", "d30", "d45"]) {
    for (const size of ["large", "medium", "small"])
      scene[`${level}-${size}`] = Number(await page.getByTestId(`dtd-lab-count-scene-${level}-${size}`).textContent())
    for (const id of ["sea", "farm", "forest", "jungle", "space", "garden", "town", "sky", "winter", "dinosaurs"])
      themes[`${level}-${id}`] = Number(await page.getByTestId(`dtd-lab-theme-${level}-${id}`).textContent())
  }
  const poolPass = Number(await page.getByTestId("dtd-lab-pool-pass").textContent())
  const poolFail = await page.getByTestId("dtd-lab-pool-fail").textContent()
  console.log(JSON.stringify({ scene, themes, poolPass, poolFail }))
  for (const size of Object.keys(scene)) expect(scene[size], size).toBeGreaterThanOrEqual(40)
  // Few dots (up to 15) cannot draw some animals well: at that level a
  // theme needs only enough pictures for one scene.
  for (const id of Object.keys(themes)) expect(themes[id], id).toBeGreaterThanOrEqual(id.startsWith("d15-") ? 3 : 6)
  expect(poolPass).toBeGreaterThanOrEqual(200)
  // Every picture of the pool makes at least one puzzle or scene picture.
  expect(poolFail).toBe("")
})

test("the lab: every theme makes a scene of 3 to 5 pictures with clear labels, at every dot level", async ({ page }) => {
  test.setTimeout(600_000)
  await english(page)
  await page.goto("/activity/dot-to-dot/lab/scenes")
  const times: Record<string, number> = {}
  const dots: Record<string, number[]> = {}
  // The dots of a scene picture: in the range of the level, or a little
  // under its fewest for small pictures.
  const range: Record<string, [number, number]> = { d15: [7, 15], d30: [11, 30], d45: [15, 45] }
  const ids = ["sea", "farm", "forest", "jungle", "space", "garden", "town", "sky", "winter", "dinosaurs"]
  const scenes: string[] = []
  for (const level of ["d15", "d30", "d45"]) {
    for (const id of ids) {
      const key = `${level}-${id}`
      const scene = page.getByTestId(`dtd-lab-scene-${key}`)
      await expect(scene).toBeVisible({ timeout: 280_000 })
      const pics = Number(await scene.getAttribute("data-pics"))
      times[key] = Number(await scene.getAttribute("data-ms"))
      // A theme with an anchor picture (🦕) has a scene only where the
      // anchor fits the dots of the level.
      if (id === "dinosaurs" && level !== "d45" && pics === 0) continue
      scenes.push(key)
      expect(pics, key).toBeGreaterThanOrEqual(3)
      expect(pics, key).toBeLessThanOrEqual(5)
      expect(await scene.getAttribute("data-clear"), key).toBe("true")
      await expect(scene.locator(".dts-pic")).toHaveCount(pics)
      dots[key] = await scene.locator(".dts-pic").evaluateAll((ps) => ps.map((p) => p.querySelectorAll(".dts-mark").length))
      for (const n of dots[key]) {
        expect(n, key).toBeGreaterThanOrEqual(range[level][0])
        expect(n, key).toBeLessThanOrEqual(range[level][1])
      }
    }
  }
  console.log(JSON.stringify({ times, dots }))
  // The dinosaur scene has its dinosaur.
  await expect(page.getByTestId("dtd-lab-scene-d45-dinosaurs").locator('.dts-pic[data-emoji="🦕"]')).toHaveCount(1)
  // Pictures that look alike are not in one scene.
  for (const key of scenes) {
    const id = key
    const emoji = await page.getByTestId(`dtd-lab-scene-${key}`).locator(".dts-pic").evaluateAll((ps) => ps.map((p) => p.getAttribute("data-emoji")))
    for (const pair of [["🏠", "🏡"], ["⭐", "🌟"], ["🌙", "🌛"], ["🌕", "🌍"], ["🐑", "🐏"], ["🐅", "🐆"], ["🦍", "🦧"]])
      expect(pair.every((e) => emoji.includes(e)), `${id}: ${emoji.join(" ")}`).toBe(false)
  }
  await page.screenshot({ path: "/tmp/dtd-lab-scenes.png", fullPage: true })
})
