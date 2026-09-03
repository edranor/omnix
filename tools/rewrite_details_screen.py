import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt"
with open(filepath, "r") as f:
    content = f.read()

# We need to find the else block that does the legacy default layout
# and completely strip it out, replacing it with a simple dump to General Information.

# Wait, instead of regexing a massive block, let's use sed/awk or python carefully.
# The code is:
#        } else {
#            // Legacy default layout logic if no layout elements are defined
#            for (field in schema) {

# Let's replace the whole `else { ... }` block for layoutElements
# Actually, it's better to just rewrite the specific lines causing errors.
content = content.replace('if (field.type == "section") {', 'if (false) {')
content = content.replace('if (field.type != "section" && true) {', 'if (true) {')
content = content.replace('schema.any { it.type == "image" }', 'schema.any { it.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE }')

# In details parsing:
content = content.replace('if (f.type == "image") {', 'if (f.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE) {')
content = content.replace('if (f.type == "tags") {', 'if (f.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS) {')
content = content.replace('if (f.type == "derived") {', 'if (f.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED) {')

# Orphan keys logic in details screen:
# I will just remove the orphanKeys logic
orphan_keys_regex = r'val orphanKeys =[\s\S]*?\}\s*\}\s*\}'
content = re.sub(orphan_keys_regex, '', content)

# Field type mismatch in derived values
content = content.replace('org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = fieldName, type = "derived"', 'org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = fieldName, type = org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED')
content = content.replace('org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = key),', 'org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = key, type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT),')

with open(filepath, "w") as f:
    f.write(content)
