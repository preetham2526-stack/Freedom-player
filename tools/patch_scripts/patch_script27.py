import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Inject the updateMainProgressBar function at the top of the JS block
js_function = """
  function updateMainProgressBar(pct) {
    const segments = [
      { id: 'seg1', flex: 2 },
      { id: 'seg2', flex: 3 },
      { id: 'seg3', flex: 1.5 },
      { id: 'seg4', flex: 4 },
      { id: 'seg5', flex: 2.5 }
    ];
    const totalFlex = 13;
    let currentAccumulatedFlex = 0;
    
    for (let seg of segments) {
      const el = document.getElementById(seg.id);
      if (!el) continue;
      
      let segStartPct = (currentAccumulatedFlex / totalFlex) * 100;
      let segEndPct = ((currentAccumulatedFlex + seg.flex) / totalFlex) * 100;
      
      if (pct >= segEndPct) {
        el.style.background = 'white';
        el.classList.add('filled');
      } else if (pct <= segStartPct) {
        el.style.background = 'rgba(255,255,255,0.3)';
        el.classList.remove('filled');
      } else {
        let filledFraction = (pct - segStartPct) / (segEndPct - segStartPct);
        let filledPercentInt = Math.round(filledFraction * 100);
        el.style.background = `linear-gradient(to right, white ${filledPercentInt}%, rgba(255,255,255,0.3) ${filledPercentInt}%)`;
        el.classList.add('filled');
      }
      
      currentAccumulatedFlex += seg.flex;
    }
  }
"""

content = content.replace('<script>', '<script>' + js_function)

# 2. Call it in horizontal scrubbing
js_scrub_find = """        // Update the bottom edge scrub bar
        document.getElementById('scrub-bar-fill').style.width = currentPct + '%';"""

js_scrub_replace = """        // Update the bottom edge scrub bar
        document.getElementById('scrub-bar-fill').style.width = currentPct + '%';
        
        // Dynamically fill the main segmented progress bar
        updateMainProgressBar(currentPct);"""

content = content.replace(js_scrub_find, js_scrub_replace)

# 3. Call it on bookmark pin click
js_bookmark_find = """      if (thumb && seg4 && seg3) {
        seg4.appendChild(thumb);
        seg3.classList.add('filled');
        
        // Fill seg4 exactly up to the 60% mark where the pin is
        seg4.style.background = 'linear-gradient(to right, white 60%, rgba(255,255,255,0.3) 60%)';
        
        // Move the thumb exactly to the pin (left: 60%)
        thumb.style.right = 'auto';
        thumb.style.left = 'calc(60% - 5px)'; // offset by half thumb width
      }"""

js_bookmark_replace = """      if (thumb && seg4 && seg3) {
        const pbContainer = document.querySelector('.progress-bar-container');
        if (thumb.parentElement !== pbContainer) {
          pbContainer.appendChild(thumb);
          thumb.style.top = '-4.5px';
        }
        thumb.style.right = 'auto';
        // The pin is at left: 60% of seg4.
        // seg4 boundaries are 50% to 80.76% of the total bar.
        // 60% inside seg4 = 50% + (0.6 * 30.76%) = 68.45% of total bar.
        let pinGlobalPct = 68.45;
        thumb.style.left = `calc(${pinGlobalPct}% - 6px)`;
        
        updateMainProgressBar(pinGlobalPct);
        window.seekStartPercentage = pinGlobalPct;
      }"""

content = content.replace(js_bookmark_find, js_bookmark_replace)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
