import os
import glob

replacements = [
    ('is_watermark', 'is_alt_image'),
    ('isWatermark', 'isAltImage'),
    ('watermarkImage', 'altImage'),
    ('watermark_image_path', 'alt_image_path'),
    ('updateImageWatermark', 'updateImageAltState'),
    ('toggleImageWatermark', 'toggleAltImage'),
    ('setImageWatermark', 'setAltImage'),
    ('onToggleWatermark', 'onToggleAltImage'),
    ('new_image_is_watermark', 'new_image_is_alt_image'),
    ('newImageIsWatermark', 'newImageIsAltImage'),
    ('toggleWatermark', 'toggleAltImage'),
]

kotlin_files = glob.glob('shared/src/commonMain/kotlin/**/*.kt', recursive=True)
sqldelight_files = glob.glob('shared/src/commonMain/sqldelight/**/*.sq', recursive=True)

for filepath in kotlin_files + sqldelight_files:
    if "AdvancedSearchDialog.kt" in filepath or "AdvancedSortDialog.kt" in filepath:
        # Don't touch stamp physical data properties UI here
        continue

    with open(filepath, "r") as f:
        content = f.read()

    new_content = content
    for old, new in replacements:
        new_content = new_content.replace(old, new)
        
    # Manual UI string replacements
    if "ImageCard.kt" in filepath:
        new_content = new_content.replace('Text("Watermark")', 'Text("Alt Image")')
        new_content = new_content.replace('Text("Wmk"', 'Text("Alt"')

    if new_content != content:
        with open(filepath, "w") as f:
            f.write(new_content)
        print(f"Updated {filepath}")

