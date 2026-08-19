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

package org.edranor.timbrix.feature.reports.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.edranor.timbrix.database.Page_element
import org.edranor.timbrix.database.Printable_album
import org.edranor.timbrix.database.Printable_page
import org.edranor.timbrix.database.TimbrixDatabase

class AlbumRepository(
    private val database: TimbrixDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val queries = database.albumsQueries

    suspend fun getAllAlbums(): List<Printable_album> =
        withContext(ioDispatcher) {
            queries.getAllPrintableAlbums().executeAsList()
        }

    fun getAllAlbumsFlow(): kotlinx.coroutines.flow.Flow<List<Printable_album>> =
        queries.getAllPrintableAlbums().asFlow().mapToList(ioDispatcher)

    suspend fun getAlbumById(id: String): Printable_album? =
        withContext(ioDispatcher) {
            queries.getPrintableAlbumById(id).executeAsOneOrNull()
        }

    suspend fun insertAlbum(album: Printable_album) =
        withContext(ioDispatcher) {
            database.transaction {
                queries.insertPrintableAlbum(
                    id = album.id,
                    owner_user_id = album.owner_user_id,
                    name = album.name,
                    template_filename = album.template_filename,
                    page_width = album.page_width,
                    page_height = album.page_height,
                    top_margin = album.top_margin,
                    bottom_margin = album.bottom_margin,
                    left_margin = album.left_margin,
                    right_margin = album.right_margin,
                    horizontal_spacing = album.horizontal_spacing,
                    vertical_spacing = album.vertical_spacing,
                    mount_border_size = album.mount_border_size,
                    default_header = album.default_header,
                    default_sub_header = album.default_sub_header,
                    default_footer = album.default_footer,
                    dataset_id = album.dataset_id,
                )
                database.collectiblesQueries.insertLocation(
                    id = "loc_" + org.edranor.timbrix.core.utils.generateUuidString(),
                    owner_user_id = album.owner_user_id,
                    parent_location_id = null,
                    type = "Album",
                    name = album.name,
                    printable_album_id = album.id,
                )
            }
        }

    suspend fun updateAlbum(album: Printable_album) =
        withContext(ioDispatcher) {
            database.transaction {
                queries.updatePrintableAlbum(
                    id = album.id,
                    name = album.name,
                    template_filename = album.template_filename,
                    page_width = album.page_width,
                    page_height = album.page_height,
                    top_margin = album.top_margin,
                    bottom_margin = album.bottom_margin,
                    left_margin = album.left_margin,
                    right_margin = album.right_margin,
                    horizontal_spacing = album.horizontal_spacing,
                    vertical_spacing = album.vertical_spacing,
                    mount_border_size = album.mount_border_size,
                    default_header = album.default_header,
                    default_sub_header = album.default_sub_header,
                    default_footer = album.default_footer,
                    dataset_id = album.dataset_id,
                )
                database.collectiblesQueries.updateLocationNameByAlbumId(
                    name = album.name,
                    printable_album_id = album.id,
                )
            }
        }

    suspend fun deleteAlbum(id: String) =
        withContext(ioDispatcher) {
            queries.deletePrintableAlbum(id)
        }

    suspend fun getPagesForAlbum(albumId: String): List<Printable_page> =
        withContext(ioDispatcher) {
            queries.getPagesForAlbum(albumId).executeAsList()
        }

    suspend fun insertPage(page: Printable_page) =
        withContext(ioDispatcher) {
            queries.insertPrintablePage(
                id = page.id,
                album_id = page.album_id,
                sequence = page.sequence,
                title = page.title,
                header_ = page.header_,
                sub_header = page.sub_header,
                footer = page.footer,
                dataset_id = page.dataset_id,
                template_filename = page.template_filename,
            )
        }

    suspend fun updatePage(page: Printable_page) =
        withContext(ioDispatcher) {
            queries.updatePrintablePage(
                id = page.id,
                sequence = page.sequence,
                title = page.title,
                header_ = page.header_,
                sub_header = page.sub_header,
                footer = page.footer,
                dataset_id = page.dataset_id,
                template_filename = page.template_filename,
            )
        }

    suspend fun deletePage(id: String) =
        withContext(ioDispatcher) {
            queries.deletePrintablePage(id)
        }

    fun getAllSavedDatasets(): Flow<List<org.edranor.timbrix.database.Saved_dataset>> {
        return database.collectiblesQueries.getAllSavedDatasets()
            .asFlow()
            .mapToList(ioDispatcher)
    }

    suspend fun getElementsForPage(pageId: String): List<Page_element> =
        withContext(ioDispatcher) {
            queries.getElementsForPage(pageId).executeAsList()
        }

    suspend fun insertElement(element: Page_element) =
        withContext(ioDispatcher) {
            queries.insertPageElement(
                id = element.id,
                page_id = element.page_id,
                sequence = element.sequence,
                element_type = element.element_type,
                inventory_item_id = element.inventory_item_id,
                reference_item_id = element.reference_item_id,
                width = element.width,
                text_content = element.text_content,
                text_alignment = element.text_alignment,
                h_position = element.h_position,
                v_position = element.v_position,
            )
        }

    suspend fun updateElement(element: Page_element) =
        withContext(ioDispatcher) {
            queries.updatePageElement(
                id = element.id,
                sequence = element.sequence,
                element_type = element.element_type,
                inventory_item_id = element.inventory_item_id,
                reference_item_id = element.reference_item_id,
                width = element.width,
                text_content = element.text_content,
                text_alignment = element.text_alignment,
                h_position = element.h_position,
                v_position = element.v_position,
            )
        }

    suspend fun deleteElement(id: String) =
        withContext(ioDispatcher) {
            queries.deletePageElement(id)
        }

    suspend fun savePageElements(
        pageId: String,
        elements: List<Page_element>,
    ) = withContext(ioDispatcher) {
        database.transaction {
            queries.deleteElementsForPage(pageId)
            elements.forEach { element ->
                queries.insertPageElement(
                    id = element.id,
                    page_id = element.page_id,
                    sequence = element.sequence,
                    element_type = element.element_type,
                    inventory_item_id = element.inventory_item_id,
                    reference_item_id = element.reference_item_id,
                    width = element.width,
                    text_content = element.text_content,
                    text_alignment = element.text_alignment,
                    h_position = element.h_position,
                    v_position = element.v_position,
                )
            }
        }
    }

    suspend fun unmountAndClearLocations(
        inventoryItemId: String,
        keepElementId: String,
    ) = withContext(ioDispatcher) {
        database.transaction {
            queries.unmountInventoryItemFromAllPagesExcept(inventoryItemId, keepElementId)
            database.collectiblesQueries.deleteAllLocationMappingsForInventoryItem(inventoryItemId)
        }
    }
}
