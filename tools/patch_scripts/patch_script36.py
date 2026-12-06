import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_listeners = """  document.getElementById('ctrlPrev')?.addEventListener('click', (e) => { e.stopPropagation(); jumpSeek(-100); window.showToast('Previous Chapter'); });
  document.getElementById('ctrlNext')?.addEventListener('click', (e) => { e.stopPropagation(); jumpSeek(100); window.showToast('Next Chapter'); });"""

replace_listeners = """  
  const jumpChapter = (direction) => {
    const boundaries = [0, 15.38, 38.46, 50, 80.76, 100];
    let current = window.seekStartPercentage || 38;
    let target = current;
    
    if (direction === 'next') {
      for (let b of boundaries) {
        if (b > current + 1.0) { target = b; break; }
      }
      window.showToast('Next Chapter');
    } else {
      let found = 0;
      for (let i = boundaries.length - 1; i >= 0; i--) {
        if (boundaries[i] < current - 1.0) { found = boundaries[i]; break; }
      }
      target = found;
      window.showToast('Previous Chapter');
    }
    
    // Jump using existing seek math logic by calculating the difference
    let diff = target - current;
    jumpSeek(diff);
  };

  document.getElementById('ctrlPrev')?.addEventListener('click', (e) => { e.stopPropagation(); jumpChapter('prev'); });
  document.getElementById('ctrlNext')?.addEventListener('click', (e) => { e.stopPropagation(); jumpChapter('next'); });"""

content = content.replace(find_listeners, replace_listeners)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
