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
 * - When [useCatalogBaseline] is `true` and a state catalog baseline exists:
 *   `roundToStep(baseline * (catalogPercent / 100.0), roundingStep)`, optionally clamped to `floor`
 *   when [applyFloorToCatalogBaseline] is `true`
 * - Otherwise (or when no catalog baseline exists):
 *   `max(roundToStep(resale * multiplier, roundingStep), floor)`
 */
data class ReplacementDefaults(
    val multiplier: Double,
    val floor: Double,
    val useCatalogBaseline: Boolean = SettingsRepository.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE,
    val catalogPercent: Double = SettingsRepository.DEFAULT_REPLACEMENT_CATALOG_PERCENT,
    val applyFloorToCatalogBaseline: Boolean = SettingsRepository.DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG,
    val roundingStep: Double = SettingsRepository.DEFAULT_VALUATION_ROUNDING_STEP,
    val bulkLiquidationPercent: Double = ReplacementValuationSettings.DEFAULT_BULK_LIQUIDATION_PERCENT,
    val keyItemThreshold: Double = ReplacementValuationSettings.DEFAULT_KEY_ITEM_THRESHOLD,
) {
    /** Derives replacement/insurance value from [resaleValue]: `max(roundToStep(resaleValue * multiplier, roundingStep), floor)`. */
    fun deriveFromResale(resaleValue: Double): Double =
        maxOf(ValuationWorkbenchEngine.roundToStep(resaleValue * multiplier, roundingStep), floor)

    /** Formats a compact summary of the active replacement policy (e.g. `30% catalog • 1.5× / 0.10 GBP • step 0.05`). */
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
                val floorHint = if (applyFloorToCatalogBaseline) "" else " (no floor)"
                "$pctStr catalog$floorHint"
            } else {
                "Resale only"
            }
        val stepPart = org.edranor.omnix.core.utils.formatTwoDecimals(roundingStep)
        val bulkPart =
            if (bulkLiquidationPercent < ReplacementValuationSettings.DEFAULT_BULK_LIQUIDATION_PERCENT) {
                val pctStr =
                    if (bulkLiquidationPercent % 1.0 == 0.0) {
                        "${bulkLiquidationPercent.toLong()}%"
                    } else {
                        "$bulkLiquidationPercent%"
                    }
                " • bulk lot $pctStr"
            } else {
                ""
            }
        val keyPart =
            if (keyItemThreshold != ReplacementValuationSettings.DEFAULT_KEY_ITEM_THRESHOLD) {
                " • key ≥ ${org.edranor.omnix.core.utils.formatTwoDecimals(keyItemThreshold)}"
            } else {
                ""
            }
        return "$catPart • $multiplier× / $formattedFloor $currency • step $stepPart$bulkPart$keyPart"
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
    val applyFloorToCatalogBaseline: Boolean? = null,
    val roundingStep: Double? = null,
    val bulkLiquidationPercent: Double? = null,
    val keyItemThreshold: Double? = null,
) {
    val isEmpty: Boolean
        get() =
            multiplier == null &&
                floor == null &&
                useCatalogBaseline == null &&
                catalogPercent == null &&
                applyFloorToCatalogBaseline == null &&
                roundingStep == null &&
                bulkLiquidationPercent == null &&
                keyItemThreshold == null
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
    const val KEY_APPLY_FLOOR_TO_CATALOG = "valuation_replacement_apply_floor_to_catalog"
    const val KEY_ROUNDING_STEP = "valuation_rounding_step"
    const val KEY_BULK_LIQUIDATION_PERCENT = "valuation_bulk_liquidation_percent"
    const val DEFAULT_BULK_LIQUIDATION_PERCENT = 100.0
    const val KEY_KEY_ITEM_THRESHOLD = "valuation_key_item_threshold"
    const val DEFAULT_KEY_ITEM_THRESHOLD = ValuationTriageEngine.DEFAULT_KEY_ITEM_THRESHOLD
    private const val CATEGORY_MULTIPLIER_PREFIX = "$KEY_MULTIPLIER.category."
    private const val CATEGORY_FLOOR_PREFIX = "$KEY_FLOOR.category."
    private const val CATEGORY_USE_CATALOG_PREFIX = "$KEY_USE_CATALOG_BASELINE.category."
    private const val CATEGORY_CATALOG_PERCENT_PREFIX = "$KEY_CATALOG_PERCENT.category."
    private const val CATEGORY_APPLY_FLOOR_TO_CATALOG_PREFIX = "$KEY_APPLY_FLOOR_TO_CATALOG.category."
    private const val CATEGORY_ROUNDING_STEP_PREFIX = "$KEY_ROUNDING_STEP.category."
    private const val CATEGORY_BULK_LIQUIDATION_PREFIX = "$KEY_BULK_LIQUIDATION_PERCENT.category."
    private const val CATEGORY_KEY_ITEM_THRESHOLD_PREFIX = "$KEY_KEY_ITEM_THRESHOLD.category."

    /** Returns the `system_settings` key for a category-specific multiplier override. */
    fun categoryMultiplierKey(categoryId: String): String = "$CATEGORY_MULTIPLIER_PREFIX${categoryId.trim()}"

    /** Returns the `system_settings` key for a category-specific floor override. */
    fun categoryFloorKey(categoryId: String): String = "$CATEGORY_FLOOR_PREFIX${categoryId.trim()}"

    /** Returns the `system_settings` key for a category-specific use-catalog-baseline override. */
    fun categoryUseCatalogBaselineKey(categoryId: String): String = "$CATEGORY_USE_CATALOG_PREFIX${categoryId.trim()}"

    /** Returns the `system_settings` key for a category-specific catalog replacement % override. */
    fun categoryCatalogPercentKey(categoryId: String): String = "$CATEGORY_CATALOG_PERCENT_PREFIX${categoryId.trim()}"

    /** Returns the `system_settings` key for a category-specific apply-floor-to-catalog override. */
    fun categoryApplyFloorToCatalogKey(categoryId: String): String = "$CATEGORY_APPLY_FLOOR_TO_CATALOG_PREFIX${categoryId.trim()}"

    /** Returns the `system_settings` key for a category-specific rounding step override. */
    fun categoryRoundingStepKey(categoryId: String): String = "$CATEGORY_ROUNDING_STEP_PREFIX${categoryId.trim()}"

    /** Returns the `system_settings` key for a category-specific bulk lot liquidation % override. */
    fun categoryBulkLiquidationPercentKey(categoryId: String): String = "$CATEGORY_BULK_LIQUIDATION_PREFIX${categoryId.trim()}"

    /** Returns the `system_settings` key for a category-specific low-value / key-item threshold override. */
    fun categoryKeyItemThresholdKey(categoryId: String): String = "$CATEGORY_KEY_ITEM_THRESHOLD_PREFIX${categoryId.trim()}"

    /** Parses a percentage value in `0.0..100.0`, returning `null` if missing or out of range. */
    fun parsePercent0To100(raw: String?): Double? = raw?.trim()?.toDoubleOrNull()?.takeIf { it in 0.0..100.0 }

    /** Parses a non-negative double setting value, returning `null` if missing or invalid. */
    fun parseNonNegativeDouble(raw: String?): Double? = raw?.trim()?.toDoubleOrNull()?.takeIf { it >= 0.0 }

    /** Parses a strictly positive double setting value, returning `null` if missing or invalid. */
    fun parsePositiveDouble(raw: String?): Double? = raw?.trim()?.toDoubleOrNull()?.takeIf { it > 0.0 }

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
    @Suppress("LongParameterList")
    fun resolveAll(
        allDatabaseSettings: Map<String, String>,
        appDefaultMultiplier: Double = SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER,
        appDefaultFloor: Double = SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR,
        appDefaultUseCatalogBaseline: Boolean = SettingsRepository.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE,
        appDefaultCatalogPercent: Double = SettingsRepository.DEFAULT_REPLACEMENT_CATALOG_PERCENT,
        appDefaultApplyFloorToCatalog: Boolean = SettingsRepository.DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG,
        appDefaultRoundingStep: Double = SettingsRepository.DEFAULT_VALUATION_ROUNDING_STEP,
        appDefaultKeyItemThreshold: Double = SettingsRepository.DEFAULT_KEY_ITEM_THRESHOLD,
    ): ResolvedReplacementSettings {
        val dbMult = parseNonNegativeDouble(allDatabaseSettings[KEY_MULTIPLIER])
        val dbFloor = parseNonNegativeDouble(allDatabaseSettings[KEY_FLOOR])
        val dbUseCatalog = parseBoolean(allDatabaseSettings[KEY_USE_CATALOG_BASELINE])
        val dbCatalogPercent = parseNonNegativeDouble(allDatabaseSettings[KEY_CATALOG_PERCENT])
        val dbApplyFloorToCatalog = parseBoolean(allDatabaseSettings[KEY_APPLY_FLOOR_TO_CATALOG])
        val dbRoundingStep = parsePositiveDouble(allDatabaseSettings[KEY_ROUNDING_STEP])
        val dbBulkLiquidation = parsePercent0To100(allDatabaseSettings[KEY_BULK_LIQUIDATION_PERCENT])
        val dbKeyItemThreshold = parseNonNegativeDouble(allDatabaseSettings[KEY_KEY_ITEM_THRESHOLD])
        val appDefault =
            ReplacementDefaults(
                multiplier = appDefaultMultiplier,
                floor = appDefaultFloor,
                useCatalogBaseline = appDefaultUseCatalogBaseline,
                catalogPercent = appDefaultCatalogPercent,
                applyFloorToCatalogBaseline = appDefaultApplyFloorToCatalog,
                roundingStep = appDefaultRoundingStep,
                bulkLiquidationPercent = DEFAULT_BULK_LIQUIDATION_PERCENT,
                keyItemThreshold = appDefaultKeyItemThreshold,
            )
        val dbDefault =
            ReplacementDefaults(
                multiplier = dbMult ?: appDefaultMultiplier,
                floor = dbFloor ?: appDefaultFloor,
                useCatalogBaseline = dbUseCatalog ?: appDefaultUseCatalogBaseline,
                catalogPercent = dbCatalogPercent ?: appDefaultCatalogPercent,
                applyFloorToCatalogBaseline = dbApplyFloorToCatalog ?: appDefaultApplyFloorToCatalog,
                roundingStep = dbRoundingStep ?: appDefaultRoundingStep,
                bulkLiquidationPercent = dbBulkLiquidation ?: DEFAULT_BULK_LIQUIDATION_PERCENT,
                keyItemThreshold = dbKeyItemThreshold ?: appDefaultKeyItemThreshold,
            )
        val rawCategoryOverrides = extractRawCategoryOverrides(allDatabaseSettings)
        val categoryOverrides =
            rawCategoryOverrides.mapValues { (_, raw) ->
                ReplacementDefaults(
                    multiplier = raw.multiplier ?: dbDefault.multiplier,
                    floor = raw.floor ?: dbDefault.floor,
                    useCatalogBaseline = raw.useCatalogBaseline ?: dbDefault.useCatalogBaseline,
                    catalogPercent = raw.catalogPercent ?: dbDefault.catalogPercent,
                    applyFloorToCatalogBaseline = raw.applyFloorToCatalogBaseline ?: dbDefault.applyFloorToCatalogBaseline,
                    roundingStep = raw.roundingStep ?: dbDefault.roundingStep,
                    bulkLiquidationPercent = raw.bulkLiquidationPercent ?: dbDefault.bulkLiquidationPercent,
                    keyItemThreshold = raw.keyItemThreshold ?: dbDefault.keyItemThreshold,
                )
            }
        return ResolvedReplacementSettings(
            databaseDefault = dbDefault,
            appDefault = appDefault,
            hasDatabaseOverride =
                dbMult != null ||
                    dbFloor != null ||
                    dbUseCatalog != null ||
                    dbCatalogPercent != null ||
                    dbApplyFloorToCatalog != null ||
                    dbRoundingStep != null ||
                    dbBulkLiquidation != null ||
                    dbKeyItemThreshold != null,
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
            appDefaultApplyFloorToCatalog =
                settingsRepository?.replacementApplyFloorToCatalogBaseline?.value
                    ?: SettingsRepository.DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG,
            appDefaultRoundingStep =
                settingsRepository?.valuationRoundingStep?.value
                    ?: SettingsRepository.DEFAULT_VALUATION_ROUNDING_STEP,
            appDefaultKeyItemThreshold =
                settingsRepository?.keyItemThreshold?.value
                    ?: SettingsRepository.DEFAULT_KEY_ITEM_THRESHOLD,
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
        val applyFloorByCat = mutableMapOf<String, Boolean>()
        val roundingStepByCat = mutableMapOf<String, Double>()
        val bulkLiqByCat = mutableMapOf<String, Double>()
        val keyThresholdByCat = mutableMapOf<String, Double>()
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
                key.startsWith(CATEGORY_APPLY_FLOOR_TO_CATALOG_PREFIX) -> {
                    val catId = key.removePrefix(CATEGORY_APPLY_FLOOR_TO_CATALOG_PREFIX).trim()
                    val parsed = parseBoolean(rawValue)
                    if (catId.isNotEmpty() && parsed != null) applyFloorByCat[catId] = parsed
                }
                key.startsWith(CATEGORY_ROUNDING_STEP_PREFIX) -> {
                    val catId = key.removePrefix(CATEGORY_ROUNDING_STEP_PREFIX).trim()
                    val parsed = parsePositiveDouble(rawValue)
                    if (catId.isNotEmpty() && parsed != null) roundingStepByCat[catId] = parsed
                }
                key.startsWith(CATEGORY_BULK_LIQUIDATION_PREFIX) -> {
                    val catId = key.removePrefix(CATEGORY_BULK_LIQUIDATION_PREFIX).trim()
                    val parsed = parsePercent0To100(rawValue)
                    if (catId.isNotEmpty() && parsed != null) bulkLiqByCat[catId] = parsed
                }
                key.startsWith(CATEGORY_KEY_ITEM_THRESHOLD_PREFIX) -> {
                    val catId = key.removePrefix(CATEGORY_KEY_ITEM_THRESHOLD_PREFIX).trim()
                    val parsed = parseNonNegativeDouble(rawValue)
                    if (catId.isNotEmpty() && parsed != null) keyThresholdByCat[catId] = parsed
                }
            }
        }
        val allCatIds =
            multByCat.keys +
                floorByCat.keys +
                useCatalogByCat.keys +
                catalogPctByCat.keys +
                applyFloorByCat.keys +
                roundingStepByCat.keys +
                bulkLiqByCat.keys +
                keyThresholdByCat.keys
        return allCatIds.associateWith { catId ->
            PartialReplacementOverrides(
                multiplier = multByCat[catId],
                floor = floorByCat[catId],
                useCatalogBaseline = useCatalogByCat[catId],
                catalogPercent = catalogPctByCat[catId],
                applyFloorToCatalogBaseline = applyFloorByCat[catId],
                roundingStep = roundingStepByCat[catId],
                bulkLiquidationPercent = bulkLiqByCat[catId],
                keyItemThreshold = keyThresholdByCat[catId],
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
                applyFloorToCatalogBaseline = raw.applyFloorToCatalogBaseline ?: fallbackDefaults.applyFloorToCatalogBaseline,
                roundingStep = raw.roundingStep ?: fallbackDefaults.roundingStep,
                bulkLiquidationPercent = raw.bulkLiquidationPercent ?: fallbackDefaults.bulkLiquidationPercent,
                keyItemThreshold = raw.keyItemThreshold ?: fallbackDefaults.keyItemThreshold,
            )
        }

    /** Saves database-wide replacement defaults directly inside the active SQLite database. */
    @Suppress("LongParameterList")
    fun saveDatabaseOverrides(
        databaseSettingsRepository: DatabaseSettingsRepository,
        multiplier: Double,
        floor: Double,
        useCatalogBaseline: Boolean = SettingsRepository.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE,
        catalogPercent: Double = SettingsRepository.DEFAULT_REPLACEMENT_CATALOG_PERCENT,
        applyFloorToCatalogBaseline: Boolean = SettingsRepository.DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG,
        roundingStep: Double = SettingsRepository.DEFAULT_VALUATION_ROUNDING_STEP,
        bulkLiquidationPercent: Double = DEFAULT_BULK_LIQUIDATION_PERCENT,
        keyItemThreshold: Double = DEFAULT_KEY_ITEM_THRESHOLD,
    ) {
        databaseSettingsRepository.upsertSetting(KEY_MULTIPLIER, multiplier.coerceAtLeast(0.0).toString())
        databaseSettingsRepository.upsertSetting(KEY_FLOOR, floor.coerceAtLeast(0.0).toString())
        databaseSettingsRepository.upsertSetting(KEY_USE_CATALOG_BASELINE, useCatalogBaseline.toString())
        databaseSettingsRepository.upsertSetting(KEY_CATALOG_PERCENT, catalogPercent.coerceAtLeast(0.0).toString())
        databaseSettingsRepository.upsertSetting(KEY_APPLY_FLOOR_TO_CATALOG, applyFloorToCatalogBaseline.toString())
        val safeStep = if (roundingStep > 0.0) roundingStep else SettingsRepository.DEFAULT_VALUATION_ROUNDING_STEP
        databaseSettingsRepository.upsertSetting(KEY_ROUNDING_STEP, safeStep.toString())
        val safeBulkLiq = bulkLiquidationPercent.coerceIn(0.0, 100.0)
        databaseSettingsRepository.upsertSetting(KEY_BULK_LIQUIDATION_PERCENT, safeBulkLiq.toString())
        databaseSettingsRepository.upsertSetting(KEY_KEY_ITEM_THRESHOLD, keyItemThreshold.coerceAtLeast(0.0).toString())
    }

    /** Removes database-wide replacement overrides so the database inherits the app-wide defaults. */
    fun clearDatabaseOverrides(databaseSettingsRepository: DatabaseSettingsRepository) {
        databaseSettingsRepository.deleteSetting(KEY_MULTIPLIER)
        databaseSettingsRepository.deleteSetting(KEY_FLOOR)
        databaseSettingsRepository.deleteSetting(KEY_USE_CATALOG_BASELINE)
        databaseSettingsRepository.deleteSetting(KEY_CATALOG_PERCENT)
        databaseSettingsRepository.deleteSetting(KEY_APPLY_FLOOR_TO_CATALOG)
        databaseSettingsRepository.deleteSetting(KEY_ROUNDING_STEP)
        databaseSettingsRepository.deleteSetting(KEY_BULK_LIQUIDATION_PERCENT)
        databaseSettingsRepository.deleteSetting(KEY_KEY_ITEM_THRESHOLD)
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
        applyFloorToCatalogBaseline: Boolean? = null,
        roundingStep: Double? = null,
        bulkLiquidationPercent: Double? = null,
        keyItemThreshold: Double? = null,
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
        if (applyFloorToCatalogBaseline != null) {
            databaseSettingsRepository.upsertSetting(
                categoryApplyFloorToCatalogKey(cleanId),
                applyFloorToCatalogBaseline.toString(),
            )
        } else {
            databaseSettingsRepository.deleteSetting(categoryApplyFloorToCatalogKey(cleanId))
        }
        if (roundingStep != null && roundingStep > 0.0) {
            databaseSettingsRepository.upsertSetting(categoryRoundingStepKey(cleanId), roundingStep.toString())
        } else {
            databaseSettingsRepository.deleteSetting(categoryRoundingStepKey(cleanId))
        }
        if (bulkLiquidationPercent != null) {
            databaseSettingsRepository.upsertSetting(
                categoryBulkLiquidationPercentKey(cleanId),
                bulkLiquidationPercent.coerceIn(0.0, 100.0).toString(),
            )
        } else {
            databaseSettingsRepository.deleteSetting(categoryBulkLiquidationPercentKey(cleanId))
        }
        if (keyItemThreshold != null) {
            databaseSettingsRepository.upsertSetting(
                categoryKeyItemThresholdKey(cleanId),
                keyItemThreshold.coerceAtLeast(0.0).toString(),
            )
        } else {
            databaseSettingsRepository.deleteSetting(categoryKeyItemThresholdKey(cleanId))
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
        databaseSettingsRepository.deleteSetting(categoryApplyFloorToCatalogKey(cleanId))
        databaseSettingsRepository.deleteSetting(categoryRoundingStepKey(cleanId))
        databaseSettingsRepository.deleteSetting(categoryBulkLiquidationPercentKey(cleanId))
        databaseSettingsRepository.deleteSetting(categoryKeyItemThresholdKey(cleanId))
    }

    /** Returns `true` if the active database stores a custom database-wide replacement override. */
    fun hasDatabaseOverrides(databaseSettingsRepository: DatabaseSettingsRepository?): Boolean {
        if (databaseSettingsRepository == null) return false
        return parseNonNegativeDouble(databaseSettingsRepository.getSetting(KEY_MULTIPLIER)) != null ||
            parseNonNegativeDouble(databaseSettingsRepository.getSetting(KEY_FLOOR)) != null ||
            parseBoolean(databaseSettingsRepository.getSetting(KEY_USE_CATALOG_BASELINE)) != null ||
            parseNonNegativeDouble(databaseSettingsRepository.getSetting(KEY_CATALOG_PERCENT)) != null ||
            parseBoolean(databaseSettingsRepository.getSetting(KEY_APPLY_FLOOR_TO_CATALOG)) != null ||
            parsePositiveDouble(databaseSettingsRepository.getSetting(KEY_ROUNDING_STEP)) != null ||
            parsePercent0To100(databaseSettingsRepository.getSetting(KEY_BULK_LIQUIDATION_PERCENT)) != null ||
            parseNonNegativeDouble(databaseSettingsRepository.getSetting(KEY_KEY_ITEM_THRESHOLD)) != null
    }
}
