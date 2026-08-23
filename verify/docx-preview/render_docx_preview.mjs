/**
 * Render cac file .docx da trich bang docx-preview trong Chromium, roi in ra PDF.
 *
 * In ra PDF la meo quan trong: docx-preview dung CSS counter de sinh so thu tu, nen
 * nhan KHONG nam trong DOM text. Nhung khi Chromium in PDF, phan noi dung sinh boi CSS
 * (::before) duoc ve vao PDF - luc do pdftotext doc duoc, va ta so sanh tu dong duoc.
 */
import { chromium } from 'playwright';
import fs from 'fs';
import path from 'path';

const verifyDir = process.argv[2] || 'target/verify';
const variant = process.argv[3] || 'frag';
const outDir = path.join(verifyDir, 'dxp');

const manifest = JSON.parse(fs.readFileSync(path.join(verifyDir, 'expected.json'), 'utf-8'));
fs.mkdirSync(outDir, { recursive: true });

// Mac dinh dung Chromium ma Playwright tu tai (`npx playwright install chromium`).
// Dat bien moi truong PW_CHROMIUM neu muon tro toi mot ban Chromium co san.
const launchOptions = { args: ['--no-sandbox', '--font-render-hinting=none'] };
if (process.env.PW_CHROMIUM) {
  launchOptions.executablePath = process.env.PW_CHROMIUM;
}
const browser = await chromium.launch(launchOptions);
const page = await browser.newPage();
const errors = [];
page.on('pageerror', (e) => errors.push(String(e)));

const harness = 'file://' + path.resolve(path.dirname(new URL(import.meta.url).pathname), 'render.html');
await page.goto(harness);

for (const name of Object.keys(manifest)) {
  const file = path.join(verifyDir, `${name}-${variant}.docx`);
  const b64 = fs.readFileSync(file).toString('base64');
  await page.evaluate((d) => window.renderDocx(d), b64);
  await page.waitForTimeout(120);
  await page.pdf({
    path: path.join(outDir, `${name}-${variant}.pdf`),
    printBackground: true,
    width: '21cm',
    height: '60cm',
    margin: { top: '0.5cm', bottom: '0.5cm', left: '0.5cm', right: '0.5cm' },
  });
  await page.screenshot({ path: path.join(outDir, `${name}-${variant}.png`), fullPage: true });
}

await browser.close();
if (errors.length) {
  console.error('Loi tu trang render:', errors.join('\n'));
  process.exit(1);
}
console.log(`Da render ${Object.keys(manifest).length} file vao ${outDir}`);
