import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# Add CSS for hiding
css_patch = """
  svg { fill: currentColor; }
  
  /* Auto-hide transition */
  .ui-element { transition: opacity 0.3s ease-in-out; }
  .ui-hidden .ui-element { opacity: 0 !important; pointer-events: none; }
</style>
"""
content = content.replace("  svg { fill: currentColor; }\n</style>", css_patch)

# Add ui-element class to the various UI parts
content = content.replace('class="status-bar"', 'class="status-bar ui-element"')
content = content.replace('class="nav-bar"', 'class="nav-bar ui-element"')
content = content.replace('class="top-bar"', 'class="top-bar ui-element"')
content = content.replace('class="floating-bubbles"', 'class="floating-bubbles ui-element"')
content = content.replace('class="slider-container slider-left"', 'class="slider-container slider-left ui-element"')
content = content.replace('class="slider-container slider-right"', 'class="slider-container slider-right ui-element"')
content = content.replace('class="center-indicators"', 'class="center-indicators ui-element"')
content = content.replace('class="bottom-section"', 'class="bottom-section ui-element"')

# Add JS logic
js_patch = """
  <script>
    let bubblesVisible = true;
    document.getElementById('collapseBtn').addEventListener('click', function(e) {
      e.stopPropagation();
      bubblesVisible = !bubblesVisible;
      const group = document.getElementById('bubbleGroup');
      if (bubblesVisible) {
        group.style.maxWidth = '500px';
        group.style.opacity = '1';
        this.style.transform = 'rotate(0deg)';
      } else {
        group.style.maxWidth = '0px';
        group.style.opacity = '0';
        this.style.transform = 'rotate(180deg)';
      }
    });

    // Auto-hide logic
    let hideTimeout;
    const phoneScreen = document.querySelector('.phone-screen');
    const playerContainer = document.querySelector('.player-container');

    function showUI() {
      phoneScreen.classList.remove('ui-hidden');
      resetTimeout();
    }

    function hideUI() {
      phoneScreen.classList.add('ui-hidden');
    }

    function resetTimeout() {
      clearTimeout(hideTimeout);
      hideTimeout = setTimeout(hideUI, 4000);
    }

    playerContainer.addEventListener('mousemove', showUI);
    
    playerContainer.addEventListener('click', function(e) {
      if (e.target === playerContainer) {
        if (phoneScreen.classList.contains('ui-hidden')) {
          showUI();
        } else {
          hideUI();
          clearTimeout(hideTimeout);
        }
      } else {
        resetTimeout();
      }
    });

    resetTimeout();
  </script>
</body>
"""

# Replace the old script block
content = re.sub(r'<script>.*?</script>\s*</body>', js_patch.strip(), content, flags=re.DOTALL)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
