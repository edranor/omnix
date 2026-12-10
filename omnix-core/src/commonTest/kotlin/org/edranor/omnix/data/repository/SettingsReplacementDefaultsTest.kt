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

package org.edranor.omnix.data.repository

import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.valuation.domain.PartialReplacementOverrides
import org.edranor.omnix.feature.valuation.domain.ReplacementDefaults
import org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsReplacementDefaultsTest {
    private class InMemoryDatabaseSettingsRepository : DatabaseSettingsRepository {
        private val store = MutableStateFlow<Map<String, String>>(emptyMap())
        var getAllSettingsCalls: Int = 0
        var getSettingCalls: Int = 0

        override fun getSetting(
            key: String,
            defaultValue: String?,
        ): String? {
            getSettingCalls++
            return store.value[key] ?: defaultValue
        }

        override fun getAllSettings(): Map<String, String> {
            getAllSettingsCalls++
            return store.value
        }

        override fun getAllSettingsFlow(): Flow<Map<String, String>> = store

        override fun getSettingFlow(
            key: String,
            defaultValue: String?,
        ): Flow<String?> = store.map { it[key] ?: defaultValue }

        override fun upsertSetting(
            key: String,
            value: String,
        ) {
            store.value = store.value + (key to value)
        }

        override fun deleteSetting(key: String) {
            store.value = store.value - key
        }
    }

    @Test
    fun replacementDefaultsUseDatabaseOverridesWithAppWideFallback() {
        val appSettings = SettingsRepository(MapSettings())
        val stampsDb = InMemoryDatabaseSettingsRepository()
        val coinsDb = InMemoryDatabaseSettingsRepository()

        // Without DB overrides or custom app defaults, resolves to built-in defaults
        assertEquals(
            SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER,
            ReplacementValuationSettings.resolveMultiplier(stampsDb, appSettings),
            0.0001,
        )
        assertEquals(
            SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR,
            ReplacementValuationSettings.resolveFloor(stampsDb, appSettings),
            0.0001,
        )
        assertFalse(ReplacementValuationSettings.hasDatabaseOverrides(stampsDb))

        // Update app-wide fallback defaults
        appSettings.updateReplacementValueMultiplier(1.75)
        appSettings.updateReplacementValueFloor(0.08)
        assertEquals(1.75, ReplacementValuationSettings.resolveMultiplier(stampsDb, appSettings), 0.0001)
        assertEquals(0.08, ReplacementValuationSettings.resolveFloor(stampsDb, appSettings), 0.0001)
        assertEquals(1.75, ReplacementValuationSettings.resolveMultiplier(coinsDb, appSettings), 0.0001)
        assertEquals(0.08, ReplacementValuationSettings.resolveFloor(coinsDb, appSettings), 0.0001)

        // Save per-DB overrides inside stampsDb; coinsDb still inherits app-wide defaults
        ReplacementValuationSettings.saveDatabaseOverrides(stampsDb, multiplier = 2.0, floor = 0.05)
        assertTrue(ReplacementValuationSettings.hasDatabaseOverrides(stampsDb))
        assertFalse(ReplacementValuationSettings.hasDatabaseOverrides(coinsDb))
        assertEquals(2.0, ReplacementValuationSettings.resolveMultiplier(stampsDb, appSettings), 0.0001)
        assertEquals(0.05, ReplacementValuationSettings.resolveFloor(stampsDb, appSettings), 0.0001)
        assertEquals(1.75, ReplacementValuationSettings.resolveMultiplier(coinsDb, appSettings), 0.0001)
        assertEquals(0.08, ReplacementValuationSettings.resolveFloor(coinsDb, appSettings), 0.0001)

        // Clearing stampsDb overrides reverts it to the app-wide defaults
        ReplacementValuationSettings.clearDatabaseOverrides(stampsDb)
        assertFalse(ReplacementValuationSettings.hasDatabaseOverrides(stampsDb))
        assertEquals(1.75, ReplacementValuationSettings.resolveMultiplier(stampsDb, appSettings), 0.0001)
        assertEquals(0.08, ReplacementValuationSettings.resolveFloor(stampsDb, appSettings), 0.0001)

        // Resetting app-wide defaults reverts to built-in constants
        appSettings.resetReplacementValueDefaults()
        assertEquals(
            SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER,
            ReplacementValuationSettings.resolveMultiplier(stampsDb, appSettings),
            0.0001,
        )
        assertEquals(
            SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR,
            ReplacementValuationSettings.resolveFloor(stampsDb, appSettings),
            0.0001,
        )
    }

    @Test
    fun invalidOrNegativeDatabaseValuesFallBackToAppDefault() {
        val appSettings = SettingsRepository(MapSettings())
        appSettings.updateReplacementValueMultiplier(1.6)
        appSettings.updateReplacementValueFloor(0.12)

        val db = InMemoryDatabaseSettingsRepository()
        db.upsertSetting(ReplacementValuationSettings.KEY_MULTIPLIER, "-2.0")
        db.upsertSetting(ReplacementValuationSettings.KEY_FLOOR, "not-a-number")

        assertFalse(ReplacementValuationSettings.hasDatabaseOverrides(db))
        assertEquals(1.6, ReplacementValuationSettings.resolveMultiplier(db, appSettings), 0.0001)
        assertEquals(0.12, ReplacementValuationSettings.resolveFloor(db, appSettings), 0.0001)
    }

    @Test
    fun categoryOverridesTakePrecedenceOverDatabaseAndAppDefaults() {
        val appSettings = SettingsRepository(MapSettings())
        appSettings.updateReplacementValueMultiplier(1.5)
        appSettings.updateReplacementValueFloor(0.10)

        val db = InMemoryDatabaseSettingsRepository()
        ReplacementValuationSettings.saveDatabaseOverrides(db, multiplier = 1.8, floor = 0.20)
        ReplacementValuationSettings.saveCategoryOverrides(db, categoryId = "cat_stamps", multiplier = 2.0, floor = 0.05)
        ReplacementValuationSettings.saveCategoryOverrides(db, categoryId = "cat_coins", multiplier = 1.2, floor = 0.50)

        // Stamps uses its category override
        assertEquals(2.0, ReplacementValuationSettings.resolveMultiplier(db, appSettings, "cat_stamps"), 0.0001)
        assertEquals(0.05, ReplacementValuationSettings.resolveFloor(db, appSettings, "cat_stamps"), 0.0001)

        // Coins uses its category override
        assertEquals(1.2, ReplacementValuationSettings.resolveMultiplier(db, appSettings, "cat_coins"), 0.0001)
        assertEquals(0.50, ReplacementValuationSettings.resolveFloor(db, appSettings, "cat_coins"), 0.0001)

        // Banknotes (no override) inherits the DB-wide default
        assertEquals(1.8, ReplacementValuationSettings.resolveMultiplier(db, appSettings, "cat_notes"), 0.0001)
        assertEquals(0.20, ReplacementValuationSettings.resolveFloor(db, appSettings, "cat_notes"), 0.0001)

        // extractCategoryOverrides returns both categories cleanly
        val extracted =
            ReplacementValuationSettings.extractCategoryOverrides(
                allDatabaseSettings = db.getAllSettings(),
                fallbackDefaults = ReplacementDefaults(1.8, 0.20),
            )
        assertEquals(ReplacementDefaults(2.0, 0.05), extracted["cat_stamps"])
        assertEquals(ReplacementDefaults(1.2, 0.50), extracted["cat_coins"])
        assertEquals(2, extracted.size)

        // Clearing stamps override reverts only stamps to the DB-wide default
        ReplacementValuationSettings.clearCategoryOverrides(db, "cat_stamps")
        assertEquals(1.8, ReplacementValuationSettings.resolveMultiplier(db, appSettings, "cat_stamps"), 0.0001)
        assertEquals(0.20, ReplacementValuationSettings.resolveFloor(db, appSettings, "cat_stamps"), 0.0001)
        assertEquals(1.2, ReplacementValuationSettings.resolveMultiplier(db, appSettings, "cat_coins"), 0.0001)
    }

    @Test
    fun loadSnapshotPerformsSingleDatabaseReadAndResolvesAllCategories() {
        val appSettings = SettingsRepository(MapSettings())
        appSettings.updateReplacementValueMultiplier(1.5)
        appSettings.updateReplacementValueFloor(0.10)

        val db = InMemoryDatabaseSettingsRepository()
        ReplacementValuationSettings.saveDatabaseOverrides(db, multiplier = 1.6, floor = 0.15)
        ReplacementValuationSettings.saveCategoryOverrides(db, categoryId = "cat_stamps", multiplier = 2.0, floor = 0.05)
        ReplacementValuationSettings.saveCategoryOverrides(db, categoryId = "cat_notes", multiplier = 1.4, floor = 0.50)

        db.getAllSettingsCalls = 0
        db.getSettingCalls = 0

        val snapshot = ReplacementValuationSettings.load(db, appSettings)

        // Single bulk read, zero per-key queries
        assertEquals(1, db.getAllSettingsCalls)
        assertEquals(0, db.getSettingCalls)
        assertTrue(snapshot.hasDatabaseOverride)
        assertEquals(ReplacementDefaults(1.6, 0.15), snapshot.databaseDefault)
        assertEquals(ReplacementDefaults(1.5, 0.10), snapshot.appDefault)
        assertEquals(ReplacementDefaults(2.0, 0.05), snapshot.effectiveFor("cat_stamps"))
        assertEquals(ReplacementDefaults(1.4, 0.50), snapshot.effectiveFor("cat_notes"))
        assertEquals(ReplacementDefaults(1.6, 0.15), snapshot.effectiveFor("cat_other"))
        assertEquals(ReplacementDefaults(1.6, 0.15), snapshot.effectiveFor(null))
    }

    @Test
    fun partialCategoryOverrideInheritsUnsetFieldDynamicallyFromDbDefault() {
        val appSettings = SettingsRepository(MapSettings())
        val db = InMemoryDatabaseSettingsRepository()

        ReplacementValuationSettings.saveDatabaseOverrides(db, multiplier = 1.5, floor = 0.25)
        // Override ONLY the floor for stamps; leave multiplier null (inheriting)
        ReplacementValuationSettings.saveCategoryOverrides(db, categoryId = "cat_stamps", multiplier = null, floor = 0.05)

        val snap1 = ReplacementValuationSettings.load(db, appSettings)
        assertEquals(PartialReplacementOverrides(multiplier = null, floor = 0.05), snap1.rawCategoryOverrides["cat_stamps"])
        assertEquals(ReplacementDefaults(1.5, 0.05), snap1.effectiveFor("cat_stamps"))

        // Updating DB default multiplier to 1.9 dynamically updates stamps' effective multiplier while keeping its 0.05 floor
        ReplacementValuationSettings.saveDatabaseOverrides(db, multiplier = 1.9, floor = 0.25)
        val snap2 = ReplacementValuationSettings.load(db, appSettings)
        assertEquals(PartialReplacementOverrides(multiplier = null, floor = 0.05), snap2.rawCategoryOverrides["cat_stamps"])
        assertEquals(ReplacementDefaults(1.9, 0.05), snap2.effectiveFor("cat_stamps"))

        // Clearing both fields deletes the category override completely
        ReplacementValuationSettings.saveCategoryOverrides(db, categoryId = "cat_stamps", multiplier = null, floor = null)
        val snap3 = ReplacementValuationSettings.load(db, appSettings)
        assertFalse("cat_stamps" in snap3.rawCategoryOverrides)
        assertEquals(ReplacementDefaults(1.9, 0.25), snap3.effectiveFor("cat_stamps"))

        // deriveFromResale respects both multiplier and floor
        val stampDefaults = ReplacementDefaults(multiplier = 2.0, floor = 0.05)
        assertEquals(0.05, stampDefaults.deriveFromResale(0.01), 0.0001)
        assertEquals(1.00, stampDefaults.deriveFromResale(0.50), 0.0001)
    }

    @Test
    fun catalogBaselineToggleAndPercentResolveAcrossAppDbAndCategoryHierarchy() {
        val appSettings = SettingsRepository(MapSettings())
        val db = InMemoryDatabaseSettingsRepository()

        // App-wide defaults
        appSettings.updateReplacementUseCatalogBaseline(true)
        appSettings.updateReplacementCatalogPercent(50.0)
        val snapApp = ReplacementValuationSettings.load(db, appSettings)
        assertEquals(true, snapApp.databaseDefault.useCatalogBaseline)
        assertEquals(50.0, snapApp.databaseDefault.catalogPercent, 0.0001)

        // DB-wide override (30% of catalog)
        ReplacementValuationSettings.saveDatabaseOverrides(
            db,
            multiplier = 1.5,
            floor = 0.10,
            useCatalogBaseline = true,
            catalogPercent = 30.0,
        )
        val snapDb = ReplacementValuationSettings.load(db, appSettings)
        assertEquals(true, snapDb.databaseDefault.useCatalogBaseline)
        assertEquals(30.0, snapDb.databaseDefault.catalogPercent, 0.0001)

        // Category override: coins disable catalog baseline (Resale × Multiplier only)
        ReplacementValuationSettings.saveCategoryOverrides(
            db,
            categoryId = "cat_coins",
            multiplier = null,
            floor = null,
            useCatalogBaseline = false,
            catalogPercent = null,
        )
        // Category override: stamps use 25% of catalog while inheriting multiplier/floor
        ReplacementValuationSettings.saveCategoryOverrides(
            db,
            categoryId = "cat_stamps",
            multiplier = null,
            floor = null,
            useCatalogBaseline = true,
            catalogPercent = 25.0,
        )
        val snapCat = ReplacementValuationSettings.load(db, appSettings)
        assertEquals(false, snapCat.effectiveFor("cat_coins").useCatalogBaseline)
        assertEquals(30.0, snapCat.effectiveFor("cat_coins").catalogPercent, 0.0001)
        assertEquals(true, snapCat.effectiveFor("cat_stamps").useCatalogBaseline)
        assertEquals(25.0, snapCat.effectiveFor("cat_stamps").catalogPercent, 0.0001)

        // Resetting app defaults restores built-in 100% / true
        appSettings.resetReplacementValueDefaults()
        assertEquals(SettingsRepository.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE, appSettings.replacementUseCatalogBaseline.value)
        assertEquals(SettingsRepository.DEFAULT_REPLACEMENT_CATALOG_PERCENT, appSettings.replacementCatalogPercent.value, 0.0001)
    }

    @Test
    fun catalogFloorToggleAndRoundingStepResolveAcrossAppDbAndCategoryHierarchy() {
        val appSettings = SettingsRepository(MapSettings())
        val db = InMemoryDatabaseSettingsRepository()

        // Built-in defaults
        assertEquals(true, appSettings.replacementApplyFloorToCatalogBaseline.value)
        assertEquals(0.05, appSettings.valuationRoundingStep.value, 0.0001)

        // Update app-wide defaults
        appSettings.updateReplacementApplyFloorToCatalogBaseline(false)
        appSettings.updateValuationRoundingStep(0.10)
        val snapApp = ReplacementValuationSettings.load(db, appSettings)
        assertEquals(false, snapApp.databaseDefault.applyFloorToCatalogBaseline)
        assertEquals(0.10, snapApp.databaseDefault.roundingStep, 0.0001)

        // DB-wide override
        ReplacementValuationSettings.saveDatabaseOverrides(
            db,
            multiplier = 1.5,
            floor = 0.10,
            useCatalogBaseline = true,
            catalogPercent = 30.0,
            applyFloorToCatalogBaseline = true,
            roundingStep = 0.05,
        )
        val snapDb = ReplacementValuationSettings.load(db, appSettings)
        assertEquals(true, snapDb.databaseDefault.applyFloorToCatalogBaseline)
        assertEquals(0.05, snapDb.databaseDefault.roundingStep, 0.0001)

        // Per-category override: coins use exact 0.01 rounding and no catalog floor
        ReplacementValuationSettings.saveCategoryOverrides(
            db,
            categoryId = "cat_coins",
            multiplier = null,
            floor = null,
            applyFloorToCatalogBaseline = false,
            roundingStep = 0.01,
        )
        val snapCat = ReplacementValuationSettings.load(db, appSettings)
        assertEquals(false, snapCat.effectiveFor("cat_coins").applyFloorToCatalogBaseline)
        assertEquals(0.01, snapCat.effectiveFor("cat_coins").roundingStep, 0.0001)
        assertEquals(true, snapCat.effectiveFor("cat_other").applyFloorToCatalogBaseline)
        assertEquals(0.05, snapCat.effectiveFor("cat_other").roundingStep, 0.0001)

        // Resetting app defaults restores built-in values
        appSettings.resetReplacementValueDefaults()
        assertEquals(
            SettingsRepository.DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG,
            appSettings.replacementApplyFloorToCatalogBaseline.value,
        )
        assertEquals(
            SettingsRepository.DEFAULT_VALUATION_ROUNDING_STEP,
            appSettings.valuationRoundingStep.value,
            0.0001,
        )
    }

    @Test
    fun keyItemThresholdPersistsAcrossAppDatabaseAndCategoryHierarchy() {
        val appSettings = SettingsRepository(MapSettings())
        val db = InMemoryDatabaseSettingsRepository()

        // Built-in default is 5.00
        assertEquals(SettingsRepository.DEFAULT_KEY_ITEM_THRESHOLD, appSettings.keyItemThreshold.value, 0.0001)
        assertEquals(
            ReplacementValuationSettings.DEFAULT_KEY_ITEM_THRESHOLD,
            ReplacementValuationSettings.load(db, appSettings).databaseDefault.keyItemThreshold,
            0.0001,
        )

        // App-wide update flows into databases without overrides
        appSettings.updateKeyItemThreshold(10.0)
        assertEquals(10.0, ReplacementValuationSettings.load(db, appSettings).databaseDefault.keyItemThreshold, 0.0001)

        // Database-wide override takes precedence over app-wide default (including 0.0 to disable)
        ReplacementValuationSettings.saveDatabaseOverrides(
            db,
            multiplier = 1.5,
            floor = 0.10,
            keyItemThreshold = 0.0,
        )
        val snapDb = ReplacementValuationSettings.load(db, appSettings)
        assertTrue(snapDb.hasDatabaseOverride)
        assertEquals(0.0, snapDb.databaseDefault.keyItemThreshold, 0.0001)

        // Per-category override takes precedence over database default
        ReplacementValuationSettings.saveCategoryOverrides(
            db,
            categoryId = "cat_stamps",
            multiplier = null,
            floor = null,
            keyItemThreshold = 2.50,
        )
        val snapCat = ReplacementValuationSettings.load(db, appSettings)
        assertEquals(2.50, snapCat.effectiveFor("cat_stamps").keyItemThreshold, 0.0001)
        assertEquals(0.0, snapCat.effectiveFor("cat_coins").keyItemThreshold, 0.0001)

        // Clearing DB override and resetting app defaults restores built-in 5.00
        ReplacementValuationSettings.clearCategoryOverrides(db, "cat_stamps")
        ReplacementValuationSettings.clearDatabaseOverrides(db)
        appSettings.resetReplacementValueDefaults()
        assertEquals(
            SettingsRepository.DEFAULT_KEY_ITEM_THRESHOLD,
            ReplacementValuationSettings.load(db, appSettings).databaseDefault.keyItemThreshold,
            0.0001,
        )
    }
}
