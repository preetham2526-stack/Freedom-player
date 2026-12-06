import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# 1. Inject Styles for Ribbon and Modals
styles = """
  /* --- SELECTION & RIBBON --- */
  .folder-item.selected { background: rgba(136, 169, 195, 0.2); border: 1px solid #88A9C3; }
  .folder-item.selected .folder-icon { fill: #A5C8E4; }
  
  .bottom-ribbon {
    position: absolute; bottom: 0; left: 0; right: 0; height: 56px; background: #1F1F1F;
    border-top: 1px solid #333; display: flex; align-items: center; justify-content: space-around;
    transform: translateY(100%); transition: transform 0.3s cubic-bezier(0.4, 0, 0.2, 1);
    z-index: 100; box-shadow: 0 -4px 10px rgba(0,0,0,0.5);
  }
  .bottom-ribbon.active { transform: translateY(0); }
  
  .ribbon-btn {
    width: 48px; height: 48px; display: flex; align-items: center; justify-content: center;
    border-radius: 50%; cursor: pointer; fill: #eee; transition: background 0.2s;
  }
  .ribbon-btn:hover { background: rgba(255,255,255,0.1); }
  .ribbon-btn svg { width: 22px; height: 22px; }

  /* --- MODALS --- */
  .modal-overlay {
    position: absolute; top: 0; left: 0; right: 0; bottom: 0; background: rgba(0,0,0,0.6);
    z-index: 200; display: none; align-items: center; justify-content: center;
    opacity: 0; transition: opacity 0.2s;
  }
  .modal-overlay.open { display: flex; opacity: 1; }
  
  .modal-card {
    background: #1E1E1E; border-radius: 12px; width: 85%; max-width: 320px;
    box-shadow: 0 10px 30px rgba(0,0,0,0.8); overflow: hidden;
    display: none; flex-direction: column;
  }
  .modal-card.active { display: flex; }
  
  .modal-title { padding: 16px; font-size: 16px; font-weight: 500; border-bottom: 1px solid #333; }
  .modal-content { padding: 16px; font-size: 14px; color: #ccc; line-height: 1.4; }
  .modal-actions {
    display: flex; justify-content: flex-end; padding: 8px 16px 16px; gap: 8px;
  }
  .modal-btn {
    padding: 8px 16px; border-radius: 20px; font-size: 14px; font-weight: 500;
    cursor: pointer; background: transparent; color: #88A9C3; border: none; outline: none;
  }
  .modal-btn:hover { background: rgba(136, 169, 195, 0.1); }
  
  /* Modal Specifics */
  .radio-list { display: flex; flex-direction: column; gap: 12px; }
  .radio-item { display: flex; align-items: center; gap: 12px; cursor: pointer; color: #eee; }
  .radio-circle { width: 16px; height: 16px; border: 2px solid #888; border-radius: 50%; display: flex; align-items: center; justify-content: center; }
  .radio-item.selected .radio-circle { border-color: #88A9C3; }
  .radio-item.selected .radio-circle::after { content: ''; width: 8px; height: 8px; background: #88A9C3; border-radius: 50%; }
  
  .text-input {
    width: 100%; background: transparent; border: none; border-bottom: 2px solid #88A9C3;
    color: white; font-size: 16px; padding: 4px 0; outline: none; font-family: inherit;
  }
"""
content = content.replace('/* Scrollbar hiding */', styles + '\n  /* Scrollbar hiding */')


# 2. Inject Ribbon and Modals HTML before </div> <!-- End phone-screen -->
html_to_inject = """
  <!-- BOTTOM RIBBON MENU -->
  <div class="bottom-ribbon" id="bottomRibbon">
    <!-- Select All -->
    <div class="ribbon-btn" id="btnSelectAll"><svg viewBox="0 0 24 24"><path d="M9 16.2L4.8 12l-1.4 1.4L9 19 21 7l-1.4-1.4L9 16.2z"/></svg></div>
    <!-- Mark As (Label arrow) -->
    <div class="ribbon-btn" id="btnMarkAs"><svg viewBox="0 0 24 24"><path d="M21 12l-4.37 6.16c-.37.52-.98.84-1.63.84h-12c-1.1 0-2-.9-2-2V7c0-1.1.9-2 2-2h12c.65 0 1.26.31 1.63.84L21 12zm-6 0l2.84-4H5v8h12.16L15 12z"/></svg></div>
    <!-- Rename (Pencil) -->
    <div class="ribbon-btn" id="btnRename"><svg viewBox="0 0 24 24"><path d="M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04c.39-.39.39-1.02 0-1.41l-2.34-2.34c-.39-.39-1.02-.39-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z"/></svg></div>
    <!-- Delete (Trash) -->
    <div class="ribbon-btn" id="btnDelete"><svg viewBox="0 0 24 24"><path d="M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z"/></svg></div>
    <!-- Copy To -->
    <div class="ribbon-btn" id="btnCopyTo"><svg viewBox="0 0 24 24"><path d="M16 1H4c-1.1 0-2 .9-2 2v14h2V3h12V1zm3 4H8c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h11c1.1 0 2-.9 2-2V7c0-1.1-.9-2-2-2zm0 16H8V7h11v14z"/></svg></div>
    <!-- Cut To (Scissors) -->
    <div class="ribbon-btn" id="btnCutTo"><svg viewBox="0 0 24 24"><path d="M9.64 7.64c.23-.5.36-1.05.36-1.64 0-2.21-1.79-4-4-4S2 3.79 2 6s1.79 4 4 4c.59 0 1.14-.13 1.64-.36L10 12l-2.36 2.36C7.14 14.13 6.59 14 6 14c-2.21 0-4 1.79-4 4s1.79 4 4 4 4-1.79 4-4c0-.59-.13-1.14-.36-1.64L12 14l7 7h3v-1L9.64 7.64zM6 8c-1.1 0-2-.89-2-2s.9-2 2-2 2 .89 2 2-.89 2-2 2zm0 12c-1.1 0-2-.89-2-2s.9-2 2-2 2 .89 2 2-.89 2-2 2zm6-7.5c-.28 0-.5-.22-.5-.5s.22-.5.5-.5.5.22.5.5-.22.5-.5.5zM19 3l-6 6 2 2 7-7V3z"/></svg></div>
    <!-- Share -->
    <div class="ribbon-btn" id="btnShare"><svg viewBox="0 0 24 24"><path d="M18 16.08c-.76 0-1.44.3-1.96.77L8.91 12.7c.05-.23.09-.46.09-.7s-.04-.47-.09-.7l7.05-4.11c.54.5 1.25.81 2.04.81 1.66 0 3-1.34 3-3s-1.34-3-3-3-3 1.34-3 3c0 .24.04.47.09.7L8.04 9.81C7.5 9.31 6.79 9 6 9c-1.66 0-3 1.34-3 3s1.34 3 3 3c.79 0 1.5-.31 2.04-.81l7.12 4.16c-.05.21-.08.43-.08.65 0 1.61 1.31 2.92 2.92 2.92 1.61 0 2.92-1.31 2.92-2.92s-1.31-2.92-2.92-2.92z"/></svg></div>
  </div>

  <!-- MODALS -->
  <div class="modal-overlay" id="modalOverlay">
    
    <!-- Mark As Modal -->
    <div class="modal-card" id="modalMarkAs">
      <div class="modal-title">Mark As</div>
      <div class="modal-content radio-list">
        <div class="radio-item"><div class="radio-circle"></div>Last Played</div>
        <div class="radio-item selected"><div class="radio-circle"></div>New</div>
        <div class="radio-item"><div class="radio-circle"></div>Finished</div>
        <div class="radio-item"><div class="radio-circle"></div>None</div>
      </div>
      <div class="modal-actions">
        <button class="modal-btn" onclick="closeModal()">CANCEL</button>
        <button class="modal-btn" onclick="closeModal()">OK</button>
      </div>
    </div>
    
    <!-- Rename Modal -->
    <div class="modal-card" id="modalRename">
      <div class="modal-title">Rename to</div>
      <div class="modal-content">
        <input type="text" class="text-input" value="WhatsApp Video_" />
      </div>
      <div class="modal-actions">
        <button class="modal-btn" onclick="closeModal()">CANCEL</button>
        <button class="modal-btn" onclick="closeModal()">OK</button>
      </div>
    </div>
    
    <!-- Delete Modal -->
    <div class="modal-card" id="modalDelete">
      <div class="modal-title">Delete</div>
      <div class="modal-content">
        All videos in the selected folder(s) will be deleted permanently.
      </div>
      <div class="modal-actions">
        <button class="modal-btn" onclick="closeModal()">CANCEL</button>
        <button class="modal-btn" style="color: #E53935;" onclick="closeModal()">DELETE</button>
      </div>
    </div>
    
  </div>
"""
content = content.replace('</div>\n\n<script>', html_to_inject + '\n</div>\n\n<script>')

# 3. Inject JavaScript logic
js_logic = """
  let selectionMode = false;
  let pressTimer;
  
  const folders = document.querySelectorAll('.folder-item');
  const ribbon = document.getElementById('bottomRibbon');
  const fab = document.getElementById('fabPlay');
  
  function toggleSelectionMode(state) {
    selectionMode = state;
    if (state) {
      ribbon.classList.add('active');
      fab.style.transform = 'scale(0)'; // hide FAB when ribbon is up
    } else {
      ribbon.classList.remove('active');
      fab.style.transform = 'scale(1)';
      folders.forEach(f => f.classList.remove('selected'));
    }
  }

  folders.forEach(folder => {
    folder.addEventListener('mousedown', () => {
      pressTimer = setTimeout(() => {
        toggleSelectionMode(true);
        folder.classList.add('selected');
      }, 500); // 500ms long press
    });
    folder.addEventListener('touchstart', () => {
      pressTimer = setTimeout(() => {
        toggleSelectionMode(true);
        folder.classList.add('selected');
      }, 500);
    }, {passive: true});
    
    const cancelPress = () => clearTimeout(pressTimer);
    folder.addEventListener('mouseup', cancelPress);
    folder.addEventListener('mouseleave', cancelPress);
    folder.addEventListener('touchend', cancelPress);
    folder.addEventListener('touchcancel', cancelPress);
    folder.addEventListener('touchmove', cancelPress, {passive: true});
    
    // Normal click logic
    folder.addEventListener('click', (e) => {
      if (selectionMode) {
        e.preventDefault();
        e.stopPropagation();
        folder.classList.toggle('selected');
        // If no folders selected, exit selection mode
        if (!document.querySelector('.folder-item.selected')) {
          toggleSelectionMode(false);
        }
      } else {
        // Normal click opens player (already handled via id="openPlayerBtn" on WhatsApp Video, but we can make it global if we want)
      }
    });
  });

  // Modal Logic
  const overlay = document.getElementById('modalOverlay');
  const cards = document.querySelectorAll('.modal-card');
  
  function openModal(id) {
    cards.forEach(c => c.classList.remove('active'));
    const target = document.getElementById(id);
    if(target) {
      target.classList.add('active');
      overlay.classList.add('open');
    }
  }
  window.closeModal = () => { overlay.classList.remove('open'); };
  
  document.getElementById('btnMarkAs').addEventListener('click', () => openModal('modalMarkAs'));
  document.getElementById('btnRename').addEventListener('click', () => openModal('modalRename'));
  document.getElementById('btnDelete').addEventListener('click', () => openModal('modalDelete'));
  
  // Close selection mode if clicking empty space in content
  document.querySelector('.content').addEventListener('click', (e) => {
    if (selectionMode && e.target === document.querySelector('.content')) {
      toggleSelectionMode(false);
    }
  });
"""
content = content.replace('// Link to Video Player', js_logic + '\n  // Link to Video Player')

with open('filemanager.html', 'w') as f:
    f.write(content)
