package org.edranor.omnix.feature.catalog.domain.usecase

import kotlinx.coroutines.flow.firstOrNull
import org.edranor.omnix.exporter.CsvExporter
import org.edranor.omnix.exporter.ExportRedactionOptions
import org.edranor.omnix.exporter.JsonExporter
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository

/**
 * Use case coordinator for exporting filtered catalog items to CSV and JSON formats.
 *
 * @property repository Repository for querying reference items.
 * @property csvExporter Optional CSV export service.
 * @property jsonExporter Optional JSON export service.
 */
class ExportUseCases(
    private val repository: ReferenceItemsRepository,
    private val csvExporter: CsvExporter?,
    private val jsonExporter: JsonExporter?,
) {
    private suspend fun getAllItemsForExport(
        catId: String,
        query: String,
        sortQueryStr: String,
    ): List<ReferenceItemModel> {
        val limit = Long.MAX_VALUE

        return repository.searchReferenceItemsPaged(query, limit, 0, catId).firstOrNull() ?: emptyList()
    }

    /**
     * Exports matching items to a CSV string.
     *
     * @param categoryId Category ID filter.
     * @param query Search query expression.
     * @param sortQueryStr Sort order expression.
     * @param redactionOptions Controls exclusion of potentially copyright-sensitive third-party fields.
     * @param includeImages Whether to preserve image filename/URL metadata in details columns.
     * @param onProgress Optional callback to report export formatting progress.
     * @return Generated CSV text, or null if exporter is unavailable.
     */
    suspend fun exportCsv(
        categoryId: String,
        query: String,
        sortQueryStr: String,
        redactionOptions: ExportRedactionOptions = ExportRedactionOptions.INCLUDE_ALL,
        includeImages: Boolean = true,
        onProgress: ((current: Int, total: Int, message: String) -> Unit)? = null,
    ): String? {
        onProgress?.invoke(0, 0, "Querying catalog records...")
        val allItems = getAllItemsForExport(categoryId, query, sortQueryStr)
        return csvExporter?.exportCsv(allItems, categoryId, redactionOptions, includeImages, onProgress)
    }

    /**
     * Exports matching items to a JSON string.
     *
     * @param categoryId Category ID filter.
     * @param query Search query expression.
     * @param sortQueryStr Sort order expression.
     * @param includeImages Whether to embed binary images as base64 strings.
     * @param datasetIds Optional set of dataset IDs to selectively export, or null for all.
     * @param includeSets Whether to include sets relevant to exported items.
     * @param includeSections Whether to include section definitions.
     * @param redactionOptions Controls exclusion of potentially copyright-sensitive third-party fields.
     * @param onProgress Optional callback to report export preparation progress.
     * @return Generated JSON text, or null if exporter is unavailable.
     */
    suspend fun exportJson(
        categoryId: String,
        query: String,
        sortQueryStr: String,
        includeImages: Boolean = true,
        datasetIds: Set<String>? = null,
        includeSets: Boolean = true,
        includeSections: Boolean = true,
        redactionOptions: ExportRedactionOptions = ExportRedactionOptions.INCLUDE_ALL,
        onProgress: ((current: Int, total: Int, message: String) -> Unit)? = null,
    ): String? {
        onProgress?.invoke(0, 0, "Querying catalog records...")
        val allItems = getAllItemsForExport(categoryId, query, sortQueryStr)
        return jsonExporter?.exportJson(
            items = allItems,
            categoryId = categoryId,
            includeImages = includeImages,
            datasetIds = datasetIds,
            includeSets = includeSets,
            includeSections = includeSections,
            redactionOptions = redactionOptions,
            onProgress = onProgress,
        )
    }
}
