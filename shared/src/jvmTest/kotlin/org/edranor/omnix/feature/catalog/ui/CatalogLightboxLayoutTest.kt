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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

class CatalogLightboxLayoutTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testColumnWithWrapContentAndDynamicFittedDimensions_lowResolutionWraps() {
        var calculatedWidth by mutableStateOf<Dp?>(null)

        composeTestRule.setContent {
            Box(Modifier.fillMaxSize()) {
                val contentWidth = calculatedWidth?.let { (it + 32.dp).coerceIn(360.dp, 850.dp) }
                val dialogModifier =
                    if (contentWidth != null) {
                        Modifier.width(contentWidth)
                    } else {
                        Modifier.widthIn(min = 360.dp, max = 850.dp).wrapContentWidth()
                    }

                Surface(
                    modifier =
                        Modifier
                            .testTag("surface")
                            .padding(24.dp)
                            .then(dialogModifier)
                            .wrapContentHeight(),
                ) {
                    Column(
                        modifier =
                            Modifier
                                .testTag("column")
                                .then(dialogModifier),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .testTag("topNav")
                                    .fillMaxWidth()
                                    .height(40.dp),
                        )
                        val pagerState = androidx.compose.foundation.pager.rememberPagerState(pageCount = { 1 })
                        androidx.compose.foundation.pager.HorizontalPager(
                            state = pagerState,
                            modifier =
                                Modifier
                                    .testTag("pager")
                                    .fillMaxWidth(),
                        ) {
                            val simulatedImageW = 450.dp
                            LaunchedEffect(simulatedImageW) {
                                calculatedWidth = simulatedImageW
                            }
                            Box(
                                modifier =
                                    Modifier
                                        .testTag("imageBox")
                                        .size(width = simulatedImageW, height = 250.dp),
                            )
                        }
                    }
                }
            }
        }

        composeTestRule.waitForIdle()

        val surfaceBounds = composeTestRule.onNodeWithTag("surface").getUnclippedBoundsInRoot()
        val columnBounds = composeTestRule.onNodeWithTag("column").getUnclippedBoundsInRoot()
        val topNavBounds = composeTestRule.onNodeWithTag("topNav").getUnclippedBoundsInRoot()
        val pagerBounds = composeTestRule.onNodeWithTag("pager").getUnclippedBoundsInRoot()
        val imageBounds = composeTestRule.onNodeWithTag("imageBox").getUnclippedBoundsInRoot()

        assertEquals(482.dp, columnBounds.right - columnBounds.left)
        assertEquals(482.dp, topNavBounds.right - topNavBounds.left)
        assertEquals(482.dp, pagerBounds.right - pagerBounds.left)
        assertEquals(450.dp, imageBounds.right - imageBounds.left)
        assertEquals(530.dp, surfaceBounds.right - surfaceBounds.left)
    }

    @Test
    fun testColumnWithWrapContentAndDynamicFittedDimensions_largeImageClampedToMax() {
        var calculatedWidth by mutableStateOf<Dp?>(null)

        composeTestRule.setContent {
            Box(Modifier.fillMaxSize()) {
                val contentWidth = calculatedWidth?.let { (it + 32.dp).coerceIn(360.dp, 850.dp) }
                val dialogModifier =
                    if (contentWidth != null) {
                        Modifier.width(contentWidth)
                    } else {
                        Modifier.widthIn(min = 360.dp, max = 850.dp).wrapContentWidth()
                    }

                Surface(
                    modifier =
                        Modifier
                            .testTag("surface")
                            .padding(24.dp)
                            .then(dialogModifier)
                            .wrapContentHeight(),
                ) {
                    Column(
                        modifier =
                            Modifier
                                .testTag("column")
                                .then(dialogModifier),
                    ) {
                        val simulatedImageW = 1000.dp
                        LaunchedEffect(simulatedImageW) {
                            calculatedWidth = simulatedImageW
                        }
                        Box(
                            modifier =
                                Modifier
                                    .testTag("imageBox")
                                    .size(width = simulatedImageW, height = 500.dp),
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()

        val columnBounds = composeTestRule.onNodeWithTag("column").getUnclippedBoundsInRoot()
        assertEquals(850.dp, columnBounds.right - columnBounds.left)
    }

    @Test
    fun testColumnWithWrapContentAndDynamicFittedDimensions_narrowImageClampedToMin() {
        var calculatedWidth by mutableStateOf<Dp?>(null)

        composeTestRule.setContent {
            Box(Modifier.fillMaxSize()) {
                val contentWidth = calculatedWidth?.let { (it + 32.dp).coerceIn(360.dp, 850.dp) }
                val dialogModifier =
                    if (contentWidth != null) {
                        Modifier.width(contentWidth)
                    } else {
                        Modifier.widthIn(min = 360.dp, max = 850.dp).wrapContentWidth()
                    }

                Surface(
                    modifier =
                        Modifier
                            .testTag("surface")
                            .padding(24.dp)
                            .then(dialogModifier)
                            .wrapContentHeight(),
                ) {
                    Column(
                        modifier =
                            Modifier
                                .testTag("column")
                                .then(dialogModifier),
                    ) {
                        val simulatedImageW = 200.dp
                        LaunchedEffect(simulatedImageW) {
                            calculatedWidth = simulatedImageW
                        }
                        Box(
                            modifier =
                                Modifier
                                    .testTag("imageBox")
                                    .size(width = simulatedImageW, height = 300.dp),
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()

        val columnBounds = composeTestRule.onNodeWithTag("column").getUnclippedBoundsInRoot()
        assertEquals(360.dp, columnBounds.right - columnBounds.left)
    }
}
