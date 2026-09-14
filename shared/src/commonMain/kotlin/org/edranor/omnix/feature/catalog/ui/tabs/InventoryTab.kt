package org.edranor.omnix.feature.catalog.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.ui.*
import org.edranor.omnix.feature.catalog.ui.components.*
import org.edranor.omnix.ui.components.pageUpDownScroll

@Composable
fun InventoryTab(
    inventorySummary: List<org.edranor.omnix.feature.inventory.domain.InventorySummaryModel>,
    onEditItem: (String) -> Unit,
    onAddToCollection: () -> Unit = {},
    onAddInstance: (() -> Unit)? = null,
) {
    val handleAdd = onAddInstance ?: onAddToCollection

    if (inventorySummary.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("No inventory items found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = handleAdd) {
                    Icon(
                        imageVector = Icons.Outlined.LibraryAdd,
                        contentDescription = "Add to Collection",
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add to Collection")
                }
            }
        }
        return
    }

    val listState = rememberLazyListState()
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(onClick = handleAdd) {
                Icon(
                    imageVector = Icons.Outlined.LibraryAdd,
                    contentDescription = "Add to Collection",
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add to Collection")
            }
        }
        androidx.compose.foundation.lazy.LazyColumn(
            state = listState,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pageUpDownScroll(listState),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(
                count = inventorySummary.size,
                key = { index -> inventorySummary[index].id + (inventorySummary[index].locationName ?: "") },
            ) { index ->
                val summary = inventorySummary[index]
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Status: ${summary.status ?: "UNKNOWN"}",
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { onEditItem(summary.id) }) {
                                Icon(androidx.compose.material.icons.Icons.Outlined.Edit, contentDescription = "Edit Item")
                            }
                        }
                        if (summary.conditionCode != null) {
                            Text("Condition: ${summary.conditionCode}")
                        }
                        if (summary.locationName != null) {
                            Text("Location: ${summary.locationName} (Qty: ${summary.quantity ?: 1})")
                        } else {
                            Text("Location: Unassigned (Qty: ${summary.quantity ?: 1})")
                        }
                        if (summary.purchasePrice != null) {
                            Text("Purchase Price: ${summary.purchasePrice}")
                        }
                        if (summary.acquisitionDate != null) {
                            Text("Acquired: ${summary.acquisitionDate}")
                        }
                    }
                }
            }
        }
    }
}
