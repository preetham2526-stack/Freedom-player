import xml.etree.ElementTree as ET

tree = ET.parse(r"tools\screenshots\fp_portrait_dump.xml")
root = tree.getroot()

for node in root.iter("node"):
    desc = node.attrib.get("content-desc", "")
    text = node.attrib.get("text", "")
    bounds = node.attrib.get("bounds", "")
    res_id = node.attrib.get("resource-id", "")
    cls = node.attrib.get("class", "")
    print(f"[{cls}] text='{text}' | desc='{desc}' | bounds={bounds}")

