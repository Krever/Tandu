import { defineConfig, devices } from "@playwright/test"

// E2E_PORT lets a second checkout (a git worktree) test its own dev server
// while another dev server runs on the default port.
const port = Number(process.env.E2E_PORT ?? 5173)

export default defineConfig({
  testDir: "./e2e",
  // P2P tests need the dev server to be ready before they run.
  // Real-time room signalling is slow on first connect, so be generous.
  timeout: 60_000,
  expect: { timeout: 15_000 },

  // P2P tests share public signaling infra (torrent trackers, nostr
  // relays) that gets cranky if multiple rooms negotiate at once.
  fullyParallel: false,
  workers: 1,
  retries: 0,
  reporter: [["list"], ["html", { open: "never" }]],

  use: {
    baseURL: `http://localhost:${port}`,
    trace: "retain-on-failure",
    video: "retain-on-failure",
    screenshot: "only-on-failure",
  },

  projects: [
    { name: "chromium", use: { ...devices["Desktop Chrome"] } },
  ],

  webServer: {
    command: `npm run dev -- --port ${port} --strictPort`,
    url: `http://localhost:${port}`,
    reuseExistingServer: !process.env.CI,
    timeout: 120_000,
  },
})
