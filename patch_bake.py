import re

with open("tools/bake_layouts.py", "r") as f:
    content = f.read()

content = content.replace(
    'layouts[cat_name] = json.dumps(parsed)',
    'layouts[cat_name] = json.dumps(parsed, indent=2)'
)

with open("tools/bake_layouts.py", "w") as f:
    f.write(content)
