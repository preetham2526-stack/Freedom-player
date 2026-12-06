import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# Fix the playerContainer click logic so it only hides if clicking the background
click_logic_find = """  playerContainer.addEventListener('click', function(e) {
    if (hasMovedThreshold) return; 
    
    // Check if we clicked the menu or its children
    if (threeDotMenu.contains(e.target)) return;
    
    if (e.target === playerContainer || e.target.closest('.chapters-sidebar') == null) {
      if (phoneScreen.classList.contains('ui-hidden')) { 
        showUI(); 
      } else {
        if (!threeDotMenu.classList.contains('open')) {
          hideUI(); 
          clearTimeout(hideTimeout); 
        } else {
          threeDotMenu.classList.remove('open');
          closeSubmenu();
        }
      }
    }
  });"""

click_logic_replace = """  playerContainer.addEventListener('click', function(e) {
    if (hasMovedThreshold) return; 
    if (threeDotMenu.contains(e.target)) return;
    
    // If they clicked on a UI element (like bottom controls), don't hide the UI.
    if (e.target !== playerContainer && e.target.closest('.ui-element')) {
      return;
    }
    
    // They clicked the empty video background
    if (e.target === playerContainer) {
      if (phoneScreen.classList.contains('ui-hidden')) { 
        showUI(); 
      } else {
        if (!threeDotMenu.classList.contains('open')) {
          hideUI(); 
          clearTimeout(hideTimeout); 
        } else {
          threeDotMenu.classList.remove('open');
          closeSubmenu();
        }
      }
    }
  });"""

content = content.replace(click_logic_find, click_logic_replace)

# Inject bookmark JS
js_inject = """
  // Bookmark logic
  const bookmarkPin = document.getElementById('bookmarkPin');
  if (bookmarkPin) {
    bookmarkPin.addEventListener('click', function(e) {
      e.stopPropagation(); // Prevent anything else from handling this click
      
      const thumb = document.getElementById('progressThumb');
      const seg4 = document.getElementById('seg4');
      const seg3 = document.getElementById('seg3');
      
      if (thumb && seg4 && seg3) {
        seg4.appendChild(thumb);
        seg3.classList.add('filled');
        seg4.classList.add('filled');
      }
      
      const timeSpans = document.querySelectorAll('.progress-row span');
      if (timeSpans.length >= 1) {
        timeSpans[0].innerText = '06:15';
      }
    });
  }
"""

content = content.replace('  resetTimeout();\n</script>', js_inject + '\n  resetTimeout();\n</script>')

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
