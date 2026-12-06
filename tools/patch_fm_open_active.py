import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# Fix the incorrect class name used in 3-dot menu
content = content.replace("ribbon.classList.add('open')", "ribbon.classList.add('active')")
content = content.replace("document.getElementById('bottomRibbon').classList.remove('open')", "document.getElementById('bottomRibbon').classList.remove('active')")

# Also, since I failed to update the background click earlier due to permission issue, I should apply that fix here.
# But wait, earlier I checked the file, and it had `e.target === contentDiv`. I need to fix that too.
bad_bg_click = """  document.querySelectorAll('.content').forEach(contentDiv => {
    contentDiv.addEventListener('click', (e) => {
      if (e.target === contentDiv) {
        toggleSelectionMode(false); // Close multi-select
        closeSingleActionMenu(); // Close single-file menu
      }
    });
  });"""

good_bg_click = """  document.querySelectorAll('.content').forEach(contentDiv => {
    contentDiv.addEventListener('click', (e) => {
      if (!e.target.closest('.folder-item') && !e.target.closest('.video-item')) {
        toggleSelectionMode(false); // Close multi-select
        closeSingleActionMenu(); // Close single-file menu
      }
    });
  });"""

content = content.replace(bad_bg_click, good_bg_click)

with open('filemanager.html', 'w') as f:
    f.write(content)
