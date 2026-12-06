import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# Add a safety net for updateSeekOverlay which could crash if progress bar is deleted
find_seek = "const timeText = document.getElementById('seek-time');"
replace_seek = "const timeText = document.getElementById('seek-time');\n    if(!timeText) return;"
content = content.replace(find_seek, replace_seek)

# Add a safety net for timeText inside mousemove
find_mouse_seek = "const timeText = document.getElementById('seek-time');\n        timeText.innerText"
replace_mouse_seek = "const timeText = document.getElementById('seek-time');\n        if(timeText) timeText.innerText"
content = content.replace(find_mouse_seek, replace_mouse_seek)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
