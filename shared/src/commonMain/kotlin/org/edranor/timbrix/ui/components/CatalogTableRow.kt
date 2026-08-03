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
import org.edranor.timbrix.shared.domain.CatalogItemModel
import org.edranor.timbrix.theme.Dimens

/**
 * A composable that represents a single row in the catalog table view.
 *
 * It displays various attributes of a catalog item in a columnar layout.
 * It can also be configured to act as the table header.
 *
 * @param country The country name.
 * @param catalog The catalog code.
 * @param year The issue year.
 * @param title The item title.
 * @param value The face value.
 * @param colnectNo The Colnect identifier.
 * @param isHeader Indicates whether this row should be styled as a header.
 * @param item The optional [CatalogItemModel] representing the row data (used for badges).
 * @param repository The optional repository for fetching variant information.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CatalogTableRow(
    country: String,
    catalog: String,
    year: String,
    title: String,
    value: String,
    colnectNo: String,
    isHeader: Boolean = false,
    item: CatalogItemModel? = null,
    onFetchMajorVariants: ((String) -> kotlinx.coroutines.flow.Flow<List<CatalogItemModel>>)? = null,
    onFetchMinorVariants: ((String) -> kotlinx.coroutines.flow.Flow<List<CatalogItemModel>>)? = null,
    onFetchOverprintVariants: ((String) -> kotlinx.coroutines.flow.Flow<List<CatalogItemModel>>)? = null,
) {
    val weightCountry = 1.5f
    val weightCatalog = 1.5f
    val weightYear = 1.2f
    val weightTitle = 1.5f
    val weightVariant = 1.0f
    val weightValue = 0.8f
    val weightColnect = 1f

    val textStyle = if (isHeader) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
    val color = if (isHeader) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.paddingSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(country, modifier = Modifier.weight(weightCountry), style = textStyle, color = color, maxLines = 1)
        Text(catalog, modifier = Modifier.weight(weightCatalog), style = textStyle, color = color, maxLines = 1)
        Text(year, modifier = Modifier.weight(weightYear), style = textStyle, color = color, maxLines = 1)
        Text(title, modifier = Modifier.weight(weightTitle), style = textStyle, color = color, maxLines = 1)
        Box(modifier = Modifier.weight(weightVariant)) {
            if (isHeader) {
                Text("Variant", style = textStyle, color = color, maxLines = 1)
            } else if (item != null) {
                VariantBadges(
                    item = item,
                    onFetchMajorVariants = onFetchMajorVariants,
                    onFetchMinorVariants = onFetchMinorVariants,
                    onFetchOverprintVariants = onFetchOverprintVariants,
                )
            }
        }
        Text(value, modifier = Modifier.weight(weightValue), style = textStyle, color = color, maxLines = 1)
        Text(colnectNo, modifier = Modifier.weight(weightColnect), style = textStyle, color = color, maxLines = 1)
    }
}
