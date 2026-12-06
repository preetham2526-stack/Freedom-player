import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# Add ID and cursor: pointer to the bookmark pin
pin_find = '<div class="bookmark-pin"></div>'
pin_replace = '<div id="bookmarkPin" class="bookmark-pin" style="cursor: pointer;"></div>'
content = content.replace(pin_find, pin_replace)

# Add IDs to the segments so we can target them easily
segment_find = """<div class="progress-bar-container">
            <div class="segment filled" style="flex: 2;"></div><div class="segment filled" style="flex: 3;"><div class="thumb"></div></div>
            <div class="segment" style="flex: 1.5;"></div><div class="segment" style="flex: 4;"><div id="bookmarkPin" class="bookmark-pin" style="cursor: pointer;"></div></div><div class="segment" style="flex: 2.5;"></div>
          </div>"""

segment_replace = """<div class="progress-bar-container">
            <div id="seg1" class="segment filled" style="flex: 2;"></div>
            <div id="seg2" class="segment filled" style="flex: 3;"><div id="progressThumb" class="thumb"></div></div>
            <div id="seg3" class="segment" style="flex: 1.5;"></div>
            <div id="seg4" class="segment" style="flex: 4;"><div id="bookmarkPin" class="bookmark-pin" style="cursor: pointer;"></div></div>
            <div id="seg5" class="segment" style="flex: 2.5;"></div>
          </div>"""
          
content = content.replace(segment_find, segment_replace)

# Inject JS for bookmark click
js_inject = """
  // Bookmark logic
  const bookmarkPin = document.getElementById('bookmarkPin');
  bookmarkPin.addEventListener('click', function(e) {
    e.stopPropagation(); // prevent hiding UI
    
    // Move the thumb to this segment
    const thumb = document.getElementById('progressThumb');
    document.getElementById('seg4').appendChild(thumb);
    
    // Fill the previous segments
    document.getElementById('seg3').classList.add('filled');
    document.getElementById('seg4').classList.add('filled');
    
    // Update the timestamp text just for visual effect
    const timeSpans = document.querySelectorAll('.progress-row span');
    if (timeSpans.length >= 1) {
      timeSpans[0].innerText = '06:15';
    }
  });
"""

# Insert JS before resetTimeout();
content = content.replace("    resetTimeout();\n  </script>", js_inject + "\n    resetTimeout();\n  </script>")

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
