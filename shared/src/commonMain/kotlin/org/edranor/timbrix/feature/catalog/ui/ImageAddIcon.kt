package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun ImageAddIcon(
    contentDescription: String? = null,
    tint: Color = LocalContentColor.current,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    backgroundColor: Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
) {
    Box(modifier = modifier.size(iconSize)) {
        Icon(
            imageVector = Icons.Outlined.Image,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize).align(Alignment.Center),
        )
        Box(
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .background(backgroundColor)
                    .padding(1.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(iconSize * 0.5f),
            )
        }
    }
}
