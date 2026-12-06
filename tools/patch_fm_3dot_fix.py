import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# Make the touch target for the 3-dot menu significantly larger
# Replace:
# <svg class="video-menu-btn" viewBox="0 0 24 24"><path d="..."></svg>
# With:
# <div class="video-menu-btn-wrapper"><svg viewBox="0 0 24 24" width="20" height="20" style="fill:#aaa;"><path d="..."></svg></div>

bad_svg = r'<svg class="video-menu-btn" viewBox="0 0 24 24"><path d="M12 8c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm0 2c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2zm0 6c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2z"/></svg>'
good_wrapper = r'<div class="video-menu-btn"><svg viewBox="0 0 24 24" width="20" height="20" style="fill:#aaa;"><path d="M12 8c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm0 2c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2zm0 6c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2z"/></svg></div>'

content = content.replace(bad_svg, good_wrapper)

# Update the CSS to make the wrapper a large touch target
bad_css = ".video-menu-btn { width: 20px; height: 20px; fill: #aaa; cursor: pointer; flex-shrink: 0; padding: 2px; }"
good_css = ".video-menu-btn { width: 36px; height: 36px; display: flex; align-items: center; justify-content: center; cursor: pointer; flex-shrink: 0; margin-top: -8px; margin-right: -8px; border-radius: 50%; }"

content = content.replace(bad_css, good_css)

with open('filemanager.html', 'w') as f:
    f.write(content)
