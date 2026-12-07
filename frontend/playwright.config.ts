import { defineConfig } from '@playwright/test';

export default defineConfig({
  testDir: './e2e',
  workers: 1,
  timeout: 120_000,
  use: {
    baseURL: process.env.PORTAL_URL || 'http://localhost:4200',
    channel: process.env.PLAYWRIGHT_CHANNEL || undefined,
    viewport: { width: 1400, height: 900 },
  },
});
