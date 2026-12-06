import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Inject a debug text box in the top left
debug_html = """
  <div id="debug-box" style="position: absolute; top: 10px; left: 10px; background: rgba(255,0,0,0.8); color: white; padding: 4px 8px; font-size: 12px; z-index: 9999; pointer-events: none;">DEBUG</div>
"""
content = content.replace('<body>', '<body>\n' + debug_html)

# 2. Update handlePlayerPointerDown to log to debug box
find_down = """    const rect = playerContainer.getBoundingClientRect();
    if (clientX > rect.left + rect.width / 2) {"""
    
replace_down = """    const rect = playerContainer.getBoundingClientRect();
    const rightThreshold = rect.left + rect.width / 2;
    document.getElementById('debug-box').innerText = `Down at ${Math.round(clientX)}, Threshold: ${Math.round(rightThreshold)}`;
    if (clientX > rightThreshold) {"""
content = content.replace(find_down, replace_down)

# 3. Log timer clear events
find_clear1 = """      hasMovedThreshold = true;
      clearTimeout(speedTimer);"""
replace_clear1 = """      hasMovedThreshold = true;
      document.getElementById('debug-box').innerText += ' | MouseMove Cleared';
      clearTimeout(speedTimer);"""
content = content.replace(find_clear1, replace_clear1)

find_clear2 = """      if (Math.abs(clientX - startX) > 10 || Math.abs(clientY - startY) > 10) {
        clearTimeout(speedTimer);
      }"""
replace_clear2 = """      if (Math.abs(clientX - startX) > 10 || Math.abs(clientY - startY) > 10) {
        document.getElementById('debug-box').innerText += ' | TouchMove Cleared';
        clearTimeout(speedTimer);
      }"""
content = content.replace(find_clear2, replace_clear2)

find_clear3 = """  function handlePointerUp() {
    clearTimeout(speedTimer);"""
replace_clear3 = """  function handlePointerUp() {
    document.getElementById('debug-box').innerText += ' | Up Cleared';
    clearTimeout(speedTimer);"""
content = content.replace(find_clear3, replace_clear3)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
