package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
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
 * @param selectedThemeId Currently selected theme ID.
 * @param themes Available themes.
 * @param isThematicMode Whether thematic sidebar mode is active.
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
    selectedThemeId: String? = null,
    themes: List<org.edranor.omnix.feature.catalog.domain.ThemeModel> = emptyList(),
    isThematicMode: Boolean = false,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        androidx.compose.foundation.layout.Column {
            androidx.compose.material3.HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .padding(horizontal = Dimens.paddingMedium),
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
                if (isThematicMode) {
                    breadcrumbs.add("Thematic")
                    val activeTheme = themes.find { it.id == selectedThemeId }
                    if (activeTheme != null) {
                        breadcrumbs.add(activeTheme.name)
                    }
                } else {
                    if (activeCountry != null) {
                        val countryName = activeCountry.effectiveDisplayName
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
                }
                if (currentDataset != null) {
                    breadcrumbs.add(currentDataset.name)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Storage,
                                contentDescription = "Database",
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Database:$activeDatabaseName",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                    if (breadcrumbs.isNotEmpty()) {
                        VerticalDivider(
                            modifier = Modifier.height(14.dp).padding(horizontal = 8.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        )
                        Text(
                            text = breadcrumbs.joinToString(" › "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (runningToolName != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.5.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Running $runningToolName...",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StorefrontSyncPill(modifier = Modifier.padding(end = 12.dp))

                    val isScoped =
                        isThematicMode ||
                            listOf(
                                selectedCountryId,
                                selectedCountryGroupId,
                                selectedSectionId,
                                selectedSetId,
                                selectedThemeId,
                            ).any { it != null }
                    val isFiltered = searchQuery.isNotBlank() || currentDataset != null || isScoped
                    val itemWord = if (databaseTotalItems == 1L) "item" else "items"
                    val formattedTotal = formatItemCount(databaseTotalItems)
                    val formattedFiltered = formatItemCount(totalCount)
                    Text(
                        text =
                            if (isFiltered) {
                                "$formattedFiltered of $formattedTotal $itemWord"
                            } else {
                                "Total: $formattedTotal"
                            },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Formats a numeric count with thousands comma grouping in pure Kotlin multiplatform. */
fun formatItemCount(value: Long): String {
    val s = value.toString()
    val isNeg = s.startsWith("-")
    val digits = if (isNeg) s.substring(1) else s
    val formatted = digits.reversed().chunked(3).joinToString(",").reversed()
    return if (isNeg) "-$formatted" else formatted
}

@Composable
fun StorefrontSyncPill(
    modifier: Modifier = Modifier,
) {
    val koin = runCatching { org.koin.core.context.GlobalContext.getOrNull() }.getOrNull()
    if (koin == null) return
    val orchestrator = remember(koin) { runCatching { koin.get<org.edranor.omnix.feature.storefront.domain.StorefrontSyncOrchestrator>() }.getOrNull() }
    val settingsRepository = remember(koin) { runCatching { koin.get<org.edranor.omnix.domain.repository.SettingsRepository>() }.getOrNull() }

    if (orchestrator == null || settingsRepository == null) return

    val storefrontUrl by settingsRepository.storefrontUrl.collectAsState()
    if (storefrontUrl.isBlank()) return

    val syncState by orchestrator.syncState.collectAsState()
    val lastSyncedAt by settingsRepository.storefrontLastSyncedTimestamp.collectAsState()
    val unreadInquiries by orchestrator.unreadInquiriesCount.collectAsState()
    val recentSales by orchestrator.recentSalesCount.collectAsState()
    val scope = rememberCoroutineScope()

    val hasBadge = unreadInquiries > 0 || recentSales > 0
    val text = when {
        syncState is org.edranor.omnix.feature.storefront.domain.StorefrontSyncState.Syncing -> "Storefront: Syncing..."
        unreadInquiries > 0 && recentSales > 0 -> "Storefront: $recentSales sold • $unreadInquiries inq"
        unreadInquiries > 0 -> "Storefront: $unreadInquiries inq"
        recentSales > 0 -> "Storefront: $recentSales sold"
        lastSyncedAt.isNotBlank() -> "Storefront: Synced $lastSyncedAt"
        else -> "Storefront: Ready"
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (hasBadge) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
        modifier = modifier.clickable {
            scope.launch { orchestrator.syncNow() }
        },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            if (syncState is org.edranor.omnix.feature.storefront.domain.StorefrontSyncState.Syncing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(10.dp),
                    strokeWidth = 1.5.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Sync,
                    contentDescription = "Sync Now",
                    modifier = Modifier.size(12.dp),
                    tint = if (hasBadge) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (hasBadge) FontWeight.Bold else FontWeight.Medium,
                color = if (hasBadge) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
