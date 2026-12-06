import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Add ID to the aspect ratio button
find_btn = '<svg width="32" height="32" viewBox="0 0 24 24"><path d="M7 14H5v5h5v-2H7v-3zm-2-4h2V7h3V5H5v5zm12 7h-3v2h5v-5h-2v3zM14 5v2h3v3h2V5h-5z"/></svg>'
replace_btn = '<svg id="aspectRatioBtn" style="cursor: pointer;" width="32" height="32" viewBox="0 0 24 24"><path id="aspectRatioPath" d="M7 14H5v5h5v-2H7v-3zm-2-4h2V7h3V5H5v5zm12 7h-3v2h5v-5h-2v3zM14 5v2h3v3h2V5h-5z"/></svg>'

content = content.replace(find_btn, replace_btn)

# 2. Add CSS class for cover
css_find = """  .player-container {
    flex-grow: 1; height: 100%; position: relative; overflow: hidden;
    background-image: url('https://images.unsplash.com/photo-1536440136628-849c177e76a1?q=80&w=1280&h=720&auto=format&fit=crop');
    background-size: contain; background-repeat: no-repeat; background-position: center; background-color: #000;
  }"""

css_replace = """  .player-container {
    flex-grow: 1; height: 100%; position: relative; overflow: hidden;
    background-image: url('https://images.unsplash.com/photo-1536440136628-849c177e76a1?q=80&w=1280&h=720&auto=format&fit=crop');
    background-size: contain; background-repeat: no-repeat; background-position: center; background-color: #000;
  }
  .player-container.crop-fill { background-size: cover; }"""

content = content.replace(css_find, css_replace)

# 3. Add JS logic
js_find = "resetTimeout();"
js_replace = """
  // Aspect Ratio Toggle
  const aspectRatioBtn = document.getElementById('aspectRatioBtn');
  const aspectRatioPath = document.getElementById('aspectRatioPath');
  if (aspectRatioBtn) {
    aspectRatioBtn.addEventListener('click', function(e) {
      e.stopPropagation();
      playerContainer.classList.toggle('crop-fill');
      
      if (playerContainer.classList.contains('crop-fill')) {
        // Change to "collapse" arrows
        aspectRatioPath.setAttribute('d', 'M5 16h3v3h2v-5H5v2zm3-8H5v2h5V5H8v3zm6 11h2v-3h3v-2h-5v5zm2-11V5h-2v5h5V8h-3z');
      } else {
        // Change to "expand" arrows
        aspectRatioPath.setAttribute('d', 'M7 14H5v5h5v-2H7v-3zm-2-4h2V7h3V5H5v5zm12 7h-3v2h5v-5h-2v3zM14 5v2h3v3h2V5h-5z');
      }
    });
  }
  resetTimeout();
"""

content = content.replace("  resetTimeout();\n</script>", js_replace + "\n</script>")

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
