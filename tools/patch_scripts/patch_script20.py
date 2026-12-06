import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Inject the seek indicator HTML
indicator_html = """        <div id="br-indicator" class="center-indicator"><svg width="40" height="40" viewBox="0 0 24 24" style="filter: drop-shadow(0 2px 4px rgba(0,0,0,0.8));"><path d="M12 7c-2.76 0-5 2.24-5 5s2.24 5 5 5 5-2.24 5-5-2.24-5-5-5zM2 13h2c.55 0 1-.45 1-1s-.45-1-1-1H2c-.55 0-1 .45-1 1s.45 1 1 1zm18 0h2c.55 0 1-.45 1-1s-.45-1-1-1h-2c-.55 0-1 .45-1 1s.45 1 1 1zM11 2v2c0 .55.45 1 1 1s1-.45 1-1V2c0-.55-.45-1-1-1s-1 .45-1 1zm0 18v2c0 .55.45 1 1 1s1-.45 1-1v-2c0-.55-.45-1-1-1s-1 .45-1 1zM5.99 4.58c-.39-.39-1.03-.39-1.41 0-.39.39-.39 1.03 0 1.41l1.06 1.06c.39.39 1.03.39 1.41 0 .39-.39.39-1.03 0-1.41L5.99 4.58zm12.37 12.37c-.39-.39-1.03-.39-1.41 0-.39.39-.39 1.03 0 1.41l1.06 1.06c.39.39 1.03.39 1.41 0 .39-.39.39-1.03 0-1.41l-1.06-1.06zm1.06-10.96c.39-.39.39-1.03 0-1.41-.39-.39-1.03-.39-1.41 0l-1.06 1.06c-.39.39-.39 1.03 0 1.41.39.39 1.03.39 1.41 0l1.06-1.06zM7.05 18.36c.39-.39.39-1.03 0-1.41-.39-.39-1.03-.39-1.41 0l-1.06 1.06c-.39.39-.39 1.03 0 1.41.39.39 1.03.39 1.41 0l1.06-1.06z"/></svg><span id="br-val">70</span></div>
        <div id="seek-indicator" class="center-indicator" style="flex-direction: column; gap: 4px; background: rgba(0,0,0,0.6); padding: 12px 24px; border-radius: 8px;">
          <div style="font-size: 24px; display: flex; align-items: center; gap: 8px;">
            <span id="seek-icon-left" style="display: none;">&#171;</span>
            <span id="seek-time-delta">[+00:15]</span>
            <span id="seek-icon-right">&#187;</span>
          </div>
        </div>"""
content = content.replace('        <div id="br-indicator" class="center-indicator"><svg width="40" height="40" viewBox="0 0 24 24" style="filter: drop-shadow(0 2px 4px rgba(0,0,0,0.8));"><path d="M12 7c-2.76 0-5 2.24-5 5s2.24 5 5 5 5-2.24 5-5-2.24-5-5-5zM2 13h2c.55 0 1-.45 1-1s-.45-1-1-1H2c-.55 0-1 .45-1 1s.45 1 1 1zm18 0h2c.55 0 1-.45 1-1s-.45-1-1-1h-2c-.55 0-1 .45-1 1s.45 1 1 1zM11 2v2c0 .55.45 1 1 1s1-.45 1-1V2c0-.55-.45-1-1-1s-1 .45-1 1zm0 18v2c0 .55.45 1 1 1s1-.45 1-1v-2c0-.55-.45-1-1-1s-1 .45-1 1zM5.99 4.58c-.39-.39-1.03-.39-1.41 0-.39.39-.39 1.03 0 1.41l1.06 1.06c.39.39 1.03.39 1.41 0 .39-.39.39-1.03 0-1.41L5.99 4.58zm12.37 12.37c-.39-.39-1.03-.39-1.41 0-.39.39-.39 1.03 0 1.41l1.06 1.06c.39.39 1.03.39 1.41 0 .39-.39.39-1.03 0-1.41l-1.06-1.06zm1.06-10.96c.39-.39.39-1.03 0-1.41-.39-.39-1.03-.39-1.41 0l-1.06 1.06c-.39.39-.39 1.03 0 1.41.39.39 1.03.39 1.41 0l1.06-1.06zM7.05 18.36c.39-.39.39-1.03 0-1.41-.39-.39-1.03-.39-1.41 0l-1.06 1.06c-.39.39-.39 1.03 0 1.41.39.39 1.03.39 1.41 0l1.06-1.06z"/></svg><span id="br-val">70</span></div>', indicator_html)

# 2. Update JS to handle dragType = 'seek'
js_find = """  window.addEventListener('mousemove', function(e) {
    if (!potentialDrag) { if (!isDragging) showUI(); return; }
    
    const deltaY = dragStartY - e.clientY;
    if (!isDragging && Math.abs(deltaY) > 10) {
      hasMovedThreshold = true;
      const rect = playerContainer.getBoundingClientRect();
      const x = dragStartX - rect.left, y = dragStartY - rect.top;
      const topBarHeight = document.querySelector('.top-bar').offsetHeight, bottomBarHeight = document.querySelector('.bottom-section').offsetHeight;
      
      if (y > topBarHeight && y < (rect.height - bottomBarHeight)) {
        if (x < rect.width * 0.25) {
          isDragging = true; dragType = 'brightness'; startY = dragStartY; startVal = currentBr; clearTimeout(hideSliderTimeout); showUI();
          document.getElementById('vol-slider-container').style.opacity = '0'; document.getElementById('vol-indicator').style.opacity = '0';
          document.getElementById('br-slider-container').style.opacity = '1'; document.getElementById('br-indicator').style.opacity = '1';
        } else if (x > rect.width * 0.75) {
          isDragging = true; dragType = 'volume'; startY = dragStartY; startVal = currentVol; clearTimeout(hideSliderTimeout); showUI();
          document.getElementById('br-slider-container').style.opacity = '0'; document.getElementById('br-indicator').style.opacity = '0';
          document.getElementById('vol-slider-container').style.opacity = '1'; document.getElementById('vol-indicator').style.opacity = '1';
        }
      }
    }

    if (isDragging) {
      let percentageChange = (deltaY / 200) * 100;
      if (dragType === 'brightness') {
        currentBr = Math.min(100, Math.max(0, startVal + percentageChange));
        document.getElementById('br-slider-fill').style.height = `${currentBr}%`; document.getElementById('br-val').innerText = Math.round(currentBr);
      } else {
        currentVol = Math.min(100, Math.max(0, startVal + percentageChange));
        document.getElementById('vol-slider-fill').style.height = `${currentVol}%`; document.getElementById('vol-val').innerText = Math.round(currentVol);
      }
    }
  });"""

js_replace = """  window.addEventListener('mousemove', function(e) {
    if (!potentialDrag) { if (!isDragging) showUI(); return; }
    
    const deltaX = e.clientX - dragStartX;
    const deltaY = dragStartY - e.clientY;
    
    if (!isDragging && (Math.abs(deltaX) > 10 || Math.abs(deltaY) > 10)) {
      hasMovedThreshold = true;
      const rect = playerContainer.getBoundingClientRect();
      const x = dragStartX - rect.left, y = dragStartY - rect.top;
      const topBarHeight = document.querySelector('.top-bar').offsetHeight, bottomBarHeight = document.querySelector('.bottom-section').offsetHeight;
      
      // Determine dominant swipe direction
      if (Math.abs(deltaX) > Math.abs(deltaY) * 1.5) {
        // HORIZONTAL SWIPE -> SEEKING
        isDragging = true; dragType = 'seek';
        clearTimeout(hideSliderTimeout); showUI();
        document.getElementById('vol-indicator').style.opacity = '0';
        document.getElementById('br-indicator').style.opacity = '0';
        document.getElementById('seek-indicator').style.opacity = '1';
      } else {
        // VERTICAL SWIPE -> VOLUME / BRIGHTNESS
        if (y > topBarHeight && y < (rect.height - bottomBarHeight)) {
          if (x < rect.width * 0.25) {
            isDragging = true; dragType = 'brightness'; startY = dragStartY; startVal = currentBr; clearTimeout(hideSliderTimeout); showUI();
            document.getElementById('vol-slider-container').style.opacity = '0'; document.getElementById('vol-indicator').style.opacity = '0';
            document.getElementById('seek-indicator').style.opacity = '0';
            document.getElementById('br-slider-container').style.opacity = '1'; document.getElementById('br-indicator').style.opacity = '1';
          } else if (x > rect.width * 0.75) {
            isDragging = true; dragType = 'volume'; startY = dragStartY; startVal = currentVol; clearTimeout(hideSliderTimeout); showUI();
            document.getElementById('br-slider-container').style.opacity = '0'; document.getElementById('br-indicator').style.opacity = '0';
            document.getElementById('seek-indicator').style.opacity = '0';
            document.getElementById('vol-slider-container').style.opacity = '1'; document.getElementById('vol-indicator').style.opacity = '1';
          }
        }
      }
    }

    if (isDragging) {
      if (dragType === 'seek') {
        // 1 pixel = roughly 1 second of seek time
        let secondsDelta = Math.round(deltaX / 2);
        let sign = secondsDelta >= 0 ? '+' : '-';
        let absSec = Math.abs(secondsDelta);
        let mins = Math.floor(absSec / 60);
        let secs = absSec % 60;
        let timeStr = sign + (mins > 0 ? mins + ':' : '') + (secs < 10 ? '0' : '') + secs;
        
        document.getElementById('seek-time-delta').innerText = '[' + timeStr + ']';
        document.getElementById('seek-icon-left').style.display = secondsDelta < 0 ? 'inline' : 'none';
        document.getElementById('seek-icon-right').style.display = secondsDelta >= 0 ? 'inline' : 'none';
        
      } else {
        let percentageChange = (deltaY / 200) * 100;
        if (dragType === 'brightness') {
          currentBr = Math.min(100, Math.max(0, startVal + percentageChange));
          document.getElementById('br-slider-fill').style.height = `${currentBr}%`; document.getElementById('br-val').innerText = Math.round(currentBr);
        } else if (dragType === 'volume') {
          currentVol = Math.min(100, Math.max(0, startVal + percentageChange));
          document.getElementById('vol-slider-fill').style.height = `${currentVol}%`; document.getElementById('vol-val').innerText = Math.round(currentVol);
        }
      }
    }
  });"""

content = content.replace(js_find, js_replace)

# 3. Ensure seek indicator fades out on mouse up
mouseup_find = """        hideSliderTimeout = setTimeout(() => {
          document.getElementById('vol-slider-container').style.opacity = '0'; document.getElementById('vol-indicator').style.opacity = '0';
          document.getElementById('br-slider-container').style.opacity = '0'; document.getElementById('br-indicator').style.opacity = '0';
        }, 1500);"""

mouseup_replace = """        hideSliderTimeout = setTimeout(() => {
          document.getElementById('vol-slider-container').style.opacity = '0'; document.getElementById('vol-indicator').style.opacity = '0';
          document.getElementById('br-slider-container').style.opacity = '0'; document.getElementById('br-indicator').style.opacity = '0';
          document.getElementById('seek-indicator').style.opacity = '0';
        }, 1500);"""

content = content.replace(mouseup_find, mouseup_replace)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
