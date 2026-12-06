import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# 1. Remove the old .video-menu-btn listener
content = re.sub(r'document\.querySelectorAll\(\'\.video-menu-btn\'\)\.forEach\(\(btn, i\) => \{.*?(?=\n  // Extend selection logic)', '', content, flags=re.DOTALL)
content = re.sub(r'document\.querySelectorAll\(\'\.video-menu-btn\'\)\.forEach\(btn => \{.*?(?=\n  // Extend selection logic)', '', content, flags=re.DOTALL)

# 2. Add an event delegation listener to the document
delegation_js = """
  // Bulletproof Event Delegation for Video 3-Dot Menus
  document.addEventListener('click', (e) => {
    const btn = e.target.closest('.video-menu-btn');
    if (btn) {
      e.stopPropagation();
      e.preventDefault();
      
      const videoItem = btn.closest('.video-item');
      if (!videoItem) return;
      
      if (typeof selectionMode !== 'undefined' && selectionMode) {
        videoItem.classList.toggle('selected');
        return;
      }
      
      document.querySelectorAll('.folder-item.selected, .video-item.selected').forEach(el => el.classList.remove('selected'));
      videoItem.classList.add('selected');
      
      const ribbon = document.getElementById('bottomRibbon');
      if (ribbon) ribbon.classList.add('open');
      
      const fab = document.getElementById('fabPlay');
      if (fab) fab.style.transform = 'scale(0)';
    }
  }, true); // Use capture phase to guarantee it fires before anything else!
"""

content = content.replace('// Extend selection logic to video items so we can select/deselect them', delegation_js + '\n  // Extend selection logic to video items so we can select/deselect them')

with open('filemanager.html', 'w') as f:
    f.write(content)
