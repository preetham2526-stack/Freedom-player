import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# 1. Update CSS for Video Grid and Quick Settings
css_to_inject = """
  /* --- VIDEO GRID --- */
  .videos-grid {
    display: grid; grid-template-columns: repeat(2, 1fr); gap: 16px; padding: 16px;
  }
  .video-item { display: flex; flex-direction: column; gap: 8px; cursor: pointer; }
  .video-thumb {
    width: 100%; aspect-ratio: 16/9; background: #2A2A2A; border-radius: 8px; position: relative;
    overflow: hidden; border: 1px solid #333; display: flex; align-items: center; justify-content: center;
  }
  .video-thumb img { width: 100%; height: 100%; object-fit: cover; opacity: 0.8; }
  .video-duration {
    position: absolute; bottom: 6px; right: 6px; background: rgba(0,0,0,0.8);
    color: white; font-size: 11px; padding: 2px 6px; border-radius: 4px; font-weight: 500;
  }
  .video-title { font-size: 13px; color: #eee; line-height: 1.3; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

  /* --- SEGMENTED CONTROLS --- */
  .segmented-control {
    display: flex; border: 1px solid #555; border-radius: 20px; overflow: hidden; margin-top: 8px;
  }
  .segment {
    flex: 1; text-align: center; padding: 8px 0; font-size: 13px; color: #aaa;
    cursor: pointer; border-right: 1px solid #555; background: transparent; transition: background 0.2s, color 0.2s;
  }
  .segment:last-child { border-right: none; }
  .segment.active { background: #88A9C3; color: #111; font-weight: 500; }
  
  .sort-icons { display: flex; justify-content: space-between; margin: 12px 0 8px; }
  .sort-icon {
    width: 36px; height: 36px; border-radius: 50%; border: 1px solid #555;
    display: flex; align-items: center; justify-content: center; cursor: pointer;
    fill: #aaa; transition: border-color 0.2s, fill 0.2s;
  }
  .sort-icon.active { border-color: #88A9C3; fill: #88A9C3; }
  .sort-label { text-align: center; font-size: 11px; color: #aaa; margin-top: 4px; }
  .sort-item { display: flex; flex-direction: column; align-items: center; }

  .checkbox-pill {
    padding: 6px 12px; border: 1px solid #555; border-radius: 8px; font-size: 13px;
    color: #aaa; cursor: pointer; transition: background 0.2s;
  }
  .checkbox-pill.active { border-color: #88A9C3; color: #88A9C3; background: rgba(136,169,195,0.1); }
"""
content = content.replace('/* --- SELECTION & RIBBON --- */', css_to_inject + '\n  /* --- SELECTION & RIBBON --- */')


# 2. Update the App Bar to include the Back button (hidden by default) and an ID for Pane
content = content.replace('<div class="title">Folders</div>', '<svg id="btnBackToFolders" class="icon-btn" style="display:none;" width="24" height="24" viewBox="0 0 24 24"><path d="M15.41 16.59L10.83 12l4.58-4.59L14 6l-6 6 6 6z"/></svg>\n      <div class="title" id="appBarTitle">Folders</div>')

# Fix Pane Icon ID
pane_icon = '<div class="icon-btn">\n        <svg width="24" height="24" viewBox="0 0 24 24"><path d="M4 4h16v16H4V4zm2 4v10h4V8H6zm6 0v4h6V8h-6zm0 6v4h6v-4h-6z"'
content = content.replace(pane_icon, '<div class="icon-btn" id="btnQuickSetting">\n        <svg width="24" height="24" viewBox="0 0 24 24"><path d="M4 4h16v16H4V4zm2 4v10h4V8H6zm6 0v4h6V8h-6zm0 6v4h6v-4h-6z"')


# 3. Refactor content into viewFolders and viewVideos
content = content.replace('<div class="content">', '<div class="content" id="viewFolders">')

video_view = """
  <!-- VIEW VIDEOS -->
  <div class="content" id="viewVideos" style="display: none;">
    <div class="videos-grid">
      <!-- Item 1 -->
      <div class="video-item" onclick="window.location.href='mockup.html'">
        <div class="video-thumb">
          <svg style="width:48px;height:48px;fill:#444;" viewBox="0 0 24 24"><path d="M8 5v14l11-7z"/></svg>
          <div class="video-duration">01:23</div>
        </div>
        <div class="video-title">2086_song</div>
      </div>
      <!-- Item 2 -->
      <div class="video-item" onclick="window.location.href='mockup.html'">
        <div class="video-thumb">
          <svg style="width:48px;height:48px;fill:#444;" viewBox="0 0 24 24"><path d="M8 5v14l11-7z"/></svg>
          <div class="video-duration">2:15:17</div>
        </div>
        <div class="video-title">Bugs bunny unlimited...</div>
      </div>
      <!-- Item 3 -->
      <div class="video-item" onclick="window.location.href='mockup.html'">
        <div class="video-thumb">
          <svg style="width:48px;height:48px;fill:#444;" viewBox="0 0 24 24"><path d="M8 5v14l11-7z"/></svg>
        </div>
        <div class="video-title">1.mp4</div>
      </div>
      <!-- Item 4 -->
      <div class="video-item" onclick="window.location.href='mockup.html'">
        <div class="video-thumb">
          <svg style="width:48px;height:48px;fill:#444;" viewBox="0 0 24 24"><path d="M8 5v14l11-7z"/></svg>
        </div>
        <div class="video-title">2.mkv</div>
      </div>
      <!-- Item 5 -->
      <div class="video-item" onclick="window.location.href='mockup.html'">
        <div class="video-thumb">
          <svg style="width:48px;height:48px;fill:#444;" viewBox="0 0 24 24"><path d="M8 5v14l11-7z"/></svg>
        </div>
        <div class="video-title">5.ts</div>
      </div>
    </div>
  </div>
"""
content = content.replace('  <!-- FAB -->', video_view + '\n  <!-- FAB -->')

# 4. Add Quick Setting Modal
quick_setting_modal = """
    <!-- Quick Setting Modal -->
    <div class="modal-card" id="modalQuickSetting" style="max-width: 340px;">
      <div class="modal-title">Quick Setting</div>
      <div class="modal-content" style="padding: 12px 16px; display: flex; flex-direction: column; gap: 16px;">
        
        <div>
          <div style="font-size: 13px; color: #ccc;">media view mode</div>
          <div class="segmented-control">
            <div class="segment">Tree</div>
            <div class="segment">Folder</div>
            <div class="segment active">Videos</div>
          </div>
        </div>
        
        <div>
          <div style="font-size: 13px; color: #ccc;">media layout</div>
          <div class="segmented-control">
            <div class="segment">List</div>
            <div class="segment active">Grid</div>
          </div>
        </div>
        
        <div>
          <div style="font-size: 13px; color: #ccc;">Sort</div>
          <div class="sort-icons">
            <div class="sort-item"><div class="sort-icon active"><svg width="20" height="20" viewBox="0 0 24 24"><path d="M5 4v3h5.5v12h3V7H19V4H5z"/></svg></div><div class="sort-label">Title</div></div>
            <div class="sort-item"><div class="sort-icon"><svg width="20" height="20" viewBox="0 0 24 24"><path d="M11.99 2C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2zM12 20c-4.42 0-8-3.58-8-8s3.58-8 8-8 8 3.58 8 8-3.58 8-8 8zm.5-13H11v6l5.25 3.15.75-1.23-4.5-2.67z"/></svg></div><div class="sort-label">Duration</div></div>
            <div class="sort-item"><div class="sort-icon"><svg width="20" height="20" viewBox="0 0 24 24"><path d="M17 3H5c-1.11 0-2 .9-2 2v14c0 1.1.89 2 2 2h14c1.1 0 2-.9 2-2V7l-4-4zm-5 16c-1.66 0-3-1.34-3-3s1.34-3 3-3 3 1.34 3 3-1.34 3-3 3zm3-10H5V5h10v4z"/></svg></div><div class="sort-label">Date</div></div>
            <div class="sort-item"><div class="sort-icon"><svg width="20" height="20" viewBox="0 0 24 24"><path d="M16 11L9 4l-1.41 1.41L13.17 11H2v2h11.17l-5.58 5.59L9 20l7-7z"/></svg></div><div class="sort-label">Size</div></div>
          </div>
          <div class="segmented-control">
            <div class="segment active">↑ A-Z</div>
            <div class="segment">↓ Z-A</div>
          </div>
        </div>
        
        <div>
          <div style="font-size: 13px; color: #ccc; margin-bottom: 8px;">Fields</div>
          <div style="display: flex; gap: 12px;">
            <div class="checkbox-pill active" onclick="this.classList.toggle('active')">Duration</div>
            <div class="checkbox-pill" onclick="this.classList.toggle('active')">Extension</div>
          </div>
        </div>
        
      </div>
      <div class="modal-actions">
        <button class="modal-btn" onclick="closeModal()">Cancel</button>
        <button class="modal-btn" onclick="closeModal()">Done</button>
      </div>
    </div>
"""
content = content.replace('<!-- Create Folder Modal -->', quick_setting_modal + '\n    <!-- Create Folder Modal -->')

# 5. JavaScript Logic updates
# Change the old WhatsApp Video openPlayerBtn link to instead navigate to the video view
content = content.replace("document.getElementById('openPlayerBtn').addEventListener('click', openPlayer);", "")

js_new = """
  // Folders to Videos View logic
  const viewFolders = document.getElementById('viewFolders');
  const viewVideos = document.getElementById('viewVideos');
  const btnBackToFolders = document.getElementById('btnBackToFolders');
  const appBarTitle = document.getElementById('appBarTitle');
  
  // Re-map folder clicks to open the Videos Grid instead of mockup.html directly
  document.querySelectorAll('.folder-item').forEach(folder => {
    folder.addEventListener('click', (e) => {
      if (selectionMode) {
        // Selection mode logic handled earlier in the script
      } else if (!justLongPressed) {
        // Normal click opens video grid
        viewFolders.style.display = 'none';
        viewVideos.style.display = 'grid'; // .videos-grid is nested inside, but we can set block or grid
        viewVideos.style.display = 'block';
        btnBackToFolders.style.display = 'flex';
        appBarTitle.innerText = folder.querySelector('.folder-name').innerText;
      }
    });
  });
  
  // Back button logic
  btnBackToFolders?.addEventListener('click', () => {
    viewVideos.style.display = 'none';
    viewFolders.style.display = 'grid';
    btnBackToFolders.style.display = 'none';
    appBarTitle.innerText = 'Folders';
  });

  // Quick Setting Modal
  document.getElementById('btnQuickSetting')?.addEventListener('click', () => {
    openModal('modalQuickSetting');
  });
  
  // Toggle segmented controls visually
  document.querySelectorAll('.segment').forEach(seg => {
    seg.addEventListener('click', (e) => {
      const siblings = e.currentTarget.parentElement.querySelectorAll('.segment');
      siblings.forEach(s => s.classList.remove('active'));
      e.currentTarget.classList.add('active');
    });
  });
  
  // Toggle sort icons visually
  document.querySelectorAll('.sort-icon').forEach(icon => {
    icon.addEventListener('click', (e) => {
      const siblings = e.currentTarget.closest('.sort-icons').querySelectorAll('.sort-icon');
      siblings.forEach(s => s.classList.remove('active'));
      e.currentTarget.classList.add('active');
    });
  });
"""
content = content.replace("document.getElementById('fabPlay').addEventListener('click', openPlayer);", "document.getElementById('fabPlay').addEventListener('click', openPlayer);\n" + js_new)

with open('filemanager.html', 'w') as f:
    f.write(content)
