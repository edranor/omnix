import re
import os

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt", "r") as f:
    content = f.read()

# match "stamps" to """{ ... }"""
matches = re.finditer(r'"([^"]+)" to """(\{.*?\})""",', content, re.DOTALL)
out_dir = os.path.expanduser("~/Documents/Omnix/Blueprints")
os.makedirs(out_dir, exist_ok=True)

for m in matches:
    name = m.group(1)
    json_str = m.group(2)
    with open(os.path.join(out_dir, f"{name}_layouts.json"), "w") as out:
        out.write(json_str)
        print(f"Extracted {name}")

