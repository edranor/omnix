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

import kotlin.test.Test
import kotlin.test.assertEquals

class DimensTest {
    @Test
    fun `scaledSidePanelWidth preserves base width at or below 1x font scale`() {
        assertEquals(Dimens.sidePanelWidth, Dimens.scaledSidePanelWidth(14f))
        assertEquals(Dimens.sidePanelWidth, Dimens.scaledSidePanelWidth(11.2f))
    }

    @Test
    fun `scaledSidePanelWidth expands proportionally above 1x font scale`() {
        val widthAt12x = Dimens.scaledSidePanelWidth(14f * 1.2f)
        val widthAt15x = Dimens.scaledSidePanelWidth(14f * 1.5f)

        assertEquals(Dimens.sidePanelWidth.value * 1.2f, widthAt12x.value, 0.01f)
        assertEquals(Dimens.sidePanelWidth.value * 1.5f, widthAt15x.value, 0.01f)
    }

    @Test
    fun `scaledSidePanelWidth falls back to base width on non-positive or non-finite input`() {
        assertEquals(Dimens.sidePanelWidth, Dimens.scaledSidePanelWidth(0f))
        assertEquals(Dimens.sidePanelWidth, Dimens.scaledSidePanelWidth(-10f))
        assertEquals(Dimens.sidePanelWidth, Dimens.scaledSidePanelWidth(Float.NaN))
    }
}
