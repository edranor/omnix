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

package org.edranor.omnix.feature.reports.domain.repository

import kotlinx.coroutines.flow.Flow
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.SavedDatasetModel

/**
 * Domain interface for managing printable page sets, pages, and page elements.
 */
interface PageSetRepository {
    /**
     * Retrieves all page sets synchronously.
     *
     * @return List of [PageSetModel].
     */
    suspend fun getAllPageSets(): List<PageSetModel>

    /**
     * Observes all page sets as a flow.
     *
     * @return Flow emitting list of [PageSetModel].
     */
    fun getAllPageSetsFlow(): Flow<List<PageSetModel>>

    /**
     * Retrieves a page set by its ID.
     *
     * @param id The page set ID.
     * @return [PageSetModel] or null if not found.
     */
    suspend fun getPageSetById(id: String): PageSetModel?

    /**
     * Inserts a new page set record.
     *
     * @param pageSet The page set model to insert.
     */
    suspend fun insertPageSet(pageSet: PageSetModel)

    /**
     * Updates an existing page set record.
     *
     * @param pageSet The updated page set model.
     */
    suspend fun updatePageSet(pageSet: PageSetModel)

    /**
     * Deletes a page set and all child pages by ID.
     *
     * @param id The page set ID to delete.
     */
    suspend fun deletePageSet(id: String)

    /**
     * Retrieves all pages belonging to a page set.
     *
     * @param pageSetId The parent page set ID.
     * @return List of [PageModel].
     */
    suspend fun getPagesForPageSet(pageSetId: String): List<PageModel>

    /**
     * Inserts a new page in a page set.
     *
     * @param page The page model to insert.
     */
    suspend fun insertPage(page: PageModel)

    /**
     * Updates an existing page.
     *
     * @param page The updated page model.
     */
    suspend fun updatePage(page: PageModel)

    /**
     * Deletes a page by ID.
     *
     * @param id The page ID to delete.
     */
    suspend fun deletePage(id: String)

    /**
     * Observes all saved datasets for page set creation.
     *
     * @return Flow emitting list of [SavedDatasetModel].
     */
    fun getAllSavedDatasets(): Flow<List<SavedDatasetModel>>

    /**
     * Retrieves all visual elements on a page.
     *
     * @param pageId The parent page ID.
     * @return List of [PageElementModel].
     */
    suspend fun getElementsForPage(pageId: String): List<PageElementModel>

    /**
     * Inserts a new visual element on a page.
     *
     * @param element The page element to insert.
     */
    suspend fun insertElement(element: PageElementModel)

    /**
     * Updates an existing page element.
     *
     * @param element The updated page element.
     */
    suspend fun updateElement(element: PageElementModel)

    /**
     * Deletes a page element by ID.
     *
     * @param id The page element ID to delete.
     */
    suspend fun deleteElement(id: String)

    /**
     * Batch replaces and saves all elements for a page.
     *
     * @param pageId The page ID.
     * @param elements The list of [PageElementModel] instances.
     */
    suspend fun savePageElements(
        pageId: String,
        elements: List<PageElementModel>,
    )
}

@Deprecated("Use PageSetRepository instead", ReplaceWith("PageSetRepository"))
typealias AlbumRepository = PageSetRepository
