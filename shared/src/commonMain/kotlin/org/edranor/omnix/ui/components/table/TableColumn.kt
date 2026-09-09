package org.edranor.omnix.ui.components.table

enum class ColumnAlignment {
    Left,
    Center,
    Right,
}

open class TableColumn(
    val id: String,
    val title: String,
    val weight: Float,
    val alignment: ColumnAlignment = ColumnAlignment.Left,
    val abbreviation: String? = null,
) {
    val displayTitle: String
        get() = abbreviation ?: title

    val internalName: String
        get() = id.removePrefix("fix_").removePrefix("dyn_")

    data class CoreDetail(
        val name: String,
        val label: String,
        val align: ColumnAlignment = ColumnAlignment.Left,
        val w: Float = 1.0f,
        val coreMapping: String? = null,
    ) : TableColumn(name, label, w, align)

    data class Spacer(
        val uid: String,
        val w: Float = 1.0f,
    ) : TableColumn(uid, "Spacer", w)

    data class DynamicDetail(
        val jsonKey: String,
        val abbr: String? = null,
        val aliases: List<String> = emptyList(),
        val label: String = jsonKey,
    ) : TableColumn(jsonKey, label, 1.0f, abbreviation = abbr) {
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
        // Will be hydrated from CoreSchemaManager.
        // For now, these lists act as a bridge so we don't break the entire app before Dependency Injection handles it.
        var availableStaticColumns: List<TableColumn> =
            org.edranor.omnix.feature.catalog.domain.CoreSchemaManager.DEFAULT_SCHEMA.map {
                CoreDetail(it.name, it.label ?: it.name, coreMapping = it.core_mapping)
            }
        var availableInventoryColumns: List<TableColumn> = emptyList()

        val defaultColumns: List<TableColumn> get() =
            availableStaticColumns.filter {
                it.internalName in listOf("Images", "Country", "Catalog Ref", "Issue Date", "Issue Year", "Title", "Source ID")
            }
    }
}
