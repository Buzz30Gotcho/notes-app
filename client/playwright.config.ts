import { defineConfig, devices } from '@playwright/test';

/**
 * Tests end-to-end (E2E) : un vrai navigateur clique dans l'appli complète
 * (front + API + base), lancée avant avec `docker compose up -d --build`.
 * Une autre adresse peut être donnée avec E2E_BASE_URL.
 */
export default defineConfig({
  testDir: './e2e',
  testMatch: '**/*.e2e.ts',
  fullyParallel: true,
  retries: process.env['CI'] ? 1 : 0,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: {
    baseURL: process.env['E2E_BASE_URL'] ?? 'http://localhost:8088',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
});
