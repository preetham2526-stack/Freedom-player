import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_enter = """    drawBadges();
    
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
            forceFallback: true, // Forces JS dragging instead of HTML5 which fails on SVGs
            fallbackOnBody: true,
            fallbackTolerance: 3,
            onStart: function() {
              badges.forEach(b => b.style.display = 'none');
            },
            onEnd: function() {
              drawBadges();
              justDragged = true;
              setTimeout(() => { justDragged = false; }, 200);
            }
          }));
        }
      });
    }"""
    
replace_enter = """    drawBadges();
    if (window.globalSortables) {
      window.globalSortables.forEach(s => s.option('disabled', false));
    }"""
content = content.replace(find_enter, replace_enter)

find_exit = """    sortables.forEach(s => s.destroy());
    sortables = [];"""
replace_exit = """    if (window.globalSortables) {
      window.globalSortables.forEach(s => s.option('disabled', true));
    }"""
content = content.replace(find_exit, replace_exit)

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
            disabled: true, // Disabled until Edit Mode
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
content = content.replace('let sortables = [];', init_logic)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
