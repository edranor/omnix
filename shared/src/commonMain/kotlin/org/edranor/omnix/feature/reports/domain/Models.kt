package org.edranor.omnix.feature.reports.domain

data class AlbumModel(
    val id: String,
    val name: String,
    val templateFilename: String?,
    val pageWidth: Double?,
    val pageHeight: Double?,
    val topMargin: Double?,
    val bottomMargin: Double?,
    val leftMargin: Double?,
    val rightMargin: Double?,
    val horizontalSpacing: Double?,
    val verticalSpacing: Double?,
    val mountBorderSize: Double?,
    val defaultHeader: String?,
    val defaultSubHeader: String?,
    val defaultFooter: String?,
    val datasetId: String?,
)

data class PageModel(
    val id: String,
    val albumId: String,
    val sequence: Long,
    val title: String?,
    val header: String?,
    val subHeader: String?,
    val footer: String?,
    val datasetId: String?,
    val templateFilename: String?,
)

data class PageElementModel(
    val id: String,
    val pageId: String,
    val sequence: Long,
    val elementType: String,
    val inventoryItemId: String?,
    val referenceItemId: String?,
    val width: Double?,
    val textContent: String?,
    val textAlignment: String?,
    val hPosition: Double?,
    val vPosition: Double?,
)
