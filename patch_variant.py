import os
import json

d = os.path.expanduser("~/Documents/Omnix/Blueprints")
if os.path.exists(d):
    for fn in os.listdir(d):
        if fn.endswith(".json"):
            path = os.path.join(d, fn)
            with open(path, "r") as f:
                content = f.read()
            content = content.replace('"fix_variant"', '"dyn_variant"')
            with open(path, "w") as f:
                f.write(content)

with open("tools/bake_layouts.py", "r") as f:
    content = f.read()

# Add import_aliases to the variant field
content = content.replace(
    '{"name": "variant", "label": "Variant", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},',
    '{"name": "variant", "label": "Variant", "import_aliases": ["Variant"], "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},'
)

with open("tools/bake_layouts.py", "w") as f:
    f.write(content)
