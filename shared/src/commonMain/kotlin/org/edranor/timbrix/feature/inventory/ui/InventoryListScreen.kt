package org.edranor.timbrix.feature.inventory.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.timbrix.feature.inventory.presentation.InventoryListViewModel
import org.edranor.timbrix.theme.Dimens
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryListScreen(
    onOpenDrawer: () -> Unit,
    viewModel: InventoryListViewModel = koinViewModel<InventoryListViewModel>()
) {
    val items by viewModel.inventoryItems.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Inventory") },
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(Icons.Outlined.Menu, contentDescription = "Open Menu")
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            if (items.isEmpty()) {
                Text(
                    text = "Your collection is empty.",
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(Dimens.paddingMedium)
                ) {
                    items(items, key = { it.id }) { item ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = Dimens.paddingSmall),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(Dimens.paddingMedium)) {
                                Text(text = "Status: ${item.status}", style = MaterialTheme.typography.labelLarge)
                                Text(text = "Ref Item ID: ${item.referenceItemId}", style = MaterialTheme.typography.bodyMedium)
                                if (item.purchasePrice != null) {
                                    Text(text = "Price: ${item.purchasePrice}", style = MaterialTheme.typography.bodyMedium)
                                }
                                if (item.locationQuantities.isNotEmpty()) {
                                    Text(text = "Locations: ${item.locationQuantities.size}", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
