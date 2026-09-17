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

package org.edranor.omnix.feature.reports.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.reports.domain.AlbumModel
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.repository.AlbumRepository

typealias AlbumRepository = org.edranor.omnix.feature.reports.domain.repository.AlbumRepository

class AlbumRepositoryImpl(
    private val database: OmnixDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : AlbumRepository {
    private val queries = database.albumsQueries

    override suspend fun getAllAlbums(): List<AlbumModel> =
        withContext(ioDispatcher) {
            queries.getAllPrintableAlbums().executeAsList().map { it.toDomainModel() }
        }

    override fun getAllAlbumsFlow(): Flow<List<AlbumModel>> =
        queries.getAllPrintableAlbums().asFlow().mapToList(ioDispatcher).map { list -> list.map { it.toDomainModel() } }

    override suspend fun getAlbumById(id: String): AlbumModel? =
        withContext(ioDispatcher) {
            queries.getPrintableAlbumById(id).executeAsOneOrNull()?.toDomainModel()
        }

    override suspend fun insertAlbum(album: AlbumModel) {
        withContext(ioDispatcher) {
            val entity = album.toEntity()
            database.transaction {
                queries.insertPrintableAlbum(
                    id = entity.id,
                    name = entity.name,
                    template_filename = entity.template_filename,
                    page_width = entity.page_width,
                    page_height = entity.page_height,
                    top_margin = entity.top_margin,
                    bottom_margin = entity.bottom_margin,
                    left_margin = entity.left_margin,
                    right_margin = entity.right_margin,
                    horizontal_spacing = entity.horizontal_spacing,
                    vertical_spacing = entity.vertical_spacing,
                    mount_border_size = entity.mount_border_size,
                    default_header = entity.default_header,
                    default_sub_header = entity.default_sub_header,
                    default_footer = entity.default_footer,
                    dataset_id = entity.dataset_id,
                )
                database.collectiblesQueries.insertLocation(
                    id = "loc_" + org.edranor.omnix.core.utils.generateUuidString(),
                    category_id = null,
                    parent_location_id = null,
                    type = "Album",
                    name = entity.name,
                    printable_album_id = entity.id,
                )
            }
        }
    }

    override suspend fun updateAlbum(album: AlbumModel) {
        withContext(ioDispatcher) {
            val entity = album.toEntity()
            database.transaction {
                queries.updatePrintableAlbum(
                    id = entity.id,
                    name = entity.name,
                    template_filename = entity.template_filename,
                    page_width = entity.page_width,
                    page_height = entity.page_height,
                    top_margin = entity.top_margin,
                    bottom_margin = entity.bottom_margin,
                    left_margin = entity.left_margin,
                    right_margin = entity.right_margin,
                    horizontal_spacing = entity.horizontal_spacing,
                    vertical_spacing = entity.vertical_spacing,
                    mount_border_size = entity.mount_border_size,
                    default_header = entity.default_header,
                    default_sub_header = entity.default_sub_header,
                    default_footer = entity.default_footer,
                    dataset_id = entity.dataset_id,
                )
                database.collectiblesQueries.updateLocationNameByAlbumId(
                    name = entity.name,
                    printable_album_id = entity.id,
                )
            }
        }
    }

    override suspend fun deleteAlbum(id: String) {
        withContext(ioDispatcher) {
            queries.deletePrintableAlbum(id)
        }
    }

    override suspend fun getPagesForAlbum(albumId: String): List<PageModel> =
        withContext(ioDispatcher) {
            queries.getPagesForAlbum(albumId).executeAsList().map { it.toDomainModel() }
        }

    override suspend fun insertPage(page: PageModel) {
        withContext(ioDispatcher) {
            val entity = page.toEntity()
            queries.insertPrintablePage(
                id = entity.id,
                album_id = entity.album_id,
                sequence = entity.sequence,
                title = entity.title,
                header_ = entity.header_,
                sub_header = entity.sub_header,
                footer = entity.footer,
                dataset_id = entity.dataset_id,
                template_filename = entity.template_filename,
            )
        }
    }

    override suspend fun updatePage(page: PageModel) {
        withContext(ioDispatcher) {
            val entity = page.toEntity()
            queries.updatePrintablePage(
                id = entity.id,
                sequence = entity.sequence,
                title = entity.title,
                header_ = entity.header_,
                sub_header = entity.sub_header,
                footer = entity.footer,
                dataset_id = entity.dataset_id,
                template_filename = entity.template_filename,
            )
        }
    }

    override suspend fun deletePage(id: String) {
        withContext(ioDispatcher) {
            queries.deletePrintablePage(id)
        }
    }

    override fun getAllSavedDatasets(): Flow<List<org.edranor.omnix.feature.reports.domain.SavedDatasetModel>> {
        return database.collectiblesQueries.getAllSavedDatasets()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun org.edranor.omnix.database.Saved_dataset.toDomainModel(): org.edranor.omnix.feature.reports.domain.SavedDatasetModel {
        return org.edranor.omnix.feature.reports.domain.SavedDatasetModel(
            id = id,
            categoryId = category_id,
            name = name,
            queryString = query_string,
            sortQuery = sort_query,
            target = target,
            createdAt = created_at,
        )
    }

    override suspend fun getElementsForPage(pageId: String): List<PageElementModel> =
        withContext(ioDispatcher) {
            queries.getElementsForPage(pageId).executeAsList().map { it.toDomainModel() }
        }

    override suspend fun insertElement(element: PageElementModel) {
        withContext(ioDispatcher) {
            val entity = element.toEntity()
            queries.insertPageElement(
                id = entity.id,
                page_id = entity.page_id,
                sequence = entity.sequence,
                element_type = entity.element_type,
                inventory_item_id = entity.inventory_item_id,
                reference_item_id = entity.reference_item_id,
                width = entity.width,
                text_content = entity.text_content,
                text_alignment = entity.text_alignment,
                h_position = entity.h_position,
                v_position = entity.v_position,
            )
        }
    }

    override suspend fun updateElement(element: PageElementModel) {
        withContext(ioDispatcher) {
            val entity = element.toEntity()
            queries.updatePageElement(
                id = entity.id,
                sequence = entity.sequence,
                element_type = entity.element_type,
                inventory_item_id = entity.inventory_item_id,
                reference_item_id = entity.reference_item_id,
                width = entity.width,
                text_content = entity.text_content,
                text_alignment = entity.text_alignment,
                h_position = entity.h_position,
                v_position = entity.v_position,
            )
        }
    }

    override suspend fun deleteElement(id: String) {
        withContext(ioDispatcher) {
            queries.deletePageElement(id)
        }
    }

    override suspend fun savePageElements(
        pageId: String,
        elements: List<PageElementModel>,
    ) = withContext(ioDispatcher) {
        database.transaction {
            queries.deleteElementsForPage(pageId)
            elements.forEach { elementModel ->
                val element = elementModel.toEntity()
                queries.insertPageElement(
                    id = element.id,
                    page_id = if (element.page_id.isNullOrBlank()) pageId else element.page_id,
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

    override suspend fun unmountAndClearLocations(
        inventoryItemId: String,
        keepElementId: String,
    ) = withContext(ioDispatcher) {
        database.transaction {
            queries.unmountInventoryItemFromAllPagesExcept(inventoryItemId, keepElementId)
            database.collectiblesQueries.deleteAllLocationMappingsForInventoryItem(inventoryItemId)
        }
    }
}

fun AlbumRepository(
    database: OmnixDatabase,
    ioDispatcher: CoroutineDispatcher = Dispatchers.Default,
): AlbumRepository = AlbumRepositoryImpl(database, ioDispatcher)
