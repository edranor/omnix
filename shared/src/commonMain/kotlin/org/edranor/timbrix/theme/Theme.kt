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
