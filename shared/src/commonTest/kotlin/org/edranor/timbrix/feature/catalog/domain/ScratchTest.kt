import org.edranor.timbrix.domain.query.QueryParser

fun main() {
    val parser = QueryParser("title IS NOT NULL")
    val ast = parser.parse()
    println(ast)
}
