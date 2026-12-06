import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_css = '  .progress-bar-container { flex-grow: 1; height: 3px; display: flex; gap: 4px; align-items: center; }'
replace_css = '  .progress-bar-container { flex-grow: 1; height: 3px; display: flex; gap: 4px; align-items: center; position: relative; }'

content = content.replace(find_css, replace_css)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
