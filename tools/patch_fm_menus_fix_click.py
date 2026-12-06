import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# Fix Hamburger Menu ID
# Find:
# <div class="icon-btn">
#   <!-- Hamburger Menu -->
#   <svg id="btnHamburger"
# Replace with:
# <div class="icon-btn" id="btnHamburger">
#   <!-- Hamburger Menu -->
#   <svg 
content = re.sub(
    r'<div class="icon-btn">\s*<!-- Hamburger Menu -->\s*<svg id="btnHamburger"',
    r'<div class="icon-btn" id="btnHamburger">\n        <!-- Hamburger Menu -->\n        <svg',
    content
)

# Fix Three Dot Menu ID
# Find:
# <div class="icon-btn">
#   <svg id="btnThreeDot"
# Replace with:
# <div class="icon-btn" id="btnThreeDot">
#   <svg 
content = re.sub(
    r'<div class="icon-btn">\s*<svg id="btnThreeDot"',
    r'<div class="icon-btn" id="btnThreeDot">\n        <svg',
    content
)

with open('filemanager.html', 'w') as f:
    f.write(content)
