import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# Remove the red DEBUG box from the UI
find_debug_html = """  <div id="debug-box" style="position: absolute; top: 10px; left: 10px; background: rgba(255,0,0,0.8); color: white; padding: 4px 8px; font-size: 12px; z-index: 9999; pointer-events: none;">DEBUG</div>"""

content = content.replace(find_debug_html, '')

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
