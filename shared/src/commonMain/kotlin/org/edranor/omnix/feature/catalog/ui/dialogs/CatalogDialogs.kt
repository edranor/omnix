package org.edranor.omnix.feature.catalog.ui.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.utils.getCurrentIsoDate
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.presentation.BulkAddToInventoryOptions
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.ui.components.TooltipIconButton

@Composable
fun DeleteDatasetDialog(
    datasetToDelete: SavedDatasetModel?,
    onDismissRequest: () -> Unit,
    onDeleteConfirm: (SavedDatasetModel) -> Unit,
) {
    if (datasetToDelete != null) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text("Delete Saved Filter") },
            text = { Text("Are you sure you want to delete '${datasetToDelete.name}'?") },
            confirmButton = {
                TextButton(
                    onClick = { onDeleteConfirm(datasetToDelete) },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = onDismissRequest) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun RenameDatasetDialog(
    datasetToRename: SavedDatasetModel?,
    onDismissRequest: () -> Unit,
    onRenameConfirm: (SavedDatasetModel, String) -> Unit,
) {
    var renameText by remember(datasetToRename) { mutableStateOf(datasetToRename?.name ?: "") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(datasetToRename) {
        if (datasetToRename != null) {
            focusRequester.requestFocus()
        }
    }

    val handleSave = {
        val target = datasetToRename
        if (target != null && renameText.isNotBlank()) {
            onRenameConfirm(target, renameText.trim())
        }
    }

    if (datasetToRename != null) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text("Rename Saved Filter") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Filter Name") },
                    singleLine = true,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .onKeyEvent {
                                if (it.key == Key.Enter && it.type == KeyEventType.KeyUp) {
                                    handleSave()
                                    true
                                } else {
                                    false
                                }
                            },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions =
                        KeyboardActions(
                            onDone = { handleSave() },
                        ),
                )
            },
            confirmButton = {
                Button(
                    onClick = handleSave,
                    enabled = renameText.isNotBlank(),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = onDismissRequest) { Text("Cancel") }
            },
        )
    }
}

/**
 * Dialog displaying saved filters with rename, delete, export, and import actions.
 */
@Composable
fun ManageDatasetsDialog(
    showDialog: Boolean,
    savedDatasets: List<SavedDatasetModel>,
    onDismissRequest: () -> Unit,
    onRenameClick: (SavedDatasetModel) -> Unit,
    onDeleteClick: (SavedDatasetModel) -> Unit,
    onExportClick: ((Set<String>?) -> Unit)? = null,
    onImportClick: (() -> Unit)? = null,
) {
    if (showDialog) {
        var selectedIds by remember(savedDatasets) { mutableStateOf(setOf<String>()) }
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Manage Saved Filters")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onExportClick != null && savedDatasets.isNotEmpty()) {
                            val allSelected = selectedIds.size == savedDatasets.size
                            TextButton(onClick = {
                                selectedIds = if (allSelected) emptySet() else savedDatasets.map { it.id }.toSet()
                            }) {
                                Text(if (allSelected) "Deselect All" else "Select All")
                            }
                            TextButton(onClick = {
                                onExportClick(if (selectedIds.isEmpty()) null else selectedIds)
                            }) {
                                val label =
                                    if (selectedIds.isEmpty() || selectedIds.size == savedDatasets.size) {
                                        "Export All"
                                    } else {
                                        "Export (${selectedIds.size})"
                                    }
                                Text(label)
                            }
                        }
                        if (onImportClick != null) {
                            TextButton(onClick = onImportClick) { Text("Import") }
                        }
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                ) {
                    if (savedDatasets.isEmpty()) {
                        Text("No saved filters.")
                    } else {
                        savedDatasets.forEach { dataset ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = dataset.id in selectedIds,
                                    onCheckedChange = { checked ->
                                        selectedIds =
                                            if (checked) selectedIds + dataset.id else selectedIds - dataset.id
                                    },
                                )
                                Column(
                                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                                ) {
                                    Text(dataset.name, fontWeight = FontWeight.Medium)
                                    val typeText = if (dataset.target == "INVENTORY") "Inventory target" else "Catalog target"
                                    Text(
                                        typeText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row {
                                    if (onExportClick != null) {
                                        TooltipIconButton(
                                            text = "Export Filter",
                                            onClick = { onExportClick(setOf(dataset.id)) },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Download,
                                                contentDescription = "Export Filter",
                                            )
                                        }
                                    }
                                    TooltipIconButton(
                                        text = "Rename Filter",
                                        onClick = { onRenameClick(dataset) },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Rename Filter",
                                        )
                                    }
                                    TooltipIconButton(
                                        text = "Delete Filter",
                                        onClick = { onDeleteClick(dataset) },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "Delete Filter",
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissRequest) { Text("Close") }
            },
        )
    }
}

@Composable
fun BulkDeleteDialog(
    showDialog: Boolean,
    totalCount: Long,
    onDismissRequest: () -> Unit,
    onDeleteConfirm: () -> Unit,
) {
    if (showDialog) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text("Delete Items") },
            text = {
                Text(
                    "You are about to delete ALL $totalCount items matching your current search/filter. This action cannot be undone.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onDeleteConfirm,
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = onDismissRequest) { Text("Cancel") }
            },
        )
    }
}

/**
 * Confirmation dialog for bulk adding matching reference items to the user's inventory with customizable
 * status, location, condition grade, quantity, financials, acquisition source, and date.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkAddToInventoryDialog(
    showDialog: Boolean,
    totalCount: Long,
    locations: List<LocationModel>,
    conditions: List<ConditionModel> = emptyList(),
    onDismissRequest: () -> Unit,
    onConfirm: (options: BulkAddToInventoryOptions) -> Unit,
    onCreateLocation: ((name: String, type: String, parentLocationId: String?, onCreated: (String) -> Unit) -> Unit)? = null,
) {
    if (showDialog) {
        var selectedStatus by remember { mutableStateOf(InventoryStatus.OWNED) }
        var statusExpanded by remember { mutableStateOf(false) }

        var selectedLocationId by remember {
            mutableStateOf(locations.firstOrNull()?.id)
        }
        var hasClearedLocation by remember { mutableStateOf(false) }
        val isLocationRequired = selectedStatus != InventoryStatus.WANTED
        androidx.compose.runtime.LaunchedEffect(locations, isLocationRequired) {
            val shouldAutoSelect = selectedLocationId == null && !hasClearedLocation
            if (shouldAutoSelect && isLocationRequired && locations.isNotEmpty()) {
                selectedLocationId = locations.first().id
            }
        }
        var locationExpanded by remember { mutableStateOf(false) }
        var showQuickAddLocationDialog by remember { mutableStateOf(false) }

        var selectedConditionId by remember { mutableStateOf<Long?>(null) }
        var conditionExpanded by remember { mutableStateOf(false) }

        var quantityStr by remember { mutableStateOf("1") }
        var purchasePriceStr by remember { mutableStateOf("") }
        var currentValueStr by remember { mutableStateOf("") }
        var acquiredFromStr by remember { mutableStateOf("") }
        var acquisitionDateStr by remember { mutableStateOf("") }
        var isLumpSumLot by remember { mutableStateOf(false) }
        var lotNameStr by remember { mutableStateOf("Acquisition Lot ${getCurrentIsoDate()}") }
        var additionalCostStr by remember { mutableStateOf("") }
        var allocationMethod by remember { mutableStateOf(org.edranor.omnix.feature.inventory.domain.LotAllocationMethod.CATALOG_RATIO) }

        val isLocationValid = !isLocationRequired || (!selectedLocationId.isNullOrBlank() && locations.isNotEmpty())
        val parsedQuantity = quantityStr.toIntOrNull()
        val isQuantityValid = parsedQuantity != null && parsedQuantity > 0
        val isPurchasePriceValid = purchasePriceStr.isBlank() || (purchasePriceStr.toDoubleOrNull()?.let { it >= 0.0 } == true)
        val isCurrentValueValid = currentValueStr.isBlank() || (currentValueStr.toDoubleOrNull()?.let { it >= 0.0 } == true)
        val isAdditionalCostValid = additionalCostStr.isBlank() || (additionalCostStr.toDoubleOrNull()?.let { it >= 0.0 } == true)
        val isFormValid = isLocationValid && isQuantityValid && isPurchasePriceValid && isCurrentValueValid && isAdditionalCostValid

        val scrollState = rememberScrollState()

        AlertDialog(
            modifier = Modifier.widthIn(min = 480.dp, max = 600.dp),
            onDismissRequest = onDismissRequest,
            title = { Text("Add to Inventory") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(scrollState).padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        "Add all $totalCount matching items to your inventory.",
                        style = MaterialTheme.typography.bodyMedium,
                    )

                    // Status Dropdown
                    ExposedDropdownMenuBox(
                        expanded = statusExpanded,
                        onExpandedChange = { statusExpanded = !statusExpanded },
                    ) {
                        OutlinedTextField(
                            value =
                                when (selectedStatus) {
                                    InventoryStatus.OWNED -> "Owned"
                                    InventoryStatus.WANTED -> "Wanted"
                                    InventoryStatus.FOR_SALE -> "For Sale"
                                    InventoryStatus.IN_TRANSIT -> "In Transit"
                                    InventoryStatus.SOLD -> "Sold"
                                    InventoryStatus.TRADED -> "Traded"
                                    InventoryStatus.DISPOSAL -> "Disposal"
                                    InventoryStatus.FOR_SALE_INVALID -> "For Sale (Invalid)"
                                    InventoryStatus.RESERVED -> "Reserved"
                                },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Status") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusExpanded) },
                            modifier =
                                Modifier
                                    .menuAnchor(
                                        androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                        true,
                                    ).fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = statusExpanded,
                            onDismissRequest = { statusExpanded = false },
                        ) {
                            listOf(
                                InventoryStatus.OWNED to "Owned",
                                InventoryStatus.WANTED to "Wanted",
                                InventoryStatus.FOR_SALE to "For Sale",
                                InventoryStatus.FOR_SALE_INVALID to "For Sale (Invalid)",
                                InventoryStatus.RESERVED to "Reserved",
                                InventoryStatus.IN_TRANSIT to "In Transit",
                            ).forEach { (status, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        selectedStatus = status
                                        statusExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    // Location Dropdown (Required if status != WANTED)
                    if (isLocationRequired && locations.isEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "No locations available. Please create a location first.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f),
                            )
                            if (onCreateLocation != null) {
                                OutlinedButton(onClick = { showQuickAddLocationDialog = true }) {
                                    Text("New Location")
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ExposedDropdownMenuBox(
                                expanded = locationExpanded,
                                onExpandedChange = { locationExpanded = !locationExpanded },
                                modifier = Modifier.weight(1f),
                            ) {
                                val selectedLoc = locations.find { it.id == selectedLocationId }
                                val displayText =
                                    selectedLoc?.fullPath ?: selectedLoc?.name ?: if (isLocationRequired) "Select Location" else "None"
                                OutlinedTextField(
                                    value = displayText,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(if (isLocationRequired) "Location *" else "Location (Optional)") },
                                    isError = isLocationRequired && selectedLocationId.isNullOrBlank(),
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = locationExpanded) },
                                    modifier =
                                        Modifier
                                            .menuAnchor(
                                                androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                                true,
                                            ).fillMaxWidth(),
                                )
                                ExposedDropdownMenu(
                                    expanded = locationExpanded,
                                    onDismissRequest = { locationExpanded = false },
                                ) {
                                    if (!isLocationRequired) {
                                        DropdownMenuItem(
                                            text = { Text("None") },
                                            onClick = {
                                                selectedLocationId = null
                                                hasClearedLocation = true
                                                locationExpanded = false
                                            },
                                        )
                                    }
                                    locations.forEach { location ->
                                        DropdownMenuItem(
                                            text = { Text(location.fullPath ?: location.name) },
                                            onClick = {
                                                selectedLocationId = location.id
                                                hasClearedLocation = false
                                                locationExpanded = false
                                            },
                                        )
                                    }
                                }
                            }
                            if (onCreateLocation != null) {
                                TooltipIconButton(
                                    text = "New Location",
                                    onClick = { showQuickAddLocationDialog = true },
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "New Location",
                                    )
                                }
                            }
                        }
                    }

                    if (onCreateLocation != null) {
                        org.edranor.omnix.feature.inventory.ui.QuickAddLocationDialog(
                            showDialog = showQuickAddLocationDialog,
                            availableLocations = locations,
                            onDismiss = { showQuickAddLocationDialog = false },
                            onConfirm = { name, type, parentId ->
                                showQuickAddLocationDialog = false
                                onCreateLocation(name, type, parentId) { newId ->
                                    selectedLocationId = newId
                                    hasClearedLocation = false
                                }
                            },
                        )
                    }

                    // Condition Dropdown
                    if (conditions.isNotEmpty()) {
                        ExposedDropdownMenuBox(
                            expanded = conditionExpanded,
                            onExpandedChange = { conditionExpanded = !conditionExpanded },
                        ) {
                            val selectedCond = conditions.find { it.id == selectedConditionId }
                            val displayText = selectedCond?.description ?: selectedCond?.code ?: "None"
                            OutlinedTextField(
                                value = displayText,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Condition Grade (Optional)") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = conditionExpanded) },
                                modifier =
                                    Modifier
                                        .menuAnchor(
                                            androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                            true,
                                        ).fillMaxWidth(),
                            )
                            ExposedDropdownMenu(
                                expanded = conditionExpanded,
                                onDismissRequest = { conditionExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("None") },
                                    onClick = {
                                        selectedConditionId = null
                                        conditionExpanded = false
                                    },
                                )
                                conditions.forEach { condition ->
                                    DropdownMenuItem(
                                        text = { Text(condition.description ?: condition.code) },
                                        onClick = {
                                            selectedConditionId = condition.id
                                            conditionExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Quantity per item
                    OutlinedTextField(
                        value = quantityStr,
                        onValueChange = { quantityStr = it },
                        label = { Text("Quantity per Item *") },
                        isError = !isQuantityValid,
                        supportingText =
                            if (!isQuantityValid) {
                                { Text("Quantity must be a positive integer") }
                            } else {
                                null
                            },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Lot Grouping / Lump Sum Allocation
                    if (totalCount > 1) {
                        Surface(
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth().clickable { isLumpSumLot = !isLumpSumLot },
                                ) {
                                    Checkbox(checked = isLumpSumLot, onCheckedChange = { isLumpSumLot = it })
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            "Allocate as Single Lot / Lump Sum",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            "Distribute purchase price pro-rata across all $totalCount items",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                if (isLumpSumLot) {
                                    OutlinedTextField(
                                        value = lotNameStr,
                                        onValueChange = { lotNameStr = it },
                                        label = { Text("Lot / Set Name") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        FilterChip(
                                            selected = allocationMethod == org.edranor.omnix.feature.inventory.domain.LotAllocationMethod.CATALOG_RATIO,
                                            onClick = {
                                                allocationMethod = org.edranor.omnix.feature.inventory.domain.LotAllocationMethod.CATALOG_RATIO
                                            },
                                            label = { Text("Catalog Ratio") },
                                            modifier = Modifier.weight(1f),
                                        )
                                        FilterChip(
                                            selected = allocationMethod == org.edranor.omnix.feature.inventory.domain.LotAllocationMethod.EQUAL_SPLIT,
                                            onClick = {
                                                allocationMethod = org.edranor.omnix.feature.inventory.domain.LotAllocationMethod.EQUAL_SPLIT
                                            },
                                            label = { Text("Equal Split") },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    OutlinedTextField(
                                        value = additionalCostStr,
                                        onValueChange = { additionalCostStr = it },
                                        label = { Text("Additional Fees / Shipping ($)") },
                                        isError = !isAdditionalCostValid,
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }

                    // Financials: Purchase Price & Current Value
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = purchasePriceStr,
                            onValueChange = { purchasePriceStr = it },
                            label = { Text(if (isLumpSumLot) "Total Lot Price ($)" else "Purchase Price") },
                            isError = !isPurchasePriceValid,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = currentValueStr,
                            onValueChange = { currentValueStr = it },
                            label = { Text("Current Value") },
                            isError = !isCurrentValueValid,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Acquired From
                    OutlinedTextField(
                        value = acquiredFromStr,
                        onValueChange = { acquiredFromStr = it },
                        label = { Text("Acquired From (Vendor / Source)") },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Acquisition Date with "Today" shortcut
                    OutlinedTextField(
                        value = acquisitionDateStr,
                        onValueChange = { acquisitionDateStr = it },
                        label = { Text("Acquisition Date (YYYY-MM-DD)") },
                        trailingIcon = {
                            TextButton(
                                onClick = { acquisitionDateStr = getCurrentIsoDate() },
                            ) {
                                Text("Today")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onConfirm(
                            BulkAddToInventoryOptions(
                                locationId = selectedLocationId,
                                quantity = parsedQuantity ?: 1,
                                conditionId = selectedConditionId,
                                status = selectedStatus,
                                purchasePrice = purchasePriceStr.toDoubleOrNull(),
                                currentValue = currentValueStr.toDoubleOrNull(),
                                acquiredFrom = acquiredFromStr.takeIf { it.isNotBlank() },
                                acquisitionDate = acquisitionDateStr.takeIf { it.isNotBlank() },
                                isLumpSumLot = isLumpSumLot,
                                lotName = lotNameStr.takeIf { it.isNotBlank() },
                                lotType = org.edranor.omnix.feature.inventory.domain.LotType.SET,
                                allocationMethod = allocationMethod,
                                additionalCost = additionalCostStr.toDoubleOrNull(),
                            ),
                        )
                    },
                    enabled = isFormValid,
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRequest) { Text("Cancel") }
            },
        )
    }
}

/**
 * Confirmation dialog for bulk adding matching reference items to the user's wanted wishlist.
 */
@Composable
fun BulkAddToWishlistDialog(
    showDialog: Boolean,
    totalCount: Long,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
) {
    if (showDialog) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text("Add to Wishlist") },
            text = {
                Text("Add all $totalCount matching items to your wishlist?")
            },
            confirmButton = {
                TextButton(onClick = onConfirm) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRequest) { Text("Cancel") }
            },
        )
    }
}
