package org.edranor.omnix.feature.catalog.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.*
import org.edranor.omnix.feature.catalog.ui.components.*
import org.edranor.omnix.theme.Dimens

/**
 * Tab displaying major, minor, and overprint variants for the selected reference item.
 *
 * @param item The active reference item.
 * @param majorVariants List of major variants in the same family.
 * @param minorVariants List of minor variants in the same family.
 * @param overprintVariants List of overprint variants in the same family.
 * @param detailSettings Layout settings controlling expressions for variant headings.
 * @param onLoadImageBlob Callback to load raw image data for thumbnails.
 * @param onSelectVariant Callback triggered when a variant is selected, passing its item ID.
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun VariantsTab(
    item: ReferenceItemModel,
    majorVariants: List<ReferenceItemModel>,
    minorVariants: List<ReferenceItemModel>,
    overprintVariants: List<ReferenceItemModel>,
    detailSettings: org.edranor.omnix.ui.components.table.DetailLayoutSettings,
    onLoadImageBlob: suspend (String) -> ByteArray?,
    onSelectVariant: ((String) -> Unit)? = null,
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
                    item.majorVariantRootDataSourceItemId ?: item.dataSourceItemId,
                    item.id,
                    detailSettings,
                    onLoadImageBlob,
                    onSelectVariant,
                )
            }
            if (minorVariants.size > 1 && (selectedFilter == "All" || selectedFilter == "Minor")) {
                VariantSection(
                    "Minor Variant Group",
                    minorVariants,
                    item.minorVariantRootDataSourceItemId ?: item.dataSourceItemId,
                    item.id,
                    detailSettings,
                    onLoadImageBlob,
                    onSelectVariant,
                )
            }
            if (overprintVariants.size > 1 && (selectedFilter == "All" || selectedFilter == "Overprint")) {
                VariantSection(
                    "Overprint Variant Group",
                    overprintVariants,
                    item.overprintRootDataSourceItemId ?: item.dataSourceItemId,
                    item.id,
                    detailSettings,
                    onLoadImageBlob,
                    onSelectVariant,
                )
            }
        }
    }
}

/**
 * Section displaying a specific grouping of variants (e.g. Major, Minor, Overprint).
 *
 * @param title Section header title.
 * @param variants List of variants in this grouping.
 * @param rootSourceRef ID or reference of the root item for this variant grouping.
 * @param currentItemId The ID of the currently displayed reference item.
 * @param detailSettings Layout settings controlling headings and expressions.
 * @param onLoadImageBlob Callback to load image blobs.
 * @param onSelectVariant Callback triggered when a variant is selected.
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun VariantSection(
    title: String,
    variants: List<ReferenceItemModel>,
    rootSourceRef: String?,
    currentItemId: String,
    detailSettings: org.edranor.omnix.ui.components.table.DetailLayoutSettings,
    onLoadImageBlob: suspend (String) -> ByteArray?,
    onSelectVariant: ((String) -> Unit)? = null,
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
                val baseItem = variants.find { it.dataSourceItemId != null && it.dataSourceItemId == rootSourceRef }
                val children = variants.filter { it.id != baseItem?.id }

                if (baseItem != null) {
                    VariantRow(
                        baseItem,
                        rootSourceRef,
                        baseItem.id == currentItemId,
                        isChild = false,
                        detailSettings,
                        onLoadImageBlob,
                        onSelectVariant,
                    )
                }

                children.forEachIndexed { index, variant ->
                    VariantRow(
                        variant,
                        rootSourceRef,
                        variant.id == currentItemId,
                        isChild = baseItem != null,
                        detailSettings,
                        onLoadImageBlob,
                        onSelectVariant,
                    )
                }
            }
        }
    }
}

/**
 * Evaluates template expressions for variant headers and sub-headings based on item metadata.
 *
 * @param template Expression containing placeholder tokens in ${token|fallback} syntax.
 * @param item The reference item whose properties are resolved.
 * @return Resolved string with template placeholders substituted.
 */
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
                    item.details[fieldName]
                } ?: ""

            if (value.isBlank()) fallback else value
        }
    return result
}

/**
 * Row displaying an individual variant within a variant grouping section.
 *
 * @param variant The reference item variant model.
 * @param rootSourceRef Root source reference ID for determining hierarchy.
 * @param isCurrentItem Whether this row represents the currently viewed catalog item.
 * @param isChild Whether this variant is subordinate to a base variant.
 * @param detailSettings Layout settings controlling heading expressions.
 * @param onLoadImageBlob Callback to load image blobs.
 * @param onSelectVariant Callback triggered when a variant is selected.
 */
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
    onSelectVariant: ((String) -> Unit)? = null,
) {
    var isImageHovered by remember { mutableStateOf(false) }
    val isInteractive = !isCurrentItem && onSelectVariant != null

    Surface(
        onClick = { if (isInteractive) onSelectVariant?.invoke(variant.id) },
        enabled = isInteractive,
        shape = RoundedCornerShape(8.dp),
        color =
            if (isCurrentItem) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            } else {
                Color.Transparent
            },
        modifier =
            Modifier
                .fillMaxWidth()
                .then(
                    if (isInteractive) {
                        Modifier.pointerHoverIcon(PointerIcon.Hand)
                    } else {
                        Modifier
                    },
                )
                .zIndex(if (isImageHovered) 1f else 0f),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.paddingMedium, vertical = Dimens.paddingSmall),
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
                            val catalogCodeStr = variant.catalogCode?.let { "$it " } ?: ""
                            catalogCodeStr + variant.title + currentStr
                        }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                    ) {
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
                        if (isInteractive) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = "View variation details",
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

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
                                variant.details["Watermark"]?.takeIf { it.isNotBlank() }?.let { add("Wmk: $it") }
                                variant.details["Colors"]?.takeIf { it.isNotBlank() }?.let { add("Colour: $it") }
                                variant.details["Perforation"]?.takeIf { it.isNotBlank() }?.let { add("Perf: $it") }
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
        }
    }
}
