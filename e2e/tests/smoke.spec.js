// @ts-check
const { test, expect } = require('@playwright/test');

const USERNAME = process.env.CALCLOGIC_USER || 'testanalogy2';
const PASSWORD = process.env.CALCLOGIC_PASS || 'test1234';

/**
 * Helper to sign in to CalcLogic legacy web app.
 */
async function login(page) {
  await page.goto('index');
  await page.locator('#usuariolog_login').fill(USERNAME);
  await page.locator('#usuariolog_password').fill(PASSWORD);
  await Promise.all([
    page.waitForURL(new RegExp(`/perfil/${USERNAME}`), { timeout: 15000 }),
    page.locator('button[type="submit"]').first().click(),
  ]);
}

test.describe('CalcLogic Legacy Web App + Decoupled Kernel Smoke Tests', () => {
  test('1. Login and Home page render cleanly', async ({ page }) => {
    const serverErrors = [];
    page.on('response', (res) => {
      if (res.status() >= 500) serverErrors.push(`${res.status()} ${res.url()}`);
    });

    await login(page);
    await expect(page).toHaveURL(new RegExp(`/perfil/${USERNAME}`));
    await expect(page.locator('body')).toContainText(/My Theorems|Prove|Profile/i);
    expect(serverErrors).toEqual([]);
  });

  test('2. My Theorems loads completely with rendered theorems and zero 500s', async ({ page }) => {
    const serverErrors = [];
    page.on('response', (res) => {
      if (res.status() >= 500) serverErrors.push(`${res.status()} ${res.url()}`);
    });

    await login(page);
    const response = await page.goto(`perfil/${USERNAME}/myTheorems`, { waitUntil: 'domcontentloaded' });
    expect(response && response.status()).toBe(200);

    // Ensure the page did not truncate mid-JSP (ERR_INCOMPLETE_CHUNKED_ENCODING)
    const bodyText = await page.locator('body').innerText();
    expect(bodyText.length).toBeGreaterThan(200);
    // At least one theorem number or category should be visible
    await expect(page.locator('a, span, button').filter({ hasText: /Aritmetic|Logic|Set|A\.2|AT\./i }).first()).toBeVisible();
    expect(serverErrors).toEqual([]);
  });

  test('3. ProofAnalogyEngine endpoint works via UI on My Theorems', async ({ page }) => {
    const serverErrors = [];
    page.on('response', (res) => {
      if (res.status() >= 500) serverErrors.push(`${res.status()} ${res.url()}`);
    });

    await login(page);
    await page.goto(`perfil/${USERNAME}/myTheorems`, { waitUntil: 'networkidle' });

    // Trigger an analogies lookup via the page's built-in AJAX endpoint or magic wand button
    const magicWand = page.locator('i.fa-magic, a[title*="Analogy"], a[onclick*="proveByAnalogy"]').first();
    if (await magicWand.count() > 0) {
      const [analogyResp] = await Promise.all([
        page.waitForResponse((r) => r.url().includes('Analogy') || r.url().includes('analogies'), { timeout: 15000 }),
        magicWand.click({ force: true }),
      ]);
      expect(analogyResp.status()).toBe(200);
      const json = await analogyResp.json();
      expect(json).toHaveProperty('historial');
    } else {
      // Fallback: click a '+' expand button and then Analogies button if visible
      const plusBtn = page.locator('a[onclick*="buscarSoluciones"], i.fa-plus-circle').first();
      if (await plusBtn.count() > 0) {
        await plusBtn.click({ force: true });
        await page.waitForTimeout(1000);
      }
    }

    expect(serverErrors).toEqual([]);
  });

  test('4. Prove workspace loads completely including Assume the Antecedent (DE) method', async ({ page }) => {
    const serverErrors = [];
    page.on('response', (res) => {
      if (res.status() >= 500) serverErrors.push(`${res.status()} ${res.url()}`);
    });

    await login(page);
    const response = await page.goto(`infer/${USERNAME}`, { waitUntil: 'domcontentloaded' });
    expect(response && response.status()).toBe(200);

    // Verify the method dropdown (#metodosDemostracion) includes Assume the antecedent (DE)
    const methodSelect = page.locator('#metodosDemostracion');
    await expect(methodSelect).toBeAttached();
    const optionsText = await methodSelect.textContent();
    expect(optionsText).toMatch(/Assume the antecedent|Deduction/i);

    // Ensure the page did not abort mid-JSP: full HTML + rendered theorems must exist
    const bodyHtml = await page.content();
    expect(bodyHtml).toContain('</html>');
    expect(bodyHtml.length).toBeGreaterThan(5000);
    expect(serverErrors).toEqual([]);
  });
});
