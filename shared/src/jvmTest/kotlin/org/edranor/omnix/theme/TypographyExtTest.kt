package org.edranor.omnix.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals

class TypographyExtTest {
    @Test
    fun testScaledReturnsSameInstanceWhenScaleIsOne() {
        val original = Typography()
        val result = original.scaled(1.0f)
        assertEquals(original, result)
    }

    @Test
    fun testScaledHandlesUnspecifiedTextUnitWithoutCrashing() {
        val customTypography =
            Typography(
                bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = TextUnit.Unspecified),
            )
        val scaled = customTypography.scaled(1.5f)
        assertEquals(24.sp, scaled.bodyLarge.fontSize)
        assertEquals(TextUnit.Unspecified, scaled.bodyLarge.lineHeight)
    }

    @Test
    fun testScaledMultipliesSpecifiedSizes() {
        val original =
            Typography(
                bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
            )
        val scaled = original.scaled(1.5f)
        assertEquals(24.sp, scaled.bodyLarge.fontSize)
        assertEquals(36.sp, scaled.bodyLarge.lineHeight)
    }
}
