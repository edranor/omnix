package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import org.edranor.omnix.core.domain.tools.AiIdentificationData
import org.edranor.omnix.core.utils.decodeImageBitmap
import org.edranor.omnix.feature.catalog.domain.AiSearchQueryHelper
import org.edranor.omnix.ui.components.OmnixDialogSurface
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Modal dialog presenting detailed postage stamp identification results returned by Gemini Vision AI.
 *
 * @param data Philatelic identification details.
 * @param queryImageBase64 Optional Base64 data URI of the stamp image.
 * @param onDismiss Callback invoked when dismissing the dialog.
 * @param onSearchInCatalog Callback to filter the catalog view using identified stamp attributes.
 */
@OptIn(ExperimentalEncodingApi::class)
@Composable
fun AiIdentificationDialog(
    data: AiIdentificationData,
    queryImageBase64: String?,
    onDismiss: () -> Unit,
    onSearchInCatalog: (String) -> Unit,
) {
    val queryBitmap: ImageBitmap? =
        remember(queryImageBase64) {
            queryImageBase64?.let { b64 ->
                try {
                    val rawB64 = if (b64.contains(",")) b64.substringAfter(",") else b64
                    val cleanB64 = rawB64.filterNot { it.isWhitespace() }
                    val bytes = Base64.Mime.decode(cleanB64)
                    decodeImageBitmap(bytes, targetSize = 512)
                } catch (_: Exception) {
                    null
                }
            }
        }

    val defaultQuery = remember(data) { AiSearchQueryHelper.computeDefaultCatalogSearchQuery(data) }

    Dialog(onDismissRequest = onDismiss) {
        OmnixDialogSurface(
            modifier =
                Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.85f),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = "Gemini AI Stamp Identification",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider()

                // Content scroll area
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Top Overview Card: Image + Key Attributes
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (queryBitmap != null) {
                                Box(
                                    modifier =
                                        Modifier
                                            .size(130.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Image(
                                        bitmap = queryBitmap,
                                        contentDescription = "Analyzed Stamp",
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val countryYear =
                                    buildString {
                                        if (!data.country.isNullOrBlank()) append(data.country)
                                        if (!data.year.isNullOrBlank()) append(" (${data.year})")
                                    }
                                if (countryYear.isNotBlank()) {
                                    Text(
                                        text = countryYear,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }

                                val series = data.series
                                if (!series.isNullOrBlank()) {
                                    Text(
                                        text = series,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    if (!data.denomination.isNullOrBlank()) {
                                        SuggestionChip(
                                            onClick = {},
                                            label = { Text("Value: ${data.denomination}", fontWeight = FontWeight.SemiBold) },
                                        )
                                    }
                                    val catalogCodes =
                                        remember(data.catalogNumber) {
                                            AiSearchQueryHelper.splitCatalogNumbers(data.catalogNumber)
                                        }
                                    for (code in catalogCodes) {
                                        SuggestionChip(
                                            onClick = {
                                                onSearchInCatalog(code)
                                                onDismiss()
                                            },
                                            label = { Text("Cat #: $code", fontWeight = FontWeight.SemiBold) },
                                            icon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.Search,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            },
                                        )
                                    }
                                    val cleanSeries = remember(data.series) { AiSearchQueryHelper.cleanSeries(data.series) }
                                    if (cleanSeries.isNotBlank()) {
                                        SuggestionChip(
                                            onClick = {
                                                val q = if (!data.country.isNullOrBlank()) "${data.country} $cleanSeries" else cleanSeries
                                                onSearchInCatalog(q)
                                                onDismiss()
                                            },
                                            label = { Text("Series: $cleanSeries", fontWeight = FontWeight.SemiBold) },
                                            icon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.Search,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            },
                                        )
                                    }
                                    if (!data.year.isNullOrBlank() && !data.country.isNullOrBlank()) {
                                        SuggestionChip(
                                            onClick = {
                                                onSearchInCatalog("${data.country} ${data.year}")
                                                onDismiss()
                                            },
                                            label = { Text("${data.country} (${data.year})", fontWeight = FontWeight.Medium) },
                                            icon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.Search,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            },
                                        )
                                    }
                                    val color = data.color
                                    if (!color.isNullOrBlank()) {
                                        SuggestionChip(
                                            onClick = {},
                                            label = { Text(color) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Description Section
                    val description = data.description
                    if (!description.isNullOrBlank()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Visual Description",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    // Philatelic Notes Section
                    val notes = data.notes
                    if (!notes.isNullOrBlank()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Philatelic Notes & Varieties",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = notes,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Actions Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Close")
                    }

                    Button(
                        onClick = {
                            if (defaultQuery.isNotBlank()) {
                                onSearchInCatalog(defaultQuery)
                            }
                            onDismiss()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text =
                                if (defaultQuery.isNotBlank()) {
                                    "Search ($defaultQuery)"
                                } else {
                                    "Search in Catalog"
                                },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
