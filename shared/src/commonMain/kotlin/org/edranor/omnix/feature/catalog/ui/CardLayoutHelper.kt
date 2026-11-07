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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.ui.graphics.Color
import org.edranor.omnix.feature.catalog.domain.CoreFieldResolver
import org.edranor.omnix.feature.catalog.domain.TableRowData
import org.edranor.omnix.ui.components.table.TableColumn
import kotlin.math.ceil

/**
 * Represents a single field item to be rendered in the body of a catalog card.
 *
 * @property id The identifier of the column.
 * @property label The display label of the field.
 * @property value The string value of the field.
 * @property infoText Optional tooltip or popup detail text.
 * @property color Optional override color for the value text.
 * @property isSpacer True if this item represents a vertical spacer.
 * @property wrap True if multiline text wrapping is enabled.
 * @property reserveSpace True if layout space is allocated even when empty.
 */
data class CardFieldItem(
    val id: String,
    val label: String,
    val value: String,
    val infoText: String? = null,
    val color: Color? = null,
    val isSpacer: Boolean = false,
    val wrap: Boolean = false,
    val reserveSpace: Boolean = false,
    val maxLines: Int? = null,
)

/**
 * Calculates the maximum number of card body columns that can fit in the available width.
 *
 * @param availableWidth Available width in dp.
 * @param columnWidth Desired width of each column in dp.
 * @param columnSpacing Spacing between columns in dp.
 * @return Maximum number of columns that can fit without overflowing, at least 1.
 */
fun calculateMaxCardColumns(
    availableWidth: Float,
    columnWidth: Float,
    columnSpacing: Float = 32f,
): Int {
    if (availableWidth <= 0f || columnWidth <= 0f) return 1
    val effectiveSpacing = maxOf(0f, columnSpacing)
    val cols = ((availableWidth + effectiveSpacing) / (columnWidth + effectiveSpacing)).toInt()
    return maxOf(1, cols)
}

/**
 * Calculates the maximum number of rows that can fit vertically in a card column based on card height.
 *
 * @param maxHeight The maximum wrap height available for the card body in dp.
 * @param fieldHeight The estimated height of a single field row in dp. Defaults to 24f.
 * @return The maximum number of rows that fit in a column, at least 1.
 */
fun calculateMaxRowsPerColumn(
    maxHeight: Float,
    fieldHeight: Float = 24f,
): Int {
    if (maxHeight == Float.POSITIVE_INFINITY) return Int.MAX_VALUE
    if (!maxHeight.isFinite() || maxHeight <= 0f || fieldHeight <= 0f) return 1
    return maxOf(1, (maxHeight / fieldHeight).toInt())
}

/**
 * Wraps text into lines that fit within [charsPerLine].
 *
 * Honors existing newline characters and wraps words across lines without breaking words
 * unless a single word exceeds [charsPerLine].
 *
 * @param text The string to wrap.
 * @param charsPerLine The maximum number of characters allowed per line.
 * @return A list of wrapped lines.
 */
fun wrapTextToLines(
    text: String,
    charsPerLine: Int = 35,
): List<String> {
    if (text.isEmpty()) return listOf("")
    val effectiveCharsPerLine = maxOf(1, charsPerLine)
    val result = mutableListOf<String>()
    val paragraphs = text.split('\n')
    for (paragraph in paragraphs) {
        wrapParagraph(paragraph, result, effectiveCharsPerLine)
    }
    return if (result.isEmpty()) listOf("") else result
}

private fun wrapParagraph(
    paragraph: String,
    result: MutableList<String>,
    effectiveCharsPerLine: Int,
) {
    val trimmed = paragraph.trimEnd('\r')
    if (trimmed.isEmpty()) {
        result.add("")
        return
    }
    val words = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) {
        result.add("")
        return
    }
    val currentLine = StringBuilder()
    for (word in words) {
        wrapWord(word, currentLine, result, effectiveCharsPerLine)
    }
    if (currentLine.isNotEmpty()) {
        result.add(currentLine.toString())
    }
}

private fun wrapWord(
    word: String,
    currentLine: StringBuilder,
    result: MutableList<String>,
    effectiveCharsPerLine: Int,
) {
    if (currentLine.isEmpty()) {
        appendOrChunkWord(word, currentLine, result, effectiveCharsPerLine)
    } else if (currentLine.length + 1 + word.length <= effectiveCharsPerLine) {
        currentLine.append(' ').append(word)
    } else {
        result.add(currentLine.toString())
        currentLine.clear()
        appendOrChunkWord(word, currentLine, result, effectiveCharsPerLine)
    }
}

private fun appendOrChunkWord(
    word: String,
    currentLine: StringBuilder,
    result: MutableList<String>,
    effectiveCharsPerLine: Int,
) {
    if (word.length <= effectiveCharsPerLine) {
        currentLine.append(word)
        return
    }
    var remaining = word
    while (remaining.length > effectiveCharsPerLine) {
        result.add(remaining.take(effectiveCharsPerLine))
        remaining = remaining.drop(effectiveCharsPerLine)
    }
    currentLine.append(remaining)
}

private class ColumnFlowState(
    val maxColumns: Int,
    val maxRowsPerColumn: Int,
) {
    val columns = ArrayList<MutableList<CardFieldItem>>()
    var currentColumn = mutableListOf<CardFieldItem>()
    var currentColumnRows = 0

    fun remainingRows(): Int = maxRowsPerColumn - currentColumnRows

    fun startNextColumn() {
        columns.add(currentColumn)
        currentColumn = mutableListOf()
        currentColumnRows = 0
    }

    fun canStartNextColumn(): Boolean = columns.size + 1 < maxColumns
}

private fun addFieldToColumn(
    field: CardFieldItem,
    fieldRowsNeeded: Int,
    takeCount: Int,
    targetColumn: MutableList<CardFieldItem>,
) {
    val isTruncated = fieldRowsNeeded > takeCount
    val tooltipText = field.infoText ?: if (isTruncated) field.value else null
    val item =
        CardFieldItem(
            id = field.id,
            label = field.label,
            value = field.value,
            infoText = tooltipText,
            color = field.color,
            isSpacer = field.isSpacer,
            wrap = field.wrap,
            reserveSpace = field.reserveSpace,
            maxLines = takeCount,
        )
    targetColumn.add(item)
}

private fun getFieldLines(
    field: CardFieldItem,
    charsPerLine: Int,
): List<String> =
    if (field.isSpacer) {
        listOf("")
    } else if (!field.wrap || field.value.isEmpty()) {
        listOf(field.value)
    } else {
        wrapTextToLines(field.value, charsPerLine)
    }

private fun chunkBalancedFields(
    fields: List<CardFieldItem>,
    maxColumns: Int,
    maxRowsPerColumn: Int,
): List<List<CardFieldItem>> {
    val neededColumns =
        if (maxRowsPerColumn > 0) {
            ceil(fields.size.toDouble() / maxRowsPerColumn).toInt().coerceAtLeast(1)
        } else {
            1
        }
    val targetColumns = minOf(maxColumns, neededColumns).coerceAtLeast(1)
    val base = fields.size / targetColumns
    val remainder = fields.size % targetColumns
    val result = ArrayList<List<CardFieldItem>>(targetColumns)
    var startIndex = 0
    for (i in 0 until targetColumns) {
        val size = base + if (i < remainder) 1 else 0
        result.add(fields.subList(startIndex, startIndex + size))
        startIndex += size
    }
    return result
}

/**
 * Lays out card body fields across columns, flowing multiline wrapped fields.
 *
 * If a field (e.g. a multiline description or a field with wrapping enabled) does not fit
 * in the remaining space of the current column, it starts at the top of the next column.
 * Once in that column, it fills the column up to [maxRowsPerColumn] and truncates with an ellipsis;
 * it does not flow into another subsequent column.
 * The card height is bounded by [maxRowsPerColumn] and is not increased.
 *
 * @param fields The list of [CardFieldItem] to lay out.
 * @param maxColumns The maximum number of columns allowed.
 * @param maxRowsPerColumn The maximum number of rows allowed per column.
 * @param charsPerLine The estimated number of characters per line for wrapped text.
 * @return A list of columns, each containing the fields for that column.
 */
fun flowCardFields(
    fields: List<CardFieldItem>,
    maxColumns: Int,
    maxRowsPerColumn: Int,
    charsPerLine: Int = 35,
): List<List<CardFieldItem>> {
    if (fields.isEmpty() || maxColumns <= 0) return emptyList()
    if (maxRowsPerColumn <= 0) return listOf(fields)

    val hasMultilineWrappedField =
        fields.any { field ->
            field.wrap && field.value.isNotEmpty() &&
                wrapTextToLines(field.value, charsPerLine).size > 1
        }

    if (!hasMultilineWrappedField) {
        return chunkBalancedFields(fields, maxColumns, maxRowsPerColumn)
    }

    val state = ColumnFlowState(maxColumns, maxRowsPerColumn)

    for (field in fields) {
        val lines = getFieldLines(field, charsPerLine)
        val fieldRowsNeeded = lines.size

        if (state.currentColumnRows > 0 && fieldRowsNeeded > state.remainingRows() && state.canStartNextColumn()) {
            state.startNextColumn()
        }

        if (state.remainingRows() <= 0) {
            if (state.canStartNextColumn()) {
                state.startNextColumn()
            } else {
                continue
            }
        }

        val takeCount = minOf(state.remainingRows(), fieldRowsNeeded)
        if (takeCount <= 0) continue

        addFieldToColumn(
            field = field,
            fieldRowsNeeded = fieldRowsNeeded,
            takeCount = takeCount,
            targetColumn = state.currentColumn,
        )
        state.currentColumnRows += takeCount
    }

    if (state.currentColumn.isNotEmpty()) {
        state.columns.add(state.currentColumn)
    }

    return state.columns
}

/**
 * Distributes a list of fields into up to [maxColumns] balanced columns.
 *
 * Fields fill down a column up to [maxRowsPerColumn] before wrapping into additional columns.
 * Columns are distributed as evenly as possible.
 *
 * @param fields The list of fields to chunk into columns.
 * @param maxColumns The maximum number of columns allowed.
 * @param maxRowsPerColumn The maximum number of rows per column before wrapping.
 * @return A list of columns, where each column is a list of fields.
 */
@Suppress("UNCHECKED_CAST")
fun <T> chunkCardFields(
    fields: List<T>,
    maxColumns: Int,
    maxRowsPerColumn: Int = 0,
): List<List<T>> {
    if (fields.isEmpty() || maxColumns <= 0) return emptyList()
    if (fields.first() is CardFieldItem) {
        return flowCardFields(
            fields = fields as List<CardFieldItem>,
            maxColumns = maxColumns,
            maxRowsPerColumn = maxRowsPerColumn,
        ) as List<List<T>>
    }
    val neededColumns =
        if (maxRowsPerColumn > 0) {
            ceil(fields.size.toDouble() / maxRowsPerColumn).toInt().coerceAtLeast(1)
        } else {
            1
        }
    val targetColumns = minOf(maxColumns, neededColumns).coerceAtLeast(1)
    val base = fields.size / targetColumns
    val remainder = fields.size % targetColumns
    val result = ArrayList<List<T>>(targetColumns)
    var startIndex = 0
    for (i in 0 until targetColumns) {
        val size = base + if (i < remainder) 1 else 0
        result.add(fields.subList(startIndex, startIndex + size))
        startIndex += size
    }
    return result
}

/**
 * Returns true if the column can be used as a text title field in Card or Table headers.
 * Excludes image, variant, and spacer columns.
 */
fun isTitleEligibleColumn(column: TableColumn): Boolean {
    if (column is TableColumn.Spacer) return false
    val mapping = ((column as? TableColumn.CoreDetail)?.coreMapping ?: column.internalName).trim()
    val internal = column.internalName.trim()
    return !mapping.equals("image", ignoreCase = true) &&
        !mapping.equals("images", ignoreCase = true) &&
        !mapping.equals("variant", ignoreCase = true) &&
        !internal.equals("image", ignoreCase = true) &&
        !internal.equals("images", ignoreCase = true) &&
        !internal.equals("variant", ignoreCase = true)
}

/**
 * Selects the top [titleFieldCount] title-eligible columns from [visibleColumns].
 */
fun extractCardTitleColumns(
    visibleColumns: List<TableColumn>,
    titleFieldCount: Int,
): List<TableColumn> =
    visibleColumns
        .filter(::isTitleEligibleColumn)
        .take(titleFieldCount.coerceAtLeast(0))

/**
 * Resolves and formats the card/table header title string for [item] from [titleColumns].
 * Supports both ReferenceItem fields and InventoryItem fields.
 */
fun <T : TableRowData> extractCardTitleText(
    item: T,
    titleColumns: List<TableColumn>,
): String =
    titleColumns
        .filter(::isTitleEligibleColumn)
        .mapNotNull { column ->
            val rawValue =
                if (column is TableColumn.DynamicDetail) {
                    item.referenceItem?.details?.get(column.jsonKey)
                        ?: column.aliases.firstNotNullOfOrNull {
                            item.referenceItem?.details?.get(it)
                        }
                        ?: CoreFieldResolver.getInventoryValue(item, column.jsonKey)
                } else {
                    val mapping = (column as? TableColumn.CoreDetail)?.coreMapping ?: column.internalName
                    if (mapping.equals("title", ignoreCase = true)) {
                        item.referenceItem?.title
                    } else {
                        CoreFieldResolver.getInventoryValue(item, mapping)
                            ?: item.referenceItem?.let {
                                CoreFieldResolver.getReferenceValue(it, mapping)
                            }
                    }
                }
            rawValue?.takeIf { it.isNotBlank() }
        }.joinToString(" - ")

/**
 * Extracts visible body field items from a catalog item according to visible columns.
 */
fun <T : TableRowData> extractCardBodyFields(
    item: T,
    bodyColumns: List<TableColumn>,
    columnAbbreviations: Map<String, String> = emptyMap(),
    dynamicDetailColor: Color? = null,
    catalogCodeColor: Color? = null,
    fieldWraps: Map<String, Boolean> = emptyMap(),
    fieldReserveSpaces: Map<String, Boolean> = emptyMap(),
): List<CardFieldItem> =
    bodyColumns.mapNotNull { column ->
        val prefix = columnAbbreviations[column.id] ?: column.displayTitle
        val mapping = (column as? TableColumn.CoreDetail)?.coreMapping ?: column.internalName
        val wrap =
            fieldWraps[column.id]
                ?: fieldWraps[column.internalName]
                ?: mapping?.let { fieldWraps[it] }
                ?: column.wrap
        val reserveSpace =
            fieldReserveSpaces[column.id]
                ?: fieldReserveSpaces[column.internalName]
                ?: mapping?.let { fieldReserveSpaces[it] }
                ?: column.reserveSpace
        extractSingleCardField(
            item = item,
            column = column,
            prefix = prefix,
            dynamicDetailColor = dynamicDetailColor,
            catalogCodeColor = catalogCodeColor,
            wrap = wrap,
            reserveSpace = reserveSpace,
        )
    }

private fun <T : TableRowData> extractSingleCardField(
    item: T,
    column: TableColumn,
    prefix: String,
    dynamicDetailColor: Color?,
    catalogCodeColor: Color?,
    wrap: Boolean = false,
    reserveSpace: Boolean = false,
): CardFieldItem? {
    if (column is TableColumn.Spacer) {
        return CardFieldItem(
            id = column.id,
            label = "",
            value = "",
            isSpacer = true,
            wrap = wrap,
            reserveSpace = reserveSpace,
        )
    }
    if (!isTitleEligibleColumn(column)) {
        return null
    }
    val mapping = (column as? TableColumn.CoreDetail)?.coreMapping ?: column.internalName
    if (column is TableColumn.DynamicDetail) {
        return extractDynamicDetailField(column, item, prefix, dynamicDetailColor, wrap, reserveSpace)
    }
    if (mapping == "catalog_code") {
        return extractCatalogCodeField(column, item, prefix, catalogCodeColor, wrap, reserveSpace)
    }
    if (mapping == "source_ref" || mapping == "data_source_item_id") {
        return extractSourceRefField(column, item, prefix, wrap, reserveSpace)
    }
    val value =
        CoreFieldResolver.getInventoryValue(item, mapping)
            ?: item.referenceItem?.let { CoreFieldResolver.getReferenceValue(it, mapping) }
    return if (!value.isNullOrBlank()) {
        CardFieldItem(
            id = column.id,
            label = prefix,
            value = value,
            wrap = wrap,
            reserveSpace = reserveSpace,
        )
    } else if (reserveSpace) {
        CardFieldItem(
            id = column.id,
            label = prefix,
            value = "",
            wrap = wrap,
            reserveSpace = true,
        )
    } else {
        null
    }
}

private fun extractDynamicDetailField(
    column: TableColumn.DynamicDetail,
    item: TableRowData,
    prefix: String,
    dynamicDetailColor: Color?,
    wrap: Boolean,
    reserveSpace: Boolean,
): CardFieldItem? {
    val rawValue =
        item.referenceItem?.details?.get(column.jsonKey)
            ?: column.aliases.firstNotNullOfOrNull {
                item.referenceItem?.details?.get(it)
            }
    return if (!rawValue.isNullOrBlank()) {
        CardFieldItem(
            id = column.id,
            label = prefix,
            value = rawValue,
            color = dynamicDetailColor,
            wrap = wrap,
            reserveSpace = reserveSpace,
        )
    } else if (reserveSpace) {
        CardFieldItem(
            id = column.id,
            label = prefix,
            value = "",
            color = dynamicDetailColor,
            wrap = wrap,
            reserveSpace = true,
        )
    } else {
        null
    }
}

private fun extractCatalogCodeField(
    column: TableColumn,
    item: TableRowData,
    prefix: String,
    catalogCodeColor: Color?,
    wrap: Boolean,
    reserveSpace: Boolean,
): CardFieldItem? {
    val rawCat = item.referenceItem?.catalogCode
    if (rawCat.isNullOrBlank()) {
        return if (reserveSpace) {
            CardFieldItem(
                id = column.id,
                label = prefix,
                value = "",
                color = catalogCodeColor,
                wrap = wrap,
                reserveSpace = true,
            )
        } else {
            null
        }
    }
    val displayCat = rawCat
    val tooltipInfo =
        if ((item.referenceItem?.allCatalogs ?: emptyList()).isNotEmpty()) {
            (item.referenceItem?.allCatalogs ?: emptyList()).joinToString("\n") { "${it.name}: ${it.value}" }
        } else {
            item.referenceItem?.defaultCatalogFullName
        }
    return CardFieldItem(
        id = column.id,
        label = prefix,
        value = displayCat,
        infoText = tooltipInfo,
        color = catalogCodeColor,
        wrap = wrap,
        reserveSpace = reserveSpace,
    )
}

private fun extractSourceRefField(
    column: TableColumn,
    item: TableRowData,
    prefix: String,
    wrap: Boolean,
    reserveSpace: Boolean,
): CardFieldItem? {
    val sourceRef = item.referenceItem?.dataSourceItemId
    if (sourceRef.isNullOrBlank()) {
        return if (reserveSpace) {
            CardFieldItem(
                id = column.id,
                label = prefix,
                value = "",
                infoText = null,
                wrap = wrap,
                reserveSpace = true,
            )
        } else {
            null
        }
    }
    val sourceInfo = item.referenceItem?.dataSourceCode?.let { " ($it)" } ?: ""
    return CardFieldItem(
        id = column.id,
        label = prefix,
        value = "$sourceRef$sourceInfo",
        infoText = item.referenceItem?.dataSource,
        wrap = wrap,
        reserveSpace = reserveSpace,
    )
}
