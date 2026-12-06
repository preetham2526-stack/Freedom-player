import re

with open('filemanager.html', 'r') as f:
    content = f.read()

user_select_css = """
  .folder-item, .video-item {
    -webkit-user-select: none;
    user-select: none;
    -webkit-touch-callout: none;
  }
"""

content = content.replace('/* --- SELECTION & RIBBON --- */', user_select_css + '\n  /* --- SELECTION & RIBBON --- */')

with open('filemanager.html', 'w') as f:
    f.write(content)
