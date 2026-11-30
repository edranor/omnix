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
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.SavedDatasetModel
import org.edranor.omnix.feature.reports.domain.repository.PageSetRepository as PageSetRepositoryInterface

/**
 * Implementation of [PageSetRepositoryInterface] providing data operations for printable page sets,
 * pages, and page elements backed by SQLDelight database.
 */
open class PageSetRepository(
    private val database: OmnixDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : PageSetRepositoryInterface {
    private val queries = database.pageSetsQueries

    override suspend fun getAllPageSets(): List<PageSetModel> =
        withContext(ioDispatcher) {
            queries.getAllPageSets().executeAsList().map { it.toDomainModel() }
        }

    override fun getAllPageSetsFlow(): Flow<List<PageSetModel>> =
        queries.getAllPageSets().asFlow().mapToList(ioDispatcher).map { list -> list.map { it.toDomainModel() } }

    override suspend fun getPageSetById(id: String): PageSetModel? =
        withContext(ioDispatcher) {
            queries.getPageSetById(id).executeAsOneOrNull()?.toDomainModel()
        }

    override suspend fun insertPageSet(pageSet: PageSetModel) {
        withContext(ioDispatcher) {
            val entity = pageSet.toEntity()
            queries.insertPageSet(
                id = entity.id,
                name = entity.name,
                country_id = entity.country_id,
                section_id = entity.section_id,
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
                header_ = entity.header_,
                header_font = entity.header_font,
                header_font_size = entity.header_font_size,
                page_font = entity.page_font,
                page_font_size = entity.page_font_size,
                item_font = entity.item_font,
                item_font_size = entity.item_font_size,
                mount_color = entity.mount_color,
                theme_id = entity.theme_id,
                title = entity.title,
                title_font = entity.title_font,
                title_font_size = entity.title_font_size,
                subtitle = entity.subtitle,
                subtitle_font = entity.subtitle_font,
                subtitle_font_size = entity.subtitle_font_size,
                section_title_font = entity.section_title_font,
                section_title_font_size = entity.section_title_font_size,
                footnote = entity.footnote,
                page_footer = entity.page_footer,
                header_align = entity.header_align,
                page_footer_align = entity.page_footer_align,
                title_top_offset = entity.title_top_offset,
                title_spacing = entity.title_spacing,
                subtitle_spacing = entity.subtitle_spacing,
                section_title_spacing = entity.section_title_spacing,
                section_intro_spacing = entity.section_intro_spacing,
                section_summary_spacing = entity.section_summary_spacing,
                footnote_bottom_offset = entity.footnote_bottom_offset,
                default_layout_hint = entity.default_layout_hint,
                default_group_by_size = entity.default_group_by_size,
            )
        }
    }

    override suspend fun updatePageSet(pageSet: PageSetModel) {
        withContext(ioDispatcher) {
            val entity = pageSet.toEntity()
            queries.updatePageSet(
                id = entity.id,
                name = entity.name,
                country_id = entity.country_id,
                section_id = entity.section_id,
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
                header_ = entity.header_,
                header_font = entity.header_font,
                header_font_size = entity.header_font_size,
                page_font = entity.page_font,
                page_font_size = entity.page_font_size,
                item_font = entity.item_font,
                item_font_size = entity.item_font_size,
                mount_color = entity.mount_color,
                theme_id = entity.theme_id,
                title = entity.title,
                title_font = entity.title_font,
                title_font_size = entity.title_font_size,
                subtitle = entity.subtitle,
                subtitle_font = entity.subtitle_font,
                subtitle_font_size = entity.subtitle_font_size,
                section_title_font = entity.section_title_font,
                section_title_font_size = entity.section_title_font_size,
                footnote = entity.footnote,
                page_footer = entity.page_footer,
                header_align = entity.header_align,
                page_footer_align = entity.page_footer_align,
                title_top_offset = entity.title_top_offset,
                title_spacing = entity.title_spacing,
                subtitle_spacing = entity.subtitle_spacing,
                section_title_spacing = entity.section_title_spacing,
                section_intro_spacing = entity.section_intro_spacing,
                section_summary_spacing = entity.section_summary_spacing,
                footnote_bottom_offset = entity.footnote_bottom_offset,
                default_layout_hint = entity.default_layout_hint,
                default_group_by_size = entity.default_group_by_size,
            )
        }
    }

    override suspend fun deletePageSet(id: String) {
        withContext(ioDispatcher) {
            queries.deletePageSet(id)
        }
    }

    override suspend fun getPagesForPageSet(pageSetId: String): List<PageModel> =
        withContext(ioDispatcher) {
            queries.getPagesForPageSet(pageSetId).executeAsList().map { it.toDomainModel() }
        }

    override suspend fun insertPage(page: PageModel) {
        withContext(ioDispatcher) {
            val entity = page.toEntity()
            queries.insertPrintablePage(
                id = entity.id,
                page_set_id = entity.page_set_id,
                sequence = entity.sequence,
                name = entity.name,
                set_id = entity.set_id,
                filter_id = entity.filter_id,
                template_filename = entity.template_filename,
                row_spacing = entity.row_spacing,
                col_spacing = entity.col_spacing,
                font_family = entity.font_family,
                font_size = entity.font_size,
                item_font_family = entity.item_font_family,
                item_font_size = entity.item_font_size,
                page_width = entity.page_width,
                page_height = entity.page_height,
                title = entity.title,
                title_font_family = entity.title_font_family,
                title_font_size = entity.title_font_size,
                header_ = entity.header_,
                subtitle = entity.subtitle,
                section_title = entity.section_title,
                section_intro = entity.section_intro,
                section_summary = entity.section_summary,
                footnote = entity.footnote,
                page_footer = entity.page_footer,
                title_top_offset = entity.title_top_offset,
                title_spacing = entity.title_spacing,
                subtitle_spacing = entity.subtitle_spacing,
                section_title_spacing = entity.section_title_spacing,
                section_intro_spacing = entity.section_intro_spacing,
                section_summary_spacing = entity.section_summary_spacing,
                footnote_bottom_offset = entity.footnote_bottom_offset,
                search_query = entity.search_query,
                sort_query = entity.sort_query,
                layout_hint = entity.layout_hint,
                group_by_size = entity.group_by_size,
                show_catalog_code = entity.show_catalog_code,
                show_issue_year = entity.show_issue_year,
            )
        }
    }

    override suspend fun updatePage(page: PageModel) {
        withContext(ioDispatcher) {
            val entity = page.toEntity()
            queries.updatePrintablePage(
                id = entity.id,
                sequence = entity.sequence,
                name = entity.name,
                set_id = entity.set_id,
                filter_id = entity.filter_id,
                template_filename = entity.template_filename,
                row_spacing = entity.row_spacing,
                col_spacing = entity.col_spacing,
                font_family = entity.font_family,
                font_size = entity.font_size,
                item_font_family = entity.item_font_family,
                item_font_size = entity.item_font_size,
                page_width = entity.page_width,
                page_height = entity.page_height,
                title = entity.title,
                title_font_family = entity.title_font_family,
                title_font_size = entity.title_font_size,
                header_ = entity.header_,
                subtitle = entity.subtitle,
                section_title = entity.section_title,
                section_intro = entity.section_intro,
                section_summary = entity.section_summary,
                footnote = entity.footnote,
                page_footer = entity.page_footer,
                title_top_offset = entity.title_top_offset,
                title_spacing = entity.title_spacing,
                subtitle_spacing = entity.subtitle_spacing,
                section_title_spacing = entity.section_title_spacing,
                section_intro_spacing = entity.section_intro_spacing,
                section_summary_spacing = entity.section_summary_spacing,
                footnote_bottom_offset = entity.footnote_bottom_offset,
                search_query = entity.search_query,
                sort_query = entity.sort_query,
                layout_hint = entity.layout_hint,
                group_by_size = entity.group_by_size,
                show_catalog_code = entity.show_catalog_code,
                show_issue_year = entity.show_issue_year,
            )
        }
    }

    override suspend fun deletePage(id: String) {
        withContext(ioDispatcher) {
            queries.deletePrintablePage(id)
        }
    }

    override fun getAllSavedDatasets(): Flow<List<SavedDatasetModel>> {
        return database.collectiblesQueries.getAllSavedFilters()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    private fun org.edranor.omnix.database.Saved_filter.toDomainModel(): SavedDatasetModel {
        return SavedDatasetModel(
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
                reference_item_id = entity.reference_item_id,
                width = entity.width,
                height = entity.height,
                text_content = entity.text_content,
                text_alignment = entity.text_alignment,
                font_family = entity.font_family,
                font_size = entity.font_size,
                h_position = entity.h_position,
                v_position = entity.v_position,
                padding = entity.padding,
                vspace = entity.vspace,
                right_padding = entity.right_padding,
                image_path = entity.image_path,
                image_caption = entity.image_caption,
                show_border = entity.show_border,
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
                reference_item_id = entity.reference_item_id,
                width = entity.width,
                height = entity.height,
                text_content = entity.text_content,
                text_alignment = entity.text_alignment,
                font_family = entity.font_family,
                font_size = entity.font_size,
                h_position = entity.h_position,
                v_position = entity.v_position,
                padding = entity.padding,
                vspace = entity.vspace,
                right_padding = entity.right_padding,
                image_path = entity.image_path,
                image_caption = entity.image_caption,
                show_border = entity.show_border,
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
                    reference_item_id = element.reference_item_id,
                    width = element.width,
                    height = element.height,
                    text_content = element.text_content,
                    text_alignment = element.text_alignment,
                    font_family = element.font_family,
                    font_size = element.font_size,
                    h_position = element.h_position,
                    v_position = element.v_position,
                    padding = element.padding,
                    vspace = element.vspace,
                    right_padding = element.right_padding,
                    image_path = element.image_path,
                    image_caption = element.image_caption,
                    show_border = element.show_border,
                )
            }
        }
    }
}

typealias PageSetRepositoryImpl = PageSetRepository
