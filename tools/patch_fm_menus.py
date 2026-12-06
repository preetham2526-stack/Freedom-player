import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# 1. Inject CSS for Drawer and Dropdown
css_to_inject = """
  /* --- DRAWER --- */
  .drawer-overlay {
    position: absolute; top: 0; left: 0; right: 0; bottom: 0; background: rgba(0,0,0,0.5);
    z-index: 300; opacity: 0; pointer-events: none; transition: opacity 0.3s;
  }
  .drawer-overlay.open { opacity: 1; pointer-events: auto; }
  
  .drawer {
    position: absolute; top: 0; left: 0; bottom: 0; width: 75%; max-width: 300px;
    background: #1E1E1E; z-index: 310; transform: translateX(-100%);
    transition: transform 0.3s cubic-bezier(0.4, 0, 0.2, 1);
    display: flex; flex-direction: column; box-shadow: 4px 0 16px rgba(0,0,0,0.5);
  }
  .drawer.open { transform: translateX(0); }
  
  .drawer-header { padding: 24px 16px 16px; font-size: 20px; font-weight: 500; border-bottom: 1px solid #333; }
  .drawer-content { flex: 1; overflow-y: auto; padding: 8px 0; }
  .drawer-item {
    padding: 12px 16px; font-size: 15px; color: #eee; display: flex; align-items: center; cursor: pointer;
    border-radius: 20px; margin: 4px 8px; /* pill shape feeling */
  }
  .drawer-item:hover { background: rgba(255,255,255,0.05); }
  .drawer-footer { border-top: 1px solid #333; padding: 8px 0; }
  
  .toggle-switch {
    width: 36px; height: 20px; background: #555; border-radius: 10px; position: relative; cursor: pointer; transition: background 0.3s;
  }
  .toggle-switch.active { background: #88A9C3; }
  .toggle-switch .toggle-knob {
    width: 16px; height: 16px; background: white; border-radius: 50%;
    position: absolute; top: 2px; left: 2px; transition: transform 0.3s;
  }
  .toggle-switch.active .toggle-knob { transform: translateX(16px); }

  /* --- DROPDOWN --- */
  .dropdown-menu {
    position: absolute; top: 56px; right: 16px; background: #2A2A2A; border-radius: 8px;
    box-shadow: 0 4px 12px rgba(0,0,0,0.5); min-width: 150px; z-index: 250;
    display: none; flex-direction: column; padding: 8px 0;
  }
  .dropdown-menu.open { display: flex; }
  .dropdown-item {
    padding: 12px 16px; font-size: 15px; color: #eee; cursor: pointer;
  }
  .dropdown-item:hover { background: rgba(255,255,255,0.05); }
"""
content = content.replace('/* --- SELECTION & RIBBON --- */', css_to_inject + '\n  /* --- SELECTION & RIBBON --- */')

# 2. Add IDs to hamburger and 3-dot icons
content = content.replace('<svg class="icon" viewBox="0 0 24 24"><path d="M3 18h18v-2H3v2zm0-5h18v-2H3v2zm0-7v2h18V6H3z"/></svg>', 
                          '<svg id="btnHamburger" class="icon" viewBox="0 0 24 24"><path d="M3 18h18v-2H3v2zm0-5h18v-2H3v2zm0-7v2h18V6H3z"/></svg>')
content = content.replace('<svg class="icon" viewBox="0 0 24 24"><path d="M12 8c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm0 2c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2zm0 6c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2z"/></svg>',
                          '<svg id="btnThreeDot" class="icon" viewBox="0 0 24 24"><path d="M12 8c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm0 2c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2zm0 6c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2z"/></svg>')

# 3. Inject HTML components (Drawer, Dropdown, Modal) just inside phone-screen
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
content = content.replace('  <!-- TOP APP BAR -->', html_components + '\n  <!-- TOP APP BAR -->')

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

# 4. JavaScript Logic
js_logic = """
  // Drawer Logic
  const btnHamburger = document.getElementById('btnHamburger');
  const drawer = document.getElementById('sideDrawer');
  const drawerOverlay = document.getElementById('drawerOverlay');
  
  btnHamburger?.addEventListener('click', () => {
    drawer.classList.add('open');
    drawerOverlay.classList.add('open');
  });
  drawerOverlay?.addEventListener('click', () => {
    drawer.classList.remove('open');
    drawerOverlay.classList.remove('open');
  });

  // Dropdown Logic
  const btnThreeDot = document.getElementById('btnThreeDot');
  const threeDotMenu = document.getElementById('threeDotMenu');
  
  btnThreeDot?.addEventListener('click', (e) => {
    e.stopPropagation();
    threeDotMenu.classList.toggle('open');
  });
  
  // Close dropdown when clicking anywhere else
  document.addEventListener('click', (e) => {
    if (threeDotMenu && !threeDotMenu.contains(e.target) && e.target !== btnThreeDot) {
      threeDotMenu.classList.remove('open');
    }
  });

  // View Mode Logic
  document.getElementById('btnViewMode')?.addEventListener('click', () => {
    threeDotMenu.classList.remove('open');
    openModal('modalViewMode');
  });
"""
content = content.replace('// Link to Video Player', js_logic + '\n  // Link to Video Player')


with open('filemanager.html', 'w') as f:
    f.write(content)
