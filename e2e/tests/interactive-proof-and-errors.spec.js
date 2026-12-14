// @ts-check
const { test, expect } = require('@playwright/test');

const USERNAME = process.env.CALCLOGIC_USER || 'testanalogy2';
const PASSWORD = process.env.CALCLOGIC_PASS || 'test1234';

async function login(page) {
  await page.goto('index', { waitUntil: 'domcontentloaded' });
  await page.locator('#usuariolog_login').fill(USERNAME);
  await page.locator('#usuariolog_password').fill(PASSWORD);
  await Promise.all([
    page.waitForURL(new RegExp(`/perfil/${USERNAME}`), { timeout: 15000 }),
    page.locator('button[type="submit"]').first().click(),
  ]);
}

async function confirmMethodModal(page, methodCode) {
  await page.locator('#metodosDemostracion').selectOption(methodCode);
  // Wait for Bootstrap modal fade-in transition to complete
  await page.waitForSelector('#confirmationModal.show', { timeout: 5000 });
  await page.waitForTimeout(350);

  const acceptBtn = page.locator('#confirmationModal .btn-success');
  await expect(acceptBtn).toBeVisible({ timeout: 5000 });

  const responsePromise = page.waitForResponse(
    (r) => r.url().includes('/infer/') && r.request().method() === 'POST',
    { timeout: 10000 }
  ).catch(() => null);

  await acceptBtn.click();
  const resp = await responsePromise;

  // If the modal switched to an informational "OK" button, dismiss it
  await page.waitForTimeout(350);
  const okBtn = page.locator('#confirmationModal #ok-buttons button');
  if (await okBtn.isVisible().catch(() => false)) {
    await okBtn.click();
    await page.waitForTimeout(350);
  }
  return resp;
}

async function stepBackToMethodSelection(page) {
  let steppedBack = false;
  for (let i = 0; i < 4; i++) {
    const goBackBtn = page.locator('#BtnRetroceder');
    if (await goBackBtn.isVisible().catch(() => false)) {
      const respPromise = page.waitForResponse(
        (r) => r.url().includes('/infer/') && r.request().method() === 'POST',
        { timeout: 5000 }
      ).catch(() => null);
      await goBackBtn.click();
      const resp = await respPromise;
      steppedBack = true;
      await page.waitForTimeout(350);
      if (!resp || resp.status() >= 400) break;
      const body = await resp.json().catch(() => null);
      if (body && body.cambiarMetodo === '1') break;
    } else {
      break;
    }
  }
  if (steppedBack) {
    await page.reload({ waitUntil: 'domcontentloaded' });
  }
}

test.describe('CalcLogic Interactive Proofs & Kernel Diagnostics E2E', () => {
  test('1. Invalid inference renders detailed KernelError diagnostic (.kernel-diagnostic) in UI', async ({ page }) => {
    const serverErrors = [];
    page.on('response', (res) => {
      if (res.status() >= 500) serverErrors.push(`${res.status()} ${res.url()}`);
    });
    page.on('dialog', (d) => d.accept().catch(() => {}));

    await login(page);
    await page.goto(`infer/${USERNAME}/3.76.a`, { waitUntil: 'load' });
    await page.waitForFunction(
      () => Boolean(window.MathJax && window.MathJax.Hub && window.MathJax.Hub.getAllJax().length > 0),
      { timeout: 15000 }
    ).catch(() => {});

    // Ensure we start from method selection
    await stepBackToMethodSelection(page);

    // Start proof with Weakening (WL) — immediately opens #inferForm
    const methodResp = await confirmMethodModal(page, 'WL');
    expect(methodResp).not.toBeNull();
    expect(methodResp.status()).toBe(200);

    await expect(page.locator('#inferForm')).toBeVisible({ timeout: 10000 });
    await page.waitForFunction(() => window.buttonsEnabled === true, { timeout: 5000 }).catch(() => {});

    // Click Clean button to reset Leibniz/Substitution inputs via UI, then set ST-3.1
    await page.locator('#BtnLimpiar').click();
    await page.waitForTimeout(300);
    await page.evaluate(() => {
      window.buttonsEnabled = true;
      document.getElementById('nStatement_id').value = 'ST-3.1';
      document.getElementById('instanciacion_id').value = '';
      document.getElementById('leibniz_id').value = '';
    });

    const inferRespPromise = page.waitForResponse(
      (r) => r.url().includes('/infer/') && r.request().method() === 'POST',
      { timeout: 15000 }
    );
    await page.locator('#BtnInferir').click();
    const inferResp = await inferRespPromise;
    const rawBody = await inferResp.text();
    expect(inferResp.status(), `url=${inferResp.url()} body=${rawBody.slice(0, 400)}`).toBe(200);

    const json = JSON.parse(rawBody);
    expect(json.valid).toBe(false);
    expect(json.errorParser2, `errorParser2=${json.errorParser2}`).toBeNull();
    expect(json.errorParser3, `errorParser3=${json.errorParser3}`).toBeNull();

    // Verify "No valid inference" AND the structured kernel diagnostic div appear in DOM
    expect(json.historial).toContain('No valid inference');
    expect(json.historial).toContain('kernel-diagnostic');
    const diag = page.locator('#formula .kernel-diagnostic');
    await expect(diag).toBeVisible({ timeout: 5000 });
    const diagText = (await diag.textContent()) || '';
    expect(diagText).toMatch(/\[E_[A-Z_]+\]/);

    // Clean up by stepping back to method selection
    await stepBackToMethodSelection(page);
    expect(serverErrors).toEqual([]);
  });

  test('2. Deduction (DE) on 3.76.a exposes active hypothesis H1 in #activeHypotheses', async ({ page }) => {
    const serverErrors = [];
    page.on('response', (res) => {
      if (res.status() >= 500) serverErrors.push(`${res.status()} ${res.url()}`);
    });

    await login(page);
    await page.goto(`infer/${USERNAME}/3.76.a`, { waitUntil: 'domcontentloaded' });
    await stepBackToMethodSelection(page);

    const resp = await confirmMethodModal(page, 'DE');
    expect(resp).not.toBeNull();
    expect(resp.status()).toBe(200);

    // After assuming the antecedent of 3.76.a, the active hypotheses section should mention H1
    await expect(page.locator('#activeHypotheses')).toContainText('H1', { timeout: 10000 });

    // Clean up
    await stepBackToMethodSelection(page);
    expect(serverErrors).toEqual([]);
  });

  test('3. Starting from one side (SL) on 3.60 activates clickable side and opens #inferForm', async ({ page }) => {
    const serverErrors = [];
    page.on('response', (res) => {
      if (res.status() >= 500) serverErrors.push(`${res.status()} ${res.url()}`);
    });

    await login(page);
    await page.goto(`infer/${USERNAME}/3.60`, { waitUntil: 'domcontentloaded' });
    await page.waitForFunction(() => Boolean(window.MathJax && window.MathJax.Hub), { timeout: 10000 }).catch(() => {});
    await stepBackToMethodSelection(page);

    const resp = await confirmMethodModal(page, 'SL');
    expect(resp).not.toBeNull();
    expect(resp.status()).toBe(200);
    const slJson = await resp.json();
    expect(slJson.historial).toContain('teoremaClick');

    // Ensure MathJax typesets #formula so \class{teoremaClick} becomes clickable DOM spans
    await page.evaluate(() => {
      if (window.MathJax && window.MathJax.Hub) {
        window.MathJax.Hub.Queue(['Typeset', window.MathJax.Hub, 'formula']);
      }
    });

    // Click the left-hand side (.teoremaClick) to begin the one-sided proof
    const sideLink = page.locator('#formula .teoremaClick').first();
    await expect(sideLink).toBeVisible({ timeout: 10000 });

    const sideRespPromise = page.waitForResponse(
      (r) => r.url().includes('/infer/') && r.request().method() === 'POST',
      { timeout: 10000 }
    );
    await sideLink.click();
    const sideResp = await sideRespPromise;
    expect(sideResp.status()).toBe(200);

    await expect(page.locator('#inferForm')).toBeVisible({ timeout: 10000 });

    // Step back cleanly
    await stepBackToMethodSelection(page);
    expect(serverErrors).toEqual([]);
  });
});
