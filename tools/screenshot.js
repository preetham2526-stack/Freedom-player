const puppeteer = require('puppeteer');

(async () => {
  const browser = await puppeteer.launch({ headless: true, args: ['--no-sandbox'] });
  const page = await browser.newPage();
  
  await page.goto('file:///media/cinnamon/Ventoy/media player project/mockup.html');
  await page.waitForTimeout(2000);
  await page.screenshot({ path: 'debug_screenshot.png' });
  await browser.close();
})();
