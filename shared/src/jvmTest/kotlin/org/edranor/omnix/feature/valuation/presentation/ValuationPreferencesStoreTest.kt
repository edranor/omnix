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

package org.edranor.omnix.feature.valuation.presentation

import com.russhwolf.settings.MapSettings
import org.edranor.omnix.data.repository.SettingsRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ValuationPreferencesStoreTest {
    @Test
    fun resolveWorkflowDirectory_prefersOverrideThenDefaultImportThenFallback() {
        assertEquals(
            "/home/user/Downloads",
            ValuationPreferencesStore.resolveWorkflowDirectory(
                overridePath = "  /home/user/Downloads  ",
                defaultImportPath = "/data/imports",
                fallbackDir = "/fallback",
            ),
        )
        assertEquals(
            "/data/imports",
            ValuationPreferencesStore.resolveWorkflowDirectory(
                overridePath = "   ",
                defaultImportPath = " /data/imports ",
                fallbackDir = "/fallback",
            ),
        )
        assertEquals(
            "/fallback",
            ValuationPreferencesStore.resolveWorkflowDirectory(
                overridePath = null,
                defaultImportPath = "",
                fallbackDir = "/fallback",
            ),
        )
    }

    @Test
    fun gettingStartedDismissed_roundTripsThroughSettingsRepository() {
        val repo = SettingsRepository(MapSettings())
        assertFalse(ValuationPreferencesStore.isGettingStartedDismissed(repo))

        ValuationPreferencesStore.setGettingStartedDismissed(repo, true)
        assertTrue(ValuationPreferencesStore.isGettingStartedDismissed(repo))

        ValuationPreferencesStore.setGettingStartedDismissed(repo, false)
        assertFalse(ValuationPreferencesStore.isGettingStartedDismissed(repo))
    }
}
