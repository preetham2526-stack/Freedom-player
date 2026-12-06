import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

replacement = """
    <!-- FLOATING BUBBLES -->
    <div class="floating-bubbles" style="display: flex; align-items: center;">
      <div id="bubbleGroup" style="display: flex; gap: 12px; align-items: center; transition: all 0.3s ease-in-out; overflow: hidden; max-width: 500px; opacity: 1;">
        <div class="bubble"><svg width="18" height="18" viewBox="0 0 24 24"><path d="M16 1H4c-1.1 0-2 .9-2 2v14h2V3h12V1zm3 4H8c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h11c1.1 0 2-.9 2-2V7c0-1.1-.9-2-2-2zm0 16H8V7h11v14z"/></svg></div>
        <div class="bubble"><svg width="18" height="18" viewBox="0 0 24 24"><path d="M12 4V1L8 5l4 4V6c3.31 0 6 2.69 6 6 0 1.01-.25 1.97-.7 2.8l1.46 1.46C19.54 15.03 20 13.57 20 12c0-4.42-3.58-8-8-8zm0 14c-3.31 0-6-2.69-6-6 0-1.01.25-1.97.7-2.8L5.24 7.74C4.46 8.97 4 10.43 4 12c0 4.42 3.58 8 8 8v3l4-4-4-4v3z"/></svg></div>
        <div class="bubble">1x</div>
        <div class="bubble"><svg width="18" height="18" viewBox="0 0 24 24"><path d="M16.5 12c0-1.77-1.02-3.29-2.5-4.03v2.21l2.45 2.45c.03-.2.05-.41.05-.63zm2.5 0c0 .94-.2 1.82-.54 2.64l1.51 1.51C20.63 14.91 21 13.5 21 12c0-4.28-2.99-7.86-7-8.77v2.06c2.89.86 5 3.54 5 6.71zM4.27 3L3 4.27 7.73 9H3v6h4l5 5v-6.73l4.25 4.25c-.67.52-1.42.93-2.25 1.18v2.06c1.38-.31 2.63-.95 3.69-1.81L19.73 21 21 19.73l-9-9L4.27 3zM12 4L9.91 6.09 12 8.18V4z"/></svg></div>
        <div class="bubble">CC</div>
        <div class="bubble"><svg width="18" height="18" viewBox="0 0 24 24"><path d="M3 9v6h4l5 5V4L7 9H3zm13.5 3c0-1.77-1.02-3.29-2.5-4.03v8.05c1.48-.73 2.5-2.25 2.5-4.02z"/></svg></div>
        <div class="bubble"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="white" stroke-width="2"><rect x="3" y="3" width="18" height="18" rx="2" ry="2"></rect><rect x="12" y="12" width="7" height="7" rx="1" ry="1"></rect></svg></div>
      </div>
      
      <!-- The Collapse Triangle -->
      <div id="collapseBtn" style="display: flex; align-items: center; margin-left: 6px; cursor: pointer; transition: transform 0.3s ease;">
        <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="white" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">
          <polygon points="16 18 8 12 16 6"></polygon>
        </svg>
      </div>
    </div>
"""

# Regex to match the entire floating bubbles section
pattern = r'<!-- FLOATING BUBBLES -->.*?</div>\s*</div>'
content = re.sub(pattern, replacement.strip(), content, flags=re.DOTALL)

# Add script at the end of body
script = """
  <script>
    let bubblesVisible = true;
    document.getElementById('collapseBtn').addEventListener('click', function() {
      bubblesVisible = !bubblesVisible;
      const group = document.getElementById('bubbleGroup');
      if (bubblesVisible) {
        group.style.maxWidth = '500px';
        group.style.opacity = '1';
        this.style.transform = 'rotate(0deg)';
      } else {
        group.style.maxWidth = '0px';
        group.style.opacity = '0';
        this.style.transform = 'rotate(180deg)';
      }
    });
  </script>
</body>
"""
content = content.replace('</body>', script)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
