import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Refactor toast logic
cc_logic_find = """  const ccBtn = document.getElementById('ccBtn');
  const toastIndicator = document.getElementById('toast-indicator');
  let ccState = false;
  let toastTimeout;
  
  if (ccBtn) {
    ccBtn.addEventListener('click', (e) => {
      e.stopPropagation();
      ccState = !ccState;
      ccBtn.style.opacity = ccState ? '1' : '0.5';
      
      toastIndicator.innerText = ccState ? 'Subtitles On' : 'Subtitles Off';
      toastIndicator.style.opacity = '1';
      
      clearTimeout(toastTimeout);
      toastTimeout = setTimeout(() => {
        toastIndicator.style.opacity = '0';
      }, 2000);
    });
  }"""

toast_logic_replace = """  const toastIndicator = document.getElementById('toast-indicator');
  let toastTimeout;
  window.showToast = function(msg) {
    if(!toastIndicator) return;
    toastIndicator.innerText = msg;
    toastIndicator.style.opacity = '1';
    clearTimeout(toastTimeout);
    toastTimeout = setTimeout(() => { toastIndicator.style.opacity = '0'; }, 2000);
  };

  const ccBtn = document.getElementById('ccBtn');
  let ccState = false;
  if (ccBtn) {
    ccBtn.addEventListener('click', (e) => {
      e.stopPropagation();
      ccState = !ccState;
      ccBtn.style.opacity = ccState ? '1' : '0.5';
      window.showToast(ccState ? 'Subtitles On' : 'Subtitles Off');
    });
  }"""

content = content.replace(cc_logic_find, toast_logic_replace)

# 2. Add New Button Logic right before resetTimeout();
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
      if(threeDotMenu) threeDotMenu.classList.remove('open');
      if(hwMenu) hwMenu.classList.remove('open');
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
    currentVol = 0;
    document.getElementById('vol-slider-fill').style.height = `0%`; 
    document.getElementById('vol-val').innerText = '0';
  });
  
  // Top Left Back
  document.getElementById('btnBack')?.addEventListener('click', (e) => { e.stopPropagation(); window.showToast('Incognito Exit: Wiping Recents...'); });
"""

content = content.replace('  resetTimeout();\n</script>', js_new_logic + '\n  resetTimeout();\n</script>')

# 3. Add isUiLocked protection to showUI and listeners
showUI_find = "function showUI() { phoneScreen.classList.remove('ui-hidden'); resetTimeout(); }"
showUI_replace = "function showUI() { if(window.isUiLocked) return; phoneScreen.classList.remove('ui-hidden'); resetTimeout(); }"
content = content.replace(showUI_find, showUI_replace)

mousedown_find = """  playerContainer.addEventListener('mousedown', function(e) {
    if (e.target.closest('.ui-element') && !e.target.classList.contains('center-indicators')) return;"""
mousedown_replace = """  playerContainer.addEventListener('mousedown', function(e) {
    if (window.isUiLocked) return;
    if (e.target.closest('.ui-element') && !e.target.classList.contains('center-indicators')) return;"""
content = content.replace(mousedown_find, mousedown_replace)

mousemove_find = """  window.addEventListener('mousemove', function(e) {
    if (!potentialDrag) { if (!isDragging) showUI(); return; }"""
mousemove_replace = """  window.addEventListener('mousemove', function(e) {
    if (window.isUiLocked) return;
    if (!potentialDrag) { if (!isDragging) showUI(); return; }"""
content = content.replace(mousemove_find, mousemove_replace)

click_find = """  playerContainer.addEventListener('click', function(e) {
    if (hasMovedThreshold) return; 
    if (threeDotMenu.contains(e.target) || (hwMenu && hwMenu.contains(e.target))) return;"""
click_replace = """  playerContainer.addEventListener('click', function(e) {
    if (window.isUiLocked) return;
    if (hasMovedThreshold) return; 
    if (threeDotMenu.contains(e.target) || (hwMenu && hwMenu.contains(e.target))) return;"""
content = content.replace(click_find, click_replace)

# 4. Enhance Loop and Speed to use toast
loop_find = """          this.setAttribute('data-state', 'off'); this.classList.remove('active');
        }
      } else {"""
loop_replace = """          this.setAttribute('data-state', 'off'); this.classList.remove('active');
        }
        window.showToast('Smart Loop: ' + this.getAttribute('data-state'));
      } else {"""
content = content.replace(loop_find, loop_replace)

speed_find = """        if (speeds[nextIdx] !== '1x') this.classList.add('active'); else this.classList.remove('active');
      } else if (this.id === 'loopBtn') {"""
speed_replace = """        if (speeds[nextIdx] !== '1x') this.classList.add('active'); else this.classList.remove('active');
        window.showToast('Playback Speed: ' + speeds[nextIdx]);
      } else if (this.id === 'loopBtn') {"""
content = content.replace(speed_find, speed_replace)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
