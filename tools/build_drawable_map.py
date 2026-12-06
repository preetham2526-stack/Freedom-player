import subprocess
import re
import json
import os

aapt = r"C:\Users\cinnamon\AppData\Local\Android\Sdk\build-tools\34.0.0\aapt.exe"
apk = r"reference\youtube-morphe-apk\base.apk"
out_json = r"reference\youtube-morphe-apk\drawable_file_map.json"

print("Starting aapt dump --values resources...")
p = subprocess.Popen([aapt, "dump", "--values", "resources", apk], stdout=subprocess.PIPE, text=True, errors="ignore")

mapping = {}
current_name = None

for line in p.stdout:
    m = re.search(r"resource 0x[0-9a-fA-F]+\s+(?:app\.morphe\.android\.youtube:)?drawable/([^\s:]+):", line)
    if m:
        current_name = m.group(1)
        continue
    if current_name and "(string8)" in line:
        m_path = re.search(r'"([^"]+)"', line)
        if m_path:
            mapping[current_name] = m_path.group(1)
        current_name = None
    elif current_name and not line.startswith("          "):
        current_name = None

p.wait()
print(f"Total drawables mapped: {len(mapping)}")

with open(out_json, "w", encoding="utf-8") as f:
    json.dump(mapping, f, indent=2)

print(f"Saved to {out_json}")

