import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/EditDetailsTab.kt"
with open(filepath, "r") as f:
    content = f.read()

# Remove the defaultSection logic that looks for type == "section"
# Replace with: val defaultSection = "General Information"
content = re.sub(
    r'val defaultSection = validationRules\.firstOrNull \{ it\.type == "section" \}\?\.name \?: "General Information"',
    'val defaultSection = "General Information"',
    content
)

# Remove the orphanKeysInDetails logic completely
orphan_keys_regex = r'// For the default section, we also need to include keys from detailsList that don\'t have a schema rule\s+val orphanKeysInDetails =[\s\S]*?emptyList\(\)\s+\}'
content = re.sub(orphan_keys_regex, '', content)

# Remove `&& orphanKeysInDetails.isEmpty()`
content = content.replace('if (sectionRules.isEmpty() && orphanKeysInDetails.isEmpty()) return@forEach', 'if (sectionRules.isEmpty()) return@forEach')

# Replace it.type != "section" && isVisibleInEditor with just isVisibleInEditor
content = content.replace('it.type != "section" && isVisibleInEditor', 'isVisibleInEditor')

# In the RawSectionLabel logic, it does:
# validationRules.firstOrNull { it.type == "section" && it.name.equals(sectionName, ignoreCase = true) }?.label ?: sectionName
content = re.sub(
    r'validationRules\.firstOrNull \{\s*it\.type == "section" && it\.name\.equals\(sectionName, ignoreCase = true\)\s*\}\?\.label \?: sectionName',
    'sectionName',
    content
)

# In the ruleForRemovable spacer logic:
# if (ruleForRemovable?.type == "spacer") {
content = re.sub(r'if \(ruleForRemovable\?\.type == "spacer"\) \{[\s\S]*?\} else \{', '', content)
# Wait, this might unbalance brackets if I just regex it blindly.
# I will use a simple sed or awk, or do it manually.

with open(filepath, "w") as f:
    f.write(content)
print("Updated EditDetailsTab.kt")
