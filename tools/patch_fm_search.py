import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# 1. Update App Bar CSS to be relative and add Search Overlay CSS
css_search = """
  .app-bar { position: relative; }
  .search-overlay {
    position: absolute; top: 0; left: 0; right: 0; bottom: 0; background: #121212;
    align-items: center; padding: 0 16px; z-index: 50; display: none;
  }
  .search-input {
    flex: 1; background: transparent; border: none; color: #eee; font-size: 16px; outline: none; margin: 0 8px;
  }
  .search-input::placeholder { color: #888; }
"""
content = content.replace('.app-bar {\n    height: 56px;', css_search + '\n  .app-bar {\n    height: 56px;')

# 2. Add Search Overlay HTML inside App Bar
# Find Search Icon ID to bind to it
content = content.replace('<!-- Search -->\n      <div class="icon-btn">', '<!-- Search -->\n      <div class="icon-btn" id="btnSearchOpen">')

search_html = """
    <!-- Search Overlay -->
    <div class="search-overlay" id="searchOverlay">
      <svg id="btnCloseSearch" width="24" height="24" viewBox="0 0 24 24" style="fill: #eee; cursor:pointer;"><path d="M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20v-2z"/></svg>
      <input type="text" class="search-input" id="searchInput" placeholder="Search..." />
      <svg id="btnClearSearch" width="24" height="24" viewBox="0 0 24 24" style="fill: #aaa; cursor:pointer; display:none;"><path d="M19 6.41L17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z"/></svg>
    </div>
"""
content = content.replace('  <!-- App Bar -->\n  <div class="app-bar">', '  <!-- App Bar -->\n  <div class="app-bar">\n' + search_html)


# 3. Add Javascript Logic
js_search = """
  // Search Logic
  const searchOverlay = document.getElementById('searchOverlay');
  const btnSearchOpen = document.getElementById('btnSearchOpen');
  const btnCloseSearch = document.getElementById('btnCloseSearch');
  const btnClearSearch = document.getElementById('btnClearSearch');
  const searchInput = document.getElementById('searchInput');

  btnSearchOpen?.addEventListener('click', () => {
    searchOverlay.style.display = 'flex';
    searchInput.focus();
  });

  const clearAndCloseSearch = () => {
    searchOverlay.style.display = 'none';
    searchInput.value = '';
    searchInput.dispatchEvent(new Event('input')); // trigger reset
  };
  btnCloseSearch?.addEventListener('click', clearAndCloseSearch);
  
  btnClearSearch?.addEventListener('click', () => {
    searchInput.value = '';
    searchInput.focus();
    searchInput.dispatchEvent(new Event('input'));
  });

  searchInput?.addEventListener('input', (e) => {
    const q = e.target.value.toLowerCase();
    btnClearSearch.style.display = q.length > 0 ? 'block' : 'none';
    
    // Check which view is currently active
    if (document.getElementById('viewFolders').style.display !== 'none') {
      document.querySelectorAll('.folder-item').forEach(f => {
        const text = f.querySelector('.folder-name').innerText.toLowerCase();
        f.style.display = text.includes(q) ? 'flex' : 'none';
      });
    } else {
      document.querySelectorAll('.video-item').forEach(v => {
        const text = v.querySelector('.video-title').innerText.toLowerCase();
        v.style.display = text.includes(q) ? 'flex' : 'none';
      });
    }
  });
"""
content = content.replace('// Search Logic', js_search + '\n  // Search Logic (Original comment)')
if '// Search Logic (Original comment)' not in content:
    # If the comment wasn't there, just prepend it to Quick Setting Modal
    content = content.replace('  // Quick Setting Modal', js_search + '\n  // Quick Setting Modal')

with open('filemanager.html', 'w') as f:
    f.write(content)
