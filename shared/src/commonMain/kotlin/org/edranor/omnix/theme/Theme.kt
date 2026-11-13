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

package org.edranor.omnix.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val PrimaryBlue = Color(0xFF1976D2)
val PrimaryDarkBlue = Color(0xFF004BA0)
val SecondaryTeal = Color(0xFF009688)

// Semantic UI Colors
val SuccessGreen = Color(0xFF2E7D32)

// Badge Colors - Light Theme
val BadgeMajorBgBaseLight = Color(0xFFCDE5FF)
val BadgeMajorBgLight = Color(0xFFE8F2FF)
val BadgeMajorTextLight = Color(0xFF003355)
val BadgeMinorBgBaseLight = Color(0xFFD1F0E0)
val BadgeMinorBgLight = Color(0xFFEAF8F0)
val BadgeMinorTextLight = Color(0xFF1B402D)
val BadgeOvpBgBaseLight = Color(0xFFF5E6C4)
val BadgeOvpBgLight = Color(0xFFFDF7EB)
val BadgeOvpTextLight = Color(0xFF5A4A29)

// Badge Colors - Dark Theme
val BadgeMajorBgBaseDark = Color(0xFF004A77)
val BadgeMajorBgDark = Color(0xFF003355)
val BadgeMajorTextDark = Color(0xFFCDE5FF)
val BadgeMinorBgBaseDark = Color(0xFF2E6B4C)
val BadgeMinorBgDark = Color(0xFF1B402D)
val BadgeMinorTextDark = Color(0xFFD1F0E0)
val BadgeOvpBgBaseDark = Color(0xFF6B5630)
val BadgeOvpBgDark = Color(0xFF3D3220)
val BadgeOvpTextDark = Color(0xFFE3D1A5)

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
        surfaceTint = Color.White,
        surfaceContainer = Color.White,
        surfaceContainerLow = Color(0xFFF4F6F9),
        surfaceContainerHigh = Color(0xFFF2F2F2),
        surfaceContainerHighest = Color(0xFFE8E8E8),
        outline = Color(0xFF79747E),
        outlineVariant = Color(0xFFCAC4D0),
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
        surface = Color(0xFF1E1F22),
        surfaceTint = Color(0xFF1E1F22),
        surfaceContainer = Color(0xFF2B2D30),
        surfaceContainerLow = Color(0xFF25272B),
        surfaceContainerHigh = Color(0xFF323438),
        surfaceContainerHighest = Color(0xFF3C3E42),
        outline = Color(0xFF8E9192),
        outlineVariant = Color(0xFF4E5157),
    )
