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

package org.edranor.omnix.database

import app.cash.sqldelight.db.AfterVersion
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DatabaseMigrationManagerTest {
    private val migrationManager = DatabaseMigrationManager()

    private fun createInMemoryDriver(): JdbcSqliteDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)

    @Test
    fun testExistingUnversionedDatabaseIsAdoptedAndMigratedForward() {
        createInMemoryDriver().use { driver ->
            OmnixDatabase.Schema.create(driver).value
            assertEquals(0L, migrationManager.getCurrentVersion(driver))

            val baseVer = OmnixDatabase.Schema.version
            val nextVer = baseVer + 1L
            val calls = mutableListOf<String>()
            val nextSchema =
                object : SqlSchema<QueryResult.Value<Unit>> {
                    override val version: Long = nextVer

                    override fun create(driver: SqlDriver): QueryResult.Value<Unit> {
                        calls.add("create")
                        return QueryResult.Unit
                    }

                    override fun migrate(
                        driver: SqlDriver,
                        oldVersion: Long,
                        newVersion: Long,
                        vararg callbacks: AfterVersion,
                    ): QueryResult.Value<Unit> {
                        calls.add("migrate:$oldVersion->$newVersion")
                        driver.execute(null, "CREATE TABLE migration_probe (id TEXT PRIMARY KEY);", 0)
                        return QueryResult.Unit
                    }
                }

            val db = OmnixDatabase(driver)
            migrationManager.applySchema(driver, db, nextSchema)

            assertEquals(listOf("migrate:$baseVer->$nextVer"), calls)
            assertEquals(nextVer, migrationManager.getCurrentVersion(driver))
            val probeExists =
                driver.executeQuery(
                    identifier = null,
                    sql = "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = 'migration_probe';",
                    mapper = { cursor -> QueryResult.Value(cursor.next().value) },
                    parameters = 0,
                    binders = null,
                ).value
            assertTrue(probeExists)
        }
    }

    @Test
    fun testFailedMigrationRollsBackSchemaAndUserVersion() {
        createInMemoryDriver().use { driver ->
            migrationManager.migrateIfNeeded(driver)
            val db = OmnixDatabase(driver)
            val currentVer = OmnixDatabase.Schema.version
            assertEquals(currentVer, migrationManager.getCurrentVersion(driver))

            val failingSchema =
                object : SqlSchema<QueryResult.Value<Unit>> {
                    override val version: Long = currentVer + 1L

                    override fun create(driver: SqlDriver): QueryResult.Value<Unit> = QueryResult.Unit

                    override fun migrate(
                        driver: SqlDriver,
                        oldVersion: Long,
                        newVersion: Long,
                        vararg callbacks: AfterVersion,
                    ): QueryResult.Value<Unit> {
                        driver.execute(null, "CREATE TABLE should_rollback (id TEXT PRIMARY KEY);", 0)
                        error("Simulated migration failure")
                    }
                }

            assertFailsWith<IllegalStateException> {
                migrationManager.applySchema(driver, db, failingSchema)
            }

            assertEquals(currentVer, migrationManager.getCurrentVersion(driver))
            val rolledBackTableExists =
                driver.executeQuery(
                    identifier = null,
                    sql = "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = 'should_rollback';",
                    mapper = { cursor -> QueryResult.Value(cursor.next().value) },
                    parameters = 0,
                    binders = null,
                ).value
            assertEquals(false, rolledBackTableExists)
        }
    }

    @Test
    fun testNewerSchemaVersionIsRejectedFailFast() {
        createInMemoryDriver().use { driver ->
            migrationManager.migrateIfNeeded(driver)
            val db = OmnixDatabase(driver)
            driver.execute(null, "PRAGMA user_version = 99;", 0)

            val err =
                assertFailsWith<IllegalStateException> {
                    migrationManager.applySchema(driver, db, OmnixDatabase.Schema)
                }
            assertTrue(err.message.orEmpty().contains("99"))
            assertTrue(err.message.orEmpty().contains("${OmnixDatabase.Schema.version}"))
        }
    }

    @Test
    fun testNegativeSchemaVersionIsRejectedFailFast() {
        createInMemoryDriver().use { driver ->
            migrationManager.migrateIfNeeded(driver)
            val db = OmnixDatabase(driver)
            driver.execute(null, "PRAGMA user_version = -1;", 0)

            val err =
                assertFailsWith<IllegalStateException> {
                    migrationManager.applySchema(driver, db, OmnixDatabase.Schema)
                }
            assertTrue(err.message.orEmpty().contains("-1"))
        }
    }

    @Test
    fun testMigrationDisablesForeignKeysDuringTableRebuildAndRestoresThemAfterward() {
        createInMemoryDriver().use { driver ->
            migrationManager.migrateIfNeeded(driver)
            val db = OmnixDatabase(driver)
            driver.execute(null, "CREATE TABLE fk_parent (id TEXT PRIMARY KEY);", 0)
            driver.execute(
                null,
                "CREATE TABLE fk_child (id TEXT PRIMARY KEY, parent_id TEXT NOT NULL REFERENCES fk_parent(id));",
                0,
            )
            driver.execute(null, "INSERT INTO fk_parent (id) VALUES ('p1');", 0)
            driver.execute(null, "INSERT INTO fk_child (id, parent_id) VALUES ('c1', 'p1');", 0)

            val rebuildSchema =
                object : SqlSchema<QueryResult.Value<Unit>> {
                    override val version: Long = 2L

                    override fun create(driver: SqlDriver): QueryResult.Value<Unit> = QueryResult.Unit

                    override fun migrate(
                        driver: SqlDriver,
                        oldVersion: Long,
                        newVersion: Long,
                        vararg callbacks: AfterVersion,
                    ): QueryResult.Value<Unit> {
                        driver.execute(null, "CREATE TABLE fk_parent_new (id TEXT PRIMARY KEY, label TEXT);", 0)
                        driver.execute(null, "INSERT INTO fk_parent_new (id, label) SELECT id, 'migrated' FROM fk_parent;", 0)
                        driver.execute(null, "DROP TABLE fk_parent;", 0)
                        driver.execute(null, "ALTER TABLE fk_parent_new RENAME TO fk_parent;", 0)
                        return QueryResult.Unit
                    }
                }

            migrationManager.applySchema(driver, db, rebuildSchema)

            assertEquals(2L, migrationManager.getCurrentVersion(driver))
            val fkEnabled =
                driver.executeQuery(
                    identifier = null,
                    sql = "PRAGMA foreign_keys;",
                    mapper = { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L) },
                    parameters = 0,
                    binders = null,
                ).value
            assertEquals(1L, fkEnabled)
        }
    }

    @Test
    fun testMigrationWithForeignKeyViolationRollsBackAndRestoresForeignKeys() {
        createInMemoryDriver().use { driver ->
            migrationManager.migrateIfNeeded(driver)
            val db = OmnixDatabase(driver)
            val currentVer = OmnixDatabase.Schema.version
            driver.execute(null, "CREATE TABLE fk_parent (id TEXT PRIMARY KEY);", 0)
            driver.execute(
                null,
                "CREATE TABLE fk_child (id TEXT PRIMARY KEY, parent_id TEXT NOT NULL REFERENCES fk_parent(id));",
                0,
            )

            val brokenFkSchema =
                object : SqlSchema<QueryResult.Value<Unit>> {
                    override val version: Long = currentVer + 1L

                    override fun create(driver: SqlDriver): QueryResult.Value<Unit> = QueryResult.Unit

                    override fun migrate(
                        driver: SqlDriver,
                        oldVersion: Long,
                        newVersion: Long,
                        vararg callbacks: AfterVersion,
                    ): QueryResult.Value<Unit> {
                        driver.execute(null, "INSERT INTO fk_child (id, parent_id) VALUES ('orphan', 'missing_parent');", 0)
                        return QueryResult.Unit
                    }
                }

            val err =
                assertFailsWith<IllegalStateException> {
                    migrationManager.applySchema(driver, db, brokenFkSchema)
                }
            assertTrue(err.message.orEmpty().contains("Foreign key violation"))
            assertEquals(currentVer, migrationManager.getCurrentVersion(driver))

            val fkEnabled =
                driver.executeQuery(
                    identifier = null,
                    sql = "PRAGMA foreign_keys;",
                    mapper = { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L) },
                    parameters = 0,
                    binders = null,
                ).value
            assertEquals(1L, fkEnabled)

            val childCount =
                driver.executeQuery(
                    identifier = null,
                    sql = "SELECT COUNT(*) FROM fk_child;",
                    mapper = { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: -1L else -1L) },
                    parameters = 0,
                    binders = null,
                ).value
            assertEquals(0L, childCount)
        }
    }

    @Test
    fun testMigrationV1ToV2AddsCountryGroupScopeAndBackfillsAllCountries() {
        createInMemoryDriver().use { driver ->
            // Build minimal v1 schema tables needed for catalog_section migration
            driver.execute(null, "CREATE TABLE category_schema (id TEXT PRIMARY KEY, name TEXT NOT NULL);", 0)
            driver.execute(null, "CREATE TABLE country (id TEXT PRIMARY KEY, name TEXT NOT NULL);", 0)
            driver.execute(null, "CREATE TABLE country_group (id TEXT PRIMARY KEY, name TEXT NOT NULL);", 0)
            driver.execute(
                null,
                """
                CREATE TABLE catalog_section (
                    id TEXT PRIMARY KEY,
                    category_id TEXT NOT NULL REFERENCES category_schema(id) ON DELETE CASCADE,
                    country_id TEXT REFERENCES country(id) ON DELETE CASCADE,
                    parent_section_id TEXT REFERENCES catalog_section(id) ON DELETE CASCADE,
                    name TEXT NOT NULL,
                    display_name TEXT,
                    code TEXT,
                    start_year INTEGER,
                    end_year INTEGER,
                    start_date TEXT,
                    end_date TEXT,
                    start_date_num INTEGER,
                    end_date_num INTEGER,
                    effective_start_date TEXT,
                    effective_end_date TEXT,
                    effective_start_date_num INTEGER,
                    effective_end_date_num INTEGER,
                    sort_order INTEGER NOT NULL DEFAULT 0,
                    section_type TEXT NOT NULL DEFAULT 'TEMPORAL',
                    description TEXT,
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP
                );
                """.trimIndent(),
                0,
            )
            driver.execute(null, "INSERT INTO category_schema (id, name) VALUES ('cat_stamps', 'Stamps');", 0)
            driver.execute(null, "INSERT INTO country (id, name) VALUES ('co_gb', 'Great Britain');", 0)
            driver.execute(null, "INSERT INTO country_group (id, name) VALUES ('grp_cw', 'British Commonwealth');", 0)
            driver.execute(
                null,
                "INSERT INTO catalog_section (id, category_id, country_id, name) VALUES ('sec_gb', 'cat_stamps', 'co_gb', 'GB Era');",
                0,
            )
            driver.execute(
                null,
                "INSERT INTO catalog_section (id, category_id, country_id, name) VALUES ('sec_all', 'cat_stamps', NULL, 'Global Era');",
                0,
            )
            driver.execute(null, "PRAGMA user_version = 1;", 0)

            OmnixDatabase.Schema.migrate(driver, 1L, 2L).value

            val gbAllFlag =
                driver.executeQuery(
                    null,
                    "SELECT applies_to_all_countries FROM catalog_section WHERE id = 'sec_gb';",
                    { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) else null) },
                    0,
                ).value
            val globalAllFlag =
                driver.executeQuery(
                    null,
                    "SELECT applies_to_all_countries FROM catalog_section WHERE id = 'sec_all';",
                    { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) else null) },
                    0,
                ).value

            assertEquals(0L, gbAllFlag, "Country-scoped v1 section should migrate with applies_to_all_countries = 0")
            assertEquals(1L, globalAllFlag, "Global v1 section (country_id IS NULL) should migrate with applies_to_all_countries = 1")

            // Verify scope exclusivity trigger prevents setting both country_id and country_group_id
            assertFailsWith<Exception> {
                driver.execute(
                    null,
                    "INSERT INTO catalog_section (id, category_id, country_id, country_group_id, name) VALUES ('sec_bad', 'cat_stamps', 'co_gb', 'grp_cw', 'Bad Scope');",
                    0,
                )
            }
        }
    }

    @Test
    fun testPreExistingOrphanedInventoryFinancialRowIsCleanedBeforeMigrationForeignKeyCheck() {
        createInMemoryDriver().use { driver ->
            // Create current schema then downgrade catalog_section to v1 and inject an orphaned inventory_item_financial row
            OmnixDatabase.Schema.create(driver).value
            driver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
            driver.execute(null, "DROP TRIGGER IF EXISTS trg_catalog_section_scope_insert;", 0)
            driver.execute(null, "DROP TRIGGER IF EXISTS trg_catalog_section_scope_update;", 0)
            driver.execute(null, "DROP INDEX IF EXISTS idx_catalog_section_country_group;", 0)
            driver.execute(null, "ALTER TABLE catalog_section DROP COLUMN applies_to_all_countries;", 0)
            driver.execute(null, "ALTER TABLE catalog_section DROP COLUMN country_group_id;", 0)
            driver.execute(
                null,
                "INSERT INTO inventory_item_financial (inventory_item_id, current_value, currency) VALUES ('missing_inv_item', 15.0, 'GBP');",
                0,
            )
            driver.execute(
                null,
                "INSERT INTO country_group_member (group_id, country_id) VALUES ('missing_group', 'missing_country');",
                0,
            )
            driver.execute(null, "PRAGMA user_version = 1;", 0)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)

            // Opening with DatabaseMigrationManager should clean the orphaned rows and succeed
            migrationManager.migrateIfNeeded(driver)
            assertEquals(OmnixDatabase.Schema.version, migrationManager.getCurrentVersion(driver))

            val orphanCount =
                driver.executeQuery(
                    null,
                    "SELECT COUNT(*) FROM inventory_item_financial WHERE inventory_item_id = 'missing_inv_item';",
                    { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: -1L else -1L) },
                    0,
                ).value
            assertEquals(0L, orphanCount)

            val orphanGroupMemberCount =
                driver.executeQuery(
                    null,
                    "SELECT COUNT(*) FROM country_group_member WHERE group_id = 'missing_group';",
                    { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: -1L else -1L) },
                    0,
                ).value
            assertEquals(0L, orphanGroupMemberCount)
        }
    }

    @Test
    fun testNewForeignKeyViolationOnSecondFkColumnOfSameRowIsStillDetected() {
        createInMemoryDriver().use { driver ->
            migrationManager.migrateIfNeeded(driver)
            val db = OmnixDatabase(driver)
            val currentVer = OmnixDatabase.Schema.version
            driver.execute(null, "CREATE TABLE fk_ref (id TEXT PRIMARY KEY);", 0)
            driver.execute(
                null,
                "CREATE TABLE fk_dual (id TEXT PRIMARY KEY, ref_a TEXT REFERENCES fk_ref(id), ref_b TEXT REFERENCES fk_ref(id));",
                0,
            )
            driver.execute(null, "INSERT INTO fk_ref (id) VALUES ('valid');", 0)
            // Inject a pre-existing violation on ref_a (rowid=1, parent=fk_ref, fkid=1) while ref_b is valid
            driver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
            driver.execute(null, "INSERT INTO fk_dual (id, ref_a, ref_b) VALUES ('row1', 'missing_a', 'valid');", 0)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)

            val schemaBreakingSecondFk =
                object : SqlSchema<QueryResult.Value<Unit>> {
                    override val version: Long = currentVer + 1L

                    override fun create(driver: SqlDriver): QueryResult.Value<Unit> = QueryResult.Unit

                    override fun migrate(
                        driver: SqlDriver,
                        oldVersion: Long,
                        newVersion: Long,
                        vararg callbacks: AfterVersion,
                    ): QueryResult.Value<Unit> {
                        driver.execute(null, "UPDATE fk_dual SET ref_b = 'missing_b' WHERE id = 'row1';", 0)
                        return QueryResult.Unit
                    }
                }

            val err =
                assertFailsWith<IllegalStateException> {
                    migrationManager.applySchema(driver, db, schemaBreakingSecondFk)
                }
            assertTrue(err.message.orEmpty().contains("Foreign key violation"))
            assertEquals(currentVer, migrationManager.getCurrentVersion(driver))
        }
    }

    @Test
    fun testMigratedV1ToV2CatalogSectionSchemaMatchesFreshV2Schema() {
        fun queryCatalogSectionSignature(driver: JdbcSqliteDriver): Map<String, Set<String>> {
            val columns =
                driver.executeQuery(
                    null,
                    "PRAGMA table_info(catalog_section);",
                    { cursor ->
                        val rows = mutableSetOf<String>()
                        while (cursor.next().value) {
                            val name = cursor.getString(1).orEmpty()
                            val type = cursor.getString(2).orEmpty().uppercase()
                            val notNull = cursor.getLong(3) ?: 0L
                            val dflt = cursor.getString(4).orEmpty()
                            val pk = cursor.getLong(5) ?: 0L
                            rows.add("$name|$type|$notNull|$dflt|$pk")
                        }
                        QueryResult.Value(rows.toSet())
                    },
                    0,
                ).value

            val fks =
                driver.executeQuery(
                    null,
                    "PRAGMA foreign_key_list(catalog_section);",
                    { cursor ->
                        val rows = mutableSetOf<String>()
                        while (cursor.next().value) {
                            val table = cursor.getString(2).orEmpty()
                            val from = cursor.getString(3).orEmpty()
                            val to = cursor.getString(4).orEmpty()
                            val onUpdate = cursor.getString(5).orEmpty().uppercase()
                            val onDelete = cursor.getString(6).orEmpty().uppercase()
                            rows.add("$table|$from|$to|$onUpdate|$onDelete")
                        }
                        QueryResult.Value(rows.toSet())
                    },
                    0,
                ).value

            val indexes =
                driver.executeQuery(
                    null,
                    "SELECT name FROM sqlite_master WHERE type = 'index' AND tbl_name = 'catalog_section' AND name NOT LIKE 'sqlite_%';",
                    { cursor ->
                        val rows = mutableSetOf<String>()
                        while (cursor.next().value) {
                            cursor.getString(0)?.let { rows.add(it) }
                        }
                        QueryResult.Value(rows.toSet())
                    },
                    0,
                ).value

            val triggers =
                driver.executeQuery(
                    null,
                    "SELECT name, sql FROM sqlite_master WHERE type = 'trigger' AND tbl_name = 'catalog_section';",
                    { cursor ->
                        val rows = mutableSetOf<String>()
                        while (cursor.next().value) {
                            val name = cursor.getString(0).orEmpty()
                            val normalizedSql = cursor.getString(1).orEmpty().replace(Regex("\\s+"), " ").trim()
                            rows.add("$name|$normalizedSql")
                        }
                        QueryResult.Value(rows.toSet())
                    },
                    0,
                ).value

            return mapOf(
                "columns" to columns,
                "fks" to fks,
                "indexes" to indexes,
                "triggers" to triggers,
            )
        }

        createInMemoryDriver().use { freshDriver ->
            createInMemoryDriver().use { migratedDriver ->
                migrationManager.migrateIfNeeded(freshDriver)

                // Construct a full v1 database by downgrading catalog_section back to v1 and running migrateIfNeeded
                OmnixDatabase.Schema.create(migratedDriver).value
                migratedDriver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
                migratedDriver.execute(null, "DROP TRIGGER IF EXISTS trg_catalog_section_scope_insert;", 0)
                migratedDriver.execute(null, "DROP TRIGGER IF EXISTS trg_catalog_section_scope_update;", 0)
                migratedDriver.execute(null, "DROP INDEX IF EXISTS idx_catalog_section_country_group;", 0)
                migratedDriver.execute(null, "ALTER TABLE catalog_section DROP COLUMN applies_to_all_countries;", 0)
                migratedDriver.execute(null, "ALTER TABLE catalog_section DROP COLUMN country_group_id;", 0)
                migratedDriver.execute(null, "PRAGMA user_version = 1;", 0)
                migratedDriver.execute(null, "PRAGMA foreign_keys = ON;", 0)

                migrationManager.migrateIfNeeded(migratedDriver)

                val freshSig = queryCatalogSectionSignature(freshDriver)
                val migratedSig = queryCatalogSectionSignature(migratedDriver)

                assertEquals(freshSig["columns"], migratedSig["columns"], "catalog_section columns must match fresh v2 schema")
                assertEquals(freshSig["fks"], migratedSig["fks"], "catalog_section foreign keys must match fresh v2 schema")
                assertEquals(freshSig["indexes"], migratedSig["indexes"], "catalog_section indexes must match fresh v2 schema")
                assertEquals(freshSig["triggers"], migratedSig["triggers"], "catalog_section triggers must match fresh v2 schema")

                // Also verify UPDATE trigger enforces scope exclusivity on migrated DB
                migratedDriver.execute(null, "INSERT INTO category_schema (id, code, name) VALUES ('cat1', 'stamps', 'Stamps');", 0)
                migratedDriver.execute(null, "INSERT INTO country (id, name) VALUES ('co1', 'Great Britain');", 0)
                migratedDriver.execute(null, "INSERT INTO country_group (id, name) VALUES ('grp1', 'Commonwealth');", 0)
                migratedDriver.execute(
                    null,
                    "INSERT INTO catalog_section (id, category_id, country_id, name, applies_to_all_countries) VALUES ('s1', 'cat1', 'co1', 'Era', 0);",
                    0,
                )
                assertFailsWith<Exception> {
                    migratedDriver.execute(
                        null,
                        "UPDATE catalog_section SET country_group_id = 'grp1' WHERE id = 's1';",
                        0,
                    )
                }
                assertFailsWith<Exception> {
                    migratedDriver.execute(
                        null,
                        "UPDATE catalog_section SET applies_to_all_countries = 1 WHERE id = 's1';",
                        0,
                    )
                }
            }
        }
    }
}
