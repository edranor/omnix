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

package org.edranor.omnix.feature.inventory.domain.ezentry

import org.edranor.omnix.domain.repository.SettingsRepository

private object EZEntrySettingKeys {
    const val NUMISTA_API_KEY = "numista_api_key"
    const val STICKY_CATEGORY_ID = "ezentry_sticky_category_id"
    const val STICKY_LOCATION_ID = "ezentry_sticky_location_id"
    const val STICKY_LOT_ID = "ezentry_sticky_lot_id"
    const val STICKY_CURRENCY = "ezentry_sticky_currency"
    const val STICKY_SCANNER_ID = "ezentry_sticky_scanner_id"
    const val STICKY_SCANNER_DPI = "ezentry_sticky_scanner_dpi"
}

/**
 * Retrieves the configured Numista REST API v3 key, or an empty string if unset.
 */
fun SettingsRepository.getNumistaApiKey(): String = getSetting(EZEntrySettingKeys.NUMISTA_API_KEY, "").trim()

/**
 * Persists the Numista REST API v3 key.
 */
suspend fun SettingsRepository.setNumistaApiKey(key: String) {
    upsertSetting(EZEntrySettingKeys.NUMISTA_API_KEY, key.trim())
}

/**
 * Snapshot of sticky intake defaults persisted across EZEntry sessions.
 *
 * @property categoryId Last selected category schema ID.
 * @property locationId Last selected physical storage location ID.
 * @property lotId Last selected acquisition lot ID.
 * @property currency Last selected ISO currency code.
 * @property scannerDeviceId Last selected hardware scanner device identifier.
 * @property scannerDpi Last selected hardware scanner DPI resolution.
 */
data class EZEntryStickyDefaults(
    val categoryId: String? = null,
    val locationId: String? = null,
    val lotId: String? = null,
    val currency: String = "EUR",
    val scannerDeviceId: String? = null,
    val scannerDpi: Int = 300,
)

/**
 * Loads the persisted EZEntry sticky defaults, falling back to [SettingsRepository.defaultCurrency].
 */
fun SettingsRepository.getEZEntryStickyDefaults(): EZEntryStickyDefaults {
    val cat = getSetting(EZEntrySettingKeys.STICKY_CATEGORY_ID, "").trim().takeIf { it.isNotEmpty() }
    val loc = getSetting(EZEntrySettingKeys.STICKY_LOCATION_ID, "").trim().takeIf { it.isNotEmpty() }
    val lot = getSetting(EZEntrySettingKeys.STICKY_LOT_ID, "").trim().takeIf { it.isNotEmpty() }
    val currency =
        getSetting(EZEntrySettingKeys.STICKY_CURRENCY, "").trim().takeIf { it.isNotEmpty() }
            ?: defaultCurrency.value.takeIf { it.isNotBlank() }
            ?: "EUR"
    val scannerId = getSetting(EZEntrySettingKeys.STICKY_SCANNER_ID, "").trim().takeIf { it.isNotEmpty() }
    val scannerDpi =
        getSetting(EZEntrySettingKeys.STICKY_SCANNER_DPI, "300")
            .trim()
            .toIntOrNull()
            ?.takeIf { it in 75..2400 }
            ?: 300
    return EZEntryStickyDefaults(
        categoryId = cat,
        locationId = loc,
        lotId = lot,
        currency = currency,
        scannerDeviceId = scannerId,
        scannerDpi = scannerDpi,
    )
}

/**
 * Persists the EZEntry sticky intake defaults.
 */
suspend fun SettingsRepository.saveEZEntryStickyDefaults(defaults: EZEntryStickyDefaults) {
    upsertSetting(EZEntrySettingKeys.STICKY_CATEGORY_ID, defaults.categoryId.orEmpty())
    upsertSetting(EZEntrySettingKeys.STICKY_LOCATION_ID, defaults.locationId.orEmpty())
    upsertSetting(EZEntrySettingKeys.STICKY_LOT_ID, defaults.lotId.orEmpty())
    upsertSetting(EZEntrySettingKeys.STICKY_CURRENCY, defaults.currency.ifBlank { "EUR" })
    upsertSetting(EZEntrySettingKeys.STICKY_SCANNER_ID, defaults.scannerDeviceId.orEmpty())
    upsertSetting(EZEntrySettingKeys.STICKY_SCANNER_DPI, defaults.scannerDpi.coerceIn(75, 2400).toString())
}
