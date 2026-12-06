import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# Strip inline onclick from video items
content = content.replace('''onclick="window.location.href='mockup.html'"''', "")

with open('filemanager.html', 'w') as f:
    f.write(content)
