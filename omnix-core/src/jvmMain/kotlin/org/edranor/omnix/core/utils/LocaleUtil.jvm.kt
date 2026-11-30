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

package org.edranor.omnix.core.utils

import java.util.Currency
import java.util.Locale

/**
 * Returns the default currency code based on the JVM environment's default locale.
 */
actual fun getDefaultSystemCurrency(): String {
    return try {
        Currency.getInstance(Locale.getDefault())?.currencyCode ?: "USD"
    } catch (_: Exception) {
        "USD"
    }
}
