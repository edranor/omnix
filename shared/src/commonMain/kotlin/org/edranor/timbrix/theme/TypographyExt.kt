package org.edranor.timbrix.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle

fun Typography.scaled(scale: Float): Typography {
    if (scale == 1.0f) return this

    fun TextStyle.scale(): TextStyle =
        this.copy(
            fontSize = this.fontSize * scale,
            lineHeight = this.lineHeight * scale,
        )

    return Typography(
        displayLarge = displayLarge.scale(),
        displayMedium = displayMedium.scale(),
        displaySmall = displaySmall.scale(),
        headlineLarge = headlineLarge.scale(),
        headlineMedium = headlineMedium.scale(),
        headlineSmall = headlineSmall.scale(),
        titleLarge = titleLarge.scale(),
        titleMedium = titleMedium.scale(),
        titleSmall = titleSmall.scale(),
        bodyLarge = bodyLarge.scale(),
        bodyMedium = bodyMedium.scale(),
        bodySmall = bodySmall.scale(),
        labelLarge = labelLarge.scale(),
        labelMedium = labelMedium.scale(),
        labelSmall = labelSmall.scale(),
    )
}
