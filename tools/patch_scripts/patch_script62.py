import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Add touch detection and prevent mousemove from showing UI on touch devices
find_mouse = "window.addEventListener('mousemove', (e) => {"
replace_mouse = "window.isTouch = false;\n  window.addEventListener('touchstart', () => { window.isTouch = true; }, {passive: true});\n  window.addEventListener('mousemove', (e) => {"
content = content.replace(find_mouse, replace_mouse)

find_show = "if (!potentialDrag) { if (!isDragging) showUI(); return; }"
replace_show = "if (!potentialDrag) { if (!isDragging && !window.isTouch) showUI(); return; }"
content = content.replace(find_show, replace_show)

# 2. Update playerContainer click to TOGGLE the UI instead of always hiding it
find_click = """        if (!threeDotMenu.classList.contains('open') && !hwMenu.classList.contains('open') && !(castMenu && castMenu.classList.contains('open'))) {
          hideUI(); 
          clearTimeout(hideTimeout); 
        } else {
          threeDotMenu.classList.remove('open');
          hwMenu.classList.remove('open');
          if(castMenu) castMenu.classList.remove('open');
          if(typeof closeSubmenu === 'function') closeSubmenu();
        }"""
        
replace_click = """        if (!threeDotMenu.classList.contains('open') && !hwMenu.classList.contains('open') && !(castMenu && castMenu.classList.contains('open'))) {
          if (phoneScreen.classList.contains('ui-hidden')) {
            showUI();
          } else {
            hideUI(); 
            clearTimeout(hideTimeout);
          }
        } else {
          threeDotMenu.classList.remove('open');
          hwMenu.classList.remove('open');
          if(castMenu) castMenu.classList.remove('open');
          if(typeof closeSubmenu === 'function') closeSubmenu();
        }"""
        
content = content.replace(find_click, replace_click)


with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
