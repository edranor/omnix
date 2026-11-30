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

package org.edranor.omnix.feature.inventory.domain.ezentry

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CoinIntakeSanitizerTest {
    private val coinSanitizer = CoinIntakeSanitizer()
    private val stampSanitizer = StampIntakeSanitizer()
    private val generalSanitizer = GeneralIntakeSanitizer()

    @Test
    fun `parses British pre-decimal shorthand coins accurately`() {
        val halfCrown = coinSanitizer.sanitize("UK 1942 2/6 VF")
        assertEquals("GB", halfCrown.countryCode)
        assertEquals("United Kingdom", halfCrown.countryName)
        assertEquals(1942L, halfCrown.issueYear)
        assertEquals("Half Crown", halfCrown.faceValue)
        assertEquals(2.5, halfCrown.faceValueNum)
        assertEquals("VF", halfCrown.conditionCode)
        assertNull(halfCrown.title)

        val florin = coinSanitizer.sanitize("GB 1935 Florin")
        assertEquals("GB", florin.countryCode)
        assertEquals(1935L, florin.issueYear)
        assertEquals("Florin", florin.faceValue)
        assertEquals(2.0, florin.faceValueNum)

        val penny = coinSanitizer.sanitize("1912 1d")
        assertEquals("GB", penny.countryCode)
        assertEquals(1912L, penny.issueYear)
        assertEquals("1d", penny.faceValue)
        assertEquals(1.0, penny.faceValueNum)

        val sixpence = coinSanitizer.sanitize("1944 6d UNC")
        assertEquals("GB", sixpence.countryCode)
        assertEquals(1944L, sixpence.issueYear)
        assertEquals("Sixpence", sixpence.faceValue)
        assertEquals("UNC", sixpence.conditionCode)
    }

    @Test
    fun `distinguishes commemorative title from mintmark and variety residuals`() {
        val jubilee = coinSanitizer.sanitize("UK 1935 Crown Silver Jubilee")
        assertEquals("GB", jubilee.countryCode)
        assertEquals(1935L, jubilee.issueYear)
        assertEquals("Crown", jubilee.faceValue)
        assertEquals("Silver Jubilee", jubilee.title)

        val lincoln = coinSanitizer.sanitize("US 1909 1 Cent S")
        assertEquals("US", lincoln.countryCode)
        assertEquals("United States", lincoln.countryName)
        assertEquals(1909L, lincoln.issueYear)
        assertEquals("1 Cent", lincoln.faceValue)
        assertNull(lincoln.title)
        assertEquals("S", lincoln.additionalText)

        val proofHalfCrown = coinSanitizer.sanitize("UK 1953 Half Crown Proof")
        assertEquals("GB", proofHalfCrown.countryCode)
        assertEquals(1953L, proofHalfCrown.issueYear)
        assertEquals("Half Crown", proofHalfCrown.faceValue)
        assertNull(proofHalfCrown.title)
        assertEquals("Proof", proofHalfCrown.additionalText)
    }

    @Test
    fun `converts dual calendars BE AH SH ROC BC starred and ND`() {
        val thai = coinSanitizer.sanitize("Thailand BE 2515 1 Baht")
        assertEquals("TH", thai.countryCode)
        assertEquals(1972L, thai.issueYear)
        assertEquals("BE 2515 (1972)", thai.yearDisplay)
        assertEquals("1 Baht", thai.faceValue)

        val hijri = coinSanitizer.sanitize("Egypt AH 1400 10 Piastres")
        assertEquals("EG", hijri.countryCode)
        assertTrue(hijri.issueYear in 1979L..1980L)
        assertTrue(hijri.yearDisplay?.startsWith("AH 1400") == true)

        val solarHijri = coinSanitizer.sanitize("Iran SH 1350 10 Rials")
        assertEquals("IR", solarHijri.countryCode)
        assertEquals(1971L, solarHijri.issueYear)
        assertEquals("SH 1350 (1971)", solarHijri.yearDisplay)

        val roc = coinSanitizer.sanitize("ROC 65 1 Dollar")
        assertEquals("TW", roc.countryCode)
        assertEquals(1976L, roc.issueYear)
        assertEquals("ROC 65 (1976)", roc.yearDisplay)

        val bc = coinSanitizer.sanitize("44 BC Julius Caesar Denarius")
        assertEquals(-44L, bc.issueYear)
        assertEquals("44 BC", bc.yearDisplay)

        val starred = coinSanitizer.sanitize("2012* UK 2 Pounds")
        assertEquals(2012L, starred.issueYear)
        assertEquals("2012*", starred.yearDisplay)

        val nonDate = coinSanitizer.sanitize("UK ND 1 Penny")
        assertNull(nonDate.issueYear)
        assertEquals("ND", nonDate.yearDisplay)
    }

    @Test
    fun `preserves world currency singular and plural forms and extracts catalog codes`() {
        val oneCent = coinSanitizer.sanitize("USA 1943 1 Cent KM# 132")
        assertEquals("1 Cent", oneCent.faceValue)
        assertEquals("KM# 132", oneCent.catalogNumber)
        assertEquals("KM", oneCent.catalogPublisher)

        val twentyFiveCents = coinSanitizer.sanitize("USA 1964 25 cents")
        assertEquals("25 Cents", twentyFiveCents.faceValue)

        val pfennig = coinSanitizer.sanitize("Germany 1970 50 Pfennig")
        assertEquals("DE", pfennig.countryCode)
        assertEquals("50 Pfennig", pfennig.faceValue)

        val francs = coinSanitizer.sanitize("France 1933 5 francs")
        assertEquals("FR", francs.countryCode)
        assertEquals("5 Francs", francs.faceValue)
    }

    @Test
    fun `sanitizes stamps and general items via registry`() {
        val stamp = stampSanitizer.sanitize("Germany 1954 10pf Mi# 182 MNH Bells")
        assertEquals("DE", stamp.countryCode)
        assertEquals(1954L, stamp.issueYear)
        assertEquals("10pf", stamp.faceValue)
        assertEquals("Mi 182", stamp.catalogNumber)
        assertEquals("MNH", stamp.conditionCode)
        assertEquals("Bells", stamp.title)

        val general = generalSanitizer.sanitize("France 1929 VF World Fair")
        assertEquals("FR", general.countryCode)
        assertEquals(1929L, general.issueYear)
        assertEquals("VF", general.conditionCode)
        assertEquals("World Fair", general.title)

        assertTrue(IntakeSanitizerRegistry.forCategory("COINS") is CoinIntakeSanitizer)
        assertTrue(IntakeSanitizerRegistry.forCategory("STAMPS") is StampIntakeSanitizer)
        assertTrue(IntakeSanitizerRegistry.forCategory("BANKNOTES") is GeneralIntakeSanitizer)
    }
}
