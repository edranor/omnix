package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel
import org.edranor.timbrix.feature.catalog.presentation.CatalogColumn
import org.edranor.timbrix.theme.Dimens
import org.edranor.timbrix.ui.components.CodeWithInfoPopup

/**
 * A composable that displays a single catalog item in a card layout.
 *
 * It shows the item's title, variant badges, country, catalog code, issue date, and face value.
 *
 * @param item The [ReferenceItemModel] to display.
 * @param visibleColumns The list of columns configured to be visible.
 * @param modifier The modifier to be applied to the card.
 * @param variantCache Cache containing loaded variants.
 * @param onLoadMajorVariants Callback to load major variants.
 * @param onLoadMinorVariants Callback to load minor variants.
 * @param onLoadOverprintVariants Callback to load overprint variants.
 * @param columnSpacing The spacing between body columns within the card.
 * @param maxHeight The maximum height the body columns container is allowed to grow.
 * @param titleFieldCount The number of fields to extract for the title area.
 * @param repeatedTitleColumnIds The set of column IDs from the title that should also be repeated in the card body.
 */

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun ReferenceItemCard(
    item: ReferenceItemModel,
    visibleColumns: List<CatalogColumn>,
    columnAbbreviations: Map<String, String> = emptyMap(),
    modifier: Modifier = Modifier,
    variantCache: Map<String, List<ReferenceItemModel>>,
    onLoadMajorVariants: ((String) -> Unit)? = null,
    onLoadMinorVariants: ((String) -> Unit)? = null,
    onLoadOverprintVariants: ((String) -> Unit)? = null,
    columnSpacing: Float = 32f,
    maxHeight: Float = 120f,
    titleFieldCount: Int = 1,
    repeatedTitleColumnIds: Set<String> = emptySet(),
    cardShowImages: Boolean = true,
    onImageDropped: ((ByteArray) -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    onDelete: (() -> Unit)? = null,
    onView: (() -> Unit)? = null,
) {
    var isDraggingOver by remember { mutableStateOf(false) }
    val dragModifier =
        if (onImageDropped != null) {
            Modifier.onExternalImageDrop(
                onDragStateChanged = { isDraggingOver = it },
                onDrop = { bytes -> onImageDropped(bytes) },
            )
        } else {
            Modifier
        }

    val clickModifier =
        if (onView != null) {
            Modifier.combinedClickable(
                onDoubleClick = { onView() },
                onClick = {},
            )
        } else {
            Modifier
        }

    Card(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = Dimens.paddingSmall)
                .then(dragModifier)
                .then(clickModifier),
        elevation = CardDefaults.cardElevation(Dimens.cardElevation),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
        border = if (isDraggingOver) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Column(modifier = Modifier.padding(Dimens.paddingMedium)) {
            val nonVariantColumns = visibleColumns.filter { it !is CatalogColumn.Variant }
            val titleColumns = nonVariantColumns.take(titleFieldCount)
            val bodyColumns = visibleColumns.filter { it !in titleColumns || repeatedTitleColumnIds.contains(it.id) }

            val showVariants = visibleColumns.any { it is CatalogColumn.Variant }

            if (titleColumns.isNotEmpty() || showVariants || item.getExternalUrl() != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (titleColumns.isNotEmpty()) {
                        val titleText =
                            titleColumns.mapNotNull { column ->
                                when (column) {
                                    is CatalogColumn.Title -> item.title
                                    is CatalogColumn.Country -> item.displayCountry
                                    is CatalogColumn.SourceRef -> item.sourceRef
                                    is CatalogColumn.CatalogCode -> item.catalogCode
                                    is CatalogColumn.Issued -> item.issueDate
                                    is CatalogColumn.IssueYear -> item.issueYear?.toString()
                                    is CatalogColumn.FaceValue -> item.displayFaceValue
                                    is CatalogColumn.Denomination -> item.displayDenominationName
                                    is CatalogColumn.DynamicDetail -> item.details[column.jsonKey]?.jsonPrimitive?.contentOrNull
                                    else -> null
                                }?.takeIf { it.isNotBlank() }
                            }.joinToString(" - ")

                        Text(
                            text = titleText.ifBlank { "Untitled" },
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    if (showVariants) {
                        VariantBadges(
                            item = item,
                            variantCache = variantCache,
                            onLoadMajorVariants = onLoadMajorVariants,
                            onLoadMinorVariants = onLoadMinorVariants,
                            onLoadOverprintVariants = onLoadOverprintVariants,
                        )
                    }
                    ReferenceItemContextMenu(
                        item = item,
                        onImageDropped = onImageDropped,
                        onDelete = onDelete,
                        onView = onView,
                    )
                }
                Spacer(modifier = Modifier.height(Dimens.spacingSmall))
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                if (cardShowImages) {
                    CatalogItemImage(
                        item = item,
                        onImageDropped = onImageDropped,
                        onLoadImageBlob = onLoadImageBlob,
                        modifier =
                            Modifier
                                .size(120.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .padding(end = Dimens.paddingMedium),
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.TopCenter,
                    )
                }

                androidx.compose.foundation.layout.FlowColumn(
                    modifier = Modifier.weight(1f).heightIn(max = maxHeight.dp),
                    horizontalArrangement = Arrangement.spacedBy(columnSpacing.dp),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                ) {
                    bodyColumns.forEach { column ->
                        when (column) {
                            is CatalogColumn.Variant -> {} // Rendered in header
                            is CatalogColumn.Title -> {
                                Text(
                                    text = "${columnAbbreviations[column.id] ?: column.displayTitle}: ${item.title}",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            is CatalogColumn.Country -> {
                                if (item.displayCountry != null) {
                                    Text(
                                        text = "${columnAbbreviations[column.id] ?: column.displayTitle}: ${item.displayCountry}",
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                            is CatalogColumn.SourceRef -> {
                                if (item.sourceRef != null) {
                                    val sourceInfo = item.sourceCode?.let { " ($it)" } ?: ""
                                    val prefix = columnAbbreviations[column.id] ?: column.displayTitle
                                    val displayText = "$prefix: ${item.sourceRef}$sourceInfo"

                                    if (item.sourceFullName != null) {
                                        CodeWithInfoPopup(
                                            text = displayText,
                                            infoText = item.sourceFullName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.secondary,
                                        )
                                    } else {
                                        Text(
                                            text = displayText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.secondary,
                                        )
                                    }
                                }
                            }
                            is CatalogColumn.CatalogCode -> {
                                if (item.catalogCode != null) {
                                    val publisherInfo = item.defaultCatalogName?.let { " ($it)" } ?: ""
                                    val prefix = columnAbbreviations[column.id] ?: column.displayTitle
                                    val displayText = "$prefix: ${item.catalogCode}$publisherInfo"

                                    val tooltipInfo =
                                        if (item.allCatalogs.isNotEmpty()) {
                                            item.allCatalogs.joinToString("\n") { "${it.name} (${it.code}): ${it.value}" }
                                        } else {
                                            item.defaultCatalogFullName
                                        }

                                    if (tooltipInfo != null) {
                                        CodeWithInfoPopup(
                                            text = displayText,
                                            infoText = tooltipInfo,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    } else {
                                        Text(
                                            text = displayText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                            is CatalogColumn.Issued -> {
                                Text(
                                    text = "${columnAbbreviations[column.id] ?: column.displayTitle}: ${item.issueDate ?: "Unknown"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            is CatalogColumn.IssueYear -> {
                                val prefix = columnAbbreviations[column.id] ?: column.displayTitle
                                Text(
                                    text = "$prefix: ${item.issueYear?.toString() ?: "Unknown"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            is CatalogColumn.FaceValue -> {
                                if (item.faceValue != null) {
                                    Text(
                                        text = "${columnAbbreviations[column.id] ?: column.displayTitle}: ${item.displayFaceValue}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            is CatalogColumn.Denomination -> {
                                if (item.displayDenominationName != null) {
                                    Text(
                                        text = "${columnAbbreviations[column.id] ?: column.displayTitle}: ${item.displayDenominationName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            is CatalogColumn.DynamicDetail -> {
                                val rawValue = item.details[column.jsonKey]?.jsonPrimitive?.contentOrNull
                                if (!rawValue.isNullOrBlank()) {
                                    Text(
                                        text = "${columnAbbreviations[column.id] ?: column.displayTitle}: $rawValue",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
