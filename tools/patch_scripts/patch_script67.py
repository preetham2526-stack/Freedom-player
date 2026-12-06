import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_title = '<div class="title">Gemini_User_tutorial_1080p</div>'
replace_title = '<div class="title">Gemini_User_tutorial_1080p_v2</div>'
content = content.replace(find_title, replace_title)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
