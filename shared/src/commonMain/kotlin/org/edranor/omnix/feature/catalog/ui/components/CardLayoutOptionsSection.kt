package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.ui.ColumnSettingsEvents
import org.edranor.omnix.feature.catalog.ui.ColumnSettingsState
import org.edranor.omnix.theme.Dimens

/**
 * Expandable options section for customizing Card layout settings.
 *
 * @param state The column settings state containing card metrics and configurations.
 * @param events The column settings events for handling value changes.
 * @param modifier The layout modifier.
 */
@Composable
fun CardLayoutOptionsSection(
    state: ColumnSettingsState,
    events: ColumnSettingsEvents,
    modifier: Modifier = Modifier,
) {
    var slidersExpanded by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            modifier = Modifier.padding(vertical = Dimens.spacingSmall),
        )
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable { slidersExpanded = !slidersExpanded }
                    .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "Card Layout Options",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Icon(
                imageVector = if (slidersExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (slidersExpanded) "Collapse" else "Expand",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        AnimatedVisibility(visible = slidersExpanded) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Title Fields (top N): ${state.cardTitleFieldCount}", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = state.cardTitleFieldCount.toFloat(),
                    onValueChange = { events.onCardTitleFieldCountChange(it.toInt()) },
                    valueRange = 0f..5f,
                    steps = 4,
                    modifier = Modifier.height(Dimens.sliderHeight),
                )

                Spacer(modifier = Modifier.height(Dimens.spacingMedium))

                Text("Title Font Size: ${state.cardTitleFontSize.toInt()} sp", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = state.cardTitleFontSize,
                    onValueChange = events.onCardTitleFontSizeChange,
                    valueRange = 10f..40f,
                    modifier = Modifier.height(Dimens.sliderHeight),
                )

                Spacer(modifier = Modifier.height(Dimens.spacingMedium))

                Text("Title Spacing: ${state.cardTitleSpacing.toInt()} dp", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = state.cardTitleSpacing,
                    onValueChange = events.onCardTitleSpacingChange,
                    valueRange = 0f..40f,
                    modifier = Modifier.height(Dimens.sliderHeight),
                )

                Spacer(modifier = Modifier.height(Dimens.spacingMedium))

                Text("Max Wrap Height: ${state.cardMaxHeight.toInt()} dp", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = state.cardMaxHeight,
                    onValueChange = events.onCardMaxHeightChange,
                    valueRange = 60f..400f,
                    modifier = Modifier.height(Dimens.sliderHeight),
                )

                Spacer(modifier = Modifier.height(Dimens.spacingMedium))

                Text("Column Spacing: ${state.cardColumnSpacing.toInt()} dp", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = state.cardColumnSpacing,
                    onValueChange = events.onCardColumnSpacingChange,
                    valueRange = 8f..120f,
                    modifier = Modifier.height(Dimens.sliderHeight),
                )

                Spacer(modifier = Modifier.height(Dimens.spacingMedium))

                Text("Column Width: ${state.cardColumnWidth.toInt()} dp", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = state.cardColumnWidth,
                    onValueChange = events.onCardColumnWidthChange,
                    valueRange = 120f..500f,
                    modifier = Modifier.height(Dimens.sliderHeight),
                )

                Spacer(modifier = Modifier.height(Dimens.spacingMedium))

                Text("Label Width: ${state.cardLabelWidth.toInt()} dp", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = state.cardLabelWidth,
                    onValueChange = events.onCardLabelWidthChange,
                    valueRange = 40f..200f,
                    modifier = Modifier.height(Dimens.sliderHeight),
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().clickable { events.onToggleCardShowImages() },
                ) {
                    Text("Show Images", style = MaterialTheme.typography.bodySmall)
                    Checkbox(
                        checked = state.cardShowImages,
                        onCheckedChange = { events.onToggleCardShowImages() },
                    )
                }

                if (state.cardShowImages) {
                    Spacer(modifier = Modifier.height(Dimens.spacingSmall))

                    ImageBackgroundDropdown(
                        currentValue = state.cardImageBackground,
                        onValueChange = events.onCardImageBackgroundChange,
                    )
                    Spacer(modifier = Modifier.height(Dimens.spacingSmall))

                    Text("Image Spacing: ${state.cardImageSpacing.toInt()} dp", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = state.cardImageSpacing,
                        onValueChange = events.onCardImageSpacingChange,
                        valueRange = 0f..120f,
                        modifier = Modifier.height(Dimens.sliderHeight),
                    )

                    Spacer(modifier = Modifier.height(Dimens.spacingSmall))

                    Text("Image Size: ${state.cardImageSize.toInt()} dp", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = state.cardImageSize,
                        onValueChange = events.onCardImageSizeChange,
                        valueRange = 40f..300f,
                        modifier = Modifier.height(Dimens.sliderHeight),
                    )
                }
            }
        }
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            modifier = Modifier.padding(vertical = Dimens.spacingSmall),
        )
    }
}
