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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.core.utils.getCurrencySymbol
import org.edranor.omnix.core.utils.getCurrentIsoDate
import org.edranor.omnix.core.utils.getDefaultSystemCurrency
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import kotlin.math.roundToInt

/**
 * Mobile-first acquisition entry dialog for recording purchase details (price, seller, date, condition, location).
 *
 * @param itemTitle Display title of the collectible.
 * @param catalogCode Optional catalog reference code.
 * @param initialPrice Optional prefilled purchase price.
 * @param initialSeller Optional prefilled seller/source name.
 * @param initialDate Optional prefilled acquisition date (defaults to current date).
 * @param initialConditionId Optional prefilled condition grade identifier.
 * @param conditions Available condition grades.
 * @param locations Available storage locations.
 * @param initialLocationName Optional prefilled storage location name (defaults to "New Acquisitions").
 * @param currency ISO currency code for price display and transaction recording.
 * @param onConfirm Callback invoked when the user confirms with entered details.
 * @param onDismiss Callback invoked to close the dialog.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanionAcquireItemDialog(
    itemTitle: String,
    catalogCode: String? = null,
    initialPrice: Double? = null,
    initialSeller: String? = null,
    initialDate: String? = null,
    initialConditionId: Long? = null,
    conditions: List<ConditionModel> = emptyList(),
    locations: List<LocationModel> = emptyList(),
    initialLocationName: String? = null,
    currency: String = "",
    onConfirm: (price: Double?, seller: String?, date: String?, conditionId: Long?, locationName: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val resolvedCurrency = remember(currency) { currency.trim().ifEmpty { getDefaultSystemCurrency() } }
    val currencySymbol = remember(resolvedCurrency) { getCurrencySymbol(resolvedCurrency) }
    var priceStr by remember { mutableStateOf(initialPrice?.toString() ?: "") }
    var sellerStr by remember { mutableStateOf(initialSeller ?: "") }
    var dateStr by remember { mutableStateOf(initialDate ?: getCurrentIsoDate()) }
    var selectedConditionId by remember { mutableStateOf(initialConditionId) }
    var conditionDropdownExpanded by remember { mutableStateOf(false) }
    var locationStr by remember { mutableStateOf(initialLocationName ?: "New Acquisitions") }
    var locationDropdownExpanded by remember { mutableStateOf(false) }

    val selectedCondition =
        remember(selectedConditionId, conditions) {
            conditions.find { it.id == selectedConditionId }
        }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f, fill = false),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ShoppingCart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Column {
                                Text(
                                    text = "Record Acquisition",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = catalogCode?.let { "$it • $itemTitle" } ?: itemTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Price Input
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = { priceStr = it },
                        label = { Text("Purchase Price ($currencySymbol)") },
                        placeholder = { Text("0.00") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Seller / Acquired From Input
                    OutlinedTextField(
                        value = sellerStr,
                        onValueChange = { sellerStr = it },
                        label = { Text("Seller / Acquired From") },
                        placeholder = { Text("e.g. Stanley Gibbons, eBay, Bourse dealer") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Acquisition Date
                    OutlinedTextField(
                        value = dateStr,
                        onValueChange = { dateStr = it },
                        label = { Text("Acquisition Date (YYYY-MM-DD)") },
                        trailingIcon = {
                            TextButton(onClick = { dateStr = getCurrentIsoDate() }) {
                                Text("Today")
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Condition Dropdown (if available)
                    if (conditions.isNotEmpty()) {
                        ExposedDropdownMenuBox(
                            expanded = conditionDropdownExpanded,
                            onExpandedChange = { conditionDropdownExpanded = it },
                        ) {
                            OutlinedTextField(
                                value =
                                    selectedCondition?.description
                                        ?: selectedCondition?.code
                                        ?: "Select Condition (Optional)",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Condition Grade") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = conditionDropdownExpanded)
                                },
                                modifier = Modifier.menuAnchor().fillMaxWidth(),
                            )

                            ExposedDropdownMenu(
                                expanded = conditionDropdownExpanded,
                                onDismissRequest = { conditionDropdownExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("None / Unspecified") },
                                    onClick = {
                                        selectedConditionId = null
                                        conditionDropdownExpanded = false
                                    },
                                )
                                conditions.forEach { cond ->
                                    DropdownMenuItem(
                                        text = { Text("${cond.code} — ${cond.description ?: ""}") },
                                        onClick = {
                                            selectedConditionId = cond.id
                                            conditionDropdownExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Storage Location Dropdown
                    ExposedDropdownMenuBox(
                        expanded = locationDropdownExpanded,
                        onExpandedChange = { locationDropdownExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = locationStr,
                            onValueChange = { locationStr = it },
                            label = { Text("Storage Location") },
                            placeholder = { Text("e.g. New Acquisitions") },
                            singleLine = true,
                            trailingIcon = {
                                if (locations.isNotEmpty()) {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = locationDropdownExpanded)
                                }
                            },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                        )

                        if (locations.isNotEmpty()) {
                            ExposedDropdownMenu(
                                expanded = locationDropdownExpanded,
                                onDismissRequest = { locationDropdownExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("New Acquisitions (Default)") },
                                    onClick = {
                                        locationStr = "New Acquisitions"
                                        locationDropdownExpanded = false
                                    },
                                )
                                locations.forEach { loc ->
                                    DropdownMenuItem(
                                        text = { Text("${loc.name} (${loc.type})") },
                                        onClick = {
                                            locationStr = loc.name
                                            locationDropdownExpanded = false
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("None / Unassigned") },
                                    onClick = {
                                        locationStr = ""
                                        locationDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text("Cancel")
                        }

                        Button(
                            onClick = {
                                val cleanPrice = priceStr.trim().toDoubleOrNull()
                                val cleanSeller = sellerStr.trim().takeIf { it.isNotBlank() }
                                val cleanDate = dateStr.trim().takeIf { it.isNotBlank() }
                                val cleanLoc = locationStr.trim().takeIf { it.isNotBlank() }
                                onConfirm(cleanPrice, cleanSeller, cleanDate, selectedConditionId, cleanLoc)
                            },
                            modifier = Modifier.weight(1.2f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Mobile-first disposition entry dialog for recording sales details (sold price, buyer, date, notes).
 *
 * @param itemTitle Display title of the collectible.
 * @param catalogCode Optional catalog reference code.
 * @param costBasis Optional purchase price to provide context on realized gain/loss.
 * @param initialSoldPrice Optional prefilled sale price.
 * @param initialBuyer Optional prefilled buyer/recipient name.
 * @param initialSoldDate Optional prefilled sale date (defaults to current date).
 * @param initialNotes Optional prefilled disposition notes.
 * @param currency ISO currency code for price display and transaction recording.
 * @param onConfirm Callback invoked when the user confirms with entered details.
 * @param onDismiss Callback invoked to close the dialog.
 */
@Composable
fun CompanionDispositionDialog(
    itemTitle: String,
    catalogCode: String? = null,
    costBasis: Double? = null,
    initialSoldPrice: Double? = null,
    initialBuyer: String? = null,
    initialSoldDate: String? = null,
    initialNotes: String? = null,
    currency: String = "",
    onConfirm: (soldPrice: Double?, buyer: String?, soldDate: String?, notes: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val resolvedCurrency = remember(currency) { currency.trim().ifEmpty { getDefaultSystemCurrency() } }
    val currencySymbol = remember(resolvedCurrency) { getCurrencySymbol(resolvedCurrency) }
    var soldPriceStr by remember { mutableStateOf(initialSoldPrice?.toString() ?: "") }
    var buyerStr by remember { mutableStateOf(initialBuyer ?: "") }
    var soldDateStr by remember { mutableStateOf(initialSoldDate ?: getCurrentIsoDate()) }
    var notesStr by remember { mutableStateOf(initialNotes ?: "") }

    val soldPriceNum = soldPriceStr.trim().toDoubleOrNull()
    val gainLoss =
        if (soldPriceNum != null && costBasis != null) {
            val diff = soldPriceNum - costBasis
            (diff * 100.0).roundToInt() / 100.0
        } else {
            null
        }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f, fill = false),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Payments,
                                contentDescription = null,
                                tint = Color(0xFF7B1FA2),
                                modifier = Modifier.size(22.dp),
                            )
                            Column {
                                Text(
                                    text = "Record Sale / Disposal",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = catalogCode?.let { "$it • $itemTitle" } ?: itemTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close")
                        }
                    }

                    // Cost Basis & Gain/Loss Summary Card if Cost Basis exists
                    if (costBasis != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Cost Basis: $currencySymbol$costBasis",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (gainLoss != null) {
                                    val isGain = gainLoss >= 0
                                    val sign = if (isGain) "+" else ""
                                    Text(
                                        text = "Gain/Loss: $sign$currencySymbol$gainLoss",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isGain) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Sold Price
                    OutlinedTextField(
                        value = soldPriceStr,
                        onValueChange = { soldPriceStr = it },
                        label = { Text("Sold Price ($currencySymbol)") },
                        placeholder = { Text("0.00") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Sold To / Buyer
                    OutlinedTextField(
                        value = buyerStr,
                        onValueChange = { buyerStr = it },
                        label = { Text("Buyer / Sold To") },
                        placeholder = { Text("e.g. John Doe, Club Member, Auction") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Sale Date
                    OutlinedTextField(
                        value = soldDateStr,
                        onValueChange = { soldDateStr = it },
                        label = { Text("Sale Date (YYYY-MM-DD)") },
                        trailingIcon = {
                            TextButton(onClick = { soldDateStr = getCurrentIsoDate() }) {
                                Text("Today")
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Notes
                    OutlinedTextField(
                        value = notesStr,
                        onValueChange = { notesStr = it },
                        label = { Text("Notes / Reason (Optional)") },
                        placeholder = { Text("e.g. Sold at bourse, surplus duplicate, trade balance") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text("Cancel")
                        }

                        Button(
                            onClick = {
                                val cleanPrice = soldPriceStr.trim().toDoubleOrNull()
                                val cleanBuyer = buyerStr.trim().takeIf { it.isNotBlank() }
                                val cleanDate = soldDateStr.trim().takeIf { it.isNotBlank() }
                                val cleanNotes = notesStr.trim().takeIf { it.isNotBlank() }
                                onConfirm(cleanPrice, cleanBuyer, cleanDate, cleanNotes)
                            },
                            modifier = Modifier.weight(1.2f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Payments,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Record Sale", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
