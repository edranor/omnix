import re

file_path = 'shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/VariantBadges.kt'
with open(file_path, 'r') as f:
    content = f.read()

# Add hasPills tracking
content = content.replace("        if (item.majorVariantRootSourceRef != null && onLoadMajorVariants != null) {", "        var hasPills = false\n        if (item.majorVariantRootSourceRef != null && onLoadMajorVariants != null) {\n            hasPills = true")
content = content.replace("        if (item.minorVariantRootSourceRef != null && onLoadMinorVariants != null) {", "        if (item.minorVariantRootSourceRef != null && onLoadMinorVariants != null) {\n            hasPills = true")
content = content.replace("        if (item.overprintRootSourceRef != null && onLoadOverprintVariants != null) {", "        if (item.overprintRootSourceRef != null && onLoadOverprintVariants != null) {\n            hasPills = true")

# Add fallback at the end of the Row block
block = """                },
            )
        }
    }
}"""
new_block = """                },
            )
        }
        
        if (!hasPills && fallbackText != null) {
            Text(text = fallbackText, style = MaterialTheme.typography.bodyMedium)
        }
    }
}"""
content = content.replace(block, new_block)

with open(file_path, 'w') as f:
    f.write(content)
