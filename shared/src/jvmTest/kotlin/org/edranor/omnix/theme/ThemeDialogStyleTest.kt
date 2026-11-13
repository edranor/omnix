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

import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.edranor.omnix.ui.components.OmnixDialogDefaults
import kotlin.test.Test
import kotlin.test.assertEquals

class ThemeDialogStyleTest {
    @Test
    fun lightAndDarkSchemesDisableTonalSurfaceTint() {
        assertEquals(Color.White, LightColors.surfaceTint)
        assertEquals(DarkColors.surface, DarkColors.surfaceTint)
        assertEquals(LightColors.surface, LightColors.surfaceColorAtElevation(6.dp))
        assertEquals(DarkColors.surface, DarkColors.surfaceColorAtElevation(6.dp))
    }

    @Test
    fun omnixDialogDefaultsStayNeutralWithStandardShadow() {
        assertEquals(0.dp, OmnixDialogDefaults.TonalElevation)
        assertEquals(8.dp, OmnixDialogDefaults.ShadowElevation)
    }
}
