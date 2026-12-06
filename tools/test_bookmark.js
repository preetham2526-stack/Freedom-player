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

  // Switch to portrait
  await page.click('#bubbleRotate');
  await new Promise(r => setTimeout(r, 500));

  // Find the progress thumb and long-press it
  const thumbBox = await page.evaluate(() => {
    const thumb = document.getElementById('progressThumb');
    if (!thumb) return null;
    const r = thumb.getBoundingClientRect();
    return { x: r.x + r.width/2, y: r.y + r.height/2 };
  });
  console.log('Thumb position:', JSON.stringify(thumbBox));

  if (thumbBox) {
    // Long-press: mousedown, wait 600ms, mouseup
    await page.mouse.move(thumbBox.x, thumbBox.y);
    await page.mouse.down();
    await new Promise(r => setTimeout(r, 600));
    await page.mouse.up();
    await new Promise(r => setTimeout(r, 300));

    // Check if dialog appeared
    const dialogState = await page.evaluate(() => {
      const dialog = document.getElementById('bookmarkDialog');
      return {
        visible: dialog ? dialog.style.display : 'NOT FOUND',
        timeLabel: document.getElementById('bookmarkDialogTime')?.textContent || 'N/A',
      };
    });
    console.log('Dialog state after long-press:', JSON.stringify(dialogState));
    await page.screenshot({ path: path.join(screenshotsDir, '07_bookmark_dialog.png'), fullPage: true });

    // Type a name and save
    if (dialogState.visible === 'flex') {
      await page.type('#bookmarkNameInput', 'Cool moment');
      await page.click('#bookmarkSaveBtn');
      await new Promise(r => setTimeout(r, 300));

      const afterSave = await page.evaluate(() => {
        return {
          dialogVisible: document.getElementById('bookmarkDialog')?.style.display,
          bookmarkCount: window.videoBookmarks?.length || 0,
          lastBookmark: window.videoBookmarks?.slice(-1)[0] || null,
        };
      });
      console.log('After save:', JSON.stringify(afterSave));
      await page.screenshot({ path: path.join(screenshotsDir, '08_after_bookmark_save.png'), fullPage: true });
    }
  }

  // Verify toast appeared
  const toastState = await page.evaluate(() => {
    const toast = document.getElementById('toast-indicator');
    return { text: toast?.textContent, opacity: toast?.style.opacity };
  });
  console.log('Toast:', JSON.stringify(toastState));

  console.log('\nJS errors:', jsErrors.length ? jsErrors : 'none');
  await browser.close();
  console.log('Done.');
})();
