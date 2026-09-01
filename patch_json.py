import os
import json

d = os.path.expanduser("~/Documents/Omnix/Blueprints")
if os.path.exists(d):
    for fn in os.listdir(d):
        if fn.endswith(".json"):
            path = os.path.join(d, fn)
            with open(path, "r") as f:
                content = f.read()
            # carefully replace "fields": with "template":
            content = content.replace('"fields":', '"template":')
            content = content.replace('"schemaDefinition":', '"formLayoutTemplate":')
            with open(path, "w") as f:
                f.write(content)
