import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Insert Headphone icon before PiP
pip_find = '<div class="bubble"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="18" height="18" rx="2" ry="2"></rect><rect x="12" y="12" width="7" height="7" rx="1" ry="1"></rect></svg></div>'
headphone_svg = '<div class="bubble"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 14h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7a9 9 0 0 1 18 0v7a2 2 0 0 1-2 2h-1a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2h3"></path></svg></div>'
content = content.replace(pip_find, headphone_svg + '\n        ' + pip_find)

# 2. Add id="loopBtn" to the loop bubble
loop_find = '<div class="bubble"><svg width="18" height="18" viewBox="0 0 24 24"><path d="M12 4V1L8 5l4 4V6c3.31 0 6 2.69 6 6 0 1.01-.25 1.97-.7 2.8l1.46 1.46C19.54 15.03 20 13.57 20 12c0-4.42-3.58-8-8-8zm0 14c-3.31 0-6-2.69-6-6 0-1.01.25-1.97.7-2.8L5.24 7.74C4.46 8.97 4 10.43 4 12c0 4.42 3.58 8 8 8v3l4-4-4-4v3z"/></svg></div>'
loop_replace = '<div id="loopBtn" class="bubble" data-state="off"><svg width="18" height="18" viewBox="0 0 24 24"><path id="loopPath" d="M12 4V1L8 5l4 4V6c3.31 0 6 2.69 6 6 0 1.01-.25 1.97-.7 2.8l1.46 1.46C19.54 15.03 20 13.57 20 12c0-4.42-3.58-8-8-8zm0 14c-3.31 0-6-2.69-6-6 0-1.01.25-1.97.7-2.8L5.24 7.74C4.46 8.97 4 10.43 4 12c0 4.42 3.58 8 8 8v3l4-4-4-4v3z"/></svg></div>'
content = content.replace(loop_find, loop_replace)

# 3. Add JS for loop button logic
js_find = """        // Standard Toggle Logic
        else {
          this.classList.toggle('active');
        }"""
js_replace = """        // Loop Toggle Logic
        else if (this.id === 'loopBtn') {
          let state = this.getAttribute('data-state');
          let path = this.querySelector('path');
          if (state === 'off') {
            this.setAttribute('data-state', 'playlist');
            this.classList.add('active');
            // Standard loop path
            path.setAttribute('d', 'M12 4V1L8 5l4 4V6c3.31 0 6 2.69 6 6 0 1.01-.25 1.97-.7 2.8l1.46 1.46C19.54 15.03 20 13.57 20 12c0-4.42-3.58-8-8-8zm0 14c-3.31 0-6-2.69-6-6 0-1.01.25-1.97.7-2.8L5.24 7.74C4.46 8.97 4 10.43 4 12c0 4.42 3.58 8 8 8v3l4-4-4-4v3z');
          } else if (state === 'playlist') {
            this.setAttribute('data-state', 'single');
            // Change path to "Loop 1" (standard material icon for loop-one)
            path.setAttribute('d', 'M13 15h-2v-3.5H9V10h4v5zm-1-11V1L8 5l4 4V6c3.31 0 6 2.69 6 6 0 1.01-.25 1.97-.7 2.8l1.46 1.46C19.54 15.03 20 13.57 20 12c0-4.42-3.58-8-8-8zm0 14c-3.31 0-6-2.69-6-6 0-1.01.25-1.97.7-2.8L5.24 7.74C4.46 8.97 4 10.43 4 12c0 4.42 3.58 8 8 8v3l4-4-4-4v3z');
          } else {
            this.setAttribute('data-state', 'off');
            this.classList.remove('active');
          }
        }
        // Standard Toggle Logic
        else {
          this.classList.toggle('active');
        }"""
content = content.replace(js_find, js_replace)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
