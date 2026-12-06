import xml.etree.ElementTree as ET

tree = ET.parse(r"tools\screenshots\yt_portrait_dump.xml")
root = tree.getroot()

for node in root.iter("node"):
    desc = node.attrib.get("content-desc", "")
    text = node.attrib.get("text", "")
    bounds = node.attrib.get("bounds", "")
    res_id = node.attrib.get("resource-id", "")
    if any(k in desc.lower() or k in text.lower() or k in res_id.lower() for k in ["collapse", "settings", "caption", "play", "pause", "rewind", "fast_forward", "time", "chapter", "fullscreen", "player"]):
        print(f"{res_id} | text='{text}' | desc='{desc}' | bounds={bounds}")

