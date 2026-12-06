import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_logic = """  window.addEventListener('click', (e) => {
    if (window.isEditMode) {
      if (!e.target.classList.contains('remove-badge')) {
        exitEditMode();
      }
      e.stopPropagation();
      e.preventDefault();
    }
  }, true);"""

replace_logic = """  let justEnteredEditMode = false;
  window.addEventListener('click', (e) => {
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

content = content.replace(find_logic, replace_logic)

find_enter = """function enterEditMode() {
    if (window.isUiLocked) return;
    window.isEditMode = true;"""
replace_enter = """function enterEditMode() {
    if (window.isUiLocked) return;
    window.isEditMode = true;
    justEnteredEditMode = true;"""
content = content.replace(find_enter, replace_enter)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
