import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# 1. Add IDs to the SVGs
content = re.sub(r'<svg (style="[^"]*") title="Show Hidden"', r'<svg id="btnShowHidden" \1 title="Show Hidden"', content)
content = re.sub(r'<svg (style="[^"]*") title="Add Folder"', r'<svg id="btnAddFolder" \1 title="Add Folder"', content)

# 2. Inject hidden file
hidden_file_html = """        <div class="hidden-file" style="display:none; align-items:center; gap:16px; cursor:pointer; opacity: 0.6; margin-top: 8px;">
          <svg style="width:24px;height:24px;fill:#888;" viewBox="0 0 24 24"><path d="M14 2H6c-1.1 0-1.99.9-1.99 2L4 20c0 1.1.89 2 1.99 2H18c1.1 0 2-.9 2-2V8l-6-6zm2 16H8v-2h8v2zm0-4H8v-2h8v2zm-3-5V3.5L18.5 9H13z"/></svg>
          <div style="font-size:15px; color:#eee;">.trashed_video.mp4 <span style="display:block; font-size:11px; color:#888; margin-top:2px;">12.4 mb</span></div>
        </div>
      </div>
      
      <div style="display:flex; justify-content:flex-end"""

content = re.sub(r'        </div>\n      </div>\n      \n      <div style="display:flex; justify-content:flex-end', hidden_file_html, content)

# 3. Add Create Folder Modal
create_modal = """    <!-- Create Folder Modal -->
    <div class="modal-card" id="modalCreateFolder">
      <div class="modal-title">Create Folder</div>
      <div class="modal-content">
        <input type="text" class="text-input" placeholder="New folder name" autofocus />
      </div>
      <div class="modal-actions">
        <button class="modal-btn" onclick="openModal('modalSelectFolder')">CANCEL</button>
        <button class="modal-btn" onclick="openModal('modalSelectFolder')">CREATE</button>
      </div>
    </div>
"""
if 'id="modalCreateFolder"' not in content:
    content = content.replace('<!-- Mark As Modal -->', create_modal + '<!-- Mark As Modal -->')

# 4. Add JS logic
js = """
  // Add Folder / Show Hidden logic
  document.getElementById('btnAddFolder')?.addEventListener('click', () => {
    openModal('modalCreateFolder');
  });
  
  let showHidden = false;
  document.getElementById('btnShowHidden')?.addEventListener('click', (e) => {
    showHidden = !showHidden;
    const hiddenFiles = document.querySelectorAll('.hidden-file');
    hiddenFiles.forEach(f => f.style.display = showHidden ? 'flex' : 'none');
    e.currentTarget.style.fill = showHidden ? '#88A9C3' : '#aaa';
  });
</script>
"""
if 'btnAddFolder' not in content[content.rfind('<script>'):]:
    content = content.replace('</script>', js)

with open('filemanager.html', 'w') as f:
    f.write(content)
