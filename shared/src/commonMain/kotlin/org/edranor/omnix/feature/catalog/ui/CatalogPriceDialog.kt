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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemPriceModel
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.theme.Dimens

private val PRICE_TYPES = listOf("CATALOG", "AUCTION", "RETAIL", "ESTIMATE")

/**
 * Modal dialog for entering or editing a catalog valuation/price record.
 *
 * @param priceToEdit Existing [ReferenceItemPriceModel] if editing, or null if creating new.
 * @param referenceItemId ID of the reference item.
 * @param publishers Available catalog publishers for selection.
 * @param conditions Available condition grades for selection.
 * @param currencies Available currency rates for selection.
 * @param itemCatalogs Currently associated catalog references on the reference item.
 * @param onDismissRequest Callback invoked to dismiss the dialog.
 * @param onSavePrice Callback delivering the created or updated [ReferenceItemPriceModel] and optional new catalog code.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("LongMethod", "CyclomaticComplexMethod")
fun CatalogPriceDialog(
    priceToEdit: ReferenceItemPriceModel? = null,
    referenceItemId: String,
    publishers: List<PublisherModel>,
    conditions: List<ConditionModel>,
    currencies: List<CurrencyModel>,
    itemCatalogs: List<CatalogReference> = emptyList(),
    onDismissRequest: () -> Unit,
    onSavePrice: (ReferenceItemPriceModel, String?) -> Unit,
) {
    val eligiblePublishers =
        remember(publishers) {
            publishers.filter { pub ->
                !pub.code.equals("Col", ignoreCase = true) &&
                    !pub.name.equals("Colnect", ignoreCase = true)
            }
        }

    val associatedPublishers =
        remember(eligiblePublishers, itemCatalogs) {
            eligiblePublishers.filter { pub ->
                itemCatalogs.any { ref ->
                    ref.code == pub.id || ref.code == pub.code || ref.name.equals(pub.name, ignoreCase = true)
                }
            }
        }
    val otherPublishers =
        remember(eligiblePublishers, associatedPublishers) {
            eligiblePublishers.filter { it !in associatedPublishers }
        }

    val defaultPublisherId =
        priceToEdit?.publisherId
            ?: associatedPublishers.firstOrNull()?.id
            ?: eligiblePublishers.firstOrNull()?.id
    var selectedPublisherId by remember(priceToEdit) { mutableStateOf(defaultPublisherId) }
    var publisherExpanded by remember { mutableStateOf(false) }

    val isSelectedPublisherAssociated =
        remember(selectedPublisherId, associatedPublishers) {
            selectedPublisherId != null && associatedPublishers.any { it.id == selectedPublisherId }
        }

    var newCatalogNumber by remember(priceToEdit) { mutableStateOf("") }

    var selectedConditionId by remember(priceToEdit) { mutableStateOf(priceToEdit?.conditionId) }
    var conditionExpanded by remember { mutableStateOf(false) }

    var priceText by remember(priceToEdit) {
        mutableStateOf(priceToEdit?.price?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: "")
    }

    val defaultCurrency =
        priceToEdit?.currency
            ?: currencies.firstOrNull { it.isBase }?.code
            ?: currencies.firstOrNull()?.code
            ?: "USD"
    var selectedCurrency by remember(priceToEdit) { mutableStateOf(defaultCurrency) }
    var currencyExpanded by remember { mutableStateOf(false) }

    var priceDate by remember(priceToEdit) { mutableStateOf(priceToEdit?.priceDate ?: "2024") }
    var selectedPriceType by remember(priceToEdit) { mutableStateOf(priceToEdit?.priceType ?: "CATALOG") }
    var priceTypeExpanded by remember { mutableStateOf(false) }

    var sourceNotes by remember(priceToEdit) { mutableStateOf(priceToEdit?.sourceNotes ?: "") }

    val isPublisherValid = selectedPublisherId != null
    val parsedPrice = priceText.toDoubleOrNull()
    val isPriceValid = parsedPrice != null && parsedPrice > 0.0
    val parsedDateNum = remember(priceDate) { ReferenceItemPriceModel.parseDateNum(priceDate) }
    val isDateValid = parsedDateNum != null
    val isCatalogRefValid = isSelectedPublisherAssociated || newCatalogNumber.trim().isNotBlank()
    val isFormValid = isPublisherValid && isPriceValid && isDateValid && isCatalogRefValid

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(if (priceToEdit != null) "Edit Catalog Value" else "Add Catalog Value")
        },
        text = {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            ) {
                // Publisher Dropdown
                ExposedDropdownMenuBox(
                    expanded = publisherExpanded,
                    onExpandedChange = { publisherExpanded = it },
                ) {
                    val pubName = eligiblePublishers.find { it.id == selectedPublisherId }?.name ?: "Select Publisher"
                    OutlinedTextField(
                        value = pubName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Publisher *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = publisherExpanded) },
                        modifier =
                            Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = publisherExpanded,
                        onDismissRequest = { publisherExpanded = false },
                    ) {
                        if (associatedPublishers.isNotEmpty()) {
                            Text(
                                text = "Item's Catalogs",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier =
                                    Modifier.padding(
                                        horizontal = Dimens.paddingMedium,
                                        vertical = Dimens.paddingExtraSmall,
                                    ),
                            )
                            associatedPublishers.forEach { pub ->
                                val refVal =
                                    itemCatalogs.find {
                                        it.code == pub.id || it.code == pub.code || it.name.equals(pub.name, ignoreCase = true)
                                    }?.value
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (refVal != null) "${pub.name} ($refVal)" else pub.name,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    },
                                    onClick = {
                                        selectedPublisherId = pub.id
                                        publisherExpanded = false
                                    },
                                )
                            }
                        }
                        if (otherPublishers.isNotEmpty()) {
                            if (associatedPublishers.isNotEmpty()) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingExtraSmall))
                                Text(
                                    text = "Other Publishers",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier =
                                        Modifier.padding(
                                            horizontal = Dimens.paddingMedium,
                                            vertical = Dimens.paddingExtraSmall,
                                        ),
                                )
                            }
                            otherPublishers.forEach { pub ->
                                DropdownMenuItem(
                                    text = { Text(pub.name) },
                                    onClick = {
                                        selectedPublisherId = pub.id
                                        publisherExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }

                if (selectedPublisherId != null && !isSelectedPublisherAssociated) {
                    val pub = eligiblePublishers.find { it.id == selectedPublisherId }
                    val isRefBlank = newCatalogNumber.trim().isBlank()
                    OutlinedTextField(
                        value = newCatalogNumber,
                        onValueChange = { newCatalogNumber = it },
                        label = { Text("Catalog Reference / Number *") },
                        placeholder = { Text("e.g. ${pub?.code ?: "Cat"} 123") },
                        isError = isRefBlank,
                        supportingText = {
                            if (isRefBlank) {
                                Text("Required for catalogs not yet on this stamp", color = MaterialTheme.colorScheme.error)
                            } else {
                                Text("This reference will be added to the stamp's catalogs.")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                }

                // Condition Dropdown
                ExposedDropdownMenuBox(
                    expanded = conditionExpanded,
                    onExpandedChange = { conditionExpanded = it },
                ) {
                    val selectedCond = conditions.find { it.id == selectedConditionId }
                    val condLabel =
                        if (selectedCond != null) {
                            if (selectedCond.description.isNullOrBlank()) {
                                selectedCond.code
                            } else {
                                "${selectedCond.code} - ${selectedCond.description}"
                            }
                        } else {
                            "None / Any Condition"
                        }
                    OutlinedTextField(
                        value = condLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Condition / Grade") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = conditionExpanded) },
                        modifier =
                            Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = conditionExpanded,
                        onDismissRequest = { conditionExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("None / Any Condition") },
                            onClick = {
                                selectedConditionId = null
                                conditionExpanded = false
                            },
                        )
                        conditions.forEach { cond ->
                            val desc = if (cond.description.isNullOrBlank()) cond.code else "${cond.code} - ${cond.description}"
                            DropdownMenuItem(
                                text = { Text(desc) },
                                onClick = {
                                    selectedConditionId = cond.id
                                    conditionExpanded = false
                                },
                            )
                        }
                    }
                }

                // Price Amount Field
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Price Amount") },
                    isError = priceText.isNotBlank() && !isPriceValid,
                    supportingText = {
                        if (priceText.isNotBlank() && !isPriceValid) {
                            Text("Must be a positive number", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                // Currency Dropdown
                val currencyOptions =
                    if (currencies.isNotEmpty()) {
                        currencies.map { it.code }
                    } else {
                        listOf("USD", "EUR", "GBP", "CAD", "AUD", "CHF", "JPY")
                    }
                ExposedDropdownMenuBox(
                    expanded = currencyExpanded,
                    onExpandedChange = { currencyExpanded = it },
                ) {
                    OutlinedTextField(
                        value = selectedCurrency,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Currency") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = currencyExpanded) },
                        modifier =
                            Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = currencyExpanded,
                        onDismissRequest = { currencyExpanded = false },
                    ) {
                        currencyOptions.forEach { code ->
                            DropdownMenuItem(
                                text = { Text(code) },
                                onClick = {
                                    selectedCurrency = code
                                    currencyExpanded = false
                                },
                            )
                        }
                    }
                }

                // Date / Catalog Year Field
                OutlinedTextField(
                    value = priceDate,
                    onValueChange = { priceDate = it },
                    label = { Text("Date or Edition Year (YYYY or YYYY-MM-DD)") },
                    isError = priceDate.isNotBlank() && !isDateValid,
                    supportingText = {
                        if (priceDate.isNotBlank() && !isDateValid) {
                            Text("Enter a valid 4-digit year (YYYY) or date (YYYY-MM-DD)", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                // Price Type Dropdown
                ExposedDropdownMenuBox(
                    expanded = priceTypeExpanded,
                    onExpandedChange = { priceTypeExpanded = it },
                ) {
                    OutlinedTextField(
                        value = selectedPriceType,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Price Type") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = priceTypeExpanded) },
                        modifier =
                            Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = priceTypeExpanded,
                        onDismissRequest = { priceTypeExpanded = false },
                    ) {
                        PRICE_TYPES.forEach { pType ->
                            DropdownMenuItem(
                                text = { Text(pType) },
                                onClick = {
                                    selectedPriceType = pType
                                    priceTypeExpanded = false
                                },
                            )
                        }
                    }
                }

                // Source Notes Field
                OutlinedTextField(
                    value = sourceNotes,
                    onValueChange = { sourceNotes = it },
                    label = { Text("Source / Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isFormValid && parsedPrice != null && parsedDateNum != null) {
                        val selectedPub = publishers.find { it.id == selectedPublisherId }
                        val selectedCond = conditions.find { it.id == selectedConditionId }
                        val publisherName =
                            if (selectedPublisherId == null) {
                                null
                            } else {
                                selectedPub?.name ?: priceToEdit?.publisherName
                            }
                        val conditionCode =
                            if (selectedConditionId == null) {
                                null
                            } else {
                                selectedCond?.code ?: priceToEdit?.conditionCode
                            }
                        val conditionDescription =
                            if (selectedConditionId == null) {
                                null
                            } else {
                                selectedCond?.description ?: priceToEdit?.conditionDescription
                            }
                        val model =
                            ReferenceItemPriceModel(
                                id = priceToEdit?.id ?: "",
                                referenceItemId = referenceItemId,
                                publisherId = selectedPublisherId,
                                publisherName = publisherName,
                                conditionId = selectedConditionId,
                                conditionCode = conditionCode,
                                conditionDescription = conditionDescription,
                                priceDate = priceDate.trim(),
                                priceDateNum = parsedDateNum,
                                price = parsedPrice,
                                currency = selectedCurrency.trim().uppercase(),
                                priceType = selectedPriceType,
                                sourceNotes = sourceNotes.trim().takeIf { it.isNotBlank() },
                            )
                        onSavePrice(
                            model,
                            newCatalogNumber.trim().takeIf { it.isNotEmpty() && !isSelectedPublisherAssociated },
                        )
                        onDismissRequest()
                    }
                },
                enabled = isFormValid,
            ) {
                Text(if (priceToEdit != null) "Update" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        },
    )
}
