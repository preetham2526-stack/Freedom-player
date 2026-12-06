import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# Inject a window.onerror alert to catch ANY silent JS crashes
error_handler = """
<script>
  window.addEventListener('error', function(e) {
    alert("CRASH: " + e.message + " at " + e.filename + ":" + e.lineno);
  });
</script>
"""
if "window.addEventListener('error'" not in content:
    content = content.replace('<body>', '<body>\n' + error_handler)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
