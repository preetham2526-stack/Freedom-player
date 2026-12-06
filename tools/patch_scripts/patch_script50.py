import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Update enterEditMode and exitEditMode
find_logic = """  function enterEditMode() {
    if (window.isUiLocked) return;
    window.isEditMode = true;
    justEnteredEditMode = true;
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

replace_logic = """  function drawBadges() {
    badges.forEach(b => b.remove());
    badges = [];
    const removables = document.querySelectorAll('.bubble, .icon-btn, .chapter-text, #hwBtn, .title, .progress-row');
    removables.forEach(el => {
      if (el.classList.contains('removed') || el.id === 'btnBack' || el.id === 'ctrlLock' || el.style.display === 'none') return; 
      
      const rect = el.getBoundingClientRect();
      const badge = document.createElement('div');
      badge.className = 'remove-badge';
      badge.innerText = 'X';
      badge.style.left = (rect.right - 10) + 'px';
      badge.style.top = (rect.top - 10) + 'px';
      
      badge.addEventListener('click', (e) => {
        e.stopPropagation();
        el.classList.add('removed');
        el.style.display = 'none';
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
    justEnteredEditMode = true;
    document.body.classList.add('edit-mode');
    clearTimeout(hideTimeout);
    
    if(document.getElementById('toast-indicator')) document.getElementById('toast-indicator').style.opacity = '0';
    if(document.getElementById('seek-indicator')) document.getElementById('seek-indicator').style.opacity = '0';
    
    drawBadges();
    
    if (window.globalSortables) {
      window.globalSortables.forEach(s => s.option('disabled', false));
    }
    
    window.showToast('Edit Mode: Drag to rearrange or tap X to remove');
  }
  
  function exitEditMode() {
    window.isEditMode = false;
    document.body.classList.remove('edit-mode');
    badges.forEach(b => b.remove());
    badges = [];
    if (window.globalSortables) {
      window.globalSortables.forEach(s => s.option('disabled', true));
    }
    resetTimeout();
    window.showToast('Layout Saved');
  }"""
content = content.replace(find_logic, replace_logic)

# 2. Inject globalSortables initialization at the top of the JS block
init_logic = """
  // Global Sortable Init
  window.globalSortables = [];
  window.addEventListener('DOMContentLoaded', () => {
    if (typeof Sortable !== 'undefined') {
      const containers = [
        document.querySelector('.bottom-controls'),
        document.getElementById('bubbleGroup'),
        document.querySelector('.top-right')
      ];
      containers.forEach(container => {
        if (container) {
          window.globalSortables.push(new Sortable(container, {
            animation: 150,
            group: 'shared',
            disabled: true,
            ghostClass: 'sortable-ghost',
            forceFallback: true,
            fallbackOnBody: true,
            fallbackTolerance: 3,
            onStart: function() {
              if (typeof badges !== 'undefined') badges.forEach(b => b.style.display = 'none');
            },
            onEnd: function() {
              if (typeof drawBadges === 'function') drawBadges();
              if (typeof justDragged !== 'undefined') {
                justDragged = true;
                setTimeout(() => { justDragged = false; }, 200);
              }
            }
          }));
        }
      });
    }
  });
"""
content = content.replace('  const playerContainer = document.getElementById(\'playerContainer\');', init_logic + '\n  const playerContainer = document.getElementById(\'playerContainer\');')

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
