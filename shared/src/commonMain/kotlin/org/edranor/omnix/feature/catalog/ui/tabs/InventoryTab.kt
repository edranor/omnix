package org.edranor.omnix.feature.catalog.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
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

@Composable
fun InventoryTab(
    inventorySummary: List<org.edranor.omnix.database.GetInventorySummaryForReferenceItem>,
    onEditItem: (String) -> Unit,
) {
    if (inventorySummary.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No inventory items found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            count = inventorySummary.size,
            key = { index -> inventorySummary[index].id + (inventorySummary[index].location_name ?: "") },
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
                    if (summary.condition_code != null) {
                        Text("Condition: ${summary.condition_code}")
                    }
                    if (summary.location_name != null) {
                        Text("Location: ${summary.location_name} (Qty: ${summary.quantity ?: 1})")
                    } else {
                        Text("Location: Unassigned (Qty: ${summary.quantity ?: 1})")
                    }
                    if (summary.purchase_price != null) {
                        Text("Purchase Price: ${summary.purchase_price}")
                    }
                    if (summary.acquisition_date != null) {
                        Text("Acquired: ${summary.acquisition_date}")
                    }
                }
            }
        }
    }
}
