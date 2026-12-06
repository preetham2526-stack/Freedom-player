import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_seek = """        document.getElementById('seek-time-delta').innerText = '[' + timeStr + ']';
        document.getElementById('seek-icon-left').style.display = secondsDelta < 0 ? 'inline' : 'none';
        document.getElementById('seek-icon-right').style.display = secondsDelta >= 0 ? 'inline' : 'none';"""

replace_seek = """        document.getElementById('seek-time-delta').innerText = '[' + timeStr + ']';
        document.getElementById('seek-icon-left').style.display = secondsDelta < 0 ? 'inline' : 'none';
        document.getElementById('seek-icon-right').style.display = secondsDelta >= 0 ? 'inline' : 'none';
        
        // Scrub the progress bar thumb
        let pbRect = document.querySelector('.progress-bar-container').getBoundingClientRect();
        let addedPercentage = (deltaX / pbRect.width) * 100;
        if (typeof window.seekStartPercentage === 'undefined') window.seekStartPercentage = 38; // Mockup initial position
        let currentPct = Math.max(0, Math.min(100, window.seekStartPercentage + addedPercentage));
        window.tempSeekPercentage = currentPct;
        
        const thumb = document.getElementById('progressThumb');
        if (thumb) {
           const pbContainer = document.querySelector('.progress-bar-container');
           if (thumb.parentElement !== pbContainer) {
              pbContainer.appendChild(thumb);
              thumb.style.top = '-4.5px';
           }
           thumb.style.right = 'auto';
           thumb.style.left = `calc(${currentPct}% - 6px)`;
        }"""

content = content.replace(find_seek, replace_seek)

# Update the mouseup to save the new percentage
find_mouseup = """      if (dragType === 'seek' && document.getElementById('seek-indicator')) {
        document.getElementById('seek-indicator').style.opacity = '0';
      }"""

replace_mouseup = """      if (dragType === 'seek' && document.getElementById('seek-indicator')) {
        document.getElementById('seek-indicator').style.opacity = '0';
        if (typeof window.tempSeekPercentage !== 'undefined') {
          window.seekStartPercentage = window.tempSeekPercentage;
        }
      }"""

content = content.replace(find_mouseup, replace_mouseup)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
