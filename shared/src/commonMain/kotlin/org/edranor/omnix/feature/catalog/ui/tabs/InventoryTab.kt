package org.edranor.omnix.feature.catalog.ui.tabs

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.utils.decodeImageBitmap
import org.edranor.omnix.feature.catalog.ui.*
import org.edranor.omnix.feature.catalog.ui.components.*
import org.edranor.omnix.ui.components.pageUpDownScroll

/**
 * Tab displaying inventory instances allocated to a reference item.
 */
@Composable
fun InventoryTab(
    inventorySummary: List<org.edranor.omnix.feature.inventory.domain.InventorySummaryModel>,
    onEditItem: (String) -> Unit,
    onAddToCollection: () -> Unit = {},
    onAddInstance: (() -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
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
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Photo thumbnail preview (64dp)
                        val imageHash = summary.primaryImageHash?.takeIf { it.isNotBlank() }
                        if (imageHash != null) {
                            var isLoading by remember(imageHash) { mutableStateOf(onLoadImageBlob != null) }
                            var loadedBytes by remember(imageHash) { mutableStateOf<ByteArray?>(null) }
                            LaunchedEffect(imageHash, onLoadImageBlob) {
                                if (onLoadImageBlob != null) {
                                    isLoading = true
                                    loadedBytes = onLoadImageBlob(imageHash)
                                    isLoading = false
                                } else {
                                    isLoading = false
                                }
                            }
                            Surface(
                                modifier = Modifier.size(64.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = 1.dp,
                            ) {
                                if (isLoading) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    }
                                } else {
                                    val currentBytes = loadedBytes
                                    val bitmap =
                                        remember(currentBytes) {
                                            currentBytes?.let { decodeImageBitmap(it, targetSize = 128) }
                                        }
                                    if (bitmap != null) {
                                        Image(
                                            bitmap = bitmap,
                                            contentDescription = "Inventory Copy Photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            Icon(
                                                imageVector = Icons.Outlined.PhotoCamera,
                                                contentDescription = "No photo attached",
                                                tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Surface(
                                modifier = Modifier.size(64.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = Icons.Outlined.PhotoCamera,
                                        contentDescription = "No photo attached",
                                        tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }

                        // Details column
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "Status: ${summary.status ?: "UNKNOWN"}",
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = { onEditItem(summary.id) }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit Item")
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
                            if (summary.currentValue != null) {
                                Text("Current Value: ${summary.currentValue}")
                            }
                            if (summary.acquiredFrom != null) {
                                Text("Source: ${summary.acquiredFrom}")
                            }
                            if (summary.soldPrice != null) {
                                val label = if (summary.status == "TRADED") "Trade Credit" else "Sold Price"
                                Text("$label: ${summary.soldPrice}")
                            }
                            if (summary.soldDate != null) {
                                val label = if (summary.status == "TRADED") "Trade Date" else "Sold Date"
                                Text("$label: ${summary.soldDate}")
                            }
                            if (summary.dispositionNotes != null) {
                                val label = if (summary.status == "TRADED") "Trade Details" else "Disposition"
                                Text("$label: ${summary.dispositionNotes}")
                            }
                            if (summary.realizedGainLoss != null) {
                                val isGain = summary.realizedGainLoss >= 0
                                Text(
                                    "Realized Gain/Loss: ${if (isGain) "+" else ""}${((summary.realizedGainLoss * 100).toInt() / 100.0)}",
                                    color = if (isGain) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Medium,
                                )
                            } else if (summary.unrealizedGainLoss != null) {
                                val isGain = summary.unrealizedGainLoss >= 0
                                Text(
                                    "Unrealized Gain/Loss: ${if (isGain) "+" else ""}${((summary.unrealizedGainLoss * 100).toInt() / 100.0)}",
                                    color = if (isGain) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Medium,
                                )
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
}
