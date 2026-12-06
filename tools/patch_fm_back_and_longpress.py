import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# 1. State preservation using URL hash
hash_load_js = """
  // On load, restore state from hash
  const hash = window.location.hash;
  if (hash && hash.length > 1) {
    const folderName = decodeURIComponent(hash.substring(1));
    document.getElementById('viewFolders').style.display = 'none';
    document.getElementById('viewVideos').style.display = 'block';
    document.getElementById('btnBackToFolders').style.display = 'flex';
    document.getElementById('appBarTitle').innerText = folderName;
  }
"""
content = content.replace('  // Search Logic', hash_load_js + '\n  // Search Logic')

folder_click_js = """      } else {
        // Normal click opens video grid
        const folderName = folder.querySelector('.folder-name').innerText;
        window.history.pushState(null, '', '#' + encodeURIComponent(folderName));
        document.getElementById('viewFolders').style.display = 'none';
        document.getElementById('viewVideos').style.display = 'block';
        document.getElementById('btnBackToFolders').style.display = 'flex';
        document.getElementById('appBarTitle').innerText = folderName;
      }"""
content = re.sub(r'\} else \{\s*// Normal click opens video grid\s*document\.getElementById\(\'viewFolders\'\)\.style\.display = \'none\';.*?\}', folder_click_js, content, flags=re.DOTALL)

back_btn_js = """  // Back button logic
  btnBackToFolders?.addEventListener('click', () => {
    window.history.pushState(null, '', window.location.pathname);
    viewVideos.style.display = 'none';
    viewFolders.style.display = 'grid';
    btnBackToFolders.style.display = 'none';
    appBarTitle.innerText = 'Folders';
  });"""
content = re.sub(r'// Back button logic\s*btnBackToFolders\?\.addEventListener.*?\}\);', back_btn_js, content, flags=re.DOTALL)


# 2. Bulletproof Long Press using Native ContextMenu Event
# For Folders
folder_context_js = """  folders.forEach(folder => {
    // Native long press
    folder.addEventListener('contextmenu', (e) => {
      e.preventDefault();
      if (!selectionMode) {
        justLongPressed = true;
        toggleSelectionMode(true);
        folder.classList.add('selected');
      }
    });
"""
content = content.replace('  folders.forEach(folder => {\n    folder.addEventListener(\'mousedown\'', folder_context_js + '    folder.addEventListener(\'mousedown\'')

# For Videos
video_context_js = """  document.querySelectorAll('.video-item').forEach(video => {
    // Native long press
    video.addEventListener('contextmenu', (e) => {
      e.preventDefault();
      if (!selectionMode) {
        justLongPressed = true;
        toggleSelectionMode(true);
        video.classList.add('selected');
      }
    });
"""
content = content.replace('  document.querySelectorAll(\'.video-item\').forEach(video => {\n    video.addEventListener(\'mousedown\'', video_context_js + '    video.addEventListener(\'mousedown\'')


with open('filemanager.html', 'w') as f:
    f.write(content)
