import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

js_new_logic = """
  // Lock UI Logic
  window.isUiLocked = false;
  const ctrlLock = document.getElementById('ctrlLock');
  const unlockOverlay = document.getElementById('unlockOverlay');
  const unlockBtn = document.getElementById('unlockBtn');
  
  if (ctrlLock) {
    ctrlLock.addEventListener('click', (e) => {
      e.stopPropagation();
      window.isUiLocked = true;
      phoneScreen.classList.add('ui-hidden');
      unlockOverlay.style.display = 'flex';
      if(typeof threeDotMenu !== 'undefined' && threeDotMenu) threeDotMenu.classList.remove('open');
      if(typeof hwMenu !== 'undefined' && hwMenu) hwMenu.classList.remove('open');
    });
  }
  if (unlockBtn) {
    unlockBtn.addEventListener('click', (e) => {
      e.stopPropagation();
      window.isUiLocked = false;
      unlockOverlay.style.display = 'none';
      showUI();
      window.showToast('Screen Unlocked');
    });
  }
  
  // Bottom Controls Logic
  const ctrlPlay = document.getElementById('ctrlPlay');
  const ctrlPlayPath = document.getElementById('ctrlPlayPath');
  let isPlaying = true;
  if (ctrlPlay) {
    ctrlPlay.addEventListener('click', (e) => {
      e.stopPropagation();
      isPlaying = !isPlaying;
      ctrlPlayPath.setAttribute('d', isPlaying ? 'M8 5v14l11-7z' : 'M6 19h4V5H6v14zm8-14v14h4V5h-4z');
      window.showToast(isPlaying ? 'Play' : 'Pause');
    });
  }
  
  const jumpSeek = (amount) => {
    let current = window.seekStartPercentage || 38;
    current = Math.max(0, Math.min(100, current + amount));
    window.seekStartPercentage = current;
    
    // update visuals
    updateMainProgressBar(current);
    const thumb = document.getElementById('progressThumb');
    const pbContainer = document.querySelector('.progress-bar-container');
    if(thumb && pbContainer) {
      if (thumb.parentElement !== pbContainer) pbContainer.appendChild(thumb);
      thumb.style.right = 'auto';
      thumb.style.left = `calc(${current}% - 6px)`;
    }
    
    // flash seek indicator
    const seekInd = document.getElementById('seek-indicator');
    if (seekInd) {
      seekInd.style.opacity = '1';
      document.getElementById('seek-time-delta').innerText = amount > 0 ? '[+00:10]' : '[-00:10]';
      document.getElementById('seek-icon-left').style.display = amount < 0 ? 'inline' : 'none';
      document.getElementById('seek-icon-right').style.display = amount > 0 ? 'inline' : 'none';
      setTimeout(() => seekInd.style.opacity = '0', 1000);
    }
  };
  
  document.getElementById('ctrlRewind')?.addEventListener('click', (e) => { e.stopPropagation(); jumpSeek(-5); });
  document.getElementById('ctrlForward')?.addEventListener('click', (e) => { e.stopPropagation(); jumpSeek(5); });
  
  document.getElementById('ctrlPrev')?.addEventListener('click', (e) => { e.stopPropagation(); jumpSeek(-100); window.showToast('Previous Chapter'); });
  document.getElementById('ctrlNext')?.addEventListener('click', (e) => { e.stopPropagation(); jumpSeek(100); window.showToast('Next Chapter'); });

  // Floating Bubbles Logic
  document.getElementById('bubbleRotate')?.addEventListener('click', (e) => { e.stopPropagation(); e.currentTarget.classList.toggle('active'); window.showToast('Screen Rotation Locked'); });
  document.getElementById('bubbleBackground')?.addEventListener('click', (e) => { e.stopPropagation(); e.currentTarget.classList.toggle('active'); window.showToast('Background Play Enabled'); });
  document.getElementById('bubblePiP')?.addEventListener('click', (e) => { e.stopPropagation(); e.currentTarget.classList.toggle('active'); window.showToast('Entering Picture-in-Picture'); });
  
  document.getElementById('bubbleMute')?.addEventListener('click', (e) => { 
    e.stopPropagation(); 
    e.currentTarget.classList.add('active'); 
    window.showToast('Volume Muted');
    if (typeof currentVol !== 'undefined') currentVol = 0;
    const fill = document.getElementById('vol-slider-fill');
    if (fill) fill.style.height = `0%`; 
    const val = document.getElementById('vol-val');
    if (val) val.innerText = '0';
  });
  
  // Top Left Back
  document.getElementById('btnBack')?.addEventListener('click', (e) => { e.stopPropagation(); window.showToast('Incognito Exit: Wiping Recents...'); });
"""

# Insert right before </script>
content = re.sub(r'</script>', js_new_logic + '\n</script>', content)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
