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

package org.edranor.omnix.feature.inventory.domain.ezentry

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class IntakeQueryTokenizerTest {
    private fun createInMemoryDatabase(): Pair<JdbcSqliteDriver, OmnixDatabase> {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        val db = OmnixDatabase(driver)
        return driver to db
    }

    @Test
    fun `expands shorthand monarch denomination and country tokens`() {
        val (driver, _) = createInMemoryDatabase()
        val tokenizer = IntakeQueryTokenizer(driver)

        val gv = tokenizer.expandSearchTokens("gv 2/6")
        assertTrue(gv.contains("George V"))
        assertTrue(gv.contains("Half Crown"))

        val qe2 = tokenizer.expandSearchTokens("uk qe2 6d")
        assertTrue(qe2.contains("United Kingdom"))
        assertTrue(qe2.contains("Elizabeth II"))
        assertTrue(qe2.contains("Sixpence"))
        driver.close()
    }

    @Test
    fun `searches local reference_item_view with expanded tokens and ranks matches`() =
        runTest {
            val (driver, db) = createInMemoryDatabase()
            val q = db.collectiblesQueries
            q.insertCategory("cat_coins", "COINS", "Coins", "[]", "[]", null)
            q.insertCountry("country_gb", "United Kingdom", "GB", "UK")
            q.insertCatalogSection(
                id = "sec_gv",
                category_id = "cat_coins",
                country_id = "country_gb",
                parent_section_id = null,
                name = "George V",
                display_name = "George V (1910-1936)",
                code = null,
                start_year = 1910L,
                end_year = 1936L,
                start_date = null,
                end_date = null,
                start_date_num = null,
                end_date_num = null,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = null,
                effective_end_date_num = null,
                sort_order = 0L,
                section_type = "TEMPORAL",
                description = null,
                country_group_id = null,
                applies_to_all_countries = 0L,
            )
            q.insertReferenceItemWithSection(
                id = "ref_hc_1925",
                category_id = "cat_coins",
                country_id = "country_gb",
                section_id = "sec_gv",
                title = null,
                subject = null,
                issue_year = 1925L,
                issue_date = "1925",
                issue_date_num = 19250101L,
                face_value = "Half Crown",
                face_value_num = 2.5,
                face_value_inscription = null,
                additional_text = null,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )
            q.insertReferenceItemWithSection(
                id = "ref_hc_1942",
                category_id = "cat_coins",
                country_id = "country_gb",
                section_id = "sec_gv",
                title = null,
                subject = null,
                issue_year = 1942L,
                issue_date = "1942",
                issue_date_num = 19420101L,
                face_value = "Half Crown",
                face_value_num = 2.5,
                face_value_inscription = null,
                additional_text = "Type I",
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )

            val tokenizer = IntakeQueryTokenizer(driver)
            val draft = CoinIntakeSanitizer().sanitize("uk 1925 2/6")
            val hits = tokenizer.searchLocalCatalog("gv 1925 2/6", draft = draft, categoryId = "cat_coins")

            assertTrue(hits.isNotEmpty())
            assertEquals("ref_hc_1925", hits.first().existingReferenceItemId)
            assertEquals(CatalogSource.LOCAL, hits.first().source)
            driver.close()
        }

    @Test
    fun `natural key matches NULL title and separates distinct additional_text varieties`() {
        val (driver, db) = createInMemoryDatabase()
        val q = db.collectiblesQueries
        q.insertCategory("cat_coins", "COINS", "Coins", "[]", "[]", null)
        q.insertCountry("country_gb", "United Kingdom", "GB", "UK")
        q.insertReferenceItemWithSection(
            id = "ref_1942_plain",
            category_id = "cat_coins",
            country_id = "country_gb",
            section_id = null,
            title = null,
            subject = null,
            issue_year = 1942L,
            issue_date = "1942",
            issue_date_num = 19420101L,
            face_value = "Half Crown",
            face_value_num = 2.5,
            face_value_inscription = null,
            additional_text = null,
            denomination_id = null,
            data_source_id = null,
            data_source_item_id = null,
            details = "{}",
        )
        q.insertReferenceItemWithSection(
            id = "ref_1942_proof",
            category_id = "cat_coins",
            country_id = "country_gb",
            section_id = null,
            title = null,
            subject = null,
            issue_year = 1942L,
            issue_date = "1942",
            issue_date_num = 19420101L,
            face_value = "Half Crown",
            face_value_num = 2.5,
            face_value_inscription = null,
            additional_text = "Proof",
            denomination_id = null,
            data_source_id = null,
            data_source_item_id = null,
            details = "{}",
        )

        val naturalHit =
            q.getReferenceItemIdByNaturalKey(
                countryCode = "GB",
                countryName = "United Kingdom",
                issueYear = 1942L,
                title = null,
                categoryCode = "COINS",
                faceValue = "Half Crown",
                faceValueNum = 2.5,
            ).executeAsOneOrNull()
        assertNotNull(naturalHit)

        val ezPlain =
            q.getReferenceItemIdByEzEntryNaturalKey(
                countryCode = "GB",
                countryName = "United Kingdom",
                issueYear = 1942L,
                title = null,
                subject = null,
                additionalText = null,
                categoryCode = "COINS",
                faceValue = "Half Crown",
                faceValueNum = 2.5,
            ).executeAsOneOrNull()
        val ezProof =
            q.getReferenceItemIdByEzEntryNaturalKey(
                countryCode = "GB",
                countryName = "United Kingdom",
                issueYear = 1942L,
                title = null,
                subject = null,
                additionalText = "Proof",
                categoryCode = "COINS",
                faceValue = "Half Crown",
                faceValueNum = 2.5,
            ).executeAsOneOrNull()

        assertEquals("ref_1942_plain", ezPlain)
        assertEquals("ref_1942_proof", ezProof)
        assertNotEquals(ezPlain, ezProof)
        driver.close()
    }
}
