package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.theme.Dimens

/**
 * Bottom app bar for the catalog screen, displaying total item counts and tool status.
 *
 * @param savedDatasets List of saved user datasets.
 * @param searchQuery Current active search query.
 * @param categories Available categories.
 * @param activeCategoryId ID of the currently active category.
 * @param activeDatabaseName Name of the active database.
 * @param totalCount Number of items matching current filters.
 * @param databaseTotalItems Total number of items in the database.
 * @param runningToolName Optional name of the currently running tool.
 * @param collectibleSets Available collectible sets for active set identification.
 * @param selectedSetId Currently selected collectible set ID.
 * @param countries Available countries.
 * @param countryGroups Available country groups.
 * @param selectedCountryId Currently selected country ID.
 * @param selectedCountryGroupId Currently selected country group ID.
 * @param catalogSections Available catalog sections.
 * @param selectedSectionId Currently selected catalog section ID.
 */
@Composable
fun CatalogBottomAppBar(
    savedDatasets: List<SavedDatasetModel>,
    searchQuery: String,
    categories: List<CategoryModel>,
    activeCategoryId: String?,
    activeDatabaseName: String,
    totalCount: Long,
    databaseTotalItems: Long,
    runningToolName: String? = null,
    collectibleSets: List<org.edranor.omnix.feature.catalog.domain.CollectibleSetModel> = emptyList(),
    selectedSetId: String? = null,
    countries: List<CountryModel> = emptyList(),
    countryGroups: List<CountryGroupModel> = emptyList(),
    selectedCountryId: String? = null,
    selectedCountryGroupId: String? = null,
    catalogSections: List<CatalogSectionModel> = emptyList(),
    selectedSectionId: String? = null,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).padding(horizontal = Dimens.paddingMedium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val nonCascadingQuery = org.edranor.omnix.ui.components.removeCascadingFilters(searchQuery)
            val currentDataset = savedDatasets.find { it.queryString == nonCascadingQuery && nonCascadingQuery.isNotEmpty() }
            val activeCat = categories.find { it.id == activeCategoryId }
            val activeCountry =
                countries.find { it.id == selectedCountryId }
                    ?: org.edranor.omnix.ui.components.findActiveCountry(countries, searchQuery)
            val activeCountryGroup =
                countryGroups.find { it.id == selectedCountryGroupId }
                    ?: org.edranor.omnix.ui.components.findActiveCountryGroup(countryGroups, searchQuery)
            val activeSection =
                catalogSections.find { it.id == selectedSectionId }
                    ?: org.edranor.omnix.ui.components.findActiveSection(catalogSections, searchQuery)
            val activeSet =
                collectibleSets.find { it.id == selectedSetId }
                    ?: org.edranor.omnix.ui.components.findActiveSet(collectibleSets, searchQuery)
            val breadcrumbs = mutableListOf<String>()
            if (activeCat != null) {
                val catName = activeCat.displayName?.takeIf { it.isNotBlank() } ?: activeCat.name
                breadcrumbs.add(catName)
            }
            if (activeCountry != null) {
                val countryName = activeCountry.displayName?.takeIf { it.isNotBlank() } ?: activeCountry.name
                breadcrumbs.add(countryName)
            } else if (activeCountryGroup != null) {
                val groupName = activeCountryGroup.displayName?.takeIf { it.isNotBlank() } ?: activeCountryGroup.name
                breadcrumbs.add(groupName)
            }
            if (activeSection != null) {
                val sectionName = activeSection.displayName?.takeIf { it.isNotBlank() } ?: activeSection.name
                breadcrumbs.add(sectionName)
            }
            if (activeSet != null) {
                breadcrumbs.add(activeSet.name)
            }
            if (currentDataset != null) {
                breadcrumbs.add(currentDataset.name)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Database:$activeDatabaseName",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                )
                if (breadcrumbs.isNotEmpty()) {
                    VerticalDivider(
                        modifier = Modifier.height(16.dp).padding(horizontal = 8.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    )
                    Text(
                        text = breadcrumbs.joinToString(" › "),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    VerticalDivider(
                        modifier = Modifier.height(16.dp).padding(horizontal = 8.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    )
                }
            }

            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (runningToolName != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Running $runningToolName...",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VerticalDivider(
                    modifier = Modifier.height(16.dp).padding(horizontal = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                )
                val isScoped = listOf(selectedCountryId, selectedCountryGroupId, selectedSectionId, selectedSetId).any { it != null }
                val isFiltered = searchQuery.isNotBlank() || currentDataset != null || isScoped
                val itemWord = if (databaseTotalItems == 1L) "item" else "items"
                Text(
                    text =
                        if (isFiltered) {
                            "$totalCount of $databaseTotalItems $itemWord"
                        } else {
                            "Total: $databaseTotalItems"
                        },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
