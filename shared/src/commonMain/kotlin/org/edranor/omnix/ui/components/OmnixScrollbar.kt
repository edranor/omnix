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

package org.edranor.omnix.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Platform-aware vertical scrollbar for lazy lists.
 * Renders a desktop scrollbar on JVM/Desktop, and a no-op on touch platforms (Android, iOS).
 */
@Composable
expect fun OmnixVerticalScrollbar(
    listState: LazyListState,
    modifier: Modifier = Modifier,
)

/**
 * Platform-aware vertical scrollbar for lazy grids.
 * Renders a desktop scrollbar on JVM/Desktop, and a no-op on touch platforms (Android, iOS).
 */
@Composable
expect fun OmnixVerticalScrollbar(
    gridState: LazyGridState,
    modifier: Modifier = Modifier,
)

/**
 * Platform-aware vertical scrollbar for standard scrollable containers.
 * Renders a desktop scrollbar on JVM/Desktop, and a no-op on touch platforms (Android, iOS).
 */
@Composable
expect fun OmnixVerticalScrollbar(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
)
