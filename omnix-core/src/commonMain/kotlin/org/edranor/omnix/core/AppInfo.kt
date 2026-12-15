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

package org.edranor.omnix.core

import org.edranor.omnix.database.OmnixDatabase

/**
 * Global application metadata and version constants.
 */
object AppInfo {
    const val APP_NAME = "Omnix"
    val APP_VERSION: String get() = BuildVersion.VERSION
    val SCHEMA_VERSION: Long get() = OmnixDatabase.Schema.version
}
