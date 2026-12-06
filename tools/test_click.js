const puppeteer = require('puppeteer');
(async () => {
  const browser = await puppeteer.launch({ channel: 'chrome', args: ['--no-sandbox'] });
  const page = await browser.newPage();
  
  page.on('console', msg => console.log('PAGE LOG:', msg.text()));
  page.on('pageerror', err => console.log('PAGE ERROR:', err.toString()));
  
  await page.goto('file://' + __dirname + '/../filemanager.html');
  
  console.log("Clicking hamburger...");
  await page.click('#btnHamburger');
  
  const drawerOpen = await page.$eval('#sideDrawer', el => el.classList.contains('open'));
  console.log("Drawer open state:", drawerOpen);
  
  console.log("Clicking three dot...");
  await page.click('#btnThreeDot');
  
  const dropdownOpen = await page.$eval('#threeDotMenu', el => el.classList.contains('open'));
  console.log("Dropdown open state:", dropdownOpen);
  
  await browser.close();
})();
