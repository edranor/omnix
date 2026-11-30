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
 * Returns a formatted timestamp string representing the current system date and time.
 *
 * @return Current timestamp formatted as a string.
 */
expect fun getFormattedTimestamp(): String

/**
 * Returns the current date formatted as an ISO-8601 date string (YYYY-MM-DD).
 */
expect fun getCurrentIsoDate(): String

/**
 * Returns the current date and time formatted as (YYYY-MM-DD HH:mm).
 */
expect fun getCurrentIsoDateTime(): String
