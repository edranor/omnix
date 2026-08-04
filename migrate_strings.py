import os
import re

ui_dir = "shared/src/commonMain/kotlin/org/edranor/timbrix/ui"
strings_xml_path = "shared/src/commonMain/composeResources/values/strings.xml"

# Find all Kotlin files
kt_files = []
for root, _, files in os.walk(ui_dir):
    for f in files:
        if f.endswith(".kt"):
            kt_files.append(os.path.join(root, f))

# We'll build up a dictionary of new strings: key -> value
# We'll use file name + incremental number for keys to avoid collisions, or a descriptive key.
extracted_strings = {}

def sanitize_key(s):
    # Convert string to a valid XML key
    s = s.lower()
    s = re.sub(r'[^a-z0-9]+', '_', s)
    s = s.strip('_')
    if not s:
        s = "str"
    if s[0].isdigit():
        s = "str_" + s
    # max length
    return s[:30]

total_replacements = 0

for file_path in kt_files:
    with open(file_path, "r", encoding="utf-8") as f:
        content = f.read()

    # Regex to find Text("some string")
    # We should only match double quoted strings without string interpolation (no $) for simplicity.
    # If it has $, we skip it for manual fixing or leave it as is.
    
    # We will find `Text("...")`
    def replacer_text(match):
        global total_replacements
        full_match = match.group(0)
        prefix = match.group(1)
        text_val = match.group(2)
        suffix = match.group(3)
        
        if '$' in text_val:
            return full_match # Skip interpolation
            
        key = sanitize_key(text_val)
        
        # Ensure unique key
        original_key = key
        counter = 1
        while key in extracted_strings and extracted_strings[key] != text_val:
            key = f"{original_key}_{counter}"
            counter += 1
            
        extracted_strings[key] = text_val
        total_replacements += 1
        
        return f'{prefix}stringResource(Res.string.{key}){suffix}'

    # Regex for Text("string")
    new_content = re.sub(r'(Text\s*\(\s*)"([^"\$]+)"(\s*\)|\s*,)', replacer_text, content)
    
    # Regex for TooltipIconButton(text = "string")
    def replacer_tooltip(match):
        global total_replacements
        full_match = match.group(0)
        prefix = match.group(1)
        text_val = match.group(2)
        
        if '$' in text_val:
            return full_match
            
        key = sanitize_key(text_val)
        original_key = key
        counter = 1
        while key in extracted_strings and extracted_strings[key] != text_val:
            key = f"{original_key}_{counter}"
            counter += 1
            
        extracted_strings[key] = text_val
        total_replacements += 1
        
        return f'{prefix}stringResource(Res.string.{key})'
        
    new_content = re.sub(r'(TooltipIconButton\s*\(\s*.*text\s*=\s*)"([^"\$]+)"', replacer_tooltip, new_content)
    
    if new_content != content:
        # We need to ensure we import Res and stringResource
        if "import timbrix_kmp.shared.generated.resources.Res" not in new_content:
            # find first import
            new_content = re.sub(r'(import [^\n]+\n)', r'\1import timbrix_kmp.shared.generated.resources.*\nimport org.jetbrains.compose.resources.stringResource\n', new_content, count=1)
            
        with open(file_path, "w", encoding="utf-8") as f:
            f.write(new_content)

print(f"Total replacements: {total_replacements}")

if total_replacements > 0:
    # Update strings.xml
    with open(strings_xml_path, "w", encoding="utf-8") as f:
        f.write('<?xml version="1.0" encoding="utf-8"?>\n')
        f.write('<resources>\n')
        for key, val in extracted_strings.items():
            # escape xml
            val_escaped = val.replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;').replace("'", "\\'").replace('"', '&quot;')
            f.write(f'    <string name="{key}">{val_escaped}</string>\n')
        f.write('</resources>\n')
