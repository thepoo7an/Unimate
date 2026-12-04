import { test, expect } from '@playwright/test';

// Fresh browser profile per test (Playwright default), so localStorage starts empty.

test('dashboard loads without page errors', async ({ page }) => {
  const errors = [];
  page.on('pageerror', (e) => errors.push(e.message));
  page.on('console', (m) => {
    if (m.type() === 'error') errors.push(m.text());
  });
  await page.goto('./');
  await expect(page.locator('#main-view')).toContainText(/.+/);
  await expect(page.locator('#topbar-title')).toBeVisible();
  expect(errors).toEqual([]);
});

test('every main route renders', async ({ page }) => {
  await page.goto('./');
  for (const route of ['timetable', 'courses', 'gpa', 'calendar', 'settings', 'dashboard']) {
    await page.locator(`[data-nav-route="${route}"]`).first().click();
    await expect(page.locator('#main-view')).not.toBeEmpty();
  }
});

test('task form exposes time and reminder fields', async ({ page }) => {
  await page.goto('./');
  await page.locator('[data-nav-route="calendar"]').first().click();
  await page.getByRole('button', { name: /تکلیف|Tasks/ }).first().click();
  await page.locator('#cal-add-task').click();
  await expect(page.locator('#m-tk-time')).toBeVisible();
  await expect(page.locator('#m-tk-reminder option')).toHaveCount(5);
});

test('reminder without deadline is rejected', async ({ page }) => {
  await page.goto('./');
  await page.locator('[data-nav-route="calendar"]').first().click();
  await page.getByRole('button', { name: /تکلیف|Tasks/ }).first().click();
  await page.locator('#cal-add-task').click();
  await page.locator('#m-tk-title').fill('No date task');
  await page.locator('#m-tk-reminder').selectOption('15');
  await page.locator('#m-save').click();
  await expect(page.locator('#m-tk-err')).toBeVisible();
});

test('settings show web version and error-report section', async ({ page }) => {
  await page.goto('./');
  await page.locator('[data-nav-route="settings"]').first().click();
  await expect(page.locator('#main-view')).toContainText(/\d+\.\d+\.\d+/);
  await expect(page.locator('#err-clear')).toBeVisible();
});

test('backup export triggers a JSON download', async ({ page }) => {
  await page.goto('./');
  await page.locator('[data-nav-route="settings"]').first().click();
  const [download] = await Promise.all([
    page.waitForEvent('download'),
    page.locator('#b-export').click(),
  ]);
  expect(download.suggestedFilename()).toMatch(/^unimate-backup-.*\.json$/);
});
