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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemPriceModel
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton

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
 * @param categoryId Optional category ID of the reference item used to filter applicable condition grades.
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
    categoryId: String? = null,
    onDismissRequest: () -> Unit,
    onSavePrice: (ReferenceItemPriceModel, String?) -> Unit,
) {
    val eligiblePublishers =
        remember(publishers) {
            publishers.filter { pub -> pub.isPricingCatalog }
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

    var selectedConditionId by remember(priceToEdit, referenceItemId, categoryId) { mutableStateOf(priceToEdit?.conditionId) }
    var conditionExpanded by remember { mutableStateOf(false) }
    val eligibleConditions =
        remember(conditions, categoryId, selectedConditionId) {
            filterConditionsForCategory(
                conditions = conditions,
                categoryId = categoryId,
                selectedConditionId = selectedConditionId,
            )
        }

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

    Dialog(
        onDismissRequest = onDismissRequest,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnClickOutside = false,
            ),
    ) {
        Surface(
            modifier =
                Modifier
                    .width(560.dp)
                    .heightIn(max = 860.dp)
                    .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (priceToEdit != null) "Edit Catalog Value" else "Add Catalog Value",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Valuation grade, pricing edition, and publisher catalogue reference",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    TooltipIconButton(
                        text = "Close",
                        onClick = onDismissRequest,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Content Body
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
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
                                    Text("Required for catalogs not yet on this item", color = MaterialTheme.colorScheme.error)
                                } else {
                                    Text("This reference will be added to this item's catalogs.")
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
                        val selectedCond = eligibleConditions.find { it.id == selectedConditionId }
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
                            eligibleConditions.forEach { cond ->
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

                // Pinned Footer
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = onDismissRequest,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text("Cancel")
                        }

                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))

                        Button(
                            onClick = {
                                if (isFormValid && parsedPrice != null && parsedDateNum != null) {
                                    val selectedPub = publishers.find { it.id == selectedPublisherId }
                                    val selectedCond = eligibleConditions.find { it.id == selectedConditionId }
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
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(if (priceToEdit != null) "Update" else "Save")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Filters [conditions] to grades matching [categoryId] or universal (`categoryId == null`) grades,
 * always preserving [selectedConditionId] if set so existing records remain editable.
 */
internal fun filterConditionsForCategory(
    conditions: List<ConditionModel>,
    categoryId: String?,
    selectedConditionId: Long? = null,
): List<ConditionModel> {
    val normalizedCategoryId = categoryId?.trim()?.takeIf { it.isNotEmpty() } ?: return conditions
    return conditions.filter { cond ->
        cond.categoryId == null ||
            cond.categoryId == normalizedCategoryId ||
            (selectedConditionId != null && cond.id == selectedConditionId)
    }
}
