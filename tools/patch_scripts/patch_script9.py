import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_block = """    <div class="floating-bubbles ui-element" style="display: flex; align-items: center;">
      <div id="bubbleGroup" style="display: flex; gap: 12px; align-items: center; transition: all 0.3s ease-in-out; overflow: hidden; max-width: 500px; opacity: 1;">
        <div class="bubble"><svg width="18" height="18" viewBox="0 0 24 24"><path d="M16 1H4c-1.1 0-2 .9-2 2v14h2V3h12V1zm3 4H8c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h11c1.1 0 2-.9 2-2V7c0-1.1-.9-2-2-2zm0 16H8V7h11v14z"/></svg></div>"""

replace_block = """    <div class="floating-bubbles ui-element" style="display: flex; align-items: center; gap: 12px;">
      <div class="bubble"><svg width="18" height="18" viewBox="0 0 24 24"><path d="M16 1H4c-1.1 0-2 .9-2 2v14h2V3h12V1zm3 4H8c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h11c1.1 0 2-.9 2-2V7c0-1.1-.9-2-2-2zm0 16H8V7h11v14z"/></svg></div>
      <div id="bubbleGroup" style="display: flex; gap: 12px; align-items: center; transition: all 0.3s ease-in-out; overflow: hidden; max-width: 500px; opacity: 1;">"""

content = content.replace(find_block, replace_block)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
