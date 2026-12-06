import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Add Cast Button HTML
find_cc = '<svg id="ccBtn"'
replace_cc = '<svg id="castBtn" class="icon-btn" width="24" height="24" viewBox="0 0 24 24"><path d="M1 18v3h3c0-1.66-1.34-3-3-3zm0-4v2c2.76 0 5 2.24 5 5h2c0-3.87-3.13-7-7-7zm0-4v2c4.97 0 9 4.03 9 9h2c0-6.08-4.93-11-11-11zm20-7H3c-1.1 0-2 .9-2 2v3h2V5h18v14h-7v2h7c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2z"/></svg>\n          <svg id="ccBtn"'
content = content.replace(find_cc, replace_cc)

# 2. Add Cast Menu HTML
find_hw_menu = '      <!-- HW Menu Dialog -->'
replace_hw_menu = """      <!-- Cast Menu Dialog -->
      <div class="hw-menu ui-element" id="castMenu" style="right: 140px; width: 220px;">
        <div class="menu-item" style="font-weight: bold; color: #888; font-size: 12px; pointer-events: none;">Cast to device</div>
        <div class="menu-item cast-option">Living Room TV</div>
        <div class="menu-item cast-option">Bedroom Chromecast</div>
        <div class="menu-item cast-option">Shield TV Pro</div>
      </div>
      
      <!-- HW Menu Dialog -->"""
content = content.replace(find_hw_menu, replace_hw_menu)

# 3. Add Cast Menu JS Logic
find_hw_js = "  const hwBtn = document.getElementById('hwBtn');"
replace_hw_js = """  const castBtn = document.getElementById('castBtn');
  const castMenu = document.getElementById('castMenu');
  
  if (castBtn) {
    castBtn.addEventListener('click', (e) => {
      e.stopPropagation();
      castMenu.classList.toggle('open');
      if (hwMenu) hwMenu.classList.remove('open');
      if (threeDotMenu) threeDotMenu.classList.remove('open');
    });
  }
  
  document.querySelectorAll('.cast-option').forEach(opt => {
    opt.addEventListener('click', function(e) {
      e.stopPropagation();
      window.showToast('Casting to ' + this.innerText + '...');
      castMenu.classList.remove('open');
      // Light up the cast button blue to show it's active
      castBtn.style.fill = '#2196F3';
    });
  });

  const hwBtn = document.getElementById('hwBtn');"""
content = content.replace(find_hw_js, replace_hw_js)

# 4. Update other menus to close Cast Menu when opened
find_hw_click = "hwMenu.classList.toggle('open');\n    threeDotMenu.classList.remove('open'); // close the other menu"
replace_hw_click = "hwMenu.classList.toggle('open');\n    threeDotMenu.classList.remove('open');\n    if (castMenu) castMenu.classList.remove('open');"
content = content.replace(find_hw_click, replace_hw_click)

find_3dot_click = "threeDotMenu.classList.toggle('open');\n    hwMenu.classList.remove('open');"
replace_3dot_click = "threeDotMenu.classList.toggle('open');\n    hwMenu.classList.remove('open');\n    if (castMenu) castMenu.classList.remove('open');"
content = content.replace(find_3dot_click, replace_3dot_click)

find_outside_click = "if (threeDotMenu.contains(e.target) || (hwMenu && hwMenu.contains(e.target))) return;"
replace_outside_click = "if (threeDotMenu.contains(e.target) || (hwMenu && hwMenu.contains(e.target)) || (castMenu && castMenu.contains(e.target))) return;"
content = content.replace(find_outside_click, replace_outside_click)

find_hide = "if (!threeDotMenu.classList.contains('open') && !hwMenu.classList.contains('open')) {"
replace_hide = "if (!threeDotMenu.classList.contains('open') && !hwMenu.classList.contains('open') && !(castMenu && castMenu.classList.contains('open'))) {"
content = content.replace(find_hide, replace_hide)

find_hide_else = "threeDotMenu.classList.remove('open');\n          hwMenu.classList.remove('open');\n          closeSubmenu();"
replace_hide_else = "threeDotMenu.classList.remove('open');\n          hwMenu.classList.remove('open');\n          if(castMenu) castMenu.classList.remove('open');\n          closeSubmenu();"
content = content.replace(find_hide_else, replace_hide_else)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
