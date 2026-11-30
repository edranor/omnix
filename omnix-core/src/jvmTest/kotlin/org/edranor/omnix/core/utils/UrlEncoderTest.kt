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

package org.edranor.omnix.core.utils

import org.junit.Test
import kotlin.test.assertEquals

class UrlEncoderTest {
    @Test
    fun testUrlEncode_alphanumericUnchanged() {
        assertEquals("abcXYZ123", urlEncode("abcXYZ123"))
    }

    @Test
    fun testUrlEncode_spaceEncodedAsPercent20() {
        assertEquals("hello%20world", urlEncode("hello world"))
        assertEquals("multiple%20%20spaces", urlEncode("multiple  spaces"))
    }

    @Test
    fun testUrlEncode_specialCharacters() {
        assertEquals("a%26b%3Dc%3Fd", urlEncode("a&b=c?d"))
        assertEquals("%2Fpath%2Fto%2Fitem", urlEncode("/path/to/item"))
    }

    @Test
    fun testUrlEncode_emptyString() {
        assertEquals("", urlEncode(""))
    }
}
