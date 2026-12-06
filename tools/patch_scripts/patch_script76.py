import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# Remove all debug box logging from the javascript
patterns_to_remove = [
    r"    const debugBox = document\.getElementById\('debug-box'\);\n    if\(debugBox\) debugBox\.innerText = `PointerDown Started! target: \$\{e\.target\.className\}`;\n",
    r" { if\(debugBox\) debugBox\.innerText \+= ' \(Locked\)'; return; }",
    r" { if\(debugBox\) debugBox\.innerText \+= ' \(Hit UI Element\)'; return; }",
    r"    if\(debugBox\) debugBox\.innerText = `Down at \$\{Math\.round\(clientX\)\}, Threshold: \$\{Math\.round\(rightThreshold\)\}`;\n",
    r"      document\.getElementById\('debug-box'\)\.innerText \+= ' \| MouseMove Cleared';\n",
    r"        const debugBox = document\.getElementById\('debug-box'\);\n        if\(debugBox\) debugBox\.innerText \+= ' \| TouchMove Jitter Cleared';\n",
    r"    document\.getElementById\('debug-box'\)\.innerText \+= ' \| Up Cleared';\n"
]

for pattern in patterns_to_remove:
    content = re.sub(pattern, "", content)

# Also fix the inline returns that were stripped of their braces
content = content.replace("    if (window.isUiLocked)\n    if (e.target.closest('.ui-element') && !e.target.classList.contains('center-indicators'))", "    if (window.isUiLocked) return;\n    if (e.target.closest('.ui-element') && !e.target.classList.contains('center-indicators')) return;")

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
