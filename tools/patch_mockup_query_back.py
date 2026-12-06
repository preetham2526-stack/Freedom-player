import re

with open('mockup.html', 'r') as f:
    content = f.read()

back_js = """
  document.getElementById('btnBack')?.addEventListener('click', (e) => { 
    e.stopPropagation(); 
    const urlParams = new URLSearchParams(window.location.search);
    const folder = urlParams.get('folder');
    if (folder) {
      window.location.href = 'filemanager.html#' + folder;
    } else {
      window.location.href = 'filemanager.html';
    }
  });
"""
content = re.sub(r'document\.getElementById\(\'btnBack\'\)\?\.addEventListener\(\'click\', \(e\) => \{.*?\}\);', back_js, content, flags=re.DOTALL)

with open('mockup.html', 'w') as f:
    f.write(content)
