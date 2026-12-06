import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Fix the X badge click interception
find_capture = """  window.addEventListener('click', (e) => {
    if (window.isEditMode) {
      if (justEnteredEditMode) {
        justEnteredEditMode = false;
        e.stopPropagation();
        e.preventDefault();
        return;
      }
      if (!e.target.classList.contains('remove-badge')) {
        exitEditMode();
      }
      e.stopPropagation();
      e.preventDefault();
    } else {"""

replace_capture = """  window.addEventListener('click', (e) => {
    if (window.isEditMode) {
      if (justEnteredEditMode) {
        justEnteredEditMode = false;
        e.stopPropagation();
        e.preventDefault();
        return;
      }
      if (e.target.classList.contains('remove-badge')) {
        // Let the click pass through to the badge
        return;
      } else {
        exitEditMode();
        e.stopPropagation();
        e.preventDefault();
      }
    } else {"""

content = content.replace(find_capture, replace_capture)


# 2. Make Floating Bubbles Collapsed by Default
# Replace HTML styles
find_bubble_html = '<div id="bubbleGroup" style="display: flex; gap: 12px; align-items: center; transition: all 0.3s ease-in-out; overflow: hidden; max-width: 500px; opacity: 1;">'
replace_bubble_html = '<div id="bubbleGroup" style="display: flex; gap: 12px; align-items: center; transition: all 0.3s ease-in-out; overflow: hidden; max-width: 0px; opacity: 0; padding-left: 0px;">'
content = content.replace(find_bubble_html, replace_bubble_html)

find_collapse_html = '<div id="collapseBtn" style="display: flex; align-items: center; margin-left: 6px; cursor: pointer; transition: transform 0.3s ease;">'
replace_collapse_html = '<div id="collapseBtn" style="display: flex; align-items: center; margin-left: 6px; cursor: pointer; transition: transform 0.3s ease; transform: rotate(180deg);">'
content = content.replace(find_collapse_html, replace_collapse_html)

# Update JS state
find_bubble_js = """  const collapseBtn = document.getElementById('collapseBtn');
  const bubbleGroup = document.getElementById('bubbleGroup');
  let isBubblesCollapsed = false;"""
  
replace_bubble_js = """  const collapseBtn = document.getElementById('collapseBtn');
  const bubbleGroup = document.getElementById('bubbleGroup');
  let isBubblesCollapsed = true;"""
content = content.replace(find_bubble_js, replace_bubble_js)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
