import re

file_path = "/home/robert/IdeaProjects/omnix/shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt"
with open(file_path, "r") as f:
    content = f.read()

replacement = """        val align =
            when (alignmentValue.lowercase()) {
                "start" -> androidx.compose.ui.Alignment.CenterStart
                "end" -> androidx.compose.ui.Alignment.CenterEnd
                else -> androidx.compose.ui.Alignment.Center
            }

        var resolvedCaption = label
        if (label != "ImageGallery" && label.isNotBlank()) {
            val regex = Regex("\\\\\\{([^}]+)\\\\\\}")
            regex.findAll(label).forEach { match ->
                val fieldName = match.groupValues[1].trim()
                val cleanFieldName = if (fieldName.startsWith("item.", ignoreCase = true)) fieldName.substring(5) else fieldName

                val normalizedName =
                    when (cleanFieldName.lowercase().replace("_", " ")) {
                        "catalog ref", "catalog code", "source ref" -> org.edranor.omnix.feature.catalog.domain.FixedFields.CATALOG_REF
                        "issue date" -> org.edranor.omnix.feature.catalog.domain.FixedFields.ISSUE_DATE
                        "face value" -> org.edranor.omnix.feature.catalog.domain.FixedFields.FACE_VALUE
                        "variant description" -> org.edranor.omnix.feature.catalog.domain.FixedFields.VARIANT_DESCRIPTION
                        else -> cleanFieldName
                    }
                
                val itemContext = kotlinx.serialization.json.Json.encodeToJsonElement(org.edranor.omnix.feature.catalog.domain.ReferenceItemModel.serializer(), refItem)
                val resolvedValue = org.edranor.omnix.feature.catalog.domain.JsonPathResolver.resolve(itemContext, normalizedName) ?: ""
                resolvedCaption = resolvedCaption.replace(match.value, resolvedValue)
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = align,
        ) {
            Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                Card(
                    modifier = Modifier.wrapContentWidth().heightIn(max = 250.dp),
                    colors =
                        androidx.compose.material3.CardDefaults.cardColors(
                            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = androidx.compose.material3.MaterialTheme.shapes.medium,
                ) {
                    EmbeddedImageGallery(refItem, onLoadImageBlob, imageBackground, Modifier.heightIn(max = 250.dp), align)
                }
                if (resolvedCaption != "ImageGallery" && resolvedCaption.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = resolvedCaption, style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }"""

pattern = re.compile(r'val align =\s*when \(alignmentValue\.lowercase\(\)\) \{\s*"start" -> androidx\.compose\.ui\.Alignment\.CenterStart\s*"end" -> androidx\.compose\.ui\.Alignment\.CenterEnd\s*else -> androidx\.compose\.ui\.Alignment\.Center\s*\}\s*Box\(\s*modifier = Modifier\.fillMaxWidth\(\),\s*contentAlignment = align,\s*\) \{\s*Card\(\s*modifier = Modifier\.wrapContentWidth\(\)\.heightIn\(max = 250\.dp\),\s*colors =\s*androidx\.compose\.material3\.CardDefaults\.cardColors\(\s*containerColor = androidx\.compose\.material3\.MaterialTheme\.colorScheme\.surfaceVariant,\s*\),\s*elevation = androidx\.compose\.material3\.CardDefaults\.cardElevation\(defaultElevation = 2\.dp\),\s*shape = androidx\.compose\.material3\.MaterialTheme\.shapes\.medium,\s*\) \{\s*EmbeddedImageGallery\(refItem, onLoadImageBlob, imageBackground, Modifier\.heightIn\(max = 250\.dp\), align\)\s*\}\s*\}')
content = pattern.sub(replacement, content)

with open(file_path, "w") as f:
    f.write(content)

print("Patched DetailRow caption!")
