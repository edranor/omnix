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
        assertEquals(230.0f, cardSettings.columnWidth)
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
        assertEquals(230.0f, cardSettings.columnWidth)
    }

    @Test
    fun testLoadCardSettingsWithExplicitColumnWidth() {
        val blueprint =
            LayoutBlueprint(
                categoryId = "cat_card_3",
                scope = LayoutScope.CATALOG_LIST_CARD,
                template = emptyList(),
                properties = mapOf("columnWidth" to "280.0"),
            )
        manager.saveLayout(blueprint)

        val cardSettings = manager.loadCardSettings("cat_card_3", LayoutScope.CATALOG_LIST_CARD, emptyList(), "stamps")
        assertEquals(80.0f, cardSettings.labelWidth)
        assertEquals(80.0f, cardSettings.labelColumnWidth)
        assertEquals(280.0f, cardSettings.columnWidth)
        assertEquals(280.0f, cardSettings.cardColumnWidth)
    }

    @Test
    fun testLoadCardSettingsWithCardColumnWidthFallback() {
        val blueprint =
            LayoutBlueprint(
                categoryId = "cat_card_3b",
                scope = LayoutScope.CATALOG_LIST_CARD,
                template = emptyList(),
                properties = mapOf("cardColumnWidth" to "310.0"),
            )
        manager.saveLayout(blueprint)

        val cardSettings = manager.loadCardSettings("cat_card_3b", LayoutScope.CATALOG_LIST_CARD, emptyList(), "stamps")
        assertEquals(80.0f, cardSettings.labelWidth)
        assertEquals(310.0f, cardSettings.columnWidth)
        assertEquals(310.0f, cardSettings.cardColumnWidth)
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
        assertEquals(230.0f, cardSettings.columnWidth)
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

    @Test
    fun testUpdateLayoutPropertyColumnWidthPersists() {
        val blueprint =
            LayoutBlueprint(
                categoryId = "cat_card_update_col",
                scope = LayoutScope.CATALOG_LIST_CARD,
                template = emptyList(),
                properties = mapOf("columnWidth" to "230.0"),
            )
        manager.saveLayout(blueprint)

        manager.updateLayoutProperty(
            categoryId = "cat_card_update_col",
            scope = LayoutScope.CATALOG_LIST_CARD,
            propertyKey = "columnWidth",
            value = "320.0",
        )

        val updated = manager.loadCardSettings("cat_card_update_col", LayoutScope.CATALOG_LIST_CARD, emptyList(), "stamps")
        assertEquals(320.0f, updated.columnWidth)
    }

    @Test
    fun testSaveAndLoadLayoutWithWrapAndReserveSpace() {
        val blueprint =
            LayoutBlueprint(
                categoryId = "cat_wrap_rs",
                scope = LayoutScope.CATALOG_LIST_CARD,
                template =
                    listOf(
                        LayoutField(
                            name = "Description",
                            visible = true,
                            wrap = true,
                            reserveSpace = true,
                        ),
                        LayoutField(
                            name = "Country",
                            visible = true,
                            wrap = false,
                            reserveSpace = false,
                        ),
                    ),
            )

        manager.saveLayout(blueprint)
        val loaded = manager.loadLayout("cat_wrap_rs", LayoutScope.CATALOG_LIST_CARD, "stamps")

        assertEquals(2, loaded.template.size)
        val desc = loaded.template.first { it.name == "Description" }
        assertTrue(desc.wrap)
        assertTrue(desc.reserveSpace)

        val country = loaded.template.first { it.name == "Country" }
        kotlin.test.assertFalse(country.wrap)
        kotlin.test.assertFalse(country.reserveSpace)
    }

    @Test
    fun testUpdateFieldWrapAndReserveSpacePersistsToCardSettings() {
        val allColumns =
            listOf(
                TableColumn.CoreDetail("desc", "Description"),
                TableColumn.CoreDetail("country", "Country"),
            )

        val blueprint =
            LayoutBlueprint(
                categoryId = "cat_update_wrap",
                scope = LayoutScope.CATALOG_LIST_CARD,
                template =
                    listOf(
                        LayoutField(name = "Description", visible = true, wrap = false, reserveSpace = false),
                    ),
            )
        manager.saveLayout(blueprint)

        manager.updateFieldWrap("cat_update_wrap", LayoutScope.CATALOG_LIST_CARD, "desc", true, "stamps")
        manager.updateFieldReserveSpace("cat_update_wrap", LayoutScope.CATALOG_LIST_CARD, "desc", true, "stamps")

        val cardSettings = manager.loadCardSettings("cat_update_wrap", LayoutScope.CATALOG_LIST_CARD, allColumns, "stamps")
        assertEquals(true, cardSettings.fieldWraps["desc"])
        assertEquals(true, cardSettings.fieldReserveSpaces["desc"])
    }

    @Test
    fun testUpdateFieldWrapAndReserveSpace_normalizesLegacyNames_avoidsDuplicates() {
        val blueprint =
            LayoutBlueprint(
                categoryId = "cat_legacy_wrap",
                scope = LayoutScope.CATALOG_LIST_CARD,
                template =
                    listOf(
                        LayoutField(name = "catalog_code", visible = true, wrap = false, reserveSpace = false),
                    ),
            )
        manager.saveLayout(blueprint)

        // Update using canonical column ID "Catalog Ref"
        manager.updateFieldWrap("cat_legacy_wrap", LayoutScope.CATALOG_LIST_CARD, "Catalog Ref", true, "stamps")
        manager.updateFieldReserveSpace("cat_legacy_wrap", LayoutScope.CATALOG_LIST_CARD, "Catalog Ref", true, "stamps")

        val loaded = manager.loadLayout("cat_legacy_wrap", LayoutScope.CATALOG_LIST_CARD, "stamps")
        // Must update existing entry and not create a duplicate!
        assertEquals(1, loaded.template.size)
        assertEquals("Catalog Ref", loaded.template[0].name)
        assertTrue(loaded.template[0].wrap)
        assertTrue(loaded.template[0].reserveSpace)
    }

    @Test
    fun testMergeWithAllColumns_preservesWrapAndReserveSpaceDefaults() {
        val allColumns =
            listOf(
                TableColumn.CoreDetail("country", "Country", wrap = true, reserveSpace = true),
                TableColumn.DynamicDetail("CustomProp", wrap = true, reserveSpace = false),
            )

        // Blueprint has no template entries
        val blueprint =
            LayoutBlueprint(
                categoryId = "cat_defaults_wrap",
                scope = LayoutScope.CATALOG_LIST_CARD,
                template = emptyList(),
            )
        manager.saveLayout(blueprint)

        val cardSettings = manager.loadCardSettings("cat_defaults_wrap", LayoutScope.CATALOG_LIST_CARD, allColumns, "stamps")
        assertEquals(true, cardSettings.fieldWraps["country"])
        assertEquals(true, cardSettings.fieldReserveSpaces["country"])
        assertEquals(true, cardSettings.fieldWraps["CustomProp"])
        assertEquals(false, cardSettings.fieldReserveSpaces["CustomProp"])
    }

    @Test
    fun testLoadFieldWrapsAndReserveSpaces_withAllColumnsAndNormalizedNames() {
        val allColumns =
            listOf(
                TableColumn.CoreDetail("Catalog Ref", "Catalog Ref", coreMapping = "catalog_code"),
                TableColumn.CoreDetail("country", "Country", wrap = true, reserveSpace = true),
            )

        val blueprint =
            LayoutBlueprint(
                categoryId = "cat_load_wraps",
                scope = LayoutScope.CATALOG_LIST_CARD,
                template =
                    listOf(
                        LayoutField(name = "catalog_code", wrap = true, reserveSpace = true),
                    ),
            )
        manager.saveLayout(blueprint)

        val wraps = manager.loadFieldWraps("cat_load_wraps", LayoutScope.CATALOG_LIST_CARD, "stamps", allColumns)
        assertEquals(true, wraps["catalog_code"])
        assertEquals(true, wraps["Catalog Ref"])
        assertEquals(true, wraps["country"])

        val reserveSpaces = manager.loadFieldReserveSpaces("cat_load_wraps", LayoutScope.CATALOG_LIST_CARD, "stamps", allColumns)
        assertEquals(true, reserveSpaces["catalog_code"])
        assertEquals(true, reserveSpaces["Catalog Ref"])
        assertEquals(true, reserveSpaces["country"])
    }
}
