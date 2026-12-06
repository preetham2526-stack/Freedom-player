import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Update .bubble CSS to have hover and active states
css_find = """  .bubble {
    width: 36px; height: 36px; border-radius: 50%; border: 1.5px solid white; 
    display: flex; justify-content: center; align-items: center; font-size: 12px; font-weight: bold;
    background: rgba(0,0,0,0.6);
  }"""

css_replace = """  .bubble {
    width: 36px; height: 36px; border-radius: 50%; border: 1.5px solid white; 
    display: flex; justify-content: center; align-items: center; font-size: 12px; font-weight: bold;
    background: rgba(0,0,0,0.6); cursor: pointer; transition: all 0.2s ease;
  }
  .bubble:hover { background: rgba(255,255,255,0.2); }
  .bubble.active { background: white; color: black; }
  /* Ensure SVGs inside inherit the black color when active */
  .bubble.active svg path, .bubble.active svg rect, .bubble.active svg polygon { 
    fill: black; stroke: black; 
  }
  .bubble svg { transition: all 0.2s ease; }"""

content = content.replace(css_find, css_replace)

# 2. Inject JS logic for bubbles
js_inject = """
    // Make bubbles interactive
    const bubbles = document.querySelectorAll('.bubble');
    bubbles.forEach(bubble => {
      bubble.addEventListener('click', function(e) {
        e.stopPropagation(); // Don't trigger the UI auto-hide hide/show
        
        // Speed Toggle Logic
        if (this.innerText.includes('x')) {
          const speeds = ['1x', '1.25x', '1.5x', '2x', '0.5x'];
          let currentIdx = speeds.indexOf(this.innerText.trim());
          let nextIdx = (currentIdx + 1) % speeds.length;
          this.innerText = speeds[nextIdx];
          
          if (speeds[nextIdx] !== '1x') {
            this.classList.add('active');
          } else {
            this.classList.remove('active');
          }
        } 
        // Standard Toggle Logic
        else {
          this.classList.toggle('active');
        }
      });
    });
"""

# Insert JS right before resetTimeout(); at the end of the script
content = content.replace("    resetTimeout();\n  </script>", js_inject + "\n    resetTimeout();\n  </script>")

# Fix some SVGs in bubbles that had hardcoded fill="none" stroke="white" which overrides CSS
content = content.replace('fill="none" stroke="white"', 'fill="none" stroke="currentColor"')

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
