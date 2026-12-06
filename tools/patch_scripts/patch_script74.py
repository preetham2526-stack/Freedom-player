import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# Replace the second 'const debugBox' with just 'debugBox' or remove it entirely
find_duplicate = """    const rect = playerContainer.getBoundingClientRect();
    const rightThreshold = rect.left + rect.width / 2;
    const debugBox = document.getElementById('debug-box');
    if(debugBox) debugBox.innerText = `Down at ${Math.round(clientX)}, Threshold: ${Math.round(rightThreshold)}`;"""

replace_duplicate = """    const rect = playerContainer.getBoundingClientRect();
    const rightThreshold = rect.left + rect.width / 2;
    if(debugBox) debugBox.innerText = `Down at ${Math.round(clientX)}, Threshold: ${Math.round(rightThreshold)}`;"""

content = content.replace(find_duplicate, replace_duplicate)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
