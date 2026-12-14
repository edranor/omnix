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

package org.edranor.omnix.feature.catalog.data

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.DatabaseMigrationManager
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CoreFieldResolver
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.ToolUpdateHelper
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ReferenceItemSubjectTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var repository: ReferenceItemsRepositoryImpl

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        repository = ReferenceItemsRepository(database, driver, UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `insert and update persist and clear subject independently from title and additionalText`() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_stamps", "STAMPS", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("country_gb", "Great Britain", "GB", "GB")

            val stamp =
                ReferenceItemModel(
                    id = "stamp_mushroom_1",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("country_gb"),
                    title = null,
                    subject = "Fly Agaric",
                    issueYear = 2024L,
                    issueDate = "2024-09-01",
                    issueDateNum = 20240901L,
                    faceValue = "1st",
                    faceValueInscription = "1st",
                    additionalText = "Phosphor bands",
                    details = mapOf("Series" to "Mushrooms"),
                )
            repository.insertReferenceItem(stamp)

            val loaded = repository.getReferenceItemById("stamp_mushroom_1").first()
            assertNotNull(loaded)
            assertNull(loaded.title)
            assertEquals("Fly Agaric", loaded.subject)
            assertEquals("Phosphor bands", loaded.additionalText)
            assertEquals("GB 2024 1st", loaded.displayTitle)

            repository.updateReferenceItem(
                id = "stamp_mushroom_1",
                title = null,
                subject = "Chanterelle",
                issueYear = 2024L,
                issueDate = "2024-09-01",
                issueDateNum = 20240901L,
                faceValue = "1st",
                faceValueInscription = "1st",
                additionalText = "Phosphor bands",
                denominationId = null,
                detailsJson = """{"Series":"Mushrooms"}""",
            )
            val updated = repository.getReferenceItemById("stamp_mushroom_1").first()
            assertNotNull(updated)
            assertEquals("Chanterelle", updated.subject)

            repository.updateReferenceItem(
                id = "stamp_mushroom_1",
                title = null,
                subject = null,
                issueYear = 2024L,
                issueDate = "2024-09-01",
                issueDateNum = 20240901L,
                faceValue = "1st",
                faceValueInscription = "1st",
                additionalText = "Phosphor bands",
                denominationId = null,
                detailsJson = """{"Series":"Mushrooms"}""",
            )
            val cleared = repository.getReferenceItemById("stamp_mushroom_1").first()
            assertNotNull(cleared)
            assertNull(cleared.subject)
        }

    @Test
    fun `ezentry natural key separates same-year same-face-value stamps by subject`() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_stamps", "STAMPS", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("country_gb", "Great Britain", "GB", "GB")

            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "stamp_fly_agaric",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("country_gb"),
                    title = null,
                    subject = "Fly Agaric",
                    issueYear = 2024L,
                    faceValue = "1st",
                ),
            )
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "stamp_chanterelle",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("country_gb"),
                    title = null,
                    subject = "Chanterelle",
                    issueYear = 2024L,
                    faceValue = "1st",
                ),
            )

            val flyId =
                repository.findEzEntryReferenceItemId(
                    countryCode = "GB",
                    countryName = "Great Britain",
                    issueYear = 2024L,
                    title = null,
                    subject = "Fly Agaric",
                    additionalText = null,
                    categoryCode = "STAMPS",
                    faceValue = "1st",
                )
            val chanterelleId =
                repository.findEzEntryReferenceItemId(
                    countryCode = "GB",
                    countryName = "Great Britain",
                    issueYear = 2024L,
                    title = null,
                    subject = "Chanterelle",
                    additionalText = null,
                    categoryCode = "STAMPS",
                    faceValue = "1st",
                )

            assertEquals("stamp_fly_agaric", flyId)
            assertEquals("stamp_chanterelle", chanterelleId)
            assertNotEquals(flyId, chanterelleId)
        }

    @Test
    fun `core field resolver, tool update helper, and query registry support subject and title_override`() {
        val item =
            ReferenceItemModel(
                id = "item_1",
                title = "Penny Black",
                subject = "Queen Victoria",
                additionalText = "Plate 1a",
            )

        assertEquals("Queen Victoria", CoreFieldResolver.getReferenceValue(item, "subject"))
        assertEquals("Queen Victoria", CoreFieldResolver.getReferenceValue(item, "depiction"))
        assertEquals("Penny Black", CoreFieldResolver.getReferenceValue(item, "title_override"))
        assertEquals("Penny Black", CoreFieldResolver.getReferenceValue(item, "title"))

        val updated =
            ToolUpdateHelper.applyUpdates(
                item,
                mapOf("subject" to "Fly Agaric", "title" to "null"),
            )
        assertEquals("Fly Agaric", updated.subject)
        assertNull(updated.title)
        assertTrue("subject" !in updated.details)

        assertEquals("subject", QueryColumnRegistry.resolveColumn("subject"))
        assertEquals("subject", QueryColumnRegistry.resolveColumn("depiction"))
        assertEquals("title", QueryColumnRegistry.resolveColumn("title_override"))
        assertTrue("subject" in DynamicQueryBuilder.TEXT_SEARCH_COLUMNS)
    }

    @Test
    fun `migration adds subject column and refreshes views on existing database`() {
        val legacyDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            OmnixDatabase.Schema.create(legacyDriver)
            // Simulate a pre-subject database by dropping dependent views, dropping subject, and recreating legacy views
            legacyDriver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
            legacyDriver.execute(null, "DROP VIEW IF EXISTS printable_page_element_view;", 0)
            legacyDriver.execute(null, "DROP VIEW IF EXISTS inventory_item_view;", 0)
            legacyDriver.execute(null, "DROP VIEW IF EXISTS reference_item_view;", 0)
            legacyDriver.execute(null, "ALTER TABLE reference_item DROP COLUMN subject;", 0)
            legacyDriver.execute(
                null,
                "CREATE VIEW reference_item_view AS SELECT id, title FROM reference_item;",
                0,
            )
            legacyDriver.execute(null, "PRAGMA foreign_keys = ON;", 0)

            DatabaseMigrationManager().migrateIfNeeded(legacyDriver)

            val hasSubjectCol =
                legacyDriver.executeQuery(
                    identifier = null,
                    sql = "PRAGMA table_info(reference_item);",
                    mapper = { cursor ->
                        var found = false
                        while (cursor.next().value) {
                            if (cursor.getString(1).equals("subject", ignoreCase = true)) {
                                found = true
                            }
                        }
                        QueryResult.Value(found)
                    },
                    parameters = 0,
                    binders = null,
                ).value
            assertTrue(hasSubjectCol, "Expected migration to add reference_item.subject")

            val viewHasSubject =
                legacyDriver.executeQuery(
                    identifier = null,
                    sql = "PRAGMA table_info(reference_item_view);",
                    mapper = { cursor ->
                        var found = false
                        while (cursor.next().value) {
                            if (cursor.getString(1).equals("subject", ignoreCase = true)) {
                                found = true
                            }
                        }
                        QueryResult.Value(found)
                    },
                    parameters = 0,
                    binders = null,
                ).value
            assertTrue(viewHasSubject, "Expected migration to refresh reference_item_view with subject")
        } finally {
            legacyDriver.close()
        }
    }
}
