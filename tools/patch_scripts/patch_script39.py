import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_query = "const removables = document.querySelectorAll('.bubble, .icon-btn, .chapter-text');"
replace_query = "const removables = document.querySelectorAll('.bubble, .icon-btn, .chapter-text, #hwBtn, .title, .progress-row');"
content = content.replace(find_query, replace_query)

find_closest = "const target = e.target.closest('.bubble, .icon-btn, .chapter-text');"
replace_closest = "const target = e.target.closest('.bubble, .icon-btn, .chapter-text, #hwBtn, .title, .progress-row');"
content = content.replace(find_closest, replace_closest)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
