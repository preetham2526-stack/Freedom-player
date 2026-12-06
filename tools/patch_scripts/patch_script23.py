import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_mouseup = """  window.addEventListener('mouseup', function(e) {
    potentialDrag = false;
    if (isDragging) {
      isDragging = false; dragType = null;
      hideSliderTimeout = setTimeout(() => {
        document.getElementById('vol-slider-container').style.opacity = '0'; document.getElementById('vol-indicator').style.opacity = '0';
        document.getElementById('br-slider-container').style.opacity = '0'; document.getElementById('br-indicator').style.opacity = '0';
        if (document.getElementById('seek-indicator')) document.getElementById('seek-indicator').style.opacity = '0';
      }, 1500);
      resetTimeout();
    }
  });"""

replace_mouseup = """  window.addEventListener('mouseup', function(e) {
    potentialDrag = false;
    if (isDragging) {
      if (dragType === 'seek' && document.getElementById('seek-indicator')) {
        document.getElementById('seek-indicator').style.opacity = '0';
      }
      
      isDragging = false; dragType = null;
      
      hideSliderTimeout = setTimeout(() => {
        document.getElementById('vol-slider-container').style.opacity = '0'; document.getElementById('vol-indicator').style.opacity = '0';
        document.getElementById('br-slider-container').style.opacity = '0'; document.getElementById('br-indicator').style.opacity = '0';
      }, 1500);
      
      resetTimeout();
    }
  });"""

# Because regex is safer with exact whitespace differences:
content = re.sub(
    r"window\.addEventListener\('mouseup', function\(e\) \{.*?\}\);\n",
    replace_mouseup + '\n',
    content,
    flags=re.DOTALL
)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
