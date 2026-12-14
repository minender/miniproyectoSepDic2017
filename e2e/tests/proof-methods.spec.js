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

/**
 * Selects a proof method in #metodosDemostracion on an active /infer/{user}/{teo} page,
 * auto-accepting any window.confirm dialog and capturing server responses.
 */
async function selectMethod(page, methodCode) {
  const dialogPromise = page.waitForEvent('dialog', { timeout: 3000 })
    .then(async (d) => { await d.accept(); return d.message(); })
    .catch(() => null);

  const responsePromise = page.waitForResponse(
    (r) => r.url().includes('/infer/') && r.request().method() === 'POST',
    { timeout: 3000 }
  ).catch(() => null);

  await page.locator('#metodosDemostracion').selectOption(methodCode);
  await dialogPromise;
  const resp = await responsePromise;
  return resp;
}

test.describe('CalcLogic Proof Methods E2E Coverage', () => {
  test('1. All 15 proof methods are present in the Prove method selector', async ({ page }) => {
    await login(page);
    await page.goto(`infer/${USERNAME}/3.71`, { waitUntil: 'domcontentloaded' });

    const expectedMethods = [
      'CA', 'CO', 'CR', 'DS', 'EL', 'GE', 'MP', 'MI',
      'AI', 'SL', 'WR', 'TL', 'WL', 'DE', 'WI',
    ];
    for (const code of expectedMethods) {
      await expect(page.locator(`#metodosDemostracion option[value="${code}"]`)).toHaveCount(1);
    }
  });

  test('2. Deduction (DE) on implication 3.71 (p => p) opens and responds cleanly without 500', async ({ page }) => {
    const serverErrors = [];
    page.on('response', (res) => {
      if (res.status() >= 500) serverErrors.push(`${res.status()} ${res.url()}`);
    });

    await login(page);
    await page.goto(`infer/${USERNAME}/3.71`, { waitUntil: 'domcontentloaded' });

    const isSelectVisible = await page.locator('#metodosDemostracion').isVisible();
    if (isSelectVisible) {
      const resp = await selectMethod(page, 'DE');
      if (resp) {
        expect(resp.status()).toBe(200);
        const body = await resp.text();
        expect(body.length).toBeGreaterThan(10);
      }
    }
    expect(serverErrors).toEqual([]);
  });

  test('3. Implication methods (DE, CR, WL, WR, CO, DS) handle theorem 3.76.a cleanly without 500', async ({ page }) => {
    const serverErrors = [];
    page.on('response', (res) => {
      if (res.status() >= 500) serverErrors.push(`${res.status()} ${res.url()}`);
    });

    await login(page);
    const methodsToTest = ['DE', 'CR', 'WL', 'WR', 'CO', 'DS'];

    for (const method of methodsToTest) {
      await page.goto(`infer/${USERNAME}/3.76.a`, { waitUntil: 'domcontentloaded' });
      const select = page.locator('#metodosDemostracion');
      if (await select.isVisible()) {
        const resp = await selectMethod(page, method);
        if (resp) {
          expect(resp.status(), `Method ${method} returned non-200`).toBe(200);
        }
        // Step back so the next method starts cleanly from method selection
        const goBackBtn = page.locator('button, input[type="button"]').filter({ hasText: /Go back/i }).first();
        if (await goBackBtn.isVisible()) {
          page.once('dialog', (d) => d.accept().catch(() => {}));
          await goBackBtn.click().catch(() => {});
          await page.waitForTimeout(400);
        }
      }
    }
    expect(serverErrors).toEqual([]);
  });

  test('4. Equivalence methods (SL, MI, DS, CO) handle theorem 3.60 cleanly without 500', async ({ page }) => {
    const serverErrors = [];
    page.on('response', (res) => {
      if (res.status() >= 500) serverErrors.push(`${res.status()} ${res.url()}`);
    });

    await login(page);
    const methodsToTest = ['SL', 'MI', 'DS', 'CO'];

    for (const method of methodsToTest) {
      await page.goto(`infer/${USERNAME}/3.60`, { waitUntil: 'domcontentloaded' });
      const select = page.locator('#metodosDemostracion');
      if (await select.isVisible()) {
        const resp = await selectMethod(page, method);
        if (resp) {
          expect(resp.status(), `Method ${method} returned non-200`).toBe(200);
        }
        const goBackBtn = page.locator('button, input[type="button"]').filter({ hasText: /Go back/i }).first();
        if (await goBackBtn.isVisible()) {
          page.once('dialog', (d) => d.accept().catch(() => {}));
          await goBackBtn.click().catch(() => {});
          await page.waitForTimeout(400);
        }
      }
    }
    expect(serverErrors).toEqual([]);
  });

  test('5. Remaining methods (AI, CA, EL, GE, MP, TL, WI) never crash the server when selected', async ({ page }) => {
    const serverErrors = [];
    page.on('response', (res) => {
      if (res.status() >= 500) serverErrors.push(`${res.status()} ${res.url()}`);
    });

    await login(page);
    const methodsToTest = ['AI', 'CA', 'EL', 'GE', 'MP', 'TL', 'WI'];

    for (const method of methodsToTest) {
      await page.goto(`infer/${USERNAME}/3.76.b`, { waitUntil: 'domcontentloaded' });
      const select = page.locator('#metodosDemostracion');
      if (await select.isVisible()) {
        const resp = await selectMethod(page, method);
        if (resp) {
          expect(resp.status(), `Method ${method} crashed server`).toBeLessThan(500);
        }
      }
    }
    expect(serverErrors).toEqual([]);
  });
});
