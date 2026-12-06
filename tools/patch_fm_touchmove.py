import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# Remove touchmove cancellation from video items
content = content.replace("video.addEventListener('touchmove', cancelPress, {passive: true});", "")
content = content.replace("video.addEventListener('touchmove', cancelPress);", "")

# Remove touchmove cancellation from folder items
content = content.replace("folder.addEventListener('touchmove', cancelPress, {passive: true});", "")
content = content.replace("folder.addEventListener('touchmove', cancelPress);", "")

with open('filemanager.html', 'w') as f:
    f.write(content)
