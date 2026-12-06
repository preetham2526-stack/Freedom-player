import re

with open('filemanager.html', 'r') as f:
    content = f.read()

content = content.replace('<!-- More Vert -->\n      <div class="icon-btn">\n        <svg width="24"', '<!-- More Vert -->\n      <div class="icon-btn">\n        <svg id="btnThreeDot" width="24"')

with open('filemanager.html', 'w') as f:
    f.write(content)
