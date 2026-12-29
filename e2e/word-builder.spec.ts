import { test, expect } from "@playwright/test"
import { guardConsole, printA4, startPrinting } from "./helpers"

// The Word Builder print page is a sheet builder with six kinds of puzzle:
// presets fill a short form, a live preview shows the page, and the print
// matches the preview. A page holds one kind, or (mixed) two or three.

guardConsole(test, expect)

const mm = (px: number) => px / (96 / 25.4)

test("presets fill the form and the URL; mix is disabled with one type", async ({ page }) => {
  await page.goto("/activity/word-builder/print")
  await expect(page.getByTestId("wb-length-short")).toHaveClass(/is-active/)
  await expect(page.getByTestId("wb-caps")).toHaveAttribute("aria-pressed", "true")
  await expect(page.getByTestId("wb-mix")).toHaveAttribute("aria-pressed", "false")

  await page.getByTestId("wb-preset-medium").click()
  await expect(page).toHaveURL(/\/print\/word-builder\/spell-missing-match-secret-cross\.medium\.mix_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("wb-mix")).toHaveAttribute("aria-pressed", "true")
  await expect(page.getByTestId("wb-preview").locator(".wbs-part").first()).toBeVisible()

  await page.getByTestId("wb-preset-hard").click()
  await expect(page).toHaveURL(/\/print\/word-builder\/spell-missing-secret-cross\.long_[0-9A-Z]{4}$/)
  await expect(page.getByTestId("wb-type-read")).not.toHaveClass(/is-active/)

  await page.goto("/activity/word-builder/print/read.short")
  await expect(page.getByTestId("wb-mix")).toBeDisabled()
})

// [token, item selector, exact count or minimum (negative)]
const kinds: [string, string, number][] = [
  ["spell.short.caps", ".wbs-spell", 10],
  ["spell.long", ".wbs-spell", 10],
  ["missing.medium", ".wbs-missing", 12],
  ["read.long", ".wbs-read", 11],
  ["match.short", ".wbs-match-word", 7],
  ["match.long", ".wbs-match-word", 7],
  ["secret.medium", ".wbs-secret", 5],
  ["secret.long", ".wbs-secret", 5],
  ["cross.long", ".wbs-cross-clue", -6],
  ["cross.short.caps", ".wbs-cross-clue", -6],
  ["spell-read.short.mix", ".wbs-part", 2],
  ["spell-cross.medium.mix", ".wbs-part", 2],
  ["missing-match-secret.long.mix", ".wbs-part", 3],
]

for (const [token, item, count] of kinds) {
  test(`${token}: the page has its items, print equals preview, fits one A4 page`, async ({ page }) => {
    await page.goto(`/activity/word-builder/print/${token}`)
    const preview = page.getByTestId("wb-preview")
    if (count >= 0) await expect(preview.locator(item)).toHaveCount(count)
    else expect(await preview.locator(item).count()).toBeGreaterThanOrEqual(-count)
    await startPrinting(page)
    const printed = page.locator(".print-only .printable").first()
    expect(await printed.locator(item).allTextContents()).toEqual(await preview.locator(item).allTextContents())
    await printA4(page)
    expect(mm((await printed.boundingBox())!.height)).toBeLessThanOrEqual(275)
    await page.screenshot({ path: `/tmp/wb-${token}.png`, fullPage: true })
  })
}

test("the URL recipe is read back", async ({ page }) => {
  await page.goto("/activity/word-builder/print/read-cross.long.caps.ans.p2")
  for (const t of ["read", "cross"]) await expect(page.getByTestId(`wb-type-${t}`)).toHaveClass(/is-active/)
  for (const t of ["spell", "missing", "match", "secret"]) await expect(page.getByTestId(`wb-type-${t}`)).not.toHaveClass(/is-active/)
  await expect(page.getByTestId("wb-length-long")).toHaveClass(/is-active/)
  await expect(page.getByTestId("wb-caps")).toHaveAttribute("aria-pressed", "true")
  await expect(page.getByTestId("wb-mix")).toHaveAttribute("aria-pressed", "false")
  await expect(page.getByTestId("wb-answers")).toHaveAttribute("aria-pressed", "true")
  await expect(page.getByTestId("wb-preview").locator(".sb-page")).toHaveCount(3)
})

test("answers: the solved Spell it boxes hold one letter each", async ({ page }) => {
  await page.goto("/activity/word-builder/print/spell.short.ans")
  const answers = page.getByTestId("wb-page-1").locator(".sb-answer")
  await expect(answers).toHaveCount(1)
  await expect(answers.first().locator(".sb-answer__label")).toHaveText("1")
  const boxes = await answers.first().locator(".wbs-box").allTextContents()
  expect(boxes.length).toBeGreaterThan(0)
  expect(boxes.every(b => b.trim().length === 1)).toBe(true)
})

test("a full answer page (4 answers) fits on one A4 sheet", async ({ page }) => {
  await page.goto("/activity/word-builder/print/spell-missing-match-secret-cross.medium.mix.ans.p4")
  await expect(page.getByTestId("wb-preview").locator(".sb-page")).toHaveCount(5)
  await startPrinting(page)
  await printA4(page)
  const answerPage = page.locator(".print-only .printable").last()
  await expect(answerPage.locator(".sb-answer")).toHaveCount(4)
  expect(mm((await answerPage.boundingBox())!.height)).toBeLessThanOrEqual(275)
  await page.screenshot({ path: "/tmp/wb-answers-print.png", fullPage: true })
})

test("the in-app game still shows a round", async ({ page }) => {
  await page.goto("/activity/word-builder/in-app")
  await expect(page.locator(".wb-picture, .wb-word").first()).toBeVisible()
})
