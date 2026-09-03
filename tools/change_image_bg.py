import os
import glob

# For all UI components with `imageBackground: String = "black"`, replace with `"white"`
files = glob.glob('shared/src/commonMain/kotlin/**/*.kt', recursive=True)

for filepath in files:
    with open(filepath, "r") as f:
        content = f.read()

    new_content = content
    # Replace parameter defaults
    new_content = new_content.replace('imageBackground: String = "black"', 'imageBackground: String = "white"')
    new_content = new_content.replace('imageBackground = "black"', 'imageBackground = "white"')
    
    # In LayoutSettings.kt
    new_content = new_content.replace('val defaultImageBackground: String = "black"', 'val defaultImageBackground: String = "white"')
    
    # In ColumnSettingsPanel.kt
    new_content = new_content.replace('(currentValue ?: "black")', '(currentValue ?: "white")')
    new_content = new_content.replace('listOf("black", "white", "transparent")', 'listOf("white", "black", "transparent")')

    if new_content != content:
        with open(filepath, "w") as f:
            f.write(new_content)
        print(f"Updated {filepath}")
