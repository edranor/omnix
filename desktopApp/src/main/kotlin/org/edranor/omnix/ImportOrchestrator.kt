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
    private val customScriptRepo: org.edranor.omnix.importer.CustomScriptRepository,
) {
    @Suppress("NestedBlockDepth")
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
                    val jsonImporter =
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
                    val jsImporter = org.edranor.omnix.importer.CustomQuickJsImporter(jsonImporter, script.script_content)
                    result = jsImporter.importCsv(content, file.name)
                } else if (file.extension == "json") {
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
                        val jsonImporter =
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
                        val jsImporter = org.edranor.omnix.importer.ColnectQuickJsImporter(jsonImporter)
                        result = jsImporter.importCsv(content, file.name)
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
