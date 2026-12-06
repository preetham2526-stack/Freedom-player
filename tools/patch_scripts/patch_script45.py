import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

content = content.replace('<script src="https://cdn.jsdelivr.net/npm/sortablejs@latest/Sortable.min.js"></script>', '<script src="Sortable.min.js"></script>')

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
