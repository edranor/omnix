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

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import org.edranor.omnix.feature.reports.domain.dsl.AlbumEasyAstEmitter
import org.edranor.omnix.feature.reports.domain.dsl.AstFontSpec
import org.edranor.omnix.feature.reports.domain.dsl.DslFontValue
import org.edranor.omnix.feature.reports.domain.dsl.FontStyleSpec
import org.edranor.omnix.feature.reports.ui.components.resolvePreviewFontFamily
import org.edranor.omnix.feature.reports.ui.components.resolvePreviewFontStyle
import org.edranor.omnix.feature.reports.ui.components.resolvePreviewFontWeight
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AlbumEasyBuiltInFontsTest {
    @Test
    fun testBuiltInFonts_containsThirtyTwoStyleVariants() {
        val fonts = AlbumEasyBuiltInFonts.BUILT_IN_FONTS
        assertEquals(32, fonts.size)

        val expectedCodes =
            listOf(
                "Times Regular",
                "Times Bold",
                "Times Italic",
                "Times Bold Italic",
                "Helvetica Regular",
                "Helvetica Bold",
                "Helvetica Italic",
                "Helvetica Bold Italic",
                "Courier Regular",
                "Courier Bold",
                "Courier Italic",
                "Courier Bold Italic",
                "Caladea Regular",
                "Caladea Bold",
                "Caladea Italic",
                "Caladea Bold Italic",
                "Carlito Regular",
                "Carlito Bold",
                "Carlito Italic",
                "Carlito Bold Italic",
                "Pagella Regular",
                "Pagella Bold",
                "Pagella Italic",
                "Pagella Bold Italic",
                "Bonum Regular",
                "Bonum Bold",
                "Bonum Italic",
                "Bonum Bold Italic",
                "Garamond Regular",
                "Garamond Bold",
                "Garamond Italic",
                "Garamond Bold Italic",
            )
        assertEquals(expectedCodes, fonts.map { it.code })
        assertEquals(expectedCodes, fonts.map { it.displayName })
        assertTrue(fonts.none { it.isCustom })
    }

    @Test
    fun testIsReservedCodeOrFamily_identifiesVariantsAndLegacyCodes() {
        assertTrue(AlbumEasyBuiltInFonts.isReservedCodeOrFamily("Times Regular"))
        assertTrue(AlbumEasyBuiltInFonts.isReservedCodeOrFamily("times bold"))
        assertTrue(AlbumEasyBuiltInFonts.isReservedCodeOrFamily("HELVETICA ITALIC"))
        assertTrue(AlbumEasyBuiltInFonts.isReservedCodeOrFamily("courier bold italic"))
        assertTrue(AlbumEasyBuiltInFonts.isReservedCodeOrFamily("TB"))
        assertTrue(AlbumEasyBuiltInFonts.isReservedCodeOrFamily("hn"))
        assertTrue(AlbumEasyBuiltInFonts.isReservedCodeOrFamily("CBI"))
        assertTrue(AlbumEasyBuiltInFonts.isReservedCodeOrFamily("Times"))

        assertTrue(AlbumEasyBuiltInFonts.isReservedCodeOrFamily("Caladea Regular"))
        assertTrue(AlbumEasyBuiltInFonts.isReservedCodeOrFamily("carlito bold"))
        assertTrue(AlbumEasyBuiltInFonts.isReservedCodeOrFamily("PAGELLA ITALIC"))
        assertTrue(AlbumEasyBuiltInFonts.isReservedCodeOrFamily("bonum bold italic"))
        assertTrue(AlbumEasyBuiltInFonts.isReservedCodeOrFamily("Palatino"))
        assertTrue(AlbumEasyBuiltInFonts.isReservedCodeOrFamily("bookman"))
        assertTrue(AlbumEasyBuiltInFonts.isReservedCodeOrFamily("Cambria"))
        assertTrue(AlbumEasyBuiltInFonts.isReservedCodeOrFamily("calibri"))
        assertTrue(AlbumEasyBuiltInFonts.isReservedCodeOrFamily("Garamond Regular"))
        assertTrue(AlbumEasyBuiltInFonts.isReservedCodeOrFamily("EB GARAMOND"))
        assertTrue(AlbumEasyBuiltInFonts.isReservedCodeOrFamily("utf garamond-8"))

        assertFalse(AlbumEasyBuiltInFonts.isReservedCodeOrFamily("Roboto"))
        assertFalse(AlbumEasyBuiltInFonts.isReservedCodeOrFamily("MyCustomFont"))
    }

    @Test
    fun testFindFontOption_resolvesExactAliasesAndLegacyCodes() {
        // Exact code matches
        assertEquals("Times Bold", AlbumEasyBuiltInFonts.findFontOption("Times Bold")?.displayName)
        assertEquals("Helvetica Regular", AlbumEasyBuiltInFonts.findFontOption("Helvetica Regular")?.displayName)
        assertEquals("Courier Italic", AlbumEasyBuiltInFonts.findFontOption("Courier Italic")?.displayName)
        assertEquals("Caladea Regular", AlbumEasyBuiltInFonts.findFontOption("Caladea Regular")?.displayName)
        assertEquals("Carlito Bold", AlbumEasyBuiltInFonts.findFontOption("Carlito Bold")?.displayName)
        assertEquals("Pagella Italic", AlbumEasyBuiltInFonts.findFontOption("Pagella Italic")?.displayName)
        assertEquals("Bonum Bold Italic", AlbumEasyBuiltInFonts.findFontOption("Bonum Bold Italic")?.displayName)
        assertEquals("Garamond Regular", AlbumEasyBuiltInFonts.findFontOption("Garamond Regular")?.displayName)
        assertEquals("Garamond Bold", AlbumEasyBuiltInFonts.findFontOption("Garamond Bold")?.displayName)
        assertEquals("Garamond Italic", AlbumEasyBuiltInFonts.findFontOption("Garamond Italic")?.displayName)
        assertEquals("Garamond Bold Italic", AlbumEasyBuiltInFonts.findFontOption("Garamond Bold Italic")?.displayName)

        // Case-insensitive
        assertEquals("Times Bold", AlbumEasyBuiltInFonts.findFontOption("times bold")?.displayName)
        assertEquals("Pagella Regular", AlbumEasyBuiltInFonts.findFontOption("pagella regular")?.displayName)
        assertEquals("Garamond Regular", AlbumEasyBuiltInFonts.findFontOption("garamond regular")?.displayName)

        // Legacy codes
        assertEquals("Times Bold", AlbumEasyBuiltInFonts.findFontOption("TB")?.displayName)
        assertEquals("Times Regular", AlbumEasyBuiltInFonts.findFontOption("TN")?.displayName)
        assertEquals("Times Italic", AlbumEasyBuiltInFonts.findFontOption("TI")?.displayName)
        assertEquals("Times Bold Italic", AlbumEasyBuiltInFonts.findFontOption("TBI")?.displayName)
        assertEquals("Helvetica Regular", AlbumEasyBuiltInFonts.findFontOption("HN")?.displayName)
        assertEquals("Helvetica Bold", AlbumEasyBuiltInFonts.findFontOption("HB")?.displayName)
        assertEquals("Helvetica Italic", AlbumEasyBuiltInFonts.findFontOption("HI")?.displayName)
        assertEquals("Helvetica Bold Italic", AlbumEasyBuiltInFonts.findFontOption("HBI")?.displayName)
        assertEquals("Courier Regular", AlbumEasyBuiltInFonts.findFontOption("CN")?.displayName)
        assertEquals("Courier Bold", AlbumEasyBuiltInFonts.findFontOption("CB")?.displayName)
        assertEquals("Courier Italic", AlbumEasyBuiltInFonts.findFontOption("CI")?.displayName)
        assertEquals("Courier Bold Italic", AlbumEasyBuiltInFonts.findFontOption("CBI")?.displayName)

        // Metric compatible font aliases
        assertEquals("Caladea Regular", AlbumEasyBuiltInFonts.findFontOption("Cambria")?.displayName)
        assertEquals("Caladea Bold", AlbumEasyBuiltInFonts.findFontOption("Cambria Bold")?.displayName)
        assertEquals("Carlito Regular", AlbumEasyBuiltInFonts.findFontOption("Calibri")?.displayName)
        assertEquals("Carlito Italic", AlbumEasyBuiltInFonts.findFontOption("Calibri Italic")?.displayName)
        assertEquals("Pagella Regular", AlbumEasyBuiltInFonts.findFontOption("Palatino")?.displayName)
        assertEquals("Pagella Bold", AlbumEasyBuiltInFonts.findFontOption("Palatino Bold")?.displayName)
        assertEquals("Bonum Regular", AlbumEasyBuiltInFonts.findFontOption("Bookman")?.displayName)
        assertEquals("Bonum Bold Italic", AlbumEasyBuiltInFonts.findFontOption("Bookman Bold Italic")?.displayName)
        assertEquals("Garamond Regular", AlbumEasyBuiltInFonts.findFontOption("EB Garamond")?.displayName)
        assertEquals("Garamond Regular", AlbumEasyBuiltInFonts.findFontOption("utf garamond-8")?.displayName)
        assertEquals("Garamond Bold", AlbumEasyBuiltInFonts.findFontOption("EB Garamond Bold")?.displayName)
        assertEquals("Garamond Italic", AlbumEasyBuiltInFonts.findFontOption("EB Garamond Italic")?.displayName)
        assertEquals("Garamond Bold Italic", AlbumEasyBuiltInFonts.findFontOption("EB Garamond Bold Italic")?.displayName)

        // Base family names default to Regular variant
        assertEquals("Times Regular", AlbumEasyBuiltInFonts.findFontOption("Times")?.displayName)
        assertEquals("Helvetica Regular", AlbumEasyBuiltInFonts.findFontOption("Helvetica")?.displayName)
        assertEquals("Courier Regular", AlbumEasyBuiltInFonts.findFontOption("Courier")?.displayName)
        assertEquals("Caladea Regular", AlbumEasyBuiltInFonts.findFontOption("Caladea")?.displayName)
        assertEquals("Carlito Regular", AlbumEasyBuiltInFonts.findFontOption("Carlito")?.displayName)
        assertEquals("Pagella Regular", AlbumEasyBuiltInFonts.findFontOption("Pagella")?.displayName)
        assertEquals("Bonum Regular", AlbumEasyBuiltInFonts.findFontOption("Bonum")?.displayName)
        assertEquals("Garamond Regular", AlbumEasyBuiltInFonts.findFontOption("Garamond")?.displayName)

        // Blank / null
        assertNull(AlbumEasyBuiltInFonts.findFontOption(null))
        assertNull(AlbumEasyBuiltInFonts.findFontOption(""))
        assertNull(AlbumEasyBuiltInFonts.findFontOption("   "))
    }

    @Test
    fun testFindFontOption_resolvesCustomFonts() {
        val customFonts =
            listOf(
                AlbumEasyCustomFont(alias = "TNR", fontName = "Times New Roman"),
                AlbumEasyCustomFont(alias = "ROB", fontName = "Roboto"),
            )
        val allOptions = AlbumEasyBuiltInFonts.getAllAvailableFonts(customFonts)

        val resolved = AlbumEasyBuiltInFonts.findFontOption("Times New Roman", allOptions)
        assertNotNull(resolved)
        assertEquals("Times New Roman", resolved.code)
        assertEquals("Times New Roman (TNR)", resolved.displayName)
        assertTrue(resolved.isCustom)
    }

    @Test
    fun testDslFontValue_fromFamilyAndSize_parsesStyleVariants() {
        val tr = DslFontValue.fromFamilyAndSize("Times Regular")
        assertEquals("Times", tr.family)
        assertEquals(FontStyleSpec.NORMAL, tr.style)

        val tb = DslFontValue.fromFamilyAndSize("Times Bold")
        assertEquals("Times", tb.family)
        assertEquals(FontStyleSpec.BOLD, tb.style)

        val ti = DslFontValue.fromFamilyAndSize("Times Italic")
        assertEquals("Times", ti.family)
        assertEquals(FontStyleSpec.ITALIC, ti.style)

        val tbi = DslFontValue.fromFamilyAndSize("Times Bold Italic")
        assertEquals("Times", tbi.family)
        assertEquals(FontStyleSpec.BOLD_ITALIC, tbi.style)

        val hr = DslFontValue.fromFamilyAndSize("Helvetica Regular")
        assertEquals("Helvetica", hr.family)
        assertEquals(FontStyleSpec.NORMAL, hr.style)

        val cb = DslFontValue.fromFamilyAndSize("Courier Bold")
        assertEquals("Courier", cb.family)
        assertEquals(FontStyleSpec.BOLD, cb.style)

        val cal = DslFontValue.fromFamilyAndSize("Caladea Regular")
        assertEquals("Caladea", cal.family)
        assertEquals(FontStyleSpec.NORMAL, cal.style)

        val car = DslFontValue.fromFamilyAndSize("Carlito Bold")
        assertEquals("Carlito", car.family)
        assertEquals(FontStyleSpec.BOLD, car.style)

        val pag = DslFontValue.fromFamilyAndSize("Pagella Italic")
        assertEquals("Pagella", pag.family)
        assertEquals(FontStyleSpec.ITALIC, pag.style)

        val bon = DslFontValue.fromFamilyAndSize("Bonum Bold Italic")
        assertEquals("Bonum", bon.family)
        assertEquals(FontStyleSpec.BOLD_ITALIC, bon.style)

        val gar = DslFontValue.fromFamilyAndSize("Garamond Regular")
        assertEquals("Garamond", gar.family)
        assertEquals(FontStyleSpec.NORMAL, gar.style)

        val garB = DslFontValue.fromFamilyAndSize("EB Garamond Bold")
        assertEquals("Garamond", garB.family)
        assertEquals(FontStyleSpec.BOLD, garB.style)
    }

    @Test
    fun testAlbumEasyAstEmitter_toAlbumEasyFontCode_emitsCorrectCodes() {
        assertEquals("TB", AlbumEasyAstEmitter.toAlbumEasyFontCode(AstFontSpec("Times", 12.0, FontStyleSpec.BOLD)))
        assertEquals("TN", AlbumEasyAstEmitter.toAlbumEasyFontCode(AstFontSpec("Times", 12.0, FontStyleSpec.NORMAL)))
        assertEquals("TI", AlbumEasyAstEmitter.toAlbumEasyFontCode(AstFontSpec("Times", 12.0, FontStyleSpec.ITALIC)))
        assertEquals("TBI", AlbumEasyAstEmitter.toAlbumEasyFontCode(AstFontSpec("Times", 12.0, FontStyleSpec.BOLD_ITALIC)))

        assertEquals("HB", AlbumEasyAstEmitter.toAlbumEasyFontCode(AstFontSpec("Helvetica", 10.0, FontStyleSpec.BOLD)))
        assertEquals("HN", AlbumEasyAstEmitter.toAlbumEasyFontCode(AstFontSpec("Helvetica", 10.0, FontStyleSpec.NORMAL)))
        assertEquals("HI", AlbumEasyAstEmitter.toAlbumEasyFontCode(AstFontSpec("Helvetica", 10.0, FontStyleSpec.ITALIC)))
        assertEquals("HBI", AlbumEasyAstEmitter.toAlbumEasyFontCode(AstFontSpec("Helvetica", 10.0, FontStyleSpec.BOLD_ITALIC)))

        assertEquals("CB", AlbumEasyAstEmitter.toAlbumEasyFontCode(AstFontSpec("Courier", 8.0, FontStyleSpec.BOLD)))
        assertEquals("CN", AlbumEasyAstEmitter.toAlbumEasyFontCode(AstFontSpec("Courier", 8.0, FontStyleSpec.NORMAL)))
        assertEquals("CI", AlbumEasyAstEmitter.toAlbumEasyFontCode(AstFontSpec("Courier", 8.0, FontStyleSpec.ITALIC)))
        assertEquals("CBI", AlbumEasyAstEmitter.toAlbumEasyFontCode(AstFontSpec("Courier", 8.0, FontStyleSpec.BOLD_ITALIC)))
    }

    @Test
    fun testPageVisualPreview_resolvesPreviewWeightAndStyleAccurately() {
        assertEquals(FontFamily.Serif, resolvePreviewFontFamily("Times Regular"))
        assertEquals(FontWeight.Normal, resolvePreviewFontWeight("Times Regular"))
        assertEquals(FontStyle.Normal, resolvePreviewFontStyle("Times Regular"))

        // Important: Ensure "Times" and "Courier" do NOT get marked Italic due to 'I' character
        assertEquals(FontStyle.Normal, resolvePreviewFontStyle("Times"))
        assertEquals(FontStyle.Normal, resolvePreviewFontStyle("Courier"))

        assertEquals(FontWeight.Bold, resolvePreviewFontWeight("Times Bold"))
        assertEquals(FontStyle.Normal, resolvePreviewFontStyle("Times Bold"))

        assertEquals(FontWeight.Normal, resolvePreviewFontWeight("Times Italic"))
        assertEquals(FontStyle.Italic, resolvePreviewFontStyle("Times Italic"))

        assertEquals(FontWeight.Bold, resolvePreviewFontWeight("Times Bold Italic"))
        assertEquals(FontStyle.Italic, resolvePreviewFontStyle("Times Bold Italic"))

        assertEquals(FontFamily.SansSerif, resolvePreviewFontFamily("Helvetica Regular"))
        assertEquals(FontFamily.Monospace, resolvePreviewFontFamily("Courier Bold"))

        assertEquals(FontFamily.Serif, resolvePreviewFontFamily("Caladea Regular"))
        assertEquals(FontFamily.SansSerif, resolvePreviewFontFamily("Carlito Bold"))
        assertEquals(FontFamily.Serif, resolvePreviewFontFamily("Pagella Italic"))
        assertEquals(FontFamily.Serif, resolvePreviewFontFamily("Bonum Bold Italic"))
        assertEquals(FontFamily.Serif, resolvePreviewFontFamily("Palatino"))
        assertEquals(FontFamily.Serif, resolvePreviewFontFamily("Bookman"))
        assertEquals(FontFamily.Serif, resolvePreviewFontFamily("Garamond Regular"))
        assertEquals(FontFamily.Serif, resolvePreviewFontFamily("EB Garamond"))
    }
}
