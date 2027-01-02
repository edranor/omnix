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

package org.edranor.omnix

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import kotlinx.coroutines.flow.MutableStateFlow
import omnix.shared.generated.resources.Res
import omnix.shared.generated.resources.back
import org.edranor.omnix.feature.settings.presentation.SettingsViewState
import org.edranor.omnix.ui.navigation.NavigationShortcutsMode
import org.jetbrains.compose.resources.stringResource
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class AppComposeHelpersTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun collectAppShellSettings_ignoresUnrelatedSettingsChanges() {
        val settingsFlow = MutableStateFlow(SettingsViewState())
        var compositionCount = 0
        var latestSettings: AppShellSettings? = null

        composeRule.setContent {
            val settings by collectAppShellSettings(settingsFlow)
            compositionCount++
            latestSettings = settings
            Text("${settings.fontScaleMultiplier}-${settings.navigationShortcutsMode}")
        }

        composeRule.waitForIdle()
        assertEquals(1, compositionCount)

        // Mutate unrelated fields — should NOT trigger recomposition.
        settingsFlow.value =
            settingsFlow.value.copy(
                defaultCurrency = "EUR",
                apiServerPort = 9999,
                isMigrating = true,
            )
        composeRule.waitForIdle()
        assertEquals(1, compositionCount)

        // Mutate fontScaleMultiplier — SHOULD trigger recomposition.
        settingsFlow.value = settingsFlow.value.copy(fontScaleMultiplier = 1.25f)
        composeRule.waitForIdle()
        assertEquals(2, compositionCount)
        assertEquals(1.25f, latestSettings?.fontScaleMultiplier)

        // Mutate navigationShortcutsMode — SHOULD trigger recomposition.
        settingsFlow.value =
            settingsFlow.value.copy(navigationShortcutsMode = NavigationShortcutsMode.DISABLED)
        composeRule.waitForIdle()
        assertEquals(3, compositionCount)
        assertEquals(NavigationShortcutsMode.DISABLED, latestSettings?.navigationShortcutsMode)
    }

    @Test
    fun registerBundledResourcesOnce_runsOnlyOnceAcrossRecompositions() {
        var registerCount = 0
        var trigger by mutableIntStateOf(0)

        composeRule.setContent {
            RegisterBundledResourcesOnce(register = { registerCount++ })
            Text("tick=$trigger")
        }

        composeRule.waitForIdle()
        assertEquals(1, registerCount)

        trigger = 1
        composeRule.waitForIdle()
        trigger = 2
        composeRule.waitForIdle()
        assertEquals(1, registerCount)
    }

    @Test
    fun ensureViewModelStoreOwner_doesNotAllocateFallbackWhenOwnerPresent() {
        val existingStore = ViewModelStore()
        val existingOwner =
            object : ViewModelStoreOwner {
                override val viewModelStore: ViewModelStore = existingStore
            }
        var fallbackAllocations = 0
        var observedOwner: ViewModelStoreOwner? = null

        composeRule.setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides existingOwner) {
                EnsureViewModelStoreOwner(
                    createFallbackStore = {
                        fallbackAllocations++
                        ViewModelStore()
                    },
                ) {
                    observedOwner = LocalViewModelStoreOwner.current
                }
            }
        }

        composeRule.waitForIdle()
        assertEquals(0, fallbackAllocations)
        assertSame(existingOwner, observedOwner)
        existingStore.clear()
    }

    private class TrackingViewModel(
        private val onClearedCallback: () -> Unit,
    ) : ViewModel() {
        override fun onCleared() {
            onClearedCallback()
        }
    }

    @Test
    fun ensureViewModelStoreOwner_allocatesAndClearsFallbackWhenMissing() {
        var fallbackAllocations = 0
        var cleared = false
        var showContent by mutableStateOf(true)
        var observedOwner: ViewModelStoreOwner? = null

        composeRule.setContent {
            if (showContent) {
                EnsureViewModelStoreOwner(
                    existingOwner = null,
                    createFallbackStore = {
                        fallbackAllocations++
                        ViewModelStore()
                    },
                ) {
                    val owner = LocalViewModelStoreOwner.current
                    observedOwner = owner
                    if (owner != null) {
                        ViewModelProvider.create(
                            owner = owner,
                            factory =
                                object : ViewModelProvider.Factory {
                                    @Suppress("UNCHECKED_CAST")
                                    override fun <T : ViewModel> create(
                                        modelClass: kotlin.reflect.KClass<T>,
                                        extras: androidx.lifecycle.viewmodel.CreationExtras,
                                    ): T = TrackingViewModel { cleared = true } as T
                                },
                        )[TrackingViewModel::class]
                    }
                }
            }
        }

        composeRule.waitForIdle()
        assertEquals(1, fallbackAllocations)
        assertNotNull(observedOwner)
        assertEquals(false, cleared)

        showContent = false
        composeRule.waitForIdle()
        assertTrue(cleared)
    }

    @Test
    fun backStringResource_resolvesToBack() {
        var resolvedLabel: String? = null

        composeRule.setContent {
            resolvedLabel = stringResource(Res.string.back)
        }

        composeRule.waitForIdle()
        assertEquals("Back", resolvedLabel)
    }
}
