import re

with open('mockup.html', 'r') as f:
    content = f.read()

back_js = """
  // Back button navigates out of player
  document.getElementById('btnBack').addEventListener('click', () => {
    if (window.history.length > 1) {
      window.history.back();
    } else {
      window.location.href = 'filemanager.html';
    }
  });
"""
content = re.sub(r'document\.getElementById\(\'btnBack\'\)\.addEventListener\(\'click\', \(\) => \{\s*window\.location\.href = \'filemanager\.html\';\s*\}\);', back_js, content)

with open('mockup.html', 'w') as f:
    f.write(content)
