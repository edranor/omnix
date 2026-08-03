package org.edranor.timbrix.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val PrimaryBlue = Color(0xFF1976D2)
val PrimaryDarkBlue = Color(0xFF004BA0)
val SecondaryTeal = Color(0xFF009688)

/**
 * The light color scheme for the application.
 */
val LightColors =
    lightColorScheme(
        primary = PrimaryBlue,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD3E3FD),
        onPrimaryContainer = Color(0xFF041E49),
        secondary = SecondaryTeal,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFCCE8E4),
        onSecondaryContainer = Color(0xFF003730),
        background = Color.White,
        surface = Color.White,
        surfaceVariant = Color(0xFFFAFAFA),
    )

/**
 * The dark color scheme for the application.
 */
val DarkColors =
    darkColorScheme(
        primary = Color(0xFFA8C7FA),
        onPrimary = Color(0xFF062E6F),
        primaryContainer = PrimaryDarkBlue,
        onPrimaryContainer = Color(0xFFD3E3FD),
        secondary = Color(0xFF80CBC4),
        onSecondary = Color(0xFF003730),
        secondaryContainer = SecondaryTeal,
        onSecondaryContainer = Color(0xFFCCE8E4),
    )
