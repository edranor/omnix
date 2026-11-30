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

import kotlin.test.Test
import kotlin.test.assertEquals

class CaseUtilsTest {
    @Test
    fun testSnakeToCamelCase() {
        assertEquals("catalogCode", "catalog_code".snakeToCamelCase())
        assertEquals("faceValueNum", "face_value_num".snakeToCamelCase())
        assertEquals("countryName", "country_name".snakeToCamelCase())
        assertEquals("year", "year".snakeToCamelCase())
        assertEquals("catalogCode", "catalog-code".snakeToCamelCase())
    }

    @Test
    fun testCamelToSnakeCase() {
        assertEquals("catalog_code", "catalogCode".camelToSnakeCase())
        assertEquals("face_value_num", "faceValueNum".camelToSnakeCase())
        assertEquals("country_name", "countryName".camelToSnakeCase())
        assertEquals("year", "year".camelToSnakeCase())
    }

    @Test
    fun testWithDualCaseAliases() {
        val original =
            mapOf(
                "catalogCode" to "SG 465",
                "issue_year" to 1937,
                "countryName" to "Great Britain",
                "face_value" to "2d",
            )

        val dual = original.withDualCaseAliases()

        // Verify both snake_case and camelCase keys are present and have equal values
        assertEquals("SG 465", dual["catalogCode"])
        assertEquals("SG 465", dual["catalog_code"])

        assertEquals(1937, dual["issue_year"])
        assertEquals(1937, dual["issueYear"])

        assertEquals("Great Britain", dual["countryName"])
        assertEquals("Great Britain", dual["country_name"])

        assertEquals("2d", dual["face_value"])
        assertEquals("2d", dual["faceValue"])
    }
}
