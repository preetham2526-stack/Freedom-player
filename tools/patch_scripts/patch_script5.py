import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# We need to replace the mousedown logic inside the script.
js_find = """playerContainer.addEventListener('mousedown', function(e) {
      if (e.target.closest('.ui-element') && !e.target.classList.contains('center-indicators')) {
        // If clicking on actual UI buttons, just toggle hide/show or interact
        return;
      }
      
      const rect = playerContainer.getBoundingClientRect();
      const x = e.clientX - rect.left;
      
      isDragging = true;
      startY = e.clientY;
      clearTimeout(hideSliderTimeout);
      showUI(); // Force UI to show while dragging
      
      // LEFT side touch -> Brightness (which shows on RIGHT side)
      if (x < rect.width / 2) {
        dragType = 'brightness';
        startVal = currentBr;
        brSliderContainer.style.opacity = '1';
        brIndicator.style.opacity = '1';
      } 
      // RIGHT side touch -> Volume (which shows on LEFT side)
      else {
        dragType = 'volume';
        startVal = currentVol;
        volSliderContainer.style.opacity = '1';
        volIndicator.style.opacity = '1';
      }
    });"""

js_replace = """playerContainer.addEventListener('mousedown', function(e) {
      if (e.target.closest('.ui-element') && !e.target.classList.contains('center-indicators')) {
        return;
      }
      
      const rect = playerContainer.getBoundingClientRect();
      const x = e.clientX - rect.left;
      const y = e.clientY - rect.top;
      
      const topBarHeight = document.querySelector('.top-bar').offsetHeight;
      const bottomBarHeight = document.querySelector('.bottom-section').offsetHeight;
      
      // Only trigger if vertically between the glossy bars
      if (y > topBarHeight && y < (rect.height - bottomBarHeight)) {
        
        // Left 25% -> Brightness Slider
        if (x < rect.width * 0.25) {
          isDragging = true;
          dragType = 'brightness';
          startY = e.clientY;
          startVal = currentBr;
          clearTimeout(hideSliderTimeout);
          showUI();
          brSliderContainer.style.opacity = '1';
          brIndicator.style.opacity = '1';
        } 
        // Right 25% -> Volume Slider
        else if (x > rect.width * 0.75) {
          isDragging = true;
          dragType = 'volume';
          startY = e.clientY;
          startVal = currentVol;
          clearTimeout(hideSliderTimeout);
          showUI();
          volSliderContainer.style.opacity = '1';
          volIndicator.style.opacity = '1';
        }
      }
    });"""

content = content.replace(js_find, js_replace)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
