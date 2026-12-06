import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_func = """  function handlePlayerPointerDown(e) {
    if (window.isUiLocked) return;
    if (e.target.closest('.ui-element') && !e.target.classList.contains('center-indicators')) return;"""

replace_func = """  function handlePlayerPointerDown(e) {
    const debugBox = document.getElementById('debug-box');
    if(debugBox) debugBox.innerText = `PointerDown Started! target: ${e.target.className}`;
    
    if (window.isUiLocked) { if(debugBox) debugBox.innerText += ' (Locked)'; return; }
    if (e.target.closest('.ui-element') && !e.target.classList.contains('center-indicators')) { if(debugBox) debugBox.innerText += ' (Hit UI Element)'; return; }"""

content = content.replace(find_func, replace_func)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
