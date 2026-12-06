import re

with open('filemanager.html', 'r') as f:
    content = f.read()

# Strip out the bad second listener
bad_second_listener = """  // Re-map folder clicks to open the Videos Grid instead of mockup.html directly
  document.querySelectorAll('.folder-item').forEach(folder => {
    folder.addEventListener('click', (e) => {
      if (selectionMode) {
        // Selection mode logic handled earlier in the script
      } else if (!justLongPressed) {
        // Normal click opens video grid
        viewFolders.style.display = 'none';
        viewVideos.style.display = 'grid'; // .videos-grid is nested inside, but we can set block or grid
        viewVideos.style.display = 'block';
        btnBackToFolders.style.display = 'flex';
        appBarTitle.innerText = folder.querySelector('.folder-name').innerText;
      }
    });
  });"""
content = content.replace(bad_second_listener, "")


# Rewrite the first listener
find_first_listener = """      } else {
        // Normal click opens player (already handled via id="openPlayerBtn" on WhatsApp Video, but we can make it global if we want)
      }"""
      
replace_first_listener = """      } else {
        // Normal click opens video grid
        document.getElementById('viewFolders').style.display = 'none';
        document.getElementById('viewVideos').style.display = 'block';
        document.getElementById('btnBackToFolders').style.display = 'flex';
        document.getElementById('appBarTitle').innerText = folder.querySelector('.folder-name').innerText;
      }"""

content = content.replace(find_first_listener, replace_first_listener)

with open('filemanager.html', 'w') as f:
    f.write(content)
