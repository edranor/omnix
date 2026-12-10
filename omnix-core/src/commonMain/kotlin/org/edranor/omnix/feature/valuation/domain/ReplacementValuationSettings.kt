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
 * Effective settings used when deriving replacement/insurance value:
 * - When [useCatalogBaseline] is `true` and a state catalog baseline exists: `baseline * (catalogPercent / 100.0)`
 * - Otherwise (or when no catalog baseline exists): `max(resale * multiplier, floor)`
 */
data class ReplacementDefaults(
    val multiplier: Double,
    val floor: Double,
    val useCatalogBaseline: Boolean = SettingsRepository.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE,
    val catalogPercent: Double = SettingsRepository.DEFAULT_REPLACEMENT_CATALOG_PERCENT,
) {
    /** Derives replacement/insurance value from [resaleValue]: `max(resaleValue * multiplier, floor)`. */
    fun deriveFromResale(resaleValue: Double): Double = maxOf(resaleValue * multiplier, floor)

    /** Formats a compact summary of the active replacement policy (e.g. `30% cat / 1.5× / 0.10 GBP`). */
    fun formatSummary(
        currency: String,
        formattedFloor: String,
    ): String {
        val catPart =
            if (useCatalogBaseline) {
                val pctStr =
                    if (catalogPercent % 1.0 == 0.0) {
                        "${catalogPercent.toLong()}%"
                    } else {
                        "$catalogPercent%"
                    }
                "$pctStr catalog"
            } else {
                "Resale only"
            }
        return "$catPart • $multiplier× / $formattedFloor $currency"
    }
}

/**
 * Raw per-category override values stored in `system_settings`. Any field may be `null` to
 * inherit that component from the database/app default while overriding only the others.
 */
data class PartialReplacementOverrides(
    val multiplier: Double? = null,
    val floor: Double? = null,
    val useCatalogBaseline: Boolean? = null,
    val catalogPercent: Double? = null,
) {
    val isEmpty: Boolean
        get() = multiplier == null && floor == null && useCatalogBaseline == null && catalogPercent == null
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
    const val KEY_USE_CATALOG_BASELINE = "valuation_replacement_use_catalog_baseline"
    const val KEY_CATALOG_PERCENT = "valuation_replacement_catalog_percent"
    private const val CATEGORY_MULTIPLIER_PREFIX = "$KEY_MULTIPLIER.category."
    private const val CATEGORY_FLOOR_PREFIX = "$KEY_FLOOR.category."
    private const val CATEGORY_USE_CATALOG_PREFIX = "$KEY_USE_CATALOG_BASELINE.category."
    private const val CATEGORY_CATALOG_PERCENT_PREFIX = "$KEY_CATALOG_PERCENT.category."

    /** Returns the `system_settings` key for a category-specific multiplier override. */
    fun categoryMultiplierKey(categoryId: String): String = "$CATEGORY_MULTIPLIER_PREFIX${categoryId.trim()}"

    /** Returns the `system_settings` key for a category-specific floor override. */
    fun categoryFloorKey(categoryId: String): String = "$CATEGORY_FLOOR_PREFIX${categoryId.trim()}"

    /** Returns the `system_settings` key for a category-specific use-catalog-baseline override. */
    fun categoryUseCatalogBaselineKey(categoryId: String): String = "$CATEGORY_USE_CATALOG_PREFIX${categoryId.trim()}"

    /** Returns the `system_settings` key for a category-specific catalog replacement % override. */
    fun categoryCatalogPercentKey(categoryId: String): String = "$CATEGORY_CATALOG_PERCENT_PREFIX${categoryId.trim()}"

    /** Parses a non-negative double setting value, returning `null` if missing or invalid. */
    fun parseNonNegativeDouble(raw: String?): Double? = raw?.trim()?.toDoubleOrNull()?.takeIf { it >= 0.0 }

    /** Parses a boolean setting value (`true`/`false`), returning `null` if missing or invalid. */
    fun parseBoolean(raw: String?): Boolean? =
        when (raw?.trim()?.lowercase()) {
            "true" -> true
            "false" -> false
            else -> null
        }

    /**
     * Resolves the full replacement settings snapshot (DB default, app default, and all per-category
     * overrides) from a preloaded `system_settings` map in a single pass.
     */
    fun resolveAll(
        allDatabaseSettings: Map<String, String>,
        appDefaultMultiplier: Double = SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER,
        appDefaultFloor: Double = SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR,
        appDefaultUseCatalogBaseline: Boolean = SettingsRepository.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE,
        appDefaultCatalogPercent: Double = SettingsRepository.DEFAULT_REPLACEMENT_CATALOG_PERCENT,
    ): ResolvedReplacementSettings {
        val dbMult = parseNonNegativeDouble(allDatabaseSettings[KEY_MULTIPLIER])
        val dbFloor = parseNonNegativeDouble(allDatabaseSettings[KEY_FLOOR])
        val dbUseCatalog = parseBoolean(allDatabaseSettings[KEY_USE_CATALOG_BASELINE])
        val dbCatalogPercent = parseNonNegativeDouble(allDatabaseSettings[KEY_CATALOG_PERCENT])
        val appDefault =
            ReplacementDefaults(
                multiplier = appDefaultMultiplier,
                floor = appDefaultFloor,
                useCatalogBaseline = appDefaultUseCatalogBaseline,
                catalogPercent = appDefaultCatalogPercent,
            )
        val dbDefault =
            ReplacementDefaults(
                multiplier = dbMult ?: appDefaultMultiplier,
                floor = dbFloor ?: appDefaultFloor,
                useCatalogBaseline = dbUseCatalog ?: appDefaultUseCatalogBaseline,
                catalogPercent = dbCatalogPercent ?: appDefaultCatalogPercent,
            )
        val rawCategoryOverrides = extractRawCategoryOverrides(allDatabaseSettings)
        val categoryOverrides =
            rawCategoryOverrides.mapValues { (_, raw) ->
                ReplacementDefaults(
                    multiplier = raw.multiplier ?: dbDefault.multiplier,
                    floor = raw.floor ?: dbDefault.floor,
                    useCatalogBaseline = raw.useCatalogBaseline ?: dbDefault.useCatalogBaseline,
                    catalogPercent = raw.catalogPercent ?: dbDefault.catalogPercent,
                )
            }
        return ResolvedReplacementSettings(
            databaseDefault = dbDefault,
            appDefault = appDefault,
            hasDatabaseOverride =
                dbMult != null || dbFloor != null || dbUseCatalog != null || dbCatalogPercent != null,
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
            appDefaultUseCatalogBaseline =
                settingsRepository?.replacementUseCatalogBaseline?.value
                    ?: SettingsRepository.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE,
            appDefaultCatalogPercent =
                settingsRepository?.replacementCatalogPercent?.value
                    ?: SettingsRepository.DEFAULT_REPLACEMENT_CATALOG_PERCENT,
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
        val useCatalogByCat = mutableMapOf<String, Boolean>()
        val catalogPctByCat = mutableMapOf<String, Double>()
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
                key.startsWith(CATEGORY_USE_CATALOG_PREFIX) -> {
                    val catId = key.removePrefix(CATEGORY_USE_CATALOG_PREFIX).trim()
                    val parsed = parseBoolean(rawValue)
                    if (catId.isNotEmpty() && parsed != null) useCatalogByCat[catId] = parsed
                }
                key.startsWith(CATEGORY_CATALOG_PERCENT_PREFIX) -> {
                    val catId = key.removePrefix(CATEGORY_CATALOG_PERCENT_PREFIX).trim()
                    val parsed = parseNonNegativeDouble(rawValue)
                    if (catId.isNotEmpty() && parsed != null) catalogPctByCat[catId] = parsed
                }
            }
        }
        val allCatIds = multByCat.keys + floorByCat.keys + useCatalogByCat.keys + catalogPctByCat.keys
        return allCatIds.associateWith { catId ->
            PartialReplacementOverrides(
                multiplier = multByCat[catId],
                floor = floorByCat[catId],
                useCatalogBaseline = useCatalogByCat[catId],
                catalogPercent = catalogPctByCat[catId],
            )
        }
    }

    /**
     * Extracts all valid per-category overrides from a full `system_settings` key-value map,
     * filling any missing component with [fallbackDefaults].
     */
    fun extractCategoryOverrides(
        allDatabaseSettings: Map<String, String>,
        fallbackDefaults: ReplacementDefaults,
    ): Map<String, ReplacementDefaults> =
        extractRawCategoryOverrides(allDatabaseSettings).mapValues { (_, raw) ->
            ReplacementDefaults(
                multiplier = raw.multiplier ?: fallbackDefaults.multiplier,
                floor = raw.floor ?: fallbackDefaults.floor,
                useCatalogBaseline = raw.useCatalogBaseline ?: fallbackDefaults.useCatalogBaseline,
                catalogPercent = raw.catalogPercent ?: fallbackDefaults.catalogPercent,
            )
        }

    /** Saves database-wide replacement defaults directly inside the active SQLite database. */
    fun saveDatabaseOverrides(
        databaseSettingsRepository: DatabaseSettingsRepository,
        multiplier: Double,
        floor: Double,
        useCatalogBaseline: Boolean = SettingsRepository.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE,
        catalogPercent: Double = SettingsRepository.DEFAULT_REPLACEMENT_CATALOG_PERCENT,
    ) {
        databaseSettingsRepository.upsertSetting(KEY_MULTIPLIER, multiplier.coerceAtLeast(0.0).toString())
        databaseSettingsRepository.upsertSetting(KEY_FLOOR, floor.coerceAtLeast(0.0).toString())
        databaseSettingsRepository.upsertSetting(KEY_USE_CATALOG_BASELINE, useCatalogBaseline.toString())
        databaseSettingsRepository.upsertSetting(KEY_CATALOG_PERCENT, catalogPercent.coerceAtLeast(0.0).toString())
    }

    /** Removes database-wide replacement overrides so the database inherits the app-wide defaults. */
    fun clearDatabaseOverrides(databaseSettingsRepository: DatabaseSettingsRepository) {
        databaseSettingsRepository.deleteSetting(KEY_MULTIPLIER)
        databaseSettingsRepository.deleteSetting(KEY_FLOOR)
        databaseSettingsRepository.deleteSetting(KEY_USE_CATALOG_BASELINE)
        databaseSettingsRepository.deleteSetting(KEY_CATALOG_PERCENT)
    }

    /**
     * Saves category-specific replacement overrides inside the active SQLite database. Passing
     * `null` for any component deletes that key so it inherits the DB/app default.
     */
    @Suppress("LongParameterList")
    fun saveCategoryOverrides(
        databaseSettingsRepository: DatabaseSettingsRepository,
        categoryId: String,
        multiplier: Double?,
        floor: Double?,
        useCatalogBaseline: Boolean? = null,
        catalogPercent: Double? = null,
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
        if (useCatalogBaseline != null) {
            databaseSettingsRepository.upsertSetting(categoryUseCatalogBaselineKey(cleanId), useCatalogBaseline.toString())
        } else {
            databaseSettingsRepository.deleteSetting(categoryUseCatalogBaselineKey(cleanId))
        }
        if (catalogPercent != null) {
            databaseSettingsRepository.upsertSetting(categoryCatalogPercentKey(cleanId), catalogPercent.coerceAtLeast(0.0).toString())
        } else {
            databaseSettingsRepository.deleteSetting(categoryCatalogPercentKey(cleanId))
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
        databaseSettingsRepository.deleteSetting(categoryUseCatalogBaselineKey(cleanId))
        databaseSettingsRepository.deleteSetting(categoryCatalogPercentKey(cleanId))
    }

    /** Returns `true` if the active database stores a custom database-wide replacement override. */
    fun hasDatabaseOverrides(databaseSettingsRepository: DatabaseSettingsRepository?): Boolean {
        if (databaseSettingsRepository == null) return false
        return parseNonNegativeDouble(databaseSettingsRepository.getSetting(KEY_MULTIPLIER)) != null ||
            parseNonNegativeDouble(databaseSettingsRepository.getSetting(KEY_FLOOR)) != null ||
            parseBoolean(databaseSettingsRepository.getSetting(KEY_USE_CATALOG_BASELINE)) != null ||
            parseNonNegativeDouble(databaseSettingsRepository.getSetting(KEY_CATALOG_PERCENT)) != null
    }
}
