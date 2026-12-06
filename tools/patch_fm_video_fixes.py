import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# 1. Fix the click ghost-firing issue on videos
# Find the video click listener
bad_video_click = """    video.addEventListener('click', (e) => {
      if (selectionMode) {"""

good_video_click = """    video.addEventListener('click', (e) => {
      if (justLongPressed) {
        justLongPressed = false;
        e.preventDefault(); e.stopPropagation();
        return;
      }
      if (selectionMode) {"""
content = content.replace(bad_video_click, good_video_click)

# 2. Fix the title to show exactly 2 lines with ellipsis
bad_video_title_css = ".video-title { flex: 1; min-width: 0; /* Critical for ellipsis in flex child */ }"
good_video_title_css = """.video-title { 
    flex: 1; min-width: 0; 
    display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; 
    white-space: normal; overflow: hidden; line-height: 1.3; font-size: 13px; color: #eee; 
  }"""
content = content.replace(bad_video_title_css, good_video_title_css)

# Wait, earlier I had this:
# .video-title { font-size: 13px; color: #eee; line-height: 1.3; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
# I need to strip the old one out or override it cleanly.
content = re.sub(r'\.video-title\s*{[^}]*white-space:\s*nowrap;[^}]*}', '', content)

with open('filemanager.html', 'w') as f:
    f.write(content)
