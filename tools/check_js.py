import re
import subprocess

with open('filemanager.html', 'r') as f:
    content = f.read()

scripts = re.findall(r'<script>(.*?)</script>', content, re.DOTALL)
for i, s in enumerate(scripts):
    with open(f'temp_{i}.js', 'w') as temp:
        temp.write(s)
    res = subprocess.run(['node', '-c', f'temp_{i}.js'], capture_output=True, text=True)
    if res.returncode != 0:
        print(f"Error in script {i}: {res.stderr}")
    else:
        print(f"Script {i} OK")
