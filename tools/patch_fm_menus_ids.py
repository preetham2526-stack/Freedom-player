import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# Add ID to Hamburger Menu SVG
content = re.sub(r'(<!-- Hamburger Menu -->\s*<svg )', r'\1id="btnHamburger" ', content)

# Add ID to Three Dot Menu SVG
# First let's find the Three dot menu SVG:
# It's usually a path with three circles, or just the next icon-btn after search.
# Let's just use the exact path:
path_3dot = r'd="M12 8c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm0 2c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2zm0 6c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2z"'
content = re.sub(r'(<svg )([^>]*>' + path_3dot + ')', r'\1id="btnThreeDot" \2', content)

with open('filemanager.html', 'w') as f:
    f.write(content)
