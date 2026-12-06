import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# Remove showUI() entirely from the mousemove listener
find_show = "if (!potentialDrag) { if (!isDragging && !window.isTouch) showUI(); return; }"
replace_show = "if (!potentialDrag) { return; }"
content = content.replace(find_show, replace_show)

# Also catch the original string just in case
find_show_orig = "if (!potentialDrag) { if (!isDragging) showUI(); return; }"
replace_show_orig = "if (!potentialDrag) { return; }"
content = content.replace(find_show_orig, replace_show_orig)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
