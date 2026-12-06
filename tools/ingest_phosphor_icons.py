import os
import xml.etree.ElementTree as ET

phosphor_dir = r"C:\Users\cinnamon\Music\project test\design\phosphor\assets"
out_dir = r"FreedomPlayer\core-ui\src\main\res\drawable"

ICON_NAMES = [
    "play",
    "pause",
    "skip-back",
    "skip-forward",
    "arrow-counter-clockwise",
    "arrow-clockwise",
    "rewind",
    "fast-forward",
    "arrow-left",
    "caret-left",
    "dots-three-vertical",
    "gear",
    "closed-captioning",
    "speaker-simple-high",
    "speaker-simple-slash",
    "speaker-high",
    "speaker-slash",
    "gauge",
    "speedometer",
    "lock-simple",
    "lock-simple-open",
    "repeat",
    "repeat-once",
    "shuffle",
    "music-notes",
    "waveform",
    "corners-out",
    "frame-corners",
    "crop",
    "picture-in-picture",
    "screencast",
    "faders",
    "sliders",
    "bookmark-simple",
    "bookmark",
    "camera",
    "aperture",
    "headphones",
    "arrows-clockwise",
    "flip-horizontal",
    "list-bullets",
    "list-dashes",
    "share-network",
    "caret-down",
    "sparkle",
    "lightning",
    "push-pin",
    "info",
    "crosshair",
    "target",
    "arrows-out-cardinal"
]

WEIGHTS = ["thin", "light", "regular", "bold", "fill"]

def get_svg_path(base_name, weight):
    if weight == "regular":
        filename = f"{base_name}.svg"
    else:
        filename = f"{base_name}-{weight}.svg"
    return os.path.join(phosphor_dir, weight, filename)

def convert_svg_to_vector_drawable(svg_file):
    tree = ET.parse(svg_file)
    root = tree.getroot()

    paths = []
    for child in root:
        if child.tag.endswith("path"):
            d = child.attrib.get("d")
            if d:
                paths.append(d)

    xml_lines = [
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        '    android:width="24dp"',
        '    android:height="24dp"',
        '    android:viewportWidth="256"',
        '    android:viewportHeight="256">'
    ]
    for d in paths:
        xml_lines.append(f'    <path\n        android:fillColor="#FFFFFFFF"\n        android:pathData="{d}" />')
    xml_lines.append('</vector>\n')
    return "\n".join(xml_lines)

def main():
    print(f"Beginning ingestion of {len(ICON_NAMES)} Phosphor icons across {len(WEIGHTS)} weights...")
    total_written = 0

    for name in ICON_NAMES:
        clean_name = name.replace("-", "_")
        for weight in WEIGHTS:
            svg_path = get_svg_path(name, weight)
            if not os.path.exists(svg_path):
                print(f"WARNING: SVG not found: {svg_path}")
                continue

            vector_xml = convert_svg_to_vector_drawable(svg_path)
            out_filename = f"ic_phosphor_{clean_name}_{weight}.xml"
            dest = os.path.join(out_dir, out_filename)

            with open(dest, "w", encoding="utf-8") as f:
                f.write(vector_xml)
            total_written += 1

    print(f"Successfully converted and wrote {total_written} Phosphor VectorDrawables into {out_dir}")

if __name__ == "__main__":
    main()

