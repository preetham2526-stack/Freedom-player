import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_touchmove = "  window.addEventListener('touchmove', (e) => { clearTimeout(speedTimer); }, {passive: true});"

replace_touchmove = """  window.addEventListener('touchmove', (e) => { 
    if (typeof startX !== 'undefined' && typeof startY !== 'undefined') {
      const clientX = e.touches[0].clientX;
      const clientY = e.touches[0].clientY;
      if (Math.abs(clientX - startX) > 10 || Math.abs(clientY - startY) > 10) {
        clearTimeout(speedTimer);
      }
    }
  }, {passive: true});"""

content = content.replace(find_touchmove, replace_touchmove)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
