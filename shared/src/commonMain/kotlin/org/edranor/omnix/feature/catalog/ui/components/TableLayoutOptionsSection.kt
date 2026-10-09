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
 * Expandable options section for customizing Table layout settings.
 *
 * @param state The column settings state containing table metrics and configurations.
 * @param events The column settings events for handling value changes.
 * @param modifier The layout modifier.
 */
@Composable
fun TableLayoutOptionsSection(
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
                "Table Layout Options",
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
                Spacer(modifier = Modifier.height(Dimens.spacingSmall))

                ImageBackgroundDropdown(
                    currentValue = state.tableImageBackground,
                    onValueChange = events.onTableImageBackgroundChange,
                )
                Spacer(modifier = Modifier.height(Dimens.spacingSmall))

                Text("Title Fields (top N): ${state.tableTitleFieldCount}", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = state.tableTitleFieldCount.toFloat(),
                    onValueChange = { events.onTableTitleFieldCountChange(it.toInt()) },
                    valueRange = 0f..5f,
                    steps = 4,
                    modifier = Modifier.height(Dimens.sliderHeight),
                )

                Spacer(modifier = Modifier.height(Dimens.spacingMedium))

                Text("Column Spacing: ${state.tableColumnSpacing.toInt()} dp", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = state.tableColumnSpacing,
                    onValueChange = events.onTableColumnSpacingChange,
                    valueRange = 0f..120f,
                    modifier = Modifier.height(Dimens.sliderHeight),
                )

                Spacer(modifier = Modifier.height(Dimens.spacingSmall))
            }
        }
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            modifier = Modifier.padding(vertical = Dimens.spacingSmall),
        )
    }
}
