import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# Fix 1: The Long Press immediate exit bug
find_js = """  let selectionMode = false;
  let pressTimer;"""
  
replace_js = """  let selectionMode = false;
  let pressTimer;
  let justLongPressed = false;"""

content = content.replace(find_js, replace_js)

find_timer = """      pressTimer = setTimeout(() => {
        toggleSelectionMode(true);
        folder.classList.add('selected');
      }, 500);"""
      
replace_timer = """      pressTimer = setTimeout(() => {
        justLongPressed = true;
        toggleSelectionMode(true);
        folder.classList.add('selected');
      }, 500);"""

content = content.replace(find_timer, replace_timer)

find_click = """    // Normal click logic
    folder.addEventListener('click', (e) => {"""
    
replace_click = """    // Normal click logic
    folder.addEventListener('click', (e) => {
      if (justLongPressed) {
        justLongPressed = false;
        e.preventDefault(); e.stopPropagation();
        return;
      }"""

content = content.replace(find_click, replace_click)


# Fix 2: Bottom Navigation Bar
# Add CSS
nav_css = """
  /* --- SYSTEM NAV BAR --- */
  .system-nav {
    height: 48px; background: #000; display: flex; align-items: center; justify-content: space-around;
    border-top: 1px solid #222; padding: 0 48px; z-index: 50; flex-shrink: 0;
  }
  .nav-icon { fill: #888; width: 16px; height: 16px; cursor: pointer; transition: fill 0.2s; }
  .nav-icon:hover { fill: #fff; }
  
  .bottom-ribbon {
    position: absolute; bottom: 48px; left: 0; right: 0; height: 56px; background: #1F1F1F;
    border-top: 1px solid #333; display: flex; align-items: center; justify-content: space-around;
    transform: translateY(110px); transition: transform 0.3s cubic-bezier(0.4, 0, 0.2, 1);
    z-index: 100; box-shadow: 0 -4px 10px rgba(0,0,0,0.5);
  }
"""
content = content.replace("""  .bottom-ribbon {
    position: absolute; bottom: 0; left: 0; right: 0; height: 56px; background: #1F1F1F;
    border-top: 1px solid #333; display: flex; align-items: center; justify-content: space-around;
    transform: translateY(100%); transition: transform 0.3s cubic-bezier(0.4, 0, 0.2, 1);
    z-index: 100; box-shadow: 0 -4px 10px rgba(0,0,0,0.5);
  }""", nav_css)

content = content.replace("bottom: 24px;", "bottom: 72px;") # Move FAB up to account for sys nav

# Add HTML right before end of phone-screen
nav_html = """
  <!-- System Nav Bar -->
  <div class="system-nav">
    <svg class="nav-icon" viewBox="0 0 24 24"><path d="M15 4l-10 8 10 8z"/></svg> <!-- Back -->
    <svg class="nav-icon" viewBox="0 0 24 24"><circle cx="12" cy="12" r="8"/></svg> <!-- Home -->
    <svg class="nav-icon" viewBox="0 0 24 24"><rect x="4" y="4" width="16" height="16" rx="2"/></svg> <!-- Recents -->
  </div>
</div>
"""
content = content.replace('</div>\n\n<script>', nav_html + '\n<script>')

with open('filemanager.html', 'w') as f:
    f.write(content)
