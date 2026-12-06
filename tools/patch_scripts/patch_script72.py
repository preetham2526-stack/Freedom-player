import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_mousedown = """  playerContainer.addEventListener('mousedown', function(e) {
    if (window.isUiLocked) return;
    if (e.target.closest('.ui-element') && !e.target.classList.contains('center-indicators')) return;
    potentialDrag = true; hasMovedThreshold = false; dragStartX = e.clientX; dragStartY = e.clientY;
  });"""

replace_mousedown = """  function handlePlayerPointerDown(e) {
    if (window.isUiLocked) return;
    if (e.target.closest('.ui-element') && !e.target.classList.contains('center-indicators')) return;
    
    potentialDrag = true; 
    hasMovedThreshold = false; 
    
    const clientX = e.touches ? e.touches[0].clientX : e.clientX;
    const clientY = e.touches ? e.touches[0].clientY : e.clientY;
    dragStartX = clientX; 
    dragStartY = clientY;
    
    const rect = playerContainer.getBoundingClientRect();
    const rightThreshold = rect.left + rect.width / 2;
    const debugBox = document.getElementById('debug-box');
    if(debugBox) debugBox.innerText = `Down at ${Math.round(clientX)}, Threshold: ${Math.round(rightThreshold)}`;
    
    if (clientX > rightThreshold) {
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


find_touchmove = """  window.addEventListener('touchmove', (e) => { 
    if (typeof startX !== 'undefined' && typeof startY !== 'undefined') {
      const clientX = e.touches[0].clientX;
      const clientY = e.touches[0].clientY;
      if (Math.abs(clientX - startX) > 10 || Math.abs(clientY - startY) > 10) {
        clearTimeout(speedTimer);
      }
    }
  }, {passive: true});"""

replace_touchmove = """  window.addEventListener('touchmove', (e) => { 
    if (typeof dragStartX !== 'undefined' && typeof dragStartY !== 'undefined') {
      const clientX = e.touches[0].clientX;
      const clientY = e.touches[0].clientY;
      if (Math.abs(clientX - dragStartX) > 10 || Math.abs(clientY - dragStartY) > 10) {
        const debugBox = document.getElementById('debug-box');
        if(debugBox) debugBox.innerText += ' | TouchMove Jitter Cleared';
        clearTimeout(speedTimer);
      }
    }
  }, {passive: true});"""

content = content.replace(find_touchmove, replace_touchmove)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
