html_content = """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>Freedom Player - Actual Sketch Mockup</title>
<style>
  * { box-sizing: border-box; }
  body { 
    margin: 0; background: #222; display: flex; justify-content: center; align-items: center; 
    height: 100vh; font-family: sans-serif; color: white; 
  }
  
  .phone-screen {
    position: relative; width: 948px; height: 500px; background: #000; 
    border: 2px solid #444; display: flex; flex-direction: row; overflow: hidden;
  }
  
  .main-flex { display: flex; flex-grow: 1; height: 100%; position: relative; }
  
  .player-container {
    flex-grow: 1; height: 100%; position: relative; overflow: hidden;
    background-image: url('https://images.unsplash.com/photo-1536440136628-849c177e76a1?q=80&w=1000&auto=format&fit=crop');
    /* Changed to contain so it squishes rather than crops */
    background-size: contain; background-repeat: no-repeat; background-position: center; background-color: #000;
  }
  
  /* --- SYSTEM BARS --- */
  .status-bar {
    position: absolute; top: 0; left: 0; right: 0; height: 24px;
    background: rgba(0,0,0,0.8); display: flex; justify-content: space-between; align-items: center;
    padding: 0 12px; font-size: 12px; font-weight: bold; z-index: 100;
  }
  .status-right { display: flex; gap: 8px; align-items: center; }
  
  .nav-bar {
    width: 48px; height: 100%; background: #000; display: flex; flex-direction: column;
    justify-content: space-around; align-items: center; padding: 60px 0; border-left: 1px solid #222;
    transition: width 0.3s ease-in-out, opacity 0.3s ease-in-out; overflow: hidden;
  }
  .ui-hidden .nav-bar { width: 0px !important; opacity: 0 !important; border-left: 0px solid transparent !important; }
  .nav-btn { font-size: 20px; font-weight: bold; cursor: pointer; color: #888; }
  .nav-btn:hover { color: white; }
  
  /* --- APP UI OVERLAYS --- */
  .top-bar { 
    display: flex; justify-content: space-between; align-items: center; 
    padding: 16px 24px; padding-top: 40px; 
    background: rgba(0, 0, 0, 0.65); border-bottom: 2px solid #444; box-shadow: 0 4px 10px rgba(0,0,0,0.6);
  }
  .top-left { display: flex; align-items: center; gap: 16px; }
  .title { font-size: 18px; letter-spacing: 1px; }
  .top-right { display: flex; align-items: center; gap: 24px; }
  
  .icon-btn { cursor: pointer; }
  .icon-btn:hover { color: #aaa; }
  
  /* Three Dot Menu */
  .three-dot-menu {
    position: absolute; top: 76px; right: 24px; width: 240px;
    background: rgba(20, 20, 20, 0.95); border: 1px solid #444; border-radius: 8px;
    box-shadow: 0 4px 12px rgba(0,0,0,0.8); display: flex; flex-direction: column; overflow: hidden;
    opacity: 0; pointer-events: none; transition: opacity 0.2s; z-index: 200;
  }
  .three-dot-menu.open { opacity: 1; pointer-events: auto; }
  .menu-item {
    padding: 14px 16px; display: flex; justify-content: space-between; align-items: center;
    cursor: pointer; font-size: 14px; border-bottom: 1px solid #333;
  }
  .menu-item:hover { background: rgba(255,255,255,0.1); }
  .menu-item:last-child { border-bottom: none; }
  .menu-back { background: #111; font-weight: bold; color: #aaa; }
  
  /* Chapters Sidebar */
  .chapters-sidebar {
    width: 0px; height: 100%; background: #0a0a0a; border-left: 1px solid #333;
    transition: width 0.3s ease-in-out; overflow-y: auto; overflow-x: hidden;
    display: flex; flex-direction: column; z-index: 50;
  }
  .sidebar-open .chapters-sidebar { width: 300px; }
  .chapter-header { padding: 16px; font-weight: bold; font-size: 16px; border-bottom: 1px solid #333; width: 300px; display: flex; justify-content: space-between; align-items: center; }
  .chapter-card { display: flex; gap: 12px; padding: 12px; border-bottom: 1px solid #222; cursor: pointer; width: 300px; }
  .chapter-card:hover { background: #1a1a1a; }
  .chapter-thumb { min-width: 100px; height: 56px; background: #333; border-radius: 4px; position: relative; background-image: url('https://images.unsplash.com/photo-1536440136628-849c177e76a1?q=80&w=200&auto=format&fit=crop'); background-size: cover; }
  .chapter-time { position: absolute; bottom: 4px; right: 4px; background: rgba(0,0,0,0.8); font-size: 10px; padding: 2px 4px; border-radius: 2px; font-weight: bold; }
  .chapter-title { font-size: 14px; font-weight: bold; padding-top: 4px;}
  
  /* Floating Bubbles */
  .floating-bubbles { position: absolute; top: 110px; left: 24px; display: flex; gap: 12px; align-items: center; z-index: 40; }
  .bubble {
    width: 36px; height: 36px; border-radius: 50%; border: 1.5px solid white; 
    display: flex; justify-content: center; align-items: center; font-size: 12px; font-weight: bold;
    background: rgba(0,0,0,0.6); cursor: pointer; transition: all 0.2s ease;
  }
  .bubble:hover { background: rgba(255,255,255,0.2); }
  .bubble.active { background: white; color: black; }
  .bubble.active svg path, .bubble.active svg rect, .bubble.active svg polygon { fill: black; stroke: black; }
  .bubble svg { transition: all 0.2s ease; }
  
  /* Vertical Sliders */
  .slider-container {
    position: absolute; top: 160px; width: 24px; height: 180px; 
    border: 1.5px solid white; display: flex; align-items: flex-end; padding: 2px;
    background: rgba(0,0,0,0.4); opacity: 0; pointer-events: none; transition: opacity 0.2s; z-index: 40;
  }
  .slider-left { left: 24px; }
  .slider-right { right: 24px; }
  .slider-left .slider-fill { width: 100%; background: #2196F3; }
  .slider-right .slider-fill { width: 100%; background: #FFEB3B; }
  
  /* Center Indicators */
  .center-indicators { position: absolute; top: 0; left: 0; width: 100%; height: 100%; pointer-events: none; z-index: 40; }
  .center-indicator { 
    position: absolute; top: 50%; left: 50%; transform: translate(-50%, -50%);
    opacity: 0; transition: opacity 0.2s; display: flex; align-items: center; gap: 12px; 
    font-size: 32px; font-weight: bold; text-shadow: 0 2px 8px rgba(0,0,0,0.9);
  }
  
  /* Bottom Section */
  .bottom-section {
    position: absolute; bottom: 0; left: 0; right: 0; padding: 16px 24px; 
    background: rgba(0, 0, 0, 0.65); border-top: 2px solid #444; box-shadow: 0 -4px 10px rgba(0,0,0,0.6);
    display: flex; flex-direction: column; gap: 12px; z-index: 40;
  }
  .chapter-text { font-size: 16px; display: flex; align-items: center; gap: 8px; cursor: pointer; display: inline-flex; width: fit-content; }
  .chapter-text:hover { color: #aaa; }
  .progress-row { display: flex; align-items: center; gap: 16px; font-size: 14px; }
  .progress-bar-container { flex-grow: 1; height: 6px; display: flex; gap: 4px; align-items: center; }
  .segment { height: 100%; background: rgba(255,255,255,0.3); border-radius: 3px; position: relative; }
  .segment.filled { background: white; }
  .thumb { position: absolute; right: -6px; top: -4px; width: 14px; height: 14px; background: white; border-radius: 50%; border: 2px solid #444; }
  .bottom-controls { display: flex; justify-content: space-between; align-items: center; padding: 0 16px; margin-top: 8px; }
  
  svg { fill: currentColor; }
  .ui-element { transition: opacity 0.3s ease-in-out; }
  .ui-hidden .ui-element { opacity: 0 !important; pointer-events: none; }
</style>
</head>
<body>
<div class="phone-screen" id="phoneScreen">
  <div class="main-flex" id="mainFlex">
    
    <div class="player-container" id="playerContainer">
      <div class="status-bar ui-element">
        <div>10:00 AM</div><div style="font-weight: normal; opacity: 0.8;">Status bar visible</div>
        <div class="status-right">
          <svg width="14" height="14" viewBox="0 0 24 24"><path d="M12 21L15.6 16.2C14.6 15.4 13.4 15 12 15C10.6 15 9.4 15.4 8.4 16.2L12 21ZM12 3C7.95 3 4.21 4.34 1.2 6.6L3 9C5.5 7.12 8.62 6 12 6C15.38 6 18.5 7.12 21 9L22.8 6.6C19.79 4.34 16.05 3 12 3ZM12 9C9.3 9 6.81 9.89 4.8 11.4L6.6 13.8C8.1 12.67 10 12 12 12C14 12 15.9 12.67 17.4 13.8L19.2 11.4C17.19 9.89 14.7 9 12 9Z"/></svg>
          <svg width="14" height="14" viewBox="0 0 24 24"><path d="M17 4h-3V2h-4v2H7c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h10c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2z"/></svg>
        </div>
      </div>
  
      <div class="top-bar ui-element">
        <div class="top-left">
          <svg width="24" height="24" viewBox="0 0 24 24"><path d="M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20v-2z"/></svg>
          <div class="title">Gemini_User_tutorial_1080p</div>
        </div>
        <div class="top-right">
          <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="white" stroke-width="2"><rect x="2" y="4" width="20" height="15" rx="2" ry="2"></rect><path d="M2 15h20"></path><path d="M8 21h8"></path><path d="M12 15v6"></path></svg>
          <div style="font-weight: bold; font-size: 16px;">HW</div>
          <svg id="headerChapterIcon" class="icon-btn" width="24" height="24" viewBox="0 0 24 24"><path d="M3 13h2v-2H3v2zm0 4h2v-2H3v2zm0-8h2V7H3v2zm4 4h14v-2H7v2zm0 4h14v-2H7v2zM7 7v2h14V7H7z"/></svg>
          <svg id="threeDotsBtn" class="icon-btn" width="24" height="24" viewBox="0 0 24 24"><path d="M12 8c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm0 2c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2zm0 6c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2z"/></svg>
        </div>
      </div>
      
      <!-- Nested Menu Dialog -->
      <div class="three-dot-menu ui-element" id="threeDotMenu">
        <div id="menuRoot">
          <div class="menu-item" onclick="openSubmenu('Play')">Play <span>&#9656;</span></div>
          <div class="menu-item" onclick="openSubmenu('Display')">Display <span>&#9656;</span></div>
          <div class="menu-item" onclick="openSubmenu('Audio')">Audio <span>&#9656;</span></div>
          <div class="menu-item" onclick="openSubmenu('Subtitle')">Subtitle <span>&#9656;</span></div>
          <div class="menu-item" onclick="openSubmenu('Tools')">Tools <span>&#9656;</span></div>
        </div>
        <div id="menuSub" style="display: none;">
          <div class="menu-item menu-back" onclick="closeSubmenu()"><span>&#9666;</span> Back</div>
          <div id="submenuContent"></div>
        </div>
      </div>
  
      <div class="floating-bubbles ui-element">
        <div class="bubble"><svg width="18" height="18" viewBox="0 0 24 24"><path d="M16.48 2.52c3.27 1.55 5.61 4.72 5.97 8.48h1.5C23.44 4.84 18.29 0 12 0l-.66.03 3.81 3.81 1.33-1.32zm-6.25-.77c-.59-.59-1.54-.59-2.12 0L1.75 8.11c-.59.59-.59 1.54 0 2.12l12.02 12.02c.59.59 1.54.59 2.12 0l6.36-6.36c.59-.59.59-1.54 0-2.12L10.23 1.75zm4.6 19.44L2.81 9.17l6.36-6.36 12.02 12.02-6.36 6.36zm-7.31.29C4.25 19.94 1.91 16.76 1.55 13H.05C.56 19.16 5.71 24 12 24l.66-.03-3.81-3.81-1.33 1.32z"/></svg></div>
        <div id="bubbleGroup" style="display: flex; gap: 12px; align-items: center; transition: all 0.3s ease-in-out; overflow: hidden; max-width: 500px; opacity: 1;">
          <div id="loopBtn" class="bubble" data-state="off"><svg width="18" height="18" viewBox="0 0 24 24"><path id="loopPath" d="M12 4V1L8 5l4 4V6c3.31 0 6 2.69 6 6 0 1.01-.25 1.97-.7 2.8l1.46 1.46C19.54 15.03 20 13.57 20 12c0-4.42-3.58-8-8-8zm0 14c-3.31 0-6-2.69-6-6 0-1.01.25-1.97.7-2.8L5.24 7.74C4.46 8.97 4 10.43 4 12c0 4.42 3.58 8 8 8v3l4-4-4-4v3z"/></svg></div>
          <div class="bubble">1x</div>
          <div class="bubble"><svg width="18" height="18" viewBox="0 0 24 24"><path d="M16.5 12c0-1.77-1.02-3.29-2.5-4.03v2.21l2.45 2.45c.03-.2.05-.41.05-.63zm2.5 0c0 .94-.2 1.82-.54 2.64l1.51 1.51C20.63 14.91 21 13.5 21 12c0-4.28-2.99-7.86-7-8.77v2.06c2.89.86 5 3.54 5 6.71zM4.27 3L3 4.27 7.73 9H3v6h4l5 5v-6.73l4.25 4.25c-.67.52-1.42.93-2.25 1.18v2.06c1.38-.31 2.63-.95 3.69-1.81L19.73 21 21 19.73l-9-9L4.27 3zM12 4L9.91 6.09 12 8.18V4z"/></svg></div>
          <div class="bubble">CC</div>
          <div class="bubble"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 14h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7a9 9 0 0 1 18 0v7a2 2 0 0 1-2 2h-1a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2h3"></path></svg></div>
          <div class="bubble"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="18" height="18" rx="2" ry="2"></rect><rect x="12" y="12" width="7" height="7" rx="1" ry="1"></rect></svg></div>
        </div>
        <div id="collapseBtn" style="display: flex; align-items: center; margin-left: 6px; cursor: pointer; transition: transform 0.3s ease;">
          <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="white" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polygon points="16 18 8 12 16 6"></polygon></svg>
        </div>
      </div>
  
      <div id="vol-slider-container" class="slider-container slider-left ui-element"><div id="vol-slider-fill" class="slider-fill" style="height: 30%;"></div></div>
      <div id="br-slider-container" class="slider-container slider-right ui-element"><div id="br-slider-fill" class="slider-fill" style="height: 70%;"></div></div>
  
      <div class="center-indicators ui-element">
        <div id="vol-indicator" class="center-indicator"><svg width="40" height="40" viewBox="0 0 24 24" style="filter: drop-shadow(0 2px 4px rgba(0,0,0,0.8));"><path d="M3 9v6h4l5 5V4L7 9H3zm13.5 3c0-1.77-1.02-3.29-2.5-4.03v8.05c1.48-.73 2.5-2.25 2.5-4.02z"/></svg><span id="vol-val">30</span></div>
        <div id="br-indicator" class="center-indicator"><svg width="40" height="40" viewBox="0 0 24 24" style="filter: drop-shadow(0 2px 4px rgba(0,0,0,0.8));"><path d="M12 7c-2.76 0-5 2.24-5 5s2.24 5 5 5 5-2.24 5-5-2.24-5-5-5zM2 13h2c.55 0 1-.45 1-1s-.45-1-1-1H2c-.55 0-1 .45-1 1s.45 1 1 1zm18 0h2c.55 0 1-.45 1-1s-.45-1-1-1h-2c-.55 0-1 .45-1 1s.45 1 1 1zM11 2v2c0 .55.45 1 1 1s1-.45 1-1V2c0-.55-.45-1-1-1s-1 .45-1 1zm0 18v2c0 .55.45 1 1 1s1-.45 1-1v-2c0-.55-.45-1-1-1s-1 .45-1 1zM5.99 4.58c-.39-.39-1.03-.39-1.41 0-.39.39-.39 1.03 0 1.41l1.06 1.06c.39.39 1.03.39 1.41 0 .39-.39.39-1.03 0-1.41L5.99 4.58zm12.37 12.37c-.39-.39-1.03-.39-1.41 0-.39.39-.39 1.03 0 1.41l1.06 1.06c.39.39 1.03.39 1.41 0 .39-.39.39-1.03 0-1.41l-1.06-1.06zm1.06-10.96c.39-.39.39-1.03 0-1.41-.39-.39-1.03-.39-1.41 0l-1.06 1.06c-.39.39-.39 1.03 0 1.41.39.39 1.03.39 1.41 0l1.06-1.06zM7.05 18.36c.39-.39.39-1.03 0-1.41-.39-.39-1.03-.39-1.41 0l-1.06 1.06c-.39.39-.39 1.03 0 1.41.39.39 1.03.39 1.41 0l1.06-1.06z"/></svg><span id="br-val">70</span></div>
      </div>
  
      <div class="bottom-section ui-element">
        <div id="chapterText" class="chapter-text">
          <svg width="16" height="16" viewBox="0 0 24 24"><path d="M8 5v14l11-7z"/></svg> Introduction / chapters
        </div>
        <div class="progress-row">
          <span>00:01</span>
          <div class="progress-bar-container">
            <div class="segment filled" style="flex: 2;"></div><div class="segment filled" style="flex: 3;"><div class="thumb"></div></div>
            <div class="segment" style="flex: 1.5;"></div><div class="segment" style="flex: 4;"></div><div class="segment" style="flex: 2.5;"></div>
          </div>
          <span>09:51</span>
        </div>
        <div class="bottom-controls">
          <svg width="28" height="28" viewBox="0 0 24 24"><path d="M18 8h-1V6c0-2.76-2.24-5-5-5S7 3.24 7 6v2H6c-1.1 0-2 .9-2 2v10c0 1.1.9 2 2 2h12c1.1 0 2-.9 2-2V10c0-1.1-.9-2-2-2zM9 6c0-1.66 1.34-3 3-3s3 1.34 3 3v2H9V6zm9 14H6V10h12v10zm-6-3c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2z"/></svg>
          <svg width="32" height="32" viewBox="0 0 24 24"><path d="M11 18V6l-8.5 6 8.5 6zm.5-6l8.5 6V6l-8.5 6z"/></svg>
          <svg width="32" height="32" viewBox="0 0 24 24"><path d="M6 6h2v12H6zm3.5 6l8.5 6V6z"/></svg>
          <svg width="36" height="36" viewBox="0 0 24 24"><path d="M8 5v14l11-7z"/></svg>
          <svg width="32" height="32" viewBox="0 0 24 24"><path d="M6 18l8.5-6L6 6v12zM16 6v12h2V6h-2z"/></svg>
          <svg width="32" height="32" viewBox="0 0 24 24"><path d="M4 18l8.5-6L4 6v12zm9-12v12l8.5-6L13 6z"/></svg>
          <svg width="32" height="32" viewBox="0 0 24 24"><path d="M7 14H5v5h5v-2H7v-3zm-2-4h2V7h3V5H5v5zm12 7h-3v2h5v-5h-2v3zM14 5v2h3v3h2V5h-5z"/></svg>
        </div>
      </div>
    </div>
    
    <!-- CHAPTERS SIDEBAR -->
    <div class="chapters-sidebar">
      <div class="chapter-header">
        <span>Chapters</span>
        <svg id="closeSidebarBtn" style="cursor: pointer;" width="24" height="24" viewBox="0 0 24 24"><path d="M19 6.41L17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z"/></svg>
      </div>
      <div class="chapter-card">
        <div class="chapter-thumb"><div class="chapter-time">0:15</div></div>
        <div class="chapter-title">Intro</div>
      </div>
      <div class="chapter-card">
        <div class="chapter-thumb"><div class="chapter-time">02:30</div></div>
        <div class="chapter-title">Soft</div>
      </div>
      <div class="chapter-card">
        <div class="chapter-thumb"><div class="chapter-time">06:00</div></div>
        <div class="chapter-title">Raw</div>
      </div>
    </div>

  </div>
  <div class="nav-bar ui-element">
    <div class="nav-btn">|||</div>
    <svg class="nav-btn" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><rect x="3" y="3" width="18" height="18" rx="2" ry="2"></rect></svg>
    <svg class="nav-btn" width="24" height="24" viewBox="0 0 24 24" fill="currentColor"><path d="M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20v-2z"/></svg>
  </div>
</div>

<script>
  // Menu logic
  const menuData = {
    'Play': ['Speed', 'Loop'],
    'Display': ['Screen Orientation', 'Zoom', 'Setting'],
    'Audio': ['Audio track', 'Equalizer', 'Av Sync'],
    'Subtitle': ['Open Subtitle', 'Modify Position', 'Sync'],
    'Tools': ['Share', 'File Info']
  };
  const threeDotsBtn = document.getElementById('threeDotsBtn');
  const threeDotMenu = document.getElementById('threeDotMenu');
  const menuRoot = document.getElementById('menuRoot');
  const menuSub = document.getElementById('menuSub');
  const submenuContent = document.getElementById('submenuContent');
  
  threeDotsBtn.addEventListener('click', (e) => {
    e.stopPropagation();
    threeDotMenu.classList.toggle('open');
    if(!threeDotMenu.classList.contains('open')) { closeSubmenu(); }
  });
  
  window.openSubmenu = function(category) {
    menuRoot.style.display = 'none';
    menuSub.style.display = 'block';
    submenuContent.innerHTML = menuData[category].map(item => `<div class="menu-item">${item}</div>`).join('');
  };
  window.closeSubmenu = function() {
    menuRoot.style.display = 'block';
    menuSub.style.display = 'none';
  };
  
  // Sidebar logic
  const mainFlex = document.getElementById('mainFlex');
  const chapterIcon = document.getElementById('headerChapterIcon');
  const chapterText = document.getElementById('chapterText');
  const closeSidebarBtn = document.getElementById('closeSidebarBtn');
  
  const toggleSidebar = (e) => { e.stopPropagation(); mainFlex.classList.toggle('sidebar-open'); };
  chapterIcon.addEventListener('click', toggleSidebar);
  chapterText.addEventListener('click', toggleSidebar);
  closeSidebarBtn.addEventListener('click', toggleSidebar);

  // Bubble logic
  let bubblesVisible = true;
  document.getElementById('collapseBtn').addEventListener('click', function(e) {
    e.stopPropagation();
    bubblesVisible = !bubblesVisible;
    const group = document.getElementById('bubbleGroup');
    if (bubblesVisible) {
      group.style.maxWidth = '500px'; group.style.opacity = '1'; this.style.transform = 'rotate(0deg)';
    } else {
      group.style.maxWidth = '0px'; group.style.opacity = '0'; this.style.transform = 'rotate(180deg)';
    }
  });

  const bubbles = document.querySelectorAll('.bubble');
  bubbles.forEach(bubble => {
    bubble.addEventListener('click', function(e) {
      e.stopPropagation();
      if (this.innerText.includes('x')) {
        const speeds = ['1x', '1.25x', '1.5x', '2x', '0.5x'];
        let currentIdx = speeds.indexOf(this.innerText.trim());
        let nextIdx = (currentIdx + 1) % speeds.length;
        this.innerText = speeds[nextIdx];
        if (speeds[nextIdx] !== '1x') this.classList.add('active'); else this.classList.remove('active');
      } else if (this.id === 'loopBtn') {
        let state = this.getAttribute('data-state');
        let path = this.querySelector('path');
        if (state === 'off') {
          this.setAttribute('data-state', 'playlist'); this.classList.add('active');
          path.setAttribute('d', 'M12 4V1L8 5l4 4V6c3.31 0 6 2.69 6 6 0 1.01-.25 1.97-.7 2.8l1.46 1.46C19.54 15.03 20 13.57 20 12c0-4.42-3.58-8-8-8zm0 14c-3.31 0-6-2.69-6-6 0-1.01.25-1.97.7-2.8L5.24 7.74C4.46 8.97 4 10.43 4 12c0 4.42 3.58 8 8 8v3l4-4-4-4v3z');
        } else if (state === 'playlist') {
          this.setAttribute('data-state', 'single');
          path.setAttribute('d', 'M13 15h-2v-3.5H9V10h4v5zm-1-11V1L8 5l4 4V6c3.31 0 6 2.69 6 6 0 1.01-.25 1.97-.7 2.8l1.46 1.46C19.54 15.03 20 13.57 20 12c0-4.42-3.58-8-8-8zm0 14c-3.31 0-6-2.69-6-6 0-1.01.25-1.97.7-2.8L5.24 7.74C4.46 8.97 4 10.43 4 12c0 4.42 3.58 8 8 8v3l4-4-4-4v3z');
        } else {
          this.setAttribute('data-state', 'off'); this.classList.remove('active');
        }
      } else {
        this.classList.toggle('active');
      }
    });
  });

  // Immersive & Drag Logic
  let hideTimeout;
  const phoneScreen = document.getElementById('phoneScreen');
  const playerContainer = document.getElementById('playerContainer');

  function showUI() { phoneScreen.classList.remove('ui-hidden'); resetTimeout(); }
  function hideUI() { if(!isDragging && !threeDotMenu.classList.contains('open')) { phoneScreen.classList.add('ui-hidden'); threeDotMenu.classList.remove('open'); } }
  function resetTimeout() { clearTimeout(hideTimeout); hideTimeout = setTimeout(hideUI, 4000); }

  let isDragging = false, potentialDrag = false, hasMovedThreshold = false, dragType = null;
  let startY = 0, dragStartX = 0, dragStartY = 0, startVal = 0, currentVol = 30, currentBr = 70;
  
  let hideSliderTimeout;
  
  playerContainer.addEventListener('mousedown', function(e) {
    if (e.target.closest('.ui-element') && !e.target.classList.contains('center-indicators')) return;
    potentialDrag = true; hasMovedThreshold = false; dragStartX = e.clientX; dragStartY = e.clientY;
  });

  window.addEventListener('mousemove', function(e) {
    if (!potentialDrag) { if (!isDragging) showUI(); return; }
    
    const deltaY = dragStartY - e.clientY;
    if (!isDragging && Math.abs(deltaY) > 10) {
      hasMovedThreshold = true;
      const rect = playerContainer.getBoundingClientRect();
      const x = dragStartX - rect.left, y = dragStartY - rect.top;
      const topBarHeight = document.querySelector('.top-bar').offsetHeight, bottomBarHeight = document.querySelector('.bottom-section').offsetHeight;
      
      if (y > topBarHeight && y < (rect.height - bottomBarHeight)) {
        if (x < rect.width * 0.25) {
          isDragging = true; dragType = 'brightness'; startY = dragStartY; startVal = currentBr; clearTimeout(hideSliderTimeout); showUI();
          document.getElementById('vol-slider-container').style.opacity = '0'; document.getElementById('vol-indicator').style.opacity = '0';
          document.getElementById('br-slider-container').style.opacity = '1'; document.getElementById('br-indicator').style.opacity = '1';
        } else if (x > rect.width * 0.75) {
          isDragging = true; dragType = 'volume'; startY = dragStartY; startVal = currentVol; clearTimeout(hideSliderTimeout); showUI();
          document.getElementById('br-slider-container').style.opacity = '0'; document.getElementById('br-indicator').style.opacity = '0';
          document.getElementById('vol-slider-container').style.opacity = '1'; document.getElementById('vol-indicator').style.opacity = '1';
        }
      }
    }

    if (isDragging) {
      let percentageChange = (deltaY / 200) * 100;
      if (dragType === 'brightness') {
        currentBr = Math.min(100, Math.max(0, startVal + percentageChange));
        document.getElementById('br-slider-fill').style.height = `${currentBr}%`; document.getElementById('br-val').innerText = Math.round(currentBr);
      } else {
        currentVol = Math.min(100, Math.max(0, startVal + percentageChange));
        document.getElementById('vol-slider-fill').style.height = `${currentVol}%`; document.getElementById('vol-val').innerText = Math.round(currentVol);
      }
    }
  });

  window.addEventListener('mouseup', function(e) {
    potentialDrag = false;
    if (isDragging) {
      isDragging = false; dragType = null;
      hideSliderTimeout = setTimeout(() => {
        document.getElementById('vol-slider-container').style.opacity = '0'; document.getElementById('vol-indicator').style.opacity = '0';
        document.getElementById('br-slider-container').style.opacity = '0'; document.getElementById('br-indicator').style.opacity = '0';
      }, 1500);
      resetTimeout();
    }
  });
  
  playerContainer.addEventListener('click', function(e) {
    if (hasMovedThreshold) return; 
    if (e.target === playerContainer) {
      if (phoneScreen.classList.contains('ui-hidden')) { showUI(); } else { hideUI(); clearTimeout(hideTimeout); }
    }
  });

  resetTimeout();
</script>
</body>
</html>
