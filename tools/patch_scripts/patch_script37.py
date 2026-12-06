import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_toast = '<div id="toast-indicator" class="center-indicator" style="background: rgba(0,0,0,0.7); padding: 8px 16px; border-radius: 4px; font-size: 16px; font-weight: normal; z-index: 300;">'
replace_toast = '<div id="toast-indicator" class="center-indicator" style="text-shadow: 0 2px 8px rgba(0,0,0,0.9); font-size: 20px; font-weight: bold; z-index: 300;">'

content = content.replace(find_toast, replace_toast)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
