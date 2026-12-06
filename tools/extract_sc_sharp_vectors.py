import subprocess
import re
import os
import json

aapt = r"C:\Users\cinnamon\AppData\Local\Android\Sdk\build-tools\34.0.0\aapt.exe"
apk = r"reference\youtube-morphe-apk\base.apk"
out_dir = r"FreedomPlayer\core-ui\src\main\res\drawable"

with open(r"reference\youtube-morphe-apk\drawable_file_map.json", "r") as f:
    df_map = json.load(f)

sharp_keys = [k for k in df_map.keys() if "morphe_ic_sc_" in k and k.endswith("_sharp")]
print(f"Sharp keys found: {len(sharp_keys)}")

for k in sharp_keys:
    res_file = df_map[k]
    cmd = [aapt, "dump", "xmltree", apk, res_file]
    res = subprocess.run(cmd, capture_output=True, text=True, errors="ignore")
    lines = res.stdout.splitlines()

    viewport_w = "24"
    viewport_h = "24"
    paths = []
    current_path_data = None
    current_fill_type = None

    for line in lines:
        m_vw = re.search(r"android:viewportWidth.*?\(type 0x[0-9a-fA-F]+\)0x([0-9a-fA-F]+)", line)
        if m_vw:
            val_hex = m_vw.group(1)
            if "type 0x4" in line:
                import struct
                f_val = struct.unpack("!f", bytes.fromhex(val_hex.zfill(8)))[0]
                viewport_w = str(int(f_val)) if f_val.is_integer() else str(f_val)
            else:
                viewport_w = str(int(val_hex, 16))

        m_vh = re.search(r"android:viewportHeight.*?\(type 0x[0-9a-fA-F]+\)0x([0-9a-fA-F]+)", line)
        if m_vh:
            val_hex = m_vh.group(1)
            if "type 0x4" in line:
                import struct
                f_val = struct.unpack("!f", bytes.fromhex(val_hex.zfill(8)))[0]
                viewport_h = str(int(f_val)) if f_val.is_integer() else str(f_val)
            else:
                viewport_h = str(int(val_hex, 16))

        m_p = re.search(r'android:pathData.*?\((?:Raw:\s*)?"([^"]+)"\)', line)
        if m_p:
            current_path_data = m_p.group(1)

        if "android:fillType" in line:
            if "0x1" in line:
                current_fill_type = "evenOdd"
            else:
                current_fill_type = "nonZero"

        if "E: path" in line and current_path_data:
            paths.append((current_path_data, current_fill_type))
            current_path_data = None
            current_fill_type = None

    if current_path_data:
        paths.append((current_path_data, current_fill_type))

    if paths:
        xml_lines = [
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
            '    android:width="24dp"',
            '    android:height="24dp"',
            f'    android:viewportWidth="{viewport_w}"',
            f'    android:viewportHeight="{viewport_h}">'
        ]
        for pdata, ftype in paths:
            if ftype:
                xml_lines.append(f'    <path\n        android:fillColor="#FFFFFFFF"\n        android:fillType="{ftype}"\n        android:pathData="{pdata}" />')
            else:
                xml_lines.append(f'    <path\n        android:fillColor="#FFFFFFFF"\n        android:pathData="{pdata}" />')
        xml_lines.append("</vector>\n")

        target_name = f"{k}.xml"
        dest_path = os.path.join(out_dir, target_name)
        with open(dest_path, "w", encoding="utf-8") as f_out:
            f_out.write("\n".join(xml_lines))
        print(f"Extracted {target_name} ({len(paths)} path(s))")

