import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

find_sortable = """          sortables.push(new Sortable(container, {
            animation: 150,
            group: 'shared',
            ghostClass: 'sortable-ghost',
            onStart: function() {"""

replace_sortable = """          sortables.push(new Sortable(container, {
            animation: 150,
            group: 'shared',
            ghostClass: 'sortable-ghost',
            forceFallback: true, // Forces JS dragging instead of HTML5 which fails on SVGs
            fallbackOnBody: true,
            fallbackTolerance: 3,
            onStart: function() {"""

content = content.replace(find_sortable, replace_sortable)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
