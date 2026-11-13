package org.edranor.omnix.feature.catalog.ui

import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.ui.components.table.TableColumn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CardLayoutHelperTest {
    @Test
    fun testCalculateMaxCardColumns_boundaryValues() {
        // columnWidth = 230, columnSpacing = 32.
        // 1 column needs 230
        // 2 columns need 230*2 + 32 = 492
        // 3 columns need 230*3 + 32*2 = 754
        // 4 columns need 230*4 + 32*3 = 1016

        assertEquals(1, calculateMaxCardColumns(availableWidth = 200f, columnWidth = 230f, columnSpacing = 32f))
        assertEquals(1, calculateMaxCardColumns(availableWidth = 230f, columnWidth = 230f, columnSpacing = 32f))
        assertEquals(1, calculateMaxCardColumns(availableWidth = 491f, columnWidth = 230f, columnSpacing = 32f))
        assertEquals(2, calculateMaxCardColumns(availableWidth = 492f, columnWidth = 230f, columnSpacing = 32f))
        assertEquals(2, calculateMaxCardColumns(availableWidth = 753f, columnWidth = 230f, columnSpacing = 32f))
        assertEquals(3, calculateMaxCardColumns(availableWidth = 754f, columnWidth = 230f, columnSpacing = 32f))
        assertEquals(4, calculateMaxCardColumns(availableWidth = 1016f, columnWidth = 230f, columnSpacing = 32f))
        assertEquals(4, calculateMaxCardColumns(availableWidth = 1200f, columnWidth = 230f, columnSpacing = 32f))
    }

    @Test
    fun testCalculateMaxCardColumns_zeroOrNegativeInputs() {
        assertEquals(1, calculateMaxCardColumns(availableWidth = 0f, columnWidth = 230f, columnSpacing = 32f))
        assertEquals(1, calculateMaxCardColumns(availableWidth = -100f, columnWidth = 230f, columnSpacing = 32f))
        assertEquals(1, calculateMaxCardColumns(availableWidth = 500f, columnWidth = 0f, columnSpacing = 32f))
        assertEquals(1, calculateMaxCardColumns(availableWidth = 500f, columnWidth = -50f, columnSpacing = 32f))
    }

    @Test
    fun testCalculateMaxRowsPerColumn_values() {
        assertEquals(5, calculateMaxRowsPerColumn(maxHeight = 120f, fieldHeight = 24f))
        assertEquals(4, calculateMaxRowsPerColumn(maxHeight = 120f, fieldHeight = 30f))
        assertEquals(4, calculateMaxRowsPerColumn(maxHeight = 110f, fieldHeight = 24f))
        assertEquals(1, calculateMaxRowsPerColumn(maxHeight = 24f, fieldHeight = 24f))
        assertEquals(1, calculateMaxRowsPerColumn(maxHeight = 10f, fieldHeight = 24f))
        assertEquals(1, calculateMaxRowsPerColumn(maxHeight = 0f, fieldHeight = 24f))
        assertEquals(1, calculateMaxRowsPerColumn(maxHeight = -50f, fieldHeight = 24f))
        assertEquals(1, calculateMaxRowsPerColumn(maxHeight = 120f, fieldHeight = 0f))
        assertEquals(1, calculateMaxRowsPerColumn(maxHeight = 120f, fieldHeight = -10f))
        assertEquals(1, calculateMaxRowsPerColumn(maxHeight = Float.NaN, fieldHeight = 24f))
        assertEquals(1, calculateMaxRowsPerColumn(maxHeight = 120f, fieldHeight = Float.NaN))
        assertEquals(Int.MAX_VALUE, calculateMaxRowsPerColumn(maxHeight = Float.POSITIVE_INFINITY, fieldHeight = 24f))
    }

    @Test
    fun testChunkCardFields_emptyListOrZeroColumns() {
        assertTrue(chunkCardFields<String>(emptyList(), maxColumns = 3, maxRowsPerColumn = 5).isEmpty())
        assertTrue(chunkCardFields(listOf("a", "b"), maxColumns = 0, maxRowsPerColumn = 5).isEmpty())
        assertTrue(chunkCardFields(listOf("a", "b"), maxColumns = -1, maxRowsPerColumn = 5).isEmpty())
    }

    @Test
    fun testChunkCardFields_fieldsLessThanOrEqualToMaxRows_usesSingleColumn() {
        // Reproducing the comic cards case: 4 fields with maxHeight=120dp (5 rows) and wide screen (maxColumns=4).
        // Must stay in a single column instead of spreading across 4 columns in a row!
        val comicFields = listOf("Country: Great Britain", "Issue Date: 1976", "Face Value: 80p", "Description: Asterix")
        val chunked = chunkCardFields(comicFields, maxColumns = 4, maxRowsPerColumn = 5)
        assertEquals(1, chunked.size)
        assertEquals(comicFields, chunked[0])

        // Exactly at capacity (5 fields, maxRows = 5)
        val fiveFields = listOf("1", "2", "3", "4", "5")
        val chunkedFive = chunkCardFields(fiveFields, maxColumns = 4, maxRowsPerColumn = 5)
        assertEquals(1, chunkedFive.size)
        assertEquals(fiveFields, chunkedFive[0])

        // Single field
        val single = listOf("1")
        val chunkedSingle = chunkCardFields(single, maxColumns = 4, maxRowsPerColumn = 5)
        assertEquals(1, chunkedSingle.size)
        assertEquals(single, chunkedSingle[0])
    }

    @Test
    fun testChunkCardFields_fieldsExceedingMaxRows_splitsIntoColumns() {
        // 8 fields with maxRows = 5 and maxColumns = 3 -> needs ceil(8/5) = 2 columns
        val eightFields = listOf("1", "2", "3", "4", "5", "6", "7", "8")
        val chunkedEight = chunkCardFields(eightFields, maxColumns = 3, maxRowsPerColumn = 5)
        assertEquals(2, chunkedEight.size)
        assertEquals(listOf("1", "2", "3", "4"), chunkedEight[0])
        assertEquals(listOf("5", "6", "7", "8"), chunkedEight[1])

        // 8 fields with maxRows = 5 and maxColumns = 2 -> 2 columns (4 and 4, at most 5 per column)
        val chunkedEightCols2 = chunkCardFields(eightFields, maxColumns = 2, maxRowsPerColumn = 5)
        assertEquals(2, chunkedEightCols2.size)
        assertEquals(listOf("1", "2", "3", "4"), chunkedEightCols2[0])
        assertEquals(listOf("5", "6", "7", "8"), chunkedEightCols2[1])
        assertTrue(chunkedEightCols2[0].size <= 5)
        assertTrue(chunkedEightCols2[1].size <= 5)

        // 9 fields with maxRows = 5 and maxColumns = 2 -> 2 columns (5 and 4, at most 5 per column)
        val nineFields = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9")
        val chunkedNine = chunkCardFields(nineFields, maxColumns = 2, maxRowsPerColumn = 5)
        assertEquals(2, chunkedNine.size)
        assertEquals(listOf("1", "2", "3", "4", "5"), chunkedNine[0])
        assertEquals(listOf("6", "7", "8", "9"), chunkedNine[1])
        assertTrue(chunkedNine[0].size <= 5)
        assertTrue(chunkedNine[1].size <= 5)

        // 6 fields with maxRows = 2 and maxColumns = 4 -> needs ceil(6/2) = 3 columns
        val sixFields = listOf("1", "2", "3", "4", "5", "6")
        val chunkedSix = chunkCardFields(sixFields, maxColumns = 4, maxRowsPerColumn = 2)
        assertEquals(3, chunkedSix.size)
        assertEquals(listOf("1", "2"), chunkedSix[0])
        assertEquals(listOf("3", "4"), chunkedSix[1])
        assertEquals(listOf("5", "6"), chunkedSix[2])

        // 7 fields with maxRows = 3 and maxColumns = 4 -> needs ceil(7/3) = 3 columns (balanced: 3, 2, 2)
        val sevenFields = listOf("1", "2", "3", "4", "5", "6", "7")
        val chunkedSeven = chunkCardFields(sevenFields, maxColumns = 4, maxRowsPerColumn = 3)
        assertEquals(3, chunkedSeven.size)
        assertEquals(listOf("1", "2", "3"), chunkedSeven[0])
        assertEquals(listOf("4", "5"), chunkedSeven[1])
        assertEquals(listOf("6", "7"), chunkedSeven[2])

        // 10 fields with maxRows = 4 and maxColumns = 3 -> needs ceil(10/4) = 3 columns (balanced: 4, 3, 3)
        val tenFields = (1..10).map { "$it" }
        val chunkedTen = chunkCardFields(tenFields, maxColumns = 3, maxRowsPerColumn = 4)
        assertEquals(3, chunkedTen.size)
        assertEquals(listOf("1", "2", "3", "4"), chunkedTen[0])
        assertEquals(listOf("5", "6", "7"), chunkedTen[1])
        assertEquals(listOf("8", "9", "10"), chunkedTen[2])

        // 10 fields with maxRows = 5 and maxColumns = 2 -> needs ceil(10/5) = 2 columns (5 and 5)
        val chunkedTenRows5 = chunkCardFields(tenFields, maxColumns = 2, maxRowsPerColumn = 5)
        assertEquals(2, chunkedTenRows5.size)
        assertEquals(listOf("1", "2", "3", "4", "5"), chunkedTenRows5[0])
        assertEquals(listOf("6", "7", "8", "9", "10"), chunkedTenRows5[1])
        assertTrue(chunkedTenRows5[0].size <= 5)
        assertTrue(chunkedTenRows5[1].size <= 5)

        // 11 fields with maxRows = 5 and maxColumns = 3 -> needs ceil(11/5) = 3 columns (balanced: 4, 4, 3)
        val elevenFields = (1..11).map { "$it" }
        val chunkedEleven = chunkCardFields(elevenFields, maxColumns = 3, maxRowsPerColumn = 5)
        assertEquals(3, chunkedEleven.size)
        assertEquals(listOf("1", "2", "3", "4"), chunkedEleven[0])
        assertEquals(listOf("5", "6", "7", "8"), chunkedEleven[1])
        assertEquals(listOf("9", "10", "11"), chunkedEleven[2])
        assertTrue(chunkedEleven.all { it.size <= 5 })
    }

    @Test
    fun testChunkCardFields_infiniteMaxHeight_staysInSingleColumn() {
        val tenFields = (1..10).map { "$it" }
        val maxRows = calculateMaxRowsPerColumn(maxHeight = Float.POSITIVE_INFINITY)
        val chunked = chunkCardFields(tenFields, maxColumns = 4, maxRowsPerColumn = maxRows)
        assertEquals(1, chunked.size)
        assertEquals(tenFields, chunked[0])
    }

    @Test
    fun testChunkCardFields_constrainedMaxColumns_staysWithinMaxColumns() {
        // 8 fields with maxRows = 5, but narrow window (maxColumns = 1) -> stays 1 column
        val eightFields = listOf("1", "2", "3", "4", "5", "6", "7", "8")
        val chunked = chunkCardFields(eightFields, maxColumns = 1, maxRowsPerColumn = 5)
        assertEquals(1, chunked.size)
        assertEquals(eightFields, chunked[0])

        // 10 fields with maxRows = 2, maxColumns = 2 -> capped at 2 columns
        val tenFields = (1..10).map { "$it" }
        val chunkedTen = chunkCardFields(tenFields, maxColumns = 2, maxRowsPerColumn = 2)
        assertEquals(2, chunkedTen.size)
        assertEquals(listOf("1", "2", "3", "4", "5"), chunkedTen[0])
        assertEquals(listOf("6", "7", "8", "9", "10"), chunkedTen[1])
    }

    @Test
    fun testChunkCardFields_edgeCases() {
        val fourFields = listOf("A", "B", "C", "D")

        // maxRowsPerColumn <= 0 defaults to 1 column
        val chunkedZeroRows = chunkCardFields(fourFields, maxColumns = 4, maxRowsPerColumn = 0)
        assertEquals(1, chunkedZeroRows.size)
        assertEquals(fourFields, chunkedZeroRows[0])

        val chunkedNegativeRows = chunkCardFields(fourFields, maxColumns = 4, maxRowsPerColumn = -2)
        assertEquals(1, chunkedNegativeRows.size)
        assertEquals(fourFields, chunkedNegativeRows[0])

        // 1 field with 1 maxColumn and 1 maxRow
        val singleField = listOf("X")
        val chunkedSingle = chunkCardFields(singleField, maxColumns = 1, maxRowsPerColumn = 1)
        assertEquals(1, chunkedSingle.size)
        assertEquals(singleField, chunkedSingle[0])

        // maxRowsPerColumn = 1 with 4 fields and maxColumns = 4 -> 4 columns (1 field per column)
        val chunkedOneRow = chunkCardFields(fourFields, maxColumns = 4, maxRowsPerColumn = 1)
        assertEquals(4, chunkedOneRow.size)
        assertEquals(listOf("A"), chunkedOneRow[0])
        assertEquals(listOf("B"), chunkedOneRow[1])
        assertEquals(listOf("C"), chunkedOneRow[2])
        assertEquals(listOf("D"), chunkedOneRow[3])
    }

    @Test
    fun testExtractCardBodyFields_filtersAndFormatsProperly() {
        val item =
            ReferenceItemModel(
                id = "item-1",
                categoryId = CategoryId("cat-1"),
                categoryCode = null,
                categoryName = null,
                countryId = CountryId("country-1"),
                countryName = "Great Britain",
                countryShortName = null,
                title = "20 Pounds",
                issueYear = 1934L,
                issueDate = "1934-09-20",
                issueDateNum = null,
                faceValue = "£20",
                faceValueNum = 20.0,
                denominationId = null,
                denominationName = null,
                denominationSymbol = null,
                denominationDisplayName = null,
                denominationIsSymbolPrefix = false,
                catalogCode = "P-337x",
                defaultCatalogName = null,
                defaultCatalogFullName = null,
                allCatalogs = emptyList(),
                primaryImage = null,
                altImage = null,
                images = emptyList(),
                details = mapOf("Description" to "Operation Bernhard"),
            )

        val columns =
            listOf(
                TableColumn.CoreDetail("image", "Image"),
                TableColumn.CoreDetail("variant", "Variant"),
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.CoreDetail("issued", "Issue Date"),
                TableColumn.CoreDetail("face_value", "Face Value"),
                TableColumn.DynamicDetail("Description", label = "Description"),
                TableColumn.Spacer(uid = "spacer-1"),
            )

        val fields = extractCardBodyFields(item = item, bodyColumns = columns)

        // image and variant are skipped
        assertEquals(5, fields.size)
        assertEquals("Country", fields[0].label)
        assertEquals("Great Britain", fields[0].value)
        assertEquals("Issue Date", fields[1].label)
        assertEquals("1934-09-20", fields[1].value)
        assertEquals("Face Value", fields[2].label)
        assertEquals("£20", fields[2].value)
        assertEquals("Description", fields[3].label)
        assertEquals("Operation Bernhard", fields[3].value)
        assertTrue(fields[4].isSpacer)
    }

    @Test
    fun testExtractCardBodyFields_respectsWrapOption() {
        val item =
            ReferenceItemModel(
                id = "item-1",
                categoryId = CategoryId("cat-1"),
                categoryCode = null,
                categoryName = null,
                countryId = CountryId("country-1"),
                countryName = "Great Britain",
                countryShortName = null,
                title = "20 Pounds",
                issueYear = 1934L,
                issueDate = "1934-09-20",
                issueDateNum = null,
                faceValue = "£20",
                faceValueNum = 20.0,
                denominationId = null,
                denominationName = null,
                denominationSymbol = null,
                denominationDisplayName = null,
                denominationIsSymbolPrefix = false,
                catalogCode = "P-337x",
                defaultCatalogName = null,
                defaultCatalogFullName = null,
                allCatalogs = emptyList(),
                primaryImage = null,
                altImage = null,
                images = emptyList(),
                details = mapOf("Description" to "Long descriptive text"),
            )

        val columns =
            listOf(
                TableColumn.CoreDetail("country", "Country", wrap = false),
                TableColumn.DynamicDetail("Description", label = "Description", wrap = false),
            )

        val fieldsNoWrap = extractCardBodyFields(item = item, bodyColumns = columns)
        kotlin.test.assertFalse(fieldsNoWrap[0].wrap)
        kotlin.test.assertFalse(fieldsNoWrap[1].wrap)

        val fieldsWithWrap =
            extractCardBodyFields(
                item = item,
                bodyColumns = columns,
                fieldWraps = mapOf("Description" to true),
            )
        kotlin.test.assertFalse(fieldsWithWrap[0].wrap)
        assertTrue(fieldsWithWrap[1].wrap)
    }

    @Test
    fun testExtractCardBodyFields_reserveSpace_omitsWhenFalse_allocatesWhenTrue() {
        val item =
            ReferenceItemModel(
                id = "item-1",
                categoryId = CategoryId("cat-1"),
                categoryCode = null,
                categoryName = null,
                countryId = CountryId("country-1"),
                countryName = "Great Britain",
                countryShortName = null,
                title = "20 Pounds",
                issueYear = 1934L,
                issueDate = null,
                issueDateNum = null,
                faceValue = null,
                faceValueNum = null,
                denominationId = null,
                denominationName = null,
                denominationSymbol = null,
                denominationDisplayName = null,
                denominationIsSymbolPrefix = false,
                catalogCode = null,
                defaultCatalogName = null,
                defaultCatalogFullName = null,
                allCatalogs = emptyList(),
                primaryImage = null,
                altImage = null,
                images = emptyList(),
                details = emptyMap(),
            )

        val columns =
            listOf(
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.CoreDetail("issued", "Issue Date"),
                TableColumn.DynamicDetail("Watermark", label = "Watermark"),
            )

        // Without reserveSpace: only country is returned because others are null/blank
        val fieldsWithoutReserve = extractCardBodyFields(item = item, bodyColumns = columns)
        assertEquals(1, fieldsWithoutReserve.size)
        assertEquals("Country", fieldsWithoutReserve[0].label)
        assertEquals("Great Britain", fieldsWithoutReserve[0].value)

        // With reserveSpace on issued and Watermark:
        val fieldsWithReserve =
            extractCardBodyFields(
                item = item,
                bodyColumns = columns,
                fieldReserveSpaces =
                    mapOf(
                        "issued" to true,
                        "Watermark" to true,
                    ),
            )
        assertEquals(3, fieldsWithReserve.size)
        assertEquals("Country", fieldsWithReserve[0].label)
        assertEquals("Great Britain", fieldsWithReserve[0].value)

        assertEquals("Issue Date", fieldsWithReserve[1].label)
        assertEquals("", fieldsWithReserve[1].value)
        assertTrue(fieldsWithReserve[1].reserveSpace)

        assertEquals("Watermark", fieldsWithReserve[2].label)
        assertEquals("", fieldsWithReserve[2].value)
        assertTrue(fieldsWithReserve[2].reserveSpace)
    }

    @Test
    fun testExtractCardBodyFields_emptySourceRef_doesNotPopulateInfoText() {
        val item =
            ReferenceItemModel(
                id = "item-1",
                categoryId = CategoryId("cat-1"),
                categoryCode = null,
                categoryName = null,
                countryId = CountryId("country-1"),
                countryName = "Great Britain",
                countryShortName = null,
                title = "20 Pounds",
                issueYear = 1934L,
                issueDate = null,
                issueDateNum = null,
                faceValue = null,
                faceValueNum = null,
                denominationId = null,
                denominationName = null,
                denominationSymbol = null,
                denominationDisplayName = null,
                denominationIsSymbolPrefix = false,
                catalogCode = null,
                defaultCatalogName = null,
                defaultCatalogFullName = null,
                allCatalogs = emptyList(),
                primaryImage = null,
                altImage = null,
                images = emptyList(),
                dataSource = "Colnect",
                dataSourceItemId = null,
                details = emptyMap(),
            )

        val columns =
            listOf(
                TableColumn.CoreDetail("Data Source Item ID", "Source ID", coreMapping = "data_source_item_id"),
            )

        val fieldsWithReserve =
            extractCardBodyFields(
                item = item,
                bodyColumns = columns,
                fieldReserveSpaces = mapOf("Data Source Item ID" to true),
            )

        assertEquals(1, fieldsWithReserve.size)
        assertEquals("Source ID", fieldsWithReserve[0].label)
        assertEquals("", fieldsWithReserve[0].value)
        assertTrue(fieldsWithReserve[0].reserveSpace)
        kotlin.test.assertNull(fieldsWithReserve[0].infoText)
    }

    @Test
    fun testExtractCardBodyFields_coreMappingFallbackForWrapAndReserveSpace() {
        val item =
            ReferenceItemModel(
                id = "item-1",
                categoryId = CategoryId("cat-1"),
                categoryCode = null,
                categoryName = null,
                countryId = CountryId("country-1"),
                countryName = "Great Britain",
                countryShortName = null,
                title = "20 Pounds",
                issueYear = 1934L,
                issueDate = null,
                issueDateNum = null,
                faceValue = null,
                faceValueNum = null,
                denominationId = null,
                denominationName = null,
                denominationSymbol = null,
                denominationDisplayName = null,
                denominationIsSymbolPrefix = false,
                catalogCode = "SG-123",
                defaultCatalogName = null,
                defaultCatalogFullName = null,
                allCatalogs = emptyList(),
                primaryImage = null,
                altImage = null,
                images = emptyList(),
                details = emptyMap(),
            )

        val columns =
            listOf(
                TableColumn.CoreDetail("Catalog Ref", "Catalog Ref", coreMapping = "catalog_code"),
                TableColumn.CoreDetail("Issue Date", "Issued", coreMapping = "issued"),
            )

        // Keyed by coreMapping ("catalog_code" and "issued")
        val fields =
            extractCardBodyFields(
                item = item,
                bodyColumns = columns,
                fieldWraps = mapOf("catalog_code" to true),
                fieldReserveSpaces = mapOf("issued" to true),
            )

        assertEquals(2, fields.size)
        assertEquals("Catalog Ref", fields[0].label)
        assertEquals("SG-123", fields[0].value)
        assertTrue(fields[0].wrap)

        assertEquals("Issued", fields[1].label)
        assertEquals("", fields[1].value)
        assertTrue(fields[1].reserveSpace)
    }

    @Test
    fun testWrapTextToLines_shortText_returnsSingleLine() {
        val lines = wrapTextToLines("Short description", charsPerLine = 35)
        assertEquals(1, lines.size)
        assertEquals("Short description", lines[0])
    }

    @Test
    fun testWrapTextToLines_emptyOrBlankText() {
        val emptyLines = wrapTextToLines("", charsPerLine = 35)
        assertEquals(listOf(""), emptyLines)

        val blankLines = wrapTextToLines("   ", charsPerLine = 35)
        assertEquals(listOf(""), blankLines)
    }

    @Test
    fun testWrapTextToLines_longText_wrapsAtWordBoundaries() {
        val text = "Front: Head king George VI (left, 1937-1952) designer: (below trucation)"
        // charsPerLine = 35
        val lines = wrapTextToLines(text, charsPerLine = 35)
        assertTrue(lines.size >= 2)
        assertTrue(lines.all { it.length <= 35 })
        // Words should not be broken
        assertEquals("Front: Head king George VI (left,", lines[0])
        assertEquals("1937-1952) designer: (below", lines[1])
        assertEquals("trucation)", lines[2])
    }

    @Test
    fun testWrapTextToLines_preservesNewlines() {
        val text = "Line 1\nLine 2\nLine 3"
        val lines = wrapTextToLines(text, charsPerLine = 35)
        assertEquals(listOf("Line 1", "Line 2", "Line 3"), lines)
    }

    @Test
    fun testWrapTextToLines_longWordWithoutSpaces_chunksWord() {
        val longWord = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        val lines = wrapTextToLines(longWord, charsPerLine = 10)
        assertEquals(4, lines.size)
        assertEquals("ABCDEFGHIJ", lines[0])
        assertEquals("KLMNOPQRST", lines[1])
        assertEquals("UVWXYZ0123", lines[2])
        assertEquals("456789", lines[3])
    }

    @Test
    fun testFlowCardFields_multilineExceedingRemainingSpace_startsAtTopOfNextColumn() {
        // Col 0 has 3 single-line fields. maxRows = 5 -> remaining space = 2 rows.
        // Multiline description needs 4 lines > 2 rows remaining.
        // It should start at the top of Col 1 instead of starting in Col 0.
        val fields =
            listOf(
                CardFieldItem(id = "country", label = "Country", value = "Great Britain"),
                CardFieldItem(id = "issued", label = "Issue Date", value = "1951"),
                CardFieldItem(id = "face_value", label = "Face Value", value = "5s"),
                CardFieldItem(
                    id = "description",
                    label = "Description",
                    value = "Line 1\nLine 2\nLine 3\nLine 4",
                    wrap = true,
                ),
            )

        val columns = flowCardFields(fields, maxColumns = 3, maxRowsPerColumn = 5)

        assertEquals(2, columns.size)
        // Col 0 has Country, Issue Date, Face Value
        assertEquals(3, columns[0].size)
        assertEquals("Country", columns[0][0].label)
        assertEquals("Issue Date", columns[0][1].label)
        assertEquals("Face Value", columns[0][2].label)

        // Col 1 starts with Description at the top!
        assertEquals(1, columns[1].size)
        assertEquals("Description", columns[1][0].label)
        assertEquals("Line 1\nLine 2\nLine 3\nLine 4", columns[1][0].value)
        assertEquals(4, columns[1][0].maxLines)
    }

    @Test
    fun testFlowCardFields_multilineExceedingColumnCapacity_startsAtTopOfNextColumnAndTruncatesWithoutFlowing() {
        // Col 0 has 3 single-line fields. maxRows = 5 -> remaining = 2 rows.
        // Description has 8 lines:
        // Exceeds Col 0 (8 > 2) -> starts at top of Col 1.
        // In Col 1, takes 5 lines (maxRows = 5) and truncates with full text in infoText tooltip.
        // It must NOT flow into Col 2!
        val fullDescription = (1..8).joinToString("\n") { "Detail line $it" }
        val fields =
            listOf(
                CardFieldItem(id = "country", label = "Country", value = "Great Britain"),
                CardFieldItem(id = "issued", label = "Issue Date", value = "1951"),
                CardFieldItem(id = "face_value", label = "Face Value", value = "5s"),
                CardFieldItem(
                    id = "description",
                    label = "Description",
                    value = fullDescription,
                    wrap = true,
                ),
            )

        val columns = flowCardFields(fields, maxColumns = 4, maxRowsPerColumn = 5)

        // Only 2 columns created (Col 0 and Col 1), does NOT flow into Col 2!
        assertEquals(2, columns.size)

        // Column 0
        assertEquals(3, columns[0].size)
        assertEquals("Country", columns[0][0].label)
        assertEquals("Issue Date", columns[0][1].label)
        assertEquals("Face Value", columns[0][2].label)

        // Column 1: Description at top of Col 1, capped at 5 lines, tooltip has full text
        assertEquals(1, columns[1].size)
        assertEquals("Description", columns[1][0].label)
        assertEquals(5, columns[1][0].maxLines)
        assertEquals(fullDescription, columns[1][0].value)
        assertEquals(fullDescription, columns[1][0].infoText)
    }

    @Test
    fun testFlowCardFields_multilineFittingInRemainingSpace_staysInCurrentColumn() {
        // Col 0 has 2 single-line fields. maxRows = 5 -> remaining = 3 rows.
        // Description has 2 lines <= 3 rows.
        // It should stay in Col 0!
        val fields =
            listOf(
                CardFieldItem(id = "country", label = "Country", value = "Great Britain"),
                CardFieldItem(id = "issued", label = "Issue Date", value = "1951"),
                CardFieldItem(
                    id = "description",
                    label = "Description",
                    value = "Line 1\nLine 2",
                    wrap = true,
                ),
            )

        val columns = flowCardFields(fields, maxColumns = 3, maxRowsPerColumn = 5)

        assertEquals(1, columns.size)
        assertEquals(3, columns[0].size)
        assertEquals("Country", columns[0][0].label)
        assertEquals("Issue Date", columns[0][1].label)
        assertEquals("Description", columns[0][2].label)
        assertEquals("Line 1\nLine 2", columns[0][2].value)
    }

    @Test
    fun testFlowCardFields_wrapFalse_treatedAsSingleRow() {
        // Description has 10 lines of text, but wrap = false.
        // It must NOT wrap or split across columns!
        val fields =
            listOf(
                CardFieldItem(id = "country", label = "Country", value = "Great Britain"),
                CardFieldItem(id = "issued", label = "Issue Date", value = "1951"),
                CardFieldItem(
                    id = "description",
                    label = "Description",
                    value = (1..10).joinToString("\n") { "Line $it" },
                    wrap = false,
                ),
            )

        val columns = flowCardFields(fields, maxColumns = 3, maxRowsPerColumn = 5)

        assertEquals(1, columns.size)
        assertEquals(3, columns[0].size)
        assertEquals("Description", columns[0][2].label)
    }

    @Test
    fun testFlowCardFields_maxColumnsReached_doesNotExceedMaxRowsPerColumn() {
        // Description has 20 lines, maxRows = 5, maxColumns = 2.
        // Col 0 has 3 fields, remaining = 2. Description (20 lines) starts at Col 1.
        // Col 1 takes 5 lines. Cannot open Col 2 because maxColumns = 2!
        // Col 1 must have at most 5 lines and not blow out height.
        val fields =
            listOf(
                CardFieldItem(id = "country", label = "Country", value = "Great Britain"),
                CardFieldItem(id = "issued", label = "Issue Date", value = "1951"),
                CardFieldItem(id = "face_value", label = "Face Value", value = "5s"),
                CardFieldItem(
                    id = "description",
                    label = "Description",
                    value = (1..20).joinToString("\n") { "Line $it" },
                    wrap = true,
                ),
            )

        val columns = flowCardFields(fields, maxColumns = 2, maxRowsPerColumn = 5)

        assertEquals(2, columns.size)
        assertEquals(3, columns[0].size)
        assertEquals(1, columns[1].size)
        assertEquals(5, columns[1][0].maxLines)
        assertEquals((1..20).joinToString("\n") { "Line $it" }, columns[1][0].infoText)
    }

    @Test
    fun testFlowCardFields_multilineExceedingColumnCapacity_inFirstColumn_truncatesWithoutFlowing() {
        val fullDescription = (1..8).joinToString("\n") { "Line $it" }
        val fields =
            listOf(
                CardFieldItem(
                    id = "description",
                    label = "Description",
                    value = fullDescription,
                    wrap = true,
                ),
            )

        val columns = flowCardFields(fields, maxColumns = 3, maxRowsPerColumn = 5)

        assertEquals(1, columns.size)
        assertEquals(1, columns[0].size)
        assertEquals("Description", columns[0][0].label)
        assertEquals(5, columns[0][0].maxLines)
        assertEquals(fullDescription, columns[0][0].value)
        assertEquals(fullDescription, columns[0][0].infoText)
    }

    @Test
    fun testFlowCardFields_fieldsAfterTruncatedMultilineField_flowIntoNextColumn() {
        val fullDescription = (1..8).joinToString("\n") { "Detail line $it" }
        val fields =
            listOf(
                CardFieldItem(id = "country", label = "Country", value = "Great Britain"),
                CardFieldItem(id = "issued", label = "Issue Date", value = "1951"),
                CardFieldItem(id = "face_value", label = "Face Value", value = "5s"),
                CardFieldItem(
                    id = "description",
                    label = "Description",
                    value = fullDescription,
                    wrap = true,
                ),
                CardFieldItem(id = "watermark", label = "Watermark", value = "Crown CA"),
            )

        val columns = flowCardFields(fields, maxColumns = 4, maxRowsPerColumn = 5)

        assertEquals(3, columns.size)
        assertEquals(3, columns[0].size)
        assertEquals(1, columns[1].size)
        assertEquals("Description", columns[1][0].label)
        assertEquals(5, columns[1][0].maxLines)
        assertEquals(fullDescription, columns[1][0].infoText)

        assertEquals(1, columns[2].size)
        assertEquals("Watermark", columns[2][0].label)
        assertEquals("Crown CA", columns[2][0].value)
    }

    @Test
    fun testFlowCardFields_multilineFitting_doesNotSetInfoTextWhenNotTruncated() {
        val shortDescription = "Line 1\nLine 2"
        val fields =
            listOf(
                CardFieldItem(id = "country", label = "Country", value = "Great Britain"),
                CardFieldItem(
                    id = "description",
                    label = "Description",
                    value = shortDescription,
                    wrap = true,
                ),
            )

        val columns = flowCardFields(fields, maxColumns = 3, maxRowsPerColumn = 5)

        assertEquals(1, columns.size)
        assertEquals(2, columns[0].size)
        assertEquals("Description", columns[0][1].label)
        assertEquals(2, columns[0][1].maxLines)
        kotlin.test.assertNull(columns[0][1].infoText)
    }

    @Test
    fun testExtractCardTitleColumns_skipsImagesVariantAndSpacer_worksWhenTitleFieldCountIs1() {
        // In defaultInventoryColumns, index 0 is TableColumn.CoreDetail(name = "Images", coreMapping = "image")
        // and index 1 is TableColumn.CoreDetail(name = "Catalog Ref", coreMapping = "catalog_code").
        val inventoryColumns =
            listOf(
                TableColumn.CoreDetail(name = "Images", label = "Images", coreMapping = "image"),
                TableColumn.CoreDetail(name = "Variant", label = "Variant", coreMapping = "variant"),
                TableColumn.Spacer(uid = "spacer-top"),
                TableColumn.CoreDetail(name = "Catalog Ref", label = "Catalog Ref", coreMapping = "catalog_code"),
                TableColumn.CoreDetail(name = "Title", label = "Title", coreMapping = "title"),
                TableColumn.CoreDetail(name = "Country", label = "Country", coreMapping = "country"),
            )

        val titleCols1 = extractCardTitleColumns(inventoryColumns, titleFieldCount = 1)
        assertEquals(1, titleCols1.size)
        assertEquals("Catalog Ref", titleCols1[0].id)

        val titleCols2 = extractCardTitleColumns(inventoryColumns, titleFieldCount = 2)
        assertEquals(2, titleCols2.size)
        assertEquals(listOf("Catalog Ref", "Title"), titleCols2.map { it.id })

        val titleCols0 = extractCardTitleColumns(inventoryColumns, titleFieldCount = 0)
        assertTrue(titleCols0.isEmpty())
    }

    @Test
    fun testExtractCardTitleText_resolvesReferenceAndInventoryFields_whenTitleFieldCountIs1AndGreater() {
        val refItem =
            ReferenceItemModel(
                id = "ref-34915",
                categoryId = CategoryId("coins"),
                countryId = CountryId("th"),
                countryName = "Thailand",
                title = "10 Baht",
                catalogCode = "Y# 439",
                primaryImage = "img-uuid-123",
                details = mapOf("Mint" to "Royal Thai Mint"),
            )
        val inventoryRow =
            object : org.edranor.omnix.feature.catalog.domain.TableRowData {
                override val id: String = "inv-1"
                override val referenceItem: ReferenceItemModel = refItem
                override val inventoryStatus: String = "FOR_SALE"
                override val conditionCode: String = "UNC"
                override val locationSummaries: String = "Cabinet A / Tray 2"
                override val inventoryQuantity: Int = 3
            }

        val defaultInvCols = TableColumn.defaultInventoryColumns

        // Title Fields = 1 on defaultInventoryColumns -> first eligible column is "Catalog Ref" (skips "Images")
        val titleCols1 = extractCardTitleColumns(defaultInvCols, titleFieldCount = 1)
        assertEquals(listOf("Catalog Ref"), titleCols1.map { it.id })
        assertEquals("Y# 439", extractCardTitleText(inventoryRow, titleCols1))

        // Title Fields = 2 on defaultInventoryColumns -> "Catalog Ref" and "Title"
        val titleCols2 = extractCardTitleColumns(defaultInvCols, titleFieldCount = 2)
        assertEquals(listOf("Catalog Ref", "Title"), titleCols2.map { it.id })
        assertEquals("Y# 439 - 10 Baht", extractCardTitleText(inventoryRow, titleCols2))

        // Inventory-specific columns used as Title Fields (Condition, Location, Status)
        val invTitleCols =
            extractCardTitleColumns(
                listOf(
                    TableColumn.CoreDetail(name = "Images", label = "Images", coreMapping = "image"),
                    TableColumn.CoreDetail(name = "Condition", label = "Grade", coreMapping = "condition_code"),
                    TableColumn.CoreDetail(name = "Location", label = "Location", coreMapping = "location"),
                    TableColumn.DynamicDetail(jsonKey = "Mint", label = "Mint"),
                ),
                titleFieldCount = 3,
            )
        assertEquals("UNC - Cabinet A / Tray 2 - Royal Thai Mint", extractCardTitleText(inventoryRow, invTitleCols))
    }

    @Test
    fun testDerivedTitleAndFaceValueInscription_resolvesBritishAndWorldCoins() {
        val gbShilling =
            ReferenceItemModel(
                id = "gb-1953-1s",
                countryName = "Great Britain",
                issueYear = 1953L,
                faceValue = "1/-",
                denominationName = "Shilling",
                title = null,
            )
        assertEquals("One Shilling", gbShilling.displayFaceValueInscription)
        assertEquals("1953 One Shilling", gbShilling.derivedTitle)
        assertEquals("Great Britain 1953 One Shilling", gbShilling.displayTitle)
        assertEquals(
            "One Shilling",
            org.edranor.omnix.feature.catalog.domain.CoreFieldResolver.getReferenceValue(gbShilling, "face_value_inscription"),
        )
        assertEquals(
            "1953 One Shilling",
            org.edranor.omnix.feature.catalog.domain.CoreFieldResolver.getReferenceValue(gbShilling, "derived_title"),
        )

        val gbHalfCrown =
            ReferenceItemModel(
                id = "gb-1942-2s6d",
                countryName = "Great Britain",
                issueYear = 1942L,
                faceValue = "2/6",
                denominationName = "Half Crown",
                title = "Scottish Crest",
            )
        assertEquals("Half Crown", gbHalfCrown.displayFaceValueInscription)
        assertEquals("1942 Half Crown", gbHalfCrown.derivedTitle)
        assertEquals("Scottish Crest", gbHalfCrown.displayTitle)

        val thailandBaht =
            ReferenceItemModel(
                id = "th-1996-10b",
                countryName = "Thailand",
                issueYear = 1996L,
                faceValue = "10 Baht",
                denominationName = "Baht",
                faceValueInscription = "10 Baht",
            )
        assertEquals("10 Baht", thailandBaht.displayFaceValueInscription)
        assertEquals("1996 10 Baht", thailandBaht.derivedTitle)

        // Using Derived Title as the single Card Title column (Title Fields = 1)
        val cols =
            extractCardTitleColumns(
                listOf(
                    TableColumn.CoreDetail(name = "Images", label = "Images", coreMapping = "image"),
                    TableColumn.CoreDetail(name = "Derived Title", label = "Derived Title", coreMapping = "derived_title"),
                ),
                titleFieldCount = 1,
            )
        assertEquals("1942 Half Crown", extractCardTitleText(gbHalfCrown, cols))
    }
}
