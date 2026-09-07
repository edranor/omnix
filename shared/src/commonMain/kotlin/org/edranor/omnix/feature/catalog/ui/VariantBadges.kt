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
import org.edranor.omnix.theme.Dimens

/**
 * A composable that displays a row of variant badges for a catalog item.
 *
 * It checks the item for major, minor, and overprint variants, and displays badges accordingly.
 *
 * @param item The [ReferenceItemModel] whose variants are to be displayed.
 * @param modifier The modifier to be applied to the row.
 * @param variantCache Cache containing loaded variants.
 * @param onLoadMajorVariants Callback to load major variants.
 * @param onLoadMinorVariants Callback to load minor variants.
 * @param onLoadOverprintVariants Callback to load overprint variants.
 */
@Suppress("FunctionName")
@Composable
fun VariantBadges(
    item: ReferenceItemModel,
    modifier: Modifier = Modifier,
    fallbackText: String? = null,
    variantCache: Map<String, List<ReferenceItemModel>> = emptyMap(),
    onLoadMajorVariants: ((String, String) -> Unit)? = null,
    onLoadMinorVariants: ((String, String) -> Unit)? = null,
    onLoadOverprintVariants: ((String, String) -> Unit)? = null,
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
        if (item.majorVariantRootSourceRef != null && onLoadMajorVariants != null) {
            hasPills = true
            val isBase = item.sourceRef == item.majorVariantRootSourceRef
            VariantBadgeWithTooltip(
                text = if (isBase) "Maj (Base)" else "Maj",
                backgroundColor = if (isBase) majorBgBase else majorBg,
                textColor = majorText,
                variantType = "Major",
                variants = variantCache["major_${item.majorVariantRootSourceRef}"],
                currentItemId = item.id,
                rootSourceRef = item.majorVariantRootSourceRef,
                onLoadVariants = {
                    onLoadMajorVariants(
                        item.majorVariantRootSourceId?.value ?: item.sourceId?.value ?: "",
                        item.majorVariantRootSourceRef,
                    )
                },
            )
        }

        if (item.minorVariantRootSourceRef != null && onLoadMinorVariants != null) {
            hasPills = true
            val isBase = item.sourceRef == item.minorVariantRootSourceRef
            VariantBadgeWithTooltip(
                text = if (isBase) "Min (Base)" else "Min",
                backgroundColor = if (isBase) minorBgBase else minorBg,
                textColor = minorText,
                variantType = "Minor",
                variants = variantCache["minor_${item.minorVariantRootSourceRef}"],
                currentItemId = item.id,
                rootSourceRef = item.minorVariantRootSourceRef,
                onLoadVariants = {
                    onLoadMinorVariants(
                        item.minorVariantRootSourceId?.value ?: item.sourceId?.value ?: "",
                        item.minorVariantRootSourceRef,
                    )
                },
            )
        }

        if (item.overprintRootSourceRef != null && onLoadOverprintVariants != null) {
            hasPills = true
            val isBase = item.sourceRef == item.overprintRootSourceRef
            VariantBadgeWithTooltip(
                text = if (isBase) "Ovp (Base)" else "Ovp",
                backgroundColor = if (isBase) ovpBgBase else ovpBg,
                textColor = ovpText,
                variantType = "Overprint",
                variants = variantCache["overprint_${item.overprintRootSourceRef}"],
                currentItemId = item.id,
                rootSourceRef = item.overprintRootSourceRef,
                onLoadVariants = {
                    onLoadOverprintVariants(
                        item.overprintRootSourceId?.value ?: item.sourceId?.value ?: "",
                        item.overprintRootSourceRef,
                    )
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
    variantType: String,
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
                            Text("Loading $variantType variants...")
                        }
                    } else {
                        val isOnlySelf = variants.size <= 1
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                            Text(
                                text = "$variantType Variant Group",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            if (isOnlySelf) {
                                Text(
                                    text = "No other variants loaded",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                )
                            } else {
                                val baseItem = variants.find { it.sourceRef != null && it.sourceRef == rootSourceRef }
                                val children = variants.filter { it.id != baseItem?.id }

                                val renderItem = @androidx.compose.runtime.Composable { variant: ReferenceItemModel, isChild: Boolean ->
                                    val refCode =
                                        variant.catalogCode?.let { "[${variant.defaultCatalogName ?: "?"}: $it]" }
                                            ?: variant.sourceRef?.let { "[${variant.sourceCode ?: "?"}: $it]" }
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
