import re

with open('filemanager.html', 'r') as f:
    content = f.read()

html_components = """
  <!-- Navigation Drawer -->
  <div class="drawer-overlay" id="drawerOverlay"></div>
  <div class="drawer" id="sideDrawer">
    <div class="drawer-header">Freedom Player</div>
    <div class="drawer-content">
      <div class="drawer-item">App Theme</div>
      <div class="drawer-item">Equivalizer</div>
      <div class="drawer-item">Local network</div>
      <div class="drawer-item">Player Setting</div>
      <div class="drawer-item">Help document</div>
      <div class="drawer-item" style="justify-content: space-between;">
        Fcast
        <div class="toggle-switch" onclick="this.classList.toggle('active')"><div class="toggle-knob"></div></div>
      </div>
    </div>
    <div class="drawer-footer">
      <div class="drawer-item" style="justify-content: space-between; font-size: 14px; margin-bottom: 8px;">
        <div style="line-height: 1.2;">Privacy / Local<br>Switch</div>
        <div class="toggle-switch active" onclick="this.classList.toggle('active')"><div class="toggle-knob"></div></div>
      </div>
    </div>
  </div>

  <!-- Three Dot Dropdown -->
  <div class="dropdown-menu" id="threeDotMenu">
    <div class="dropdown-item">Refresh</div>
    <div class="dropdown-item" id="btnViewMode">View mode</div>
    <div class="dropdown-item">Selection</div>
  </div>
"""

# Inject before App Bar
content = content.replace('  <!-- App Bar -->', html_components + '\n  <!-- App Bar -->')

# Add the View Mode modal to the modal overlay
view_mode_modal = """
    <!-- View Mode Modal -->
    <div class="modal-card" id="modalViewMode">
      <div class="modal-title">View mode</div>
      <div class="modal-content radio-list">
        <div class="radio-item selected"><div class="radio-circle"></div>Sort by</div>
        <div class="radio-item"><div class="radio-circle"></div>Grid / List</div>
        <div class="radio-item"><div class="radio-circle"></div>File / Folder</div>
      </div>
      <div class="modal-actions">
        <button class="modal-btn" onclick="closeModal()">CANCEL</button>
        <button class="modal-btn" onclick="closeModal()">OK</button>
      </div>
    </div>
"""
content = content.replace('<!-- Mark As Modal -->', view_mode_modal + '\n    <!-- Mark As Modal -->')

with open('filemanager.html', 'w') as f:
    f.write(content)
