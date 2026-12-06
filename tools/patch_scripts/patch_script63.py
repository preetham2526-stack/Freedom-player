import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Update updateMainProgressBar to use dynamic array
find_pb = """  function updateMainProgressBar(pct) {
    const segments = [
      { id: 'seg1', flex: 2 },
      { id: 'seg2', flex: 3 },
      { id: 'seg3', flex: 1.5 },
      { id: 'seg4', flex: 4 },
      { id: 'seg5', flex: 2.5 }
    ];
    const totalFlex = 13;
    let currentAccumulatedFlex = 0;
    
    for (let seg of segments) {"""

replace_pb = """  function updateMainProgressBar(pct) {
    if (!window.currentSegments) {
      window.currentSegments = [ { id: 'seg1', flex: 2 }, { id: 'seg2', flex: 3 }, { id: 'seg3', flex: 1.5 }, { id: 'seg4', flex: 4 }, { id: 'seg5', flex: 2.5 } ];
    }
    let totalFlex = 0;
    window.currentSegments.forEach(s => totalFlex += s.flex);
    let currentAccumulatedFlex = 0;
    
    for (let seg of window.currentSegments) {"""

content = content.replace(find_pb, replace_pb)

# 2. Inject toggle logic
toggle_logic = """
  // Dynamic Chapters Mock Logic
  window.MOCK_VIDEO_HAS_CHAPTERS = true;
  window.toggleChaptersMode = function() {
    window.MOCK_VIDEO_HAS_CHAPTERS = !window.MOCK_VIDEO_HAS_CHAPTERS;
    const titleEl = document.querySelector('.title');
    const chapterBtn = document.getElementById('chapterBtn');
    const pbContainer = document.querySelector('.progress-bar-container');
    
    const thumb = document.getElementById('progressThumb');
    const pin = document.getElementById('bookmarkPin');
    
    if (window.MOCK_VIDEO_HAS_CHAPTERS) {
      if(titleEl) titleEl.innerText = "Gemini_User_tutorial_1080p";
      if(chapterBtn) chapterBtn.style.display = 'block';
      
      window.currentSegments = [
        { id: 'seg1', flex: 2 }, { id: 'seg2', flex: 3 }, { id: 'seg3', flex: 1.5 }, { id: 'seg4', flex: 4 }, { id: 'seg5', flex: 2.5 }
      ];
      pbContainer.innerHTML = '';
      pbContainer.style.gap = '4px';
      
      window.currentSegments.forEach(seg => {
        const div = document.createElement('div');
        div.id = seg.id;
        div.className = 'segment';
        div.style.flex = seg.flex;
        pbContainer.appendChild(div);
      });
      
      if (thumb) pbContainer.appendChild(thumb);
      if (pin) document.getElementById('seg4').appendChild(pin);
      
    } else {
      if(titleEl) titleEl.innerText = "Music_Video_No_Chapters_1080p";
      if(chapterBtn) chapterBtn.style.display = 'none';
      
      window.currentSegments = [ { id: 'seg1', flex: 1 } ];
      pbContainer.innerHTML = '';
      pbContainer.style.gap = '0px';
      
      const div = document.createElement('div');
      div.id = 'seg1';
      div.className = 'segment';
      div.style.flex = 1;
      pbContainer.appendChild(div);
      
      if (thumb) pbContainer.appendChild(thumb);
      if (pin) pbContainer.appendChild(pin);
    }
    
    if (typeof window.seekStartPercentage === 'undefined') window.seekStartPercentage = 38;
    updateMainProgressBar(window.seekStartPercentage);
    window.showToast(window.MOCK_VIDEO_HAS_CHAPTERS ? 'Video With Chapters Loaded' : 'Video Without Chapters Loaded');
  };

  // Click title to toggle mock videos
  const titleClick = document.querySelector('.title');
  if (titleClick) {
    titleClick.style.cursor = 'pointer';
    titleClick.addEventListener('click', (e) => {
      e.stopPropagation();
      window.toggleChaptersMode();
    });
  }
"""

content = content.replace('  const playerContainer = document.getElementById(\'playerContainer\');', toggle_logic + '\n  const playerContainer = document.getElementById(\'playerContainer\');')

# 3. Add safety checks for jumpChapter math if no chapters exist
find_jump_chapter = """  const jumpChapter = (dir) => {
    let totalFlex = 13;"""
replace_jump_chapter = """  const jumpChapter = (dir) => {
    if (!window.MOCK_VIDEO_HAS_CHAPTERS) {
      window.showToast('No chapters available');
      return;
    }
    let totalFlex = 0; window.currentSegments.forEach(s => totalFlex += s.flex);"""
content = content.replace(find_jump_chapter, replace_jump_chapter)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
