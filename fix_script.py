import re

with open('shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt', 'r') as f:
    code = f.read()

# 1. Update getFieldValue signature and logic
code = code.replace(
    'fun getFieldValue(field: org.edranor.omnix.feature.catalog.domain.FieldDefinition): Triple<String, String?, String> {',
    'fun getFieldValue(field: org.edranor.omnix.feature.catalog.domain.FieldDefinition): DetailFieldData {'
)
code = code.replace(
    'if (field.type == "spacer") return Triple("Spacer", null, field.visibility.editor_width)',
    'if (field.type == "spacer") return DetailFieldData("Spacer", null, field.visibility.editor_width, field.wrap, field.visibility.alignment)'
)
code = code.replace(
    'if (field.type == "image") return Triple(field.name, "__IMAGE_GALLERY__", field.visibility.editor_width)',
    'if (field.type == "image") return DetailFieldData(field.name, "__IMAGE_GALLERY__", field.visibility.editor_width, field.wrap, field.visibility.alignment)'
)
code = code.replace(
    'return Triple(field.label ?: field.name, baseValue, field.visibility.editor_width)',
    'return DetailFieldData(field.label ?: field.name, baseValue, field.visibility.editor_width, field.wrap, field.visibility.alignment)'
)

# 2. Update usages of getFieldValue
code = code.replace(
    'val value = getFieldValue(fieldDef).second ?: ""',
    'val value = getFieldValue(fieldDef).value ?: ""'
)
code = code.replace(
    'fields.map { getFieldValue(it) }.filter { !it.second.isNullOrBlank() }',
    'fields.map { getFieldValue(it) }.filter { !it.value.isNullOrBlank() }'
)

# 3. Update DetailGrid
code = code.replace(
    'private fun DetailGrid(\n    items: List<Triple<String, String?, String>>',
    'private fun DetailGrid(\n    items: List<DetailFieldData>'
)
code = code.replace(
    'val validItems = items.filter { !it.second.isNullOrBlank() }',
    'val validItems = items.filter { !it.value.isNullOrBlank() }'
)
code = code.replace(
    'val fieldWidth = item.third.lowercase()',
    'val fieldWidth = item.widthCols.lowercase()'
)
code = code.replace(
    'DetailRow(item.first, item.second, itemSpans[index], labelWidth, refItem, onLoadImageBlob)',
    'DetailRow(item.label, item.value, itemSpans[index], labelWidth, refItem, onLoadImageBlob, item.wrap, item.alignment)'
)

# 4. Update DetailSection
code = code.replace(
    'private fun DetailSection(\n    title: String,\n    items: List<Triple<String, String?, String>>',
    'private fun DetailSection(\n    title: String,\n    items: List<DetailFieldData>'
)
code = code.replace(
    'Triple(it.name, it.value, "medium")',
    'DetailFieldData(it.name, it.value, "medium")'
)

# 5. Update DetailRow
code = code.replace(
    'onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,\n) {',
    'onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,\n    wrapValue: Boolean = true,\n    alignmentValue: String = "center"\n) {'
)
code = code.replace(
    'EmbeddedImageGallery(refItem, onLoadImageBlob, Modifier.fillMaxSize())',
    'val align = when (alignmentValue.lowercase()) { "start" -> androidx.compose.ui.Alignment.CenterStart; "end" -> androidx.compose.ui.Alignment.CenterEnd; else -> androidx.compose.ui.Alignment.Center }; EmbeddedImageGallery(refItem, onLoadImageBlob, Modifier.fillMaxSize(), align)'
)
code = re.sub(
    r'modifier = Modifier\.weight\(1f\),\n\s*\)',
    r'modifier = Modifier.weight(1f),\n                maxLines = if (wrapValue) Int.MAX_VALUE else 1,\n                overflow = if (wrapValue) androidx.compose.ui.text.style.TextOverflow.Clip else androidx.compose.ui.text.style.TextOverflow.Ellipsis\n            )',
    code
)

# 6. Update EmbeddedImageGallery
code = code.replace(
    'modifier: Modifier = Modifier,\n) {',
    'modifier: Modifier = Modifier,\n    alignment: androidx.compose.ui.Alignment = androidx.compose.ui.Alignment.Center\n) {'
)
code = code.replace(
    'modifier = modifier,\n            backgroundColor = null',
    'modifier = modifier,\n            alignment = alignment,\n            backgroundColor = null'
)
code = code.replace(
    'modifier = Modifier.fillMaxSize(),\n                    backgroundColor = null',
    'modifier = Modifier.fillMaxSize(),\n                    alignment = alignment,\n                    backgroundColor = null'
)

with open('shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt', 'w') as f:
    f.write(code)

