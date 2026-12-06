import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_js = """      if (thumb && seg4 && seg3) {
        seg4.appendChild(thumb);
        seg3.classList.add('filled');
        seg4.classList.add('filled');
      }"""

replace_js = """      if (thumb && seg4 && seg3) {
        seg4.appendChild(thumb);
        seg3.classList.add('filled');
        
        // Fill seg4 exactly up to the 60% mark where the pin is
        seg4.style.background = 'linear-gradient(to right, white 60%, rgba(255,255,255,0.3) 60%)';
        
        // Move the thumb exactly to the pin (left: 60%)
        thumb.style.right = 'auto';
        thumb.style.left = 'calc(60% - 5px)'; // offset by half thumb width
      }"""

content = content.replace(find_js, replace_js)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
