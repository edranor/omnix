package org.edranor.omnix

import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.importer.ColnectImporter
import org.edranor.omnix.importer.OmnixCsvImporter
import org.edranor.omnix.importer.OmnixJsonImporter
import java.io.File

class ImportOrchestrator(
    private val database: OmnixDatabase,
    private val driver: app.cash.sqldelight.db.SqlDriver,
    private val transferDir: String,
) {
    suspend fun runImport(
        selectedFiles: List<String>,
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
                if (file.extension == "json") {
                    val importer =
                        OmnixJsonImporter(
                            org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                                database,
                                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                            ),
                            org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
                            org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                            org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver),
                            org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(database),
                        )
                    result = importer.importJson(content)
                } else if (content.startsWith("Source:Omnix")) {
                    val importer =
                        OmnixCsvImporter(
                            org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                                database,
                                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                            ),
                            org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
                            org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                            org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver),
                            org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(database),
                        )
                    result = importer.importCsv(content)
                } else {
                    if (BuildConfig.USE_COLNECT_PLUGIN) {
                        val externalTools = org.edranor.omnix.core.utils.ExternalToolsLauncher()
                        val pluginPath = java.io.File(externalTools.getDefaultPluginsDir(), "colnect_to_omnix.js").absolutePath
                        val tempJson = java.io.File.createTempFile("colnect_import_", ".json")
                        val args = listOf(pluginPath, "--input", file.absolutePath, "--output", tempJson.absolutePath)
                        // Using executePlugin to launch node script
                        val output = externalTools.executePlugin("node", args, "")
                        if (tempJson.exists()) {
                            val jsonContent = tempJson.readText()
                            if (jsonContent.isNotBlank()) {
                                val importer =
                                    OmnixJsonImporter(
                                        org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                                            database,
                                            org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                                        ),
                                        org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
                                        org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                                        org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver),
                                        org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(database),
                                    )
                                result = importer.importJson(jsonContent)
                            }
                            tempJson.delete()
                        }
                    } else {
                        val importer =
                            ColnectImporter(
                                org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                                    database,
                                    org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                                ),
                                org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                                org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
                                org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver),
                            )
                        result = importer.importCsv(content, file.name)
                    }
                }
            }
            if (result != null) {
                totalImported += result.importedCount
                result.settingsToImport?.let { combinedSettings.putAll(it) }
            }
        }
        onComplete(totalImported, combinedSettings)
    }
}
