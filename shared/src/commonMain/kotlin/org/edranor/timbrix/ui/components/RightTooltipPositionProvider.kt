package org.edranor.timbrix.ui.components

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.PopupPositionProvider
import kotlin.math.max

class RightTooltipPositionProvider(
    private val spacing: Int = 0,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        var x = anchorBounds.right + spacing
        if (x + popupContentSize.width > windowSize.width) {
            x = max(0, anchorBounds.left - popupContentSize.width - spacing)
        }
        var y = anchorBounds.top + (anchorBounds.height - popupContentSize.height) / 2
        y = y.coerceIn(0, max(0, windowSize.height - popupContentSize.height))
        return IntOffset(x, y)
    }
}
