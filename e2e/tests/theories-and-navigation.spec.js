// @ts-check
const { test, expect } = require('@playwright/test');

const USERNAME = process.env.CALCLOGIC_USER || 'testanalogy2';
const PASSWORD = process.env.CALCLOGIC_PASS || 'test1234';

async function login(page) {
  await page.goto('index');
  await page.locator('#usuariolog_login').fill(USERNAME);
  await page.locator('#usuariolog_password').fill(PASSWORD);
  await Promise.all([
    page.waitForURL(new RegExp(`/perfil/${USERNAME}`), { timeout: 15000 }),
    page.locator('button[type="submit"]').first().click(),
  ]);
}

test.describe('CalcLogic Navigation, Abbreviations, and Extended Theories E2E', () => {
  test('1. Profile Home lists extended theories (Group, Ring, Field, Analysis, Hoare, Linear Algebra, Category)', async ({ page }) => {
    const serverErrors = [];
    page.on('response', (res) => {
      if (res.status() >= 500) serverErrors.push(`${res.status()} ${res.url()}`);
    });

    await login(page);
    await page.goto(`perfil/${USERNAME}/home`, { waitUntil: 'domcontentloaded' });
    const html = await page.content();
    expect(html).toContain('</html>');
    expect(html).toContain('Predicate Logic');
    expect(html).toContain('Set Theory');
    // Extended theories inserted via theories_extension.sql
    for (const theoryName of [
      'Group Theory',
      'Ring Theory',
      'Field Theory',
      'Real Analysis',
      'Hoare Logic',
      'Linear Algebra',
      'Category Theory',
    ]) {
      expect(html, `Expected theory '${theoryName}' on Profile page`).toContain(theoryName);
    }
    expect(serverErrors).toEqual([]);
  });

  test('2. My Abbreviations (listar) renders cleanly without 500 errors', async ({ page }) => {
    const serverErrors = [];
    page.on('response', (res) => {
      if (res.status() >= 500) serverErrors.push(`${res.status()} ${res.url()}`);
    });

    await login(page);
    const resp = await page.goto(`perfil/${USERNAME}/listar?comb=n`, { waitUntil: 'domcontentloaded' });
    expect(resp && resp.status()).toBe(200);
    const html = await page.content();
    expect(html).toContain('</html>');
    expect(serverErrors).toEqual([]);
  });

  test('3. Help page renders cleanly without 500 errors', async ({ page }) => {
    const serverErrors = [];
    page.on('response', (res) => {
      if (res.status() >= 500) serverErrors.push(`${res.status()} ${res.url()}`);
    });

    await login(page);
    const resp = await page.goto(`perfil/${USERNAME}/help`, { waitUntil: 'domcontentloaded' });
    expect(resp && resp.status()).toBeLessThan(500);
    expect(serverErrors).toEqual([]);
  });
});
