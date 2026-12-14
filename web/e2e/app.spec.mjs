import { test, expect } from '@playwright/test';

// Runs on a phone-sized viewport (see playwright.config.mjs), so navigation uses the
// bottom bar. Settings is reached from the top bar. The desktop side rail is hidden here.
async function navTo(page, route) {
  if (route === 'settings') {
    await page.locator('#topbar-settings-btn').click();
  } else {
    await page.locator(`.bottom-nav [data-nav-route="${route}"]`).click();
  }
}

async function openTaskForm(page) {
  await navTo(page, 'calendar');
  await page.locator('[data-cal-tab="TASKS"]').click();
  await page.locator('#cal-add-task').click();
}

test('dashboard loads without page errors', async ({ page }) => {
  const errors = [];
  page.on('pageerror', (e) => errors.push(e.message));
  page.on('console', (m) => {
    if (m.type() === 'error') errors.push(m.text());
  });
  await page.goto('./');
  await expect(page.locator('#main-view')).not.toBeEmpty();
  await expect(page.locator('#topbar-title')).toBeVisible();
  expect(errors).toEqual([]);
});

test('every main route renders', async ({ page }) => {
  await page.goto('./');
  for (const route of ['timetable', 'courses', 'gpa', 'calendar', 'settings', 'dashboard']) {
    await navTo(page, route);
    await expect(page.locator('#main-view')).not.toBeEmpty();
  }
});

test('task form exposes time and reminder fields', async ({ page }) => {
  await page.goto('./');
  await openTaskForm(page);
  await expect(page.locator('#m-tk-time')).toBeVisible();
  await expect(page.locator('#m-tk-reminder option')).toHaveCount(5);
});

test('reminder without deadline is rejected', async ({ page }) => {
  await page.goto('./');
  await openTaskForm(page);
  await page.locator('#m-tk-title').fill('No date task');
  await page.locator('#m-tk-reminder').selectOption('15');
  await page.locator('#m-save').click();
  await expect(page.locator('#m-tk-err')).toBeVisible();
});

test('settings show web version and error-report section', async ({ page }) => {
  await page.goto('./');
  await navTo(page, 'settings');
  await expect(page.locator('#main-view')).toContainText(/\d+\.\d+\.\d+/);
  await expect(page.locator('#err-clear')).toBeVisible();
});

test('backup export triggers a JSON download', async ({ page }) => {
  await page.goto('./');
  await navTo(page, 'settings');
  const [download] = await Promise.all([
    page.waitForEvent('download'),
    page.locator('#b-export').click(),
  ]);
  expect(download.suggestedFilename()).toMatch(/^unimate-backup-.*\.json$/);
});

test('focus tab shows the timer and can start it', async ({ page }) => {
  await page.goto('./');
  await navTo(page, 'calendar');
  await page.locator('[data-cal-tab="FOCUS"]').click();
  await expect(page.locator('#focus-clock')).toBeVisible();
  await page.locator('#focus-toggle').click();
  // Pause again so the test leaves no timer running.
  await page.locator('#focus-toggle').click();
  await expect(page.locator('#focus-clock')).toBeVisible();
});

test('global search opens and reports no results for an unknown query', async ({ page }) => {
  await page.goto('./');
  await page.locator('#topbar-search-btn').click();
  await expect(page.locator('#search-input')).toBeVisible();
  await page.locator('#search-input').fill('zzqqxx');
  await expect(page.locator('#search-results')).toContainText('موردی پیدا نشد');
});

test('settings offers the calendar (ICS) export', async ({ page }) => {
  await page.goto('./');
  await navTo(page, 'settings');
  await expect(page.locator('#ics-export')).toBeVisible();
});
