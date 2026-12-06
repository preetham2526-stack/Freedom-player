import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Inject HTML Overlay
overlay_html = """
  <div id="speed-overlay" style="position: absolute; top: 15%; left: 50%; transform: translateX(-50%); background: rgba(0,0,0,0.8); padding: 8px 16px; border-radius: 20px; font-size: 14px; font-weight: bold; pointer-events: none; opacity: 0; transition: opacity 0.2s; z-index: 200; display: flex; align-items: center; justify-content: center;">
    <span id="speed-overlay-text" style="letter-spacing: 0.5px;">▶▶ 2x Speed</span>
  </div>
"""
content = content.replace('<div class="center-indicators ui-element">', overlay_html + '\n      <div class="center-indicators ui-element">')

# 2. Add global variables
vars_js = """
  window.MOCK_CUSTOM_SPEED = '2x';
  let speedTimer;
  let isSpeeding = false;
  window.justSpedUp = false;
"""
content = content.replace('  let pressTimer;', vars_js + '\n  let pressTimer;')

# 3. Modify playerContainer mousedown
find_mousedown = """    potentialDrag = true;
    startX = e.clientX;
    startY = e.clientY;
  });"""

replace_mousedown = """    potentialDrag = true;
    startX = e.clientX;
    startY = e.clientY;
    
    if (startX > window.innerWidth / 2) {
      speedTimer = setTimeout(() => {
        if (isDragging) return;
        isSpeeding = true;
        const overlay = document.getElementById('speed-overlay');
        if(overlay) {
          overlay.style.opacity = '1';
          document.getElementById('speed-overlay-text').innerText = `▶▶ ${window.MOCK_CUSTOM_SPEED} Speed`;
        }
      }, 500); 
    }
  });"""
content = content.replace(find_mousedown, replace_mousedown)

# 4. Modify mousemove to clear speedTimer if dragging
find_mousemove = """      hasMovedThreshold = true;
      if (Math.abs(deltaX) > Math.abs(deltaY) * 1.5) {"""
replace_mousemove = """      hasMovedThreshold = true;
      clearTimeout(speedTimer);
      if (Math.abs(deltaX) > Math.abs(deltaY) * 1.5) {"""
content = content.replace(find_mousemove, replace_mousemove)

# 5. Modify mouseup
find_mouseup = """  window.addEventListener('mouseup', function(e) {
    potentialDrag = false;"""
replace_mouseup = """  window.addEventListener('mouseup', function(e) {
    clearTimeout(speedTimer);
    if (isSpeeding) {
      isSpeeding = false;
      const overlay = document.getElementById('speed-overlay');
      if (overlay) overlay.style.opacity = '0';
      window.justSpedUp = true;
      setTimeout(() => window.justSpedUp = false, 100);
    }
    potentialDrag = false;"""
content = content.replace(find_mouseup, replace_mouseup)

# 6. Modify playerContainer click
find_click = """  playerContainer.addEventListener('click', function(e) {
    if (window.isUiLocked) return;
    if (hasMovedThreshold) return;"""
replace_click = """  playerContainer.addEventListener('click', function(e) {
    if (window.isUiLocked) return;
    if (hasMovedThreshold) return;
    if (window.justSpedUp) return;"""
content = content.replace(find_click, replace_click)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
