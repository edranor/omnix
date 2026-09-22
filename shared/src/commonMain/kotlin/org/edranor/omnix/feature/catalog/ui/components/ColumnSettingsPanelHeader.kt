package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton

/**
 * Top header action bar for the column settings panel.
 *
 * @param panelOnLeft True if the panel is docked on the left.
 * @param onClose Callback to close/collapse the panel.
 * @param onOpenSchemaEditor Callback to open the custom fields editor.
 * @param onResetToBlueprint Callback to reset layout to the blueprint.
 * @param onToggleSide Callback to dock the panel to the opposite side.
 * @param modifier The layout modifier.
 */
@Composable
fun ColumnSettingsPanelHeader(
    panelOnLeft: Boolean,
    onClose: () -> Unit,
    onOpenSchemaEditor: () -> Unit,
    onResetToBlueprint: () -> Unit,
    onToggleSide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (panelOnLeft) {
            TooltipIconButton(text = "Collapse Panel", onClick = onClose) {
                Icon(imageVector = Icons.Outlined.ChevronLeft, contentDescription = "Collapse Panel")
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        TooltipIconButton(text = "Open Custom Fields Editor", onClick = onOpenSchemaEditor) {
            Icon(imageVector = Icons.Outlined.Code, contentDescription = "Open Custom Fields Editor")
        }
        TooltipIconButton(text = "Reset to Blueprint", onClick = onResetToBlueprint) {
            Icon(imageVector = Icons.Outlined.Refresh, contentDescription = "Reset to Blueprint")
        }
        TooltipIconButton(text = "Switch Sides", onClick = onToggleSide) {
            Icon(imageVector = Icons.Outlined.SwapHoriz, contentDescription = "Switch Sides")
        }
        if (!panelOnLeft) {
            TooltipIconButton(text = "Collapse Panel", onClick = onClose) {
                Icon(imageVector = Icons.Outlined.ChevronRight, contentDescription = "Collapse Panel")
            }
        }
    }
}
