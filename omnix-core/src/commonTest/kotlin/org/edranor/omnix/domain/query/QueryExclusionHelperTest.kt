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

package org.edranor.omnix.domain.query

import kotlin.test.Test
import kotlin.test.assertEquals

class QueryExclusionHelperTest {
    @Test
    fun testAppendExclusionToEmptyQuery() {
        val result = QueryExclusionHelper.appendExclusion("", "uuid1")
        assertEquals("id NOT IN ('uuid1')", result)

        val whitespaceResult = QueryExclusionHelper.appendExclusion("   ", "uuid1")
        assertEquals("id NOT IN ('uuid1')", whitespaceResult)
    }

    @Test
    fun testAppendExclusionToExistingQuery() {
        val result = QueryExclusionHelper.appendExclusion("country = GB", "uuid1")
        assertEquals("country = GB AND id NOT IN ('uuid1')", result)
    }

    @Test
    fun testAppendExclusionMergesWithoutDuplicates() {
        val initial = "country = GB AND id NOT IN ('uuid1')"
        val added = QueryExclusionHelper.appendExclusion(initial, "uuid2")
        assertEquals("country = GB AND id NOT IN ('uuid1', 'uuid2')", added)

        val duplicate = QueryExclusionHelper.appendExclusion(added, "uuid1")
        assertEquals("country = GB AND id NOT IN ('uuid1', 'uuid2')", duplicate)
    }

    @Test
    fun testAppendExclusionWithExistingUuidKeyword() {
        val initial = "uuid NOT IN ('uuid1')"
        val result = QueryExclusionHelper.appendExclusion(initial, "uuid2")
        assertEquals("id NOT IN ('uuid1', 'uuid2')", result)
    }

    @Test
    fun testRemoveExclusionSingleIdRemovesClause() {
        val query = "id NOT IN ('uuid1')"
        val result = QueryExclusionHelper.removeExclusion(query, "uuid1")
        assertEquals("", result)
    }

    @Test
    fun testRemoveExclusionMultipleIdsLeavesRemaining() {
        val query = "country = GB AND id NOT IN ('uuid1', 'uuid2')"
        val result = QueryExclusionHelper.removeExclusion(query, "uuid1")
        assertEquals("country = GB AND id NOT IN ('uuid2')", result)
    }

    @Test
    fun testRemoveExclusionFromMiddleOfQuery() {
        val query = "country = GB AND id NOT IN ('uuid1') AND year = 1937"
        val result = QueryExclusionHelper.removeExclusion(query, "uuid1")
        assertEquals("country = GB AND year = 1937", result)
    }

    @Test
    fun testRemoveExclusionFromStartOfQuery() {
        val query = "id NOT IN ('uuid1') AND year = 1937"
        val result = QueryExclusionHelper.removeExclusion(query, "uuid1")
        assertEquals("year = 1937", result)
    }

    @Test
    fun testRemoveExclusionWithParentheses() {
        val query = "(id NOT IN ('uuid1'))"
        val result = QueryExclusionHelper.removeExclusion(query, "uuid1")
        assertEquals("", result)

        val compoundQuery = "country = GB AND (id NOT IN ('uuid1'))"
        val compoundResult = QueryExclusionHelper.removeExclusion(compoundQuery, "uuid1")
        assertEquals("country = GB", compoundResult)
    }

    @Test
    fun testRemoveExclusionNonExistentIdReturnsSame() {
        val query = "id NOT IN ('uuid1')"
        val result = QueryExclusionHelper.removeExclusion(query, "uuid2")
        assertEquals("id NOT IN ('uuid1')", result)
    }

    @Test
    fun testAppendExclusionBlankIdReturnsSame() {
        val query = "country = GB"
        val result = QueryExclusionHelper.appendExclusion(query, "   ")
        assertEquals("country = GB", result)
    }

    @Test
    fun testRemoveExclusionBlankIdReturnsSame() {
        val query = "id NOT IN ('uuid1')"
        val result = QueryExclusionHelper.removeExclusion(query, "  ")
        assertEquals("id NOT IN ('uuid1')", result)
    }

    @Test
    fun testAppendAndRemoveWithQuotedId() {
        val query = "country = GB"
        val appended = QueryExclusionHelper.appendExclusion(query, "'uuid1'")
        assertEquals("country = GB AND id NOT IN ('uuid1')", appended)

        val removed = QueryExclusionHelper.removeExclusion(appended, "'uuid1'")
        assertEquals("country = GB", removed)
    }

    @Test
    fun testAppendAndRemoveCaseInsensitive() {
        val query = "id NOT IN ('UUID-ABC')"
        val duplicate = QueryExclusionHelper.appendExclusion(query, "uuid-abc")
        assertEquals("id NOT IN ('UUID-ABC')", duplicate)

        val removed = QueryExclusionHelper.removeExclusion(query, "uuid-abc")
        assertEquals("", removed)
    }

    @Test
    fun testRemoveFromMultipleExclusionClauses() {
        val query = "country = GB AND id NOT IN ('uuid1') AND id NOT IN ('uuid2')"
        val removedSecond = QueryExclusionHelper.removeExclusion(query, "uuid2")
        assertEquals("country = GB AND id NOT IN ('uuid1')", removedSecond)

        val removedFirst = QueryExclusionHelper.removeExclusion(query, "uuid1")
        assertEquals("country = GB AND id NOT IN ('uuid2')", removedFirst)
    }

    @Test
    fun testAppendWithItemIdAlias() {
        val query = "item_id NOT IN ('uuid1')"
        val result = QueryExclusionHelper.appendExclusion(query, "uuid2")
        assertEquals("id NOT IN ('uuid1', 'uuid2')", result)
    }
}
