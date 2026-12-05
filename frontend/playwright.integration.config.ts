import { defineConfig, devices } from '@playwright/test';

const apiURL = process.env.E2E_API_BASE_URL || 'http://127.0.0.1:8080';
const baseURL = 'http://127.0.0.1:4174';

export default defineConfig({
  testDir: './e2e',
  testMatch: '**/*.integration.spec.ts',
  outputDir: './test-results/integration',
  forbidOnly: Boolean(process.env.CI),
  retries: 0,
  workers: 1,
  timeout: 90_000,
  reporter: 'list',
  use: { baseURL, trace: 'retain-on-failure' },
  projects: [
    { name: 'chromium', use: { ...devices['Desktop Chrome'] } },
    { name: 'firefox', use: { ...devices['Desktop Firefox'] } },
    { name: 'webkit', use: { ...devices['Desktop Safari'] } },
  ],
  webServer: {
    command: 'npm run dev -- --host 127.0.0.1 --port 4174 --strictPort',
    url: baseURL,
    env: { VITE_API_BASE_URL: apiURL },
    reuseExistingServer: false,
    timeout: 30_000,
  },
});
