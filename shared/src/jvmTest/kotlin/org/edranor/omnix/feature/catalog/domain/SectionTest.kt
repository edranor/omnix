@file:Suppress("ktlint:standard:max-line-length")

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

package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Test

class SectionTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            prettyPrint = true
        }

    @Test
    fun testSerialization() {
        val fields =
            listOf(
                FieldDefinition(name = "Core Section", type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT),
                FieldDefinition(name = "Title", type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT),
            )

        val jsonString = json.encodeToString(fields)
        println(jsonString)

        val decoded = json.decodeFromString<List<FieldDefinition>>(jsonString)
        println(decoded)
        assert(decoded.any { it.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT })
    }
}
