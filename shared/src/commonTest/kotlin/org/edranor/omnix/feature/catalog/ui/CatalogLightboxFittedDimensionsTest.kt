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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class CatalogLightboxFittedDimensionsTest {
    @Test
    fun `standard banknote scales width-limited without vertical letterboxing`() {
        val (w, h) = calculateFittedDimensions(availableW = 1000.dp, availableH = 600.dp, aspect = 2.0f)
        assertEquals(1000.dp, w)
        assertEquals(500.dp, h)
    }

    @Test
    fun `ultra wide banknote scales width-limited within height bounds`() {
        val (w, h) = calculateFittedDimensions(availableW = 1000.dp, availableH = 600.dp, aspect = 2.5f)
        assertEquals(1000.dp, w)
        assertEquals(400.dp, h)
    }

    @Test
    fun `square coin scales height-limited without overflowing width`() {
        val (w, h) = calculateFittedDimensions(availableW = 1000.dp, availableH = 600.dp, aspect = 1.0f)
        assertEquals(600.dp, w)
        assertEquals(600.dp, h)
    }

    @Test
    fun `portrait stamp scales height-limited`() {
        val (w, h) = calculateFittedDimensions(availableW = 1000.dp, availableH = 600.dp, aspect = 0.6f)
        assertEquals(360.dp, w)
        assertEquals(600.dp, h)
    }

    @Test
    fun `vertical banknote scales height-limited`() {
        val (w, h) = calculateFittedDimensions(availableW = 1000.dp, availableH = 600.dp, aspect = 0.5f)
        assertEquals(300.dp, w)
        assertEquals(600.dp, h)
    }

    @Test
    fun `banknote in narrow window scales proportionally`() {
        val (w, h) = calculateFittedDimensions(availableW = 400.dp, availableH = 500.dp, aspect = 2.0f)
        assertEquals(400.dp, w)
        assertEquals(200.dp, h)
    }

    @Test
    fun `invalid or non-finite aspect ratio safely falls back to available dimensions`() {
        val (w1, h1) = calculateFittedDimensions(availableW = 800.dp, availableH = 600.dp, aspect = 0f)
        assertEquals(800.dp, w1)
        assertEquals(600.dp, h1)

        val (w2, h2) = calculateFittedDimensions(availableW = 800.dp, availableH = 600.dp, aspect = -1.5f)
        assertEquals(800.dp, w2)
        assertEquals(600.dp, h2)

        val (w3, h3) = calculateFittedDimensions(availableW = 800.dp, availableH = 600.dp, aspect = Float.NaN)
        assertEquals(800.dp, w3)
        assertEquals(600.dp, h3)

        val (w4, h4) = calculateFittedDimensions(availableW = 800.dp, availableH = 600.dp, aspect = Float.POSITIVE_INFINITY)
        assertEquals(800.dp, w4)
        assertEquals(600.dp, h4)
    }

    @Test
    fun `low-resolution banknote is clamped to max upscale factor instead of filling available space`() {
        // Without clamping, a 2.0 aspect image in 850x480 would scale to 850x425 (2.83x upscale).
        // With 1.5x clamping, 300x150 scales to 450x225.
        val (w, h) =
            calculateFittedDimensions(
                availableW = 850.dp,
                availableH = 480.dp,
                aspect = 2.0f,
                intrinsicWidth = 300.dp,
                intrinsicHeight = 150.dp,
                maxUpscaleFactor = 1.5f,
            )
        assertEquals(450.dp, w)
        assertEquals(225.dp, h)
    }

    @Test
    fun `low-resolution colnect scan is clamped to 1_5x upscale`() {
        val aspect = 300f / 185f
        val (w, h) =
            calculateFittedDimensions(
                availableW = 850.dp,
                availableH = 480.dp,
                aspect = aspect,
                intrinsicWidth = 300.dp,
                intrinsicHeight = 185.dp,
                maxUpscaleFactor = 1.5f,
            )
        assertEquals(450.dp.value, w.value, 0.05f)
        assertEquals(277.5.dp.value, h.value, 0.05f)
    }

    @Test
    fun `high-resolution image is downscaled to fit available bounds`() {
        // High-res image 2000x1000 in 850x480 should fit to available bounds 850x425
        val (w, h) =
            calculateFittedDimensions(
                availableW = 850.dp,
                availableH = 480.dp,
                aspect = 2.0f,
                intrinsicWidth = 2000.dp,
                intrinsicHeight = 1000.dp,
                maxUpscaleFactor = 1.5f,
            )
        assertEquals(850.dp, w)
        assertEquals(425.dp, h)
    }

    @Test
    fun `high-resolution portrait image is downscaled height-limited`() {
        val (w, h) =
            calculateFittedDimensions(
                availableW = 850.dp,
                availableH = 480.dp,
                aspect = 0.5f,
                intrinsicWidth = 1000.dp,
                intrinsicHeight = 2000.dp,
                maxUpscaleFactor = 1.5f,
            )
        assertEquals(240.dp, w)
        assertEquals(480.dp, h)
    }

    @Test
    fun `only intrinsic width specified derives height from aspect and clamps`() {
        val (w, h) =
            calculateFittedDimensions(
                availableW = 850.dp,
                availableH = 480.dp,
                aspect = 2.0f,
                intrinsicWidth = 300.dp,
                maxUpscaleFactor = 1.5f,
            )
        assertEquals(450.dp, w)
        assertEquals(225.dp, h)
    }

    @Test
    fun `only intrinsic height specified derives width from aspect and clamps`() {
        val (w, h) =
            calculateFittedDimensions(
                availableW = 850.dp,
                availableH = 480.dp,
                aspect = 2.0f,
                intrinsicHeight = 150.dp,
                maxUpscaleFactor = 1.5f,
            )
        assertEquals(450.dp, w)
        assertEquals(225.dp, h)
    }

    @Test
    fun `custom upscale factor 2x allows scaling up to 2x intrinsic size`() {
        val (w, h) =
            calculateFittedDimensions(
                availableW = 850.dp,
                availableH = 480.dp,
                aspect = 2.0f,
                intrinsicWidth = 300.dp,
                intrinsicHeight = 150.dp,
                maxUpscaleFactor = 2.0f,
            )
        assertEquals(600.dp, w)
        assertEquals(300.dp, h)
    }

    @Test
    fun `custom upscale factor 1x prevents any upscaling beyond intrinsic size`() {
        val (w, h) =
            calculateFittedDimensions(
                availableW = 850.dp,
                availableH = 480.dp,
                aspect = 2.0f,
                intrinsicWidth = 300.dp,
                intrinsicHeight = 150.dp,
                maxUpscaleFactor = 1.0f,
            )
        assertEquals(300.dp, w)
        assertEquals(150.dp, h)
    }

    @Test
    fun `available space smaller than clamped size scales down within available bounds`() {
        // Clamped would be 450x225, but available is 400x300, so it fits to 400x200
        val (w, h) =
            calculateFittedDimensions(
                availableW = 400.dp,
                availableH = 300.dp,
                aspect = 2.0f,
                intrinsicWidth = 300.dp,
                intrinsicHeight = 150.dp,
                maxUpscaleFactor = 1.5f,
            )
        assertEquals(400.dp, w)
        assertEquals(200.dp, h)
    }

    @Test
    fun `non-positive or non-finite intrinsic dimensions safely fall back to available bounds`() {
        val (w1, h1) =
            calculateFittedDimensions(
                availableW = 1000.dp,
                availableH = 600.dp,
                aspect = 2.0f,
                intrinsicWidth = 0.dp,
                intrinsicHeight = 0.dp,
            )
        assertEquals(1000.dp, w1)
        assertEquals(500.dp, h1)

        val (w2, h2) =
            calculateFittedDimensions(
                availableW = 1000.dp,
                availableH = 600.dp,
                aspect = 2.0f,
                intrinsicWidth = (-50).dp,
                intrinsicHeight = (-50).dp,
            )
        assertEquals(1000.dp, w2)
        assertEquals(500.dp, h2)
    }

    @Test
    fun `non-positive or non-finite max upscale factor safely falls back to available bounds`() {
        val (w1, h1) =
            calculateFittedDimensions(
                availableW = 1000.dp,
                availableH = 600.dp,
                aspect = 2.0f,
                intrinsicWidth = 300.dp,
                intrinsicHeight = 150.dp,
                maxUpscaleFactor = 0f,
            )
        assertEquals(1000.dp, w1)
        assertEquals(500.dp, h1)

        val (w2, h2) =
            calculateFittedDimensions(
                availableW = 1000.dp,
                availableH = 600.dp,
                aspect = 2.0f,
                intrinsicWidth = 300.dp,
                intrinsicHeight = 150.dp,
                maxUpscaleFactor = Float.NaN,
            )
        assertEquals(1000.dp, w2)
        assertEquals(500.dp, h2)
    }
}
