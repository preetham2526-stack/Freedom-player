import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# 1. Fix CSS for uniform card sizes and proper text ellipsis
css_fixes = """
  /* Uniform card sizes */
  .videos-grid { grid-auto-rows: min-content; align-items: start; }
  .video-title-row { width: 100%; min-width: 0; align-items: center; }
  .video-title { flex: 1; min-width: 0; /* Critical for ellipsis in flex child */ }
  .folder-item { height: 100%; justify-content: flex-start; } /* Make folders stretch uniformly */
"""
content = content.replace('.videos-grid {', css_fixes + '\n  .videos-grid {')

# 2. Add Properties to Ribbon
properties_btn = """<!-- Properties -->
    <div class="ribbon-btn" id="btnProperties"><svg viewBox="0 0 24 24"><path d="M11 7h2v2h-2zm0 4h2v6h-2zm1-9C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8z"/></svg></div>"""

content = content.replace('<!-- Share -->', properties_btn + '\n    <!-- Share -->')

# 3. Add Properties Modal
properties_modal = """
    <!-- Properties Modal -->
    <div class="modal-card" id="modalProperties">
      <div class="modal-title">Properties</div>
      <div class="modal-content" style="font-size: 14px; color: #eee; line-height: 1.8;">
        <strong style="color:#88A9C3;">Name:</strong> selected_file.mp4<br>
        <strong style="color:#88A9C3;">Size:</strong> 128.5 MB<br>
        <strong style="color:#88A9C3;">Date:</strong> 23 Aug 2026<br>
        <strong style="color:#88A9C3;">Path:</strong> Internal/Camera/selected_file.mp4<br>
        <strong style="color:#88A9C3;">Resolution:</strong> 1920x1080
      </div>
      <div class="modal-actions">
        <button class="modal-btn" onclick="closeModal()">OK</button>
      </div>
    </div>
"""
content = content.replace('<!-- Delete Modal -->', properties_modal + '\n    <!-- Delete Modal -->')

# 4. Bind Properties button
content = content.replace("document.getElementById('btnDelete').addEventListener('click', () => openModal('modalDelete'));",
                          "document.getElementById('btnDelete').addEventListener('click', () => openModal('modalDelete'));\n  document.getElementById('btnProperties').addEventListener('click', () => openModal('modalProperties'));")

# 5. Add Long Press logic to Videos
long_press_js = """
  document.querySelectorAll('.video-item').forEach(video => {
    video.addEventListener('mousedown', () => {
      pressTimer = setTimeout(() => {
        justLongPressed = true;
        toggleSelectionMode(true);
        video.classList.add('selected');
      }, 500);
    });
    video.addEventListener('touchstart', () => {
      pressTimer = setTimeout(() => {
        justLongPressed = true;
        toggleSelectionMode(true);
        video.classList.add('selected');
      }, 500);
    }, {passive: true});
    
    const cancelPress = () => clearTimeout(pressTimer);
    video.addEventListener('mouseup', cancelPress);
    video.addEventListener('mouseleave', cancelPress);
    video.addEventListener('touchend', cancelPress);
    video.addEventListener('touchcancel', cancelPress);
    video.addEventListener('touchmove', cancelPress, {passive: true});
  });
"""
content = content.replace('// Extend selection logic to video items so we can select/deselect them', long_press_js + '\n  // Extend selection logic to video items so we can select/deselect them')

with open('filemanager.html', 'w') as f:
    f.write(content)
