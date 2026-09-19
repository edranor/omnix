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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.VariantType
import org.edranor.omnix.theme.Dimens

/**
 * A composable that displays a row of variant badges for a catalog item.
 *
 * It checks the item for major, minor, and overprint variants, and displays badges accordingly.
 *
 * @param item The [ReferenceItemModel] whose variants are to be displayed.
 * @param modifier The modifier to be applied to the row.
 * @param variantCache Cache containing loaded variants.
 * @param onLoadMajorVariants Callback to load major variants by sourceId and sourceRef.
 * @param onLoadMinorVariants Callback to load minor variants by sourceId and sourceRef.
 * @param onLoadOverprintVariants Callback to load overprint variants by sourceId and sourceRef.
 */
@Suppress("FunctionName", "OutdatedDocumentation")
@Composable
fun VariantBadges(
    item: ReferenceItemModel,
    modifier: Modifier = Modifier,
    fallbackText: String? = null,
    variantCache: Map<String, List<ReferenceItemModel>> = emptyMap(),
    onLoadMajorVariants: ((sourceId: String, sourceRef: String) -> Unit)? = null,
    onLoadMinorVariants: ((sourceId: String, sourceRef: String) -> Unit)? = null,
    onLoadOverprintVariants: ((sourceId: String, sourceRef: String) -> Unit)? = null,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall), modifier = modifier) {
        val isDark = androidx.compose.foundation.isSystemInDarkTheme()

        // Major: Pastel Blue
        val majorBgBase = if (isDark) org.edranor.omnix.theme.BadgeMajorBgBaseDark else org.edranor.omnix.theme.BadgeMajorBgBaseLight
        val majorBg = if (isDark) org.edranor.omnix.theme.BadgeMajorBgDark else org.edranor.omnix.theme.BadgeMajorBgLight
        val majorText = if (isDark) org.edranor.omnix.theme.BadgeMajorTextDark else org.edranor.omnix.theme.BadgeMajorTextLight

        // Minor: Pastel Green
        val minorBgBase = if (isDark) org.edranor.omnix.theme.BadgeMinorBgBaseDark else org.edranor.omnix.theme.BadgeMinorBgBaseLight
        val minorBg = if (isDark) org.edranor.omnix.theme.BadgeMinorBgDark else org.edranor.omnix.theme.BadgeMinorBgLight
        val minorText = if (isDark) org.edranor.omnix.theme.BadgeMinorTextDark else org.edranor.omnix.theme.BadgeMinorTextLight

        // Overprint: Toned down Gold / Sand
        val ovpBgBase = if (isDark) org.edranor.omnix.theme.BadgeOvpBgBaseDark else org.edranor.omnix.theme.BadgeOvpBgBaseLight
        val ovpBg = if (isDark) org.edranor.omnix.theme.BadgeOvpBgDark else org.edranor.omnix.theme.BadgeOvpBgLight
        val ovpText = if (isDark) org.edranor.omnix.theme.BadgeOvpTextDark else org.edranor.omnix.theme.BadgeOvpTextLight

        var hasPills = false
        val majorRoot = item.majorVariantRootDataSourceItemId
        if (majorRoot != null && onLoadMajorVariants != null) {
            hasPills = true
            val isBase = item.dataSourceItemId == majorRoot
            val srcId = item.majorVariantRootDataSourceId?.value ?: item.dataSourceId?.value ?: ""
            VariantBadgeWithTooltip(
                text = if (isBase) "Maj (Base)" else "Maj",
                backgroundColor = if (isBase) majorBgBase else majorBg,
                textColor = majorText,
                variantType = VariantType.MAJOR,
                variants = variantCache[VariantType.MAJOR.cacheKey(srcId, majorRoot)] ?: variantCache[VariantType.MAJOR.legacyCacheKey(majorRoot)],
                currentItemId = item.id,
                rootSourceRef = majorRoot,
                onLoadVariants = {
                    onLoadMajorVariants(srcId, majorRoot)
                },
            )
        }

        val minorRoot = item.minorVariantRootDataSourceItemId
        if (minorRoot != null && onLoadMinorVariants != null) {
            hasPills = true
            val isBase = item.dataSourceItemId == minorRoot
            val srcId = item.minorVariantRootDataSourceId?.value ?: item.dataSourceId?.value ?: ""
            VariantBadgeWithTooltip(
                text = if (isBase) "Min (Base)" else "Min",
                backgroundColor = if (isBase) minorBgBase else minorBg,
                textColor = minorText,
                variantType = VariantType.MINOR,
                variants = variantCache[VariantType.MINOR.cacheKey(srcId, minorRoot)] ?: variantCache[VariantType.MINOR.legacyCacheKey(minorRoot)],
                currentItemId = item.id,
                rootSourceRef = minorRoot,
                onLoadVariants = {
                    onLoadMinorVariants(srcId, minorRoot)
                },
            )
        }

        val ovpRoot = item.overprintRootDataSourceItemId
        if (ovpRoot != null && onLoadOverprintVariants != null) {
            hasPills = true
            val isBase = item.dataSourceItemId == ovpRoot
            val srcId = item.overprintRootDataSourceId?.value ?: item.dataSourceId?.value ?: ""
            VariantBadgeWithTooltip(
                text = if (isBase) "Ovp (Base)" else "Ovp",
                backgroundColor = if (isBase) ovpBgBase else ovpBg,
                textColor = ovpText,
                variantType = VariantType.OVERPRINT,
                variants = variantCache[VariantType.OVERPRINT.cacheKey(srcId, ovpRoot)] ?: variantCache[VariantType.OVERPRINT.legacyCacheKey(ovpRoot)],
                currentItemId = item.id,
                rootSourceRef = ovpRoot,
                onLoadVariants = {
                    onLoadOverprintVariants(srcId, ovpRoot)
                },
            )
        }

        if (!hasPills && fallbackText != null) {
            Text(text = fallbackText, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Suppress("FunctionName")
@Composable
private fun VariantBadgeWithTooltip(
    text: String,
    backgroundColor: Color,
    textColor: Color,
    variantType: VariantType,
    variants: List<ReferenceItemModel>?,
    currentItemId: String,
    rootSourceRef: String?,
    onLoadVariants: () -> Unit,
) {
    val tooltipState = rememberTooltipState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(tooltipState.isVisible) {
        if (tooltipState.isVisible && variants == null) {
            onLoadVariants()
        }
    }

    TooltipBox(
        positionProvider =
            TooltipDefaults.rememberTooltipPositionProvider(
                positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                spacingBetweenTooltipAndAnchor = Dimens.tooltipOffset,
            ),
        tooltip = {
            androidx.compose.material3.Surface(
                modifier = Modifier,
                shape = RoundedCornerShape(Dimens.paddingExtraSmall),
                color = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                shadowElevation = Dimens.cardElevation,
            ) {
                Box(modifier = Modifier.padding(Dimens.paddingSmall)) {
                    if (variants == null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(Dimens.badgeSize),
                                color = androidx.compose.material3.LocalContentColor.current,
                                strokeWidth = Dimens.borderThicknessThick,
                            )
                            Text("Loading ${variantType.displayName} variants...")
                        }
                    } else {
                        val isOnlySelf = variants.size <= 1
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                            Text(
                                text = "${variantType.displayName} Variant Group",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            if (isOnlySelf) {
                                Text(
                                    text = "No other variants loaded",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                )
                            } else {
                                val baseItem = variants.find { it.dataSourceItemId != null && it.dataSourceItemId == rootSourceRef }
                                val children = variants.filter { it.id != baseItem?.id }

                                val renderItem = @androidx.compose.runtime.Composable { variant: ReferenceItemModel, isChild: Boolean ->
                                    val refCode =
                                        variant.catalogCode
                                            ?: variant.dataSourceItemId
                                            ?: ""

                                    val maxTitleLen = 35
                                    val shortTitle =
                                        if (variant.title.length > maxTitleLen) {
                                            variant.title.take(maxTitleLen).trim() + "..."
                                        } else {
                                            variant.title
                                        }

                                    val details =
                                        buildList {
                                            add(variant.displayFaceValue)
                                            variant.color?.let { add(it) }
                                            add(variant.issueYear?.toString() ?: "?")
                                        }.joinToString(" | ")

                                    val indent = if (isChild) "   └─ " else ""
                                    val fontWeight =
                                        if (variant.id == currentItemId) androidx.compose.ui.text.font.FontWeight.Bold else null
                                    val color =
                                        if (variant.id == currentItemId) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            androidx.compose.material3.LocalContentColor.current
                                        }

                                    Text(
                                        text =
                                            indent +
                                                listOf(refCode, shortTitle, "($details)")
                                                    .filter { it.isNotBlank() }
                                                    .joinToString(" "),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = fontWeight,
                                        color = color,
                                        softWrap = false,
                                    )
                                }

                                if (baseItem != null) {
                                    renderItem(baseItem, false)
                                } else {
                                    Text(
                                        text = "[Root item not found in catalog]",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                    )
                                }
                                children.forEach { variant ->
                                    renderItem(variant, true)
                                }
                            }
                        }
                    }
                }
            }
        },
        state = tooltipState,
    ) {
        BadgeLabel(
            text = text,
            backgroundColor = backgroundColor,
            textColor = textColor,
            modifier =
                Modifier.clickable {
                    scope.launch { tooltipState.show() }
                },
        )
    }
}

@Suppress("FunctionName")
@Composable
private fun BadgeLabel(
    text: String,
    backgroundColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    fallbackText: String? = null,
) {
    Box(
        modifier = modifier,
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .background(backgroundColor, RoundedCornerShape(Dimens.paddingExtraSmall))
                    .padding(horizontal = Dimens.badgePaddingHorizontal, vertical = Dimens.badgePaddingVertical),
        ) {
            Text(
                text = text,
                color = textColor,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}
