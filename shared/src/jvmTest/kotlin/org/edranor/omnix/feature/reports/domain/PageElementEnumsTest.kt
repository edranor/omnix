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

package org.edranor.omnix.feature.reports.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PageElementEnumsTest {
    @Test
    fun testPageElementType_fromString_standardTypes() {
        assertEquals(PageElementType.ITEM, PageElementType.fromString("ITEM"))
        assertEquals(PageElementType.TEXT, PageElementType.fromString("TEXT"))
        assertEquals(PageElementType.PARAGRAPH, PageElementType.fromString("PARAGRAPH"))
        assertEquals(PageElementType.SPACER, PageElementType.fromString("SPACER"))
        assertEquals(PageElementType.VSPACER, PageElementType.fromString("VSPACER"))
        assertEquals(PageElementType.LINE_BREAK, PageElementType.fromString("LINE_BREAK"))
        assertEquals(PageElementType.IMAGE, PageElementType.fromString("IMAGE"))
    }

    @Test
    fun testPageElementType_fromString_casingAndTrimming() {
        assertEquals(PageElementType.ITEM, PageElementType.fromString("item"))
        assertEquals(PageElementType.TEXT, PageElementType.fromString("  Text  "))
        assertEquals(PageElementType.PARAGRAPH, PageElementType.fromString(" paragraph \n"))
        assertEquals(PageElementType.SPACER, PageElementType.fromString("spacer\n"))
        assertEquals(PageElementType.VSPACER, PageElementType.fromString("\tvspacer"))
        assertEquals(PageElementType.LINE_BREAK, PageElementType.fromString("line_break"))
        assertEquals(PageElementType.IMAGE, PageElementType.fromString("  image \t"))
    }

    @Test
    fun testPageElementType_fromString_aliases() {
        assertEquals(PageElementType.PARAGRAPH, PageElementType.fromString("TEXT_AREA"))
        assertEquals(PageElementType.PARAGRAPH, PageElementType.fromString("TEXT_BLOCK"))
        assertEquals(PageElementType.VSPACER, PageElementType.fromString("VERTICAL_SPACER"))
        assertEquals(PageElementType.VSPACER, PageElementType.fromString("vertical_spacer"))
        assertEquals(PageElementType.VSPACER, PageElementType.fromString("V_SPACER"))
        assertEquals(PageElementType.VSPACER, PageElementType.fromString("v_spacer"))
        assertEquals(PageElementType.LINE_BREAK, PageElementType.fromString("LINEBREAK"))
        assertEquals(PageElementType.LINE_BREAK, PageElementType.fromString("linebreak"))
        assertEquals(PageElementType.IMAGE, PageElementType.fromString("IMG"))
        assertEquals(PageElementType.IMAGE, PageElementType.fromString("PICTURE"))
        assertEquals(PageElementType.IMAGE, PageElementType.fromString("img"))
    }

    @Test
    fun testPageElementType_fromString_fallbacks() {
        assertEquals(PageElementType.ITEM, PageElementType.fromString(null))
        assertEquals(PageElementType.ITEM, PageElementType.fromString(""))
        assertEquals(PageElementType.ITEM, PageElementType.fromString("   "))
        assertEquals(PageElementType.ITEM, PageElementType.fromString("UNKNOWN_TYPE"))
        assertEquals(PageElementType.ITEM, PageElementType.fromString("custom_component"))
    }

    @Test
    fun testPageElementAlignment_fromString_standardCodesAndNames() {
        assertEquals(PageElementAlignment.LEFT, PageElementAlignment.fromString("LEFT"))
        assertEquals(PageElementAlignment.CENTER, PageElementAlignment.fromString("CENTER"))
        assertEquals(PageElementAlignment.RIGHT, PageElementAlignment.fromString("RIGHT"))
        assertEquals(PageElementAlignment.JUSTIFY, PageElementAlignment.fromString("JUSTIFY"))
        assertEquals(PageElementAlignment.FIXED_SPACING, PageElementAlignment.fromString("FS"))
        assertEquals(PageElementAlignment.EQUAL_SPACING, PageElementAlignment.fromString("ES"))
        assertEquals(PageElementAlignment.LEFT_SPACING, PageElementAlignment.fromString("LS"))
    }

    @Test
    fun testPageElementAlignment_fromString_shortCodesAndAliases() {
        assertEquals(PageElementAlignment.LEFT, PageElementAlignment.fromString("L"))
        assertEquals(PageElementAlignment.CENTER, PageElementAlignment.fromString("C"))
        assertEquals(PageElementAlignment.RIGHT, PageElementAlignment.fromString("R"))
        assertEquals(PageElementAlignment.JUSTIFY, PageElementAlignment.fromString("J"))
        assertEquals(PageElementAlignment.JUSTIFY, PageElementAlignment.fromString("JUSTIFIED"))
        assertEquals(PageElementAlignment.FIXED_SPACING, PageElementAlignment.fromString("FIXED_SPACING"))
        assertEquals(PageElementAlignment.FIXED_SPACING, PageElementAlignment.fromString("FULL_SPACING"))
        assertEquals(PageElementAlignment.EQUAL_SPACING, PageElementAlignment.fromString("EQUAL_SPACING"))
        assertEquals(PageElementAlignment.LEFT_SPACING, PageElementAlignment.fromString("LEFT_SPACING"))
    }

    @Test
    fun testPageElementAlignment_fromString_casingAndTrimming() {
        assertEquals(PageElementAlignment.LEFT, PageElementAlignment.fromString("left"))
        assertEquals(PageElementAlignment.CENTER, PageElementAlignment.fromString(" center "))
        assertEquals(PageElementAlignment.RIGHT, PageElementAlignment.fromString("r"))
        assertEquals(PageElementAlignment.FIXED_SPACING, PageElementAlignment.fromString("fs"))
        assertEquals(PageElementAlignment.EQUAL_SPACING, PageElementAlignment.fromString(" es\t"))
        assertEquals(PageElementAlignment.LEFT_SPACING, PageElementAlignment.fromString("ls"))
    }

    @Test
    fun testPageElementAlignment_fromString_nullAndInvalid() {
        assertNull(PageElementAlignment.fromString(null))
        assertNull(PageElementAlignment.fromString(""))
        assertNull(PageElementAlignment.fromString("   "))
        assertNull(PageElementAlignment.fromString("INVALID"))
        assertNull(PageElementAlignment.fromString("TOP"))
    }

    @Test
    fun testPageElementAlignment_codes() {
        assertEquals("LEFT", PageElementAlignment.LEFT.code)
        assertEquals("CENTER", PageElementAlignment.CENTER.code)
        assertEquals("RIGHT", PageElementAlignment.RIGHT.code)
        assertEquals("JUSTIFY", PageElementAlignment.JUSTIFY.code)
        assertEquals("FS", PageElementAlignment.FIXED_SPACING.code)
        assertEquals("ES", PageElementAlignment.EQUAL_SPACING.code)
        assertEquals("LS", PageElementAlignment.LEFT_SPACING.code)
    }

    @Test
    fun testPageElementModel_secondaryConstructorStringParsing() {
        val model =
            PageElementModel(
                id = "elem1",
                pageId = "page1",
                sequence = 1L,
                elementType = "VERTICAL_SPACER",
                textAlignment = "ES",
                padding = 5.0,
                vspace = 10.0,
                rightPadding = 6.0,
            )
        assertEquals(PageElementType.VSPACER, model.elementType)
        assertEquals(PageElementAlignment.EQUAL_SPACING, model.textAlignment)
        assertEquals(5.0, model.padding)
        assertEquals(10.0, model.vspace)
        assertEquals(6.0, model.rightPadding)
    }
}
