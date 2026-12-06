import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# Replace the nav-bar CSS
css_find = """  .nav-bar {
    width: 48px; height: 100%; background: #000; display: flex; flex-direction: column;
    justify-content: space-around; align-items: center; padding: 60px 0; border-left: 1px solid #222;
  }"""

css_replace = """  .nav-bar {
    width: 48px; height: 100%; background: #000; display: flex; flex-direction: column;
    justify-content: space-around; align-items: center; padding: 60px 0; border-left: 1px solid #222;
    transition: width 0.3s ease-in-out, opacity 0.3s ease-in-out;
    overflow: hidden;
  }
  .ui-hidden .nav-bar { 
    width: 0px !important; 
    opacity: 0 !important;
    border-left: 0px solid transparent !important;
  }"""

content = content.replace(css_find, css_replace)

# Also need to make the status-bar slide up instead of just fading, or just let it fade?
# The user specifically mentioned the "blackbar" on the right side.
# "on the right side , navigation ui disappear but blackbar stays open , it shall not be there"
# So the width collapsing fix on the nav-bar is perfect.

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
