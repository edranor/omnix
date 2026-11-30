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

package org.edranor.omnix.core.logging

import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OmnixLoggerTest {
    private var originalEnabled: Boolean = true
    private var originalMinLevel: OmnixLogger.Level = OmnixLogger.Level.INFO

    @Before
    fun setUp() {
        originalEnabled = OmnixLogger.isEnabled
        originalMinLevel = OmnixLogger.minLevel
    }

    @After
    fun tearDown() {
        OmnixLogger.isEnabled = originalEnabled
        OmnixLogger.minLevel = originalMinLevel
    }

    @Test
    fun testLevelHierarchy() {
        assertTrue(OmnixLogger.Level.DEBUG.ordinal < OmnixLogger.Level.INFO.ordinal)
        assertTrue(OmnixLogger.Level.INFO.ordinal < OmnixLogger.Level.WARN.ordinal)
        assertTrue(OmnixLogger.Level.WARN.ordinal < OmnixLogger.Level.ERROR.ordinal)
    }

    @Test
    fun testLoggingDisabledDoesNotThrow() {
        OmnixLogger.isEnabled = false
        OmnixLogger.d("Tag", "debug message")
        OmnixLogger.i("Tag", "info message")
        OmnixLogger.w("Tag", "warn message", RuntimeException("test"))
        OmnixLogger.e("Tag", "error message", IllegalStateException("test"))
        assertFalse(OmnixLogger.isEnabled)
    }

    @Test
    fun testMinLevelFilterConfiguration() {
        OmnixLogger.minLevel = OmnixLogger.Level.ERROR
        assertEquals(OmnixLogger.Level.ERROR, OmnixLogger.minLevel)
        // Ensure log calls do not throw regardless of level
        OmnixLogger.d("Tag", "should be filtered")
        OmnixLogger.i("Tag", "should be filtered")
        OmnixLogger.w("Tag", "should be filtered")
        OmnixLogger.e("Tag", "should be logged")
    }
}
