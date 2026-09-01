import re

with open("tools/bake_layouts.py", "r") as f:
    content = f.read()

content = content.replace("FALLBACKS", "FACTORY_LAYOUT_BLUEPRINTS")
content = content.replace("GENERIC_SCHEMA", "GENERIC_FORM_LAYOUT_TEMPLATE")
content = content.replace("BASE_SCHEMA", "BASE_FORM_LAYOUT_TEMPLATE")
content = content.replace("STAMP_SCHEMA", "STAMP_FORM_LAYOUT_TEMPLATE")
content = content.replace("COIN_SCHEMA", "COIN_FORM_LAYOUT_TEMPLATE")
content = content.replace("BANKNOTE_SCHEMA", "BANKNOTE_FORM_LAYOUT_TEMPLATE")
content = content.replace('"schemaDefinition"', '"formLayoutTemplate"')

with open("tools/bake_layouts.py", "w") as f:
    f.write(content)
