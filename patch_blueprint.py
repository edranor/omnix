import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/BlueprintManagerScreen.kt", "r") as f:
    content = f.read()

# Replace any occurrence of `availableLayouts?.layouts?.any { it.scope.name == "SOME_SCOPE" }`
# with `(availableLayouts?.layouts?.any { it.scope.name == "SOME_SCOPE" } ?: true)`
# BUT ONLY if it's not already followed by ` ?: true)`

# First clean up the mess I made (remove ` ?: true`)
content = re.sub(r' \?: true', '', content)

# Now add ` ?: true)` and wrap in parenthesis
content = re.sub(r'(availableLayouts\?\.layouts\?\.any \{ it\.scope\.name == "[^"]+" \})', r'(\1 ?: true)', content)

# Also fix `availableLayouts == null || availableLayouts.layouts.any { ... }`
# wait, there's none left I think.

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/BlueprintManagerScreen.kt", "w") as f:
    f.write(content)
