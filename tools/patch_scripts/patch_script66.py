import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_logic = """    if (startX > window.innerWidth / 2) {"""
replace_logic = """    const rect = playerContainer.getBoundingClientRect();
    if (startX > rect.left + rect.width / 2) {"""

content = content.replace(find_logic, replace_logic)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
