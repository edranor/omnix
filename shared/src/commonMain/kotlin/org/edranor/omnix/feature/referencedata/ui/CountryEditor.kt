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

package org.edranor.omnix.feature.referencedata.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import omnix.shared.generated.resources.*
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.storefront.domain.SalesChannelModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.CrudColumn
import org.edranor.omnix.ui.components.CrudListEditor
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.DesktopInspectorFooter
import org.edranor.omnix.ui.components.DesktopInspectorHeader
import org.jetbrains.compose.resources.stringResource

/**
 * Composable screen for managing countries and their category-specific default publishers.
 *
 * It uses a [CrudListEditor] to display a list of countries and provides
 * functionality to add, edit, and delete countries, as well as assign
 * default publishers per category.
 *
 * @param countries The list of all countries to display.
 * @param catalogs The list of available publishers/catalogs for assignment.
 * @param categories The list of categories for which default publishers can be assigned.
 * @param editingCountry The country currently being edited, or null if not editing.
 * @param deletingCountry The country pending deletion confirmation, or null if not deleting.
 * @param isAdding Flag indicating if the user is in the process of adding a new country.
 * @param isStorefrontEnabled Whether Storefront sales channel selection is enabled.
 * @param availableChannels Available Storefront sales channels.
 * @param appError Error message to display, if any.
 * @param countryDefaultCatalogs Map of category IDs to default publisher IDs for the editing country.
 * @param countryDefaultCatalogYears Map of category IDs to optional default edition years for the editing country.
 * @param onSetAdding Callback to toggle the adding state.
 * @param onSetEditing Callback to set or clear the country being edited.
 * @param onAttemptDelete Callback when deletion of a country is initiated.
 * @param onConfirmDelete Callback when country deletion is confirmed.
 * @param onCancelDelete Callback to cancel country deletion.
 * @param onSave Callback to save the country details and its category-default publisher mappings.
 * @param onClearError Callback to dismiss the error dialog.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CountryEditor(
    countries: List<CountryModel>,
    catalogs: List<PublisherModel>,
    categories: List<CategoryModel>,
    editingCountry: CountryModel?,
    deletingCountry: CountryModel?,
    isAdding: Boolean,
    isStorefrontEnabled: Boolean = false,
    availableChannels: List<SalesChannelModel> = emptyList(),
    appError: String?,
    countryDefaultCatalogs: Map<String, String?>,
    countryDefaultCatalogYears: Map<String, Int?> = emptyMap(),
    onSetAdding: (Boolean) -> Unit,
    onSetEditing: (CountryModel?) -> Unit,
    onAttemptDelete: (CountryModel) -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onSave: (
        name: String,
        code: String,
        displayName: String,
        defaultCatalogs: Map<String, String?>,
        defaultChannel: String,
        defaultCatalogYears: Map<String, Int?>,
    ) -> Unit,
    onClearError: () -> Unit,
) {
    val columns =
        buildList {
            add(
                CrudColumn<CountryModel>("Name", 2f) {
                    Text(it.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
            )
            add(
                CrudColumn<CountryModel>("Code", 1f) {
                    it.code?.takeIf { c -> c.isNotBlank() }?.let { c ->
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        ) {
                            Text(
                                text = c,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    } ?: Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                },
            )
            add(
                CrudColumn<CountryModel>("Display Name", 1f) {
                    Text(
                        text = it.displayName?.takeIf { d -> d.isNotBlank() } ?: "—",
                        color =
                            if (it.displayName.isNullOrBlank()) {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
            if (isStorefrontEnabled) {
                add(
                    CrudColumn<CountryModel>("Default Channel", 1f) { item ->
                        val isDirect = item.defaultChannel.equals("DIRECT", ignoreCase = true)
                        val label =
                            availableChannels.find { it.id.equals(item.defaultChannel, ignoreCase = true) }?.displayName
                                ?: if (isDirect) "Direct" else item.defaultChannel
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color =
                                if (isDirect) {
                                    MaterialTheme.colorScheme.tertiaryContainer.copy(
                                        alpha = 0.5f,
                                    )
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                },
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDirect) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    },
                )
            }
        }

    CrudListEditor(
        title = "Countries",
        items = countries,
        columns = columns,
        onAddClick = { onSetAdding(true) },
        onEditClick = { onSetEditing(it) },
        onDeleteClick = { onAttemptDelete(it) },
        selectedItem = editingCountry,
        onRowClick = { onSetEditing(it) },
        inspectorContent =
            if (isAdding || editingCountry != null) {
                {
                    CountryInspectorPane(
                        isAdding = isAdding,
                        editingCountry = editingCountry,
                        catalogs = catalogs,
                        categories = categories,
                        countryDefaultCatalogs = countryDefaultCatalogs,
                        countryDefaultCatalogYears = countryDefaultCatalogYears,
                        isStorefrontEnabled = isStorefrontEnabled,
                        availableChannels = availableChannels,
                        onClose = {
                            onSetAdding(false)
                            onSetEditing(null)
                        },
                        onSave = onSave,
                        onDelete =
                            if (!isAdding && editingCountry != null) {
                                { onAttemptDelete(editingCountry) }
                            } else {
                                null
                            },
                    )
                }
            } else {
                null
            },
        dialogContent = {
            if (deletingCountry != null) {
                AlertDialog(
                    onDismissRequest = onCancelDelete,
                    title = { Text(stringResource(Res.string.delete_country)) },
                    text = { Text("Are you sure you want to delete '${deletingCountry.name}'?") },
                    confirmButton = {
                        Button(onClick = onConfirmDelete) { Text(stringResource(Res.string.delete)) }
                    },
                    dismissButton = {
                        TextButton(onClick = onCancelDelete) { Text(stringResource(Res.string.cancel)) }
                    },
                )
            }

            if (appError != null) {
                AlertDialog(
                    onDismissRequest = onClearError,
                    title = { Text(stringResource(Res.string.error)) },
                    text = { Text(appError) },
                    confirmButton = {
                        TextButton(onClick = onClearError) { Text(stringResource(Res.string.ok)) }
                    },
                )
            }
        },
    )
}

@Composable
private fun CountryInspectorPane(
    isAdding: Boolean,
    editingCountry: CountryModel?,
    catalogs: List<PublisherModel>,
    categories: List<CategoryModel>,
    countryDefaultCatalogs: Map<String, String?>,
    countryDefaultCatalogYears: Map<String, Int?>,
    isStorefrontEnabled: Boolean,
    availableChannels: List<SalesChannelModel>,
    onClose: () -> Unit,
    onSave: (
        name: String,
        code: String,
        displayName: String,
        defaultCatalogs: Map<String, String?>,
        defaultChannel: String,
        defaultCatalogYears: Map<String, Int?>,
    ) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var name by remember(isAdding, editingCountry) { mutableStateOf(editingCountry?.name ?: "") }
    var code by remember(isAdding, editingCountry) { mutableStateOf(editingCountry?.code ?: "") }
    var displayName by remember(isAdding, editingCountry) { mutableStateOf(editingCountry?.displayName ?: "") }
    var defaultChannel by remember(isAdding, editingCountry) { mutableStateOf(editingCountry?.defaultChannel ?: "DIRECT") }

    var defaultCatalogs by remember(isAdding, editingCountry, countryDefaultCatalogs) {
        mutableStateOf(countryDefaultCatalogs)
    }
    var defaultCatalogYearTexts by remember(isAdding, editingCountry, countryDefaultCatalogYears) {
        mutableStateOf(countryDefaultCatalogYears.mapValues { it.value?.toString().orEmpty() })
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        DesktopInspectorHeader(
            parentTitle = "Countries",
            title = if (isAdding) "New Country" else (editingCountry?.name ?: "Edit Country"),
            subtitle = if (isAdding) "Register a new country" else "Country: ${editingCountry?.name}",
            onClose = onClose,
        )

        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(Dimens.paddingMedium),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
        ) {
            DesktopFormField(
                label = stringResource(Res.string.full_name_e_g_united_kingdom),
                value = name,
                onValueChange = { name = it },
                placeholder = "e.g. United Kingdom",
                focusRequester = focusRequester,
            )

            DesktopFormField(
                label = stringResource(Res.string.iso_code_e_g_gb),
                value = code,
                onValueChange = { code = it },
                placeholder = "e.g. GB",
            )

            DesktopFormField(
                label = stringResource(Res.string.display_name_e_g_uk),
                value = displayName,
                onValueChange = { displayName = it },
                placeholder = "e.g. UK",
            )

            if (isStorefrontEnabled) {
                var channelDropdownExpanded by remember { mutableStateOf(false) }
                val currentChannelObj = availableChannels.find { it.id.equals(defaultChannel, ignoreCase = true) }
                val currentChannelLabel = currentChannelObj?.displayName ?: defaultChannel

                DesktopDropdownField(
                    label = "Default Storefront Sales Channel",
                    value = currentChannelLabel,
                    expanded = channelDropdownExpanded,
                    onExpandedChange = { channelDropdownExpanded = it },
                ) {
                    availableChannels.forEach { ch ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(ch.displayName, fontWeight = FontWeight.Medium)
                                    if (ch.description.isNotBlank()) {
                                        Text(
                                            ch.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            },
                            onClick = {
                                defaultChannel = ch.id
                                channelDropdownExpanded = false
                            },
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Storefront sales channel disabled (Configure in Settings)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                }
            }

            if (categories.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Text(
                    text = "Default Catalogs by Category",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                categories.forEach { category ->
                    var dropdownExpanded by remember { mutableStateOf(false) }
                    val currentCatalogId = defaultCatalogs[category.id]
                    val selectedCatalog = catalogs.find { it.id == currentCatalogId }
                    val displayValue = if (selectedCatalog != null) "${selectedCatalog.code} - ${selectedCatalog.name}" else "None"
                    val yearText = defaultCatalogYearTexts[category.id].orEmpty()
                    val yearError =
                        currentCatalogId != null &&
                            yearText.isNotBlank() &&
                            yearText.toIntOrNull()?.let { it in 1900..2100 } != true

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        DesktopDropdownField(
                            label = "${category.name} Default Catalog",
                            value = displayValue,
                            expanded = dropdownExpanded,
                            onExpandedChange = { dropdownExpanded = it },
                            modifier = Modifier.weight(1f),
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.none)) },
                                onClick = {
                                    val newMap = defaultCatalogs.toMutableMap()
                                    newMap.remove(category.id)
                                    defaultCatalogs = newMap
                                    defaultCatalogYearTexts = defaultCatalogYearTexts - category.id
                                    dropdownExpanded = false
                                },
                            )
                            catalogs.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text("${cat.code} - ${cat.name}") },
                                    onClick = {
                                        val newMap = defaultCatalogs.toMutableMap()
                                        newMap[category.id] = cat.id
                                        defaultCatalogs = newMap
                                        dropdownExpanded = false
                                    },
                                )
                            }
                        }
                        DesktopFormField(
                            label = "Year",
                            value = yearText,
                            onValueChange = { value ->
                                defaultCatalogYearTexts =
                                    defaultCatalogYearTexts + (category.id to value.filter(Char::isDigit).take(4))
                            },
                            placeholder = selectedCatalog?.defaultEditionYear?.toString() ?: "Inherit",
                            enabled = currentCatalogId != null,
                            isError = yearError,
                            modifier = Modifier.width(104.dp),
                        )
                    }
                }
            }
        }

        val hasInvalidYear =
            categories.any { category ->
                val catId = defaultCatalogs[category.id]
                val raw = defaultCatalogYearTexts[category.id].orEmpty().trim()
                catId != null && raw.isNotEmpty() && raw.toIntOrNull()?.let { it in 1900..2100 } != true
            }
        DesktopInspectorFooter(
            onCancel = onClose,
            onSave = {
                val parsedYears =
                    defaultCatalogYearTexts.mapValues { (catId, raw) ->
                        if (defaultCatalogs[catId] == null) null else raw.trim().toIntOrNull()?.takeIf { it in 1900..2100 }
                    }
                onSave(name, code, displayName, defaultCatalogs, defaultChannel, parsedYears)
            },
            onDelete = onDelete,
            saveEnabled = name.isNotBlank() && code.isNotBlank() && !hasInvalidYear,
            saveText = if (isAdding) "Create Country" else "Save Changes",
        )
    }
}
