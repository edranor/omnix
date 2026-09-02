import org.edranor.omnix.ui.components.table.TableColumn
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager

fun main() {
    val cols = TableColumn.availableStaticColumns
    cols.forEach { col ->
        if (col is TableColumn.CoreDetail) {
            println("CoreDetail: id=${col.id}, internalName=${col.internalName}, coreMapping=${col.coreMapping}")
        } else {
            println("Not CoreDetail: id=${col.id}, internalName=${col.internalName}")
        }
    }
}
