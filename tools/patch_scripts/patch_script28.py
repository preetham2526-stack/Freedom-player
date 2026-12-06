import re

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'r') as f:
    content = f.read()

# Replace the player-container image URL
find_player_img = "background-image: url('https://images.unsplash.com/photo-1536440136628-849c177e76a1?q=80&w=1000&auto=format&fit=crop');"
replace_player_img = "background-image: url('https://images.unsplash.com/photo-1536440136628-849c177e76a1?q=80&w=1280&h=720&auto=format&fit=crop');"
content = content.replace(find_player_img, replace_player_img)

# Replace the chapter-thumb image URL
find_thumb_img = "background-image: url('https://images.unsplash.com/photo-1536440136628-849c177e76a1?q=80&w=200&auto=format&fit=crop');"
replace_thumb_img = "background-image: url('https://images.unsplash.com/photo-1536440136628-849c177e76a1?q=80&w=320&h=180&auto=format&fit=crop');"
content = content.replace(find_thumb_img, replace_thumb_img)

with open('/media/cinnamon/Ventoy/media player project/mockup.html', 'w') as f:
    f.write(content)
