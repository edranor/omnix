package org.edranor.omnix.feature.catalog.domain.usecase

import kotlinx.coroutines.flow.firstOrNull
import org.edranor.omnix.domain.query.QueryParser
import org.edranor.omnix.domain.query.SortParser
import org.edranor.omnix.exporter.CsvExporter
import org.edranor.omnix.exporter.JsonExporter
import org.edranor.omnix.feature.catalog.data.*
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel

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
        val sortAst =
            try {
                SortParser(sortQueryStr).parse() ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }

        return if (query.isBlank()) {
            repository.searchByAstPaged(null, limit, 0, catId, sortAst)
        } else {
            try {
                val ast = QueryParser(query).parse() ?: throw IllegalArgumentException("Empty parse result")
                repository.searchByAstPaged(ast, limit, 0, catId, sortAst)
            } catch (e: Exception) {
                repository.searchReferenceItemsPaged(query, limit, 0, catId).firstOrNull() ?: emptyList()
            }
        }
    }

    suspend fun exportCsv(
        categoryId: String,
        query: String,
        sortQueryStr: String,
    ): String? {
        val allItems = getAllItemsForExport(categoryId, query, sortQueryStr)
        return csvExporter?.exportCsv(allItems, categoryId)
    }

    suspend fun exportJson(
        categoryId: String,
        query: String,
        sortQueryStr: String,
        includeImages: Boolean = true,
    ): String? {
        val allItems = getAllItemsForExport(categoryId, query, sortQueryStr)
        return jsonExporter?.exportJson(allItems, categoryId, includeImages)
    }
}
