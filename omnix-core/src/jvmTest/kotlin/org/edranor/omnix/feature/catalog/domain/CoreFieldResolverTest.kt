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

package org.edranor.omnix.feature.catalog.domain

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CoreFieldResolverTest {
    private val baseItem =
        ReferenceItemModel(
            id = "item_123",
            categoryId = CategoryId("cat_stamps"),
            categoryCode = "stamps",
            categoryName = "Stamps",
            countryId = CountryId("c_us"),
            countryName = "United States",
            countryCode = "US",
            countryShortName = "USA",
            title = "Inverted Jenny",
            issueYear = 1918L,
            issueDate = "1918-05-10",
            faceValue = "24c",
            faceValueNum = 0.24,
            denominationName = "Cent",
            dataSourceId = DataSourceId("colnect"),
            dataSourceItemId = "col_456",
            majorVariantRootDataSourceItemId = "maj_1",
            minorVariantRootDataSourceItemId = "min_1",
            overprintRootDataSourceItemId = "ovr_1",
            catalogCode = "Scott 24c",
            catalogCodePrefix = "Scott",
            catalogCodeNumber = 24.0,
            catalogCodeSuffix = "c",
            defaultCatalogName = "Scott",
            defaultCatalogFullName = "Scott Specialized",
            dataSourceCode = "CLN",
            dataSource = "Colnect",
            primaryImage = "jenny.jpg",
            details = mapOf("color" to "Carmine rose and blue"),
        )

    @Test
    fun testResolveDataSourceItemId_directProperty() {
        assertEquals("col_456", CoreFieldResolver.resolveDataSourceItemId(baseItem))
        assertEquals("col_456", CoreFieldResolver.resolveSourceRef(baseItem))
    }

    @Test
    fun testResolveDataSourceItemId_fromCandidateKeysInDetails() {
        val candidateKeys =
            listOf(
                "data source item id", "data_source_item_id", "data source id", "data_source_id",
                "source_ref", "source id", "source_id", "source ref", "sourceid", "sourceref",
                "sourcereference", "source_reference",
            )

        for (key in candidateKeys) {
            val itemWithoutDirectId =
                baseItem.copy(
                    dataSourceItemId = null,
                    details = mapOf(key to "ref_from_$key"),
                )
            assertEquals("ref_from_$key", CoreFieldResolver.resolveDataSourceItemId(itemWithoutDirectId))
        }
    }

    @Test
    fun testResolveDataSourceItemId_fallbackToDataSourceIdUnlessPrefixedWithSrc() {
        val itemWithValidDsId =
            baseItem.copy(
                dataSourceItemId = null,
                dataSourceId = DataSourceId("external_system_id"),
                details = emptyMap(),
            )
        assertEquals("external_system_id", CoreFieldResolver.resolveDataSourceItemId(itemWithValidDsId))

        val itemWithSrcDsId =
            baseItem.copy(
                dataSourceItemId = null,
                dataSourceId = DataSourceId("src_omnix"),
                details = emptyMap(),
            )
        assertEquals("", CoreFieldResolver.resolveDataSourceItemId(itemWithSrcDsId))
    }

    @Test
    fun testGetReferenceValue_standardProperties() {
        assertEquals("item_123", CoreFieldResolver.getReferenceValue(baseItem, "id"))
        assertEquals("item_123", CoreFieldResolver.getReferenceValue(baseItem, "fix_uuid"))
        assertEquals("item_123", CoreFieldResolver.getReferenceValue(baseItem, "dyn_item id"))
        assertEquals("jenny.jpg", CoreFieldResolver.getReferenceValue(baseItem, "image"))
        assertEquals("USA", CoreFieldResolver.getReferenceValue(baseItem, "country"))
        assertEquals("US", CoreFieldResolver.getReferenceValue(baseItem, "country.code"))
        assertEquals("USA", CoreFieldResolver.getReferenceValue(baseItem, "country.short_name"))
        assertEquals("Scott 24c", CoreFieldResolver.getReferenceValue(baseItem, "catalog_code"))
        assertEquals("1918-05-10", CoreFieldResolver.getReferenceValue(baseItem, "issued"))
        assertEquals("1918", CoreFieldResolver.getReferenceValue(baseItem, "issue_year"))
        assertEquals("Inverted Jenny", CoreFieldResolver.getReferenceValue(baseItem, "title"))
        assertNull(CoreFieldResolver.getReferenceValue(baseItem, "variant"))
        assertEquals("24c", CoreFieldResolver.getReferenceValue(baseItem, "face_value"))
        assertEquals("24 Cent", CoreFieldResolver.getReferenceValue(baseItem.copy(faceValue = "24"), "face_value"))
        assertEquals("0.24", CoreFieldResolver.getReferenceValue(baseItem, "face_value_num"))
        assertEquals("Cent", CoreFieldResolver.getReferenceValue(baseItem, "denomination"))
        assertEquals("col_456", CoreFieldResolver.getReferenceValue(baseItem, "source_ref"))
        assertEquals("Colnect", CoreFieldResolver.getReferenceValue(baseItem, "data_source"))
        assertEquals("CLN", CoreFieldResolver.getReferenceValue(baseItem, "source_code"))
        assertEquals("Scott Specialized", CoreFieldResolver.getReferenceValue(baseItem, "publisher"))
        assertEquals("Stamps", CoreFieldResolver.getReferenceValue(baseItem, "category"))
        assertEquals("maj_1", CoreFieldResolver.getReferenceValue(baseItem, "major_variant"))
        assertEquals("min_1", CoreFieldResolver.getReferenceValue(baseItem, "minor_variant"))
        assertEquals("ovr_1", CoreFieldResolver.getReferenceValue(baseItem, "overprint"))

        // Also test country when countryShortName is null or blank
        assertEquals("USA", CoreFieldResolver.getReferenceValue(baseItem, "country.display_name"))
        assertEquals("USA", CoreFieldResolver.getReferenceValue(baseItem, "country_display_name"))
        assertEquals("USA", CoreFieldResolver.getReferenceValue(baseItem, "country display name"))
        assertEquals("USA", CoreFieldResolver.getReferenceValue(baseItem, "country.name"))
        assertEquals("USA", CoreFieldResolver.getReferenceValue(baseItem, "country_name"))
        assertEquals("USA", CoreFieldResolver.getReferenceValue(baseItem, "country name"))
        assertEquals("United States", CoreFieldResolver.getReferenceValue(baseItem, "country.raw_name"))

        val itemNoShortName = baseItem.copy(countryShortName = null)
        assertEquals("United States", CoreFieldResolver.getReferenceValue(itemNoShortName, "country"))
        assertEquals("United States", CoreFieldResolver.getReferenceValue(itemNoShortName, "country.display_name"))
        assertEquals("United States", CoreFieldResolver.getReferenceValue(itemNoShortName, "country.short_name"))
        assertEquals("United States", CoreFieldResolver.getReferenceValue(itemNoShortName, "country.name"))

        val itemBlankShortName = baseItem.copy(countryShortName = "   ")
        assertEquals("United States", CoreFieldResolver.getReferenceValue(itemBlankShortName, "country"))
        assertEquals("United States", CoreFieldResolver.getReferenceValue(itemBlankShortName, "country.display_name"))
        assertEquals("United States", CoreFieldResolver.getReferenceValue(itemBlankShortName, "country.short_name"))
        assertEquals("United States", CoreFieldResolver.getReferenceValue(itemBlankShortName, "country.name"))
    }

    @Test
    fun testGetReferenceValue_detailsFallback() {
        assertEquals("Carmine rose and blue", CoreFieldResolver.getReferenceValue(baseItem, "color"))
        assertEquals("Carmine rose and blue", CoreFieldResolver.getReferenceValue(baseItem, "Color"))
        assertEquals("Carmine rose and blue", CoreFieldResolver.getReferenceValue(baseItem, "fix_Color"))
        assertNull(CoreFieldResolver.getReferenceValue(baseItem, "non_existent_field"))
    }

    @Test
    fun testGetInventoryValue() {
        val tableRow =
            object : TableRowData {
                override val id: String = "inv_123"
                override val referenceItem: ReferenceItemModel = baseItem
                override val inventoryStatus: String = "FOR_SALE"
                override val purchasePrice: Double = 1500.50
                override val acquisitionDate: String = "2025-06-01"
                override val inventoryQuantity: Int = 2
                override val locationSummaries: String = "Vault A"
                override val conditionName: String = "Mint Never Hinged"
                override val conditionCode: String = "MNH"
                override val inventoryNotes: String = "Stored in temperature-controlled album"
                override val inventoryCustomAttributes: Map<String, String> =
                    mapOf(
                        "Centering" to "Superb 98",
                        "Gum" to "Original Gum",
                        "Cert Number" to "PSA-999888",
                    )
            }

        assertEquals("inv_123", CoreFieldResolver.getInventoryValue(tableRow, "id"))
        assertEquals("FOR_SALE", CoreFieldResolver.getInventoryValue(tableRow, "inventory_status"))
        assertEquals("1500.5", CoreFieldResolver.getInventoryValue(tableRow, "purchase_price"))
        assertEquals("2025-06-01", CoreFieldResolver.getInventoryValue(tableRow, "acquisition_date"))
        assertEquals("2", CoreFieldResolver.getInventoryValue(tableRow, "quantity"))
        assertEquals("Vault A", CoreFieldResolver.getInventoryValue(tableRow, "location"))
        assertEquals("Inverted Jenny", CoreFieldResolver.getInventoryValue(tableRow, "title"))
        assertEquals("24c", CoreFieldResolver.getInventoryValue(tableRow, "face_value"))

        // Condition / Grade mappings
        assertEquals("Mint Never Hinged", CoreFieldResolver.getInventoryValue(tableRow, "condition"))
        assertEquals("Mint Never Hinged", CoreFieldResolver.getInventoryValue(tableRow, "condition_name"))
        assertEquals("Mint Never Hinged", CoreFieldResolver.getInventoryValue(tableRow, "condition name"))
        assertEquals("Mint Never Hinged", CoreFieldResolver.getInventoryValue(tableRow, "condition_grade.name"))
        assertEquals("Mint Never Hinged", CoreFieldResolver.getInventoryValue(tableRow, "condition_grade_name"))
        assertEquals("Mint Never Hinged", CoreFieldResolver.getInventoryValue(tableRow, "condition_grade.description"))
        assertEquals("Mint Never Hinged", CoreFieldResolver.getInventoryValue(tableRow, "grade"))
        assertEquals("MNH", CoreFieldResolver.getInventoryValue(tableRow, "condition_code"))
        assertEquals("MNH", CoreFieldResolver.getInventoryValue(tableRow, "condition code"))
        assertEquals("MNH", CoreFieldResolver.getInventoryValue(tableRow, "condition_grade.code"))
        assertEquals("MNH", CoreFieldResolver.getInventoryValue(tableRow, "grade_code"))

        // Notes mappings
        assertEquals("Stored in temperature-controlled album", CoreFieldResolver.getInventoryValue(tableRow, "notes"))
        assertEquals("Stored in temperature-controlled album", CoreFieldResolver.getInventoryValue(tableRow, "inventory_notes"))
        assertEquals("Stored in temperature-controlled album", CoreFieldResolver.getInventoryValue(tableRow, "item_notes"))

        // Dynamic custom inventory attributes
        assertEquals("Superb 98", CoreFieldResolver.getInventoryValue(tableRow, "Centering"))
        assertEquals("Superb 98", CoreFieldResolver.getInventoryValue(tableRow, "centering"))
        assertEquals("Original Gum", CoreFieldResolver.getInventoryValue(tableRow, "Gum"))
        assertEquals("PSA-999888", CoreFieldResolver.getInventoryValue(tableRow, "Cert Number"))
        assertEquals("PSA-999888", CoreFieldResolver.getInventoryValue(tableRow, "cert_number"))

        // Fallback to reference item details when attribute is not in inventory
        assertEquals("Carmine rose and blue", CoreFieldResolver.getInventoryValue(tableRow, "color"))
        assertNull(CoreFieldResolver.getInventoryValue(tableRow, "non_existent"))
    }

    @Test
    fun testGetInventoryValue_notesAndConditionFallbackToReferenceItem() {
        val itemWithNotes =
            baseItem.copy(
                details = mapOf("notes" to "Reference notes", "condition" to "Catalog Grade"),
            )
        val rowNoInvNotesOrCondition =
            object : TableRowData {
                override val id: String = "inv_fallback"
                override val referenceItem: ReferenceItemModel = itemWithNotes
            }

        assertEquals("Reference notes", CoreFieldResolver.getInventoryValue(rowNoInvNotesOrCondition, "notes"))
        assertEquals("Catalog Grade", CoreFieldResolver.getInventoryValue(rowNoInvNotesOrCondition, "condition"))
    }

    @Test
    fun testInventoryItemDetailsModel_normalizedCustomAttributeResolution() {
        val invItem =
            org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                id = "inv_norm",
                referenceItemId = baseItem.id,
                conditionId = null,
                status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                purchasePrice = 10.0,
                acquisitionDate = "2024-01-01",
                customAttributes = """{"Condition Grade":"Extremely Fine", "condition_code": "XF", "remarks": "Found at estate sale"}""",
            )
        val detailsModel =
            org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel(
                inventoryItem = invItem,
                referenceItem = baseItem,
            )

        assertEquals("Extremely Fine", detailsModel.conditionName)
        assertEquals("XF", detailsModel.conditionCode)
        assertEquals("Found at estate sale", detailsModel.inventoryNotes)
    }

    @Test
    fun testInventoryItemDetailsModel_dottedCustomAttributeResolution() {
        val invItem =
            org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                id = "inv_dot",
                referenceItemId = baseItem.id,
                conditionId = null,
                status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                purchasePrice = 10.0,
                acquisitionDate = "2024-01-01",
                customAttributes = """{"condition_grade.code":"VF", "condition_grade.name":"Very Fine", "item.notes":"Dotted note"}""",
            )
        val detailsModel =
            org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel(
                inventoryItem = invItem,
                referenceItem = baseItem,
            )

        assertEquals("Very Fine", detailsModel.conditionName)
        assertEquals("VF", detailsModel.conditionCode)
        assertEquals("VF", CoreFieldResolver.getInventoryValue(detailsModel, "condition_code"))
        assertEquals("Very Fine", CoreFieldResolver.getInventoryValue(detailsModel, "condition_name"))
    }

    @Test
    fun testFinancialTrackingFieldResolution() {
        val invItem =
            org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                id = "inv_fin",
                referenceItemId = baseItem.id,
                conditionId = null,
                status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.SOLD,
                purchasePrice = 100.0,
                acquisitionDate = "2024-01-01",
                customAttributes = "{}",
                currentValue = 150.0,
                acquiredFrom = "Mystic Stamp Co",
                soldPrice = 175.0,
                soldDate = "2024-08-15",
                dispositionNotes = "Sold via auction",
                realizedGainLoss = 75.0,
                unrealizedGainLoss = 50.0,
            )
        val detailsModel =
            org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel(
                inventoryItem = invItem,
                referenceItem = baseItem,
            )

        // currentValue aliases
        assertEquals("150.0", CoreFieldResolver.getInventoryValue(detailsModel, "current_value"))
        assertEquals("150.0", CoreFieldResolver.getInventoryValue(detailsModel, "current value"))
        assertEquals("150.0", CoreFieldResolver.getInventoryValue(detailsModel, "catalog_value"))
        assertEquals("150.0", CoreFieldResolver.getInventoryValue(detailsModel, "estimated_value"))
        assertEquals("150.0", CoreFieldResolver.getInventoryValue(detailsModel, "value"))

        // acquiredFrom aliases
        assertEquals("Mystic Stamp Co", CoreFieldResolver.getInventoryValue(detailsModel, "acquired_from"))
        assertEquals("Mystic Stamp Co", CoreFieldResolver.getInventoryValue(detailsModel, "acquired from"))
        assertEquals("Mystic Stamp Co", CoreFieldResolver.getInventoryValue(detailsModel, "vendor"))
        assertEquals("Mystic Stamp Co", CoreFieldResolver.getInventoryValue(detailsModel, "seller"))
        assertEquals("Mystic Stamp Co", CoreFieldResolver.getInventoryValue(detailsModel, "source"))

        // soldPrice aliases
        assertEquals("175.0", CoreFieldResolver.getInventoryValue(detailsModel, "sold_price"))
        assertEquals("175.0", CoreFieldResolver.getInventoryValue(detailsModel, "sold price"))
        assertEquals("175.0", CoreFieldResolver.getInventoryValue(detailsModel, "realized_value"))

        // soldDate aliases
        assertEquals("2024-08-15", CoreFieldResolver.getInventoryValue(detailsModel, "sold_date"))
        assertEquals("2024-08-15", CoreFieldResolver.getInventoryValue(detailsModel, "sold date"))
        assertEquals("2024-08-15", CoreFieldResolver.getInventoryValue(detailsModel, "disposition_date"))

        // dispositionNotes aliases
        assertEquals("Sold via auction", CoreFieldResolver.getInventoryValue(detailsModel, "disposition_notes"))
        assertEquals("Sold via auction", CoreFieldResolver.getInventoryValue(detailsModel, "disposition notes"))
        assertEquals("Sold via auction", CoreFieldResolver.getInventoryValue(detailsModel, "buyer"))

        // realizedGainLoss aliases
        assertEquals("75.0", CoreFieldResolver.getInventoryValue(detailsModel, "realized_gain_loss"))
        assertEquals("75.0", CoreFieldResolver.getInventoryValue(detailsModel, "realized gain loss"))
        assertEquals("75.0", CoreFieldResolver.getInventoryValue(detailsModel, "gain_loss"))
        assertEquals("75.0", CoreFieldResolver.getInventoryValue(detailsModel, "profit"))

        // unrealizedGainLoss aliases
        assertEquals("50.0", CoreFieldResolver.getInventoryValue(detailsModel, "unrealized_gain_loss"))
        assertEquals("50.0", CoreFieldResolver.getInventoryValue(detailsModel, "unrealized gain loss"))
        assertEquals("50.0", CoreFieldResolver.getInventoryValue(detailsModel, "unrealized gain"))
        assertEquals("50.0", CoreFieldResolver.getInventoryValue(detailsModel, "appreciation"))
    }

    @Test
    fun testGetReferenceValue_catalogCodeComponents() {
        assertEquals("Scott", CoreFieldResolver.getReferenceValue(baseItem, "catalog_code_prefix"))
        assertEquals("Scott", CoreFieldResolver.getReferenceValue(baseItem, "catalog prefix"))
        assertEquals("Scott", CoreFieldResolver.getReferenceValue(baseItem, "prefix"))

        assertEquals("24", CoreFieldResolver.getReferenceValue(baseItem, "catalog_code_number"))
        assertEquals("24", CoreFieldResolver.getReferenceValue(baseItem, "catalog number"))
        assertEquals("24", CoreFieldResolver.getReferenceValue(baseItem, "number"))

        assertEquals("c", CoreFieldResolver.getReferenceValue(baseItem, "catalog_code_suffix"))
        assertEquals("c", CoreFieldResolver.getReferenceValue(baseItem, "catalog suffix"))
        assertEquals("c", CoreFieldResolver.getReferenceValue(baseItem, "suffix"))
    }

    @Test
    fun testGetReferenceValue_section() {
        val itemWithSection =
            baseItem.copy(
                sectionId = "sec_101",
                sectionName = "Airmail",
                sectionDisplayName = "US Airmail Issues (1918-1940)",
            )

        assertEquals("US Airmail Issues (1918-1940)", CoreFieldResolver.getReferenceValue(itemWithSection, "section"))
        assertEquals("US Airmail Issues (1918-1940)", CoreFieldResolver.getReferenceValue(itemWithSection, "section_name"))
        assertEquals("US Airmail Issues (1918-1940)", CoreFieldResolver.getReferenceValue(itemWithSection, "section.name"))
        assertEquals("US Airmail Issues (1918-1940)", CoreFieldResolver.getReferenceValue(itemWithSection, "catalog_section"))
        assertEquals("US Airmail Issues (1918-1940)", CoreFieldResolver.getReferenceValue(itemWithSection, "section_display_name"))
        assertEquals("sec_101", CoreFieldResolver.getReferenceValue(itemWithSection, "section_id"))
        assertEquals("sec_101", CoreFieldResolver.getReferenceValue(itemWithSection, "section.id"))

        val itemWithNameOnly =
            baseItem.copy(
                sectionId = "sec_102",
                sectionName = "Commemoratives",
                sectionDisplayName = null,
            )
        assertEquals("Commemoratives", CoreFieldResolver.getReferenceValue(itemWithNameOnly, "section"))
    }
}
