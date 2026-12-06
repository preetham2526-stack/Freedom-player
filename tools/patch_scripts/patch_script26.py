import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Add the scrub-bar-bottom HTML just inside phoneScreen
scrub_bar_html = """  <div id="scrub-bar-bottom" style="position: absolute; bottom: 0; left: 0; width: 100%; height: 3px; background: rgba(255,255,255,0.2); opacity: 0; transition: opacity 0.2s; z-index: 200; pointer-events: none;">
    <div id="scrub-bar-fill" style="height: 100%; background: white; width: 38%; position: relative;">
      <div style="position: absolute; right: -4px; top: -3px; width: 9px; height: 9px; background: white; border-radius: 50%;"></div>
    </div>
  </div>"""

content = content.replace('<div class="nav-bar ui-element">', scrub_bar_html + '\n  <div class="nav-bar ui-element">')

# 2. Modify horizontal swipe logic to NOT showUI, but instead hideUI and show scrub-bar
js_seek_find = """        isDragging = true; dragType = 'seek';
        clearTimeout(hideSliderTimeout); showUI();
        document.getElementById('vol-indicator').style.opacity = '0';
        document.getElementById('br-indicator').style.opacity = '0';
        document.getElementById('seek-indicator').style.opacity = '1';"""

js_seek_replace = """        isDragging = true; dragType = 'seek';
        clearTimeout(hideSliderTimeout); 
        phoneScreen.classList.add('ui-hidden'); // Force hide main UI during scrub
        document.getElementById('vol-indicator').style.opacity = '0';
        document.getElementById('br-indicator').style.opacity = '0';
        document.getElementById('seek-indicator').style.opacity = '1';
        document.getElementById('scrub-bar-bottom').style.opacity = '1';"""

content = content.replace(js_seek_find, js_seek_replace)

# 3. Update the scrub bar fill width
js_scrub_find = """        const thumb = document.getElementById('progressThumb');
        if (thumb) {
           const pbContainer = document.querySelector('.progress-bar-container');
           if (thumb.parentElement !== pbContainer) {
              pbContainer.appendChild(thumb);
              thumb.style.top = '-4.5px';
           }
           thumb.style.right = 'auto';
           thumb.style.left = `calc(${currentPct}% - 6px)`;
        }"""

js_scrub_replace = """        const thumb = document.getElementById('progressThumb');
        if (thumb) {
           const pbContainer = document.querySelector('.progress-bar-container');
           if (thumb.parentElement !== pbContainer) {
              pbContainer.appendChild(thumb);
              thumb.style.top = '-4.5px';
           }
           thumb.style.right = 'auto';
           thumb.style.left = `calc(${currentPct}% - 6px)`;
        }
        
        // Update the bottom edge scrub bar
        document.getElementById('scrub-bar-fill').style.width = currentPct + '%';"""

content = content.replace(js_scrub_find, js_scrub_replace)

# 4. Hide the scrub bar on mouseup
js_mouseup_find = """      if (dragType === 'seek' && document.getElementById('seek-indicator')) {
        document.getElementById('seek-indicator').style.opacity = '0';
        if (typeof window.tempSeekPercentage !== 'undefined') {"""

js_mouseup_replace = """      if (dragType === 'seek' && document.getElementById('seek-indicator')) {
        document.getElementById('seek-indicator').style.opacity = '0';
        document.getElementById('scrub-bar-bottom').style.opacity = '0';
        showUI(); // Pop the main UI back up after committing the seek
        resetTimeout();
        if (typeof window.tempSeekPercentage !== 'undefined') {"""

content = content.replace(js_mouseup_find, js_mouseup_replace)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
