package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel
import org.edranor.timbrix.feature.catalog.presentation.CatalogColumn
import org.edranor.timbrix.feature.catalog.presentation.ColumnAlignment
import org.edranor.timbrix.theme.Dimens
import org.edranor.timbrix.ui.components.CodeWithInfoPopup

/**
 * Represents a configured catalog column, including its layout weight and alignment.
 *
 * @property column The catalog column definition.
 * @property weight The relative width layout weight for the column.
 * @property alignment The text or content alignment for the column.
 * @property customAbbreviation An optional custom abbreviation or label override for the column header.
 */
data class ResolvedCatalogColumn(
    val column: CatalogColumn,
    val weight: Float,
    val alignment: ColumnAlignment,
    val customAbbreviation: String? = null,
)

/**
 * A composable that represents a single row in the catalog table view.
 *
 * It displays various attributes of a catalog item dynamically based on `resolvedColumns`.
 *
 * @param isHeader Indicates whether this row should be styled as a header.
 * @param item The optional [ReferenceItemModel] representing the row data.
 * @param resolvedColumns The list of column configurations to render in this row.
 * @param isMixedCatalog True if the catalog header should display a generic mixed label.
 * @param catalogHeaderOverride Optional override string for the catalog column header.
 * @param catalogHeaderTooltip Optional tooltip for the catalog column header.
 * @param isMixedSource True if the source header should display a generic mixed label.
 * @param sourceHeaderOverride Optional override string for the source column header.
 * @param sourceHeaderTooltip Optional tooltip for the source column header.
 * @param variantCache Cache containing loaded variants.
 * @param onLoadMajorVariants Callback to load major variants.
 * @param onLoadMinorVariants Callback to load minor variants.
 * @param onLoadOverprintVariants Callback to load overprint variants.
 * @param onImageDropped Callback invoked when an image file is dropped onto the row's image.
 * @param onLoadImageBlob Callback to fetch image blob data from the local database or storage.
 * @param onDelete Callback invoked when the user selects to delete the item.
 * @param onView Callback invoked when the user selects to view the item details.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
@Suppress("FunctionName", "ktlint:standard:function-naming")
fun CatalogTableRow(
    isHeader: Boolean = false,
    item: ReferenceItemModel? = null,
    resolvedColumns: List<ResolvedCatalogColumn>,
    isMixedCatalog: Boolean = false,
    catalogHeaderOverride: String? = null,
    catalogHeaderTooltip: String? = null,
    isMixedSource: Boolean = false,
    sourceHeaderOverride: String? = null,
    sourceHeaderTooltip: String? = null,
    variantCache: Map<String, List<ReferenceItemModel>> = emptyMap(),
    onLoadMajorVariants: ((String, String) -> Unit)? = null,
    onLoadMinorVariants: ((String, String) -> Unit)? = null,
    onLoadOverprintVariants: ((String, String) -> Unit)? = null,
    onImageDropped: ((ByteArray) -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    onDelete: (() -> Unit)? = null,
    onView: (() -> Unit)? = null,
) {
    val textStyle = if (isHeader) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
    val color = if (isHeader) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface

    val verticalPadding = Dimens.paddingSmall

    var isDraggingOver by remember { mutableStateOf(false) }
    val dragModifier =
        if (!isHeader && item != null && onImageDropped != null) {
            Modifier.onExternalImageDrop(
                onDragStateChanged = { isDraggingOver = it },
                onDrop = onImageDropped,
            )
        } else {
            Modifier
        }

    val rowHighlightModifier =
        if (isDraggingOver) {
            Modifier
                .background(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(4.dp),
                ).border(
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(4.dp),
                )
        } else {
            Modifier
        }

    val clickModifier =
        if (!isHeader && item != null && onView != null) {
            Modifier.combinedClickable(
                onDoubleClick = { onView() },
                onClick = {},
            )
        } else {
            Modifier
        }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = verticalPadding)
                .then(dragModifier)
                .then(rowHighlightModifier)
                .then(clickModifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (resolved in resolvedColumns) {
            val column = resolved.column
            val align =
                when (resolved.alignment) {
                    ColumnAlignment.Center -> Alignment.Center
                    ColumnAlignment.Right -> Alignment.CenterEnd
                    else -> Alignment.CenterStart
                }
            Box(modifier = Modifier.weight(resolved.weight), contentAlignment = align) {
                if (isHeader) {
                    val (headerText, tooltipText) =
                        if (column == CatalogColumn.CatalogCode && catalogHeaderOverride != null) {
                            catalogHeaderOverride to catalogHeaderTooltip
                        } else if (column == CatalogColumn.SourceRef && sourceHeaderOverride != null) {
                            sourceHeaderOverride to sourceHeaderTooltip
                        } else {
                            (resolved.customAbbreviation ?: column.displayTitle) to null
                        }

                    if (tooltipText != null) {
                        CodeWithInfoPopup(
                            text = headerText,
                            infoText = tooltipText,
                            style = textStyle,
                            color = color,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    } else {
                        Text(headerText, style = textStyle, color = color, maxLines = 1)
                    }
                } else if (item != null) {
                    when (column) {
                        is CatalogColumn.Image -> {
                            CatalogItemImage(
                                item = item,
                                onImageDropped = onImageDropped,
                                onLoadImageBlob = onLoadImageBlob,
                                backgroundColor = Color.Black,
                                enableHoverZoom = true,
                                modifier =
                                    Modifier
                                        .padding(vertical = Dimens.paddingExtraSmall)
                                        .size(64.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(6.dp),
                                contentScale = ContentScale.Fit,
                            )
                        }
                        is CatalogColumn.Country -> Text(item.displayCountry ?: "-", style = textStyle, color = color, maxLines = 1)
                        is CatalogColumn.CatalogCode -> {
                            val displayCat =
                                if (isMixedCatalog && item.defaultCatalogName != null) {
                                    "${item.catalogCode ?: "n/a"} (${item.defaultCatalogName})"
                                } else {
                                    item.catalogCode ?: "n/a"
                                }
                            val tooltipInfo =
                                if (item.allCatalogs.isNotEmpty()) {
                                    item.allCatalogs.joinToString("\n") { "${it.name}: ${it.value}" }
                                } else {
                                    item.defaultCatalogFullName
                                }

                            if (tooltipInfo != null) {
                                CodeWithInfoPopup(
                                    text = displayCat,
                                    infoText = tooltipInfo,
                                    style = textStyle,
                                    color = color,
                                    showIcon = false,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                )
                            } else {
                                Text(displayCat, style = textStyle, color = color, maxLines = 1)
                            }
                        }
                        is CatalogColumn.Issued ->
                            Text(
                                item.issueDate ?: "Unknown",
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                            )
                        is CatalogColumn.IssueYear ->
                            Text(
                                item.issueYear?.toString() ?: "Unknown",
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                            )
                        is CatalogColumn.Title -> Text(item.title, style = textStyle, color = color, maxLines = 1)
                        is CatalogColumn.FaceValue -> Text(item.displayFaceValue, style = textStyle, color = color, maxLines = 1)
                        is CatalogColumn.Denomination ->
                            Text(
                                item.displayDenominationName ?: "N/A",
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                            )
                        is CatalogColumn.SourceRef -> {
                            val sourceDisplay =
                                if (isMixedSource && item.sourceCode != null) {
                                    "${item.sourceRef ?: "-"} (${item.sourceCode})"
                                } else {
                                    item.sourceRef ?: "-"
                                }
                            if (isMixedSource && item.sourceFullName != null && item.sourceCode != null) {
                                CodeWithInfoPopup(
                                    text = sourceDisplay,
                                    infoText = item.sourceFullName,
                                    style = textStyle,
                                    color = color,
                                    showIcon = false,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                )
                            } else {
                                Text(sourceDisplay, style = textStyle, color = color, maxLines = 1)
                            }
                        }
                        is CatalogColumn.Category -> {
                            val catStr =
                                item.categoryId?.removePrefix(
                                    "cat_",
                                )?.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                            Text(catStr ?: "-", style = textStyle, color = color, maxLines = 1)
                        }
                        is CatalogColumn.DataSource -> {
                            val dsStr = item.sourceFullName ?: item.sourceId
                            Text(dsStr ?: "-", style = textStyle, color = color, maxLines = 1)
                        }
                        is CatalogColumn.Publisher -> {
                            val pubStr = item.defaultCatalogFullName ?: item.defaultCatalogName
                            Text(pubStr ?: "-", style = textStyle, color = color, maxLines = 1)
                        }
                        is CatalogColumn.MajorVariant -> {
                            Text(item.majorVariantRootSourceRef ?: "-", style = textStyle, color = color, maxLines = 1)
                        }
                        is CatalogColumn.MinorVariant -> {
                            Text(item.minorVariantRootSourceRef ?: "-", style = textStyle, color = color, maxLines = 1)
                        }
                        is CatalogColumn.Overprint -> {
                            Text(item.overprintRootSourceRef ?: "-", style = textStyle, color = color, maxLines = 1)
                        }
                        is CatalogColumn.Variant -> {
                            VariantBadges(
                                item = item,
                                variantCache = variantCache,
                                onLoadMajorVariants = onLoadMajorVariants,
                                onLoadMinorVariants = onLoadMinorVariants,
                                onLoadOverprintVariants = onLoadOverprintVariants,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            )
                        }
                        is CatalogColumn.DynamicDetail -> {
                            val rawValue =
                                item.details[column.jsonKey]?.jsonPrimitive?.contentOrNull
                                    ?: column.aliases.firstNotNullOfOrNull { item.details[it]?.jsonPrimitive?.contentOrNull }
                                    ?: "-"
                            Text(rawValue, style = textStyle, color = color, maxLines = 1)
                        }
                    }
                }
            }
        }

        if (isHeader) {
            Spacer(modifier = Modifier.width(48.dp))
        } else if (item != null) {
            Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.Center) {
                ReferenceItemContextMenu(
                    item = item,
                    onImageDropped = onImageDropped,
                    onView = onView,
                    onDelete = onDelete,
                )
            }
        }
    }
}
