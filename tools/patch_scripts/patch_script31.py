import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Replace the SVG icon before HW
find_svg = '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="white" stroke-width="2"><rect x="2" y="4" width="20" height="15" rx="2" ry="2"></rect><path d="M2 15h20"></path><path d="M8 21h8"></path><path d="M12 15v6"></path></svg>'
replace_svg = '<svg id="ccBtn" class="icon-btn" style="opacity: 0.5; transition: opacity 0.2s;" width="24" height="24" viewBox="0 0 24 24"><path d="M19 4H5c-1.11 0-2 .9-2 2v12c0 1.1.89 2 2 2h14c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2zm-8 7H9.5v-.5h-2v3h2V13H11v1c0 .55-.45 1-1 1H7c-.55 0-1-.45-1-1v-4c0-.55.45-1 1-1h3c.55 0 1 .45 1 1v1zm7 0h-1.5v-.5h-2v3h2V13H18v1c0 .55-.45 1-1 1h-3c-.55 0-1-.45-1-1v-4c0-.55.45-1 1-1h3c.55 0 1 .45 1 1v1z"/></svg>'

content = content.replace(find_svg, replace_svg)

# 2. Add Toast UI HTML
toast_html = """        <div id="toast-indicator" class="center-indicator" style="background: rgba(0,0,0,0.7); padding: 8px 16px; border-radius: 4px; font-size: 16px; font-weight: normal; z-index: 300;">Subtitles On</div>"""

content = content.replace('      <div class="center-indicators ui-element">', '      <div class="center-indicators ui-element">\n' + toast_html)


# 3. Add CC logic JS
js_logic = """
  const ccBtn = document.getElementById('ccBtn');
  const toastIndicator = document.getElementById('toast-indicator');
  let ccState = false;
  let toastTimeout;
  
  if (ccBtn) {
    ccBtn.addEventListener('click', (e) => {
      e.stopPropagation();
      ccState = !ccState;
      ccBtn.style.opacity = ccState ? '1' : '0.5';
      
      toastIndicator.innerText = ccState ? 'Subtitles On' : 'Subtitles Off';
      toastIndicator.style.opacity = '1';
      
      clearTimeout(toastTimeout);
      toastTimeout = setTimeout(() => {
        toastIndicator.style.opacity = '0';
      }, 2000);
    });
  }
"""

content = content.replace('  const hwBtn = document.getElementById(\'hwBtn\');', js_logic + '\n  const hwBtn = document.getElementById(\'hwBtn\');')

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
