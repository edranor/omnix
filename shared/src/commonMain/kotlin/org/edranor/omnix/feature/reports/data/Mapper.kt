package org.edranor.omnix.feature.reports.data

import org.edranor.omnix.database.Page_element
import org.edranor.omnix.database.Printable_album
import org.edranor.omnix.database.Printable_page
import org.edranor.omnix.database.Printable_page_element_view
import org.edranor.omnix.feature.reports.domain.AlbumModel
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageModel

fun Printable_album.toDomainModel() =
    AlbumModel(
        id = id,
        name = name,
        templateFilename = template_filename,
        pageWidth = page_width,
        pageHeight = page_height,
        topMargin = top_margin,
        bottomMargin = bottom_margin,
        leftMargin = left_margin,
        rightMargin = right_margin,
        horizontalSpacing = horizontal_spacing,
        verticalSpacing = vertical_spacing,
        mountBorderSize = mount_border_size,
        defaultHeader = default_header,
        defaultSubHeader = default_sub_header,
        defaultFooter = default_footer,
        datasetId = dataset_id,
    )

fun AlbumModel.toEntity() =
    Printable_album(
        id = id,
        name = name,
        template_filename = templateFilename,
        page_width = pageWidth,
        page_height = pageHeight,
        top_margin = topMargin,
        bottom_margin = bottomMargin,
        left_margin = leftMargin,
        right_margin = rightMargin,
        horizontal_spacing = horizontalSpacing,
        vertical_spacing = verticalSpacing,
        mount_border_size = mountBorderSize,
        default_header = defaultHeader,
        default_sub_header = defaultSubHeader,
        default_footer = defaultFooter,
        dataset_id = datasetId,
        created_at = null,
    )

fun Printable_page.toDomainModel() =
    PageModel(
        id = id,
        albumId = album_id ?: "",
        sequence = sequence,
        title = title,
        header = header_,
        subHeader = sub_header,
        footer = footer,
        datasetId = dataset_id,
        templateFilename = template_filename,
    )

fun PageModel.toEntity() =
    Printable_page(
        id = id,
        album_id = albumId,
        sequence = sequence,
        title = title,
        header_ = header,
        sub_header = subHeader,
        footer = footer,
        dataset_id = datasetId,
        template_filename = templateFilename,
        created_at = null,
    )

fun Page_element.toDomainModel() =
    PageElementModel(
        id = id,
        pageId = page_id ?: "",
        sequence = sequence,
        elementType = element_type,
        inventoryItemId = inventory_item_id,
        referenceItemId = reference_item_id,
        width = width,
        textContent = text_content,
        textAlignment = text_alignment,
        hPosition = h_position,
        vPosition = v_position,
    )

fun PageElementModel.toEntity() =
    Page_element(
        id = id,
        page_id = pageId,
        sequence = sequence,
        element_type = elementType,
        inventory_item_id = inventoryItemId,
        reference_item_id = referenceItemId,
        width = width,
        text_content = textContent,
        text_alignment = textAlignment,
        h_position = hPosition,
        v_position = vPosition,
    )

fun Printable_page_element_view.toDomainModel() =
    PageElementModel(
        id = id,
        pageId = page_id ?: "",
        sequence = sequence,
        elementType = element_type,
        inventoryItemId = inventory_item_id,
        referenceItemId = reference_item_id,
        width = width,
        textContent = text_content,
        textAlignment = text_alignment,
        hPosition = h_position,
        vPosition = v_position,
        referenceTitle = reference_title,
        referenceYear = reference_year,
        referenceDate = reference_date,
        referenceFaceValue = reference_face_value,
        referenceCountryName = reference_country_name,
        referenceImagePath = reference_image_path,
        inventoryStatus = inventory_status,
        inventoryPurchasePrice = inventory_purchase_price,
        conditionCode = condition_code,
        conditionDescription = condition_description,
    )
