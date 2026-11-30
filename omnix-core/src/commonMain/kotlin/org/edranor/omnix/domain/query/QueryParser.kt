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

package org.edranor.omnix.domain.query

/**
 * Represents the Abstract Syntax Tree (AST) of a parsed catalog search query.
 */
sealed class QueryExpr {
    /** Logical AND conjunction between two subqueries. */
    data class And(val left: QueryExpr, val right: QueryExpr) : QueryExpr()

    /** Logical OR disjunction between two subqueries. */
    data class Or(val left: QueryExpr, val right: QueryExpr) : QueryExpr()

    /** Relational comparison filter on a specific field. */
    data class Condition(val field: String, val operator: String, val value: Any) : QueryExpr()

    /** Free-text search term across catalog text fields. */
    data class TextSearch(val query: String) : QueryExpr()
}

/**
 * A simple token type for our query language.
 */
enum class TokenType {
    IDENTIFIER,
    STRING,
    NUMBER,
    OPERATOR,
    AND,
    OR,
    IN,
    LPAREN,
    RPAREN,
    COMMA,
    EOF,
}

/**
 * Token produced by the query lexer.
 *
 * @property type Category of token recognized.
 * @property value String literal value from the query.
 * @property start Zero-based character offset in the input string.
 */
data class Token(val type: TokenType, val value: String, val start: Int)

/**
 * A recursive descent parser that parses a search string into an Abstract Syntax Tree ([QueryExpr]).
 *
 * Supports logical operators (AND, OR), comparison operators (=, !=, >, <, >=, <=, IN),
 * parentheses for grouping, and generic text searches.
 *
 * Examples:
 * - "GB 1937" -> Parsed as generic text searches joined by AND.
 * - "country.code = GB AND year >= 1937" -> Parsed into a structured condition tree.
 * - "title = \"King George\"" -> Quoted string parsing.
 *
 * @param input The raw query string provided by the user.
 */
class QueryParser(private val input: String) {
    @Suppress("NestedBlockDepth", "CyclomaticComplexMethod")
    private val tokens = mutableListOf<Token>()
    private var pos = 0

    init {
        tokenize()
    }

    @Suppress("LongMethod", "CyclomaticComplexMethod", "NestedBlockDepth")
    private fun tokenize() {
        var cursor = 0
        while (cursor < input.length) {
            while (cursor < input.length && input[cursor].isWhitespace()) {
                cursor++
            }
            if (cursor >= input.length) break

            val c = input[cursor]

            if (c == '(') {
                tokens.add(Token(TokenType.LPAREN, "(", cursor))
                cursor++
                continue
            }
            if (c == ')') {
                tokens.add(Token(TokenType.RPAREN, ")", cursor))
                cursor++
                continue
            }
            if (c == ',') {
                tokens.add(Token(TokenType.COMMA, ",", cursor))
                cursor++
                continue
            }
            if (c == '!' && cursor + 1 < input.length && input[cursor + 1] == '=') {
                tokens.add(Token(TokenType.OPERATOR, "!=", cursor))
                cursor += 2
                continue
            }
            if (c == ':' || c == '=') {
                tokens.add(Token(TokenType.OPERATOR, c.toString(), cursor))
                cursor++
                continue
            }

            if (c == '>' || c == '<') {
                var op = c.toString()
                cursor++
                if (cursor < input.length && (input[cursor] == '=' || input[cursor] == '>')) {
                    op += "="
                    cursor++
                }
                tokens.add(Token(TokenType.OPERATOR, op, cursor - op.length))
                continue
            }

            if (c == '"' || c == '\'') {
                val quote = c
                cursor++
                val start = cursor
                while (cursor < input.length && input[cursor] != quote) {
                    cursor++
                }
                val str = input.substring(start, cursor)
                if (cursor < input.length) cursor++ // skip closing quote
                tokens.add(Token(TokenType.STRING, str, start - 1))
                continue
            }

            if (c == '`') {
                cursor++
                val start = cursor
                while (cursor < input.length && input[cursor] != '`') {
                    cursor++
                }
                val str = input.substring(start, cursor)
                if (cursor < input.length) cursor++ // skip closing backtick
                tokens.add(Token(TokenType.IDENTIFIER, str, start - 1))
                continue
            }

            // Identifiers / Numbers / Keywords
            val start = cursor
            while (
                cursor < input.length &&
                !input[cursor].isWhitespace() &&
                input[cursor] !in listOf('(', ')', ',', ':', '=', '>', '<', '"', '\'')
            ) {
                cursor++
            }
            val text = input.substring(start, cursor)

            if (text.toDoubleOrNull() != null) {
                tokens.add(Token(TokenType.NUMBER, text, start))
            } else {
                when (text.uppercase()) {
                    "AND" -> tokens.add(Token(TokenType.AND, text, start))
                    "OR" -> tokens.add(Token(TokenType.OR, text, start))
                    "IN" -> tokens.add(Token(TokenType.IN, text, start))
                    "LIKE", "STARTSWITH", "ENDSWITH", "INCLUDES", "GLOB" -> tokens.add(Token(TokenType.OPERATOR, text.uppercase(), start))
                    "IS" -> {
                        val savedCursor = cursor
                        val parsed = parseIsOperator(cursor, input, savedCursor, start, text)
                        cursor = parsed.first
                        if (parsed.second != null) tokens.add(parsed.second!!)
                    }
                    else -> tokens.add(Token(TokenType.IDENTIFIER, text, start))
                }
            }
        }
        tokens.add(Token(TokenType.EOF, "", cursor))
    }

    private fun parseIsOperator(
        cursor: Int,
        input: String,
        savedCursor: Int,
        start: Int,
        text: String,
    ): Pair<Int, Token?> {
        var tempCursor = cursor
        while (tempCursor < input.length && input[tempCursor].isWhitespace()) tempCursor++
        val nextStart = tempCursor
        while (tempCursor < input.length && !input[tempCursor].isWhitespace() &&
            input[tempCursor] !in listOf('(', ')', ',', ':', '=', '>', '<', '"', '\'')
        ) {
            tempCursor++
        }
        val nextText = input.substring(nextStart, tempCursor).uppercase()
        if (nextText == "NULL") {
            return Pair(tempCursor, Token(TokenType.OPERATOR, "IS NULL", start))
        } else if (nextText == "NOT") {
            while (tempCursor < input.length && input[tempCursor].isWhitespace()) tempCursor++
            val thirdStart = tempCursor
            while (tempCursor < input.length && !input[tempCursor].isWhitespace() &&
                input[tempCursor] !in listOf('(', ')', ',', ':', '=', '>', '<', '"', '\'')
            ) {
                tempCursor++
            }
            val thirdText = input.substring(thirdStart, tempCursor).uppercase()
            if (thirdText == "NULL") {
                return Pair(tempCursor, Token(TokenType.OPERATOR, "IS NOT NULL", start))
            } else {
                return Pair(savedCursor, Token(TokenType.IDENTIFIER, text, start))
            }
        } else {
            return Pair(savedCursor, Token(TokenType.IDENTIFIER, text, start))
        }
    }

    private fun peek(): Token = if (pos < tokens.size) tokens[pos] else tokens.last()

    private fun next(): Token = if (pos < tokens.size) tokens[pos++] else tokens.last()

    private fun isEof() = peek().type == TokenType.EOF

    /**
     * Executes the parser over the tokenized input and returns the root of the generated AST.
     *
     * If the input is completely empty or invalid such that no expressions are parsed, this returns null.
     * When multiple disjoint expressions are typed (e.g. "year=1937 title=King"), they are implicitly joined with AND.
     *
     * @return The [QueryExpr] representing the root of the parsed AST, or null if empty/invalid.
     */
    fun parse(): QueryExpr? {
        if (isEof()) return null
        val exprs = mutableListOf<QueryExpr>()
        while (!isEof()) {
            while (peek().type == TokenType.COMMA) {
                next()
            }
            if (isEof()) break
            val expr = parseExpression() ?: break
            exprs.add(expr)
            while (peek().type == TokenType.COMMA) {
                next()
            }
        }
        if (exprs.isEmpty()) return null

        // Default to AND for multiple unlinked expressions (e.g., "country=GB year=1940")
        var result = exprs[0]
        for (i in 1 until exprs.size) {
            result = QueryExpr.And(result, exprs[i])
        }
        return result
    }

    // Expression -> Term (OR Term)*
    private fun parseExpression(): QueryExpr? {
        var left = parseTerm() ?: return null
        while (peek().type == TokenType.OR) {
            next()
            val right = parseTerm() ?: return left
            left = QueryExpr.Or(left, right)
        }
        return left
    }

    // Term -> Factor (AND Factor)*
    private fun parseTerm(): QueryExpr? {
        var left = parseFactor() ?: return null
        while (peek().type == TokenType.AND) {
            next()
            val right = parseFactor() ?: return left
            left = QueryExpr.And(left, right)
        }
        return left
    }

    // Factor -> ( Expression ) | Condition | TextSearch
    private fun parseFactor(): QueryExpr? {
        if (peek().type == TokenType.LPAREN) {
            next()
            val expr = parseExpression()
            if (peek().type == TokenType.RPAREN) {
                next()
            }
            return expr
        }

        // Check for Condition: IDENTIFIER (OPERATOR | IN | NOT IN) VALUE
        if (peek().type == TokenType.IDENTIFIER) {
            val savedPos = pos
            val field = next().value
            val condition = parseCondition(field)
            if (condition != null) {
                return condition
            }
            // Backtrack if not a valid condition
            pos = savedPos
        }

        // If not a condition, consume as TextSearch (word or string)
        if (peek().type == TokenType.IDENTIFIER || peek().type == TokenType.STRING || peek().type == TokenType.NUMBER) {
            val text = next().value
            return QueryExpr.TextSearch(text)
        }

        return null
    }

    private fun parseCondition(field: String): QueryExpr? {
        val nextToken = if (pos + 1 < tokens.size) tokens[pos + 1] else null
        val isNotOperator =
            peek().type == TokenType.IDENTIFIER &&
                peek().value.equals("NOT", ignoreCase = true) &&
                (
                    nextToken?.type == TokenType.IN ||
                        nextToken?.value.equals("LIKE", ignoreCase = true) ||
                        nextToken?.value.equals("GLOB", ignoreCase = true)
                )

        if (peek().type != TokenType.OPERATOR && peek().type != TokenType.IN && !isNotOperator) {
            return null
        }

        val op =
            if (isNotOperator) {
                next()
                val second = next()
                "NOT ${second.value.uppercase()}"
            } else {
                val opToken = next()
                if (opToken.type == TokenType.IN) "IN" else opToken.value
            }

        if (op == "IS NULL" || op == "IS NOT NULL") {
            return QueryExpr.Condition(field, op, "")
        }

        val value = parseValue(op == "IN" || op == "NOT IN") ?: return null
        return QueryExpr.Condition(field, op, value)
    }

    private fun parseValue(isIn: Boolean): Any? {
        if (isIn) {
            if (peek().type != TokenType.LPAREN) return null
            next()
            val list = mutableListOf<Any>()
            while (peek().type != TokenType.RPAREN && !isEof()) {
                val token = peek()
                when (token.type) {
                    TokenType.STRING, TokenType.IDENTIFIER -> {
                        list.add(token.value)
                        next()
                    }
                    TokenType.NUMBER -> {
                        list.add(token.value.toDoubleOrNull() ?: token.value)
                        next()
                    }
                    else -> next() // skip unknown inside IN clause? or error
                }
                if (peek().type == TokenType.COMMA) {
                    next()
                }
            }
            if (peek().type == TokenType.RPAREN) next()
            return list
        } else {
            val token = peek()
            val value: Any =
                when (token.type) {
                    TokenType.NUMBER -> token.value.toDoubleOrNull() ?: token.value
                    TokenType.STRING, TokenType.IDENTIFIER -> token.value
                    else -> return null
                }
            next()
            return value
        }
    }
}
