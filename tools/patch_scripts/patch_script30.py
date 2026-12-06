import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Add HW Btn ID and Cursor
find_hw = '<div style="font-weight: bold; font-size: 16px;">HW</div>'
replace_hw = '<div id="hwBtn" style="font-weight: bold; font-size: 16px; cursor: pointer;">HW</div>'
content = content.replace(find_hw, replace_hw)

# 2. Add HW Menu CSS
css_find = """  .three-dot-menu.open { opacity: 1; pointer-events: auto; }"""
css_replace = """  .three-dot-menu.open { opacity: 1; pointer-events: auto; }
  .hw-menu {
    position: absolute; top: 76px; right: 100px; width: 180px;
    background: rgba(20, 20, 20, 0.95); border: 1px solid #444; border-radius: 8px;
    box-shadow: 0 4px 12px rgba(0,0,0,0.8); display: flex; flex-direction: column; overflow: hidden;
    opacity: 0; pointer-events: none; transition: opacity 0.2s; z-index: 200;
  }
  .hw-menu.open { opacity: 1; pointer-events: auto; }"""
content = content.replace(css_find, css_replace)

# 3. Add HW Menu HTML
html_find = """      <!-- Nested Menu Dialog -->"""
html_replace = """      <!-- HW Menu Dialog -->
      <div class="hw-menu ui-element" id="hwMenu">
        <div class="menu-item hw-option">HW</div>
        <div class="menu-item hw-option">HW+</div>
        <div class="menu-item hw-option">SW</div>
        <div class="menu-item hw-option">GPU Acceleration</div>
      </div>
      
      <!-- Nested Menu Dialog -->"""
content = content.replace(html_find, html_replace)

# 4. Add HW Menu JS
js_find = """  threeDotsBtn.addEventListener('click', (e) => {
    e.stopPropagation();
    threeDotMenu.classList.toggle('open');
    if(!threeDotMenu.classList.contains('open')) { closeSubmenu(); }
  });"""

js_replace = """  const hwBtn = document.getElementById('hwBtn');
  const hwMenu = document.getElementById('hwMenu');
  
  hwBtn.addEventListener('click', (e) => {
    e.stopPropagation();
    hwMenu.classList.toggle('open');
    threeDotMenu.classList.remove('open'); // close the other menu
  });
  
  document.querySelectorAll('.hw-option').forEach(opt => {
    opt.addEventListener('click', function(e) {
      e.stopPropagation();
      let val = this.innerText;
      hwBtn.innerText = val === 'GPU Acceleration' ? 'GPU' : val;
      hwMenu.classList.remove('open');
    });
  });

  threeDotsBtn.addEventListener('click', (e) => {
    e.stopPropagation();
    threeDotMenu.classList.toggle('open');
    hwMenu.classList.remove('open');
    if(!threeDotMenu.classList.contains('open')) { closeSubmenu(); }
  });"""
content = content.replace(js_find, js_replace)

# 5. Fix outside click logic to also close HW Menu
click_find = """    if (threeDotMenu.contains(e.target)) return;"""
click_replace = """    if (threeDotMenu.contains(e.target) || (hwMenu && hwMenu.contains(e.target))) return;"""
content = content.replace(click_find, click_replace)

click_hide_find = """        if (!threeDotMenu.classList.contains('open')) {
          hideUI(); 
          clearTimeout(hideTimeout); 
        } else {
          threeDotMenu.classList.remove('open');
          closeSubmenu();
        }"""
        
click_hide_replace = """        if (!threeDotMenu.classList.contains('open') && !hwMenu.classList.contains('open')) {
          hideUI(); 
          clearTimeout(hideTimeout); 
        } else {
          threeDotMenu.classList.remove('open');
          hwMenu.classList.remove('open');
          closeSubmenu();
        }"""
content = content.replace(click_hide_find, click_hide_replace)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
