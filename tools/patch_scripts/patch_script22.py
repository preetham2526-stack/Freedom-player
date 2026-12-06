import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_mouseup = """      hideSliderTimeout = setTimeout(() => {
        document.getElementById('vol-slider-container').style.opacity = '0'; document.getElementById('vol-indicator').style.opacity = '0';
        document.getElementById('br-slider-container').style.opacity = '0'; document.getElementById('br-indicator').style.opacity = '0';
      }, 1500);"""

replace_mouseup = """      hideSliderTimeout = setTimeout(() => {
        document.getElementById('vol-slider-container').style.opacity = '0'; document.getElementById('vol-indicator').style.opacity = '0';
        document.getElementById('br-slider-container').style.opacity = '0'; document.getElementById('br-indicator').style.opacity = '0';
        document.getElementById('seek-indicator').style.opacity = '0';
      }, 1500);"""

content = content.replace(find_mouseup, replace_mouseup)

# Just in case indentation is weird:
import re
content = re.sub(
    r"hideSliderTimeout = setTimeout\(\(\) => \{[^{}]*?\}, 1500\);",
    """hideSliderTimeout = setTimeout(() => {
        document.getElementById('vol-slider-container').style.opacity = '0'; document.getElementById('vol-indicator').style.opacity = '0';
        document.getElementById('br-slider-container').style.opacity = '0'; document.getElementById('br-indicator').style.opacity = '0';
        if (document.getElementById('seek-indicator')) document.getElementById('seek-indicator').style.opacity = '0';
      }, 1500);""",
    content
)


with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
