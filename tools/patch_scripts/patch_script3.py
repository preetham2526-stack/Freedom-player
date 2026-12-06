import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# Update the sliders CSS and Center Indicators CSS
css_patch = """
  /* Vertical Sliders */
  .slider-container {
    position: absolute; top: 160px; width: 24px; height: 180px; 
    border: 1.5px solid white; display: flex; align-items: flex-end; padding: 2px;
    background: rgba(0,0,0,0.4);
    opacity: 0; pointer-events: none; transition: opacity 0.2s;
  }
  .slider-left { left: 24px; }
  .slider-right { right: 24px; }
  
  .slider-left .slider-fill { width: 100%; background: #2196F3; }
  .slider-right .slider-fill { width: 100%; background: #FFEB3B; }
  
  /* Center Indicators */
  .center-indicators {
    position: absolute; top: 50%; left: 50%; transform: translate(-50%, -50%);
    display: flex; gap: 60px; font-size: 32px; font-weight: bold; align-items: center;
  }
  .center-indicator { opacity: 0; transition: opacity 0.2s; display: flex; align-items: center; gap: 8px; text-shadow: 0 2px 4px rgba(0,0,0,0.8); }
"""

# Replace CSS
content = re.sub(r'/\* Vertical Sliders \*/.*?/\* Glossy Black Bottom Section \*/', css_patch + "\n  /* Glossy Black Bottom Section */", content, flags=re.DOTALL)

# Update HTML for Center Indicators to add IDs and class
indicator_html = """
    <!-- Center Indicators -->
    <div class="center-indicators ui-element">
      <div id="vol-indicator" class="center-indicator">
        <svg width="40" height="40" viewBox="0 0 24 24" style="filter: drop-shadow(0 2px 4px rgba(0,0,0,0.8));"><path d="M3 9v6h4l5 5V4L7 9H3zm13.5 3c0-1.77-1.02-3.29-2.5-4.03v8.05c1.48-.73 2.5-2.25 2.5-4.02z"/></svg>
        <span id="vol-val">30</span>
      </div>
      <div id="br-indicator" class="center-indicator">
        <svg width="40" height="40" viewBox="0 0 24 24" style="filter: drop-shadow(0 2px 4px rgba(0,0,0,0.8));"><path d="M12 7c-2.76 0-5 2.24-5 5s2.24 5 5 5 5-2.24 5-5-2.24-5-5-5zM2 13h2c.55 0 1-.45 1-1s-.45-1-1-1H2c-.55 0-1 .45-1 1s.45 1 1 1zm18 0h2c.55 0 1-.45 1-1s-.45-1-1-1h-2c-.55 0-1 .45-1 1s.45 1 1 1zM11 2v2c0 .55.45 1 1 1s1-.45 1-1V2c0-.55-.45-1-1-1s-1 .45-1 1zm0 18v2c0 .55.45 1 1 1s1-.45 1-1v-2c0-.55-.45-1-1-1s-1 .45-1 1zM5.99 4.58c-.39-.39-1.03-.39-1.41 0-.39.39-.39 1.03 0 1.41l1.06 1.06c.39.39 1.03.39 1.41 0 .39-.39.39-1.03 0-1.41L5.99 4.58zm12.37 12.37c-.39-.39-1.03-.39-1.41 0-.39.39-.39 1.03 0 1.41l1.06 1.06c.39.39 1.03.39 1.41 0 .39-.39.39-1.03 0-1.41l-1.06-1.06zm1.06-10.96c.39-.39.39-1.03 0-1.41-.39-.39-1.03-.39-1.41 0l-1.06 1.06c-.39.39-.39 1.03 0 1.41.39.39 1.03.39 1.41 0l1.06-1.06zM7.05 18.36c.39-.39.39-1.03 0-1.41-.39-.39-1.03-.39-1.41 0l-1.06 1.06c-.39.39-.39 1.03 0 1.41.39.39 1.03.39 1.41 0l1.06-1.06z"/></svg>
        <span id="br-val">70</span>
      </div>
    </div>
"""
content = re.sub(r'<!-- Center Indicators -->.*?</div>\s*</div>', indicator_html.strip(), content, flags=re.DOTALL)

# Add IDs to sliders
content = content.replace('class="slider-container slider-left ui-element"', 'id="vol-slider-container" class="slider-container slider-left ui-element"')
content = content.replace('class="slider-container slider-right ui-element"', 'id="br-slider-container" class="slider-container slider-right ui-element"')
content = content.replace('<div class="slider-fill" style="height: 30%;"></div>', '<div id="vol-slider-fill" class="slider-fill" style="height: 30%;"></div>')
content = content.replace('<div class="slider-fill" style="height: 70%;"></div>', '<div id="br-slider-fill" class="slider-fill" style="height: 70%;"></div>')


# Replace Script
js_patch = """
  <script>
    let bubblesVisible = true;
    document.getElementById('collapseBtn').addEventListener('click', function(e) {
      e.stopPropagation();
      bubblesVisible = !bubblesVisible;
      const group = document.getElementById('bubbleGroup');
      if (bubblesVisible) {
        group.style.maxWidth = '500px';
        group.style.opacity = '1';
        this.style.transform = 'rotate(0deg)';
      } else {
        group.style.maxWidth = '0px';
        group.style.opacity = '0';
        this.style.transform = 'rotate(180deg)';
      }
    });

    // Auto-hide logic
    let hideTimeout;
    const phoneScreen = document.querySelector('.phone-screen');
    const playerContainer = document.querySelector('.player-container');

    function showUI() {
      phoneScreen.classList.remove('ui-hidden');
      resetTimeout();
    }
    function hideUI() {
      if(!isDragging) {
        phoneScreen.classList.add('ui-hidden');
      }
    }
    function resetTimeout() {
      clearTimeout(hideTimeout);
      hideTimeout = setTimeout(hideUI, 4000);
    }
    playerContainer.addEventListener('mousemove', function(e) { if(!isDragging) showUI(); });
    
    // DRAG LOGIC FOR SLIDERS
    let isDragging = false;
    let dragType = null; // 'volume' or 'brightness'
    let startY = 0;
    let startVal = 0;
    
    // State
    let currentVol = 30; // 0-100
    let currentBr = 70; // 0-100
    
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
    });

    window.addEventListener('mousemove', function(e) {
      if (!isDragging) return;
      
      // Calculate delta (negative because moving mouse UP means increasing value)
      const deltaY = startY - e.clientY;
      // 200px drag = 100% change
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
    });

    window.addEventListener('mouseup', function(e) {
      if (isDragging) {
        isDragging = false;
        
        hideSliderTimeout = setTimeout(() => {
          volSliderContainer.style.opacity = '0';
          volIndicator.style.opacity = '0';
          brSliderContainer.style.opacity = '0';
          brIndicator.style.opacity = '0';
        }, 1500);
        
        resetTimeout(); // Reset main UI hide timeout
      }
    });
    
    // Click background to hide UI (if we didn't drag)
    playerContainer.addEventListener('click', function(e) {
      if (e.target === playerContainer && !dragType) {
        if (phoneScreen.classList.contains('ui-hidden')) {
          showUI();
        } else {
          hideUI();
          clearTimeout(hideTimeout);
        }
      }
      dragType = null; // reset for next click
    });

    resetTimeout();
  </script>
</body>
"""

content = re.sub(r'<script>.*?</script>\s*</body>', js_patch.strip(), content, flags=re.DOTALL)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
