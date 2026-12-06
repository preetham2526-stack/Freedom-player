import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_mousedown = """  playerContainer.addEventListener('mousedown', function(e) {
    if (window.isUiLocked) return;
    if (e.target.closest('.ui-element') && !e.target.classList.contains('center-indicators')) return;
    
    potentialDrag = true;
    startX = e.clientX;
    startY = e.clientY;
    
    const rect = playerContainer.getBoundingClientRect();
    if (startX > rect.left + rect.width / 2) {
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

replace_mousedown = """  function handlePlayerPointerDown(e) {
    if (window.isUiLocked) return;
    if (e.target.closest('.ui-element') && !e.target.classList.contains('center-indicators')) return;
    
    potentialDrag = true;
    const clientX = e.touches ? e.touches[0].clientX : e.clientX;
    const clientY = e.touches ? e.touches[0].clientY : e.clientY;
    
    startX = clientX;
    startY = clientY;
    
    const rect = playerContainer.getBoundingClientRect();
    if (clientX > rect.left + rect.width / 2) {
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
  }

  playerContainer.addEventListener('mousedown', handlePlayerPointerDown);
  playerContainer.addEventListener('touchstart', handlePlayerPointerDown, {passive: true});"""

content = content.replace(find_mousedown, replace_mousedown)

find_mouseup = """  window.addEventListener('mouseup', function(e) {"""
replace_mouseup = """  function handlePointerUp() {
    clearTimeout(speedTimer);
    if (isSpeeding) {
      isSpeeding = false;
      const overlay = document.getElementById('speed-overlay');
      if (overlay) overlay.style.opacity = '0';
      window.justSpedUp = true;
      setTimeout(() => window.justSpedUp = false, 100);
    }
  }
  
  window.addEventListener('mouseup', function(e) {
    handlePointerUp();"""

content = content.replace(find_mouseup, replace_mouseup)

find_clears = """  window.addEventListener('mouseup', function(e) {
    handlePointerUp();"""
replace_clears = """  window.addEventListener('mouseup', function(e) {
    handlePointerUp();
"""
# actually just add touchend listener
add_touchend = """  window.addEventListener('touchend', handlePointerUp);
  window.addEventListener('touchcancel', handlePointerUp);"""

content = content.replace('  window.addEventListener(\'mouseup\', function(e) {', add_touchend + '\n  window.addEventListener(\'mouseup\', function(e) {')

# Also need to clear timer on touchmove
find_mousemove = """  window.addEventListener('mousemove', (e) => { 
    if (window.isEditMode) return;
    if (window.isUiLocked) return;"""
    
replace_mousemove = """  window.addEventListener('touchmove', (e) => { clearTimeout(speedTimer); }, {passive: true});
  window.addEventListener('mousemove', (e) => { 
    if (window.isEditMode) return;
    if (window.isUiLocked) return;"""
content = content.replace(find_mousemove, replace_mousemove)

# Fix double clear timer that I might have messed up in previous replace_mouseup
content = content.replace("""    handlePointerUp();
    clearTimeout(speedTimer);
    if (isSpeeding) {""", """    handlePointerUp();
    potentialDrag = false;
    if (isDragging) {""")


with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
