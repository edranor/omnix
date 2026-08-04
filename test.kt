import org.edranor.timbrix.presentation.CatalogColumn
fun main() {
    CatalogColumn.availableStaticColumns.forEach { println("Name: ${it.title}") }
}
