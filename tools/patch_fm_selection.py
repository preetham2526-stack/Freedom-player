import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# 1. Fix clicking empty background in ANY .content view
old_bg_click = """  // Close selection mode if clicking empty space in content
  document.querySelector('.content').addEventListener('click', (e) => {
    if (selectionMode && e.target === document.querySelector('.content')) {
      toggleSelectionMode(false);
    }
  });"""

new_bg_click = """  // Close menus/selection if clicking empty space in ANY content view
  document.querySelectorAll('.content').forEach(contentDiv => {
    contentDiv.addEventListener('click', (e) => {
      if (e.target === contentDiv) {
        toggleSelectionMode(false); // Close multi-select
        closeSingleActionMenu(); // Close single-file menu
      }
    });
  });
  
  function closeSingleActionMenu() {
    // Unselect anything that was single-selected
    if (!selectionMode) {
      document.querySelectorAll('.folder-item.selected, .video-item.selected').forEach(el => el.classList.remove('selected'));
      document.getElementById('bottomRibbon').classList.remove('open');
      document.getElementById('fabPlay').style.transform = 'scale(1)';
    }
  }
"""
content = content.replace(old_bg_click, new_bg_click)

# 2. Fix 3-dot menu to only open Single-File menu, NOT multi-select mode
old_3dot_click = """  // Video 3-dot menu logic
  document.querySelectorAll('.video-menu-btn').forEach(btn => {
    btn.addEventListener('click', (e) => {
      e.stopPropagation(); // prevent opening player
      e.preventDefault();
      const videoItem = e.currentTarget.closest('.video-item');
      toggleSelectionMode(true);
      videoItem.classList.add('selected');
    });
  });"""

new_3dot_click = """  // Video 3-dot menu logic (Single-File Action)
  document.querySelectorAll('.video-menu-btn').forEach(btn => {
    btn.addEventListener('click', (e) => {
      e.stopPropagation(); // prevent opening player
      e.preventDefault();
      
      const videoItem = e.currentTarget.closest('.video-item');
      
      // If we are already in multi-select mode, do nothing special, just toggle this item
      if (selectionMode) {
        videoItem.classList.toggle('selected');
        return;
      }
      
      // Clear previous single selections
      document.querySelectorAll('.folder-item.selected, .video-item.selected').forEach(el => el.classList.remove('selected'));
      
      // Select this single item visually
      videoItem.classList.add('selected');
      
      // Open ribbon WITHOUT enabling selectionMode (multi-select)
      document.getElementById('bottomRibbon').classList.add('open');
      document.getElementById('fabPlay').style.transform = 'scale(0)';
    });
  });"""
content = content.replace(old_3dot_click, new_3dot_click)

# 3. Ensure that playing a video also closes the single action menu
old_video_click = """      if (selectionMode) {
        e.preventDefault(); e.stopPropagation();
        video.classList.toggle('selected');
        // If nothing selected (folders or videos), close ribbon
        if (!document.querySelector('.folder-item.selected') && !document.querySelector('.video-item.selected')) {
          toggleSelectionMode(false);
        }
      } else {
        window.location.href = 'mockup.html';
      }"""

new_video_click = """      if (selectionMode) {
        e.preventDefault(); e.stopPropagation();
        video.classList.toggle('selected');
        // If nothing selected (folders or videos), close ribbon
        if (!document.querySelector('.folder-item.selected') && !document.querySelector('.video-item.selected')) {
          toggleSelectionMode(false);
        }
      } else {
        // If single action menu is open, we can close it, but since we navigate away it doesn't really matter
        window.location.href = 'mockup.html';
      }"""
content = content.replace(old_video_click, new_video_click)

with open('filemanager.html', 'w') as f:
    f.write(content)
