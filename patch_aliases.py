with open("tools/bake_layouts.py", "r") as f:
    content = f.read()

content = content.replace(
    '{"name": "variant", "label": "Variant", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},',
    '{"name": "variant", "label": "Variant", "import_aliases": ["Variant"], "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},'
)
with open("tools/bake_layouts.py", "w") as f:
    f.write(content)
