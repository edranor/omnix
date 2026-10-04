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

package org.edranor.omnix.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.referencedata.domain.CountryModel

/**
 * Visual chip and dropdown selector for filtering catalog and inventory items by country.
 *
 * @param countries List of available countries.
 * @param selectedCountryId Active country identifier filter, or null for all countries.
 * @param onSelectCountry Callback invoked when a country is selected or cleared.
 * @param modifier Optional modifier for the component.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountrySelectorChip(
    countries: List<CountryModel>,
    selectedCountryId: String?,
    onSelectCountry: (CountryModel?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeCountry =
        remember(countries, selectedCountryId) {
            countries.find { it.id == selectedCountryId }
        }
    val isCountryActive = activeCountry != null

    var showMenu by remember { mutableStateOf(false) }
    var countrySearch by remember { mutableStateOf("") }

    val sortedCountries =
        remember(countries) {
            countries.sortedBy { it.displayName?.takeIf { d -> d.isNotBlank() } ?: it.name }
        }
    val visibleCountries =
        remember(sortedCountries, countrySearch) {
            if (countrySearch.isBlank()) {
                sortedCountries
            } else {
                sortedCountries.filter {
                    val shortName = it.displayName?.takeIf { d -> d.isNotBlank() }
                    it.name.contains(countrySearch, ignoreCase = true) ||
                        (shortName != null && shortName.contains(countrySearch, ignoreCase = true)) ||
                        it.code?.contains(countrySearch, ignoreCase = true) == true
                }
            }
        }

    val containerColor =
        if (isCountryActive) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        }

    val contentColor =
        if (isCountryActive) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }

    val border =
        if (isCountryActive) {
            BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
        } else {
            BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
        }

    val activeCountryName =
        activeCountry?.let { it.displayName?.takeIf { d -> d.isNotBlank() } ?: it.name }
    val labelText =
        if (activeCountryName != null) {
            "Country: $activeCountryName"
        } else {
            "Country: All Countries"
        }

    val tooltipText =
        if (activeCountry != null) {
            "Country: ${activeCountry.name} (Click to change)"
        } else {
            "Select country (All Countries)"
        }

    Box(modifier = modifier) {
        TooltipBox(
            positionProvider =
                TooltipDefaults.rememberTooltipPositionProvider(
                    positioning = TooltipAnchorPosition.Above,
                ),
            tooltip = { PlainTooltip { Text(tooltipText) } },
            state = rememberTooltipState(),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = containerColor,
                contentColor = contentColor,
                border = border,
                modifier = Modifier.height(32.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showMenu = true }
                            .padding(start = 10.dp, end = if (isCountryActive) 4.dp else 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Public,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isCountryActive) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isCountryActive) {
                        Box(
                            modifier =
                                Modifier
                                    .size(20.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectCountry(null) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Clear country filter",
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Outlined.ArrowDropDown,
                        contentDescription = "Select country",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        OmnixDropdownMenu(
            expanded = showMenu,
            onDismissRequest = {
                showMenu = false
                countrySearch = ""
            },
            modifier = Modifier.widthIn(min = 240.dp, max = 360.dp),
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "All Countries",
                        fontWeight = if (!isCountryActive) FontWeight.Bold else FontWeight.Normal,
                    )
                },
                leadingIcon = {
                    if (!isCountryActive) {
                        Icon(imageVector = Icons.Outlined.Check, contentDescription = null)
                    } else {
                        Icon(imageVector = Icons.Outlined.Public, contentDescription = null)
                    }
                },
                onClick = {
                    showMenu = false
                    countrySearch = ""
                    onSelectCountry(null)
                },
            )

            if (countries.size > 7) {
                OutlinedTextField(
                    value = countrySearch,
                    onValueChange = { countrySearch = it },
                    placeholder = { Text("Search countries...", style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    textStyle = MaterialTheme.typography.bodySmall,
                )
            }

            if (countries.isNotEmpty()) {
                HorizontalDivider()
            }

            visibleCountries.forEach { country ->
                val isSelected = country.id == selectedCountryId
                val displayName = country.displayName?.takeIf { it.isNotBlank() } ?: country.name
                DropdownMenuItem(
                    text = {
                        Text(
                            text = displayName,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        if (isSelected) {
                            Icon(imageVector = Icons.Outlined.Check, contentDescription = null)
                        } else {
                            Icon(imageVector = Icons.Outlined.Public, contentDescription = null)
                        }
                    },
                    onClick = {
                        showMenu = false
                        countrySearch = ""
                        onSelectCountry(country)
                    },
                )
            }
        }
    }
}

/**
 * Extracts a country or country_id filter token from a query string.
 */
fun extractCountryToken(query: String): String? {
    val countryRegex = Regex("(country|country_id):\\s*(\"[^\"]*\"|\\S+)", RegexOption.IGNORE_CASE)
    return countryRegex.find(query)?.value
}

/**
 * Removes country and country_id filter clauses from a search query string.
 */
fun removeCountryFilter(query: String): String {
    if (query.isBlank()) return ""
    val countryRegex = Regex("(country|country_id):\\s*(\"[^\"]*\"|\\S+)", RegexOption.IGNORE_CASE)
    var updated = query.replace(countryRegex, "").trim()
    var prev: String
    do {
        prev = updated
        updated = updated.replace(Regex("\\(\\s*\\)"), "").trim()
        updated = updated.replace(Regex("^\\s*(AND|OR)\\s+", RegexOption.IGNORE_CASE), "")
        updated = updated.replace(Regex("\\s+(AND|OR)\\s*$", RegexOption.IGNORE_CASE), "")
        updated = updated.replace(Regex("\\s+(AND|OR)\\s+(AND|OR)\\s+", RegexOption.IGNORE_CASE), " AND ")
    } while (updated != prev)
    return updated.trim()
}

/**
 * Finds the active country from a search query string.
 */
fun findActiveCountry(
    countries: List<CountryModel>,
    searchQuery: String,
): CountryModel? {
    if (searchQuery.isBlank()) return null
    return countries.find { country ->
        searchQuery.contains("country:\"${country.name}\"", ignoreCase = true) ||
            searchQuery.contains("country:${country.name}", ignoreCase = true) ||
            searchQuery.contains("country_id:\"${country.id}\"", ignoreCase = true) ||
            searchQuery.contains("country_id:${country.id}", ignoreCase = true) ||
            (
                !country.code.isNullOrBlank() && (
                    searchQuery.contains("country_code:\"${country.code}\"", ignoreCase = true) ||
                        searchQuery.contains("country_code:${country.code}", ignoreCase = true) ||
                        searchQuery.contains("country.code:\"${country.code}\"", ignoreCase = true) ||
                        searchQuery.contains("country.code:${country.code}", ignoreCase = true)
                )
            )
    }
}

/**
 * Applies a country filter token to an existing query string.
 */
fun applyCountryFilter(
    currentQuery: String,
    countryName: String,
    onSetSearchQuery: (String) -> Unit,
) {
    val token = "country:\"$countryName\""
    val clean = removeCountryFilter(currentQuery)
    if (clean.isBlank()) {
        onSetSearchQuery(token)
    } else {
        onSetSearchQuery("$clean AND $token")
    }
}

/**
 * Clears the country filter clause from a search query.
 */
fun clearCountryFilter(
    currentQuery: String,
    onSetSearchQuery: (String) -> Unit,
) {
    onSetSearchQuery(removeCountryFilter(currentQuery))
}
