import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Inject Edit Mode correctly
css_new = """
  /* Edit Mode */
  body.edit-mode .player-container::after {
    content: ''; position: absolute; top: 0; left: 0; right: 0; bottom: 0;
    background: rgba(0,0,0,0.5); z-index: 35; pointer-events: none;
  }
  .remove-badge {
    position: absolute; width: 22px; height: 22px;
    background: #e53935; color: white; border-radius: 50%; font-size: 12px; font-weight: bold;
    display: flex; justify-content: center; align-items: center; cursor: pointer;
    box-shadow: 0 2px 4px rgba(0,0,0,0.8); border: 2px solid #222;
    z-index: 500;
  }
  .removed { display: none !important; }
"""
content = re.sub(r'</style>', css_new + '\n</style>', content)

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
  }

  let editStartX = 0, editStartY = 0;
  window.addEventListener('mousedown', (e) => {
    if (window.isEditMode) return;
    const target = e.target.closest('.bubble, .icon-btn, .chapter-text, #hwBtn, .title, .progress-row');
    if (target) {
      editStartX = e.clientX; editStartY = e.clientY;
      pressTimer = setTimeout(() => {
        enterEditMode();
      }, 500); // 500ms hold
    }
  });
  
  window.addEventListener('mouseup', () => { clearTimeout(pressTimer); });
  window.addEventListener('mousemove', (e) => { 
    if (pressTimer && (Math.abs(e.clientX - editStartX) > 5 || Math.abs(e.clientY - editStartY) > 5)) {
      clearTimeout(pressTimer); 
    }
  });
  
  window.addEventListener('click', (e) => {
    if (window.isEditMode) {
      if (!e.target.classList.contains('remove-badge')) {
        exitEditMode();
      }
      e.stopPropagation();
      e.preventDefault();
    }
  }, true);
"""

# Insert JS before </script>
content = re.sub(r'</script>', js_edit_logic + '\n</script>', content)

# 2. Fix overlapping OSDs
find_jump_seek = "const jumpSeek = (amount) => {"
replace_jump_seek = "const jumpSeek = (amount, showOSD = true) => {\n    if (document.getElementById('toast-indicator')) document.getElementById('toast-indicator').style.opacity = '0';"
content = content.replace(find_jump_seek, replace_jump_seek)

find_seek_ind = "if (seekInd) {"
replace_seek_ind = "if (seekInd && showOSD) {"
content = content.replace(find_seek_ind, replace_seek_ind)

find_jump_diff = "jumpSeek(diff);"
replace_jump_diff = "jumpSeek(diff, false);"
content = content.replace(find_jump_diff, replace_jump_diff)

# Add logic to hide seek-indicator when toast shows up
find_show_toast = "window.showToast = function(msg) {"
replace_show_toast = "window.showToast = function(msg) {\n    if(document.getElementById('seek-indicator')) document.getElementById('seek-indicator').style.opacity = '0';"
content = content.replace(find_show_toast, replace_show_toast)


with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
