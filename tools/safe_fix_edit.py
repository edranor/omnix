import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/EditDetailsTab.kt"
with open(filepath, "r") as f:
    content = f.read()

# Replace the default section val assignment
content = re.sub(
    r'val defaultSection = validationRules\.firstOrNull \{ it\.type == "section" \}\?\.name \?: "General Information"',
    'val defaultSection = "General Information"',
    content
)

content = content.replace('it.type != "section" && isVisibleInEditor', 'isVisibleInEditor')

# The orphan keys logic in EditDetailsTab - let's just make the lists empty so we don't break brackets
content = content.replace('val orphanKeysInDetails =', 'val orphanKeysInDetails = if(false) listOf<String>() else')
content = content.replace('val orphanKeysExist =', 'val orphanKeysExist = false //')

# Raw section label
content = re.sub(
    r'validationRules\.firstOrNull \{\s*it\.type == "section" && it\.name\.equals\(sectionName, ignoreCase = true\)\s*\}\?\.label \?: sectionName',
    'sectionName',
    content
)

# And Spacer removal check
content = content.replace('if (ruleForRemovable?.type == "spacer") {', 'if (false) {')

with open(filepath, "w") as f:
    f.write(content)
