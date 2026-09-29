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
 * Converts a snake_case string into camelCase.
 * e.g. "catalog_code" -> "catalogCode", "face_value_num" -> "faceValueNum"
 */
fun String.snakeToCamelCase(): String {
    if (!contains('_') && !contains('-')) return this
    val parts = split('_', '-').filter { it.isNotEmpty() }
    if (parts.isEmpty()) return this
    return parts.first() +
        parts.drop(1).joinToString("") { part ->
            part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
}

/**
 * Converts a camelCase or PascalCase string into snake_case.
 * e.g. "catalogCode" -> "catalog_code", "faceValueNum" -> "face_value_num"
 */
fun String.camelToSnakeCase(): String {
    val result = StringBuilder()
    for (i in indices) {
        val c = this[i]
        if (c.isUpperCase()) {
            if (i > 0 && this[i - 1] != '_' && !this[i - 1].isUpperCase()) {
                result.append('_')
            }
            result.append(c.lowercaseChar())
        } else {
            result.append(c)
        }
    }
    return result.toString()
}

/**
 * Augments this map with dual-case aliases for all string keys.
 * If a key is snake_case ("catalog_code"), its camelCase counterpart ("catalogCode") is added.
 * If a key is camelCase ("catalogCode"), its snake_case counterpart ("catalog_code") is added.
 */
fun <V> Map<String, V>.withDualCaseAliases(): Map<String, V> =
    buildMap {
        putAll(this@withDualCaseAliases)
        for ((key, value) in this@withDualCaseAliases) {
            if (key.contains('_')) {
                val camel = key.snakeToCamelCase()
                if (!containsKey(camel)) {
                    put(camel, value)
                }
            } else {
                val snake = key.camelToSnakeCase()
                if (snake != key && !containsKey(snake)) {
                    put(snake, value)
                }
            }
        }
    }
