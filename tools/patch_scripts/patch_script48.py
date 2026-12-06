import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Fix SVG dragging CSS
css_new = """
  .bubble, .icon-btn { user-select: none; -webkit-user-drag: none; }
  .remove-badge { user-select: none; }
"""
content = content.replace('</style>', css_new + '\n</style>')

# 2. Fix X badge click crash & prevent exit on drag drop
find_capture = """  window.addEventListener('click', (e) => {
    if (window.isEditMode) {
      if (justEnteredEditMode) {
        justEnteredEditMode = false;
        e.stopPropagation();
        e.preventDefault();
        return;
      }
      if (e.target.classList.contains('remove-badge')) {
        // Let the click pass through to the badge
        return;
      } else {
        exitEditMode();
        e.stopPropagation();
        e.preventDefault();
      }
    } else {"""

replace_capture = """  let justDragged = false;
  window.addEventListener('click', (e) => {
    if (window.isEditMode) {
      if (justEnteredEditMode) {
        justEnteredEditMode = false;
        e.stopPropagation(); e.preventDefault(); return;
      }
      if (justDragged) {
        justDragged = false;
        e.stopPropagation(); e.preventDefault(); return;
      }
      
      let isBadge = false;
      if (e.target && e.target.className === 'remove-badge') isBadge = true;
      if (e.target && e.target.parentElement && e.target.parentElement.className === 'remove-badge') isBadge = true;
      
      if (isBadge) {
        return; // Pass to badge listener
      } else {
        exitEditMode();
        e.stopPropagation(); e.preventDefault();
      }
    } else {"""

content = content.replace(find_capture, replace_capture)


# 3. Mark justDragged in SortableJS onEnd
find_sortable = """            onEnd: function() {
              drawBadges();
            }"""
replace_sortable = """            onEnd: function() {
              drawBadges();
              justDragged = true;
              setTimeout(() => { justDragged = false; }, 200);
            }"""
content = content.replace(find_sortable, replace_sortable)

# 4. Make sure badges array removal works on SVGs
find_badge_listener = """      badge.addEventListener('click', (e) => {
        e.stopPropagation();
        el.classList.add('removed');
        badge.remove();
        window.showToast('Component Removed');
      });"""
      
replace_badge_listener = """      badge.addEventListener('click', (e) => {
        e.stopPropagation();
        el.classList.add('removed');
        // Force inline display none just in case classList fails on some SVGs
        el.style.display = 'none';
        badge.remove();
        window.showToast('Component Removed');
      });"""
content = content.replace(find_badge_listener, replace_badge_listener)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
