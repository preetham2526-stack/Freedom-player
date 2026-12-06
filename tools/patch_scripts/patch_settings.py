import json

with open('/home/cinnamon/.gemini/antigravity-cli/settings.json', 'r') as f:
    settings = json.load(f)

settings['dangerouslySkipPermissions'] = True

with open('/home/cinnamon/.gemini/antigravity-cli/settings.json', 'w') as f:
    json.dump(settings, f, indent=2)
