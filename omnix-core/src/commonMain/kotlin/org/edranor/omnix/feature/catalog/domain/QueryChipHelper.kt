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

package org.edranor.omnix.feature.catalog.domain

import kotlinx.coroutines.CancellationException
import org.edranor.omnix.domain.query.QueryExpr
import org.edranor.omnix.domain.query.QueryParser
import org.edranor.omnix.domain.query.SortExpr
import org.edranor.omnix.domain.query.SortParser

/**
 * Utility for parsing search and sort queries into UI chips.
 */
object QueryChipHelper {
    /**
     * Parses a sort expression query string into a list of [SortExpr] chips.
     *
     * @param query Sort expression string.
     * @return List of parsed [SortExpr] elements.
     */
    fun parseSortChips(query: String): List<SortExpr> {
        return try {
            SortParser(query).parse()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Parses a search query string into a flattened list of query expression chips and connectors.
     *
     * @param query Search query string.
     * @return List of [QueryExpr] or string elements representing the chip hierarchy.
     */
    fun parseSearchChips(query: String): List<Any> {
        return try {
            val ast = QueryParser(query).parse()
            flattenAst(ast)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (query.isNotBlank()) listOf(query) else emptyList()
        }
    }

    private fun flattenAst(ast: QueryExpr?): List<Any> {
        if (ast == null) return emptyList()
        return when (ast) {
            is QueryExpr.And -> flattenAst(ast.left) + flattenAst(ast.right)
            is QueryExpr.Or -> flattenAst(ast.left) + listOf("OR") + flattenAst(ast.right)
            else -> listOf(ast)
        }
    }
}
