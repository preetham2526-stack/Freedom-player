import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

css_patch = """
  /* Center Indicators */
  .center-indicators {
    position: absolute; top: 0; left: 0; width: 100%; height: 100%; pointer-events: none;
  }
  .center-indicator { 
    position: absolute; top: 50%; left: 50%; transform: translate(-50%, -50%);
    opacity: 0; transition: opacity 0.2s; display: flex; align-items: center; gap: 12px; 
    font-size: 32px; font-weight: bold; text-shadow: 0 2px 8px rgba(0,0,0,0.9);
  }
"""

content = re.sub(r'/\* Center Indicators \*/.*?/\* Glossy Black Bottom Section \*/', css_patch + "\n  /* Glossy Black Bottom Section */", content, flags=re.DOTALL)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
