import re
import subprocess
import os

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# Extract script tags using regex
scripts = re.findall(r'<script\b[^>]*>(.*?)</script>', content, re.DOTALL)
for i, script in enumerate(scripts):
    if not script.strip(): continue
    with open(f'temp_check_{i}.js', 'w') as temp_f:
        temp_f.write(script)
    
    result = subprocess.run(['node', '-c', f'temp_check_{i}.js'], capture_output=True, text=True)
    if result.returncode != 0:
        print(f"ERROR in script {i}:")
        print(result.stderr)
    
    os.remove(f'temp_check_{i}.js')

print("Syntax check complete.")
