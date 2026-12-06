import re

with open('mockup.html', 'r') as f:
    content = f.read()

back_js = """
  document.getElementById('btnBack')?.addEventListener('click', (e) => { 
    e.stopPropagation(); 
    if (window.history.length > 1) {
      window.history.back();
    } else {
      window.location.href = 'filemanager.html';
    }
  });
"""
content = re.sub(r'document\.getElementById\(\'btnBack\'\)\?\.addEventListener\(\'click\', \(e\) => \{ e\.stopPropagation\(\); window\.location\.href = \'filemanager\.html\'; \}\);', back_js, content)

with open('mockup.html', 'w') as f:
    f.write(content)
