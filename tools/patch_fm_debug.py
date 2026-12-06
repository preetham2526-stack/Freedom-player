import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# Add console logs to the 3-dot logic
debug_js = """
  document.querySelectorAll('.video-menu-btn').forEach((btn, i) => {
    btn.addEventListener('click', (e) => {
      console.log('3-dot menu clicked! Index:', i);
      console.log('Target:', e.target);
      console.log('Current Target:', e.currentTarget);
      e.stopPropagation(); // prevent opening player
      e.preventDefault();
      
      const videoItem = e.currentTarget.closest('.video-item');
      console.log('Found videoItem:', videoItem !== null);
      
      // If we are already in multi-select mode, do nothing special, just toggle this item
      if (typeof selectionMode !== 'undefined' && selectionMode) {
        console.log('In selection mode, toggling item');
        videoItem.classList.toggle('selected');
        return;
      }
      
      console.log('Clearing old selections');
      // Clear previous single selections
      document.querySelectorAll('.folder-item.selected, .video-item.selected').forEach(el => el.classList.remove('selected'));
      
      console.log('Adding selected class to this item');
      // Select this single item visually
      videoItem.classList.add('selected');
      
      console.log('Opening ribbon...');
      // Open ribbon WITHOUT enabling selectionMode (multi-select)
      const ribbon = document.getElementById('bottomRibbon');
      ribbon.classList.add('open');
      console.log('Ribbon classes:', ribbon.className);
      document.getElementById('fabPlay').style.transform = 'scale(0)';
      console.log('Finished 3-dot logic.');
    });
  });
"""

# Replace the existing video-menu-btn logic with the debug version
content = re.sub(r'document\.querySelectorAll\(\'\.video-menu-btn\'\)\.forEach\(btn => \{.*?(?=\n  // Extend selection logic)', debug_js, content, flags=re.DOTALL)

with open('filemanager.html', 'w') as f:
    f.write(content)
