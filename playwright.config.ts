import { defineConfig, devices } from "@playwright/test"

// E2E_PORT lets a second checkout (a git worktree) test its own dev server
// while another dev server runs on the default port.
const port = Number(process.env.E2E_PORT ?? 5173)

/** The Battleships tests that connect two devices through public servers. */
const P2P = /battleships\/(p2p-connect|p2p-game|lobby)\.spec\.ts$/

export default defineConfig({
  testDir: "./e2e",
  // P2P tests need the dev server to be ready before they run.
  // Real-time room signalling is slow on first connect, so be generous.
  timeout: 60_000,
  expect: { timeout: 15_000 },

  // All tests run in parallel, also the tests of one file (each test has
  // its own browser context). E2E_WORKERS sets the number of workers.
  fullyParallel: true,
  workers: Number(process.env.E2E_WORKERS ?? 6),
  retries: 0,
  reporter: [["list"], ["html", { open: "never" }]],

  use: {
    baseURL: `http://localhost:${port}`,
    trace: "retain-on-failure",
    video: "retain-on-failure",
    screenshot: "only-on-failure",
  },

  projects: [
    { name: "chromium", use: { ...devices["Desktop Chrome"] }, testIgnore: P2P },
    // P2P tests share public signaling infra (torrent trackers, nostr
    // relays) that gets cranky if multiple rooms negotiate at once: one
    // worker only.
    { name: "p2p", use: { ...devices["Desktop Chrome"] }, testMatch: P2P, workers: 1, fullyParallel: false },
  ],

  webServer: {
    command: `npm run dev -- --port ${port} --strictPort`,
    url: `http://localhost:${port}`,
    reuseExistingServer: !process.env.CI,
    timeout: 120_000,
  },
})
