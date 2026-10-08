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
 * @param appEventBus Event bus for publishing import completion and reference item update notifications.
 */
class ImportOrchestrator(
    private val database: OmnixDatabase,
    private val driver: app.cash.sqldelight.db.SqlDriver,
    private val transferDir: String,
    private val customScriptRepo: org.edranor.omnix.importer.CustomScriptRepository,
    private val settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository? = null,
    private val appEventBus: org.edranor.omnix.core.eventbus.AppEventBus =
        org.edranor.omnix.data.repository.DatabaseSettingsEventBus,
) {
    /**
     * Executes the import for a collection of selected files.
     *
     * @param selectedFiles List of filenames in the transfer directory to import.
     * @param selectedCustomScriptId Optional database ID of a custom script to use for processing.
     * @param directory Directory where the selected files are located. Defaults to [transferDir].
     * @param onProgress Callback receiving current file index (1-based), total count, and current file name.
     * @param onComplete Callback receiving the total imported count and any extracted application settings.
     */
    @Suppress("NestedBlockDepth", "LongMethod")
    suspend fun runImport(
        selectedFiles: List<String>,
        selectedCustomScriptId: Long? = null,
        directory: String = transferDir,
        onProgress: (current: Int, total: Int, fileName: String) -> Unit = { _, _, _ -> },
        onComplete: (Int, Map<String, String>) -> Unit,
    ) {
        var totalImported = 0
        val combinedSettings = mutableMapOf<String, String>()
        val totalFiles = selectedFiles.size

        try {
            for ((index, selectedFile) in selectedFiles.withIndex()) {
                onProgress(index + 1, totalFiles, selectedFile)
                val filePath = File(directory, selectedFile).absolutePath
                val file = File(filePath)
                var result: org.edranor.omnix.importer.ImportResult? = null
                if (file.exists()) {
                    val content = file.readText()
                    val script = selectedCustomScriptId?.let { customScriptRepo.getScriptById(it) }
                    // Suppress intermediate notifications during batch imports to avoid screen flashing
                    val notifyOnCompletion = false
                    if (script != null) {
                        val jsonImporter = createJsonImporter()
                        val jsImporter = org.edranor.omnix.importer.CustomQuickJsImporter(jsonImporter, script.scriptContent)
                        result = jsImporter.importCsv(content, file.name, notifyOnCompletion = notifyOnCompletion)
                    } else if (file.extension == "json") {
                        val importer = createJsonImporter()
                        result = importer.importJson(content, notifyOnCompletion = notifyOnCompletion)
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
                        val jsonImporter = createJsonImporter()
                        val jsImporter = org.edranor.omnix.importer.ColnectQuickJsImporter(jsonImporter)
                        result = jsImporter.importCsv(content, file.name, notifyOnCompletion = notifyOnCompletion)
                    }
                }
                if (result != null) {
                    totalImported += result.importedCount
                    result.settingsToImport?.let { combinedSettings.putAll(it) }
                }
            }
        } finally {
            val variantsRepo = org.edranor.omnix.feature.catalog.data.VariantsRepository(database)
            variantsRepo.normalizeMinorVariantRoots()
            if (totalImported > 0) {
                appEventBus.notifyReferenceItemUpdated()
            }
            onComplete(totalImported, combinedSettings)
        }
    }

    private fun createJsonImporter(): OmnixJsonImporter {
        val invRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, driver = driver)
        val variantsRepo = org.edranor.omnix.feature.catalog.data.VariantsRepository(database)
        val imageRepo = org.edranor.omnix.feature.catalog.data.ImageRepository(database)
        val savedDatasetsRepo = org.edranor.omnix.feature.catalog.data.SavedDatasetsRepository(database)
        return OmnixJsonImporter(
            categoriesRepository =
                org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                    database,
                    org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                    settingsRepository = settingsRepository,
                ),
            countriesRepository =
                org.edranor.omnix.feature.referencedata.data.CountriesRepository(
                    database,
                    settingsRepository = settingsRepository,
                ),
            publishersRepository = org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
            referenceItemsRepository = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver),
            dataSourcesRepository = org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(database),
            inventoryRepository = invRepo,
            variantsRepository = variantsRepo,
            imageRepository = imageRepo,
            settingsRepository = settingsRepository,
            currenciesRepository = org.edranor.omnix.feature.referencedata.data.CurrenciesRepository(database),
            savedDatasetsRepository = savedDatasetsRepo,
            collectibleSetRepository = org.edranor.omnix.feature.catalog.data.CollectibleSetRepository(database),
            catalogSectionRepository = org.edranor.omnix.feature.catalog.data.CatalogSectionRepositoryImpl(database),
        )
    }
}
