package org.edranor.omnix.feature.catalog.domain.usecase

import kotlinx.coroutines.flow.firstOrNull
import org.edranor.omnix.domain.query.QueryParser
import org.edranor.omnix.domain.query.SortParser
import org.edranor.omnix.feature.catalog.data.*
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel

class SearchUseCases(
    private val repository: ReferenceItemsRepository,
) {
    suspend fun searchReferenceItems(
        query: String,
        categoryId: String?,
    ): List<ReferenceItemModel> {
        if (query.isBlank()) return emptyList()
        return try {
            val ast = QueryParser(query).parse()
            if (ast != null) {
                repository.searchByAstPaged(ast, 50, 0, categoryId, emptyList())
            } else {
                repository.searchReferenceItemsPaged(query, 50, 0, categoryId).firstOrNull() ?: emptyList()
            }
        } catch (e: Exception) {
            repository.searchReferenceItemsPaged(query, 50, 0, categoryId).firstOrNull() ?: emptyList()
        }
    }

    suspend fun getMatchCount(
        query: String,
        categoryId: String?,
    ): Long {
        if (query.isBlank()) {
            return repository.getReferenceItemsCount(categoryId).firstOrNull() ?: 0L
        }
        return try {
            val ast = QueryParser(query).parse() ?: throw IllegalArgumentException("Empty parse result")
            repository.searchByAstCount(ast, categoryId)
        } catch (e: Exception) {
            repository.searchReferenceItemsCount(query, categoryId).firstOrNull() ?: 0L
        }
    }

    suspend fun searchPaged(
        query: String,
        categoryId: String?,
        sortQueryStr: String,
        pageSize: Long,
        offset: Long,
    ): List<ReferenceItemModel> {
        val sortAst =
            try {
                SortParser(sortQueryStr).parse() ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
        if (query.isBlank()) {
            return repository.searchByAstPaged(null, pageSize, offset, categoryId, sortAst)
        } else {
            return try {
                val ast = QueryParser(query).parse() ?: throw IllegalArgumentException("Empty parse result")
                repository.searchByAstPaged(ast, pageSize, offset, categoryId, sortAst)
            } catch (e: Exception) {
                repository.searchReferenceItemsPaged(query, pageSize, offset, categoryId).firstOrNull() ?: emptyList()
            }
        }
    }
}
