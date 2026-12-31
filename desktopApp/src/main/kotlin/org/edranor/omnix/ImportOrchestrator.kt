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
     * @param includeSoldInventory Whether SOLD items in OCF imports should also create inventory records. Defaults to true.
     * @param skipExisting Whether existing reference items matching by source ref or ID should be skipped instead of overwritten. Defaults to false.
     * @param includeVariants Whether Colnect variant rows (year/mintmark/proof and minor variants) should be imported. Defaults to true.
     * @param directory Directory where the selected files are located. Defaults to [transferDir].
     * @param onProgress Callback receiving detailed progress state with file and item metrics.
     * @param onComplete Callback receiving the total imported count and any extracted application settings.
     */
    @Suppress("NestedBlockDepth", "LongMethod")
    suspend fun runImport(
        selectedFiles: List<String>,
        selectedCustomScriptId: Long? = null,
        includeSoldInventory: Boolean = true,
        skipExisting: Boolean = false,
        includeVariants: Boolean = true,
        directory: String = transferDir,
        onProgress: (ImportProgressState) -> Unit = {},
        onComplete: (Int, Map<String, String>) -> Unit,
    ) {
        var totalImported = 0
        val combinedSettings = mutableMapOf<String, String>()
        val totalFiles = selectedFiles.size

        try {
            for ((index, selectedFile) in selectedFiles.withIndex()) {
                val fileIndex = index + 1
                val filePath = File(directory, selectedFile).absolutePath
                val file = File(filePath)
                var result: org.edranor.omnix.importer.ImportResult? = null

                if (file.exists()) {
                    onProgress(
                        ImportProgressState(
                            currentFileIndex = fileIndex,
                            totalFiles = totalFiles,
                            currentFileName = selectedFile,
                            itemsProcessed = 0,
                            itemsTotal = 0,
                            stageDescription = "Reading file...",
                        ),
                    )

                    val content = file.readText()
                    val declaredTotal = peekDeclaredTotal(content) ?: 0

                    onProgress(
                        ImportProgressState(
                            currentFileIndex = fileIndex,
                            totalFiles = totalFiles,
                            currentFileName = selectedFile,
                            itemsProcessed = 0,
                            itemsTotal = declaredTotal,
                            stageDescription = if (declaredTotal > 0) "Preparing catalog data..." else "Parsing data...",
                        ),
                    )

                    val fileProgress: (Int, Int, String) -> Unit = { itemsDone, itemsTotal, stage ->
                        val effectiveTotal = if (itemsTotal > 0) itemsTotal else declaredTotal
                        onProgress(
                            ImportProgressState(
                                currentFileIndex = fileIndex,
                                totalFiles = totalFiles,
                                currentFileName = selectedFile,
                                itemsProcessed = itemsDone,
                                itemsTotal = effectiveTotal,
                                stageDescription = stage,
                            ),
                        )
                    }

                    val script = selectedCustomScriptId?.let { customScriptRepo.getScriptById(it) }
                    // Suppress intermediate notifications during batch imports to avoid screen flashing
                    val notifyOnCompletion = false
                    if (script != null) {
                        val jsonImporter = createJsonImporter()
                        val jsImporter = org.edranor.omnix.importer.CustomQuickJsImporter(jsonImporter, script.scriptContent)
                        result =
                            jsImporter.importCsv(
                                content,
                                file.name,
                                notifyOnCompletion = notifyOnCompletion,
                                excludeSoldInventory = !includeSoldInventory,
                                skipExisting = skipExisting,
                                onProgress = fileProgress,
                            )
                    } else if (file.extension == "json") {
                        val importer = createJsonImporter()
                        if (org.edranor.omnix.importer.OcfQuickJsImporter.isOcfFormat(content)) {
                            val ocfImporter = org.edranor.omnix.importer.OcfQuickJsImporter(importer)
                            result =
                                ocfImporter.importOcf(
                                    content,
                                    file.name,
                                    notifyOnCompletion = notifyOnCompletion,
                                    excludeSoldInventory = !includeSoldInventory,
                                    skipExisting = skipExisting,
                                    includeVariants = includeVariants,
                                    onProgress = fileProgress,
                                )
                        } else {
                            result =
                                importer.importJson(
                                    content,
                                    notifyOnCompletion = notifyOnCompletion,
                                    skipExisting = skipExisting,
                                    onProgress = fileProgress,
                                )
                        }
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
                        result = importer.importCsv(content, skipExisting = skipExisting, onProgress = fileProgress)
                    } else {
                        val jsonImporter = createJsonImporter()
                        val jsImporter = org.edranor.omnix.importer.ColnectQuickJsImporter(jsonImporter)
                        result =
                            jsImporter.importCsv(
                                content,
                                file.name,
                                notifyOnCompletion = notifyOnCompletion,
                                skipExisting = skipExisting,
                                includeVariants = includeVariants,
                                onProgress = fileProgress,
                            )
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

    private fun peekDeclaredTotal(content: String): Int? {
        val sample = if (content.length > 4096) content.substring(0, 4096) else content
        val match = Regex("""["'](?:total_items|totalItems)["']\s*:\s*(\d+)""").find(sample)
        return match?.groupValues?.get(1)?.toIntOrNull()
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
            conditionsRepository = org.edranor.omnix.feature.referencedata.data.ConditionsRepository(database),
            storefrontRepository = org.edranor.omnix.feature.storefront.data.StorefrontRepositoryImpl(database),
            countryGroupRepository = org.edranor.omnix.feature.referencedata.data.CountryGroupRepository(database),
        )
    }
}
