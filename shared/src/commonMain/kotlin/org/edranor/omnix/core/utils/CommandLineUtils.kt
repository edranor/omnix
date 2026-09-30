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

package org.edranor.omnix.core.utils

/**
 * Tokenizes a command line argument string into distinct arguments,
 * respecting single and double quotes and escaped characters.
 *
 * @param args The raw command line arguments string.
 * @return A list of parsed argument tokens.
 */
fun tokenizeCommandLine(args: String): List<String> {
    if (args.isBlank()) return emptyList()

    val tokens = mutableListOf<String>()
    val current = StringBuilder()
    var inDoubleQuote = false
    var inSingleQuote = false
    var inToken = false
    var i = 0

    while (i < args.length) {
        val c = args[i]
        if (c == '\\' && !inSingleQuote) {
            inToken = true
            i = handleEscape(args, i, inDoubleQuote, current)
        } else if (c == '"' && !inSingleQuote) {
            inToken = true
            inDoubleQuote = !inDoubleQuote
            i++
        } else if (c == '\'' && !inDoubleQuote) {
            inToken = true
            inSingleQuote = !inSingleQuote
            i++
        } else if (c.isWhitespace() && !inDoubleQuote && !inSingleQuote) {
            if (inToken) {
                tokens.add(current.toString())
                current.clear()
                inToken = false
            }
            i++
        } else {
            inToken = true
            current.append(c)
            i++
        }
    }

    if (inToken) {
        tokens.add(current.toString())
    }

    return tokens
}

private fun handleEscape(
    args: String,
    index: Int,
    inDoubleQuote: Boolean,
    current: StringBuilder,
): Int {
    if (index + 1 >= args.length) {
        current.append('\\')
        return index + 1
    }
    val next = args[index + 1]
    if (inDoubleQuote && next != '"' && next != '\\') {
        current.append('\\')
        return index + 1
    }
    current.append(next)
    return index + 2
}
