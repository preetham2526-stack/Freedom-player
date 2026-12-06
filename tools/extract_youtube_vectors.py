import subprocess
import re
import os

aapt = r"C:\Users\cinnamon\AppData\Local\Android\Sdk\build-tools\34.0.0\aapt.exe"
apk = r"reference\youtube-morphe-apk\base.apk"
out_dir = r"FreedomPlayer\core-ui\src\main\res\drawable"

def parse_xmltree(res_file):
    cmd = [aapt, "dump", "xmltree", apk, res_file]
    res = subprocess.run(cmd, capture_output=True, text=True, errors="ignore")
    lines = res.stdout.splitlines()

    viewport_w = "24"
    viewport_h = "24"
    width_dp = "24dp"
    height_dp = "24dp"

    paths = []
    
    current_path_data = None
    current_fill_type = None

    for line in lines:
        # Match viewportWidth / viewportHeight
        m_vw = re.search(r"android:viewportWidth.*?\(type 0x[0-9a-fA-F]+\)0x([0-9a-fA-F]+)", line)
        if m_vw:
            val_hex = m_vw.group(1)
            # Check if float or int
            if "type 0x4" in line: # IEEE float
                import struct
                f_val = struct.unpack('!f', bytes.fromhex(val_hex.zfill(8)))[0]
                viewport_w = str(int(f_val)) if f_val.is_integer() else str(f_val)
            else: # int
                viewport_w = str(int(val_hex, 16))

        m_vh = re.search(r"android:viewportHeight.*?\(type 0x[0-9a-fA-F]+\)0x([0-9a-fA-F]+)", line)
        if m_vh:
            val_hex = m_vh.group(1)
            if "type 0x4" in line:
                import struct
                f_val = struct.unpack('!f', bytes.fromhex(val_hex.zfill(8)))[0]
                viewport_h = str(int(f_val)) if f_val.is_integer() else str(f_val)
            else:
                viewport_h = str(int(val_hex, 16))

        # Check for pathData
        m_p = re.search(r'android:pathData.*?\((?:Raw:\s*)?\"([^\"]+)\"\)', line)
        if m_p:
            current_path_data = m_p.group(1)
        
        # Check for fillType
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

    return viewport_w, viewport_h, paths

def generate_vector_xml(viewport_w, viewport_h, paths):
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
    xml_lines.append('</vector>\n')
    return "\n".join(xml_lines)

# Mapping of target file to base.apk internal resource file
MAPPINGS = {
    "ic_sharp_play.xml": "res/4hC.xml",                          # Authentic YouTube Play ($player_play_pause_vector_transition__0)
    "ic_sharp_pause.xml": "res/zGi.xml",                         # Authentic YouTube Pause ($player_pause_play_vector_transition__0)
    "ic_sharp_next.xml": "res/Qfj.xml",                          # yt_fill_experimental_skip_next_vd_theme_24
    "ic_sharp_prev.xml": "res/wxW.xml",                          # yt_fill_experimental_skip_previous_vd_theme_24
    "ic_sharp_seek_back_10.xml": "res/kRz.xml",                  # yt_fill_skip_back_10_vd_theme_24
    "ic_sharp_seek_fwd_10.xml": "res/deT.xml",                   # yt_fill_skip_forward_10_vd_theme_24
    "ic_sharp_subtitles_outline.xml": "res/DOw.xml",             # yt_outline_experimental_closed_captions_vd_theme_24
    "ic_sharp_subtitles.xml": "res/pvk.xml",                     # yt_fill_experimental_closed_captions_vd_theme_24
    "ic_sharp_mute.xml": "res/sg1.xml",                          # yt_outline_experimental_volume_mute_vd_theme_24
    "ic_sharp_volume_up.xml": "res/m_d.xml",                     # yt_outline_experimental_volume_max_vd_theme_24
    "ic_sharp_loop.xml": "res/avY.xml",                          # yt_outline_experimental_repeat_vd_theme_24
    "ic_sharp_loop_one.xml": "res/wtf.xml",                      # yt_outline_experimental_repeat1_vd_theme_24
    "ic_sharp_shuffle.xml": "res/XiK.xml",                       # yt_outline_experimental_shuffle_vd_theme_24
    "ic_sharp_overflow.xml": "res/xLU.xml",                      # yt_outline_experimental_gear_vd_theme_24
    "ic_sharp_back.xml": "res/qRG.xml",                          # yt_outline_experimental_arrow_left_vd_theme_24
    "ic_sharp_cast.xml": "res/W0i.xml",                          # yt_outline_experimental_chromecast_vd_theme_24
    "ic_sharp_cast_connected.xml": "res/33O.xml",                # yt_fill_experimental_chromecast_vd_theme_24
    "ic_sharp_lock.xml": "res/6u6.xml",                          # yt_fill_experimental_lock_vd_theme_24 (active/locked)
    "ic_sharp_lock_open.xml": "res/RPd.xml",                     # yt_outline_experimental_lock_vd_theme_24
    "ic_sharp_bookmark_border.xml": "res/TEd.xml",               # yt_outline_experimental_bookmark_vd_theme_24
    "ic_sharp_bookmark.xml": "res/lvo1.xml",                     # yt_fill_experimental_bookmark_vd_theme_24
    "ic_sharp_dropdown_chevron.xml": "res/GR8.xml",              # yt_outline_experimental_chevron_down_vd_theme_24
    "ic_sharp_share.xml": "res/ZmA.xml",                         # yt_outline_experimental_share_vd_theme_24
    "ic_sharp_rotate.xml": "res/mMy.xml",                        # yt_outline_experimental_rotate_landscape_vd_theme_18
    "ic_sharp_audio_track.xml": "res/syi.xml",                   # yt_outline_experimental_audio_vd_theme_24
    "ic_sharp_chapters.xml": "res/h2h.xml",                      # yt_outline_experimental_view_list_vd_theme_24
    "ic_sharp_screenshot.xml": "res/GQ5.xml",                    # yt_outline_experimental_camera_vd_theme_24
    "ic_sharp_background_play.xml": "res/GRH.xml",               # yt_outline_experimental_headset_vd_theme_24
    "ic_sharp_equalizer.xml": "res/xEv.xml",                     # yt_outline_experimental_waveform_vd_theme_24
    "ic_sharp_pip.xml": "res/drawable/$morphe_pip_button_sharp__0.xml", # authentic sharp pip from Morphe YouTube APK
    "ic_sharp_aspect_ratio.xml": "res/drawable/$morphe_fullscreen_video_scale_zoom_sharp__0.xml", # authentic sharp video zoom/aspect from Morphe YouTube APK
    "ic_sharp_fullscreen_enter.xml": "res/G96.xml",             # yt_outline_experimental_player_full_enter_vd_theme_24
    "ic_sharp_fullscreen_enter_portrait.xml": "res/BwK.xml"     # yt_outline_experimental_player_full_enter_portrait_vd_theme_24
}

if __name__ == "__main__":
    print(f"Beginning extraction of {len(MAPPINGS)} authentic YouTube vectors...")
    for target_name, src_res in MAPPINGS.items():
        vw, vh, paths = parse_xmltree(src_res)
        if not paths:
            print(f"ERROR: No paths found for {target_name} ({src_res})")
            continue
        content = generate_vector_xml(vw, vh, paths)
        dest_path = os.path.join(out_dir, target_name)
        with open(dest_path, "w", encoding="utf-8") as f:
            f.write(content)
        print(f"✓ Extracted {target_name} from {src_res} (viewport: {vw}x{vh}, {len(paths)} path(s))")
    print("All authentic YouTube vectors extracted successfully!")

