import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_capture = """  window.addEventListener('click', (e) => {
    if (window.isEditMode) {
      if (justEnteredEditMode) {
        justEnteredEditMode = false;
        e.stopPropagation();
        e.preventDefault();
        return;
      }
      if (!e.target.classList.contains('remove-badge')) {
        exitEditMode();
      }
      e.stopPropagation();
      e.preventDefault();
    }
  }, true);"""

replace_capture = """  window.addEventListener('click', (e) => {
    if (window.isEditMode) {
      if (justEnteredEditMode) {
        justEnteredEditMode = false;
        e.stopPropagation();
        e.preventDefault();
        return;
      }
      if (!e.target.classList.contains('remove-badge')) {
        exitEditMode();
      }
      e.stopPropagation();
      e.preventDefault();
    } else {
       let menuWasClosed = false;
       if (typeof threeDotMenu !== 'undefined' && threeDotMenu && threeDotMenu.classList.contains('open') && !threeDotMenu.contains(e.target) && !e.target.closest('#threeDotsBtn')) {
         threeDotMenu.classList.remove('open');
         if(typeof closeSubmenu === 'function') closeSubmenu();
         menuWasClosed = true;
       }
       if (typeof hwMenu !== 'undefined' && hwMenu && hwMenu.classList.contains('open') && !hwMenu.contains(e.target) && !e.target.closest('#hwBtn')) {
         hwMenu.classList.remove('open');
         menuWasClosed = true;
       }
       if (typeof castMenu !== 'undefined' && castMenu && castMenu.classList.contains('open') && !castMenu.contains(e.target) && !e.target.closest('#castBtn')) {
         castMenu.classList.remove('open');
         menuWasClosed = true;
       }
       
       if (menuWasClosed && (e.target === playerContainer || e.target.classList.contains('center-indicator'))) {
         e.stopPropagation();
       }
    }
  }, true);"""

content = content.replace(find_capture, replace_capture)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
