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

package org.edranor.omnix.companion.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Destinations representing the primary bottom navigation tabs in Omnix Companion.
 *
 * @property title Human-readable label displayed on the navigation bar item.
 * @property icon Vector icon displayed on the navigation bar item.
 */
enum class CompanionDestination(
    val title: String,
    val icon: ImageVector,
) {
    /** Single-column bourse touch catalog search and browsing. */
    CATALOG("Catalog", Icons.Outlined.Search),

    /** Rapid wanted vs owned checklist for bourse negotiations. */
    WANT_LIST("Want List", Icons.Outlined.Checklist),

    /** Camera specimen photo capture and native visual similarity matching. */
    IDENTIFY("Identify", Icons.Outlined.PhotoCamera),

    /** Wi-Fi collection snapshot sync with Omnix Desktop. */
    SYNC("Sync", Icons.Outlined.Sync),
}
