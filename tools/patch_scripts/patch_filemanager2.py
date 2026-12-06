import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# Add Copy To modal HTML
copy_modal = """
    <!-- Copy To Modal -->
    <div class="modal-card" id="modalCopyTo">
      <div class="modal-title">Select Storage</div>
      <div class="modal-content radio-list">
        <div class="radio-item"><div class="radio-circle"></div>Internal Storage</div>
        <div class="radio-item selected"><div class="radio-circle"></div>SD Card</div>
      </div>
      <div class="modal-actions">
        <button class="modal-btn" onclick="closeModal()">CANCEL</button>
        <button class="modal-btn" onclick="closeModal()">NEXT</button>
      </div>
    </div>
"""
content = content.replace('<!-- Delete Modal -->', copy_modal + '\n    <!-- Delete Modal -->')

# Add JS listener for Copy To
content = content.replace("document.getElementById('btnDelete').addEventListener('click', () => openModal('modalDelete'));", 
                          "document.getElementById('btnDelete').addEventListener('click', () => openModal('modalDelete'));\n  document.getElementById('btnCopyTo').addEventListener('click', () => openModal('modalCopyTo'));\n  document.getElementById('btnCutTo').addEventListener('click', () => openModal('modalCopyTo'));")

with open('filemanager.html', 'w') as f:
    f.write(content)
