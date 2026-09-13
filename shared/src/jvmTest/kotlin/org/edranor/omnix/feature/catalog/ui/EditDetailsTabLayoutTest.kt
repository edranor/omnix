package org.edranor.omnix.feature.catalog.ui

import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.matches
import org.edranor.omnix.ui.components.table.EditLayoutSettings
import org.edranor.omnix.ui.components.table.FieldNode
import org.edranor.omnix.ui.components.table.SectionNode
import org.edranor.omnix.ui.components.table.SpacerNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EditDetailsTabLayoutTest {
    @Test
    fun testFieldOrderFollowsLayoutElementsNotSchema() {
        val schema =
            listOf(
                FieldDefinition(name = "field_a", label = "Field A", type = FieldDataType.TEXT),
                FieldDefinition(name = "field_b", label = "Field B", type = FieldDataType.TEXT),
                FieldDefinition(name = "field_c", label = "Field C", type = FieldDataType.TEXT),
            )
        val layout =
            EditLayoutSettings(
                layoutElements =
                    listOf(
                        FieldNode(id = "field_c"),
                        FieldNode(id = "field_a"),
                        FieldNode(id = "field_b"),
                    ),
            )

        val sections =
            computeEditLayoutSections(
                validationRules = schema,
                editSettings = layout,
                detailsList = emptyList(),
            )

        assertEquals(1, sections.size)
        assertEquals("General Information", sections[0].sectionName)
        val items = sections[0].items
        assertEquals(3, items.size)
        assertEquals("field_c", (items[0] as FieldDefinition).name)
        assertEquals("field_a", (items[1] as FieldDefinition).name)
        assertEquals("field_b", (items[2] as FieldDefinition).name)
    }

    @Test
    fun testSectionsOrderFollowsLayoutElements() {
        val schema =
            listOf(
                FieldDefinition(name = "field_a", label = "Field A", type = FieldDataType.TEXT),
                FieldDefinition(name = "field_b", label = "Field B", type = FieldDataType.TEXT),
            )
        val layout =
            EditLayoutSettings(
                layoutElements =
                    listOf(
                        SectionNode(id = "sec_custom", name = "Custom Details"),
                        FieldNode(id = "field_b"),
                        SectionNode(id = "sec_general", name = "General Information"),
                        FieldNode(id = "field_a"),
                    ),
            )

        val sections =
            computeEditLayoutSections(
                validationRules = schema,
                editSettings = layout,
                detailsList = emptyList(),
            )

        assertEquals(2, sections.size)
        assertEquals("Custom Details", sections[0].sectionName)
        assertEquals(1, sections[0].items.size)
        assertEquals("field_b", (sections[0].items[0] as FieldDefinition).name)

        assertEquals("General Information", sections[1].sectionName)
        assertEquals(1, sections[1].items.size)
        assertEquals("field_a", (sections[1].items[0] as FieldDefinition).name)
    }

    @Test
    fun testFieldsBeforeFirstSectionNodeGoToDefaultSection() {
        val schema =
            listOf(
                FieldDefinition(name = "field_a", label = "Field A", type = FieldDataType.TEXT),
                FieldDefinition(name = "field_b", label = "Field B", type = FieldDataType.TEXT),
            )
        val layout =
            EditLayoutSettings(
                layoutElements =
                    listOf(
                        FieldNode(id = "field_a"),
                        SectionNode(id = "sec_custom", name = "Secondary Section"),
                        FieldNode(id = "field_b"),
                    ),
            )

        val sections =
            computeEditLayoutSections(
                validationRules = schema,
                editSettings = layout,
                detailsList = emptyList(),
            )

        assertEquals(2, sections.size)
        assertEquals("General Information", sections[0].sectionName)
        assertEquals(1, sections[0].items.size)
        assertEquals("field_a", (sections[0].items[0] as FieldDefinition).name)

        assertEquals("Secondary Section", sections[1].sectionName)
        assertEquals(1, sections[1].items.size)
        assertEquals("field_b", (sections[1].items[0] as FieldDefinition).name)
    }

    @Test
    fun testSpacerNodesArePreservedInOrder() {
        val schema =
            listOf(
                FieldDefinition(name = "field_a", label = "Field A", type = FieldDataType.TEXT),
                FieldDefinition(name = "field_b", label = "Field B", type = FieldDataType.TEXT),
            )
        val spacer = SpacerNode(id = "sp1")
        val layout =
            EditLayoutSettings(
                layoutElements =
                    listOf(
                        FieldNode(id = "field_a"),
                        spacer,
                        FieldNode(id = "field_b"),
                    ),
            )

        val sections =
            computeEditLayoutSections(
                validationRules = schema,
                editSettings = layout,
                detailsList = emptyList(),
            )

        assertEquals(1, sections.size)
        val items = sections[0].items
        assertEquals(3, items.size)
        assertEquals("field_a", (items[0] as FieldDefinition).name)
        assertTrue(items[1] is SpacerNode)
        assertEquals("field_b", (items[2] as FieldDefinition).name)
    }

    @Test
    fun testLabelOverrideIsApplied() {
        val schema =
            listOf(
                FieldDefinition(name = "title", label = "Original Title", type = FieldDataType.TEXT),
            )
        val layout =
            EditLayoutSettings(
                layoutElements =
                    listOf(
                        FieldNode(id = "title", labelOverride = "Custom Header"),
                    ),
            )

        val sections =
            computeEditLayoutSections(
                validationRules = schema,
                editSettings = layout,
                detailsList = emptyList(),
            )

        assertEquals(1, sections.size)
        val field = sections[0].items[0] as FieldDefinition
        assertEquals("Custom Header", field.label)
    }

    @Test
    fun testOrphanKeysInDetailsListAreAppendedToDefaultSection() {
        val schema =
            listOf(
                FieldDefinition(name = "field_a", label = "Field A", type = FieldDataType.TEXT),
            )
        val layout =
            EditLayoutSettings(
                layoutElements =
                    listOf(
                        FieldNode(id = "field_a"),
                    ),
            )
        val details =
            listOf(
                "field_a" to "value_a",
                "orphan_field" to "orphan_value",
                "_user_added_keys" to "some_meta",
            )

        val sections =
            computeEditLayoutSections(
                validationRules = schema,
                editSettings = layout,
                detailsList = details,
            )

        assertEquals(1, sections.size)
        assertEquals("General Information", sections[0].sectionName)
        val items = sections[0].items
        assertEquals(2, items.size)
        assertEquals("field_a", (items[0] as FieldDefinition).name)
        assertEquals("orphan_field", items[1] as String)
    }

    @Test
    fun testFallbackWhenEditSettingsNullOrEmpty() {
        val schema =
            listOf(
                FieldDefinition(name = "field_1", label = "Field 1", type = FieldDataType.TEXT),
                FieldDefinition(name = "field_2", label = "Field 2", type = FieldDataType.TEXT),
            )
        val details =
            listOf(
                "field_1" to "val1",
                "orphan" to "val_orphan",
            )

        // null editSettings
        val sectionsNull =
            computeEditLayoutSections(
                validationRules = schema,
                editSettings = null,
                detailsList = details,
            )
        assertEquals(1, sectionsNull.size)
        assertEquals("General Information", sectionsNull[0].sectionName)
        assertEquals(3, sectionsNull[0].items.size)
        assertEquals("field_1", (sectionsNull[0].items[0] as FieldDefinition).name)
        assertEquals("field_2", (sectionsNull[0].items[1] as FieldDefinition).name)
        assertEquals("orphan", sectionsNull[0].items[2] as String)

        // empty layoutElements
        val sectionsEmpty =
            computeEditLayoutSections(
                validationRules = schema,
                editSettings = EditLayoutSettings(emptyList()),
                detailsList = details,
            )
        assertEquals(1, sectionsEmpty.size)
        assertEquals("General Information", sectionsEmpty[0].sectionName)
        assertEquals(3, sectionsEmpty[0].items.size)
    }

    @Test
    fun testComputeEditLayoutSections_matchesSourceRefToSourceId() {
        val schema =
            listOf(
                FieldDefinition(name = "Source ID", label = "Source ID", type = FieldDataType.TEXT, core_mapping = "source_ref"),
            )
        val layout =
            EditLayoutSettings(
                layoutElements =
                    listOf(
                        FieldNode(id = "source_ref"),
                    ),
            )

        val sections =
            computeEditLayoutSections(
                validationRules = schema,
                editSettings = layout,
                detailsList = emptyList(),
            )

        assertEquals(1, sections.size)
        assertEquals(1, sections[0].items.size)
        val item = sections[0].items[0] as FieldDefinition
        assertEquals("Source ID", item.name)
        assertEquals("source_ref", item.core_mapping)
    }

    @Test
    fun testComputeEditLayoutSections_createsSourceIdRuleWhenNotInSchema() {
        val schema =
            listOf(
                FieldDefinition(name = "other_field", label = "Other", type = FieldDataType.TEXT),
            )
        val layout =
            EditLayoutSettings(
                layoutElements =
                    listOf(
                        FieldNode(id = "source_ref"),
                    ),
            )

        val sections =
            computeEditLayoutSections(
                validationRules = schema,
                editSettings = layout,
                detailsList = emptyList(),
            )

        assertEquals(1, sections.size)
        assertEquals(1, sections[0].items.size)
        val item = sections[0].items[0] as FieldDefinition
        assertEquals("Data Source Item ID", item.name)
        assertEquals("data_source_item_id", item.core_mapping)
    }

    @Test
    fun testFieldDefinitionMatches_supportsSourceIdAliases() {
        val fieldDef = FieldDefinition(name = "Data Source Item ID", type = FieldDataType.TEXT, core_mapping = "source_ref")
        assertTrue(fieldDef.matches("data_source_item_id"))
        assertTrue(fieldDef.matches("Data Source Item ID"))
        assertTrue(fieldDef.matches("source_ref"))
        assertTrue(fieldDef.matches("source_id"))
        assertTrue(fieldDef.matches("Source ID"))
        assertTrue(fieldDef.matches("Source Ref"))
        assertTrue(fieldDef.matches("source id"))

        val legacyFieldDef = FieldDefinition(name = "source_ref", type = FieldDataType.TEXT)
        assertTrue(legacyFieldDef.matches("Source ID"))
        assertTrue(legacyFieldDef.matches("source_ref"))
        assertTrue(legacyFieldDef.matches("source_id"))
        assertTrue(legacyFieldDef.matches("Data Source Item ID"))
    }

    @Test
    fun testComputeEditLayoutSections_resolvesItemUuidFromDefaultSchema() {
        val schema =
            listOf(
                FieldDefinition(name = "other_field", label = "Other", type = FieldDataType.TEXT),
            )
        val layout =
            EditLayoutSettings(
                layoutElements =
                    listOf(
                        FieldNode(id = "id"),
                    ),
            )

        val sections =
            computeEditLayoutSections(
                validationRules = schema,
                editSettings = layout,
                detailsList = emptyList(),
            )

        assertEquals(1, sections.size)
        assertEquals(1, sections[0].items.size)
        val item = sections[0].items[0] as FieldDefinition
        assertEquals("Item UUID", item.name)
        assertEquals("id", item.core_mapping)
        assertTrue(item.read_only)
    }

    @Test
    fun testComputeEditLayoutSections_createsItemUuidRuleWhenNotInSchema() {
        val schema = emptyList<FieldDefinition>()
        val layout =
            EditLayoutSettings(
                layoutElements =
                    listOf(
                        FieldNode(id = "item_uuid"),
                    ),
            )

        val sections =
            computeEditLayoutSections(
                validationRules = schema,
                editSettings = layout,
                detailsList = emptyList(),
            )

        assertEquals(1, sections.size)
        assertEquals(1, sections[0].items.size)
        val item = sections[0].items[0] as FieldDefinition
        assertEquals("Item UUID", item.name)
        assertEquals("id", item.core_mapping)
        assertTrue(item.read_only)
    }

    @Test
    fun testFieldDefinitionMatches_supportsItemUuidAliases() {
        val fieldDef =
            FieldDefinition(
                name = "Item UUID",
                type = FieldDataType.TEXT,
                core_mapping = "id",
                read_only = true,
                import_aliases = listOf("id", "uuid", "item_uuid", "item id"),
            )
        assertTrue(fieldDef.matches("id"))
        assertTrue(fieldDef.matches("uuid"))
        assertTrue(fieldDef.matches("item_uuid"))
        assertTrue(fieldDef.matches("Item UUID"))
        assertTrue(fieldDef.matches("item uuid"))
        assertTrue(fieldDef.matches("item id"))
    }

    @Test
    fun testComputeEditLayoutSections_matchesPrefixedSourceRef() {
        val schema =
            listOf(
                FieldDefinition(name = "Source ID", label = "Source ID", type = FieldDataType.TEXT, core_mapping = "source_ref"),
            )
        val layout =
            EditLayoutSettings(
                layoutElements =
                    listOf(
                        FieldNode(id = "fix_source_ref"),
                        FieldNode(id = "dyn_source_ref"),
                        FieldNode(id = "fix_source_id"),
                    ),
            )

        val sections =
            computeEditLayoutSections(
                validationRules = schema,
                editSettings = layout,
                detailsList = emptyList(),
            )

        assertEquals(1, sections.size)
        assertEquals(3, sections[0].items.size)
        for (i in 0..2) {
            val item = sections[0].items[i] as FieldDefinition
            assertEquals("Source ID", item.name)
            assertEquals("source_ref", item.core_mapping)
        }
    }

    @Test
    fun testComputeEditLayoutSections_createsSourceIdRuleForPrefixedNodesWhenNotInSchema() {
        val schema = emptyList<FieldDefinition>()
        val layout =
            EditLayoutSettings(
                layoutElements =
                    listOf(
                        FieldNode(id = "fix_source_ref"),
                    ),
            )

        val sections =
            computeEditLayoutSections(
                validationRules = schema,
                editSettings = layout,
                detailsList = emptyList(),
            )

        assertEquals(1, sections.size)
        assertEquals(1, sections[0].items.size)
        val item = sections[0].items[0] as FieldDefinition
        assertEquals("Data Source Item ID", item.name)
        assertEquals("data_source_item_id", item.core_mapping)
    }

    @Test
    fun testReadOnlyFieldFromSchemaOrLayoutPropagatesReadOnlyTrue() {
        val schema =
            listOf(
                FieldDefinition(
                    name = "Source ID",
                    label = "Source ID",
                    type = FieldDataType.TEXT,
                    core_mapping = "source_ref",
                    read_only = true,
                ),
                FieldDefinition(
                    name = "Custom Field",
                    label = "Custom Field",
                    type = FieldDataType.TEXT,
                    read_only = false,
                ),
            )
        val layout =
            EditLayoutSettings(
                layoutElements =
                    listOf(
                        FieldNode(id = "Source ID", editable = true),
                        FieldNode(id = "Custom Field", editable = false),
                    ),
            )

        val sections =
            computeEditLayoutSections(
                validationRules = schema,
                editSettings = layout,
                detailsList = emptyList(),
            )

        assertEquals(1, sections.size)
        assertEquals(2, sections[0].items.size)
        val sourceIdItem = sections[0].items[0] as FieldDefinition
        val customFieldItem = sections[0].items[1] as FieldDefinition
        assertTrue(sourceIdItem.read_only, "Source ID should be read-only from schema")
        assertTrue(customFieldItem.read_only, "Custom Field should be read-only from layout editable=false")
    }
}
