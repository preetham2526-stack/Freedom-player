import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

js_find = """        // Left 25% -> Brightness Slider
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
        }"""

js_replace = """        // Left 25% -> Brightness Slider
        if (x < rect.width * 0.25) {
          isDragging = true;
          dragType = 'brightness';
          startY = e.clientY;
          startVal = currentBr;
          clearTimeout(hideSliderTimeout);
          showUI();
          
          volSliderContainer.style.opacity = '0';
          volIndicator.style.opacity = '0';
          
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
          
          brSliderContainer.style.opacity = '0';
          brIndicator.style.opacity = '0';
          
          volSliderContainer.style.opacity = '1';
          volIndicator.style.opacity = '1';
        }"""

content = content.replace(js_find, js_replace)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
