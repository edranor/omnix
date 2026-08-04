package org.edranor.timbrix.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.timbrix.presentation.CatalogColumn
import org.edranor.timbrix.shared.domain.CatalogItemModel
import org.edranor.timbrix.theme.Dimens

/**
 * A composable that displays a single catalog item in a card layout.
 *
 * It shows the item's title, variant badges, country, catalog code, issue date, and face value.
 *
 * @param item The [CatalogItemModel] to display.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CatalogItemCard(
    item: CatalogItemModel,
    visibleColumns: List<CatalogColumn>,
    modifier: Modifier = Modifier,
    onFetchMajorVariants: ((String) -> kotlinx.coroutines.flow.Flow<List<CatalogItemModel>>)? = null,
    onFetchMinorVariants: ((String) -> kotlinx.coroutines.flow.Flow<List<CatalogItemModel>>)? = null,
    onFetchOverprintVariants: ((String) -> kotlinx.coroutines.flow.Flow<List<CatalogItemModel>>)? = null,
) {
    Card(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = Dimens.paddingSmall),
        elevation = CardDefaults.cardElevation(Dimens.cardElevation),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
    ) {
        Column(modifier = Modifier.padding(Dimens.paddingMedium)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                VariantBadges(
                    item = item,
                    onFetchMajorVariants = onFetchMajorVariants,
                    onFetchMinorVariants = onFetchMinorVariants,
                    onFetchOverprintVariants = onFetchOverprintVariants,
                )
            }
            Spacer(modifier = Modifier.height(Dimens.spacingSmall))

            if (item.displayCountry != null) {
                Text(
                    text = "Country: ${item.displayCountry}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (item.colnectId != null) {
                Text(
                    text = "Colnect: ${item.colnectId}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            if (item.catalogCode != null) {
                Text(
                    text = "Catalog: ${item.catalogCode}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.height(Dimens.spacingSmall))
            Text(
                text = "Issued: ${item.issueDate ?: item.issueYear?.toString() ?: "Unknown"}",
                style = MaterialTheme.typography.bodyMedium,
            )

            if (item.faceValue != null) {
                Text(
                    text = "Face Value: ${item.faceValue}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            visibleColumns.filterIsInstance<CatalogColumn.DynamicDetail>().forEach { column ->
                val rawValue = item.details[column.jsonKey]?.jsonPrimitive?.contentOrNull
                if (!rawValue.isNullOrBlank()) {
                    Text(
                        text = "${column.title}: $rawValue",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
