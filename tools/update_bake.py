import json
with open('tools/bake_layouts.py', 'r') as f:
    content = f.read()

# Replace Image Gallery in CORE_FIELDS with nothing, since Images is already there.
# Wait, Images is at the end of CORE_FIELDS. We should just remove Image Gallery from CORE_FIELDS.
content = content.replace('"Country", "Image Gallery", "Issue Date"', '"Country", "Issue Date"')

# Replace the Images definition to use the Image Gallery scopes
old_images = '{"name": "Images", "label": "Images", "type": "image", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}, "edit": {"visible": False}, "list": {"visible": False}, "inventory": {"visible": False}}},'
new_images = '{"name": "Images", "label": "Images", "type": "image", "section": "{catalog_ref} {title}", "scopes": {"detail": {"width": "full", "alignment": "center"}, "edit": {"visible": False, "width": "full"}, "list": {"visible": False}, "inventory": {"visible": False}}},'
content = content.replace(old_images, new_images)

# Delete Image Gallery from ORIGINAL_FIELDS
old_gallery = '  {"name": "Image Gallery", "label": "Gallery", "type": "image", "section": "{catalog_ref} {title}", "scopes": {"detail": {"width": "full", "alignment": "center"}, "edit": {"visible": False, "width": "full"}, "list": {"visible": False}, "inventory": {"visible": False}}},\n'
content = content.replace(old_gallery, '')

with open('tools/bake_layouts.py', 'w') as f:
    f.write(content)
print("Updated bake_layouts.py")
