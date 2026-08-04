package org.edranor.timbrix.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.Flow
import org.edranor.timbrix.shared.domain.CatalogItemModel
import org.edranor.timbrix.theme.Dimens

@Suppress("FunctionName")
@Composable
fun VariantBadges(
    item: CatalogItemModel,
    modifier: Modifier = Modifier,
    onFetchMajorVariants: ((String) -> Flow<List<CatalogItemModel>>)? = null,
    onFetchMinorVariants: ((String) -> Flow<List<CatalogItemModel>>)? = null,
    onFetchOverprintVariants: ((String) -> Flow<List<CatalogItemModel>>)? = null,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall), modifier = modifier) {
        if (item.majorVariantRootColnectId != null && onFetchMajorVariants != null) {
            VariantBadgeWithTooltip(
                text = "Maj",
                backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                variantType = "Major",
                fetchVariants = { onFetchMajorVariants(item.majorVariantRootColnectId) },
            )
        }

        // If it's a root of a minor variant group, or a minor variant itself
        if (item.minorVariantRootColnectId != null && onFetchMinorVariants != null) {
            if (item.colnectId == item.minorVariantRootColnectId) {
                VariantBadgeWithTooltip(
                    text = "Base",
                    backgroundColor = MaterialTheme.colorScheme.tertiaryContainer,
                    textColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    variantType = "Minor (Base)",
                    fetchVariants = { onFetchMinorVariants(item.minorVariantRootColnectId) },
                )
            } else {
                VariantBadgeWithTooltip(
                    text = "Min",
                    backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                    textColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    variantType = "Minor",
                    fetchVariants = { onFetchMinorVariants(item.minorVariantRootColnectId) },
                )
            }
        }

        if (item.overprintRootColnectId != null && onFetchOverprintVariants != null) {
            VariantBadgeWithTooltip(
                text = "Ovp",
                backgroundColor = MaterialTheme.colorScheme.errorContainer,
                textColor = MaterialTheme.colorScheme.onErrorContainer,
                variantType = "Overprint",
                fetchVariants = { onFetchOverprintVariants(item.overprintRootColnectId) },
            )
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
    fetchVariants: () -> Flow<List<CatalogItemModel>>,
) {
    val tooltipState = rememberTooltipState()
    val variants by produceState<List<CatalogItemModel>?>(initialValue = null, tooltipState.isVisible) {
        if (tooltipState.isVisible) {
            fetchVariants().collect { value = it }
        } else {
            value = null
        }
    }

    TooltipBox(
        positionProvider =
            TooltipDefaults.rememberTooltipPositionProvider(
                positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
            ),
        tooltip = {
            PlainTooltip {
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
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                        Text(
                            text = "$variantType Variants",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        variants!!.forEach { variant ->
                            Text(
                                text = "- ${variant.title} (${variant.issueDate ?: variant.issueYear ?: "?"})",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        },
        state = tooltipState,
    ) {
        BadgeLabel(text, backgroundColor, textColor)
    }
}

@Suppress("FunctionName")
@Composable
private fun BadgeLabel(
    text: String,
    backgroundColor: Color,
    textColor: Color,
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
