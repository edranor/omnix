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

package org.edranor.omnix.feature.reports.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.reports.domain.ReportDefinitionModel
import org.edranor.omnix.feature.reports.domain.ReportExecutionMode
import org.edranor.omnix.feature.reports.domain.ReportOutputFormat
import org.edranor.omnix.feature.reports.domain.ReportType
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReportsRepositoryTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var repository: ReportsRepository

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        database = OmnixDatabase(driver)

        // Seed sample category
        database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
        database.collectiblesQueries.insertCategory("cat_coins", "coins", "Coins", "[]", "[]", null)

        val dispatcher = UnconfinedTestDispatcher()
        repository = ReportsRepositoryImpl(database, dispatcher)
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun testEnsureSystemReportsSeededIsIdempotent() =
        runTest {
            val initial = repository.getAllReportDefinitions().first()
            assertEquals(0, initial.size)

            repository.ensureSystemReportsSeeded()
            val seeded = repository.getAllReportDefinitions().first()
            assertEquals(BuiltInReports.ALL_SYSTEM_REPORTS.size, seeded.size)

            val webShowcase = seeded.find { it.id == "sys_rep_web_showcase" }
            assertNotNull(webShowcase)
            assertTrue(webShowcase.isSystem)
            assertEquals(ReportExecutionMode.SINGLE_FILE, webShowcase.executionMode)
            assertEquals(ReportOutputFormat.HTML, webShowcase.outputFormat)
            assertFalse(webShowcase.triggerCompletionHooks)

            val astroBundle = seeded.find { it.id == "sys_rep_astro_bundle" }
            assertNotNull(astroBundle)
            assertEquals(ReportExecutionMode.DIRECTORY_BUNDLE, astroBundle.executionMode)
            assertEquals(ReportOutputFormat.MARKDOWN, astroBundle.outputFormat)

            // Re-running seeding does not duplicate records
            repository.ensureSystemReportsSeeded()
            val afterSecondSeed = repository.getAllReportDefinitions().first()
            assertEquals(BuiltInReports.ALL_SYSTEM_REPORTS.size, afterSecondSeed.size)
        }

    @Test
    fun testEnsureSystemReportsSeededSyncsOutdatedSystemReports() =
        runTest {
            // Seed initial system reports
            repository.ensureSystemReportsSeeded()

            val original = repository.getReportDefinitionById("sys_rep_web_showcase")
            assertNotNull(original)

            // Favorited by user, but with an old description and outdated template content in DB
            repository.saveReportDefinition(
                original.copy(
                    isFavorite = true,
                    description = "Old Outdated Description",
                    templateContent = "<html>old</html>",
                ),
            )

            val modified = repository.getReportDefinitionById("sys_rep_web_showcase")
            assertNotNull(modified)
            assertEquals("Old Outdated Description", modified.description)
            assertEquals("<html>old</html>", modified.templateContent)
            assertTrue(modified.isFavorite)

            // Re-run ensureSystemReportsSeeded to simulate app upgrade/sync
            repository.ensureSystemReportsSeeded()

            val synced = repository.getReportDefinitionById("sys_rep_web_showcase")
            assertNotNull(synced)
            assertEquals(BuiltInReports.WEB_SHOWCASE_HTML.description, synced.description)
            assertTrue(synced.templateContent.isNotEmpty())
            assertTrue(synced.templateContent != "<html>old</html>")
            // User favorite status must be preserved!
            assertTrue(synced.isFavorite)
        }

    @Test
    fun testSaveAndGetReportDefinitionById() =
        runTest {
            val report =
                ReportDefinitionModel(
                    id = "custom_val_1",
                    categoryId = "cat_stamps",
                    name = "Custom Valuation",
                    description = "Custom appraisal report",
                    reportType = ReportType.VALUATION,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.HTML,
                    templateContent = "<h1>Valuation</h1>",
                    isSystem = false,
                    isFavorite = true,
                    triggerCompletionHooks = false,
                    sortOrder = 5L,
                )

            repository.saveReportDefinition(report)

            val fetched = repository.getReportDefinitionById("custom_val_1")
            assertNotNull(fetched)
            assertEquals("Custom Valuation", fetched.name)
            assertEquals("cat_stamps", fetched.categoryId)
            assertEquals("Stamps", fetched.categoryName)
            assertEquals(ReportType.VALUATION, fetched.reportType)
            assertTrue(fetched.isFavorite)
            assertFalse(fetched.isSystem)
            assertFalse(fetched.triggerCompletionHooks)

            // Update existing report
            val updated = fetched.copy(name = "Updated Custom Valuation", isFavorite = false, triggerCompletionHooks = true)
            repository.saveReportDefinition(updated)

            val fetchedUpdated = repository.getReportDefinitionById("custom_val_1")
            assertNotNull(fetchedUpdated)
            assertEquals("Updated Custom Valuation", fetchedUpdated.name)
            assertFalse(fetchedUpdated.isFavorite)
            assertTrue(fetchedUpdated.triggerCompletionHooks)
        }

    @Test
    fun testGetReportDefinitionsByCategory() =
        runTest {
            // Insert global report (categoryId = null)
            repository.saveReportDefinition(
                ReportDefinitionModel(
                    id = "rep_global",
                    categoryId = null,
                    name = "Global Inventory",
                    templateContent = "<p>all</p>",
                ),
            )
            // Insert stamps report
            repository.saveReportDefinition(
                ReportDefinitionModel(
                    id = "rep_stamps",
                    categoryId = "cat_stamps",
                    name = "Stamps Only",
                    templateContent = "<p>stamps</p>",
                ),
            )
            // Insert coins report
            repository.saveReportDefinition(
                ReportDefinitionModel(
                    id = "rep_coins",
                    categoryId = "cat_coins",
                    name = "Coins Only",
                    templateContent = "<p>coins</p>",
                ),
            )

            // Category stamps query should return global + stamps reports
            val stampsReports = repository.getReportDefinitionsByCategory("cat_stamps").first()
            assertEquals(2, stampsReports.size)
            assertTrue(stampsReports.any { it.id == "rep_global" })
            assertTrue(stampsReports.any { it.id == "rep_stamps" })
            assertFalse(stampsReports.any { it.id == "rep_coins" })

            // Querying with null categoryId returns all
            val allReports = repository.getReportDefinitionsByCategory(null).first()
            assertEquals(3, allReports.size)
        }

    @Test
    fun testToggleFavorite() =
        runTest {
            val report =
                ReportDefinitionModel(
                    id = "rep_fav_test",
                    name = "Favorite Test",
                    templateContent = "<p>test</p>",
                    isFavorite = false,
                )
            repository.saveReportDefinition(report)

            var fetched = repository.getReportDefinitionById("rep_fav_test")
            assertNotNull(fetched)
            assertFalse(fetched.isFavorite)

            repository.toggleFavorite("rep_fav_test")
            fetched = repository.getReportDefinitionById("rep_fav_test")
            assertNotNull(fetched)
            assertTrue(fetched.isFavorite)

            repository.toggleFavorite("rep_fav_test")
            fetched = repository.getReportDefinitionById("rep_fav_test")
            assertNotNull(fetched)
            assertFalse(fetched.isFavorite)
        }

    @Test
    fun testDeleteReportDefinition() =
        runTest {
            val report =
                ReportDefinitionModel(
                    id = "rep_to_delete",
                    name = "Temporary Report",
                    templateContent = "<p>temp</p>",
                )
            repository.saveReportDefinition(report)
            assertNotNull(repository.getReportDefinitionById("rep_to_delete"))

            repository.deleteReportDefinition("rep_to_delete")
            assertNull(repository.getReportDefinitionById("rep_to_delete"))
        }

    @Test
    fun testBuiltInReportsGetAllSystemReportsAndConcurrency() =
        runTest {
            val systemReports = BuiltInReports.getAllSystemReports()
            assertEquals(BuiltInReports.ALL_SYSTEM_REPORTS.size, systemReports.size)
            for (report in systemReports) {
                assertTrue(report.templateContent.isNotBlank(), "Report ${report.id} should have non-blank template")
                assertTrue(
                    report.templateContent != BuiltInReports.PLACEHOLDER_TEMPLATE,
                    "Report ${report.id} should not be placeholder",
                )
            }

            // Concurrent reads of templates to verify thread safety
            val filenames =
                listOf(
                    "templates/web_showcase.omnix",
                    "templates/astro_web_bundle.omnix",
                    "templates/valuation_insurance.omnix",
                    "templates/full_inventory.omnix",
                    "templates/completion_checklist.omnix",
                )
            val loadedTemplates =
                kotlinx.coroutines.coroutineScope {
                    filenames.map { filename ->
                        async {
                            BuiltInReports.loadReportTemplate(filename)
                        }
                    }.map { it.await() }
                }
            for (content in loadedTemplates) {
                assertTrue(content.isNotBlank())
            }

            // Web showcase property now returns cached content
            assertTrue(BuiltInReports.WEB_SHOWCASE_HTML.templateContent != BuiltInReports.PLACEHOLDER_TEMPLATE)
        }

    @Test
    fun testSaveAndRetrieveReportTriggerEvents() =
        runTest {
            val report =
                ReportDefinitionModel(
                    id = "custom_trigger_report_1",
                    name = "Auto Website Showcase",
                    description = "Description",
                    reportType = ReportType.CATALOG,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.HTML,
                    templateContent = "<h1>Web Showcase</h1>",
                    triggerEvents = listOf("CATALOG_CHANGED", "INVENTORY_CHANGED"),
                )

            repository.saveReportDefinition(report)

            val retrieved = repository.getReportDefinitionById("custom_trigger_report_1")
            assertNotNull(retrieved)
            assertEquals(2, retrieved.triggerEvents.size)
            assertTrue(retrieved.triggerEvents.contains("CATALOG_CHANGED"))
            assertTrue(retrieved.triggerEvents.contains("INVENTORY_CHANGED"))

            val reportIdsForCatalog = repository.getReportIdsForTriggerEvent("CATALOG_CHANGED")
            assertEquals(listOf("custom_trigger_report_1"), reportIdsForCatalog)

            val reportIdsForImages = repository.getReportIdsForTriggerEvent("IMAGES_CHANGED")
            assertTrue(reportIdsForImages.isEmpty())

            // Update triggers using setTriggerEventsForReport
            repository.setTriggerEventsForReport("custom_trigger_report_1", listOf("IMAGES_CHANGED"))
            val updated = repository.getReportDefinitionById("custom_trigger_report_1")
            assertNotNull(updated)
            assertEquals(listOf("IMAGES_CHANGED"), updated.triggerEvents)

            // Deleting report removes triggers
            repository.deleteReportDefinition("custom_trigger_report_1")
            assertTrue(repository.getReportIdsForTriggerEvent("IMAGES_CHANGED").isEmpty())
        }

    @Test
    fun testReportCodeLookupAndAutoSlugification() =
        runTest {
            val report1 =
                ReportDefinitionModel(
                    id = "rep_code_test_1",
                    code = "CUSTOM_VALUATION_STAMPS",
                    name = "Custom Valuation for Stamps",
                    templateContent = "<h1>Valuation</h1>",
                )
            repository.saveReportDefinition(report1)

            // Test lookup by code
            val byCode = repository.getReportDefinitionByCode("CUSTOM_VALUATION_STAMPS")
            assertNotNull(byCode)
            assertEquals("rep_code_test_1", byCode.id)
            assertEquals("CUSTOM_VALUATION_STAMPS", byCode.code)

            // Test case-insensitive code lookup
            val byCodeLower = repository.getReportDefinitionByCode("custom_valuation_stamps")
            assertNotNull(byCodeLower)
            assertEquals("rep_code_test_1", byCodeLower.id)

            // Test lookup by name
            val byName = repository.getReportDefinitionByName("Custom Valuation for Stamps")
            assertNotNull(byName)
            assertEquals("rep_code_test_1", byName.id)

            // Test lookup by ref (code, name, id)
            val byRefCode = repository.getReportDefinitionByRef("CUSTOM_VALUATION_STAMPS")
            assertNotNull(byRefCode)
            assertEquals("rep_code_test_1", byRefCode.id)

            val byRefName = repository.getReportDefinitionByRef("Custom Valuation for Stamps")
            assertNotNull(byRefName)
            assertEquals("rep_code_test_1", byRefName.id)

            val byRefId = repository.getReportDefinitionByRef("rep_code_test_1")
            assertNotNull(byRefId)
            assertEquals("rep_code_test_1", byRefId.id)

            // Test auto-generation of code when code is blank
            val reportAuto =
                ReportDefinitionModel(
                    id = "rep_code_auto",
                    code = "",
                    name = "My Awesome Checklist",
                    templateContent = "<h1>Checklist</h1>",
                )
            repository.saveReportDefinition(reportAuto)

            val fetchedAuto = repository.getReportDefinitionById("rep_code_auto")
            assertNotNull(fetchedAuto)
            assertEquals("MY_AWESOME_CHECKLIST", fetchedAuto.code)

            val fetchedByAutoRef = repository.getReportDefinitionByRef("MY_AWESOME_CHECKLIST")
            assertNotNull(fetchedByAutoRef)
            assertEquals("rep_code_auto", fetchedByAutoRef.id)
        }

    @Test
    fun testSaveAndRetrieveTargetScopeAndSortQuery() =
        runTest {
            // Seed sample set
            database.collectiblesQueries.insertCollectibleSet(
                id = "set_jubilee",
                category_id = "cat_stamps",
                country_id = null,
                name = "1935 Silver Jubilee",
                code = "SJ1935",
                set_type = "COMMEMORATIVE",
                description = "Silver Jubilee series",
                start_year = 1935L,
                end_year = 1935L,
                expected_items_count = 4L,
                is_auto_discovered = 0L,
                is_imported = 0L,
                parent_set_id = null,
            )

            val report =
                ReportDefinitionModel(
                    id = "rep_set_scoped",
                    code = "SET_JUBILEE_CHECKLIST",
                    categoryId = "cat_stamps",
                    name = "Silver Jubilee Checklist",
                    targetType = org.edranor.omnix.feature.reports.domain.ReportTargetType.SET,
                    targetSetId = "set_jubilee",
                    sortQuery = "sequence_order ASC, catalog_code ASC",
                    templateContent = "<h1>{{ set.name }}</h1>",
                )
            repository.saveReportDefinition(report)

            val fetched = repository.getReportDefinitionById("rep_set_scoped")
            assertNotNull(fetched)
            assertEquals(org.edranor.omnix.feature.reports.domain.ReportTargetType.SET, fetched.targetType)
            assertEquals("set_jubilee", fetched.targetSetId)
            assertEquals("1935 Silver Jubilee", fetched.targetSetName)
            assertEquals("sequence_order ASC, catalog_code ASC", fetched.sortQuery)
        }

    @Test
    fun testSaveAndFetchReportWithCuratedSupportedFormats() =
        runTest {
            val curatedFormats = listOf(ReportOutputFormat.PDF, ReportOutputFormat.HTML, ReportOutputFormat.CSV)
            val report =
                ReportDefinitionModel(
                    id = "rep_curated_formats",
                    code = "CURATED_FORMATS_TEST",
                    categoryId = "cat_stamps",
                    name = "Curated Formats Test Report",
                    outputFormat = ReportOutputFormat.PDF,
                    supportedFormats = curatedFormats,
                    templateContent = "report { title \"Test\" }",
                )

            repository.saveReportDefinition(report)

            val fetched = repository.getReportDefinitionById("rep_curated_formats")
            assertNotNull(fetched)
            assertEquals(ReportOutputFormat.PDF, fetched.outputFormat)
            assertEquals(curatedFormats, fetched.supportedFormats)
            assertEquals(curatedFormats, fetched.effectiveSupportedFormats)
            assertTrue(fetched.parametersSchema.contains("supported_formats"))
        }

    @Test
    fun testPluginExporterFormatKeyPersistenceInReportDefinition() =
        runTest {
            val keys = listOf("PLUGIN:builtin_react_exporter", "HTML")
            val schema = org.edranor.omnix.feature.reports.domain.injectSupportedFormatKeys("{}", keys)

            val report =
                ReportDefinitionModel(
                    id = "rep_plugin_persisted",
                    code = "PLUGIN_PERSISTED_TEST",
                    name = "Plugin Persisted Test Report",
                    outputFormat = ReportOutputFormat.PLUGIN,
                    templateContent = "report { title \"Test\" }",
                    parametersSchema = schema,
                )

            repository.saveReportDefinition(report)

            val fetched = repository.getReportDefinitionById("rep_plugin_persisted")
            assertNotNull(fetched)
            assertEquals(ReportOutputFormat.PLUGIN, fetched.outputFormat)
            assertEquals(keys, fetched.supportedFormatKeys)
            assertTrue(fetched.parametersSchema.contains("PLUGIN:builtin_react_exporter"))

            val pluginTool =
                org.edranor.omnix.core.domain.tools.CustomTool(
                    id = "builtin_react_exporter",
                    name = "React TSX Component",
                    type = org.edranor.omnix.core.domain.tools.CustomToolType.LOCAL_PLUGIN,
                    path = "node",
                    arguments = "export_react.js",
                    hook = org.edranor.omnix.core.domain.tools.ToolHook.REPORT_EXPORTER,
                    outputExtension = ".tsx",
                )
            val resolved = fetched.resolveEffectiveFormatDescriptors(listOf(pluginTool))
            assertEquals(2, resolved.size)
            assertEquals("PLUGIN:builtin_react_exporter", resolved[0].id)
            assertTrue(resolved[0].isPlugin)
            assertEquals("HTML", resolved[1].id)
        }

    @Test
    fun testConsolidatedInventoryManifestAndGapChecklistCategory() =
        runTest {
            // Built-in definitions
            val manifest = BuiltInReports.FULL_INVENTORY_MANIFEST
            assertEquals("sys_rep_inventory_manifest", manifest.id)
            assertEquals("Complete Inventory Manifest", manifest.name)
            assertEquals(ReportType.INVENTORY, manifest.reportType)
            assertEquals(ReportOutputFormat.CSV, manifest.outputFormat)
            assertTrue(manifest.supportedFormats.contains(ReportOutputFormat.CSV))
            assertTrue(manifest.supportedFormats.contains(ReportOutputFormat.JSON))
            assertTrue(manifest.supportedFormats.contains(ReportOutputFormat.TEXT))

            val checklist = BuiltInReports.COMPLETION_CHECKLIST_HTML
            assertEquals("Catalog Completion & Gap Checklist", checklist.name)
            assertEquals(ReportType.INVENTORY, checklist.reportType)

            // Seed database with legacy reports
            val legacyJson =
                ReportDefinitionModel(
                    id = "sys_rep_inventory_json",
                    code = "INVENTORY_JSON",
                    name = "Complete Inventory Manifest (JSON)",
                    templateContent = "{}",
                    isSystem = true,
                    isFavorite = true,
                )
            val legacyCsv =
                ReportDefinitionModel(
                    id = "sys_rep_inventory_csv",
                    code = "INVENTORY_CSV",
                    name = "Complete Inventory Spreadsheet (CSV)",
                    templateContent = "catalog_code,name",
                    isSystem = true,
                    isFavorite = false,
                )
            repository.saveReportDefinition(legacyJson)
            repository.saveReportDefinition(legacyCsv)

            // Ensure seeding cleans up legacy reports and preserves favorite status on consolidated manifest
            repository.ensureSystemReportsSeeded()
            assertNull(repository.getReportDefinitionById("sys_rep_inventory_json"))
            assertNull(repository.getReportDefinitionById("sys_rep_inventory_csv"))

            val seededManifest = repository.getReportDefinitionById("sys_rep_inventory_manifest")
            assertNotNull(seededManifest)
            assertTrue(seededManifest.isFavorite, "Consolidated manifest should inherit favorite status from legacy report")

            // Test alias resolution via getReportDefinitionByRef
            val byCodeJson = repository.getReportDefinitionByRef("INVENTORY_JSON")
            assertNotNull(byCodeJson)
            assertEquals("sys_rep_inventory_manifest", byCodeJson.id)

            val byCodeCsv = repository.getReportDefinitionByRef("INVENTORY_CSV")
            assertNotNull(byCodeCsv)
            assertEquals("sys_rep_inventory_manifest", byCodeCsv.id)

            val byOldJsonId = repository.getReportDefinitionByRef("sys_rep_inventory_json")
            assertNotNull(byOldJsonId)
            assertEquals("sys_rep_inventory_manifest", byOldJsonId.id)

            val byOldCsvId = repository.getReportDefinitionByRef("sys_rep_inventory_csv")
            assertNotNull(byOldCsvId)
            assertEquals("sys_rep_inventory_manifest", byOldCsvId.id)
        }
}
