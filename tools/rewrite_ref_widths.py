import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt"
with open(filepath, "r") as f:
    content = f.read()

# 1. Change fieldsBySection definition
content = content.replace(
    "val fieldsBySection = mutableMapOf<String, MutableList<org.edranor.omnix.feature.catalog.domain.FieldDefinition>>()",
    "val fieldsBySection = mutableMapOf<String, MutableList<Pair<org.edranor.omnix.feature.catalog.domain.FieldDefinition, String>>>()"
)

# 2. Spacer addition
content = content.replace(
    """org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                                name = "Spacer_${element.id}",
                                type = "spacer",
                            ),""",
    """Pair(org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                                name = "Spacer_${element.id}",
                                type = "spacer",
                            ), "full")"""
)

# 3. Image addition
content = content.replace(
    """org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                                name = "ImageGallery",
                                type = "image",
                            ),""",
    """Pair(org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                                name = "ImageGallery",
                                type = "image",
                            ), element.width)"""
)

# 4. Field addition
content = content.replace(
    """fieldsBySection[currentSec]?.add(field)""",
    """fieldsBySection[currentSec]?.add(Pair(field, newWidth))"""
)
content = content.replace(
    """fieldsBySection[currentSec]?.add(
                                org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = fieldName, label = element.labelOverride),
                            )""",
    """fieldsBySection[currentSec]?.add(
                                Pair(org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = fieldName, label = element.labelOverride), element.width)
                            )"""
)

# 5. Legacy fallback logic (fallback to medium width)
content = content.replace(
    """fieldsBySection.getOrPut(sec) { mutableListOf() }.add(field)""",
    """fieldsBySection.getOrPut(sec) { mutableListOf() }.add(Pair(field, "medium"))"""
)
content = content.replace(
    """fieldsBySection.getOrPut(
                        defaultSection,
                    ) { mutableListOf() }.add(org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = key))""",
    """fieldsBySection.getOrPut(
                        defaultSection,
                    ) { mutableListOf() }.add(Pair(org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = key), "medium"))"""
)

# 6. Update getFieldValue signature and usages
content = content.replace(
    """fun getFieldValue(field: org.edranor.omnix.feature.catalog.domain.FieldDefinition): DetailFieldData {""",
    """fun getFieldValue(field: org.edranor.omnix.feature.catalog.domain.FieldDefinition, wStr: String = "medium"): DetailFieldData {"""
)
# Inside getFieldValue, replace "medium" with wStr, and "full" (which I added for image) with wStr
content = content.replace(
    """DetailFieldData(
                    "Spacer",
                    "BLANK_VALUE",
                    "medium",
                    false,
                    "center",
                    false,
                )""",
    """DetailFieldData(
                    "Spacer",
                    "BLANK_VALUE",
                    wStr,
                    false,
                    "center",
                    false,
                )"""
)
content = content.replace(
    """DetailFieldData(
                    field.name,
                    "__IMAGE_GALLERY__",
                    "full",
                    false,
                    "center",
                    false,
                )""",
    """DetailFieldData(
                    field.name,
                    "__IMAGE_GALLERY__",
                    wStr,
                    false,
                    "center",
                    false,
                )"""
)
content = content.replace(
    """DetailFieldData(
                    field.label ?: field.name,
                    derivedValue,
                    "medium",
                    false,
                    "center",
                    false,
                )""",
    """DetailFieldData(
                    field.label ?: field.name,
                    derivedValue,
                    wStr,
                    false,
                    "center",
                    false,
                )"""
)
content = content.replace(
    """DetailFieldData(
                field.label ?: field.name,
                baseValue,
                "medium",
                false,
                "center",
                false,
            )""",
    """DetailFieldData(
                field.label ?: field.name,
                baseValue,
                wStr,
                false,
                "center",
                false,
            )"""
)

# 7. Update the map calls
content = content.replace(
    """val value = getFieldValue(fieldDef).value ?: \"\"""",
    """val value = getFieldValue(fieldDef, "medium").value ?: \"\""""
)
content = content.replace(
    """val items = fields.map { getFieldValue(it) }""",
    """val items = fields.map { getFieldValue(it.first, it.second) }"""
)

with open(filepath, "w") as f:
    f.write(content)

print("Rewrote widths!")
