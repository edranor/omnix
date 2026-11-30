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

/**
 * Returns the 3-letter currency code (e.g. "GBP", "USD", "EUR") matching the device's host system locale.
 *
 * Defaults to "USD" if the system locale cannot be determined.
 */
expect fun getDefaultSystemCurrency(): String

/**
 * Returns a short display symbol for a given 3-letter currency code or symbol string.
 *
 * For example, "GBP" returns "£", "EUR" returns "€", "USD" returns "$".
 */
fun getCurrencySymbol(currency: String): String {
    val clean = currency.trim().uppercase()
    return when (clean) {
        "GBP", "£" -> "£"
        "USD", "$" -> "$"
        "EUR", "€" -> "€"
        "CAD" -> "$"
        "AUD" -> "$"
        "JPY", "¥" -> "¥"
        "CHF" -> "Fr"
        "NZD" -> "$"
        "ZAR" -> "R"
        else -> if (clean.isBlank()) "$" else clean
    }
}
