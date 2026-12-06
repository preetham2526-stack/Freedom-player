import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Thin out the progress bar
css_find = """  .progress-bar-container { flex-grow: 1; height: 6px; display: flex; gap: 4px; align-items: center; }
  .segment { height: 100%; background: rgba(255,255,255,0.3); border-radius: 3px; position: relative; }
  .segment.filled { background: white; }
  .thumb { position: absolute; right: -6px; top: -4px; width: 14px; height: 14px; background: white; border-radius: 50%; border: 2px solid #444; }"""

css_replace = """  .progress-bar-container { flex-grow: 1; height: 3px; display: flex; gap: 4px; align-items: center; }
  .segment { height: 100%; background: rgba(255,255,255,0.3); border-radius: 2px; position: relative; }
  .segment.filled { background: white; }
  .thumb { position: absolute; right: -5px; top: -4.5px; width: 12px; height: 12px; background: white; border-radius: 50%; border: 2px solid #444; }
  .bookmark-pin { position: absolute; left: 60%; top: -3px; width: 3px; height: 9px; background: #FFEB3B; border-radius: 1px; z-index: 10; box-shadow: 0 1px 2px rgba(0,0,0,0.8); }"""

content = content.replace(css_find, css_replace)

# 2. Add bookmark pin to HTML
html_find = '<div class="segment" style="flex: 4;"></div>'
html_replace = '<div class="segment" style="flex: 4;"><div class="bookmark-pin"></div></div>'
content = content.replace(html_find, html_replace)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
