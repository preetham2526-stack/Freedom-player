import re

with open('filemanager.html', 'r') as f:
    content = f.read()

bad_select_all = """  // Fix Select All to include videos
  document.getElementById('btnSelectAll').addEventListener('click', () => {
    if (document.getElementById('viewVideos').style.display === 'block') {
      document.querySelectorAll('.video-item').forEach(v => v.classList.add('selected'));
    } else {
      document.querySelectorAll('.folder-item').forEach(f => f.classList.add('selected'));
    }
  });"""

good_select_all = """  // Fix Select All to include videos and force selection mode
  document.getElementById('btnSelectAll').addEventListener('click', () => {
    // If we were in single-file mode, clicking Select All escalates us to multi-select mode
    selectionMode = true; 
    
    if (document.getElementById('viewVideos').style.display === 'block') {
      document.querySelectorAll('.video-item').forEach(v => v.classList.add('selected'));
    } else {
      document.querySelectorAll('.folder-item').forEach(f => f.classList.add('selected'));
    }
  });"""

content = content.replace(bad_select_all, good_select_all)

with open('filemanager.html', 'w') as f:
    f.write(content)
