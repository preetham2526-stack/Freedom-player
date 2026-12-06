import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_str = '<div id="seek-indicator" class="center-indicator" style="flex-direction: column; gap: 4px; background: rgba(0,0,0,0.6); padding: 12px 24px; border-radius: 8px;">'
replace_str = '<div id="seek-indicator" class="center-indicator" style="flex-direction: column; gap: 4px; text-shadow: 0 2px 8px rgba(0,0,0,0.9); font-weight: bold;">'

content = content.replace(find_str, replace_str)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
