package org.edranor.timbrix.feature.inventory.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.timbrix.feature.inventory.domain.LocationModel
import org.edranor.timbrix.feature.inventory.presentation.LocationManagementViewModel
import org.edranor.timbrix.theme.Dimens
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationManagementScreen(
    onOpenDrawer: () -> Unit,
    viewModel: LocationManagementViewModel = koinViewModel<LocationManagementViewModel>(),
) {
    val locations by viewModel.locations.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var locationToEdit by remember { mutableStateOf<LocationModel?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Locations") },
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(Icons.Outlined.Menu, contentDescription = "Open Menu")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Location")
            }
        },
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            if (locations.isEmpty()) {
                Text(
                    text = "No locations found. Add one!",
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(Dimens.paddingMedium),
                ) {
                    items(locations, key = { it.id }) { location ->
                        LocationItemRow(
                            location = location,
                            onEdit = { locationToEdit = location },
                            onDelete = { viewModel.deleteLocation(location.id) },
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        LocationDialog(
            initialLocation = null,
            onDismiss = { showAddDialog = false },
            onSave = { name, type, parentId ->
                viewModel.addLocation(name, type, parentId)
                showAddDialog = false
            },
        )
    }

    if (locationToEdit != null) {
        LocationDialog(
            initialLocation = locationToEdit,
            onDismiss = { locationToEdit = null },
            onSave = { name, type, parentId ->
                viewModel.updateLocation(locationToEdit!!.id, name, type, parentId)
                locationToEdit = null
            },
        )
    }
}

@Composable
fun LocationItemRow(
    location: LocationModel,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onEdit)
                .padding(Dimens.paddingMedium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = location.name, style = MaterialTheme.typography.titleMedium)
            Text(text = "Type: ${location.type}", style = MaterialTheme.typography.bodySmall)
        }
        Row {
            IconButton(onClick = onEdit) {
                Icon(Icons.Outlined.Edit, contentDescription = "Edit")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete")
            }
        }
    }
}

@Composable
fun LocationDialog(
    initialLocation: LocationModel?,
    onDismiss: () -> Unit,
    onSave: (name: String, type: String, parentLocationId: String?) -> Unit,
) {
    var name by remember { mutableStateOf(initialLocation?.name ?: "") }
    var type by remember { mutableStateOf(initialLocation?.type ?: "Box") } // Default to "Box"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialLocation == null) "Add Location" else "Edit Location") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Location Name (e.g. Album 1)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = type,
                    onValueChange = { type = it },
                    label = { Text("Location Type (e.g. Album, Box, Folder)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                // Hierarchy (Parent Location) could be added here later with a dropdown.
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, type, null) },
                enabled = name.isNotBlank() && type.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
