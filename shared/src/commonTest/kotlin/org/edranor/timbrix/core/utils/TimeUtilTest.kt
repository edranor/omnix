package org.edranor.timbrix.core.utils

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
            "Timestamp should contain recognizable time/date characters or be of sufficient length: \$timestamp",
        )
    }
}
