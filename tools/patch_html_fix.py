with open('filemanager.html', 'r') as f:
    content = f.read()

find_bad_html = """          <div style="font-size:15px; color:#eee;">Jail 1.mp4 <span style="display:block; font-size:11px; color:#888; margin-top:2px;">254.5 mb</span></div>
        <div class="hidden-file" """

replace_good_html = """          <div style="font-size:15px; color:#eee;">Jail 1.mp4 <span style="display:block; font-size:11px; color:#888; margin-top:2px;">254.5 mb</span></div>
        </div>
        <div class="hidden-file" """

content = content.replace(find_bad_html, replace_good_html)

with open('filemanager.html', 'w') as f:
    f.write(content)
