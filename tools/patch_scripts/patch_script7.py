import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# Grab everything from DRAG LOGIC down to the end of the script
pattern = r'// DRAG LOGIC FOR SLIDERS.*?</script>'

js_replace = """// DRAG LOGIC FOR SLIDERS
    let isDragging = false;
    let potentialDrag = false;
    let hasMovedThreshold = false;
    let dragType = null;
    let startY = 0;
    let dragStartX = 0;
    let dragStartY = 0;
    let startVal = 0;
    
    let currentVol = 30;
    let currentBr = 70;
    
    const volSliderContainer = document.getElementById('vol-slider-container');
    const volSliderFill = document.getElementById('vol-slider-fill');
    const volIndicator = document.getElementById('vol-indicator');
    const volVal = document.getElementById('vol-val');
    
    const brSliderContainer = document.getElementById('br-slider-container');
    const brSliderFill = document.getElementById('br-slider-fill');
    const brIndicator = document.getElementById('br-indicator');
    const brVal = document.getElementById('br-val');
    
    let hideSliderTimeout;

    playerContainer.addEventListener('mousedown', function(e) {
      if (e.target.closest('.ui-element') && !e.target.classList.contains('center-indicators')) {
        return;
      }
      potentialDrag = true;
      hasMovedThreshold = false;
      dragStartX = e.clientX;
      dragStartY = e.clientY;
    });

    window.addEventListener('mousemove', function(e) {
      if (!potentialDrag) {
        if (!isDragging) showUI();
        return;
      }
      
      const deltaY = dragStartY - e.clientY;
      
      // If we haven't crossed the 10px swipe threshold yet
      if (!isDragging && Math.abs(deltaY) > 10) {
        hasMovedThreshold = true;
        
        const rect = playerContainer.getBoundingClientRect();
        const x = dragStartX - rect.left;
        const y = dragStartY - rect.top;
        
        const topBarHeight = document.querySelector('.top-bar').offsetHeight;
        const bottomBarHeight = document.querySelector('.bottom-section').offsetHeight;
        
        // Only trigger if vertically between the glossy bars
        if (y > topBarHeight && y < (rect.height - bottomBarHeight)) {
          // Left 25% -> Brightness
          if (x < rect.width * 0.25) {
            isDragging = true;
            dragType = 'brightness';
            startY = dragStartY;
            startVal = currentBr;
            clearTimeout(hideSliderTimeout);
            showUI();
            volSliderContainer.style.opacity = '0';
            volIndicator.style.opacity = '0';
            brSliderContainer.style.opacity = '1';
            brIndicator.style.opacity = '1';
          } 
          // Right 25% -> Volume
          else if (x > rect.width * 0.75) {
            isDragging = true;
            dragType = 'volume';
            startY = dragStartY;
            startVal = currentVol;
            clearTimeout(hideSliderTimeout);
            showUI();
            brSliderContainer.style.opacity = '0';
            brIndicator.style.opacity = '0';
            volSliderContainer.style.opacity = '1';
            volIndicator.style.opacity = '1';
          }
        }
      }

      if (isDragging) {
        let percentageChange = (deltaY / 200) * 100;
        if (dragType === 'brightness') {
          currentBr = Math.min(100, Math.max(0, startVal + percentageChange));
          brSliderFill.style.height = `${currentBr}%`;
          brVal.innerText = Math.round(currentBr);
        } else {
          currentVol = Math.min(100, Math.max(0, startVal + percentageChange));
          volSliderFill.style.height = `${currentVol}%`;
          volVal.innerText = Math.round(currentVol);
        }
      }
    });

    window.addEventListener('mouseup', function(e) {
      potentialDrag = false;
      if (isDragging) {
        isDragging = false;
        dragType = null;
        
        hideSliderTimeout = setTimeout(() => {
          volSliderContainer.style.opacity = '0';
          volIndicator.style.opacity = '0';
          brSliderContainer.style.opacity = '0';
          brIndicator.style.opacity = '0';
        }, 1500);
        
        resetTimeout();
      }
    });
    
    // Click background to hide UI
    playerContainer.addEventListener('click', function(e) {
      if (hasMovedThreshold) return; // Prevent click if we were swiping
      
      if (e.target === playerContainer) {
        if (phoneScreen.classList.contains('ui-hidden')) {
          showUI();
        } else {
          hideUI();
          clearTimeout(hideTimeout);
        }
      }
    });

    resetTimeout();
  </script>"""

content = re.sub(pattern, js_replace, content, flags=re.DOTALL)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
