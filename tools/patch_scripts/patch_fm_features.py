import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# 1. Add the Select Folder Modal HTML
select_folder_modal = """
    <!-- Select Folder (Copy/Cut Target) Modal -->
    <div class="modal-card" id="modalSelectFolder">
      <div class="modal-title" style="display:flex; justify-content:space-between; align-items:center;">
        <div>Select folder</div>
        <div style="font-size:12px; color:#888;">SD Card &gt; videos</div>
      </div>
      <div class="modal-content" style="display:flex; flex-direction:column; gap:16px;">
        <div style="display:flex; align-items:center; gap:16px; cursor:pointer;">
          <svg style="width:24px;height:24px;fill:#88A9C3;" viewBox="0 0 24 24"><path d="M10 4H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2h-8l-2-2z"/></svg>
          <div style="font-size:15px; color:#eee;">Movies</div>
        </div>
        <div style="display:flex; align-items:center; gap:16px; cursor:pointer;">
          <svg style="width:24px;height:24px;fill:#666;" viewBox="0 0 24 24"><path d="M14 2H6c-1.1 0-1.99.9-1.99 2L4 20c0 1.1.89 2 1.99 2H18c1.1 0 2-.9 2-2V8l-6-6zm2 16H8v-2h8v2zm0-4H8v-2h8v2zm-3-5V3.5L18.5 9H13z"/></svg>
          <div style="font-size:15px; color:#eee;">Jail 1.mp4 <span style="display:block; font-size:11px; color:#888; margin-top:2px;">254.5 mb</span></div>
        </div>
      </div>
      
      <div style="display:flex; justify-content:flex-end; padding:0 16px; gap:16px;">
        <svg style="width:20px;height:20px;fill:#aaa;cursor:pointer;" title="Show Hidden" viewBox="0 0 24 24"><path d="M12 4.5C7 4.5 2.73 7.61 1 12c1.73 4.39 6 7.5 11 7.5s9.27-3.11 11-7.5c-1.73-4.39-6-7.5-11-7.5zM12 17c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5zm0-8c-1.66 0-3 1.34-3 3s1.34 3 3 3 3-1.34 3-3-1.34-3-3-3z"/></svg>
        <svg style="width:20px;height:20px;fill:#aaa;cursor:pointer;" title="Add Folder" viewBox="0 0 24 24"><path d="M20 6h-8l-2-2H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2zm-1 8h-3v3h-2v-3h-3v-2h3V9h2v3h3v2z"/></svg>
      </div>
      
      <div class="modal-actions">
        <button class="modal-btn" onclick="closeModal()">CANCEL</button>
        <button class="modal-btn" onclick="closeModal()">OK</button>
      </div>
    </div>
"""

content = content.replace('<!-- Copy To Modal -->', select_folder_modal + '\n    <!-- Copy To Modal -->')

# Change "NEXT" button on Copy To modal to open the Select Folder modal
find_next_btn = '<button class="modal-btn" onclick="closeModal()">NEXT</button>'
replace_next_btn = '<button class="modal-btn" onclick="openModal(\'modalSelectFolder\')">NEXT</button>'
content = content.replace(find_next_btn, replace_next_btn)

# 2. Add JavaScript Logic for Select All and Share
js_features = """
  // Select All logic
  document.getElementById('btnSelectAll').addEventListener('click', () => {
    folders.forEach(f => f.classList.add('selected'));
  });
  
  // Share logic
  document.getElementById('btnShare').addEventListener('click', () => {
    if (navigator.share) {
      navigator.share({
        title: 'Freedom Player',
        text: 'Sharing these files from Freedom Player...',
      }).catch(console.error);
    } else {
      alert("Opening System Share Dialog...");
    }
  });
"""

content = content.replace("document.getElementById('btnDelete').addEventListener('click', () => openModal('modalDelete'));", 
                          "document.getElementById('btnDelete').addEventListener('click', () => openModal('modalDelete'));\n" + js_features)

# Add visual selection logic to the radio list so users can actually click Internal / SD Card
js_radios = """
  document.querySelectorAll('.radio-item').forEach(item => {
    item.addEventListener('click', (e) => {
      // Find siblings and remove selected
      const siblings = e.currentTarget.parentElement.querySelectorAll('.radio-item');
      siblings.forEach(s => s.classList.remove('selected'));
      e.currentTarget.classList.add('selected');
    });
  });
"""
content = content.replace("window.closeModal = () => { overlay.classList.remove('open'); };", "window.closeModal = () => { overlay.classList.remove('open'); };\n" + js_radios)

with open('filemanager.html', 'w') as f:
    f.write(content)
