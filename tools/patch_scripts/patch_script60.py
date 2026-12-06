with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

if content.endswith('</scri'):
    content = content[:-6] + '</script>\n</body>\n</html>'

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
