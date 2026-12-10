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

package org.edranor.omnix.companion.ui.tabs

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.edranor.omnix.companion.domain.resolveOwnershipInfo
import org.edranor.omnix.core.utils.decodeImageBitmap
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.VisualMatchResult
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.usecase.NativeVisualSearchUseCase
import org.edranor.omnix.feature.catalog.presentation.CatalogViewModel
import org.edranor.omnix.feature.catalog.ui.rememberImagePickerLauncher
import org.edranor.omnix.theme.Dimens
import org.koin.compose.getKoin

/**
 * Mobile camera capture and offline visual search identification tab in Omnix Companion.
 *
 * @param viewModel Injected [CatalogViewModel] providing image loading and AI analysis.
 * @param onSelectItem Callback invoked when a matched item is selected to view details.
 * @param nativeVisualSearchUseCase Injected native visual search engine for offline perceptual hash matching.
 * @param referenceItemsRepository Injected reference item repository to resolve matched item details.
 * @param modifier Composable layout modifier.
 */
@Composable
fun CompanionIdentifyTab(
    viewModel: CatalogViewModel,
    onSelectItem: (ReferenceItemModel) -> Unit,
    nativeVisualSearchUseCase: NativeVisualSearchUseCase? = getKoin().getOrNull(),
    referenceItemsRepository: ReferenceItemsRepository? = getKoin().getOrNull(),
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var capturedBytes by remember { mutableStateOf<ByteArray?>(null) }
    var previewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var isSearching by remember { mutableStateOf(false) }
    var searchMatches by remember { mutableStateOf<List<VisualMatchResult>?>(null) }
    var searchError by remember { mutableStateOf<String?>(null) }

    val pickImageLauncher =
        rememberImagePickerLauncher { bytes ->
            capturedBytes = bytes
            previewBitmap = decodeImageBitmap(bytes)
            searchError = null
            searchMatches = null

            if (nativeVisualSearchUseCase != null) {
                isSearching = true
                scope.launch {
                    val payload =
                        try {
                            withContext(Dispatchers.Default) {
                                nativeVisualSearchUseCase.execute(bytes)
                            }
                        } catch (ce: kotlinx.coroutines.CancellationException) {
                            throw ce
                        } catch (_: Exception) {
                            null
                        } finally {
                            isSearching = false
                        }
                    if (payload != null) {
                        searchMatches = payload.matches
                    } else {
                        searchError = "Could not extract perceptual features from this photo."
                    }
                }
            } else {
                // Fall back to catalog view model execution
                viewModel.executeNativeVisualSearch(bytes)
            }
        }

    Column(
        modifier = modifier.fillMaxSize().padding(Dimens.paddingMedium),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (capturedBytes == null) {
            // Empty state: Hero card promoting bourse specimen identification
            Card(
                modifier = Modifier.fillMaxWidth().padding(top = Dimens.paddingMedium),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(64.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(36.dp),
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Identify Stamps & Specimens",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "Snap a photo of any item at a bourse or dealer table to find matching catalog entries instantly and 100% offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }

                    Button(
                        onClick = pickImageLauncher,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Take Photo or Choose Image", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else {
            // Query image preview header
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val bitmap = previewBitmap
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = "Captured specimen",
                            modifier = Modifier.size(64.dp),
                            contentScale = ContentScale.Fit,
                        )
                    } else {
                        Surface(
                            modifier = Modifier.size(64.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.ImageSearch, contentDescription = null)
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isSearching) "Searching collection..." else "Query Specimen Photo",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        val matchesCount = searchMatches?.size
                        Text(
                            text =
                                if (isSearching) {
                                    "Comparing perceptual hashes..."
                                } else if (matchesCount != null) {
                                    "$matchesCount candidate matches found"
                                } else {
                                    "Photo analyzed"
                                },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    IconButton(onClick = {
                        capturedBytes = null
                        previewBitmap = null
                        searchMatches = null
                        searchError = null
                    }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Clear photo")
                    }
                }
            }

            Spacer(modifier = Modifier.height(Dimens.paddingMedium))

            // Action row: Retake photo or analyze with AI
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = pickImageLauncher,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Photo", style = MaterialTheme.typography.labelMedium)
                }

                Button(
                    onClick = {
                        capturedBytes?.let { viewModel.identifyStampBytes(it) }
                    },
                    modifier = Modifier.weight(1.2f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Analyze with AI", style = MaterialTheme.typography.labelMedium)
                }
            }

            Spacer(modifier = Modifier.height(Dimens.paddingSmall))

            // Results list or loading indicator
            if (isSearching) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(Dimens.paddingLarge),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Matching perceptual visual hashes...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else if (searchError != null) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(Dimens.paddingLarge),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = searchError ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                val matches = searchMatches
                if (matches != null && matches.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(Dimens.paddingLarge),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "No matching reference items found in the current collection snapshot.\nTry with a clearer angle or higher contrast.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else if (matches != null) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                    ) {
                        items(items = matches, key = { it.itemId }) { match ->
                            CompanionVisualMatchCard(
                                match = match,
                                referenceItemsRepository = referenceItemsRepository,
                                onClick = {
                                    scope.launch {
                                        val fullItem = referenceItemsRepository?.getReferenceItemById(match.itemId)?.firstOrNull()
                                        if (fullItem != null) {
                                            onSelectItem(fullItem)
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Mobile touch card displaying a ranked visual similarity search match.
 */
@Composable
private fun CompanionVisualMatchCard(
    match: VisualMatchResult,
    referenceItemsRepository: ReferenceItemsRepository?,
    onClick: () -> Unit,
) {
    val ownershipSummaries by referenceItemsRepository?.getInventorySummaryForReferenceItem(match.itemId)?.collectAsState(emptyList())
        ?: remember { mutableStateOf(emptyList()) }
    val ownershipInfo = remember(ownershipSummaries) { resolveOwnershipInfo(ownershipSummaries) }

    val pct = (match.similarityScore * 100).toInt().coerceIn(0, 100)
    val (chipBg, chipFg) =
        when {
            pct >= 90 -> Color(0xFF2E7D32).copy(alpha = 0.15f) to Color(0xFF2E7D32)
            pct >= 75 -> Color(0xFFF57F17).copy(alpha = 0.15f) to Color(0xFFF57F17)
            else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        }

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = match.title ?: "Untitled Item",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(start = 8.dp),
                    ) {
                        CompanionOwnershipBadge(ownership = ownershipInfo)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = chipBg,
                        ) {
                            Text(
                                text = "$pct% Match",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontWeight = FontWeight.Bold,
                                color = chipFg,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    match.catalogCode?.let { code ->
                        Text(
                            text = code,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    match.countryName?.let { country ->
                        Text(
                            text = country,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    match.issueYear?.let { year ->
                        Text(
                            text = "($year)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
