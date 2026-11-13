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

package org.edranor.omnix.feature.inventory.ui.ezentry

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.utils.decodeImageBitmap
import org.edranor.omnix.feature.catalog.ui.formatPrice
import org.edranor.omnix.feature.inventory.presentation.ezentry.EZEntryUiState

/** Display layout options for the live EZEntry Storefront listing preview. */
enum class StorefrontPreviewLayout {
    GALLERY_CARD,
    LIST_ROW,
}

/**
 * Live WYSIWYG Storefront listing preview for Omnix EZEntry.
 *
 * Copyright Hygiene Guarantee: Only renders self-captured specimen photographs ([state.specimenPhotos]).
 * Never renders third-party or external reference thumbnails in Storefront card slots.
 */
@Composable
fun StorefrontCardPreview(
    state: EZEntryUiState,
    modifier: Modifier = Modifier,
) {
    var layout by remember { mutableStateOf(StorefrontPreviewLayout.GALLERY_CARD) }

    val primaryPhoto = state.specimenPhotos.firstOrNull()
    val decodedBitmap =
        remember(primaryPhoto) {
            primaryPhoto?.let { decodeImageBitmap(it.bytes, targetSize = 600) }
        }

    val eyebrow =
        listOfNotNull(
            state.effectiveCountry.takeIf { it.isNotBlank() },
            state.effectiveYear?.toString() ?: state.sanitizedDraft.yearDisplay?.takeIf { it.isNotBlank() },
        ).joinToString(" · ").ifBlank { "Country · Year" }

    val headline =
        state.effectiveFaceValue.ifBlank {
            state.effectiveTitle.ifBlank { "Denomination / Item" }
        }

    val subtitleParts =
        buildList {
            if (state.effectiveTitle.isNotBlank() && !state.effectiveTitle.equals(headline, ignoreCase = true)) {
                add(state.effectiveTitle)
            }
            if (state.effectiveAdditionalText.isNotBlank()) {
                add(state.effectiveAdditionalText)
            }
            state.sanitizedDraft.catalogNumber?.takeIf { it.isNotBlank() }?.let { add(it) }
        }
    val subtitle = subtitleParts.joinToString(" · ")
    val gradeText = state.conditionCode.trim().takeIf { it.isNotEmpty() }
    val priceDisplay =
        state.askingPrice?.let { price ->
            formatPrice(price, state.currency)
        } ?: "Collection Only"

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Storefront Direct Preview",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(4.dp),
                    ) {
                        Text(
                            text = "DIRECT",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(
                        selected = layout == StorefrontPreviewLayout.GALLERY_CARD,
                        onClick = { layout = StorefrontPreviewLayout.GALLERY_CARD },
                        label = { Text("Card", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = {
                            Icon(Icons.Outlined.GridView, contentDescription = null, modifier = Modifier.size(14.dp))
                        },
                        modifier = Modifier.height(28.dp),
                    )
                    FilterChip(
                        selected = layout == StorefrontPreviewLayout.LIST_ROW,
                        onClick = { layout = StorefrontPreviewLayout.LIST_ROW },
                        label = { Text("List", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = {
                            Icon(Icons.Outlined.ViewAgenda, contentDescription = null, modifier = Modifier.size(14.dp))
                        },
                        modifier = Modifier.height(28.dp),
                    )
                }
            }

            if (state.isTitleRedundantWarning) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        Text(
                            text = "Title duplicates Country / Year / Face Value — leave blank unless thematic.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }

            if (layout == StorefrontPreviewLayout.GALLERY_CARD) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.45f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                    .then(
                                        if (decodedBitmap == null) {
                                            Modifier.border(
                                                1.dp,
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                                RoundedCornerShape(6.dp),
                                            )
                                        } else {
                                            Modifier
                                        },
                                    ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (decodedBitmap != null) {
                                Image(
                                    bitmap = decodedBitmap,
                                    contentDescription = "Specimen Photo Preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(4.dp),
                                )
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PhotoCamera,
                                        contentDescription = null,
                                        modifier = Modifier.size(28.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    )
                                    Text(
                                        text = "Drop, paste, or capture specimen photo",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            if (state.specimenPhotos.size > 1) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
                                ) {
                                    Text(
                                        text = "${state.specimenPhotos.size} photos",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }

                        StorefrontCardTypographyBlock(
                            eyebrow = eyebrow,
                            headline = headline,
                            subtitle = subtitle,
                            gradeText = gradeText,
                            priceDisplay = priceDisplay,
                            hasAskingPrice = state.askingPrice != null,
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (decodedBitmap != null) {
                                Image(
                                    bitmap = decodedBitmap,
                                    contentDescription = "Specimen Photo Thumbnail",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoCamera,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            StorefrontCardTypographyBlock(
                                eyebrow = eyebrow,
                                headline = headline,
                                subtitle = subtitle,
                                gradeText = gradeText,
                                priceDisplay = priceDisplay,
                                hasAskingPrice = state.askingPrice != null,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StorefrontCardTypographyBlock(
    eyebrow: String,
    headline: String,
    subtitle: String,
    gradeText: String?,
    priceDisplay: String,
    hasAskingPrice: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = eyebrow,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = headline,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (gradeText != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(4.dp),
                ) {
                    Text(
                        text = gradeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
        }
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = priceDisplay,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color =
                    if (hasAskingPrice) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
            if (hasAskingPrice) {
                Text(
                    text = "For Sale",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
