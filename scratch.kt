import org.edranor.timbrix.feature.catalog.domain.QueryExpr

fun flattenAstToChips(ast: QueryExpr?): List<String> {
    if (ast == null) return emptyList()
    return when (ast) {
        is QueryExpr.And -> flattenAstToChips(ast.left) + flattenAstToChips(ast.right)
        is QueryExpr.Or -> flattenAstToChips(ast.left) + listOf("OR") + flattenAstToChips(ast.right)
        is QueryExpr.Condition -> listOf("${ast.field} ${ast.operator} ${ast.value}")
        is QueryExpr.TextSearch -> listOf("\"${ast.query}\"")
    }
}
