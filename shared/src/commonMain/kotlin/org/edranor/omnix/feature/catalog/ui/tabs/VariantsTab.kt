package org.edranor.omnix.feature.catalog.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.*
import org.edranor.omnix.feature.catalog.ui.components.*
import org.edranor.omnix.theme.Dimens

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun VariantsTab(
    item: ReferenceItemModel,
    majorVariants: List<ReferenceItemModel>,
    minorVariants: List<ReferenceItemModel>,
    overprintVariants: List<ReferenceItemModel>,
    detailSettings: org.edranor.omnix.ui.components.table.DetailLayoutSettings,
    onLoadImageBlob: suspend (String) -> ByteArray?,
) {
    if (majorVariants.size <= 1 && minorVariants.size <= 1 && overprintVariants.size <= 1) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No other variants loaded", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    var selectedFilter by remember { mutableStateOf("All") }
    val filters =
        buildList {
            add("All")
            if (majorVariants.size > 1) add("Major")
            if (minorVariants.size > 1) add("Minor")
            if (overprintVariants.size > 1) add("Overprint")
        }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        ) {
            filters.forEach { filter ->
                androidx.compose.material3.FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter) },
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
        ) {
            if (majorVariants.size > 1 && (selectedFilter == "All" || selectedFilter == "Major")) {
                VariantSection(
                    "Major Variant Group",
                    majorVariants,
                    item.majorVariantRootSourceRef ?: item.sourceRef,
                    item.id,
                    detailSettings,
                    onLoadImageBlob,
                )
            }
            if (minorVariants.size > 1 && (selectedFilter == "All" || selectedFilter == "Minor")) {
                VariantSection(
                    "Minor Variant Group",
                    minorVariants,
                    item.minorVariantRootSourceRef ?: item.sourceRef,
                    item.id,
                    detailSettings,
                    onLoadImageBlob,
                )
            }
            if (overprintVariants.size > 1 && (selectedFilter == "All" || selectedFilter == "Overprint")) {
                VariantSection(
                    "Overprint Variant Group",
                    overprintVariants,
                    item.overprintRootSourceRef ?: item.sourceRef,
                    item.id,
                    detailSettings,
                    onLoadImageBlob,
                )
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun VariantSection(
    title: String,
    variants: List<ReferenceItemModel>,
    rootSourceRef: String?,
    currentItemId: String,
    detailSettings: org.edranor.omnix.ui.components.table.DetailLayoutSettings,
    onLoadImageBlob: suspend (String) -> ByteArray?,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge)) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = Dimens.paddingMedium),
                letterSpacing = TextUnit(1.5f, TextUnitType.Sp),
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            ) {
                val baseItem = variants.find { it.sourceRef != null && it.sourceRef == rootSourceRef }
                val children = variants.filter { it.id != baseItem?.id }

                if (baseItem != null) {
                    VariantRow(baseItem, rootSourceRef, baseItem.id == currentItemId, isChild = false, detailSettings, onLoadImageBlob)
                }

                children.forEachIndexed { index, variant ->
                    VariantRow(
                        variant,
                        rootSourceRef,
                        variant.id == currentItemId,
                        isChild = baseItem != null,
                        detailSettings,
                        onLoadImageBlob,
                    )
                }
            }
        }
    }
}

fun evaluateVariantTemplate(
    template: String,
    item: ReferenceItemModel,
): String {
    val regex = Regex("\\$\\{([^}]+)\\}")
    val result =
        regex.replace(template) { matchResult ->
            val tokenStr = matchResult.groupValues[1]
            val parts = tokenStr.split("|", limit = 2)
            val fieldName = parts[0]
            val fallback = if (parts.size > 1) parts[1] else ""

            // Find match in core schema (using our temporary bridged list)
            val coreCol =
                org.edranor.omnix.ui.components.table.TableColumn.availableStaticColumns.find {
                    it.title.equals(fieldName, ignoreCase = true) || it.internalName.equals(fieldName, ignoreCase = true)
                } as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail

            val value =
                if (coreCol != null) {
                    org.edranor.omnix.feature.catalog.domain.CoreFieldResolver.getReferenceValue(item, coreCol.coreMapping ?: "")
                } else {
                    item.details[fieldName]?.jsonPrimitive?.content
                } ?: ""

            if (value.isBlank()) fallback else value
        }
    return result
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun VariantRow(
    variant: ReferenceItemModel,
    rootSourceRef: String?,
    isCurrentItem: Boolean,
    isChild: Boolean,
    detailSettings: org.edranor.omnix.ui.components.table.DetailLayoutSettings,
    onLoadImageBlob: suspend (String) -> ByteArray?,
) {
    var isImageHovered by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.paddingSmall).zIndex(if (isImageHovered) 1f else 0f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
        ) {
            if (isChild) {
                Text(
                    text = "└─ ",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(end = Dimens.paddingSmall),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            ) {
                val currentStr = if (isCurrentItem) " (Current)" else ""

                val titleText =
                    if (!detailSettings.variantHeadingExpression.isNullOrBlank()) {
                        evaluateVariantTemplate(detailSettings.variantHeadingExpression, variant) + currentStr
                    } else {
                        val catalogCodeStr = variant.catalogCode?.let { "[${variant.defaultCatalogName ?: "?"}: $it] " } ?: ""
                        catalogCodeStr + variant.title + currentStr
                    }

                Text(
                    text = titleText,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isCurrentItem) FontWeight.Bold else FontWeight.SemiBold,
                    color =
                        if (isCurrentItem) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            androidx.compose.material3.LocalContentColor.current
                        },
                )

                val details =
                    buildList {
                        if (!detailSettings.variantSubHeadingExpression.isNullOrBlank()) {
                            val subHeading = evaluateVariantTemplate(detailSettings.variantSubHeadingExpression, variant)
                            if (subHeading.isNotBlank()) {
                                add(subHeading)
                            }
                        } else {
                            // Default fallback
                            variant.issueDate?.let { add("Issued: $it") }
                            variant.faceValue?.let { add("Face Value: $it") }
                            variant.details["Watermark"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }?.let { add("Wmk: $it") }
                            variant.details["Colors"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }?.let { add("Colour: $it") }
                            variant.details["Perforation"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }?.let { add("Perf: $it") }
                        }
                    }

                Column(
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    if (details.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                            verticalArrangement = Arrangement.spacedBy(0.dp),
                        ) {
                            details.forEach { detail ->
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.padding(start = Dimens.paddingSmall),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        ) {
            if (variant.primaryImage != null) {
                CatalogItemImage(
                    item = variant,
                    imagePath = variant.primaryImage,
                    modifier = Modifier.size(96.dp),
                    enableHoverZoom = true,
                    onLoadImageBlob = onLoadImageBlob,
                    onHoverChange = { isImageHovered = it },
                )
            }
            if (variant.altImage != null) {
                CatalogItemImage(
                    item = variant,
                    imagePath = variant.altImage,
                    modifier = Modifier.size(96.dp),
                    enableHoverZoom = true,
                    onLoadImageBlob = onLoadImageBlob,
                    onHoverChange = { isImageHovered = it },
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))
    }
}
