import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Inject SortableJS CDN
content = content.replace('</head>', '  <script src="https://cdn.jsdelivr.net/npm/sortablejs@latest/Sortable.min.js"></script>\n</head>')

# 2. Add ghost CSS
content = content.replace('  .removed { display: none !important; }', '  .removed { display: none !important; }\n  .sortable-ghost { opacity: 0.4; }')

# 3. Refactor Edit Mode JS for Drag and Drop
find_edit_logic = """  function enterEditMode() {
    if (window.isUiLocked) return;
    window.isEditMode = true;
    document.body.classList.add('edit-mode');
    clearTimeout(hideTimeout); // Pause auto-hide
    
    // Hide OSDs so they don't block
    if(document.getElementById('toast-indicator')) document.getElementById('toast-indicator').style.opacity = '0';
    if(document.getElementById('seek-indicator')) document.getElementById('seek-indicator').style.opacity = '0';
    
    const removables = document.querySelectorAll('.bubble, .icon-btn, .chapter-text, #hwBtn, .title, .progress-row');
    removables.forEach(el => {
      if (el.classList.contains('removed') || el.id === 'btnBack' || el.id === 'ctrlLock') return; 
      
      const rect = el.getBoundingClientRect();
      const badge = document.createElement('div');
      badge.className = 'remove-badge';
      badge.innerText = 'X';
      badge.style.left = (rect.right - 10) + 'px';
      badge.style.top = (rect.top - 10) + 'px';
      
      badge.addEventListener('click', (e) => {
        e.stopPropagation(); // prevent exit edit mode
        el.classList.add('removed');
        badge.remove();
        window.showToast('Component Removed');
      });
      
      document.body.appendChild(badge);
      badges.push(badge);
    });
    
    window.showToast('Edit Mode: Tap X to remove elements');
  }
  
  function exitEditMode() {
    window.isEditMode = false;
    document.body.classList.remove('edit-mode');
    badges.forEach(b => b.remove());
    badges = [];
    resetTimeout();
    window.showToast('Layout Saved');
  }"""

replace_edit_logic = """  let sortables = [];

  function drawBadges() {
    badges.forEach(b => b.remove());
    badges = [];
    const removables = document.querySelectorAll('.bubble, .icon-btn, .chapter-text, #hwBtn, .title, .progress-row');
    removables.forEach(el => {
      if (el.classList.contains('removed') || el.id === 'btnBack' || el.id === 'ctrlLock') return; 
      
      const rect = el.getBoundingClientRect();
      const badge = document.createElement('div');
      badge.className = 'remove-badge';
      badge.innerText = 'X';
      badge.style.left = (rect.right - 10) + 'px';
      badge.style.top = (rect.top - 10) + 'px';
      
      badge.addEventListener('click', (e) => {
        e.stopPropagation();
        el.classList.add('removed');
        badge.remove();
        window.showToast('Component Removed');
      });
      
      document.body.appendChild(badge);
      badges.push(badge);
    });
  }

  function enterEditMode() {
    if (window.isUiLocked) return;
    window.isEditMode = true;
    document.body.classList.add('edit-mode');
    clearTimeout(hideTimeout);
    
    if(document.getElementById('toast-indicator')) document.getElementById('toast-indicator').style.opacity = '0';
    if(document.getElementById('seek-indicator')) document.getElementById('seek-indicator').style.opacity = '0';
    
    drawBadges();
    
    if (typeof Sortable !== 'undefined') {
      const containers = [
        document.querySelector('.bottom-controls'),
        document.getElementById('bubbleGroup'),
        document.querySelector('.top-right')
      ];
      containers.forEach(container => {
        if (container) {
          sortables.push(new Sortable(container, {
            animation: 150,
            group: 'shared',
            ghostClass: 'sortable-ghost',
            onStart: function() {
              badges.forEach(b => b.style.display = 'none');
            },
            onEnd: function() {
              drawBadges();
            }
          }));
        }
      });
    }
    
    window.showToast('Edit Mode: Drag to rearrange or tap X to remove');
  }
  
  function exitEditMode() {
    window.isEditMode = false;
    document.body.classList.remove('edit-mode');
    badges.forEach(b => b.remove());
    badges = [];
    sortables.forEach(s => s.destroy());
    sortables = [];
    resetTimeout();
    window.showToast('Layout Saved');
  }"""

content = content.replace(find_edit_logic, replace_edit_logic)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
