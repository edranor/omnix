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

package org.edranor.omnix.feature.valuation.domain

import org.edranor.omnix.domain.repository.DatabaseSettingsRepository
import org.edranor.omnix.domain.repository.SettingsRepository

/**
 * Effective multiplier and minimum retail floor used when deriving replacement/insurance value
 * from an item's estimated resale value: `max(resale * multiplier, floor)`.
 */
data class ReplacementDefaults(
    val multiplier: Double,
    val floor: Double,
) {
    /** Derives replacement/insurance value from [resaleValue]: `max(resaleValue * multiplier, floor)`. */
    fun deriveFromResale(resaleValue: Double): Double = maxOf(resaleValue * multiplier, floor)
}

/**
 * Raw per-category override values stored in `system_settings`. Either field may be `null` to
 * inherit that component from the database/app default while overriding only the other.
 */
data class PartialReplacementOverrides(
    val multiplier: Double? = null,
    val floor: Double? = null,
) {
    val isEmpty: Boolean get() = multiplier == null && floor == null
}

/**
 * Preloaded snapshot of replacement/insurance valuation defaults for a database, avoiding repeated
 * per-item SQLite queries during portfolio summaries and report generation.
 */
data class ResolvedReplacementSettings(
    val databaseDefault: ReplacementDefaults,
    val appDefault: ReplacementDefaults,
    val hasDatabaseOverride: Boolean,
    val categoryOverrides: Map<String, ReplacementDefaults> = emptyMap(),
    val rawCategoryOverrides: Map<String, PartialReplacementOverrides> = emptyMap(),
) {
    /** Resolves effective defaults for [categoryId], falling back to [databaseDefault]. */
    fun effectiveFor(categoryId: String? = null): ReplacementDefaults {
        val cleanId = categoryId?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanId != null) {
            categoryOverrides[cleanId]?.let { return it }
        }
        return databaseDefault
    }
}

/**
 * Resolves and persists per-category and per-database replacement/insurance valuation defaults
 * in the SQLite `system_settings` table via [DatabaseSettingsRepository], falling back to
 * app-wide defaults in [SettingsRepository] and ultimately built-in constants.
 *
 * Resolution hierarchy:
 * 1. Category override in the active database (`<key>.category.<categoryId>`)
 * 2. Database-wide default in the active database (`<key>`)
 * 3. App-wide default in [SettingsRepository]
 * 4. Built-in constants (`1.5` / `0.10`)
 */
object ReplacementValuationSettings {
    const val KEY_MULTIPLIER = "valuation_replacement_multiplier"
    const val KEY_FLOOR = "valuation_replacement_floor"
    private const val CATEGORY_MULTIPLIER_PREFIX = "$KEY_MULTIPLIER.category."
    private const val CATEGORY_FLOOR_PREFIX = "$KEY_FLOOR.category."

    /** Returns the `system_settings` key for a category-specific multiplier override. */
    fun categoryMultiplierKey(categoryId: String): String = "$CATEGORY_MULTIPLIER_PREFIX${categoryId.trim()}"

    /** Returns the `system_settings` key for a category-specific floor override. */
    fun categoryFloorKey(categoryId: String): String = "$CATEGORY_FLOOR_PREFIX${categoryId.trim()}"

    /** Parses a non-negative double setting value, returning `null` if missing or invalid. */
    fun parseNonNegativeDouble(raw: String?): Double? = raw?.trim()?.toDoubleOrNull()?.takeIf { it >= 0.0 }

    /**
     * Resolves the full replacement settings snapshot (DB default, app default, and all per-category
     * overrides) from a preloaded `system_settings` map in a single pass.
     */
    fun resolveAll(
        allDatabaseSettings: Map<String, String>,
        appDefaultMultiplier: Double = SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER,
        appDefaultFloor: Double = SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR,
    ): ResolvedReplacementSettings {
        val dbMult = parseNonNegativeDouble(allDatabaseSettings[KEY_MULTIPLIER])
        val dbFloor = parseNonNegativeDouble(allDatabaseSettings[KEY_FLOOR])
        val appDefault = ReplacementDefaults(appDefaultMultiplier, appDefaultFloor)
        val dbDefault =
            ReplacementDefaults(
                multiplier = dbMult ?: appDefaultMultiplier,
                floor = dbFloor ?: appDefaultFloor,
            )
        val rawCategoryOverrides = extractRawCategoryOverrides(allDatabaseSettings)
        val categoryOverrides =
            rawCategoryOverrides.mapValues { (_, raw) ->
                ReplacementDefaults(
                    multiplier = raw.multiplier ?: dbDefault.multiplier,
                    floor = raw.floor ?: dbDefault.floor,
                )
            }
        return ResolvedReplacementSettings(
            databaseDefault = dbDefault,
            appDefault = appDefault,
            hasDatabaseOverride = dbMult != null || dbFloor != null,
            categoryOverrides = categoryOverrides,
            rawCategoryOverrides = rawCategoryOverrides,
        )
    }

    /**
     * Loads the full replacement settings snapshot with a single `getAllSettings()` database read.
     */
    fun load(
        databaseSettingsRepository: DatabaseSettingsRepository?,
        settingsRepository: SettingsRepository?,
    ): ResolvedReplacementSettings =
        resolveAll(
            allDatabaseSettings = databaseSettingsRepository?.getAllSettings().orEmpty(),
            appDefaultMultiplier =
                settingsRepository?.replacementValueMultiplier?.value
                    ?: SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER,
            appDefaultFloor =
                settingsRepository?.replacementValueFloor?.value
                    ?: SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR,
        )

    /**
     * Resolves the effective replacement multiplier using the full hierarchy:
     * Category override -> DB default -> App-wide default -> Built-in default.
     */
    fun resolveMultiplier(
        databaseSettingsRepository: DatabaseSettingsRepository?,
        settingsRepository: SettingsRepository?,
        categoryId: String? = null,
    ): Double {
        val catId = categoryId?.trim()?.takeIf { it.isNotEmpty() }
        if (catId != null) {
            val catVal = parseNonNegativeDouble(databaseSettingsRepository?.getSetting(categoryMultiplierKey(catId)))
            if (catVal != null) return catVal
        }
        val dbValue = parseNonNegativeDouble(databaseSettingsRepository?.getSetting(KEY_MULTIPLIER))
        if (dbValue != null) return dbValue
        return settingsRepository?.replacementValueMultiplier?.value
            ?: SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER
    }

    /**
     * Resolves the effective replacement minimum retail floor using the full hierarchy:
     * Category override -> DB default -> App-wide default -> Built-in default.
     */
    fun resolveFloor(
        databaseSettingsRepository: DatabaseSettingsRepository?,
        settingsRepository: SettingsRepository?,
        categoryId: String? = null,
    ): Double {
        val catId = categoryId?.trim()?.takeIf { it.isNotEmpty() }
        if (catId != null) {
            val catVal = parseNonNegativeDouble(databaseSettingsRepository?.getSetting(categoryFloorKey(catId)))
            if (catVal != null) return catVal
        }
        val dbValue = parseNonNegativeDouble(databaseSettingsRepository?.getSetting(KEY_FLOOR))
        if (dbValue != null) return dbValue
        return settingsRepository?.replacementValueFloor?.value
            ?: SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR
    }

    /**
     * Extracts raw per-category overrides from a full `system_settings` key-value map, preserving
     * `null` for any half that is unset so callers know which fields inherit from the DB default.
     */
    fun extractRawCategoryOverrides(allDatabaseSettings: Map<String, String>): Map<String, PartialReplacementOverrides> {
        val multByCat = mutableMapOf<String, Double>()
        val floorByCat = mutableMapOf<String, Double>()
        for ((key, rawValue) in allDatabaseSettings) {
            when {
                key.startsWith(CATEGORY_MULTIPLIER_PREFIX) -> {
                    val catId = key.removePrefix(CATEGORY_MULTIPLIER_PREFIX).trim()
                    val parsed = parseNonNegativeDouble(rawValue)
                    if (catId.isNotEmpty() && parsed != null) multByCat[catId] = parsed
                }
                key.startsWith(CATEGORY_FLOOR_PREFIX) -> {
                    val catId = key.removePrefix(CATEGORY_FLOOR_PREFIX).trim()
                    val parsed = parseNonNegativeDouble(rawValue)
                    if (catId.isNotEmpty() && parsed != null) floorByCat[catId] = parsed
                }
            }
        }
        val allCatIds = multByCat.keys + floorByCat.keys
        return allCatIds.associateWith { catId ->
            PartialReplacementOverrides(
                multiplier = multByCat[catId],
                floor = floorByCat[catId],
            )
        }
    }

    /**
     * Extracts all valid per-category overrides from a full `system_settings` key-value map,
     * filling any missing half of a pair with [fallbackDefaults].
     */
    fun extractCategoryOverrides(
        allDatabaseSettings: Map<String, String>,
        fallbackDefaults: ReplacementDefaults,
    ): Map<String, ReplacementDefaults> =
        extractRawCategoryOverrides(allDatabaseSettings).mapValues { (_, raw) ->
            ReplacementDefaults(
                multiplier = raw.multiplier ?: fallbackDefaults.multiplier,
                floor = raw.floor ?: fallbackDefaults.floor,
            )
        }

    /** Saves database-wide replacement defaults directly inside the active SQLite database. */
    fun saveDatabaseOverrides(
        databaseSettingsRepository: DatabaseSettingsRepository,
        multiplier: Double,
        floor: Double,
    ) {
        databaseSettingsRepository.upsertSetting(KEY_MULTIPLIER, multiplier.coerceAtLeast(0.0).toString())
        databaseSettingsRepository.upsertSetting(KEY_FLOOR, floor.coerceAtLeast(0.0).toString())
    }

    /** Removes database-wide replacement overrides so the database inherits the app-wide defaults. */
    fun clearDatabaseOverrides(databaseSettingsRepository: DatabaseSettingsRepository) {
        databaseSettingsRepository.deleteSetting(KEY_MULTIPLIER)
        databaseSettingsRepository.deleteSetting(KEY_FLOOR)
    }

    /**
     * Saves category-specific replacement overrides inside the active SQLite database. Passing
     * `null` for either [multiplier] or [floor] deletes that key so it inherits the DB/app default.
     */
    fun saveCategoryOverrides(
        databaseSettingsRepository: DatabaseSettingsRepository,
        categoryId: String,
        multiplier: Double?,
        floor: Double?,
    ) {
        val cleanId = categoryId.trim()
        if (cleanId.isEmpty()) return
        if (multiplier != null) {
            databaseSettingsRepository.upsertSetting(categoryMultiplierKey(cleanId), multiplier.coerceAtLeast(0.0).toString())
        } else {
            databaseSettingsRepository.deleteSetting(categoryMultiplierKey(cleanId))
        }
        if (floor != null) {
            databaseSettingsRepository.upsertSetting(categoryFloorKey(cleanId), floor.coerceAtLeast(0.0).toString())
        } else {
            databaseSettingsRepository.deleteSetting(categoryFloorKey(cleanId))
        }
    }

    /** Removes category-specific replacement overrides so [categoryId] inherits the database/app defaults. */
    fun clearCategoryOverrides(
        databaseSettingsRepository: DatabaseSettingsRepository,
        categoryId: String,
    ) {
        val cleanId = categoryId.trim()
        if (cleanId.isEmpty()) return
        databaseSettingsRepository.deleteSetting(categoryMultiplierKey(cleanId))
        databaseSettingsRepository.deleteSetting(categoryFloorKey(cleanId))
    }

    /** Returns `true` if the active database stores a custom database-wide multiplier or floor override. */
    fun hasDatabaseOverrides(databaseSettingsRepository: DatabaseSettingsRepository?): Boolean {
        if (databaseSettingsRepository == null) return false
        return parseNonNegativeDouble(databaseSettingsRepository.getSetting(KEY_MULTIPLIER)) != null ||
            parseNonNegativeDouble(databaseSettingsRepository.getSetting(KEY_FLOOR)) != null
    }
}
