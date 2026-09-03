import re

# 1. shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/DetailLayoutSettingsPanel.kt
file1 = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/DetailLayoutSettingsPanel.kt"
with open(file1, "r") as f:
    content = f.read()

# We need to remove the block that renders the Checkbox for showVariantDescription.
# Let's use regex to remove the Row block containing "Show Description in Variant Tab"
pattern1 = r'Row\(\s*modifier = Modifier.fillMaxWidth\(\).padding\(horizontal = Dimens.paddingSmall, vertical = 0.dp\),\s*verticalAlignment = Alignment.CenterVertically,\s*\)\s*\{\s*androidx.compose.material3.Checkbox\(\s*checked = detailSettings.showVariantDescription,\s*onCheckedChange = \{ onUpdateDetailSettings\(detailSettings.copy\(showVariantDescription = it\)\) \},\s*\)\s*Spacer\(modifier = Modifier.width\(8.dp\)\)\s*val variantLabel =[\s\S]*?Text\("Show Description in Variant Tab", style = MaterialTheme.typography.bodyMedium\)\s*\}'
content = re.sub(pattern1, '', content)

with open(file1, "w") as f:
    f.write(content)


# 2. shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt
file2 = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt"
with open(file2, "r") as f:
    content = f.read()

pattern2 = r'if \(detailSettings.showVariantDescription\) \{[\s\S]*?variant\.details\["Description"\]\?\.jsonPrimitive\?\.content\?\.takeIf \{ it\.isNotBlank\(\) \}\?\.let \{ desc ->[\s\S]*?val formattedDesc = desc\.lowercase\(\)\.replaceFirstChar \{ if \(it\.isLowerCase\(\)\) it\.titlecase\(\) else it\.toString\(\) \}[\s\S]*?Text\([\s\S]*?text = formattedDesc,[\s\S]*?style = MaterialTheme\.typography\.bodySmall,[\s\S]*?color = MaterialTheme\.colorScheme\.onSurfaceVariant,[\s\S]*?fontStyle = androidx\.compose\.ui\.text\.font\.FontStyle\.Italic,[\s\S]*?\)[\s\S]*?\}[\s\S]*?\}'
content = re.sub(pattern2, '', content)

with open(file2, "w") as f:
    f.write(content)


# 3. shared/src/commonMain/kotlin/org/edranor/omnix/ui/components/table/LayoutSettings.kt
file3 = "shared/src/commonMain/kotlin/org/edranor/omnix/ui/components/table/LayoutSettings.kt"
with open(file3, "r") as f:
    content = f.read()
content = re.sub(r'val showVariantDescription: Boolean = true,\s*', '', content)
with open(file3, "w") as f:
    f.write(content)


# 4. shared/src/commonMain/kotlin/org/edranor/omnix/ui/components/table/LayoutSettingsManager.kt
file4 = "shared/src/commonMain/kotlin/org/edranor/omnix/ui/components/table/LayoutSettingsManager.kt"
with open(file4, "r") as f:
    content = f.read()
content = re.sub(r'showVariantDescription = layout\.properties\["showVariantDescription"\]\?\.toBooleanStrictOrNull\(\) \?: true,\s*', '', content)
content = re.sub(r'props\["showVariantDescription"\] = settings\.showVariantDescription\.toString\(\)', 'props.remove("showVariantDescription")', content)
with open(file4, "w") as f:
    f.write(content)


print("Done replacing.")
