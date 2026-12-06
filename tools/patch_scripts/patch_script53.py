import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# 1. Expand the Center Drop Zone in Edit Mode
css_fix = """
  body.edit-mode #centerDropZone {
    min-width: 300px;
    min-height: 120px;
  }
  body.edit-mode #centerDropZone:empty {
    border: 2px dashed rgba(255, 255, 255, 0.4);
    background: rgba(255, 255, 255, 0.1);
  }
"""
content = content.replace('</style>', css_fix + '\n</style>')

# 2. Add emptyInsertThreshold to SortableJS config
find_sortable = """            forceFallback: true,
            fallbackOnBody: true,
            fallbackTolerance: 3,"""
replace_sortable = """            forceFallback: true,
            fallbackOnBody: true,
            fallbackTolerance: 3,
            emptyInsertThreshold: 50,"""
content = content.replace(find_sortable, replace_sortable)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
