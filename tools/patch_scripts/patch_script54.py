import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# Add dynamic CSS to shift the OSD when centerDropZone is occupied
css_fix = """
  /* Smooth transitions for OSD position */
  .center-indicators {
    transition: top 0.3s ease-in-out;
  }
  
  /* When buttons are dropped in the center, dynamically push the OSDs upwards so they don't overlap */
  #centerDropZone:not(:empty) ~ .center-indicators {
    top: 25% !important;
  }
"""
content = content.replace('</style>', css_fix + '\n</style>')

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
