package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.table.LayoutMode

/**
 * Top header action bar for the column settings panel.
 *
 * @param panelOnLeft True if the panel is docked on the left.
 * @param onClose Callback to close/collapse the panel.
 * @param onOpenSchemaEditor Callback to open the custom fields editor.
 * @param onResetToBlueprint Callback to reset layout to the blueprint.
 * @param onToggleSide Callback to dock the panel to the opposite side.
 * @param modifier The layout modifier.
 * @param layoutMode The current layout mode.
 */
@Composable
fun ColumnSettingsPanelHeader(
    panelOnLeft: Boolean,
    onClose: () -> Unit,
    onOpenSchemaEditor: () -> Unit,
    onResetToBlueprint: () -> Unit,
    onToggleSide: () -> Unit,
    modifier: Modifier = Modifier,
    layoutMode: LayoutMode = LayoutMode.TABLE,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(bottom = Dimens.spacingSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Tune,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(end = 8.dp).size(20.dp),
        )
        Text(
            text = "Layout Settings",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.weight(1f))
        TooltipIconButton(
            text = "Open Custom Fields Editor",
            onClick = onOpenSchemaEditor,
            modifier = Modifier.size(30.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Code,
                contentDescription = "Open Custom Fields Editor",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        TooltipIconButton(
            text = "Reset to Blueprint",
            onClick = onResetToBlueprint,
            modifier = Modifier.size(30.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = "Reset to Blueprint",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        TooltipIconButton(
            text = "Switch Sides",
            onClick = onToggleSide,
            modifier = Modifier.size(30.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.SwapHoriz,
                contentDescription = "Switch Sides",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        VerticalDivider(
            modifier = Modifier.height(16.dp).padding(horizontal = 4.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )
        TooltipIconButton(
            text = "Close Panel",
            onClick = onClose,
            modifier = Modifier.size(30.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Close Panel",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
