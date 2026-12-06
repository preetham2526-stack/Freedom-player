import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# 1. Update CSS for video items to support selection and title layout
css_to_inject = """
  .video-item.selected .video-thumb { border-color: #88A9C3; }
  .video-item.selected .video-title { color: #88A9C3; }
  .video-title-row { display: flex; justify-content: space-between; align-items: flex-start; gap: 8px; margin-top: 4px; }
  .video-menu-btn { width: 20px; height: 20px; fill: #aaa; cursor: pointer; flex-shrink: 0; padding: 2px; }
  .video-menu-btn:hover { fill: #fff; }
"""
content = content.replace('.video-title { font-size: 13px; color: #eee; line-height: 1.3; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }', 
                          '.video-title { font-size: 13px; color: #eee; line-height: 1.3; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }\n' + css_to_inject)

# 2. Add 3-dot menu to video titles
find_title_tag = r'<div class="video-title">(.*?)</div>'
replace_title_tag = r"""<div class="video-title-row">
          <div class="video-title">\1</div>
          <svg class="video-menu-btn" viewBox="0 0 24 24"><path d="M12 8c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm0 2c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2zm0 6c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2z"/></svg>
        </div>"""
content = re.sub(find_title_tag, replace_title_tag, content)

# 3. Add JS logic for the 3-dot menu
js_logic = """
  // Video 3-dot menu logic
  document.querySelectorAll('.video-menu-btn').forEach(btn => {
    btn.addEventListener('click', (e) => {
      e.stopPropagation(); // prevent opening player
      e.preventDefault();
      const videoItem = e.currentTarget.closest('.video-item');
      toggleSelectionMode(true);
      videoItem.classList.add('selected');
    });
  });
  
  // Extend selection logic to video items so we can select/deselect them
  document.querySelectorAll('.video-item').forEach(video => {
    // Override the inline onclick="window.location.href='mockup.html'"
    video.removeAttribute('onclick');
    
    video.addEventListener('click', (e) => {
      if (selectionMode) {
        e.preventDefault(); e.stopPropagation();
        video.classList.toggle('selected');
        // If nothing selected (folders or videos), close ribbon
        if (!document.querySelector('.folder-item.selected') && !document.querySelector('.video-item.selected')) {
          toggleSelectionMode(false);
        }
      } else {
        window.location.href = 'mockup.html';
      }
    });
  });
  
  // Fix Select All to include videos
  document.getElementById('btnSelectAll').addEventListener('click', () => {
    if (document.getElementById('viewVideos').style.display === 'block') {
      document.querySelectorAll('.video-item').forEach(v => v.classList.add('selected'));
    } else {
      document.querySelectorAll('.folder-item').forEach(f => f.classList.add('selected'));
    }
  });
"""

# Replace the old btnSelectAll logic to safely inject our new code
old_select_all = """  document.getElementById('btnSelectAll').addEventListener('click', () => {
    folders.forEach(f => f.classList.add('selected'));
  });"""
content = content.replace(old_select_all, js_logic)


# Also need to make sure toggleSelectionMode(false) unselects videos too
old_toggle = """      folders.forEach(f => f.classList.remove('selected'));
    }
  }"""
new_toggle = """      folders.forEach(f => f.classList.remove('selected'));
      document.querySelectorAll('.video-item').forEach(v => v.classList.remove('selected'));
    }
  }"""
content = content.replace(old_toggle, new_toggle)


with open('filemanager.html', 'w') as f:
    f.write(content)
