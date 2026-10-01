package org.edranor.omnix.feature.catalog.ui

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CatalogLightboxDimensionsTest {
    @Test
    fun testPrimaryStampFittedDimensions_UsesMaxAvailableCanvasBounds() {
        // Typical GB commemorative stamp (e.g. 1200x800, aspect 1.5)
        val (stampW, stampH) =
            calculateFittedDimensions(
                availableW = MAX_IMAGE_AVAILABLE_WIDTH,
                availableH = 480.dp,
                aspect = 1.5f,
                intrinsicWidth = 1200.dp,
                intrinsicHeight = 800.dp,
            )

        // At aspect 1.5 and max height 480.dp: width = 720.dp, height = 480.dp <= 818.dp
        assertEquals(720.dp, stampW)
        assertEquals(480.dp, stampH)
    }

    @Test
    fun testWatermarkFittedDimensions_CappedByUpscaleFactor() {
        // Typical small watermark diagram (100x100 intrinsic, aspect 1.0)
        val (wmkW, wmkH) =
            calculateFittedDimensions(
                availableW = MAX_IMAGE_AVAILABLE_WIDTH,
                availableH = 480.dp,
                aspect = 1.0f,
                intrinsicWidth = 100.dp,
                intrinsicHeight = 100.dp,
                maxUpscaleFactor = 1.5f,
            )

        // Upscaled by max 1.5x -> 150.dp x 150.dp
        assertEquals(150.dp, wmkW)
        assertEquals(150.dp, wmkH)
        assertTrue(wmkW < 720.dp, "Watermark must be smaller than primary stamp")
    }

    @Test
    fun testFlippingBetweenImages_PrimaryStampDimensionsDoNotDegrade() {
        // 1. Initial measurement of primary stamp (large)
        val (initialStampW, initialStampH) =
            calculateFittedDimensions(
                availableW = MAX_IMAGE_AVAILABLE_WIDTH,
                availableH = 480.dp,
                aspect = 1.5f,
                intrinsicWidth = 1200.dp,
                intrinsicHeight = 800.dp,
            )

        // 2. Measurement of watermark (smaller wmk)
        val (wmkW, wmkH) =
            calculateFittedDimensions(
                availableW = MAX_IMAGE_AVAILABLE_WIDTH,
                availableH = 480.dp,
                aspect = 1.0f,
                intrinsicWidth = 100.dp,
                intrinsicHeight = 100.dp,
                maxUpscaleFactor = 1.5f,
            )

        // 3. Re-measuring or returning to primary stamp on the unconstrained canvas
        val (returnedStampW, returnedStampH) =
            calculateFittedDimensions(
                availableW = MAX_IMAGE_AVAILABLE_WIDTH,
                availableH = 480.dp,
                aspect = 1.5f,
                intrinsicWidth = 1200.dp,
                intrinsicHeight = 800.dp,
            )

        assertEquals(initialStampW, returnedStampW, "Stamp width must not shrink after viewing watermark")
        assertEquals(initialStampH, returnedStampH, "Stamp height must not shrink after viewing watermark")
        assertTrue(returnedStampW > wmkW, "Stamp must remain larger than watermark")
    }

    @Test
    fun testTallPortraitStamp_FitsWithinMaxHeight() {
        // Portrait stamp (600x800, aspect 0.75)
        val (w, h) =
            calculateFittedDimensions(
                availableW = MAX_IMAGE_AVAILABLE_WIDTH,
                availableH = 480.dp,
                aspect = 0.75f,
            )

        assertEquals(360.dp, w)
        assertEquals(480.dp, h)
    }
}
