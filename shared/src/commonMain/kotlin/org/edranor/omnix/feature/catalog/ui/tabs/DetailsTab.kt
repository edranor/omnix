package org.edranor.omnix.feature.catalog.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.*
import org.edranor.omnix.feature.catalog.ui.components.*
import org.edranor.omnix.theme.Dimens

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun DetailsTab(
    item: ReferenceItemModel,
    detailSettings: org.edranor.omnix.ui.components.table.DetailLayoutSettings? = null,
    onLoadImageBlob: suspend (String) -> ByteArray?,
    schema: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>,
    showCatalogsSection: Boolean = false,
    showTagsSection: Boolean = false,
    allTags: List<String> = emptyList(),
    onToggleTag: ((String, Boolean) -> Unit)? = null,
    tagsFieldName: String = "",
    aliases: List<String> = emptyList(),
    imageBackground: String = "white",
    columnAlignments: Map<String, org.edranor.omnix.ui.components.table.ColumnAlignment> = emptyMap(),
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.paddingLarge, vertical = Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        val sections = mutableListOf<String>()
        val defaultSection =
            "" +
                "General Information"
        val fieldsBySection = mutableMapOf<String, MutableList<Pair<org.edranor.omnix.feature.catalog.domain.FieldDefinition, String>>>()

        val finalSections = mutableListOf<String>()

        if (detailSettings != null && detailSettings.layoutElements.isNotEmpty()) {
            var currentSec = defaultSection

            detailSettings.layoutElements.forEach { element ->
                when (element) {
                    is org.edranor.omnix.ui.components.table.SectionNode -> {
                        currentSec = element.name
                        if (!finalSections.contains(currentSec)) {
                            finalSections.add(currentSec)
                        }
                        if (fieldsBySection[currentSec] == null) fieldsBySection[currentSec] = mutableListOf()
                    }
                    is org.edranor.omnix.ui.components.table.SpacerNode -> {
                        if (fieldsBySection[currentSec] == null) {
                            fieldsBySection[currentSec] = mutableListOf()
                            if (!finalSections.contains(currentSec)) finalSections.add(currentSec)
                        }
                        fieldsBySection[currentSec]?.add(
                            Pair(
                                org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                                    name = "Spacer_${element.id}",
                                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                                ),
                                "full",
                            ),
                        )
                    }
                    is org.edranor.omnix.ui.components.table.ImageNode -> {
                        if (fieldsBySection[currentSec] == null) {
                            fieldsBySection[currentSec] = mutableListOf()
                            if (!finalSections.contains(currentSec)) finalSections.add(currentSec)
                        }
                        fieldsBySection[currentSec]?.add(
                            Pair(
                                org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                                    name = "ImageGallery",
                                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE,
                                ),
                                element.width,
                            ),
                        )
                    }
                    is org.edranor.omnix.ui.components.table.FieldNode -> {
                        val fieldName = element.id
                        var field = schema.find { it.name.equals(fieldName, ignoreCase = true) }

                        if (fieldsBySection[currentSec] == null) {
                            fieldsBySection[currentSec] = mutableListOf()
                            if (!finalSections.contains(currentSec)) finalSections.add(currentSec)
                        }

                        if (field != null) {
                            // Apply overrides
                            if (element.labelOverride != null) {
                                field = field.copy(label = element.labelOverride)
                            }

                            val widthMap =
                                mapOf(
                                    "x-small" to "x-small",
                                    "small" to "small",
                                    "medium" to "medium",
                                    "large" to "large",
                                    "x-large" to "x-large",
                                    "full" to "full",
                                )
                            val newWidth = widthMap[element.width.lowercase()] ?: "medium"

                            field =
                                field.copy()
                            fieldsBySection[currentSec]?.add(Pair(field, newWidth))
                        } else {
                            fieldsBySection[currentSec]?.add(
                                Pair(
                                    org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                                        name = fieldName,
                                        label = element.labelOverride,
                                    ),
                                    element.width,
                                ),
                            )
                        }
                    }
                }
            }

            // Cleanup empty sections (except Images which has its own rendering block)
            val iterator = finalSections.iterator()
            while (iterator.hasNext()) {
                val sec = iterator.next()
                if (sec != "Images" && fieldsBySection[sec].isNullOrEmpty()) {
                    iterator.remove()
                }
            }
        } else {
            // Legacy default layout logic if no layout elements are defined
            for (field in schema) {
                if (false) {
                    sections.add(field.name)
                }

                if (true) {
                    val sec = defaultSection
                    fieldsBySection.getOrPut(sec) { mutableListOf() }.add(Pair(field, "medium"))
                }
            }

            for (sec in fieldsBySection.keys) {
                // No longer sort by in_details
            }

            val orphanKeys =
                if (false) {
                    emptyList<String>()
                } else {
                    item.details.keys.filter { key ->
                        key != "_user_added_keys" &&
                            schema.none {
                                it.name.equals(key, ignoreCase = true) || it.import_aliases?.any {
                                        a ->
                                    a.equals(key, ignoreCase = true)
                                } == true
                            }
                    }.sorted()
                }
            if (false) {
                orphanKeys.forEach { key ->
                    fieldsBySection.getOrPut(
                        defaultSection,
                    ) {
                        mutableListOf()
                    }.add(
                        Pair(
                            org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                                name = key,
                                type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                            ),
                            "medium",
                        ),
                    )
                }
            }

            val orderedSections = mutableListOf<String>()
            sections.forEach { if (it.lowercase() != defaultSection.lowercase()) orderedSections.add(it) }

            if (sections.isNotEmpty() || !fieldsBySection[defaultSection].isNullOrEmpty()) {
                orderedSections.add(defaultSection)
            }
            val hasImages =
                orderedSections.any {
                    it.equals("Images", ignoreCase = true)
                } || schema.any { it.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE }
            finalSections.addAll(orderedSections)
            if (!hasImages) {
                if (finalSections.isNotEmpty()) {
                    finalSections.add(1, "Images")
                } else {
                    finalSections.add("Images")
                }
            }
        }

        val itemContext =
            remember(item) {
                kotlinx.serialization.json.Json.encodeToJsonElement(
                    org.edranor.omnix.feature.catalog.domain.ReferenceItemModel.serializer(),
                    item,
                ) as kotlinx.serialization.json.JsonObject
            }

        fun getFieldValue(
            field: org.edranor.omnix.feature.catalog.domain.FieldDefinition,
            wStr: String = "medium",
        ): DetailFieldData {
            val key = field.name
            if (field.name.startsWith("Spacer_")) {
                return DetailFieldData(
                    "Spacer",
                    "BLANK_VALUE",
                    wStr,
                    false,
                    "center",
                    false,
                )
            }
            if (field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE) {
                return DetailFieldData(
                    field.name,
                    "__IMAGE_GALLERY__",
                    wStr,
                    false,
                    "center",
                    false,
                )
            }

            if (field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED && !field.template.isNullOrBlank()) {
                var derivedValue = field.template ?: ""
                val regex = Regex("\\$?\\{([^}]+)\\}")
                regex.findAll(derivedValue).forEach { match ->
                    val tokenStr = match.groupValues[1]
                    val parts = tokenStr.split("|", limit = 2)
                    val fieldName = parts[0].trim()
                    val fallback = if (parts.size > 1) parts[1] else ""

                    val cleanFieldName = if (fieldName.startsWith("item.", ignoreCase = true)) fieldName.substring(5) else fieldName
                    val mappedFieldName = org.edranor.omnix.feature.catalog.domain.FormulaBindings.resolveAlias(cleanFieldName)
                    val fieldDef =
                        schema.firstOrNull { it.name.equals(mappedFieldName, ignoreCase = true) }
                            ?: org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = mappedFieldName, type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT)

                    var valStr = getFieldValue(fieldDef).value ?: ""
                    if (valStr.isBlank() || valStr == "n/a") valStr = fallback
                    derivedValue = derivedValue.replace(match.value, valStr)
                }

                val fieldNode =
                    detailSettings?.layoutElements?.filterIsInstance<org.edranor.omnix.ui.components.table.FieldNode>()?.find {
                        it.id.equals(field.name, ignoreCase = true)
                    }
                val finalAlign = fieldNode?.alignment ?: columnAlignments[field.name]?.name?.lowercase() ?: "left"

                return DetailFieldData(
                    field.label ?: field.name,
                    derivedValue,
                    wStr,
                    false,
                    finalAlign,
                    false,
                )
            }

            val baseValue =
                when (key.lowercase()) {
                    "country" -> item.displayCountry
                    "title" -> item.title
                    "catalog_code" -> item.catalogCode ?: "n/a"
                    "source id", "source_id", "source_ref" -> item.sourceRef
                    "data_source" -> item.sourceFullName ?: item.sourceCode
                    "data_source_code" -> item.sourceCode
                    "publisher" -> item.defaultCatalogFullName ?: item.defaultCatalogName
                    "issue date", "issue_date", "issued" -> item.issueDate
                    "issue year", "issue_year" -> item.issueYear?.toString() ?: ""
                    "face value", "face_value" -> item.displayFaceValue
                    "denomination" -> item.displayDenominationName
                    "variant", "major_variant", "minor_variant", "overprint" -> item.majorVariantRootSourceRef ?: item.minorVariantRootSourceRef ?: item.overprintRootSourceRef
                    else -> {
                        val aliases = field.import_aliases ?: emptyList()
                        var v = item.details[key]?.jsonPrimitive?.content ?: aliases.firstNotNullOfOrNull { item.details[it]?.jsonPrimitive?.content }
                        if (v == null) {
                            v = org.edranor.omnix.feature.catalog.domain.JsonPathResolver.resolve(itemContext, key)
                        }
                        v
                    }
                }
            val fieldNode =
                detailSettings?.layoutElements?.filterIsInstance<org.edranor.omnix.ui.components.table.FieldNode>()?.find {
                    it.id.equals(field.name, ignoreCase = true)
                }
            val finalAlign = fieldNode?.alignment ?: columnAlignments[field.name]?.name?.lowercase() ?: "left"
            val wrapValue = fieldNode?.wrap ?: true

            return DetailFieldData(
                field.label ?: field.name,
                baseValue,
                wStr,
                wrapValue,
                finalAlign,
                false,
            )
        }

        fun resolveTitle(template: String): String {
            var result = template
            val regex = Regex("\\$?\\{([^}]+)\\}")
            regex.findAll(template).forEach { match ->
                val fieldName = match.groupValues[1].trim()
                val cleanFieldName = if (fieldName.startsWith("item.", ignoreCase = true)) fieldName.substring(5) else fieldName

                val normalizedName = cleanFieldName

                val fieldDef =
                    schema.firstOrNull { it.name.equals(normalizedName, ignoreCase = true) }
                        ?: org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = normalizedName, type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT)
                val value = getFieldValue(fieldDef, "medium").value ?: ""
                result = result.replace(match.value, value)
            }
            return result
        }

        val panelRows = mutableListOf<List<Pair<org.edranor.omnix.feature.catalog.domain.FieldDefinition, String>>>()
        var currentRow = mutableListOf<Pair<org.edranor.omnix.feature.catalog.domain.FieldDefinition, String>>()
        var currentRowCols = 0

        finalSections.forEach { secName ->
            val isImages = secName.equals("Images", ignoreCase = true)
            val defaultWidth = if (isImages) "small" else "full"

            val secDef =
                schema.firstOrNull { it.name.equals(secName, ignoreCase = true) }
                    ?: org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = secName, type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT)

            val widthStr = if (secName.equals("Images", ignoreCase = true)) "small" else "full"
            val cols =
                when (widthStr.lowercase()) {
                    "tiny" -> 2
                    "x-small" -> 3
                    "small" -> 4
                    "medium" -> 6
                    "large" -> 8
                    "x-large" -> 9
                    "full" -> 12
                    else -> 6
                }

            if (currentRowCols + cols > 12 && currentRow.isNotEmpty()) {
                panelRows.add(currentRow)
                currentRow = mutableListOf()
                currentRowCols = 0
            }
            currentRow.add(Pair(secDef, secName))
            currentRowCols += cols
        }
        if (currentRow.isNotEmpty()) {
            panelRows.add(currentRow)
        }

        panelRows.forEach { rowPanels ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
                verticalAlignment = Alignment.Top,
            ) {
                var rowTotalCols = 0
                rowPanels.forEach { (secDef, secName) ->

                    val wStr = if (secName.equals("Images", ignoreCase = true)) "small" else "full"
                    val cols =
                        when (wStr.lowercase()) {
                            "tiny" -> 2
                            "x-small" -> 3
                            "small" -> 4
                            "medium" -> 6
                            "large" -> 8
                            "x-large" -> 9
                            "full" -> 12
                            else -> 6
                        }
                    rowTotalCols += cols

                    Box(modifier = Modifier.weight(cols.toFloat())) {
                        val fields = fieldsBySection[secName] ?: emptyList()
                        val items = fields.map { getFieldValue(it.first, it.second) }
                        val secLabel = secDef.label ?: secName
                        DetailSection(
                            title = resolveTitle(secLabel),
                            items = items,
                            refItem = item,
                            onLoadImageBlob = onLoadImageBlob,
                            columns =
                                if (cols >= 8) {
                                    3
                                } else if (cols >= 6) {
                                    2
                                } else {
                                    1
                                },
                            imageBackground = imageBackground,
                        )
                    }
                }

                if (rowTotalCols < 12) {
                    Spacer(modifier = Modifier.weight((12 - rowTotalCols).toFloat()))
                }
            }
        }

        if (showCatalogsSection) {
            if (item.allCatalogs.isNotEmpty()) {
                DetailSection(
                    title = "Catalog References",
                    items = item.allCatalogs.sortedBy { it.name }.map { DetailFieldData(it.name, it.value, "small") },
                    columns = 3,
                    arrangeVertically = false,
                )
            } else {
                Text("No catalog references available", style = MaterialTheme.typography.bodyLarge)
            }
        }

        if (showTagsSection) {
            TagsSection(item, allTags, onToggleTag, tagsFieldName, aliases, showUnassigned = false)
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun DetailGrid(
    items: List<DetailFieldData>,
    refItem: ReferenceItemModel? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    columns: Int = 2,
    arrangeVertically: Boolean = false,
    imageBackground: String = "white",
) {
    val validItems = items.filter { !it.value.isNullOrBlank() || it.value == "BLANK_VALUE" || it.showIfEmpty }
    if (validItems.isEmpty()) return

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val sectionWidth = maxWidth
        val labelWidth = maxOf(90.dp, sectionWidth * (1.8f / 12f))

        val itemSpans =
            validItems.map { item ->
                val fieldWidth = item.widthCols.lowercase()
                when (fieldWidth) {
                    "tiny", "x-small" -> 3
                    "small" -> 4
                    "medium" -> 6
                    "large" -> 8
                    "x-large" -> 9
                    "full" -> 12
                    else -> 6 // defaults to medium
                }
            }

        DetailGridLayout(
            modifier = Modifier.fillMaxWidth(),
            columns = 12,
            horizontalSpacing = Dimens.paddingLarge,
            verticalSpacing = Dimens.paddingMedium,
            columnSpans = itemSpans,
        ) {
            validItems.forEachIndexed { index, item ->
                DetailRow(item.label, item.value, itemSpans[index], labelWidth, refItem, onLoadImageBlob, item.wrap, item.alignment, imageBackground = imageBackground)
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun DetailSection(
    title: String,
    items: List<DetailFieldData>,
    refItem: ReferenceItemModel? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    columns: Int = 2,
    arrangeVertically: Boolean = false,
    modifier: Modifier = Modifier,
    alignment: androidx.compose.ui.Alignment = androidx.compose.ui.Alignment.Center,
    imageBackground: String = "white",
) {
    val validItems = items.filter { !it.value.isNullOrBlank() || it.value == "BLANK_VALUE" || it.showIfEmpty }
    if (validItems.isEmpty() && items.isNotEmpty()) return

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge)) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = if (validItems.isNotEmpty()) Dimens.paddingMedium else 0.dp),
                letterSpacing = TextUnit(1.5f, TextUnitType.Sp),
            )

            if (validItems.isNotEmpty()) {
                DetailGrid(validItems, refItem, onLoadImageBlob, columns, arrangeVertically, imageBackground)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("NestedBlockDepth", "ktlint:standard:function-naming", "FunctionName")
fun DetailRow(
    label: String,
    value: String?,
    fieldCols: Int,
    labelWidth: Dp,
    refItem: ReferenceItemModel? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    wrapValue: Boolean = true,
    alignmentValue: String = "center",
    imageBackground: String = "white",
) {
    if (value == "__IMAGE_GALLERY__" && refItem != null && onLoadImageBlob != null) {
        val align =
            when (alignmentValue.lowercase()) {
                "start" -> androidx.compose.ui.Alignment.CenterStart
                "end" -> androidx.compose.ui.Alignment.CenterEnd
                else -> androidx.compose.ui.Alignment.Center
            }

        var resolvedCaption = label
        if (label != "ImageGallery" && label.isNotBlank()) {
            val regex = Regex("\\$?\\{([^}]+)\\}")
            regex.findAll(label).forEach { match ->
                val fieldName = match.groupValues[1].trim()
                val cleanFieldName = if (fieldName.startsWith("item.", ignoreCase = true)) fieldName.substring(5) else fieldName

                val normalizedName = cleanFieldName

                val itemContext =
                    kotlinx.serialization.json.Json.encodeToJsonElement(
                        org.edranor.omnix.feature.catalog.domain.ReferenceItemModel.serializer(),
                        refItem,
                    )
                val resolvedValue = org.edranor.omnix.feature.catalog.domain.JsonPathResolver.resolve(itemContext, normalizedName) ?: ""
                resolvedCaption = resolvedCaption.replace(match.value, resolvedValue)
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = align,
        ) {
            Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                val cardBg = org.edranor.omnix.feature.catalog.ui.parseImageBackground(imageBackground)
                Card(
                    modifier = Modifier.wrapContentWidth().heightIn(max = 250.dp),
                    colors =
                        androidx.compose.material3.CardDefaults.cardColors(
                            containerColor = cardBg,
                        ),
                    elevation =
                        androidx.compose.material3.CardDefaults.cardElevation(
                            defaultElevation = if (cardBg == androidx.compose.ui.graphics.Color.Transparent) 0.dp else 2.dp,
                        ),
                    shape = androidx.compose.material3.MaterialTheme.shapes.medium,
                ) {
                    EmbeddedImageGallery(refItem, onLoadImageBlob, imageBackground, Modifier.heightIn(max = 250.dp), align)
                }
                if (resolvedCaption != "ImageGallery" && resolvedCaption.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = resolvedCaption,
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        return
    }

    if (value == "BLANK_VALUE") {
        Box(modifier = Modifier.fillMaxWidth().height(24.dp))
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = if (label.isBlank()) "" else "$label:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(labelWidth),
        )
        val textAlignment =
            when (alignmentValue.lowercase()) {
                "start", "left" -> androidx.compose.ui.text.style.TextAlign.Start
                "end", "right" -> androidx.compose.ui.text.style.TextAlign.End
                "center" -> androidx.compose.ui.text.style.TextAlign.Center
                else -> androidx.compose.ui.text.style.TextAlign.Start
            }

        if (value.isNullOrBlank()) {
            Text(
                text = "n/a",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                modifier = Modifier.weight(1f),
                textAlign = textAlignment,
            )
        } else {
            var isTruncated by remember(value) { mutableStateOf(false) }
            val modifier = Modifier.weight(1f)

            if (isTruncated) {
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(),
                    tooltip = {
                        PlainTooltip {
                            Text(value)
                        }
                    },
                    state = rememberTooltipState(),
                    modifier = modifier,
                ) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = if (wrapValue) Int.MAX_VALUE else 1,
                        overflow = if (wrapValue) androidx.compose.ui.text.style.TextOverflow.Clip else androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        onTextLayout = { textLayoutResult ->
                            if (textLayoutResult.hasVisualOverflow != isTruncated) {
                                isTruncated = textLayoutResult.hasVisualOverflow
                            }
                        },
                        textAlign = textAlignment,
                    )
                }
            } else {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                    modifier = modifier,
                    maxLines = if (wrapValue) Int.MAX_VALUE else 1,
                    overflow = if (wrapValue) androidx.compose.ui.text.style.TextOverflow.Clip else androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    onTextLayout = { textLayoutResult ->
                        if (textLayoutResult.hasVisualOverflow != isTruncated) {
                            isTruncated = textLayoutResult.hasVisualOverflow
                        }
                    },
                    textAlign = textAlignment,
                )
            }
        }
    }
}
