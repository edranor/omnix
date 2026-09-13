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
import org.edranor.omnix.feature.reports.domain.AlbumModel
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.SavedDatasetModel

/**
 * Domain interface for managing printable albums, pages, and page elements.
 */
interface AlbumRepository {
    /**
     * Retrieves all albums synchronously.
     *
     * @return List of [AlbumModel].
     */
    suspend fun getAllAlbums(): List<AlbumModel>

    /**
     * Observes all albums as a flow.
     *
     * @return Flow emitting list of [AlbumModel].
     */
    fun getAllAlbumsFlow(): Flow<List<AlbumModel>>

    /**
     * Retrieves an album by its ID.
     *
     * @param id The album ID.
     * @return [AlbumModel] or null if not found.
     */
    suspend fun getAlbumById(id: String): AlbumModel?

    /**
     * Inserts a new album record.
     *
     * @param album The album model to insert.
     */
    suspend fun insertAlbum(album: AlbumModel)

    /**
     * Updates an existing album record.
     *
     * @param album The updated album model.
     */
    suspend fun updateAlbum(album: AlbumModel)

    /**
     * Deletes an album and all child pages by ID.
     *
     * @param id The album ID to delete.
     */
    suspend fun deleteAlbum(id: String)

    /**
     * Retrieves all pages belonging to an album.
     *
     * @param albumId The parent album ID.
     * @return List of [PageModel].
     */
    suspend fun getPagesForAlbum(albumId: String): List<PageModel>

    /**
     * Inserts a new page in an album.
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
     * Observes all saved datasets for album creation.
     *
     * @return Flow emitting list of [SavedDatasetModel].
     */
    fun getAllSavedDatasets(): Flow<List<SavedDatasetModel>>

    /**
     * Retrieves all visual elements on an album page.
     *
     * @param pageId The parent page ID.
     * @return List of [PageElementModel].
     */
    suspend fun getElementsForPage(pageId: String): List<PageElementModel>

    /**
     * Inserts a new visual element on an album page.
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

    /**
     * Unmounts an inventory item from any elements other than [keepElementId] and clears location.
     *
     * @param inventoryItemId The inventory item ID.
     * @param keepElementId The element ID that should retain the mount.
     */
    suspend fun unmountAndClearLocations(
        inventoryItemId: String,
        keepElementId: String,
    )
}
