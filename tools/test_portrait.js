const puppeteer = require('puppeteer');
const path = require('path');
const fs = require('fs');

(async () => {
  const screenshotsDir = path.join(__dirname, 'screenshots');
  fs.mkdirSync(screenshotsDir, { recursive: true });

  const browser = await puppeteer.launch({
    headless: true,
    args: ['--no-sandbox', '--disable-setuid-sandbox', '--disable-dev-shm-usage']
  });

  const page = await browser.newPage();
  await page.setViewport({ width: 1400, height: 900 });

  const jsErrors = [];
  page.on('pageerror', err => jsErrors.push(err.message));

  const htmlPath = path.join(__dirname, '..', 'mockup.html');
  await page.goto('file://' + htmlPath, { waitUntil: 'networkidle2', timeout: 30000 });
  console.log('Page loaded. JS errors:', jsErrors.length ? jsErrors : 'none');

  // 1. Landscape default - check button sizes
  let btnSizes = await page.evaluate(() => {
    const ids = ['ctrlLock', 'ctrlRewind', 'ctrlPrev', 'ctrlPlay', 'ctrlNext', 'ctrlForward'];
    const r = {};
    ids.forEach(id => {
      const el = document.getElementById(id);
      if (el) { const b = el.getBoundingClientRect(); r[id] = Math.round(b.width) + 'x' + Math.round(b.height); }
    });
    return r;
  });
  console.log('\n=== Landscape buttons ===', JSON.stringify(btnSizes));
  await page.screenshot({ path: path.join(screenshotsDir, '01_landscape.png'), fullPage: true });

  // 2. Switch to portrait
  await page.click('#bubbleRotate');
  await new Promise(r => setTimeout(r, 500));

  // 3. Portrait default - cards hidden, buttons spacious
  btnSizes = await page.evaluate(() => {
    const ids = ['ctrlLock', 'ctrlRewind', 'ctrlPrev', 'ctrlPlay', 'ctrlNext', 'ctrlForward'];
    const r = {};
    ids.forEach(id => {
      const el = document.getElementById(id);
      if (el) { const b = el.getBoundingClientRect(); r[id] = Math.round(b.width) + 'x' + Math.round(b.height); }
    });
    return r;
  });
  let info = await page.evaluate(() => {
    return {
      stripVisible: document.getElementById('cardStrip')?.classList.contains('visible') || false,
      phoneH: Math.round(document.getElementById('phoneScreen')?.getBoundingClientRect().height || 0),
      chapterIconVisible: (() => { const el = document.getElementById('headerChapterIcon'); return el ? getComputedStyle(el).display !== 'none' : false; })(),
    };
  });
  console.log('\n=== Portrait default ===');
  console.log('Buttons:', JSON.stringify(btnSizes));
  console.log('Info:', JSON.stringify(info));
  await page.screenshot({ path: path.join(screenshotsDir, '02_portrait_default.png'), fullPage: true });

  // 4. Click chapter icon - show cards
  await page.click('#headerChapterIcon');
  await new Promise(r => setTimeout(r, 300));
  info = await page.evaluate(() => {
    const cards = document.querySelectorAll('#cardContainer .port-card');
    return {
      stripVisible: document.getElementById('cardStrip')?.classList.contains('visible') || false,
      cardCount: cards.length,
      firstCardSize: cards[0] ? Math.round(cards[0].getBoundingClientRect().width) + 'x' + Math.round(cards[0].getBoundingClientRect().height) : 'N/A',
      tabsVisible: (() => { const t = document.getElementById('cardTabs'); return t ? t.style.display !== 'none' : false; })(),
    };
  });
  console.log('\n=== Portrait with cards ===', JSON.stringify(info));
  await page.screenshot({ path: path.join(screenshotsDir, '03_portrait_cards.png'), fullPage: true });

  // 5. Test UI hidden - cards should remain visible
  await page.evaluate(() => { document.getElementById('phoneScreen').classList.add('ui-hidden'); });
  await new Promise(r => setTimeout(r, 200));
  info = await page.evaluate(() => {
    const strip = document.getElementById('cardStrip');
    return {
      stripOpacity: strip ? getComputedStyle(strip).opacity : 'N/A',
      stripVisible: strip?.classList.contains('visible') || false,
    };
  });
  console.log('\n=== UI Hidden (cards should stay) ===', JSON.stringify(info));
  await page.screenshot({ path: path.join(screenshotsDir, '04_ui_hidden_cards.png'), fullPage: true });
  await page.evaluate(() => { document.getElementById('phoneScreen').classList.remove('ui-hidden'); });

  // 6. Hide cards, click chapter icon again
  await page.click('#headerChapterIcon');
  await new Promise(r => setTimeout(r, 200));
  info = await page.evaluate(() => ({
    stripVisible: document.getElementById('cardStrip')?.classList.contains('visible') || false,
  }));
  console.log('\n=== Cards hidden again ===', JSON.stringify(info));
  await page.screenshot({ path: path.join(screenshotsDir, '05_portrait_no_cards.png'), fullPage: true });

  // 7. Revert to landscape
  await page.click('#bubbleRotate');
  await new Promise(r => setTimeout(r, 500));
  btnSizes = await page.evaluate(() => {
    const ids = ['ctrlLock', 'ctrlRewind', 'ctrlPrev', 'ctrlPlay', 'ctrlNext', 'ctrlForward'];
    const r = {};
    ids.forEach(id => {
      const el = document.getElementById(id);
      if (el) { const b = el.getBoundingClientRect(); r[id] = Math.round(b.width) + 'x' + Math.round(b.height); }
    });
    return r;
  });
  console.log('\n=== Landscape reverted ===', JSON.stringify(btnSizes));
  await page.screenshot({ path: path.join(screenshotsDir, '06_reverted.png'), fullPage: true });

  console.log('\nFinal JS errors:', jsErrors.length ? jsErrors : 'none');
  await browser.close();
  console.log('Done.');
})();
