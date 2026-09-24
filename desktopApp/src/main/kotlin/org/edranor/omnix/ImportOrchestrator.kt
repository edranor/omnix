package org.edranor.omnix

import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.importer.OmnixCsvImporter
import org.edranor.omnix.importer.OmnixJsonImporter
import java.io.File

/**
 * Orchestrates the execution of batch import routines for CSV and JSON files,
 * delegating to appropriate importers or custom JavaScript processors.
 *
 * @param database The target [OmnixDatabase] instance.
 * @param driver The active SQL Delight database driver.
 * @param transferDir Directory where import files are located.
 * @param customScriptRepo Repository to retrieve user-defined import script plugins.
 * @param settingsRepository Optional settings repository for locating user-configured reference data.
 */
class ImportOrchestrator(
    private val database: OmnixDatabase,
    private val driver: app.cash.sqldelight.db.SqlDriver,
    private val transferDir: String,
    private val customScriptRepo: org.edranor.omnix.importer.CustomScriptRepository,
    private val settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository? = null,
) {
    /**
     * Executes the import for a collection of selected files.
     *
     * @param selectedFiles List of filenames in the transfer directory to import.
     * @param selectedCustomScriptId Optional database ID of a custom script to use for processing.
     * @param onProgress Callback receiving progress count during import.
     * @param onComplete Callback receiving the total imported count and any extracted application settings.
     */
    @Suppress("NestedBlockDepth", "LongMethod")
    suspend fun runImport(
        selectedFiles: List<String>,
        selectedCustomScriptId: Long? = null,
        onProgress: (Int) -> Unit = {},
        onComplete: (Int, Map<String, String>) -> Unit,
    ) {
        var totalImported = 0
        val combinedSettings = mutableMapOf<String, String>()

        for (selectedFile in selectedFiles) {
            val filePath = File(transferDir, selectedFile).absolutePath
            val file = File(filePath)
            var result: org.edranor.omnix.importer.ImportResult? = null
            if (file.exists()) {
                val content = file.readText()
                val script = selectedCustomScriptId?.let { customScriptRepo.getScriptById(it) }
                if (script != null) {
                    val invRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, driver = driver)
                    val jsonImporter =
                        OmnixJsonImporter(
                            org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                                database,
                                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                                settingsRepository = settingsRepository,
                            ),
                            org.edranor.omnix.feature.referencedata.data.CountriesRepository(
                                database,
                                settingsRepository = settingsRepository,
                            ),
                            org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                            org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver),
                            org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(database),
                            invRepo,
                            settingsRepository = settingsRepository,
                            currenciesRepository = org.edranor.omnix.feature.referencedata.data.CurrenciesRepository(database),
                        )
                    val jsImporter = org.edranor.omnix.importer.CustomQuickJsImporter(jsonImporter, script.scriptContent)
                    result = jsImporter.importCsv(content, file.name)
                } else if (file.extension == "json") {
                    val invRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, driver = driver)
                    val importer =
                        OmnixJsonImporter(
                            org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                                database,
                                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                                settingsRepository = settingsRepository,
                            ),
                            org.edranor.omnix.feature.referencedata.data.CountriesRepository(
                                database,
                                settingsRepository = settingsRepository,
                            ),
                            org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                            org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver),
                            org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(database),
                            invRepo,
                            settingsRepository = settingsRepository,
                            currenciesRepository = org.edranor.omnix.feature.referencedata.data.CurrenciesRepository(database),
                        )
                    result = importer.importJson(content)
                } else if (file.extension == "csv" && OmnixCsvImporter.isOmnixFormat(content)) {
                    val importer =
                        OmnixCsvImporter(
                            org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                                database,
                                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                                settingsRepository = settingsRepository,
                            ),
                            org.edranor.omnix.feature.referencedata.data.CountriesRepository(
                                database,
                                settingsRepository = settingsRepository,
                            ),
                            org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                            org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver),
                            org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(database),
                        )
                    result = importer.importCsv(content)
                } else {
                    val invRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, driver = driver)
                    val jsonImporter =
                        OmnixJsonImporter(
                            org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                                database,
                                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                                settingsRepository = settingsRepository,
                            ),
                            org.edranor.omnix.feature.referencedata.data.CountriesRepository(
                                database,
                                settingsRepository = settingsRepository,
                            ),
                            org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                            org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver),
                            org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(database),
                            invRepo,
                            settingsRepository = settingsRepository,
                            currenciesRepository = org.edranor.omnix.feature.referencedata.data.CurrenciesRepository(database),
                        )
                    val jsImporter = org.edranor.omnix.importer.ColnectQuickJsImporter(jsonImporter)
                    result = jsImporter.importCsv(content, file.name)
                }
            }
            if (result != null) {
                totalImported += result.importedCount
                result.settingsToImport?.let { combinedSettings.putAll(it) }
            }
        }
        val variantsRepo = org.edranor.omnix.feature.catalog.data.VariantsRepository(database)
        variantsRepo.normalizeMinorVariantRoots()
        onComplete(totalImported, combinedSettings)
    }
}
