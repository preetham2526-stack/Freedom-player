import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# Replace pushState with simple hash assignment
content = content.replace("window.history.pushState(null, '', '#' + encodeURIComponent(folderName));", "window.location.hash = encodeURIComponent(folderName);")
content = content.replace("window.history.pushState(null, '', window.location.pathname);", "window.location.hash = '';")

# Fix the video click to pass the current hash to mockup.html
video_click_js = """      } else {
        // If single action menu is open, we can close it, but since we navigate away it doesn't really matter
        const currentFolder = window.location.hash.substring(1) || '';
        window.location.href = 'mockup.html?folder=' + currentFolder;
      }"""
content = re.sub(r'\} else \{\s*// If single action menu is open.*?\n\s*window\.location\.href = \'mockup\.html\';\s*\}', video_click_js, content, flags=re.DOTALL)

with open('filemanager.html', 'w') as f:
    f.write(content)
