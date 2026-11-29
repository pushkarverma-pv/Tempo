const { chromium } = require('playwright');
const fs = require('fs');
const path = require('path');

const baseUrl = (process.env.TEMPO_BASE_URL || 'http://localhost:8080/tempo').replace(/\/$/, '');
const outputDir = path.join(__dirname, '..', 'docs', 'screenshots');
const runId = `demo-${Date.now().toString(36)}`;
const demoPassword = `Tempo-${runId}!`;
const demoEmail = `${runId}@example.test`;

function futureDate(days) {
  const date = new Date();
  date.setDate(date.getDate() + days);
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
}

function localDateTime(hoursAgo, minutesAgo = 0) {
  const date = new Date(Date.now() - (hoursAgo * 60 + minutesAgo) * 60 * 1000);
  return new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
}

async function login(page, email, password) {
  await page.goto(`${baseUrl}/login`, { waitUntil: 'domcontentloaded' });
  await page.locator('input[name="email"]').fill(email);
  await page.locator('input[name="password"]').fill(password);
  await page.getByRole('button', { name: 'Sign in' }).click();
  await page.waitForLoadState('domcontentloaded');
}

async function capture(page, name, width, height) {
  await page.setViewportSize({ width, height });
  await page.screenshot({ path: path.join(outputDir, `${name}-${width >= 1280 ? 'desktop' : 'mobile'}.png`), fullPage: true });
}

async function checkNoPageOverflow(page, label) {
  const result = await page.evaluate(() => ({
    scrollWidth: document.documentElement.scrollWidth,
    clientWidth: document.documentElement.clientWidth
  }));
  if (result.scrollWidth > result.clientWidth) {
    throw new Error(`${label} has page-level horizontal overflow: ${result.scrollWidth}px > ${result.clientWidth}px`);
  }
}

(async () => {
  fs.mkdirSync(outputDir, { recursive: true });
  const browser = await chromium.launch({ headless: true });
  try {
    const desktop = await browser.newContext({ viewport: { width: 1280, height: 800 } });
    const mobile = await browser.newContext({ viewport: { width: 390, height: 844 } });
    const desktopPage = await desktop.newPage();
    const mobilePage = await mobile.newPage();

    await desktopPage.goto(`${baseUrl}/login`, { waitUntil: 'domcontentloaded' });
    await capture(desktopPage, 'login', 1280, 800);
    await checkNoPageOverflow(desktopPage, 'desktop login');
    await mobilePage.goto(`${baseUrl}/login`, { waitUntil: 'domcontentloaded' });
    await capture(mobilePage, 'login', 390, 844);
    await checkNoPageOverflow(mobilePage, 'mobile login');

    await desktopPage.goto(`${baseUrl}/register`, { waitUntil: 'domcontentloaded' });
    await capture(desktopPage, 'register', 1280, 800);
    await checkNoPageOverflow(desktopPage, 'desktop register');
    await mobilePage.goto(`${baseUrl}/register`, { waitUntil: 'domcontentloaded' });
    await capture(mobilePage, 'register', 390, 844);
    await checkNoPageOverflow(mobilePage, 'mobile register');

    await desktopPage.goto(`${baseUrl}/register`, { waitUntil: 'domcontentloaded' });
    await desktopPage.locator('input[name="name"]').fill('Tempo Demo User');
    await desktopPage.locator('input[name="email"]').fill(demoEmail);
    await desktopPage.locator('input[name="password"]').fill(demoPassword);
    await desktopPage.locator('input[name="confirm"]').fill(demoPassword);
    await desktopPage.getByRole('button', { name: 'Create account' }).click();

    await login(desktopPage, demoEmail, demoPassword);
    await login(mobilePage, demoEmail, demoPassword);

    const goals = [
      ['Complete Java portfolio', 'Study', 8, 12],
      ['Run a 10k training plan', 'Fitness', 12, 18],
      ['Prepare interview skills', 'Career', 6, 10]
    ];
    for (const [name, typeName, target, days] of goals) {
      const typeId = await desktopPage.locator('select[name="typeId"] option')
        .filter({ hasText: typeName }).first().getAttribute('value');
      const form = desktopPage.locator('form[action$="/user/goal/add"]');
      await form.locator('input[name="name"]').fill(name);
      await form.locator('select[name="typeId"]').selectOption(String(typeId));
      await form.locator('input[name="targetHours"]').fill(String(target));
      await form.locator('input[name="deadline"]').fill(futureDate(days));
      await form.getByRole('button', { name: 'Add goal' }).click();
    }

    for (const [index, goalName] of goals.map(goal => goal[0]).entries()) {
      const row = desktopPage.getByRole('row').filter({ hasText: goalName }).last();
      const goalId = await row.locator('form[action$="/user/goal/delete"] input[name="id"]').inputValue();
      const form = desktopPage.locator('form[action$="/user/log/add"]');
      await form.locator('select[name="goalId"]').selectOption(String(goalId));
      const start = localDateTime(index * 3 + 2);
      const end = localDateTime(index * 3 + 1);
      await form.locator('input[name="start"]').fill(start);
      await form.locator('input[name="end"]').fill(end);
      await form.getByRole('button', { name: 'Save entry' }).click();
    }

    await desktopPage.goto(`${baseUrl}/user/dashboard`, { waitUntil: 'domcontentloaded' });
    await capture(desktopPage, 'user-dashboard', 1280, 800);
    await checkNoPageOverflow(desktopPage, 'desktop user dashboard');
    await mobilePage.goto(`${baseUrl}/user/dashboard`, { waitUntil: 'domcontentloaded' });
    await capture(mobilePage, 'user-dashboard', 390, 844);
    await checkNoPageOverflow(mobilePage, 'mobile user dashboard');

    await desktopPage.goto(`${baseUrl}/user/password`, { waitUntil: 'domcontentloaded' });
    await capture(desktopPage, 'change-password', 1280, 800);
    await checkNoPageOverflow(desktopPage, 'desktop change-password');
    await mobilePage.goto(`${baseUrl}/user/password`, { waitUntil: 'domcontentloaded' });
    await capture(mobilePage, 'change-password', 390, 844);
    await checkNoPageOverflow(mobilePage, 'mobile change-password');

    await desktopPage.goto(`${baseUrl}/missing-page`, { waitUntil: 'domcontentloaded' });
    await capture(desktopPage, 'error', 1280, 800);
    await checkNoPageOverflow(desktopPage, 'desktop error');
    await mobilePage.goto(`${baseUrl}/missing-page`, { waitUntil: 'domcontentloaded' });
    await capture(mobilePage, 'error', 390, 844);
    await checkNoPageOverflow(mobilePage, 'mobile error');

    await desktopPage.goto(`${baseUrl}/logout`, { waitUntil: 'domcontentloaded' });
    await login(desktopPage, 'admin@tempo.app', 'Admin@123');
    await desktopPage.goto(`${baseUrl}/admin/dashboard`, { waitUntil: 'domcontentloaded' });
    await capture(desktopPage, 'admin-dashboard', 1280, 800);
    await checkNoPageOverflow(desktopPage, 'desktop admin dashboard');

    await mobilePage.goto(`${baseUrl}/logout`, { waitUntil: 'domcontentloaded' });
    await login(mobilePage, 'admin@tempo.app', 'Admin@123');
    await mobilePage.goto(`${baseUrl}/admin/dashboard`, { waitUntil: 'domcontentloaded' });
    await capture(mobilePage, 'admin-dashboard', 390, 844);
    await checkNoPageOverflow(mobilePage, 'mobile admin dashboard');

    await desktopPage.goto(`${baseUrl}/admin/password`, { waitUntil: 'domcontentloaded' });
    await capture(desktopPage, 'admin-change-password', 1280, 800);
    await checkNoPageOverflow(desktopPage, 'desktop admin change-password');

    for (const width of [360, 768, 1280]) {
      const context = await browser.newContext({ viewport: { width, height: 844 } });
      const page = await context.newPage();
      for (const route of ['login', 'register', 'missing-page']) {
        await page.goto(`${baseUrl}/${route}`, { waitUntil: 'domcontentloaded' });
        await checkNoPageOverflow(page, `${width}px ${route}`);
      }
      await login(page, demoEmail, demoPassword);
      for (const route of ['user/dashboard', 'user/password']) {
        await page.goto(`${baseUrl}/${route}`, { waitUntil: 'domcontentloaded' });
        await checkNoPageOverflow(page, `${width}px ${route}`);
      }
      await page.goto(`${baseUrl}/logout`, { waitUntil: 'domcontentloaded' });
      await login(page, 'admin@tempo.app', 'Admin@123');
      for (const route of ['admin/dashboard', 'admin/password']) {
        await page.goto(`${baseUrl}/${route}`, { waitUntil: 'domcontentloaded' });
        await checkNoPageOverflow(page, `${width}px ${route}`);
      }
      await context.close();
    }

    console.log(`Screenshots saved to ${outputDir}`);
  } finally {
    await browser.close();
  }
})().catch(error => {
  console.error(error.stack || error.message);
  process.exitCode = 1;
});
