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

package org.edranor.omnix.core.serialization

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

/**
 * Standard application-wide [Json] format for Omnix data interchange and persistence.
 *
 * Configured with tolerant deserialization (ignoring unknown schema fields, lenient syntax,
 * type coercion) while strictly encoding default values so exported models remain complete.
 */
val AppJson: Json =
    Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        coerceInputValues = true
    }

/**
 * Pretty-printed variant of [AppJson] for user-facing file exports, schema definitions,
 * and human-readable debugging payloads.
 */
@OptIn(ExperimentalSerializationApi::class)
val AppPrettyJson: Json =
    Json(AppJson) {
        prettyPrint = true
        prettyPrintIndent = "  "
    }
