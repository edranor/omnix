package org.edranor.omnix.feature.reports.data

import org.edranor.omnix.database.Page_element
import org.edranor.omnix.database.Page_set
import org.edranor.omnix.database.Printable_page
import org.edranor.omnix.database.Printable_page_element_view
import org.edranor.omnix.feature.reports.domain.PageElementAlignment
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel

/** Maps a [Page_set] database entity to a domain [PageSetModel]. */
fun Page_set.toDomainModel(): PageSetModel =
    PageSetModel(
        id = id,
        name = name,
        countryId = country_id,
        sectionId = section_id,
        themeId = theme_id,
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
        header = header_,
        headerFont = header_font ?: "Times",
        headerFontSize = header_font_size ?: 10.0,
        pageFont = page_font ?: "Helvetica",
        pageFontSize = page_font_size ?: 10.0,
        itemFont = item_font ?: "Helvetica",
        itemFontSize = item_font_size ?: 8.0,
        mountColor = mount_color ?: "Black",
        title = title,
        titleFont = title_font ?: "Times",
        titleFontSize = title_font_size ?: 20.0,
        subtitle = subtitle,
        subtitleFont = subtitle_font ?: "Times",
        subtitleFontSize = subtitle_font_size ?: 14.0,
        sectionTitleFont = section_title_font ?: "Times",
        sectionTitleFontSize = section_title_font_size ?: 12.0,
    )

/** Maps a domain [PageSetModel] to a [Page_set] database entity. */
fun PageSetModel.toEntity(): Page_set =
    Page_set(
        id = id,
        name = name,
        country_id = countryId,
        section_id = sectionId,
        theme_id = themeId,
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
        header_ = header,
        header_font = headerFont ?: "Times",
        header_font_size = headerFontSize ?: 10.0,
        page_font = pageFont ?: "Helvetica",
        page_font_size = pageFontSize ?: 10.0,
        item_font = itemFont ?: "Helvetica",
        item_font_size = itemFontSize ?: 8.0,
        mount_color = mountColor ?: "Black",
        created_at = null,
        title = title,
        title_font = titleFont ?: "Times",
        title_font_size = titleFontSize ?: 20.0,
        subtitle = subtitle,
        subtitle_font = subtitleFont ?: "Times",
        subtitle_font_size = subtitleFontSize ?: 14.0,
        section_title_font = sectionTitleFont ?: "Times",
        section_title_font_size = sectionTitleFontSize ?: 12.0,
    )

/** Maps a [Printable_page] database entity to a domain [PageModel]. */
fun Printable_page.toDomainModel() =
    PageModel(
        id = id,
        pageSetId = page_set_id ?: "",
        sequence = sequence,
        name = name,
        setId = set_id,
        filterId = filter_id,
        datasetId = filter_id,
        templateFilename = template_filename,
        rowSpacing = row_spacing,
        colSpacing = col_spacing,
        fontFamily = font_family,
        fontSize = font_size,
        itemFontFamily = item_font_family,
        itemFontSize = item_font_size,
        pageWidth = page_width,
        pageHeight = page_height,
        title = title,
        titleFontFamily = title_font_family,
        titleFontSize = title_font_size,
        header = header_,
        subtitle = subtitle,
        sectionTitle = section_title,
    )

/** Maps a domain [PageModel] to a [Printable_page] database entity. */
fun PageModel.toEntity() =
    Printable_page(
        id = id,
        page_set_id = pageSetId,
        sequence = sequence,
        name = name,
        set_id = setId,
        filter_id = filterId ?: datasetId,
        template_filename = templateFilename,
        row_spacing = rowSpacing,
        col_spacing = colSpacing,
        font_family = fontFamily,
        font_size = fontSize,
        item_font_family = itemFontFamily,
        item_font_size = itemFontSize,
        page_width = pageWidth,
        page_height = pageHeight,
        created_at = null,
        title = title,
        title_font_family = titleFontFamily,
        title_font_size = titleFontSize,
        header_ = header,
        subtitle = subtitle,
        section_title = sectionTitle,
    )

/** Maps a [Page_element] database entity to a domain [PageElementModel]. */
fun Page_element.toDomainModel() =
    PageElementModel(
        id = id,
        pageId = page_id ?: "",
        sequence = sequence,
        elementType = PageElementType.fromString(element_type),
        referenceItemId = reference_item_id,
        width = width,
        height = height,
        textContent = text_content,
        textAlignment = PageElementAlignment.fromString(text_alignment),
        hPosition = h_position,
        vPosition = v_position,
        padding = padding,
        vspace = vspace,
        rightPadding = right_padding,
        fontFamily = font_family,
        fontSize = font_size,
        imagePath = image_path,
        imageCaption = image_caption,
        showBorder = show_border == 1L,
    )

/** Maps a domain [PageElementModel] to a [Page_element] database entity. */
fun PageElementModel.toEntity() =
    Page_element(
        id = id,
        page_id = pageId,
        sequence = sequence,
        element_type = elementType.name,
        reference_item_id = referenceItemId,
        width = width,
        height = height,
        text_content = textContent,
        text_alignment = textAlignment?.code,
        font_family = fontFamily,
        font_size = fontSize,
        h_position = hPosition,
        v_position = vPosition,
        padding = padding,
        vspace = vspace,
        right_padding = rightPadding,
        image_path = imagePath,
        image_caption = imageCaption,
        show_border = if (showBorder) 1L else 0L,
    )

/** Maps a [Printable_page_element_view] database view to a domain [PageElementModel]. */
fun Printable_page_element_view.toDomainModel() =
    PageElementModel(
        id = id,
        pageId = page_id ?: "",
        sequence = sequence,
        elementType = PageElementType.fromString(element_type),
        referenceItemId = reference_item_id,
        width = width,
        height = height,
        textContent = text_content,
        textAlignment = PageElementAlignment.fromString(text_alignment),
        hPosition = h_position,
        vPosition = v_position,
        padding = padding,
        vspace = vspace,
        rightPadding = right_padding,
        fontFamily = font_family,
        fontSize = font_size,
        referenceTitle = reference_title,
        referenceYear = reference_year,
        referenceDate = reference_date,
        referenceFaceValue = reference_face_value,
        referenceCountryName = reference_country_name,
        referenceImagePath = reference_image_path,
        imagePath = image_path,
        imageCaption = image_caption,
        showBorder = show_border == 1L,
    )
