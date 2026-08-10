import org.edranor.timbrix.feature.catalog.domain.CatalogQueryParser

fun main() {
    val parser = CatalogQueryParser("title IS NOT NULL")
    val ast = parser.parse()
    println(ast)
}
