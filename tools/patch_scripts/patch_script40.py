import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_logic = """  window.addEventListener('mousedown', (e) => {
    if (window.isEditMode) return;
    const target = e.target.closest('.bubble, .icon-btn, .chapter-text, #hwBtn, .title, .progress-row');
    if (target) {
      pressTimer = setTimeout(() => {
        enterEditMode();
      }, 700); // 700ms hold
    }
  });
  
  window.addEventListener('mouseup', () => { clearTimeout(pressTimer); });
  window.addEventListener('mousemove', () => { clearTimeout(pressTimer); });"""

replace_logic = """  let editStartX = 0, editStartY = 0;
  window.addEventListener('mousedown', (e) => {
    if (window.isEditMode) return;
    const target = e.target.closest('.bubble, .icon-btn, .chapter-text, #hwBtn, .title, .progress-row');
    if (target) {
      editStartX = e.clientX; editStartY = e.clientY;
      pressTimer = setTimeout(() => {
        enterEditMode();
      }, 600); // slightly faster, 600ms hold
    }
  });
  
  window.addEventListener('mouseup', () => { clearTimeout(pressTimer); });
  window.addEventListener('mousemove', (e) => { 
    if (pressTimer && (Math.abs(e.clientX - editStartX) > 5 || Math.abs(e.clientY - editStartY) > 5)) {
      clearTimeout(pressTimer); 
    }
  });"""

content = content.replace(find_logic, replace_logic)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
