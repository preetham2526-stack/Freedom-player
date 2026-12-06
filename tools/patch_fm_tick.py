import re

with open('filemanager.html', 'r') as f:
    content = f.read()

css_tick = """
  /* Selection Tick Marks */
  .folder-item.selected::after,
  .video-item.selected .video-thumb::after {
    content: "";
    position: absolute;
    top: 8px;
    left: 8px;
    width: 22px;
    height: 22px;
    background-color: #88A9C3;
    border-radius: 50%;
    background-image: url("data:image/svg+xml;utf8,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='white'%3E%3Cpath d='M9 16.2L4.8 12l-1.4 1.4L9 19 21 7l-1.4-1.4L9 16.2z'/%3E%3C/svg%3E");
    background-size: 14px;
    background-position: center;
    background-repeat: no-repeat;
    z-index: 10;
    box-shadow: 0 2px 4px rgba(0,0,0,0.5);
  }
"""

content = content.replace('/* --- SELECTION & RIBBON --- */', css_tick + '\n  /* --- SELECTION & RIBBON --- */')

with open('filemanager.html', 'w') as f:
    f.write(content)
