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

import kotlin.test.Test
import kotlin.test.assertTrue

class TimeUtilTest {
    @Test
    fun testGetFormattedTimestamp() {
        val timestamp = getFormattedTimestamp()

        // Usually, these timestamps are formatted using something like ISO-8601 or a clean local time.
        // We ensure it is not empty and contains some basic time separators like '-' or ':'
        assertTrue(timestamp.isNotEmpty(), "Timestamp should not be empty")
        assertTrue(
            timestamp.contains("-") || timestamp.contains(":") || timestamp.length >= 8,
            "Timestamp should contain recognizable time/date characters or be of sufficient length: $timestamp",
        )
    }

    @Test
    fun testGetCurrentIsoDateTime() {
        val dateTime = getCurrentIsoDateTime()
        assertTrue(dateTime.isNotEmpty(), "DateTime should not be empty")
        // Format should be YYYY-MM-DD HH:mm (16 characters, contains '-' and ':')
        assertTrue(
            dateTime.matches(Regex("""\d{4}-\d{2}-\d{2} \d{2}:\d{2}""")),
            "DateTime should match 'YYYY-MM-DD HH:mm', got: $dateTime",
        )
    }
}
