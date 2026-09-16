@file:Suppress("ktlint:standard:max-line-length")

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

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FieldDefinitionTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            prettyPrint = true
        }

    @Test
    fun testFieldDefinitionSerializationAndDeserialization() {
        val originalField =
            FieldDefinition(
                name = "TestField",
                label = "Test Label",
                type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                template = "{Themes}",
                regex = "^[A-Z]+$",
                allowed_values = listOf("A", "B", "C"),
                autocomplete = true,
                import_aliases = listOf("Alias1", "Alias2"),
                read_only = true,
                required = true,
            )

        val jsonString = json.encodeToString(originalField)

        val deserializedField = json.decodeFromString<FieldDefinition>(jsonString)

        assertEquals(originalField.name, deserializedField.name)
        assertEquals(originalField.type, deserializedField.type)
        assertEquals(originalField.template, deserializedField.template)
        assertEquals(originalField.regex, deserializedField.regex)
        assertEquals(originalField.allowed_values, deserializedField.allowed_values)
        assertEquals(originalField.autocomplete, deserializedField.autocomplete)
        assertEquals(originalField.import_aliases, deserializedField.import_aliases)
        assertEquals(originalField.read_only, deserializedField.read_only)
        assertEquals(originalField.required, deserializedField.required)

        assertTrue(jsonString.contains("\"autocomplete\": true"))
        assertTrue(jsonString.contains("\"required\": true"))
    }

    @Test
    fun testItemUuidFieldDefinitionMatches() {
        val uuidField =
            FieldDefinition(
                name = "Item UUID",
                label = "Item UUID",
                core_mapping = "id",
                read_only = true,
                import_aliases = listOf("id", "uuid", "item_uuid", "item id"),
            )
        assertTrue(uuidField.matches("id"))
        assertTrue(uuidField.matches("uuid"))
        assertTrue(uuidField.matches("item_uuid"))
        assertTrue(uuidField.matches("item uuid"))
        assertTrue(uuidField.matches("Item UUID"))
        assertTrue(uuidField.matches("item id"))
    }

    @Test
    fun testFormulaBindingsItemUuidAliases() {
        assertEquals("id", FormulaBindings.resolveAlias("id"))
        assertEquals("id", FormulaBindings.resolveAlias("uuid"))
        assertEquals("id", FormulaBindings.resolveAlias("item.id"))
        assertEquals("id", FormulaBindings.resolveAlias("item.uuid"))
        assertEquals("id", FormulaBindings.resolveAlias("item id"))
        assertEquals("id", FormulaBindings.resolveAlias("item uuid"))
        assertEquals("id", FormulaBindings.resolveAlias("item_uuid"))
        assertTrue(FormulaBindings.UI_DROPDOWN_OPTIONS.contains("id"))
    }

    @Test
    fun testSelectListSerializationAndCaseInsensitiveFieldDataType() {
        val jsonStr =
            """
            {
                "name": "Country Field",
                "type": "LIST",
                "select_list": "countries"
            }
            """.trimIndent()
        val parsed = json.decodeFromString<FieldDefinition>(jsonStr)
        assertEquals(FieldDataType.LIST, parsed.type)
        assertEquals("countries", parsed.select_list)

        val encoded = json.encodeToString(parsed)
        assertTrue(encoded.contains("\"select_list\": \"countries\""))
        assertTrue(encoded.contains("\"type\": \"list\""))
    }

    @Test
    fun testSourceIdFieldDefinitionMatches_supportsPrefixesAndAliases() {
        val sourceField =
            FieldDefinition(
                name = "Data Source Item ID",
                label = "Data Source Item ID",
                core_mapping = "source_ref",
                import_aliases =
                    listOf(
                        "data_source_item_id", "data source item id", "data_source_id", "data source id",
                        "source_ref", "source_id", "source id", "source ref", "sourceid", "sourceref",
                    ),
            )
        assertTrue(sourceField.matches("data_source_item_id"))
        assertTrue(sourceField.matches("data source item id"))
        assertTrue(sourceField.matches("Data Source Item ID"))
        assertTrue(sourceField.matches("source_ref"))
        assertTrue(sourceField.matches("source_id"))
        assertTrue(sourceField.matches("source id"))
        assertTrue(sourceField.matches("source ref"))
        assertTrue(sourceField.matches("sourceid"))
        assertTrue(sourceField.matches("sourceref"))
        assertTrue(sourceField.matches("Source ID"))
        assertTrue(sourceField.matches("fix_source_ref"))
        assertTrue(sourceField.matches("dyn_source_ref"))
        assertTrue(sourceField.matches("fix_source_id"))
        assertTrue(sourceField.matches("fix_source id"))
        assertTrue(sourceField.matches("fix_data_source_item_id"))
    }

    @Test
    fun testFindField_supportsPrefixesAndAliases() {
        val schema =
            listOf(
                FieldDefinition(
                    name = "Data Source Item ID",
                    label = "Data Source Item ID",
                    core_mapping = "source_ref",
                    import_aliases =
                        listOf(
                            "data_source_item_id", "data source item id", "data_source_id", "data source id",
                            "source_ref", "source_id", "source id", "source ref", "sourceid", "sourceref",
                        ),
                ),
            )
        assertEquals("Data Source Item ID", schema.findField("data_source_item_id")?.name)
        assertEquals("Data Source Item ID", schema.findField("Data Source Item ID")?.name)
        assertEquals("Data Source Item ID", schema.findField("source_ref")?.name)
        assertEquals("Data Source Item ID", schema.findField("fix_source_ref")?.name)
        assertEquals("Data Source Item ID", schema.findField("dyn_source_ref")?.name)
        assertEquals("Data Source Item ID", schema.findField("fix_source_id")?.name)
        assertEquals("Data Source Item ID", schema.findField("sourceid")?.name)
    }

    @Test
    fun testResolveFieldDisplayLabel_stripsPrefixes() {
        val schema =
            listOf(
                FieldDefinition(
                    name = "Data Source Item ID",
                    label = "Data Source Item ID",
                    core_mapping = "source_ref",
                    import_aliases =
                        listOf(
                            "data_source_item_id", "data source item id", "data_source_id", "data source id",
                            "source_ref", "source_id", "source id", "source ref", "sourceid", "sourceref",
                        ),
                ),
            )
        assertEquals("Data Source Item ID", resolveFieldDisplayLabel(schema, "fix_source_ref"))
        assertEquals("Data Source Item ID", resolveFieldDisplayLabel(schema, "dyn_source_ref"))
        assertEquals("Data Source Item ID", resolveFieldDisplayLabel(schema, "source_ref"))
        assertEquals("Data Source Item ID", resolveFieldDisplayLabel(schema, "fix_source_id"))
        assertEquals("Data Source Item ID", resolveFieldDisplayLabel(schema, "source_id"))
        assertEquals("Data Source Item ID", resolveFieldDisplayLabel(schema, "sourceid"))
        assertEquals("Data Source Item ID", resolveFieldDisplayLabel(schema, "data_source_item_id"))
        assertEquals("Data Source Item ID", resolveFieldDisplayLabel(schema, "fix_data_source_item_id"))
    }

    @Test
    fun testFormulaBindingsSourceRefAliases() {
        assertEquals("dataSourceItemId", FormulaBindings.resolveAlias("source_ref"))
        assertEquals("dataSourceItemId", FormulaBindings.resolveAlias("source ref"))
        assertEquals("dataSourceItemId", FormulaBindings.resolveAlias("source id"))
        assertEquals("dataSourceItemId", FormulaBindings.resolveAlias("source_id"))
        assertEquals("dataSourceItemId", FormulaBindings.resolveAlias("source.ref"))
        assertEquals("dataSourceItemId", FormulaBindings.resolveAlias("sourceid"))
        assertEquals("dataSourceItemId", FormulaBindings.resolveAlias("sourceref"))
        assertEquals("dataSourceItemId", FormulaBindings.resolveAlias("data_source_item_id"))
        assertEquals("dataSourceItemId", FormulaBindings.resolveAlias("data source item id"))
        assertEquals("dataSourceItemId", FormulaBindings.resolveAlias("data.source.item.id"))
        assertEquals("dataSourceItemId", FormulaBindings.resolveAlias("data_source_id"))
        assertEquals("dataSource", FormulaBindings.resolveAlias("data source"))
        assertEquals("dataSource", FormulaBindings.resolveAlias("data_source"))
        assertEquals("dataSourceCode", FormulaBindings.resolveAlias("data_source_code"))
        assertEquals("dataSourceCode", FormulaBindings.resolveAlias("data source code"))
    }

    private fun createDummyItem(
        id: String = "test-1",
        title: String = "Test Item",
        dataSourceId: String? = null,
        dataSourceItemId: String? = null,
        details: Map<String, String> = emptyMap(),
    ) = ReferenceItemModel(
        id = id,
        categoryId = CategoryId("category1"),
        categoryCode = null,
        categoryName = null,
        countryId = CountryId("country1"),
        countryName = "Country",
        countryShortName = "CO",
        title = title,
        issueYear = 2024L,
        issueDate = "2024-01-01",
        issueDateNum = null,
        faceValue = "1",
        faceValueNum = 1.0,
        denominationId = null,
        denominationName = "Cent",
        denominationSymbol = null,
        denominationDisplayName = null,
        denominationIsSymbolPrefix = false,
        dataSourceId = dataSourceId?.let { DataSourceId(it) },
        dataSourceItemId = dataSourceItemId,
        majorVariantRootDataSourceId = null,
        majorVariantRootDataSourceItemId = null,
        minorVariantRootDataSourceId = null,
        minorVariantRootDataSourceItemId = null,
        overprintRootDataSourceId = null,
        overprintRootDataSourceItemId = null,
        catalogCode = "CC-$id",
        defaultCatalogName = "Default",
        defaultCatalogFullName = null,
        dataSourceCode = "SC-$id",
        dataSource = null,
        allCatalogs = emptyList(),
        primaryImage = null,
        images = emptyList(),
        details = details,
    )

    @Test
    fun testCoreFieldResolverResolveSourceRef() {
        val baseItem = createDummyItem()

        // 1. From item.dataSourceItemId
        val itemWithRef = baseItem.copy(dataSourceItemId = "DIRECT-REF-1")
        assertEquals("DIRECT-REF-1", CoreFieldResolver.resolveDataSourceItemId(itemWithRef))
        assertEquals("DIRECT-REF-1", CoreFieldResolver.resolveSourceRef(itemWithRef))

        // 2. From details with "source_ref"
        val itemWithDetailsSnake = baseItem.copy(details = mapOf("source_ref" to "SNAKE-REF-2"))
        assertEquals("SNAKE-REF-2", CoreFieldResolver.resolveDataSourceItemId(itemWithDetailsSnake))

        // 3. From details with "Source ID"
        val itemWithDetailsSpace = baseItem.copy(details = mapOf("Source ID" to "SPACE-REF-3"))
        assertEquals("SPACE-REF-3", CoreFieldResolver.resolveDataSourceItemId(itemWithDetailsSpace))

        // 4. From details with camelCase "sourceId"
        val itemWithDetailsCamel = baseItem.copy(details = mapOf("sourceId" to "CAMEL-REF-4"))
        assertEquals("CAMEL-REF-4", CoreFieldResolver.resolveDataSourceItemId(itemWithDetailsCamel))

        // 5. From details with Title Case "Source Id"
        val itemWithDetailsTitle = baseItem.copy(details = mapOf("Source Id" to "TITLE-REF-5"))
        assertEquals("TITLE-REF-5", CoreFieldResolver.resolveDataSourceItemId(itemWithDetailsTitle))

        // 6. From dataSourceId when non-data-source prefix
        val itemWithRawSourceId = baseItem.copy(dataSourceId = DataSourceId("CUSTOM-ID-6"))
        assertEquals("CUSTOM-ID-6", CoreFieldResolver.resolveDataSourceItemId(itemWithRawSourceId))

        // 7. Ignore data-source prefixes like "src_colnect"
        val itemWithSystemDataSource = baseItem.copy(dataSourceId = DataSourceId("src_colnect"))
        assertEquals("", CoreFieldResolver.resolveDataSourceItemId(itemWithSystemDataSource))

        // 8. From details with "Data Source Item ID"
        val itemWithDetailsDataSourceItemId = baseItem.copy(details = mapOf("Data Source Item ID" to "DSI-REF-7"))
        assertEquals("DSI-REF-7", CoreFieldResolver.resolveDataSourceItemId(itemWithDetailsDataSourceItemId))

        // 9. From details with "data_source_item_id"
        val itemWithDetailsSnakeDataSourceItemId = baseItem.copy(details = mapOf("data_source_item_id" to "DSI-REF-8"))
        assertEquals("DSI-REF-8", CoreFieldResolver.resolveDataSourceItemId(itemWithDetailsSnakeDataSourceItemId))

        // 10. From details with "data_source_id"
        val itemWithDetailsDataSourceId = baseItem.copy(details = mapOf("data_source_id" to "DSI-REF-9"))
        assertEquals("DSI-REF-9", CoreFieldResolver.resolveDataSourceItemId(itemWithDetailsDataSourceId))

        // 11. Via getReferenceValue
        val itemRefValue =
            baseItem.copy(
                dataSourceItemId = "DSI-REF-10",
                dataSource = "Colnect",
                dataSourceCode = "Cn",
            )
        assertEquals("DSI-REF-10", CoreFieldResolver.getReferenceValue(itemRefValue, "data_source_item_id"))
        assertEquals("DSI-REF-10", CoreFieldResolver.getReferenceValue(itemRefValue, "Data Source Item ID"))
        assertEquals("Colnect", CoreFieldResolver.getReferenceValue(itemRefValue, "data_source"))
        assertEquals("Colnect", CoreFieldResolver.getReferenceValue(itemRefValue, "Data Source"))
        assertEquals("Cn", CoreFieldResolver.getReferenceValue(itemRefValue, "data_source_code"))
        assertEquals("Cn", CoreFieldResolver.getReferenceValue(itemRefValue, "Data Source Code"))
    }

    @Test
    fun testSchemaSerializationWithSelectListAndAllowedValues() {
        val schema =
            listOf(
                FieldDefinition(
                    name = "Country",
                    type = FieldDataType.LIST,
                    select_list = "countries",
                    allowed_values = null,
                ),
                FieldDefinition(
                    name = "Grade",
                    type = FieldDataType.LIST,
                    select_list = null,
                    allowed_values = listOf("Mint", "Used", "Specimen"),
                ),
                FieldDefinition(
                    name = "Series",
                    type = FieldDataType.LIST,
                    select_list = null,
                    allowed_values = null,
                ),
                FieldDefinition(
                    name = "CustomSource",
                    type = FieldDataType.LIST,
                    select_list = "custom_tables",
                    allowed_values = null,
                ),
            )

        val jsonStr = json.encodeToString(schema)
        val deserialized = json.decodeFromString<List<FieldDefinition>>(jsonStr)

        assertEquals(4, deserialized.size)

        // 1. Database Table
        assertEquals("Country", deserialized[0].name)
        assertEquals(FieldDataType.LIST, deserialized[0].type)
        assertEquals("countries", deserialized[0].select_list)
        assertEquals(null, deserialized[0].allowed_values)

        // 2. Fixed Values
        assertEquals("Grade", deserialized[1].name)
        assertEquals(FieldDataType.LIST, deserialized[1].type)
        assertEquals(null, deserialized[1].select_list)
        assertEquals(listOf("Mint", "Used", "Specimen"), deserialized[1].allowed_values)

        // 3. Existing Values (both null)
        assertEquals("Series", deserialized[2].name)
        assertEquals(FieldDataType.LIST, deserialized[2].type)
        assertEquals(null, deserialized[2].select_list)
        assertEquals(null, deserialized[2].allowed_values)

        // 4. Custom Database Table
        assertEquals("CustomSource", deserialized[3].name)
        assertEquals(FieldDataType.LIST, deserialized[3].type)
        assertEquals("custom_tables", deserialized[3].select_list)
        assertEquals(null, deserialized[3].allowed_values)
    }

    @Test
    fun testFormatSortFieldLabel() {
        assertEquals("Catalog Code", formatSortFieldLabel("catalog.code"))
        assertEquals("Face Value", formatSortFieldLabel("face_value"))
        assertEquals("Face Value Num", formatSortFieldLabel("face_value_num"))
        assertEquals("Country Name", formatSortFieldLabel("country.name"))
        assertEquals("Purchase Price", formatSortFieldLabel("purchase_price"))
        assertEquals("Purchase Price", formatSortFieldLabel("i.purchase_price"))
        assertEquals("Acquisition Date", formatSortFieldLabel("acquisition_date"))
        assertEquals("Status", formatSortFieldLabel("status"))
        assertEquals("Status", formatSortFieldLabel("i.status"))
        assertEquals("Condition Code", formatSortFieldLabel("condition_code"))
        assertEquals("Condition Name", formatSortFieldLabel("condition_name"))
        assertEquals("Location", formatSortFieldLabel("location_name"))
        assertEquals("Location", formatSortFieldLabel("location"))
        assertEquals("Quantity", formatSortFieldLabel("quantity"))
        assertEquals("Custom Field", formatSortFieldLabel("Custom Field"))
        assertEquals("Color", formatSortFieldLabel("details.color"))
    }
}
