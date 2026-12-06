import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

bad_path = 'M22.9 14.8c-.5.3-1.1.4-1.7.3-1.7-5.1-6.5-8.8-12.2-8.8V3L2.3 9.7l6.7 6.7v-3.3c4 0 7.5 2.4 9 6-.3.4-.6.8-.9 1.2-1.3 1.6-3.2 2.7-5.3 2.7H8.6v3h3.2c3 0 5.8-1.5 7.4-4 1.1-1.8 1.4-3.9.7-5.7z'
good_path = 'M16.48 2.52c3.27 1.55 5.61 4.72 5.97 8.48h1.5C23.44 4.84 18.29 0 12 0l-.66.03 3.81 3.81 1.33-1.32zm-6.25-.77c-.59-.59-1.54-.59-2.12 0L1.75 8.11c-.59.59-.59 1.54 0 2.12l12.02 12.02c.59.59 1.54.59 2.12 0l6.36-6.36c.59-.59.59-1.54 0-2.12L10.23 1.75zm4.6 19.44L2.81 9.17l6.36-6.36 12.02 12.02-6.36 6.36zm-7.31.29C4.25 19.94 1.91 16.76 1.55 13H.05C.56 19.16 5.71 24 12 24l.66-.03-3.81-3.81-1.33 1.32z'

content = content.replace(bad_path, good_path)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
