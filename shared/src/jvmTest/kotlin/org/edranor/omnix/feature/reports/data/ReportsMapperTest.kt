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

import org.edranor.omnix.database.Page_element
import org.edranor.omnix.database.Printable_album
import org.edranor.omnix.database.Printable_page
import org.edranor.omnix.database.Printable_page_element_view
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReportsMapperTest {
    @Test
    fun testPrintableAlbum_toDomainModelAndToEntityRoundtrip() {
        val albumEntity =
            Printable_album(
                id = "alb_1",
                name = "British Empire Classics",
                template_filename = "standard.html",
                page_width = 210.0,
                page_height = 297.0,
                top_margin = 15.0,
                bottom_margin = 15.0,
                left_margin = 20.0,
                right_margin = 20.0,
                horizontal_spacing = 5.0,
                vertical_spacing = 5.0,
                mount_border_size = 1.0,
                default_header = "British Empire",
                default_sub_header = "Reign of Queen Victoria",
                default_footer = "Page {page}",
                dataset_id = "ds_123",
                created_at = "2026-01-01",
            )

        val domainModel = albumEntity.toDomainModel()
        assertEquals("alb_1", domainModel.id)
        assertEquals("British Empire Classics", domainModel.name)
        assertEquals("standard.html", domainModel.templateFilename)
        assertEquals(210.0, domainModel.pageWidth)
        assertEquals(297.0, domainModel.pageHeight)
        assertEquals(15.0, domainModel.topMargin)
        assertEquals(15.0, domainModel.bottomMargin)
        assertEquals(20.0, domainModel.leftMargin)
        assertEquals(20.0, domainModel.rightMargin)
        assertEquals(5.0, domainModel.horizontalSpacing)
        assertEquals(5.0, domainModel.verticalSpacing)
        assertEquals(1.0, domainModel.mountBorderSize)
        assertEquals("British Empire", domainModel.defaultHeader)
        assertEquals("Reign of Queen Victoria", domainModel.defaultSubHeader)
        assertEquals("Page {page}", domainModel.defaultFooter)
        assertEquals("ds_123", domainModel.datasetId)

        val convertedBack = domainModel.toEntity()
        assertEquals(albumEntity.id, convertedBack.id)
        assertEquals(albumEntity.name, convertedBack.name)
        assertEquals(albumEntity.template_filename, convertedBack.template_filename)
        assertEquals(albumEntity.page_width, convertedBack.page_width)
        assertEquals(albumEntity.page_height, convertedBack.page_height)
        assertEquals(albumEntity.top_margin, convertedBack.top_margin)
        assertEquals(albumEntity.bottom_margin, convertedBack.bottom_margin)
        assertEquals(albumEntity.left_margin, convertedBack.left_margin)
        assertEquals(albumEntity.right_margin, convertedBack.right_margin)
        assertEquals(albumEntity.horizontal_spacing, convertedBack.horizontal_spacing)
        assertEquals(albumEntity.vertical_spacing, convertedBack.vertical_spacing)
        assertEquals(albumEntity.mount_border_size, convertedBack.mount_border_size)
        assertEquals(albumEntity.default_header, convertedBack.default_header)
        assertEquals(albumEntity.default_sub_header, convertedBack.default_sub_header)
        assertEquals(albumEntity.default_footer, convertedBack.default_footer)
        assertEquals(albumEntity.dataset_id, convertedBack.dataset_id)
        assertNull(convertedBack.created_at)
    }

    @Test
    fun testPrintablePage_toDomainModelAndToEntityRoundtrip() {
        val pageEntity =
            Printable_page(
                id = "page_1",
                album_id = "alb_1",
                sequence = 1L,
                title = "1840 Issues",
                header_ = "Great Britain 1840",
                sub_header = "Line Engraved",
                footer = "- 1 -",
                dataset_id = "ds_page_1",
                template_filename = "page_layout.html",
                created_at = "2026-01-01",
            )

        val domain = pageEntity.toDomainModel()
        assertEquals("page_1", domain.id)
        assertEquals("alb_1", domain.albumId)
        assertEquals(1L, domain.sequence)
        assertEquals("1840 Issues", domain.title)
        assertEquals("Great Britain 1840", domain.header)
        assertEquals("Line Engraved", domain.subHeader)
        assertEquals("- 1 -", domain.footer)
        assertEquals("ds_page_1", domain.datasetId)
        assertEquals("page_layout.html", domain.templateFilename)

        val convertedBack = domain.toEntity()
        assertEquals(pageEntity.id, convertedBack.id)
        assertEquals(pageEntity.album_id, convertedBack.album_id)
        assertEquals(pageEntity.sequence, convertedBack.sequence)
        assertEquals(pageEntity.title, convertedBack.title)
        assertEquals(pageEntity.header_, convertedBack.header_)
        assertEquals(pageEntity.sub_header, convertedBack.sub_header)
        assertEquals(pageEntity.footer, convertedBack.footer)
        assertEquals(pageEntity.dataset_id, convertedBack.dataset_id)
        assertEquals(pageEntity.template_filename, convertedBack.template_filename)
        assertNull(convertedBack.created_at)
    }

    @Test
    fun testPrintablePage_nullAlbumIdHandledGracefully() {
        val pageEntity =
            Printable_page(
                id = "page_null_album",
                album_id = null,
                sequence = 2L,
                title = "Orphan Page",
                header_ = null,
                sub_header = null,
                footer = null,
                dataset_id = null,
                template_filename = null,
                created_at = null,
            )

        val domain = pageEntity.toDomainModel()
        assertEquals("", domain.albumId) // fallback to empty string
    }

    @Test
    fun testPageElement_toDomainModelAndToEntityRoundtrip() {
        val elementEntity =
            Page_element(
                id = "elem_1",
                page_id = "page_1",
                sequence = 1L,
                element_type = "MOUNT",
                inventory_item_id = "inv_1",
                reference_item_id = "ref_1",
                width = 40.0,
                text_content = "Description text",
                text_alignment = "CENTER",
                h_position = 50.0,
                v_position = 80.0,
            )

        val domain = elementEntity.toDomainModel()
        assertEquals("elem_1", domain.id)
        assertEquals("page_1", domain.pageId)
        assertEquals(1L, domain.sequence)
        assertEquals("MOUNT", domain.elementType)
        assertEquals("inv_1", domain.inventoryItemId)
        assertEquals("ref_1", domain.referenceItemId)
        assertEquals(40.0, domain.width)
        assertEquals("Description text", domain.textContent)
        assertEquals("CENTER", domain.textAlignment)
        assertEquals(50.0, domain.hPosition)
        assertEquals(80.0, domain.vPosition)

        val convertedBack = domain.toEntity()
        assertEquals(elementEntity.id, convertedBack.id)
        assertEquals(elementEntity.page_id, convertedBack.page_id)
        assertEquals(elementEntity.sequence, convertedBack.sequence)
        assertEquals(elementEntity.element_type, convertedBack.element_type)
        assertEquals(elementEntity.inventory_item_id, convertedBack.inventory_item_id)
        assertEquals(elementEntity.reference_item_id, convertedBack.reference_item_id)
        assertEquals(elementEntity.width, convertedBack.width)
        assertEquals(elementEntity.text_content, convertedBack.text_content)
        assertEquals(elementEntity.text_alignment, convertedBack.text_alignment)
        assertEquals(elementEntity.h_position, convertedBack.h_position)
        assertEquals(elementEntity.v_position, convertedBack.v_position)
    }

    @Test
    fun testPageElement_nullPageIdHandledGracefully() {
        val elementEntity =
            Page_element(
                id = "elem_null_page",
                page_id = null,
                sequence = 1L,
                element_type = "TEXT",
                inventory_item_id = null,
                reference_item_id = null,
                width = null,
                text_content = null,
                text_alignment = null,
                h_position = null,
                v_position = null,
            )

        val domain = elementEntity.toDomainModel()
        assertEquals("", domain.pageId) // fallback to empty string
    }

    @Test
    fun testPrintablePageElementView_toDomainModel() {
        val view =
            Printable_page_element_view(
                id = "view_elem_1",
                page_id = "page_10",
                sequence = 1L,
                element_type = "IMAGE",
                inventory_item_id = "inv_10",
                reference_item_id = "ref_10",
                width = 50.0,
                text_content = "Stamp label",
                text_alignment = "LEFT",
                h_position = 20.0,
                v_position = 30.0,
                reference_title = "Penny Red",
                reference_year = 1841L,
                reference_date = "1841-02-10",
                reference_face_value = "1d",
                reference_country_name = "Great Britain",
                reference_image_path = "/images/penny_red.png",
                inventory_status = "OWNED",
                inventory_purchase_price = 15.0,
                condition_code = "MNH",
                condition_description = "Mint Never Hinged",
            )

        val domain = view.toDomainModel()
        assertEquals("view_elem_1", domain.id)
        assertEquals("page_10", domain.pageId)
        assertEquals("IMAGE", domain.elementType)
        assertEquals("Penny Red", domain.referenceTitle)
        assertEquals(1841L, domain.referenceYear)
        assertEquals("1841-02-10", domain.referenceDate)
        assertEquals("1d", domain.referenceFaceValue)
        assertEquals("Great Britain", domain.referenceCountryName)
        assertEquals("/images/penny_red.png", domain.referenceImagePath)
        assertEquals("OWNED", domain.inventoryStatus)
        assertEquals(15.0, domain.inventoryPurchasePrice)
        assertEquals("MNH", domain.conditionCode)
        assertEquals("Mint Never Hinged", domain.conditionDescription)
    }
}
