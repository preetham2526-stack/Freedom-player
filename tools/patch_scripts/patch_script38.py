import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Add Edit Mode CSS
css_new = """
  /* Edit Mode */
  body.edit-mode .player-container::after {
    content: ''; position: absolute; top: 0; left: 0; right: 0; bottom: 0;
    background: rgba(0,0,0,0.5); z-index: 35; pointer-events: none;
  }
  .remove-badge {
    position: absolute; width: 20px; height: 20px;
    background: #e53935; color: white; border-radius: 50%; font-size: 12px; font-weight: bold;
    display: flex; justify-content: center; align-items: center; cursor: pointer;
    box-shadow: 0 2px 4px rgba(0,0,0,0.8); border: 2px solid #222;
    z-index: 500;
  }
  .removed { display: none !important; }
"""
content = content.replace('</style>', css_new + '\n</style>')

# 2. Inject Edit Mode JS logic
js_edit_logic = """
  // Edit Mode Logic (Long Press)
  window.isEditMode = false;
  let pressTimer;
  let badges = [];
  
  function enterEditMode() {
    if (window.isUiLocked) return;
    window.isEditMode = true;
    document.body.classList.add('edit-mode');
    clearTimeout(hideTimeout); // Pause auto-hide
    
    // Draw X badges over all removable UI components
    const removables = document.querySelectorAll('.bubble, .icon-btn, .chapter-text');
    removables.forEach(el => {
      if (el.classList.contains('removed') || el.id === 'btnBack') return; // Don't allow removing back button in mockup
      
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
  }

  // Detect Long Press
  window.addEventListener('mousedown', (e) => {
    if (window.isEditMode) return;
    const target = e.target.closest('.bubble, .icon-btn, .chapter-text');
    if (target) {
      pressTimer = setTimeout(() => {
        enterEditMode();
      }, 700); // 700ms hold
    }
  });
  
  window.addEventListener('mouseup', () => { clearTimeout(pressTimer); });
  window.addEventListener('mousemove', () => { clearTimeout(pressTimer); });
  
  // Intercept all clicks globally during Edit Mode
  window.addEventListener('click', (e) => {
    if (window.isEditMode) {
      if (!e.target.classList.contains('remove-badge')) {
        exitEditMode();
      }
      e.stopPropagation();
      e.preventDefault();
    }
  }, true); // The 'true' runs this in the capture phase before buttons get the click!
"""

content = content.replace('  resetTimeout();\n</script>', js_edit_logic + '\n  resetTimeout();\n</script>')

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
