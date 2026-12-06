import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_vertical = """        scrubType = 'vertical';
        isRightSide = startX > window.innerWidth / 2;"""

replace_vertical = """        scrubType = 'vertical';
        isRightSide = startX > window.innerWidth / 2;
        hideUI(); // Hide the main UI during volume/brightness scrub
        clearTimeout(hideTimeout);"""

content = content.replace(find_vertical, replace_vertical)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
