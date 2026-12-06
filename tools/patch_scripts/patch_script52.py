import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Remove the inline min-height and margin from aboveProgressDropZone
find_inline = 'style="display: flex; gap: 16px; align-items: center; justify-content: center; min-height: 48px; width: 100%; margin-bottom: 8px;"'
replace_inline = 'style="display: flex; gap: 16px; align-items: center; justify-content: center; width: 100%;"'
content = content.replace(find_inline, replace_inline)

# 2. Add smart collapsing CSS
css_fix = """
  #aboveProgressDropZone { transition: all 0.2s ease; }
  #aboveProgressDropZone:not(:empty) { min-height: 48px; margin-bottom: 8px; }
  body.edit-mode #aboveProgressDropZone:empty { min-height: 48px; margin-bottom: 8px; }
"""
content = content.replace('</style>', css_fix + '\n</style>')

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
