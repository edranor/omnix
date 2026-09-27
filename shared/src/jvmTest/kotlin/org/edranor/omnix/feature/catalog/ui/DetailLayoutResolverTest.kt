/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui

import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.tabs.computeDetailLayoutSections
import org.edranor.omnix.feature.catalog.ui.tabs.resolveDetailFieldValue
import org.edranor.omnix.ui.components.table.DetailLayoutSettings
import org.edranor.omnix.ui.components.table.ImageNode
import org.edranor.omnix.ui.components.table.SectionNode
import kotlin.test.Test
import kotlin.test.assertEquals

class DetailLayoutResolverTest {
    private val testItem =
        ReferenceItemModel(
            id = "test-item-1",
            title = "Penny Black",
            catalogCode = "SG 1",
        )

    @Test
    fun testComputeDetailLayoutSections_preservesImageNodeMetadata() {
        val imageNode =
            ImageNode(
                id = "img-node-1",
                width = "large",
                alignment = "left",
                caption = "Specimen Obverse",
            )
        val layoutSettings =
            DetailLayoutSettings(
                layoutElements =
                    listOf(
                        SectionNode(id = "sec-main", name = "Main Details"),
                        imageNode,
                    ),
            )

        val sections =
            computeDetailLayoutSections(
                schema = emptyList(),
                detailSettings = layoutSettings,
                item = testItem,
            )

        assertEquals(1, sections.size)
        assertEquals("Main Details", sections[0].sectionName)
        assertEquals(1, sections[0].fields.size)

        val (fieldDef, width) = sections[0].fields[0]
        assertEquals("ImageGallery_img-node-1", fieldDef.name)
        assertEquals(FieldDataType.IMAGE, fieldDef.type)
        assertEquals("Specimen Obverse", fieldDef.label)
        assertEquals("large", width)
    }

    @Test
    fun testResolveDetailFieldValue_resolvesImageNodeAlignment_left() {
        val imageNode =
            ImageNode(
                id = "img-left",
                width = "large",
                alignment = "left",
                caption = "Left Image",
            )
        val layoutSettings = DetailLayoutSettings(layoutElements = listOf(imageNode))
        val fieldDef =
            FieldDefinition(
                name = "ImageGallery_img-left",
                type = FieldDataType.IMAGE,
                label = "Left Image",
            )

        val result =
            resolveDetailFieldValue(
                field = fieldDef,
                wStr = "large",
                item = testItem,
                schema = emptyList(),
                detailSettings = layoutSettings,
            )

        assertEquals("__IMAGE_GALLERY__", result.value)
        assertEquals("large", result.widthCols)
        assertEquals("left", result.alignment)
        assertEquals("Left Image", result.label)
    }

    @Test
    fun testResolveDetailFieldValue_resolvesImageNodeAlignment_right() {
        val imageNode =
            ImageNode(
                id = "img-right",
                width = "large",
                alignment = "right",
                caption = "Right Image",
            )
        val layoutSettings = DetailLayoutSettings(layoutElements = listOf(imageNode))
        val fieldDef =
            FieldDefinition(
                name = "ImageGallery_img-right",
                type = FieldDataType.IMAGE,
                label = "Right Image",
            )

        val result =
            resolveDetailFieldValue(
                field = fieldDef,
                wStr = "large",
                item = testItem,
                schema = emptyList(),
                detailSettings = layoutSettings,
            )

        assertEquals("__IMAGE_GALLERY__", result.value)
        assertEquals("large", result.widthCols)
        assertEquals("right", result.alignment)
        assertEquals("Right Image", result.label)
    }

    @Test
    fun testResolveDetailFieldValue_resolvesImageNodeAlignment_center() {
        val imageNode =
            ImageNode(
                id = "img-center",
                width = "medium",
                alignment = "center",
            )
        val layoutSettings = DetailLayoutSettings(layoutElements = listOf(imageNode))
        val fieldDef =
            FieldDefinition(
                name = "ImageGallery_img-center",
                type = FieldDataType.IMAGE,
            )

        val result =
            resolveDetailFieldValue(
                field = fieldDef,
                wStr = "medium",
                item = testItem,
                schema = emptyList(),
                detailSettings = layoutSettings,
            )

        assertEquals("__IMAGE_GALLERY__", result.value)
        assertEquals("medium", result.widthCols)
        assertEquals("center", result.alignment)
    }

    @Test
    fun testResolveDetailFieldValue_legacyImageGalleryWithoutPrefix() {
        val imageNode =
            ImageNode(
                id = "legacy-node",
                width = "full",
                alignment = "right",
            )
        val layoutSettings = DetailLayoutSettings(layoutElements = listOf(imageNode))
        val fieldDef =
            FieldDefinition(
                name = "ImageGallery",
                type = FieldDataType.IMAGE,
            )

        val result =
            resolveDetailFieldValue(
                field = fieldDef,
                wStr = "full",
                item = testItem,
                schema = emptyList(),
                detailSettings = layoutSettings,
            )

        assertEquals("__IMAGE_GALLERY__", result.value)
        assertEquals("right", result.alignment)
    }
}
