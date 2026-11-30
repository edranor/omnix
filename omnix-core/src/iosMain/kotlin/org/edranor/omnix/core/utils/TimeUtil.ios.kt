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

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter

actual fun getFormattedTimestamp(): String {
    val formatter =
        NSDateFormatter().apply {
            dateFormat = "yyyyMMdd_HHmmss"
        }
    return formatter.stringFromDate(NSDate())
}

/**
 * Returns the current system date formatted in ISO-8601 representation (YYYY-MM-DD).
 *
 * @return Current date string.
 */
actual fun getCurrentIsoDate(): String {
    val formatter =
        NSDateFormatter().apply {
            dateFormat = "yyyy-MM-dd"
        }
    return formatter.stringFromDate(NSDate())
}

/**
 * Returns the current system date and time formatted in (YYYY-MM-DD HH:mm).
 *
 * @return Current date and time string.
 */
actual fun getCurrentIsoDateTime(): String {
    val formatter =
        NSDateFormatter().apply {
            dateFormat = "yyyy-MM-dd HH:mm"
        }
    return formatter.stringFromDate(NSDate())
}
