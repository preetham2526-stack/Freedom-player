import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Add CSS for Drop Zones
css_new = """
  .drop-zone {
    transition: all 0.2s ease;
  }
  body.edit-mode .drop-zone:empty {
    border: 2px dashed rgba(255, 255, 255, 0.3);
    background: rgba(255, 255, 255, 0.05);
    border-radius: 12px;
  }
"""
content = content.replace('</style>', css_new + '\n</style>')

# 2. Add Center Drop Zone
center_html = """      <div id="centerDropZone" class="drop-zone ui-element" style="position: absolute; top: 50%; left: 50%; transform: translate(-50%, -50%); display: flex; gap: 32px; align-items: center; justify-content: center; min-width: 140px; min-height: 80px; z-index: 50;"></div>"""
content = content.replace('      <div class="center-indicators ui-element">', center_html + '\n      <div class="center-indicators ui-element">')

# 3. Add Above Progress Drop Zone
above_html = """        <div id="aboveProgressDropZone" class="drop-zone" style="display: flex; gap: 16px; align-items: center; justify-content: center; min-height: 48px; width: 100%; margin-bottom: 8px;"></div>"""
content = content.replace('        <div class="progress-row">', above_html + '\n        <div class="progress-row">')

# 4. Add them to SortableJS containers array
find_containers = """      const containers = [
        document.querySelector('.bottom-controls'),
        document.getElementById('bubbleGroup'),
        document.querySelector('.top-right')
      ];"""

replace_containers = """      const containers = [
        document.querySelector('.bottom-controls'),
        document.getElementById('bubbleGroup'),
        document.querySelector('.top-right'),
        document.getElementById('centerDropZone'),
        document.getElementById('aboveProgressDropZone')
      ];"""
content = content.replace(find_containers, replace_containers)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
