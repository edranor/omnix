/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.companion.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.theme.Dimens

/**
 * Touch-optimized Country picker dialog for mobile catalog browsing.
 *
 * @param countries List of available countries.
 * @param selectedCountryId Identifier of the currently selected country, if any.
 * @param itemCounts Map of country IDs to catalog item counts.
 * @param onSelectCountry Callback invoked when a country is selected (or null for all).
 * @param onDismissRequest Callback invoked to dismiss the picker dialog.
 */
@Composable
fun CompanionCountryPickerDialog(
    countries: List<CountryModel>,
    selectedCountryId: String?,
    itemCounts: Map<String?, Long> = emptyMap(),
    onSelectCountry: (CountryModel?) -> Unit,
    onDismissRequest: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }

    val filteredCountries =
        remember(countries, searchQuery) {
            if (searchQuery.isBlank()) {
                countries
            } else {
                val q = searchQuery.trim().lowercase()
                countries.filter {
                    it.effectiveDisplayName.lowercase().contains(q) ||
                        it.code?.lowercase()?.contains(q) == true
                }
            }
        }

    CompanionPickerDialogLayout(
        title = "Filter by Country",
        icon = Icons.Outlined.Public,
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        searchPlaceholder = "Search countries...",
        onDismissRequest = onDismissRequest,
    ) {
        // Option: All Countries
        item {
            PickerRow(
                title = "All Countries",
                subtitle = null,
                count = null,
                isSelected = selectedCountryId == null,
                onClick = {
                    onSelectCountry(null)
                    onDismissRequest()
                },
            )
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        }

        if (filteredCountries.isEmpty()) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No countries match \"$searchQuery\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(filteredCountries, key = { it.id }) { country ->
                val count = itemCounts[country.id]
                PickerRow(
                    title = country.effectiveDisplayName,
                    subtitle = country.code,
                    count = count,
                    isSelected = country.id == selectedCountryId,
                    onClick = {
                        onSelectCountry(country)
                        onDismissRequest()
                    },
                )
            }
        }
    }
}

/**
 * Touch-optimized Catalog Section picker dialog for mobile browsing.
 *
 * @param sections List of catalog sections available for the active country/category.
 * @param selectedSectionId Identifier of the currently selected section, if any.
 * @param itemCounts Map of section IDs to catalog item counts.
 * @param onSelectSection Callback invoked when a section is selected (or null for all).
 * @param onDismissRequest Callback invoked to dismiss the picker dialog.
 */
@Composable
fun CompanionSectionPickerDialog(
    sections: List<CatalogSectionModel>,
    selectedSectionId: String?,
    itemCounts: Map<String, Long> = emptyMap(),
    onSelectSection: (CatalogSectionModel?) -> Unit,
    onDismissRequest: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }

    val filteredSections =
        remember(sections, searchQuery) {
            if (searchQuery.isBlank()) {
                sections
            } else {
                val q = searchQuery.trim().lowercase()
                sections.filter {
                    it.name.lowercase().contains(q) ||
                        it.displayName?.lowercase()?.contains(q) == true ||
                        it.code?.lowercase()?.contains(q) == true
                }
            }
        }

    CompanionPickerDialogLayout(
        title = "Filter by Section",
        icon = Icons.Outlined.Folder,
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        searchPlaceholder = "Search sections (era, period...)",
        onDismissRequest = onDismissRequest,
    ) {
        // Option: All Sections
        item {
            PickerRow(
                title = "All Sections",
                subtitle = null,
                count = null,
                isSelected = selectedSectionId == null,
                onClick = {
                    onSelectSection(null)
                    onDismissRequest()
                },
            )
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        }

        if (filteredSections.isEmpty()) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (sections.isEmpty()) "No sections defined for this country" else "No sections match \"$searchQuery\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(filteredSections, key = { it.id }) { section ->
                val count = itemCounts[section.id]
                val years =
                    when {
                        section.startYear != null && section.endYear != null -> "${section.startYear} - ${section.endYear}"
                        section.startYear != null -> "${section.startYear} - Present"
                        else -> null
                    }
                val title = section.displayName?.takeIf { it.isNotBlank() } ?: section.name

                PickerRow(
                    title = title,
                    subtitle = years,
                    count = count,
                    isSelected = section.id == selectedSectionId,
                    onClick = {
                        onSelectSection(section)
                        onDismissRequest()
                    },
                )
            }
        }
    }
}

/**
 * Touch-optimized Collectible Set picker dialog for mobile browsing.
 *
 * @param sets List of collectible sets available.
 * @param selectedSetId Identifier of the currently selected set, if any.
 * @param onSelectSet Callback invoked when a set is selected (or null for all).
 * @param onDismissRequest Callback invoked to dismiss the picker dialog.
 * @param activeCountryName Optional name of the currently filtered country.
 * @param activeSectionName Optional name of the currently filtered section.
 */
@Composable
fun CompanionSetPickerDialog(
    sets: List<CollectibleSetModel>,
    selectedSetId: String?,
    onSelectSet: (CollectibleSetModel?) -> Unit,
    onDismissRequest: () -> Unit,
    activeCountryName: String? = null,
    activeSectionName: String? = null,
) {
    var searchQuery by remember { mutableStateOf("") }

    val filteredSets =
        remember(sets, searchQuery) {
            if (searchQuery.isBlank()) {
                sets
            } else {
                val q = searchQuery.trim().lowercase()
                sets.filter {
                    it.name.lowercase().contains(q) ||
                        it.code?.lowercase()?.contains(q) == true ||
                        it.sectionName?.lowercase()?.contains(q) == true
                }
            }
        }

    val filterScopeSubtitle = listOfNotNull(activeCountryName, activeSectionName).joinToString(" • ")

    CompanionPickerDialogLayout(
        title = "Filter by Set / Series",
        icon = Icons.Outlined.FolderSpecial,
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        searchPlaceholder = "Search sets (Jubilee, Definitives...)",
        onDismissRequest = onDismissRequest,
    ) {
        if (filterScopeSubtitle.isNotBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                ) {
                    Text(
                        text = "Filtered by $filterScopeSubtitle (${sets.size} available)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Option: All Sets
        item {
            PickerRow(
                title = "All Sets",
                subtitle = if (filterScopeSubtitle.isNotBlank()) "Show all sets for $filterScopeSubtitle" else null,
                count = null,
                isSelected = selectedSetId == null,
                onClick = {
                    onSelectSet(null)
                    onDismissRequest()
                },
            )
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        }

        if (filteredSets.isEmpty()) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text =
                            when {
                                searchQuery.isNotBlank() -> "No sets match \"$searchQuery\""
                                filterScopeSubtitle.isNotBlank() -> "No sets found for $filterScopeSubtitle"
                                else -> "No sets defined in this catalog"
                            },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(filteredSets, key = { it.id }) { set ->
                val years =
                    when {
                        set.startYear != null && set.endYear != null -> "${set.startYear} - ${set.endYear}"
                        set.startYear != null -> "${set.startYear}"
                        else -> null
                    }
                val subtitle = listOfNotNull(set.sectionName, years).joinToString(" • ").takeIf { it.isNotBlank() }

                PickerRow(
                    title = set.name,
                    subtitle = subtitle,
                    count = set.memberItemsCount,
                    isSelected = set.id == selectedSetId,
                    onClick = {
                        onSelectSet(set)
                        onDismissRequest()
                    },
                )
            }
        }
    }
}

@Composable
private fun CompanionPickerDialogLayout(
    title: String,
    icon: ImageVector,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    searchPlaceholder: String,
    onDismissRequest: () -> Unit,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier =
                Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth(0.92f)
                    .heightIn(max = 580.dp)
                    .padding(Dimens.paddingMedium),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            shadowElevation = 16.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    IconButton(onClick = onDismissRequest) {
                        Icon(imageVector = Icons.Outlined.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Fast compact search field inside modal
                Surface(
                    modifier = Modifier.fillMaxWidth().height(38.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            textStyle =
                                MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            decorationBox = { innerTextField ->
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = searchPlaceholder,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                innerTextField()
                            },
                        )
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.size(24.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear",
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Scrollable items
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun PickerRow(
    title: String,
    subtitle: String?,
    count: Long?,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color =
            if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            } else {
                androidx.compose.ui.graphics.Color.Transparent
            },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color =
                        if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                subtitle?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                count?.let {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = "$it",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                if (isSelected) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Spacer(modifier = Modifier.width(18.dp))
                }
            }
        }
    }
}
