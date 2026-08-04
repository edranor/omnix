package org.edranor.timbrix.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.timbrix.presentation.CatalogColumn
import org.edranor.timbrix.presentation.ColumnAlignment
import org.edranor.timbrix.shared.domain.CatalogItemModel
import org.edranor.timbrix.theme.Dimens

/**
 * A composable that represents a single row in the catalog table view.
 *
 * It displays various attributes of a catalog item dynamically based on `visibleColumns`.
 *
 * @param isHeader Indicates whether this row should be styled as a header.
 * @param item The optional [CatalogItemModel] representing the row data.
 * @param visibleColumns The list of columns to render in this row.
 * @param isMixedCatalog True if the catalog header should display a generic mixed label.
 * @param catalogHeaderOverride Optional override string for the catalog column header.
 */
data class ResolvedCatalogColumn(
    val column: CatalogColumn,
    val weight: Float,
    val alignment: ColumnAlignment,
)

@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CatalogTableRow(
    isHeader: Boolean = false,
    item: CatalogItemModel? = null,
    resolvedColumns: List<ResolvedCatalogColumn>,
    isMixedCatalog: Boolean = false,
    catalogHeaderOverride: String? = null,
    onFetchMajorVariants: ((String) -> kotlinx.coroutines.flow.Flow<List<CatalogItemModel>>)? = null,
    onFetchMinorVariants: ((String) -> kotlinx.coroutines.flow.Flow<List<CatalogItemModel>>)? = null,
    onFetchOverprintVariants: ((String) -> kotlinx.coroutines.flow.Flow<List<CatalogItemModel>>)? = null,
) {
    val textStyle = if (isHeader) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
    val color = if (isHeader) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.paddingSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (resolved in resolvedColumns) {
            val column = resolved.column
            val align = if (resolved.alignment == ColumnAlignment.Center) Alignment.Center else Alignment.CenterStart
            Box(modifier = Modifier.weight(resolved.weight), contentAlignment = align) {
                if (isHeader) {
                    val headerText =
                        if (column == CatalogColumn.CatalogCode && catalogHeaderOverride != null) {
                            catalogHeaderOverride
                        } else {
                            column.title
                        }

                    Text(headerText, style = textStyle, color = color, maxLines = 1)
                } else if (item != null) {
                    when (column) {
                        is CatalogColumn.Country -> Text(item.displayCountry ?: "-", style = textStyle, color = color, maxLines = 1)
                        is CatalogColumn.CatalogCode -> {
                            val displayCat =
                                if (isMixedCatalog && item.defaultCatalogName != null) {
                                    "${item.defaultCatalogName} ${item.catalogCode ?: "-"}"
                                } else {
                                    item.catalogCode ?: "-"
                                }
                            Text(displayCat, style = textStyle, color = color, maxLines = 1)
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
                        is CatalogColumn.ColnectNo -> Text(item.colnectId ?: "-", style = textStyle, color = color, maxLines = 1)
                        is CatalogColumn.Variant -> {
                            VariantBadges(
                                item = item,
                                onFetchMajorVariants = onFetchMajorVariants,
                                onFetchMinorVariants = onFetchMinorVariants,
                                onFetchOverprintVariants = onFetchOverprintVariants,
                            )
                        }
                        is CatalogColumn.DynamicDetail -> {
                            val rawValue = item.details[column.jsonKey]?.jsonPrimitive?.contentOrNull ?: "-"
                            Text(rawValue, style = textStyle, color = color, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
