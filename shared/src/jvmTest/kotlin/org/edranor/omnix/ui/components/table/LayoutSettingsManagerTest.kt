@file:OptIn(
    kotlinx.coroutines.ExperimentalCoroutinesApi::class,
    kotlinx.serialization.ExperimentalSerializationApi::class,
)

package org.edranor.omnix.ui.components.table

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.LayoutBlueprint
import org.edranor.omnix.feature.catalog.domain.LayoutField
import org.edranor.omnix.feature.catalog.domain.LayoutScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LayoutSettingsManagerTest {
    private lateinit var database: OmnixDatabase
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var dbSettingsRepo: DatabaseSettingsRepository
    private lateinit var manager: LayoutSettingsManager

    @BeforeTest
    fun setup() {
        val dispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(dispatcher)
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        dbSettingsRepo = DatabaseSettingsRepository(database, dispatcher)
        manager = LayoutSettingsManager(null, dbSettingsRepo)
    }

    @AfterTest
    fun teardown() {
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testSaveAndLoadLayoutDatabaseRoundTrip() {
        val blueprint =
            LayoutBlueprint(
                categoryId = "cat_1",
                scope = LayoutScope.CATALOG_LIST_TABLE,
                template =
                    listOf(
                        LayoutField(name = "Title", visible = true, weight = 2.0f, alignment = "center"),
                    ),
                properties = mapOf("columnSpacing" to "24.0"),
            )

        manager.saveLayout(blueprint)
        val loaded = manager.loadLayout("cat_1", LayoutScope.CATALOG_LIST_TABLE, "stamps")

        assertEquals("cat_1", loaded.categoryId)
        assertEquals(LayoutScope.CATALOG_LIST_TABLE, loaded.scope)
        assertEquals(1, loaded.template.size)
        assertEquals("Title", loaded.template[0].name)
        assertEquals(2.0f, loaded.template[0].weight)
        assertEquals("24.0", loaded.properties["columnSpacing"])
    }

    @Test
    fun testMissingDatabaseKeyFallsBackToFactory() {
        val loaded = manager.loadLayout("cat_missing", LayoutScope.CATALOG_LIST_TABLE, "stamps")
        assertTrue(loaded.template.isNotEmpty())
    }

    @Test
    fun testCorruptedDatabaseRecordFallsBackToFactory() {
        val key = manager.getSettingKey(LayoutScope.CATALOG_LIST_TABLE, "cat_bad")
        dbSettingsRepo.upsertSetting(key, "{ invalid json }")

        val loaded = manager.loadLayout("cat_bad", LayoutScope.CATALOG_LIST_TABLE, "stamps")
        assertTrue(loaded.template.isNotEmpty())
    }

    @Test
    fun testResetLayoutDeletesDatabaseEntry() {
        val blueprint = LayoutBlueprint("cat_reset", LayoutScope.CATALOG_LIST_TABLE, emptyList())
        manager.saveLayout(blueprint)
        assertNotNull(dbSettingsRepo.getSetting(manager.getSettingKey(LayoutScope.CATALOG_LIST_TABLE, "cat_reset")))

        manager.resetLayout("cat_reset", LayoutScope.CATALOG_LIST_TABLE)
        val key = manager.getSettingKey(LayoutScope.CATALOG_LIST_TABLE, "cat_reset")
        assertNull(dbSettingsRepo.getSetting(key))
    }

    @Test
    fun testResetAllLayoutsDeletesAllScopes() {
        LayoutScope.entries.forEach { scope ->
            manager.saveLayout(LayoutBlueprint("cat_all", scope, emptyList()))
            assertNotNull(dbSettingsRepo.getSetting(manager.getSettingKey(scope, "cat_all")))
        }

        manager.resetAllLayouts("cat_all")

        LayoutScope.entries.forEach { scope ->
            assertNull(dbSettingsRepo.getSetting(manager.getSettingKey(scope, "cat_all")))
        }
    }

    @Test
    fun testLoadCardSettingsWithExplicitLabelWidth() {
        val blueprint =
            LayoutBlueprint(
                categoryId = "cat_card_1",
                scope = LayoutScope.CATALOG_LIST_CARD,
                template = emptyList(),
                properties = mapOf("labelWidth" to "110.0"),
            )
        manager.saveLayout(blueprint)

        val cardSettings = manager.loadCardSettings("cat_card_1", LayoutScope.CATALOG_LIST_CARD, emptyList(), "stamps")
        assertEquals(110.0f, cardSettings.labelWidth)
        assertEquals(110.0f, cardSettings.labelColumnWidth)
        assertEquals(110.0f, cardSettings.columnWidth)
    }

    @Test
    fun testLoadCardSettingsWithLabelColumnWidthFallback() {
        val blueprint =
            LayoutBlueprint(
                categoryId = "cat_card_2",
                scope = LayoutScope.CATALOG_LIST_CARD,
                template = emptyList(),
                properties = mapOf("labelColumnWidth" to "95.5"),
            )
        manager.saveLayout(blueprint)

        val cardSettings = manager.loadCardSettings("cat_card_2", LayoutScope.CATALOG_LIST_CARD, emptyList(), "stamps")
        assertEquals(95.5f, cardSettings.labelWidth)
        assertEquals(95.5f, cardSettings.labelColumnWidth)
        assertEquals(95.5f, cardSettings.columnWidth)
    }

    @Test
    fun testLoadCardSettingsWithColumnWidthFallback() {
        val blueprint =
            LayoutBlueprint(
                categoryId = "cat_card_3",
                scope = LayoutScope.CATALOG_LIST_CARD,
                template = emptyList(),
                properties = mapOf("columnWidth" to "105.0"),
            )
        manager.saveLayout(blueprint)

        val cardSettings = manager.loadCardSettings("cat_card_3", LayoutScope.CATALOG_LIST_CARD, emptyList(), "stamps")
        assertEquals(105.0f, cardSettings.labelWidth)
        assertEquals(105.0f, cardSettings.labelColumnWidth)
        assertEquals(105.0f, cardSettings.columnWidth)
    }

    @Test
    fun testLoadCardSettingsDefaultFallback() {
        val blueprint =
            LayoutBlueprint(
                categoryId = "cat_card_default",
                scope = LayoutScope.CATALOG_LIST_CARD,
                template = emptyList(),
                properties = emptyMap(),
            )
        manager.saveLayout(blueprint)

        val cardSettings = manager.loadCardSettings("cat_card_default", LayoutScope.CATALOG_LIST_CARD, emptyList(), "stamps")
        assertEquals(80.0f, cardSettings.labelWidth)
        assertEquals(80.0f, cardSettings.labelColumnWidth)
        assertEquals(80.0f, cardSettings.columnWidth)
    }

    @Test
    fun testUpdateLayoutPropertyLabelWidthPersists() {
        val blueprint =
            LayoutBlueprint(
                categoryId = "cat_card_update",
                scope = LayoutScope.CATALOG_LIST_CARD,
                template = emptyList(),
                properties = mapOf("labelWidth" to "80.0"),
            )
        manager.saveLayout(blueprint)

        manager.updateLayoutProperty(
            categoryId = "cat_card_update",
            scope = LayoutScope.CATALOG_LIST_CARD,
            propertyKey = "labelWidth",
            value = "125.0",
        )

        val updated = manager.loadCardSettings("cat_card_update", LayoutScope.CATALOG_LIST_CARD, emptyList(), "stamps")
        assertEquals(125.0f, updated.labelWidth)
    }
}
