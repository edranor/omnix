package org.edranor.omnix.ui.components.table

/**
 * Horizontal text and content alignment options for table columns.
 */
enum class ColumnAlignment {
    /** Left-aligned column content. */
    Left,

    /** Center-aligned column content. */
    Center,

    /** Right-aligned column content. */
    Right,
}

/**
 * Base configuration descriptor for a column displayed within the virtualized data table.
 *
 * @param id Unique technical identifier for the column.
 * @param title Full display title of the column header.
 * @param weight Layout weight determining proportional width of the column.
 * @param alignment Horizontal alignment of column headers and cells.
 * @param abbreviation Optional compact header text used when horizontal space is constrained.
 * @param wrap Whether the field's text content wraps onto multiple lines.
 * @param reserveSpace Whether UI layout space is allocated even when field data is null/blank.
 */
open class TableColumn(
    val id: String,
    val title: String,
    val weight: Float,
    val alignment: ColumnAlignment = ColumnAlignment.Left,
    val abbreviation: String? = null,
    open val wrap: Boolean = false,
    open val reserveSpace: Boolean = false,
) {
    /** Display text used in column headers, preferring abbreviation if available. */
    val displayTitle: String
        get() = abbreviation ?: title

    /** Normalized column identifier stripped of `fix_` and `dyn_` prefixes. */
    val internalName: String
        get() = id.removePrefix("fix_").removePrefix("dyn_")

    /**
     * Represents a fixed core schema column mapped to predefined entity fields.
     */
    data class CoreDetail(
        val name: String,
        val label: String,
        val align: ColumnAlignment = ColumnAlignment.Left,
        val w: Float = 1.0f,
        val coreMapping: String? = null,
        override val wrap: Boolean = false,
        override val reserveSpace: Boolean = false,
    ) : TableColumn(name, label, w, align, wrap = wrap, reserveSpace = reserveSpace)

    /**
     * An empty spacing column used to provide visual separation in table views.
     */
    data class Spacer(
        val uid: String,
        val w: Float = 1.0f,
    ) : TableColumn(uid, "Spacer", w)

    /**
     * Represents a dynamic column bound to custom JSON attributes within item details.
     */
    data class DynamicDetail(
        val jsonKey: String,
        val abbr: String? = null,
        val aliases: List<String> = emptyList(),
        val label: String = jsonKey,
        override val wrap: Boolean = false,
        override val reserveSpace: Boolean = false,
    ) : TableColumn(jsonKey, label, 1.0f, abbreviation = abbr, wrap = wrap, reserveSpace = reserveSpace) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is TableColumn) return false
            return id == other.id
        }

        override fun hashCode(): Int {
            return id.hashCode()
        }
    }

    companion object {
        /** Default static columns derived from default core schema. */
        val defaultStaticColumns: List<TableColumn> =
            org.edranor.omnix.feature.catalog.domain.CoreSchemaManager.DEFAULT_SCHEMA.map {
                CoreDetail(it.name, it.label ?: it.name, coreMapping = it.core_mapping)
            }

        /** All available static columns that the user can choose from by default. */
        val availableStaticColumns: List<TableColumn>
            get() = defaultStaticColumns

        /** All available static inventory columns that the user can choose from. */
        val availableInventoryColumns: List<TableColumn> =
            listOf(
                CoreDetail("Location", "Location", coreMapping = "location"),
                CoreDetail("Quantity", "Quantity", coreMapping = "quantity"),
                CoreDetail("Inventory Status", "Status", coreMapping = "inventory_status"),
                CoreDetail("Purchase Price", "Purchase Price", coreMapping = "purchase_price"),
                CoreDetail("Current Value", "Current Value", coreMapping = "current_value"),
                CoreDetail("Acquired From", "Acquired From", coreMapping = "acquired_from"),
                CoreDetail("Sold Price", "Sold Price", coreMapping = "sold_price"),
                CoreDetail("Sold Date", "Sold Date", coreMapping = "sold_date"),
                CoreDetail("Disposition Notes", "Disposition Notes", coreMapping = "disposition_notes"),
                CoreDetail("Gain / Loss", "Gain / Loss", coreMapping = "realized_gain_loss"),
                CoreDetail("Unrealized Gain / Loss", "Unrealized Gain / Loss", coreMapping = "unrealized_gain_loss"),
                CoreDetail("Acquisition Date", "Acquisition Date", coreMapping = "acquisition_date"),
                CoreDetail("Condition", "Condition", coreMapping = "condition"),
                CoreDetail("Condition Code", "Condition Code", coreMapping = "condition_code"),
                CoreDetail("Condition Name", "Condition Name", coreMapping = "condition_name"),
                CoreDetail("Notes", "Notes", coreMapping = "notes"),
            )

        private val DEFAULT_COLUMN_NAMES =
            setOf(
                "Images",
                "Country",
                "Catalog Ref",
                "Issue Date",
                "Issue Year",
                "Title",
                "Source ID",
                "image",
                "country",
                "catalog_code",
                "issue_date",
                "issue_year",
                "title",
                "source_id",
            )

        val defaultColumns: List<TableColumn>
            get() = availableStaticColumns.filter { it.internalName in DEFAULT_COLUMN_NAMES }

        val defaultInventoryColumns: List<TableColumn>
            get() =
                listOfNotNull(
                    availableStaticColumns.find { it.internalName in listOf("Images", "image") },
                    availableStaticColumns.find { it.internalName in listOf("Catalog Ref", "catalog_code") },
                    availableStaticColumns.find { it.internalName in listOf("Title", "title") },
                    availableStaticColumns.find { it.internalName in listOf("Country", "country") },
                    availableInventoryColumns.find { it.internalName == "Condition" },
                    availableInventoryColumns.find { it.internalName == "Location" },
                    availableInventoryColumns.find { it.internalName == "Quantity" },
                    availableInventoryColumns.find { it.internalName == "Inventory Status" },
                )
    }
}
