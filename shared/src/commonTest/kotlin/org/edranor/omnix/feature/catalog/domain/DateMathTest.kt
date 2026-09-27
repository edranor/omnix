package org.edranor.omnix.feature.catalog.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DateMathTest {
    @Test
    fun testParseDateToNum_NullOrBlank() {
        assertNull(parseDateToNum(null))
        assertNull(parseDateToNum(""))
        assertNull(parseDateToNum("   "))
    }

    @Test
    fun testParseDateToNum_OnlyYear() {
        assertEquals(20230101L, parseDateToNum("2023"))
    }

    @Test
    fun testParseDateToNum_YearMonth() {
        assertEquals(20230501L, parseDateToNum("2023-05"))
        assertEquals(20231201L, parseDateToNum("2023/12"))
    }

    @Test
    fun testParseDateToNum_YearMonthDay() {
        assertEquals(20230515L, parseDateToNum("2023-05-15"))
        assertEquals(20230515L, parseDateToNum("2023.05.15"))
        assertEquals(20230515L, parseDateToNum("2023/05/15"))
        assertEquals(20230515L, parseDateToNum("2023 05 15"))
    }

    @Test
    fun testParseDateToNum_InvalidMonthDayClamped() {
        // Month clamped to 1..12
        assertEquals(20231201L, parseDateToNum("2023-15"))
        assertEquals(20230101L, parseDateToNum("2023-00"))

        // Day clamped to 1..31
        assertEquals(20230531L, parseDateToNum("2023-05-40"))
        assertEquals(20230501L, parseDateToNum("2023-05-00"))
    }

    @Test
    fun testParseDateToNum_NonDigitChars() {
        // Letters should be filtered out
        assertEquals(20230515L, parseDateToNum("2023abc-05def-15ghi"))
        // If year part after filtering is empty
        assertNull(parseDateToNum("abc"))
    }

    @Test
    fun testParseDateToNum_EightDigits() {
        assertEquals(19370101L, parseDateToNum("19370101"))
        assertEquals(19521205L, parseDateToNum("19521205"))
    }
}
