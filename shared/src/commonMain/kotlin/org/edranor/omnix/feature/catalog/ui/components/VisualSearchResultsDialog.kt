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

package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import org.edranor.omnix.core.utils.decodeImageBitmap
import org.edranor.omnix.feature.catalog.domain.VisualMatchResult
import org.edranor.omnix.feature.catalog.domain.VisualSearchPayload
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.roundToInt

/**
 * Modal dialog presenting visual image similarity search results with query preview and ranked matches.
 *
 * @param payload The visual search payload containing query thumbnail, hashes, and ranked matches.
 * @param onDismiss Callback when the dialog is closed.
 * @param onSelectMatch Callback when a matched catalog item is selected to view details.
 * @param onFilterCatalog Optional callback to filter the catalog view to the matched item IDs.
 * @param onClearSearch Optional callback to clear active visual search results and dismiss dialog.
 * @param onLoadImageBlob Optional suspended callback to retrieve raw SQLite image blob bytes by ID.
 * @param onNewSearch Optional callback to launch a new visual search with another image or photo.
 */
@OptIn(ExperimentalEncodingApi::class)
@Composable
fun VisualSearchResultsDialog(
    payload: VisualSearchPayload,
    onDismiss: () -> Unit,
    onSelectMatch: (String) -> Unit,
    onFilterCatalog: ((List<String>) -> Unit)? = null,
    onClearSearch: (() -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    onNewSearch: (() -> Unit)? = null,
) {
    var queryBitmap by remember(payload.queryImageBase64) { mutableStateOf<ImageBitmap?>(null) }
    var showLowConfidence by remember { mutableStateOf(false) }

    val defaultColorWeight = 0.40f
    val defaultGeomWeight = 0.35f
    val defaultTextWeight = 0.15f
    val defaultOrbWeight = 0.10f

    var colorWeight by remember { mutableStateOf(defaultColorWeight) }
    var geomWeight by remember { mutableStateOf(defaultGeomWeight) }
    var textWeight by remember { mutableStateOf(defaultTextWeight) }
    var orbWeight by remember { mutableStateOf(defaultOrbWeight) }
    var showTuning by remember { mutableStateOf(false) }

    val isCustomWeights =
        colorWeight != defaultColorWeight ||
            geomWeight != defaultGeomWeight ||
            textWeight != defaultTextWeight ||
            orbWeight != defaultOrbWeight

    val dynamicallyRankedMatches =
        remember(payload.matches, colorWeight, geomWeight, textWeight, orbWeight) {
            if (!isCustomWeights) {
                payload.matches
            } else {
                payload.matches.map { match ->
                    val phashSim = 1.0 - (match.phashDistance.toDouble() / 64.0)
                    val dhashSim = 1.0 - (match.dhashDistance.toDouble() / 64.0)
                    val geomSim = (phashSim * 0.60) + (dhashSim * 0.40)
                    val colSim = match.colorSimilarity ?: geomSim
                    val orbSim = match.orbMatches?.let { (it.toDouble() / 25.0).coerceIn(0.0, 1.0) } ?: 0.0

                    val weightedBase = (geomSim * geomWeight) + (colSim * colorWeight) + (orbSim * orbWeight)
                    val totalWeight = geomWeight + colorWeight + (if (match.orbMatches != null) orbWeight else 0f)
                    var score = if (totalWeight > 0f) (weightedBase / totalWeight).toDouble().coerceIn(0.0, 1.0) else geomSim

                    val textSim = match.textSimilarity
                    if (textSim != null && textWeight > 0f) {
                        val tw = textWeight.toDouble()
                        score =
                            if (textSim >= 0.4) {
                                (score * (1.0 - tw * 0.5) + textSim * (tw * 0.5)).coerceIn(0.0, 1.0)
                            } else {
                                (score * (1.0 - tw * 0.8)).coerceIn(0.0, 1.0)
                            }
                    }

                    match.copy(similarityScore = score)
                }.sortedByDescending { it.similarityScore }
            }
        }

    val highConfidenceMatches =
        remember(dynamicallyRankedMatches) {
            dynamicallyRankedMatches.filter { it.similarityScore >= 0.70 }
        }
    val lowConfidenceMatches =
        remember(dynamicallyRankedMatches) {
            dynamicallyRankedMatches.filter { it.similarityScore < 0.70 }
        }
    val displayedMatches = if (showLowConfidence) dynamicallyRankedMatches else highConfidenceMatches

    LaunchedEffect(payload.queryImageBase64) {
        val b64 = payload.queryImageBase64
        if (!b64.isNullOrBlank()) {
            try {
                val rawB64 = if (b64.contains(",")) b64.substringAfter(",") else b64
                val cleanB64 = rawB64.filterNot { it.isWhitespace() }
                val bytes = Base64.Mime.decode(cleanB64)
                queryBitmap = decodeImageBitmap(bytes, targetSize = 512)
            } catch (_: Exception) {
                queryBitmap = null
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier =
                Modifier
                    .widthIn(min = 720.dp, max = 1100.dp)
                    .fillMaxWidth(0.85f)
                    .fillMaxHeight(0.85f)
                    .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.ImageSearch,
                            contentDescription = "Visual Search",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Visual Search Results",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            val subtitleText =
                                when {
                                    payload.matches.isEmpty() -> "0 candidate match(es) found in catalog"
                                    showLowConfidence -> "${payload.matches.size} candidate match(es) (all confidence levels)"
                                    highConfidenceMatches.isNotEmpty() && lowConfidenceMatches.isNotEmpty() ->
                                        "${highConfidenceMatches.size} match(es) ≥ 70% • ${lowConfidenceMatches.size} low-confidence hidden"
                                    highConfidenceMatches.isNotEmpty() ->
                                        "${highConfidenceMatches.size} match(es) ≥ 70%"
                                    else ->
                                        "0 match(es) ≥ 70% • ${lowConfidenceMatches.size} low-confidence available"
                                }
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onNewSearch != null) {
                            OutlinedButton(
                                onClick = onNewSearch,
                                modifier = Modifier.padding(end = 8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ImageSearch,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Load Another Image")
                            }
                        }
                        if (onClearSearch != null) {
                            OutlinedButton(
                                onClick = onClearSearch,
                                modifier = Modifier.padding(end = 8.dp),
                            ) {
                                Text("Clear Search")
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                // Split Layout: Left Query Preview, Right Matches
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Left Column: Query Image Details
                    Card(
                        modifier = Modifier.width(300.dp).fillMaxHeight(),
                        colors =
                            CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            ),
                    ) {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "Query Image",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            Box(
                                modifier =
                                    Modifier
                                        .size(200.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                val bm = queryBitmap
                                if (bm != null) {
                                    Image(
                                        bitmap = bm,
                                        contentDescription = "Search Image",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Fit,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.ImageSearch,
                                        contentDescription = null,
                                        modifier = Modifier.size(48.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Hashes metadata
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "DCT pHash:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "0x" + payload.queryPhash.toULong().toString(16).padStart(16, '0'),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                )

                                Spacer(modifier = Modifier.height(2.dp))

                                Text(
                                    text = "Gradient dHash:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "0x" + payload.queryDhash.toULong().toString(16).padStart(16, '0'),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                )

                                if (!payload.queryText.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))

                                    Text(
                                        text = "Detected Text:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = payload.queryText,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Advanced Weight Tuning Card
                            OutlinedCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                colors =
                                    CardDefaults.outlinedCardColors(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                    ),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(4.dp))
                                                .clickable { showTuning = !showTuning },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Tune,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isCustomWeights) "Weights (Custom)" else "Tuning Weights",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color =
                                                    if (isCustomWeights) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                            )
                                        }
                                        Icon(
                                            imageVector =
                                                if (showTuning) {
                                                    Icons.Default.ExpandLess
                                                } else {
                                                    Icons.Default.ExpandMore
                                                },
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    if (showTuning) {
                                        Spacer(modifier = Modifier.height(8.dp))

                                        WeightSliderRow(
                                            label = "🎨 Color",
                                            value = colorWeight,
                                            onValueChange = { colorWeight = it },
                                        )
                                        WeightSliderRow(
                                            label = "📐 Geometry",
                                            value = geomWeight,
                                            onValueChange = { geomWeight = it },
                                        )
                                        WeightSliderRow(
                                            label = "🔤 Text / Denom",
                                            value = textWeight,
                                            onValueChange = { textWeight = it },
                                        )
                                        WeightSliderRow(
                                            label = "🔍 ORB Keypoints",
                                            value = orbWeight,
                                            onValueChange = { orbWeight = it },
                                        )

                                        if (isCustomWeights) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            TextButton(
                                                onClick = {
                                                    colorWeight = defaultColorWeight
                                                    geomWeight = defaultGeomWeight
                                                    textWeight = defaultTextWeight
                                                    orbWeight = defaultOrbWeight
                                                },
                                                modifier = Modifier.align(Alignment.End),
                                            ) {
                                                Icon(
                                                    Icons.Default.RestartAlt,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Reset Defaults", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            if (onFilterCatalog != null && displayedMatches.isNotEmpty()) {
                                Button(
                                    onClick = {
                                        onFilterCatalog(displayedMatches.map { it.itemId })
                                        onDismiss()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Filter Catalog (${displayedMatches.size})")
                                }
                            }
                        }
                    }

                    // Right Column: Matches List
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        if (payload.matches.isNotEmpty() && lowConfidenceMatches.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text =
                                        if (showLowConfidence) {
                                            "Showing all ${payload.matches.size} candidate(s)"
                                        } else {
                                            "${highConfidenceMatches.size} match(es) ≥ 70% confidence"
                                        },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                FilterChip(
                                    selected = showLowConfidence,
                                    onClick = { showLowConfidence = !showLowConfidence },
                                    label = {
                                        Text(
                                            if (showLowConfidence) {
                                                "Hide < 70%"
                                            } else {
                                                "Show < 70% (${lowConfidenceMatches.size})"
                                            },
                                        )
                                    },
                                )
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            if (displayedMatches.isEmpty()) {
                                if (payload.matches.isNotEmpty() && !showLowConfidence) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ImageSearch,
                                            contentDescription = null,
                                            modifier = Modifier.size(56.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Text(
                                            text = "No high-confidence matches (≥ 70%)",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "${lowConfidenceMatches.size} lower-confidence candidate(s) were found.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = { showLowConfidence = true }) {
                                                Text("Show Low-Confidence (${lowConfidenceMatches.size})")
                                            }
                                            if (onNewSearch != null) {
                                                Button(onClick = onNewSearch) {
                                                    Icon(
                                                        imageVector = Icons.Default.ImageSearch,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Load Another Image")
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ImageSearch,
                                            contentDescription = null,
                                            modifier = Modifier.size(64.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Text(
                                            text = "No matching items found",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "Ensure images in your catalog are indexed using the Image Feature Indexer.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (onNewSearch != null) {
                                            Spacer(modifier = Modifier.height(16.dp))
                                            Button(onClick = onNewSearch) {
                                                Icon(
                                                    imageVector = Icons.Default.ImageSearch,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Load Another Image")
                                            }
                                        }
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(displayedMatches, key = { "${it.itemId}_${it.imageHash}" }) { match ->
                                        VisualMatchCard(
                                            match = match,
                                            onClick = {
                                                onSelectMatch(match.itemId)
                                            },
                                            onLoadImageBlob = onLoadImageBlob,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisualMatchCard(
    match: VisualMatchResult,
    onClick: () -> Unit,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
) {
    val pct = (match.similarityScore * 100).roundToInt()
    val badgeColor =
        when {
            pct >= 90 -> Color(0xFF2E7D32) // Dark Green
            pct >= 80 -> Color(0xFF1565C0) // Blue
            pct >= 70 -> Color(0xFFF57F17) // Amber/Orange
            else -> Color(0xFF757575) // Grey
        }

    var matchBitmap by remember(match.primaryImagePath) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(match.primaryImagePath) {
        val path = match.primaryImagePath
        if (!path.isNullOrBlank() && path.startsWith("db://image/")) {
            val blobId = path.removePrefix("db://image/")
            val bytes = onLoadImageBlob?.invoke(blobId)
            if (bytes != null) {
                try {
                    matchBitmap = decodeImageBitmap(bytes, targetSize = 128)
                } catch (_: Exception) {
                    matchBitmap = null
                }
            }
        }
    }

    val kamelData: String? =
        remember(match.primaryImagePath) {
            val p = match.primaryImagePath
            if (p != null && !p.startsWith("db://image/")) {
                if (p.startsWith("http://") || p.startsWith("https://") || p.startsWith("file://")) {
                    p
                } else {
                    "file://$p"
                }
            } else {
                null
            }
        }

    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            ),
        shape = RoundedCornerShape(10.dp),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Thumbnail Preview
            Surface(
                modifier = Modifier.size(60.dp).clip(RoundedCornerShape(8.dp)),
                color = MaterialTheme.colorScheme.surfaceVariant,
                tonalElevation = 2.dp,
            ) {
                when {
                    matchBitmap != null -> {
                        Image(
                            bitmap = matchBitmap!!,
                            contentDescription = match.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit,
                        )
                    }
                    kamelData != null -> {
                        KamelImage(
                            resource = asyncPainterResource(data = kamelData),
                            contentDescription = match.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit,
                            onFailure = {
                                Icon(
                                    imageVector = Icons.Default.ImageSearch,
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp).padding(4.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                )
                            },
                        )
                    }
                    else -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.ImageSearch,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            )
                        }
                    }
                }
            }

            // Confidence Badge
            Box(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeColor.copy(alpha = 0.15f))
                        .border(1.dp, badgeColor, RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "$pct% Match",
                    color = badgeColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }

            // Item Details
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = match.title.ifBlank { "Untitled Item" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!match.catalogCode.isNullOrBlank()) {
                        Text(
                            text = match.catalogCode,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (match.issueYear != null && match.issueYear > 0) {
                        Text(
                            text = "(${match.issueYear})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!match.countryName.isNullOrBlank()) {
                        Text(
                            text = "• ${match.countryName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                val detailsText =
                    buildString {
                        append("pDist: ${match.phashDistance} bits, dDist: ${match.dhashDistance} bits")
                        if (match.colorSimilarity != null) {
                            val colPct = (match.colorSimilarity * 100.0).toInt()
                            append(", color: $colPct%")
                        }
                        if (match.orbMatches != null) {
                            append(", ORB: ${match.orbMatches} pts")
                        }
                        if (match.matchedText != null) {
                            append(", text: ${match.matchedText}")
                        }
                    }
                Text(
                    text = detailsText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    fontFamily = FontFamily.Monospace,
                )
            }

            // Action Button
            OutlinedButton(
                onClick = onClick,
                modifier = Modifier.padding(start = 4.dp),
            ) {
                Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("View Item", maxLines = 1)
            }
        }
    }
}

@Composable
private fun WeightSliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${(value * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            steps = 19,
            modifier = Modifier.height(24.dp),
        )
    }
}
