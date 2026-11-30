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

package org.edranor.omnix.feature.reports.domain.dsl

/**
 * Exception thrown when parsing or evaluating ODSL report scripts fails.
 */
class OmnixReportDslException(
    message: String,
    val line: Int? = null,
) : IllegalArgumentException(if (line != null) "Line $line: $message" else message)

/**
 * Parses and evaluates ODSL Report templates into canonical [OmnixReportAst] trees.
 */
@Suppress("LongMethod", "LargeClass", "CyclomaticComplexMethod", "NestedBlockDepth", "ThrowsCount", "ComplexCondition")
class OmnixReportAstBuilder {
    /** Parses and evaluates an ODSL source script into an [OmnixReportAst]. */
    fun parseScript(
        dslSource: String,
        initialScope: Map<String, Any?> = emptyMap(),
        defaultTheme: String = "executive_navy",
        forceThemeOverride: Boolean = false,
    ): OmnixReportAst {
        val tokens = Lexer(dslSource).tokenize()
        val statements = Parser(tokens).parseProgram()
        val evaluator = Evaluator(initialScope, defaultTheme, forceThemeOverride)
        evaluator.executeStatements(statements)
        return evaluator.buildAst()
    }

    companion object {
        /** Convenience factory method building an [OmnixReportAst] from source and scope. */
        fun build(
            dslSource: String,
            initialScope: Map<String, Any?> = emptyMap(),
            defaultTheme: String = "executive_navy",
            forceThemeOverride: Boolean = false,
        ): OmnixReportAst =
            OmnixReportAstBuilder().parseScript(
                dslSource = dslSource,
                initialScope = initialScope,
                defaultTheme = defaultTheme,
                forceThemeOverride = forceThemeOverride,
            )
    }

    // =========================================================================
    // Lexer & Tokens
    // =========================================================================

    private enum class TokenType {
        NEWLINE,
        EOF,
        IDENTIFIER,
        STRING,
        NUMBER,
        BOOLEAN,
        COMMA,
        DOT,
        EQUALS,
        EQEQ,
        NEQ,
        LT,
        LTE,
        GT,
        GTE,
        AND_SYM,
        OR_SYM,
        NOT_SYM,
        COALESCE,
        PLUS,
        MINUS,
        STAR,
        SLASH,
        LPAREN,
        RPAREN,
        LBRACKET,
        RBRACKET,
        COLON,
        PERCENT,
    }

    private data class Token(
        val type: TokenType,
        val text: String,
        val line: Int,
        val isTripleQuoted: Boolean = false,
    )

    private class Lexer(private val source: String) {
        private var pos = 0
        private var line = 1

        fun tokenize(): List<Token> {
            val tokens = mutableListOf<Token>()
            while (pos < source.length) {
                val ch = source[pos]
                when {
                    ch == ' ' || ch == '\t' || ch == '\r' -> pos++
                    ch == '\n' -> {
                        tokens.add(Token(TokenType.NEWLINE, "\n", line))
                        line++
                        pos++
                    }
                    ch == '#' -> {
                        while (pos < source.length && source[pos] != '\n') pos++
                    }
                    ch == '"' -> tokens.add(readString())
                    ch == ',' -> {
                        tokens.add(Token(TokenType.COMMA, ",", line))
                        pos++
                    }
                    ch == ':' -> {
                        tokens.add(Token(TokenType.COLON, ":", line))
                        pos++
                    }
                    ch == '%' -> {
                        tokens.add(Token(TokenType.PERCENT, "%", line))
                        pos++
                    }
                    ch == '.' -> {
                        tokens.add(Token(TokenType.DOT, ".", line))
                        pos++
                    }
                    ch == '=' -> {
                        if (pos + 1 < source.length && source[pos + 1] == '=') {
                            tokens.add(Token(TokenType.EQEQ, "==", line))
                            pos += 2
                        } else {
                            tokens.add(Token(TokenType.EQUALS, "=", line))
                            pos++
                        }
                    }
                    ch == '!' -> {
                        if (pos + 1 < source.length && source[pos + 1] == '=') {
                            tokens.add(Token(TokenType.NEQ, "!=", line))
                            pos += 2
                        } else {
                            tokens.add(Token(TokenType.NOT_SYM, "!", line))
                            pos++
                        }
                    }
                    ch == '<' -> {
                        if (pos + 1 < source.length && source[pos + 1] == '=') {
                            tokens.add(Token(TokenType.LTE, "<=", line))
                            pos += 2
                        } else {
                            tokens.add(Token(TokenType.LT, "<", line))
                            pos++
                        }
                    }
                    ch == '>' -> {
                        if (pos + 1 < source.length && source[pos + 1] == '=') {
                            tokens.add(Token(TokenType.GTE, ">=", line))
                            pos += 2
                        } else {
                            tokens.add(Token(TokenType.GT, ">", line))
                            pos++
                        }
                    }
                    ch == '&' && pos + 1 < source.length && source[pos + 1] == '&' -> {
                        tokens.add(Token(TokenType.AND_SYM, "&&", line))
                        pos += 2
                    }
                    ch == '|' && pos + 1 < source.length && source[pos + 1] == '|' -> {
                        tokens.add(Token(TokenType.OR_SYM, "||", line))
                        pos += 2
                    }
                    ch == '?' && pos + 1 < source.length && source[pos + 1] == '?' -> {
                        tokens.add(Token(TokenType.COALESCE, "??", line))
                        pos += 2
                    }
                    ch == '+' -> {
                        tokens.add(Token(TokenType.PLUS, "+", line))
                        pos++
                    }
                    ch == '-' -> {
                        tokens.add(Token(TokenType.MINUS, "-", line))
                        pos++
                    }
                    ch == '*' -> {
                        tokens.add(Token(TokenType.STAR, "*", line))
                        pos++
                    }
                    ch == '/' -> {
                        tokens.add(Token(TokenType.SLASH, "/", line))
                        pos++
                    }
                    ch == '(' -> {
                        tokens.add(Token(TokenType.LPAREN, "(", line))
                        pos++
                    }
                    ch == ')' -> {
                        tokens.add(Token(TokenType.RPAREN, ")", line))
                        pos++
                    }
                    ch == '[' -> {
                        tokens.add(Token(TokenType.LBRACKET, "[", line))
                        pos++
                    }
                    ch == ']' -> {
                        tokens.add(Token(TokenType.RBRACKET, "]", line))
                        pos++
                    }
                    ch.isDigit() -> tokens.add(readNumber())
                    ch.isLetter() || ch == '_' -> tokens.add(readIdentifier())
                    else -> throw OmnixReportDslException("Unexpected character '$ch'", line)
                }
            }
            tokens.add(Token(TokenType.EOF, "", line))
            return tokens
        }

        private fun readString(): Token {
            val startLine = line
            if (pos + 2 < source.length && source[pos + 1] == '"' && source[pos + 2] == '"') {
                pos += 3
                val sb = StringBuilder()
                while (pos < source.length) {
                    if (pos + 2 < source.length && source[pos] == '"' && source[pos + 1] == '"' && source[pos + 2] == '"') {
                        pos += 3
                        return Token(TokenType.STRING, sb.toString(), startLine, isTripleQuoted = true)
                    }
                    val c = source[pos]
                    if (c == '\n') line++
                    sb.append(c)
                    pos++
                }
                throw OmnixReportDslException("Unterminated triple-quoted string", startLine)
            } else {
                pos++ // Skip opening '"'
                val sb = StringBuilder()
                while (pos < source.length) {
                    val c = source[pos]
                    if (c == '"') {
                        pos++
                        return Token(TokenType.STRING, sb.toString(), startLine, isTripleQuoted = false)
                    }
                    if (c == '\n') line++
                    if (c == '\\' && pos + 1 < source.length) {
                        pos++
                        when (val next = source[pos]) {
                            'n' -> sb.append('\n')
                            't' -> sb.append('\t')
                            'r' -> sb.append('\r')
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            else -> sb.append(next)
                        }
                        pos++
                        continue
                    }
                    sb.append(c)
                    pos++
                }
                throw OmnixReportDslException("Unterminated string literal", startLine)
            }
        }

        private fun readNumber(): Token {
            val start = pos
            val startLine = line
            var hasDot = false
            while (pos < source.length) {
                val c = source[pos]
                if (c.isDigit()) {
                    pos++
                } else if (c == '.' && !hasDot && pos + 1 < source.length && source[pos + 1].isDigit()) {
                    hasDot = true
                    pos++
                } else {
                    break
                }
            }
            return Token(TokenType.NUMBER, source.substring(start, pos), startLine)
        }

        private fun readIdentifier(): Token {
            val start = pos
            val startLine = line
            while (pos < source.length && (source[pos].isLetterOrDigit() || source[pos] == '_')) {
                pos++
            }
            val word = source.substring(start, pos)
            return when (word) {
                "true", "false" -> Token(TokenType.BOOLEAN, word, startLine)
                else -> Token(TokenType.IDENTIFIER, word, startLine)
            }
        }
    }

    // =========================================================================
    // AST Statements & Expressions
    // =========================================================================

    private sealed interface Stmt {
        val line: Int
    }

    private data class DirectiveStmt(
        val name: String,
        val args: List<Expr>,
        val namedArgs: Map<String, Expr>,
        override val line: Int,
    ) : Stmt

    private data class BlockStmt(
        val name: String,
        val args: List<Expr>,
        val namedArgs: Map<String, Expr>,
        val body: List<Stmt>,
        override val line: Int,
    ) : Stmt

    private data class ForStmt(
        val loopVar: String,
        val collectionExpr: Expr,
        val body: List<Stmt>,
        override val line: Int,
    ) : Stmt

    private data class IfBranch(val condition: Expr, val body: List<Stmt>)

    private data class IfStmt(
        val branches: List<IfBranch>,
        val elseBody: List<Stmt>?,
        override val line: Int,
    ) : Stmt

    private data class SetStmt(
        val varName: String,
        val expr: Expr,
        override val line: Int,
    ) : Stmt

    private data class ExprStmt(
        val expr: Expr,
        override val line: Int,
    ) : Stmt

    private sealed interface Expr {
        val line: Int
    }

    private data class LiteralExpr(val value: Any?, override val line: Int) : Expr

    private data class VariableExpr(val name: String, override val line: Int) : Expr

    private data class DotExpr(val target: Expr, val property: String, override val line: Int) : Expr

    private data class ListExpr(val elements: List<Expr>, override val line: Int) : Expr

    private data class UnaryExpr(val op: String, val right: Expr, override val line: Int) : Expr

    private data class BinaryExpr(val left: Expr, val op: String, val right: Expr, override val line: Int) : Expr

    private data class CallExpr(val name: String, val args: List<Expr>, val namedArgs: Map<String, Expr>, override val line: Int) : Expr

    // =========================================================================
    // Parser
    // =========================================================================

    private class Parser(private val tokens: List<Token>) {
        private var current = 0

        fun parseProgram(): List<Stmt> {
            val statements = mutableListOf<Stmt>()
            skipNewlines()
            while (!isAtEnd()) {
                statements.add(parseStatement())
                skipNewlines()
            }
            return statements
        }

        private fun parseStatement(): Stmt {
            val tok = peek()
            return when {
                matchWord("for") -> parseForStatement(tok.line)
                matchWord("if") -> parseIfStatement(tok.line)
                matchWord("set") -> parseSetStatement(tok.line)
                tok.type == TokenType.STRING -> {
                    val expr = parseExpression()
                    consumeStatementEnd()
                    ExprStmt(expr, tok.line)
                }
                else -> parseDirectiveOrBlock()
            }
        }

        private fun parseForStatement(line: Int): Stmt {
            val loopVarToken = consume(TokenType.IDENTIFIER, "Expected loop variable name after 'for'")
            consumeWord("in", "Expected 'in' after loop variable")
            val collExpr = parseExpression()
            consumeStatementEnd()

            val body = mutableListOf<Stmt>()
            while (!isAtEnd() && !checkWord("end")) {
                body.add(parseStatement())
                skipNewlines()
            }
            consumeWord("end", "Expected 'end' to close 'for' loop at line $line")
            return ForStmt(loopVarToken.text, collExpr, body, line)
        }

        private fun parseIfStatement(line: Int): Stmt {
            val branches = mutableListOf<IfBranch>()
            val initialCond = parseExpression()
            consumeStatementEnd()

            val initialBody = mutableListOf<Stmt>()
            while (!isAtEnd() && !checkWord("elif") && !checkWord("else") && !checkWord("end")) {
                initialBody.add(parseStatement())
                skipNewlines()
            }
            branches.add(IfBranch(initialCond, initialBody))

            while (matchWord("elif")) {
                val cond = parseExpression()
                consumeStatementEnd()
                val body = mutableListOf<Stmt>()
                while (!isAtEnd() && !checkWord("elif") && !checkWord("else") && !checkWord("end")) {
                    body.add(parseStatement())
                    skipNewlines()
                }
                branches.add(IfBranch(cond, body))
            }

            var elseBody: List<Stmt>? = null
            if (matchWord("else")) {
                consumeStatementEnd()
                val body = mutableListOf<Stmt>()
                while (!isAtEnd() && !checkWord("end")) {
                    body.add(parseStatement())
                    skipNewlines()
                }
                elseBody = body
            }

            consumeWord("end", "Expected 'end' to close 'if' block starting at line $line")
            return IfStmt(branches, elseBody, line)
        }

        private fun parseSetStatement(line: Int): Stmt {
            val varToken = consume(TokenType.IDENTIFIER, "Expected variable name after 'set'")
            consume(TokenType.EQUALS, "Expected '=' in variable assignment")
            val expr = parseExpression()
            consumeStatementEnd()
            return SetStmt(varToken.text, expr, line)
        }

        private fun parseDirectiveOrBlock(): Stmt {
            val idToken = consume(TokenType.IDENTIFIER, "Expected directive name")
            val name = idToken.text
            val line = idToken.line

            val posArgs = mutableListOf<Expr>()
            val namedArgs = mutableMapOf<String, Expr>()

            while (!isAtEnd() && peek().type != TokenType.NEWLINE && peek().type != TokenType.EOF) {
                if (peek().type == TokenType.IDENTIFIER && current + 1 < tokens.size && tokens[current + 1].type == TokenType.EQUALS) {
                    val argName = advance().text
                    advance() // Skip '='
                    namedArgs[argName] = parseExpression()
                } else {
                    posArgs.add(parseExpression())
                }
                if (peek().type == TokenType.COMMA) {
                    advance()
                } else {
                    break
                }
            }
            consumeStatementEnd()

            // Check if this directive introduces a block (e.g. kpi_grid, table, gallery, bundle_item, stock_book_strip)
            val isBlockDirective =
                name in listOf("kpi_grid", "table", "gallery", "bundle_item", "frontmatter", "markdown", "stock_book_strip", "stockbook_strip")
            if (isBlockDirective) {
                val body = mutableListOf<Stmt>()
                while (!isAtEnd() && !checkWord("end")) {
                    body.add(parseStatement())
                    skipNewlines()
                }
                consumeWord("end", "Expected 'end' to close '$name' block at line $line")
                return BlockStmt(name, posArgs, namedArgs, body, line)
            }

            return DirectiveStmt(name, posArgs, namedArgs, line)
        }

        private fun parseExpression(): Expr = parseBinary(0)

        private fun parseBinary(minPrec: Int): Expr {
            var left = parseUnary()
            while (true) {
                val tok = peek()
                val prec = getPrecedence(tok)
                if (prec < minPrec) break
                advance()
                val right = parseBinary(prec + 1)
                left = BinaryExpr(left, tok.text, right, tok.line)
            }
            return left
        }

        private fun parseUnary(): Expr {
            val tok = peek()
            if (tok.type == TokenType.MINUS || tok.type == TokenType.NOT_SYM || (tok.type == TokenType.IDENTIFIER && tok.text == "not")) {
                advance()
                val operand = parseUnary()
                return UnaryExpr(tok.text, operand, tok.line)
            }
            return parsePrimary()
        }

        private fun parsePrimary(): Expr {
            val tok = advance()
            var expr: Expr =
                when (tok.type) {
                    TokenType.STRING -> LiteralExpr(tok.text, tok.line)
                    TokenType.NUMBER -> {
                        val num = tok.text.toDoubleOrNull() ?: 0.0
                        LiteralExpr(num, tok.line)
                    }
                    TokenType.BOOLEAN -> LiteralExpr(tok.text == "true", tok.line)
                    TokenType.LBRACKET -> {
                        val elements = mutableListOf<Expr>()
                        if (peek().type != TokenType.RBRACKET) {
                            do {
                                skipNewlines()
                                elements.add(parseExpression())
                                skipNewlines()
                            } while (match(TokenType.COMMA))
                        }
                        consume(TokenType.RBRACKET, "Expected ']' after list literal")
                        ListExpr(elements, tok.line)
                    }
                    TokenType.LPAREN -> {
                        val inner = parseExpression()
                        consume(TokenType.RPAREN, "Expected ')' after parenthesized expression")
                        inner
                    }
                    TokenType.IDENTIFIER -> {
                        if (peek().type == TokenType.LPAREN) {
                            advance() // Skip '('
                            val posArgs = mutableListOf<Expr>()
                            val namedArgs = mutableMapOf<String, Expr>()
                            if (peek().type != TokenType.RPAREN) {
                                do {
                                    skipNewlines()
                                    if (peek().type == TokenType.IDENTIFIER && current + 1 < tokens.size && tokens[current + 1].type == TokenType.EQUALS) {
                                        val argName = advance().text
                                        advance() // Skip '='
                                        namedArgs[argName] = parseExpression()
                                    } else {
                                        posArgs.add(parseExpression())
                                    }
                                } while (match(TokenType.COMMA))
                            }
                            consume(TokenType.RPAREN, "Expected ')' after function arguments")
                            CallExpr(tok.text, posArgs, namedArgs, tok.line)
                        } else {
                            VariableExpr(tok.text, tok.line)
                        }
                    }
                    else -> throw OmnixReportDslException("Unexpected token '${tok.text}' in expression", tok.line)
                }

            // Parse trailing member accesses and percent signs
            while (true) {
                if (match(TokenType.DOT)) {
                    val propToken = consume(TokenType.IDENTIFIER, "Expected property name after '.'")
                    expr = DotExpr(expr, propToken.text, propToken.line)
                } else if (match(TokenType.PERCENT)) {
                    // e.g. 15% -> number / 100 or literal 15.0 with flag
                    expr = BinaryExpr(expr, "%", LiteralExpr(100.0, tok.line), tok.line)
                } else {
                    break
                }
            }
            return expr
        }

        private fun getPrecedence(tok: Token): Int =
            when (tok.type) {
                TokenType.OR_SYM -> 1
                TokenType.AND_SYM -> 2
                TokenType.EQEQ, TokenType.NEQ -> 3
                TokenType.LT, TokenType.LTE, TokenType.GT, TokenType.GTE -> 4
                TokenType.PLUS, TokenType.MINUS -> 5
                TokenType.STAR, TokenType.SLASH -> 6
                TokenType.COALESCE -> 7
                TokenType.IDENTIFIER -> if (tok.text == "and" || tok.text == "or") 2 else -1
                else -> -1
            }

        private fun matchWord(word: String): Boolean {
            if (checkWord(word)) {
                advance()
                return true
            }
            return false
        }

        private fun checkWord(word: String): Boolean = !isAtEnd() && peek().type == TokenType.IDENTIFIER && peek().text == word

        private fun consumeWord(
            word: String,
            errorMsg: String,
        ) {
            if (!matchWord(word)) {
                throw OmnixReportDslException(errorMsg, peek().line)
            }
        }

        private fun match(type: TokenType): Boolean {
            if (check(type)) {
                advance()
                return true
            }
            return false
        }

        private fun check(type: TokenType): Boolean = !isAtEnd() && peek().type == type

        private fun consume(
            type: TokenType,
            message: String,
        ): Token {
            if (check(type)) return advance()
            throw OmnixReportDslException(message, peek().line)
        }

        private fun consumeStatementEnd() {
            if (isAtEnd() || peek().type == TokenType.NEWLINE || peek().type == TokenType.EOF) {
                if (!isAtEnd() && peek().type == TokenType.NEWLINE) advance()
                return
            }
            throw OmnixReportDslException("Unexpected token '${peek().text}' at end of statement", peek().line)
        }

        private fun skipNewlines() {
            while (!isAtEnd() && peek().type == TokenType.NEWLINE) advance()
        }

        private fun peek(): Token = tokens[current]

        private fun advance(): Token = tokens[current++]

        private fun isAtEnd(): Boolean = current >= tokens.size || peek().type == TokenType.EOF
    }

    // =========================================================================
    // Evaluator
    // =========================================================================

    private class Evaluator(
        private val initialScope: Map<String, Any?>,
        private val defaultTheme: String = "executive_navy",
        private val forceThemeOverride: Boolean = false,
    ) {
        private val scopeStack = mutableListOf(initialScope.toMutableMap())

        var reportTitle: String = "Report"
        var reportSubtitle: String? = null
        var reportMode: ReportMode = ReportMode.DOCUMENT
        var pageConfig: ReportPageConfig = ReportPageConfig()
        var reportTheme: String = defaultTheme
        var headerBand: BandConfig? = null
        var footerBand: BandConfig? = null
        val nodes = mutableListOf<ReportAstNode>()
        val warnings = mutableListOf<String>()

        fun buildAst(): OmnixReportAst =
            OmnixReportAst(
                title = reportTitle,
                subtitle = reportSubtitle,
                mode = reportMode,
                config = pageConfig,
                theme = if (forceThemeOverride) defaultTheme else reportTheme,
                header = headerBand,
                footer = footerBand,
                nodes = nodes,
                warnings = warnings,
                rawScope = initialScope,
            )

        fun executeStatements(statements: List<Stmt>) {
            for (stmt in statements) {
                executeStatement(stmt)
            }
        }

        private fun executeStatement(stmt: Stmt) {
            when (stmt) {
                is DirectiveStmt -> executeDirective(stmt)
                is BlockStmt -> executeBlock(stmt)
                is ForStmt -> executeFor(stmt)
                is IfStmt -> executeIf(stmt)
                is SetStmt -> executeSet(stmt)
                is ExprStmt -> { /* no-op at top level */ }
            }
        }

        private fun executeSet(stmt: SetStmt) {
            val value = evaluateExpression(stmt.expr)
            scopeStack.last()[stmt.varName] = value
        }

        private fun executeFor(stmt: ForStmt) {
            val collVal = evaluateExpression(stmt.collectionExpr)
            val iterable: Iterable<*> =
                when (collVal) {
                    is Iterable<*> -> collVal
                    is Array<*> -> collVal.asIterable()
                    is Map<*, *> -> collVal.entries
                    else -> emptyList<Any>()
                }

            for (item in iterable) {
                pushScope(mapOf(stmt.loopVar to item))
                try {
                    executeStatements(stmt.body)
                } finally {
                    popScope()
                }
            }
        }

        private fun executeIf(stmt: IfStmt) {
            for (branch in stmt.branches) {
                if (isTruthy(evaluateExpression(branch.condition))) {
                    executeStatements(branch.body)
                    return
                }
            }
            if (stmt.elseBody != null) {
                executeStatements(stmt.elseBody)
            }
        }

        private fun executeDirective(stmt: DirectiveStmt) {
            when (stmt.name) {
                "report" -> {
                    stmt.namedArgs["title"]?.let { reportTitle = evaluateString(it) }
                    stmt.namedArgs["subtitle"]?.let { reportSubtitle = evaluateString(it) }
                    stmt.namedArgs["mode"]?.let { reportMode = ReportMode.fromString(evaluateString(it)) }
                    stmt.namedArgs["theme"]?.let {
                        if (!forceThemeOverride) {
                            reportTheme = evaluateString(it)
                        }
                    }
                }
                "theme" -> {
                    if (stmt.args.isNotEmpty() && !forceThemeOverride) {
                        reportTheme = evaluateString(stmt.args[0])
                    }
                }
                "orientation" -> {
                    if (stmt.args.isNotEmpty()) {
                        val orient = PageOrientation.fromString(evaluateString(stmt.args[0]))
                        pageConfig = pageConfig.copy(orientation = orient)
                    }
                }
                "page_size" -> {
                    if (stmt.args.size >= 2) {
                        val w = evaluateNumber(stmt.args[0])
                        val h = evaluateNumber(stmt.args[1])
                        pageConfig = pageConfig.copy(customWidthMm = w, customHeightMm = h)
                    } else if (stmt.args.isNotEmpty()) {
                        pageConfig = pageConfig.copy(pageSize = evaluateString(stmt.args[0]))
                    }
                }
                "margins" -> {
                    if (stmt.args.size >= 4) {
                        val top = evaluateNumber(stmt.args[0])
                        val bottom = evaluateNumber(stmt.args[1])
                        val left = evaluateNumber(stmt.args[2])
                        val right = evaluateNumber(stmt.args[3])
                        pageConfig = pageConfig.copy(marginsMm = MarginsMm(top, bottom, left, right))
                    }
                }
                "header" -> {
                    if (stmt.args.isNotEmpty()) {
                        val text = evaluateString(stmt.args[0])
                        val font = stmt.namedArgs["font"]?.let { evaluateString(it) } ?: "Helvetica"
                        val size = stmt.namedArgs["size"]?.let { evaluateNumber(it) } ?: 9.0
                        val align = stmt.namedArgs["align"]?.let { ColumnAlign.fromString(evaluateString(it)) } ?: ColumnAlign.CENTER
                        headerBand = BandConfig(text, font, size, align)
                    }
                }
                "footer" -> {
                    if (stmt.args.isNotEmpty()) {
                        val text = evaluateString(stmt.args[0])
                        val font = stmt.namedArgs["font"]?.let { evaluateString(it) } ?: "Helvetica"
                        val size = stmt.namedArgs["size"]?.let { evaluateNumber(it) } ?: 9.0
                        val align = stmt.namedArgs["align"]?.let { ColumnAlign.fromString(evaluateString(it)) } ?: ColumnAlign.CENTER
                        footerBand = BandConfig(text, font, size, align)
                    }
                }
                "heading" -> {
                    val (level, text) =
                        if (stmt.args.size >= 2) {
                            Pair(evaluateNumber(stmt.args[0]).toInt(), evaluateString(stmt.args[1]))
                        } else {
                            val lvl = stmt.namedArgs["level"]?.let { evaluateNumber(it).toInt() } ?: 1
                            val txt = if (stmt.args.isNotEmpty()) evaluateString(stmt.args[0]) else ""
                            Pair(lvl, txt)
                        }
                    nodes.add(HeadingNode(level, text))
                }
                "paragraph" -> {
                    val text = if (stmt.args.isNotEmpty()) evaluateString(stmt.args[0]) else ""
                    val align = stmt.namedArgs["align"]?.let { ColumnAlign.fromString(evaluateString(it)) } ?: ColumnAlign.LEFT
                    nodes.add(ParagraphNode(text, align))
                }
                "divider" -> {
                    val style = stmt.namedArgs["style"]?.let { evaluateString(it) } ?: "solid"
                    nodes.add(DividerNode(style))
                }
                "spacer" -> {
                    val height = if (stmt.args.isNotEmpty()) evaluateNumber(stmt.args[0]) else 5.0
                    nodes.add(SpacerNode(height))
                }
                else -> warnings.add("Line ${stmt.line}: Unknown directive '${stmt.name}'")
            }
        }

        private fun executeBlock(stmt: BlockStmt) {
            when (stmt.name) {
                "kpi_grid" -> {
                    val cols = stmt.namedArgs["columns"]?.let { evaluateNumber(it).toInt() }
                    val style = stmt.namedArgs["style"]?.let { evaluateString(it) } ?: "card"
                    val cards = mutableListOf<KpiCard>()

                    fun collectKpi(s: Stmt) {
                        when (s) {
                            is DirectiveStmt -> {
                                if (s.name == "kpi") {
                                    val label = if (s.args.isNotEmpty()) evaluateString(s.args[0]) else ""
                                    val value = s.namedArgs["value"]?.let { evaluateString(it) } ?: ""
                                    val helper = s.namedArgs["helper"]?.let { evaluateString(it) }
                                    val icon = s.namedArgs["icon"]?.let { evaluateString(it) }
                                    cards.add(KpiCard(label, value, helper, icon))
                                }
                            }
                            is IfStmt -> {
                                for (branch in s.branches) {
                                    if (isTruthy(evaluateExpression(branch.condition))) {
                                        branch.body.forEach { collectKpi(it) }
                                        return
                                    }
                                }
                                s.elseBody?.forEach { collectKpi(it) }
                            }
                            else -> {}
                        }
                    }

                    stmt.body.forEach { collectKpi(it) }
                    nodes.add(KpiGridNode(cards, cols, style))
                }
                "table" -> {
                    val density = stmt.namedArgs["density"]?.let { evaluateString(it) } ?: "normal"
                    val zebra = stmt.namedArgs["zebra"]?.let { isTruthy(evaluateExpression(it)) } ?: true
                    val columns = mutableListOf<TableColumnSpec>()
                    val rows = mutableListOf<TableRowSpec>()
                    var totalRow: TableRowSpec? = null

                    fun processTableStmt(s: Stmt) {
                        when (s) {
                            is DirectiveStmt -> {
                                when (s.name) {
                                    "column" -> {
                                        val header = if (s.args.isNotEmpty()) evaluateString(s.args[0]) else ""
                                        val align = s.namedArgs["align"]?.let { ColumnAlign.fromString(evaluateString(it)) } ?: ColumnAlign.LEFT
                                        val width = s.namedArgs["width"]?.let { evaluateNumber(it) }
                                        val highlight = s.namedArgs["highlight"]?.let { isTruthy(evaluateExpression(it)) } ?: false
                                        val colClass = s.namedArgs["class"]?.let { evaluateString(it) }
                                        columns.add(TableColumnSpec(header, align, width, highlight, colClass))
                                    }
                                    "row" -> {
                                        val cells =
                                            if (s.args.isNotEmpty()) {
                                                evaluateList(s.args[0])
                                            } else {
                                                emptyList()
                                            }
                                        rows.add(TableRowSpec(cells, isTotal = false))
                                    }
                                    "total_row" -> {
                                        val cells =
                                            if (s.args.isNotEmpty()) {
                                                evaluateList(s.args[0])
                                            } else {
                                                emptyList()
                                            }
                                        totalRow = TableRowSpec(cells, isTotal = true)
                                    }
                                }
                            }
                            is ForStmt -> {
                                val coll = evaluateExpression(s.collectionExpr)
                                val items = if (coll is Iterable<*>) coll else emptyList<Any>()
                                for (item in items) {
                                    pushScope(mapOf(s.loopVar to item))
                                    try {
                                        s.body.forEach { processTableStmt(it) }
                                    } finally {
                                        popScope()
                                    }
                                }
                            }
                            is IfStmt -> {
                                for (branch in s.branches) {
                                    if (isTruthy(evaluateExpression(branch.condition))) {
                                        branch.body.forEach { processTableStmt(it) }
                                        return
                                    }
                                }
                                s.elseBody?.forEach { processTableStmt(it) }
                            }
                            is SetStmt -> executeSet(s)
                            else -> {}
                        }
                    }

                    stmt.body.forEach { processTableStmt(it) }
                    nodes.add(TableNode(columns, rows, totalRow, density, zebra))
                }
                "stock_book_strip", "stockbook_strip" -> {
                    val location =
                        stmt.namedArgs["location"]?.let { evaluateString(it) }
                            ?: stmt.namedArgs["locationName"]?.let { evaluateString(it) }
                    val rowNum =
                        stmt.namedArgs["row_number"]?.let { evaluateNumber(it).toInt() }
                            ?: stmt.namedArgs["rowNumber"]?.let { evaluateNumber(it).toInt() }
                            ?: 1
                    val widthMm =
                        stmt.namedArgs["width"]?.let { evaluateNumber(it) }
                            ?: stmt.namedArgs["rowWidthMm"]?.let { evaluateNumber(it) }
                            ?: 195.0
                    val heightMm =
                        stmt.namedArgs["height"]?.let { evaluateNumber(it) }
                            ?: stmt.namedArgs["stripHeightMm"]?.let { evaluateNumber(it) }
                            ?: 18.0
                    val isCard = stmt.namedArgs["card"]?.let { isTruthy(evaluateExpression(it)) } ?: false
                    val cells = mutableListOf<StockBookCellSpec>()

                    fun processStripStmt(s: Stmt) {
                        when (s) {
                            is DirectiveStmt -> {
                                if (s.name == "cell") {
                                    val line1 =
                                        s.namedArgs["line1"]?.let { evaluateString(it) }
                                            ?: (if (s.args.isNotEmpty()) evaluateString(s.args[0]) else "")
                                    val line2 = s.namedArgs["line2"]?.let { evaluateString(it) } ?: ""
                                    val line3 = s.namedArgs["line3"]?.let { evaluateString(it) } ?: ""
                                    val cellWidth =
                                        s.namedArgs["width"]?.let { evaluateNumber(it) }
                                            ?: s.namedArgs["cellWidthMm"]?.let { evaluateNumber(it) }
                                    val qr = s.namedArgs["qr"]?.let { evaluateString(it) }
                                    cells.add(StockBookCellSpec(line1, line2, line3, cellWidth ?: (widthMm / 5.0), qr))
                                }
                            }
                            is ForStmt -> {
                                val coll = evaluateExpression(s.collectionExpr)
                                val items = if (coll is Iterable<*>) coll else emptyList<Any>()
                                for (item in items) {
                                    pushScope(mapOf(s.loopVar to item))
                                    try {
                                        s.body.forEach { processStripStmt(it) }
                                    } finally {
                                        popScope()
                                    }
                                }
                            }
                            is IfStmt -> {
                                for (branch in s.branches) {
                                    if (isTruthy(evaluateExpression(branch.condition))) {
                                        branch.body.forEach { processStripStmt(it) }
                                        return
                                    }
                                }
                                s.elseBody?.forEach { processStripStmt(it) }
                            }
                            is SetStmt -> executeSet(s)
                            else -> {}
                        }
                    }

                    stmt.body.forEach { processStripStmt(it) }
                    nodes.add(StockBookStripNode(location, rowNum, widthMm, heightMm, cells, isCard))
                }
                "gallery" -> {
                    val search = stmt.namedArgs["search"]?.let { isTruthy(evaluateExpression(it)) } ?: true
                    val filter = stmt.namedArgs["filter"]?.let { isTruthy(evaluateExpression(it)) } ?: true
                    val columns = stmt.namedArgs["columns"]?.let { evaluateNumber(it).toInt() }
                    val cards = mutableListOf<GalleryCardSpec>()

                    fun processGalleryStmt(s: Stmt) {
                        when (s) {
                            is DirectiveStmt -> {
                                if (s.name == "card") {
                                    val id = s.namedArgs["id"]?.let { evaluateString(it) } ?: ""
                                    val title = s.namedArgs["title"]?.let { evaluateString(it) } ?: ""
                                    val subtitle = s.namedArgs["subtitle"]?.let { evaluateString(it) }
                                    val img = s.namedArgs["image"]?.let { evaluateString(it) }
                                    val badge = s.namedArgs["badge"]?.let { evaluateString(it) }
                                    val tags = s.namedArgs["tags"]?.let { evaluateList(it) } ?: emptyList()
                                    val standardKeys = listOf("id", "title", "subtitle", "image", "badge", "tags")
                                    val attributes =
                                        s.namedArgs.filterKeys { it !in standardKeys }
                                            .mapValues { evaluateString(it.value) }
                                    cards.add(GalleryCardSpec(id, title, subtitle, img, badge, tags, attributes))
                                }
                            }
                            is ForStmt -> {
                                val coll = evaluateExpression(s.collectionExpr)
                                val items = if (coll is Iterable<*>) coll else emptyList<Any>()
                                for (item in items) {
                                    pushScope(mapOf(s.loopVar to item))
                                    try {
                                        s.body.forEach { processGalleryStmt(it) }
                                    } finally {
                                        popScope()
                                    }
                                }
                            }
                            is IfStmt -> {
                                for (branch in s.branches) {
                                    if (isTruthy(evaluateExpression(branch.condition))) {
                                        branch.body.forEach { processGalleryStmt(it) }
                                        return
                                    }
                                }
                                s.elseBody?.forEach { processGalleryStmt(it) }
                            }
                            is SetStmt -> executeSet(s)
                            else -> {}
                        }
                    }

                    stmt.body.forEach { processGalleryStmt(it) }
                    nodes.add(GalleryNode(cards, search, filter, columns))
                }
                "bundle_item" -> {
                    val frontmatterMap = mutableMapOf<String, Any?>()
                    val markdownLines = StringBuilder()

                    for (inner in stmt.body) {
                        if (inner is BlockStmt) {
                            when (inner.name) {
                                "frontmatter" -> {
                                    for (fStmt in inner.body) {
                                        if (fStmt is DirectiveStmt) {
                                            val key = fStmt.name
                                            val value = if (fStmt.args.isNotEmpty()) evaluateExpression(fStmt.args[0]) else null
                                            frontmatterMap[key] = value
                                        }
                                    }
                                }
                                "markdown" -> {
                                    for (mStmt in inner.body) {
                                        when (mStmt) {
                                            is ExprStmt -> markdownLines.appendLine(evaluateString(mStmt.expr))
                                            is DirectiveStmt -> {
                                                if (mStmt.args.isNotEmpty()) {
                                                    markdownLines.appendLine(evaluateString(mStmt.args[0]))
                                                } else {
                                                    markdownLines.appendLine(mStmt.name)
                                                }
                                            }
                                            else -> {}
                                        }
                                    }
                                }
                            }
                        }
                    }
                    nodes.add(BundleItemNode(frontmatterMap, markdownLines.toString()))
                }
                else -> warnings.add("Line ${stmt.line}: Unknown block '${stmt.name}'")
            }
        }

        // =====================================================================
        // Scope & Evaluation Helpers
        // =====================================================================

        private fun pushScope(map: Map<String, Any?>) {
            scopeStack.add(map.toMutableMap())
        }

        private fun popScope() {
            if (scopeStack.size > 1) scopeStack.removeAt(scopeStack.lastIndex)
        }

        private fun lookup(name: String): Any? {
            for (i in scopeStack.lastIndex downTo 0) {
                val scope = scopeStack[i]
                if (scope.containsKey(name)) return scope[name]
                // Dual-case aliasing: catalog_code <-> catalogCode
                val altName =
                    if ('_' in name) {
                        snakeToCamelCase(name)
                    } else {
                        camelToSnakeCase(name)
                    }
                if (scope.containsKey(altName)) return scope[altName]
            }
            return null
        }

        fun evaluateExpression(expr: Expr): Any? =
            when (expr) {
                is LiteralExpr -> {
                    if (expr.value is String) {
                        interpolateString(expr.value)
                    } else {
                        expr.value
                    }
                }
                is VariableExpr -> lookup(expr.name)
                is DotExpr -> {
                    val target = evaluateExpression(expr.target)
                    getProperty(target, expr.property)
                }
                is ListExpr -> expr.elements.map { evaluateExpression(it) }
                is UnaryExpr -> {
                    val value = evaluateExpression(expr.right)
                    when (expr.op) {
                        "!", "not" -> !isTruthy(value)
                        "-" -> {
                            val n = toDouble(value) ?: 0.0
                            -n
                        }
                        else -> value
                    }
                }
                is BinaryExpr -> evaluateBinary(expr)
                is CallExpr -> evaluateCall(expr)
            }

        private fun evaluateBinary(expr: BinaryExpr): Any? {
            val left = evaluateExpression(expr.left)
            val right = evaluateExpression(expr.right)
            return when (expr.op) {
                "+" -> {
                    if (left is String || right is String) {
                        "${left ?: ""}${right ?: ""}"
                    } else {
                        (toDouble(left) ?: 0.0) + (toDouble(right) ?: 0.0)
                    }
                }
                "-" -> (toDouble(left) ?: 0.0) - (toDouble(right) ?: 0.0)
                "*" -> (toDouble(left) ?: 0.0) * (toDouble(right) ?: 0.0)
                "/" -> {
                    val r = toDouble(right) ?: 1.0
                    if (r == 0.0) 0.0 else (toDouble(left) ?: 0.0) / r
                }
                "%" -> {
                    // Used as 15% -> 0.15
                    val l = toDouble(left) ?: 0.0
                    l / 100.0
                }
                "==", "eq" -> areEqual(left, right)
                "!=", "neq" -> !areEqual(left, right)
                "<" -> (toDouble(left) ?: 0.0) < (toDouble(right) ?: 0.0)
                "<=" -> (toDouble(left) ?: 0.0) <= (toDouble(right) ?: 0.0)
                ">" -> (toDouble(left) ?: 0.0) > (toDouble(right) ?: 0.0)
                ">=" -> (toDouble(left) ?: 0.0) >= (toDouble(right) ?: 0.0)
                "&&", "and" -> isTruthy(left) && isTruthy(right)
                "||", "or" -> isTruthy(left) || isTruthy(right)
                "??" -> left ?: right
                else -> null
            }
        }

        private fun evaluateCall(expr: CallExpr): Any? {
            val evaluatedPos = expr.args.map { evaluateExpression(it) }
            return when (expr.name) {
                "if_empty" -> {
                    val primary = evaluatedPos.getOrNull(0)
                    val fallback = evaluatedPos.getOrNull(1)
                    if (primary == null || primary == "" || (primary is Number && primary.toDouble() == 0.0)) {
                        fallback ?: ""
                    } else {
                        primary
                    }
                }
                "not_empty" -> {
                    val v = evaluatedPos.getOrNull(0)
                    v != null && v != "" && (v !is Collection<*> || v.isNotEmpty())
                }
                "empty" -> {
                    val v = evaluatedPos.getOrNull(0)
                    v == null || v == "" || (v is Collection<*> && v.isEmpty())
                }
                "lower" -> evaluatedPos.getOrNull(0)?.toString()?.lowercase() ?: ""
                "upper" -> evaluatedPos.getOrNull(0)?.toString()?.uppercase() ?: ""
                "format_currency" -> {
                    val amount = evaluatedPos.getOrNull(0)
                    val symbol = evaluatedPos.getOrNull(1)?.toString() ?: "$"
                    val d = toDouble(amount)
                    if (d != null) "$symbol$d" else ""
                }
                else -> null
            }
        }

        private fun evaluateString(expr: Expr): String = evaluateExpression(expr)?.toString() ?: ""

        private fun evaluateNumber(expr: Expr): Double = toDouble(evaluateExpression(expr)) ?: 0.0

        private fun evaluateList(expr: Expr): List<String> {
            val res = evaluateExpression(expr)
            return if (res is Iterable<*>) {
                res.map { it?.toString() ?: "" }
            } else {
                listOf(res?.toString() ?: "")
            }
        }

        private fun interpolateString(str: String): String {
            if ('{' !in str || '}' !in str) return str
            val regex = Regex("\\{([a-zA-Z0-9_.]+)\\}")
            return regex.replace(str) { matchResult ->
                val path = matchResult.groupValues[1]
                val value = resolvePath(path)
                value?.toString() ?: matchResult.value
            }
        }

        private fun resolvePath(path: String): Any? {
            val parts = path.split('.')
            var current: Any? = lookup(parts[0])
            for (i in 1 until parts.size) {
                if (current == null) return null
                current = getProperty(current, parts[i])
            }
            return current
        }

        private fun getProperty(
            target: Any?,
            prop: String,
        ): Any? {
            if (target == null) return null
            if (target is Map<*, *>) {
                if (target.containsKey(prop)) return target[prop]
                val alt = if ('_' in prop) snakeToCamelCase(prop) else camelToSnakeCase(prop)
                return target[alt]
            }
            // Simple reflection-free property lookup for standard types
            return when (prop) {
                "size", "length" -> if (target is Collection<*>) target.size else target.toString().length
                else -> null
            }
        }

        private fun isTruthy(value: Any?): Boolean =
            when (value) {
                null -> false
                is Boolean -> value
                is Number -> value.toDouble() != 0.0
                is String -> value.isNotBlank() && value != "false"
                is Collection<*> -> value.isNotEmpty()
                is Map<*, *> -> value.isNotEmpty()
                else -> true
            }

        private fun toDouble(value: Any?): Double? =
            when (value) {
                null -> null
                is Number -> value.toDouble()
                is String -> value.toDoubleOrNull()
                is Boolean -> if (value) 1.0 else 0.0
                else -> null
            }

        private fun areEqual(
            a: Any?,
            b: Any?,
        ): Boolean {
            if (a == b) return true
            if (a == null || b == null) return false
            val na = toDouble(a)
            val nb = toDouble(b)
            if (na != null && nb != null) return na == nb
            return a.toString() == b.toString()
        }

        private fun snakeToCamelCase(s: String): String =
            s.split('_').mapIndexed { index, part ->
                if (index == 0) {
                    part.lowercase()
                } else {
                    part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                }
            }.joinToString("")

        private fun camelToSnakeCase(s: String): String {
            val sb = StringBuilder()
            for (c in s) {
                if (c.isUpperCase()) {
                    sb.append('_').append(c.lowercaseChar())
                } else {
                    sb.append(c)
                }
            }
            return sb.toString()
        }
    }
}
