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

package org.edranor.omnix.importer

/**
 * A utility object for parsing CSV (Comma-Separated Values) strings.
 * It handles basic CSV parsing including quote handling and newlines within quotes.
 */
object CsvParser {
    /**
     * Parses a CSV string that contains a header row.
     *
     * @param csvString The raw CSV string to parse.
     * @return A list of maps, where each map represents a row with the header column name as the key.
     */
    fun parseCsvWithHeader(csvString: String): List<Map<String, String>> {
        val lines = splitIntoLinesHandlingQuotes(csvString)
        if (lines.isEmpty()) return emptyList()

        val headers = parseLine(lines[0])
        val result = mutableListOf<Map<String, String>>()

        for (i in 1 until lines.size) {
            val line = lines[i]
            if (line.isBlank()) continue
            val values = parseLine(line)
            val map = mutableMapOf<String, String>()
            for (j in headers.indices) {
                map[headers[j]] = if (j < values.size) values[j] else ""
            }
            result.add(map)
        }
        return result
    }

    @Suppress("ComplexCondition")
    private fun splitIntoLinesHandlingQuotes(csvString: String): List<String> {
        val lines = mutableListOf<String>()
        var inQuotes = false
        val currentLine = StringBuilder()

        for (i in csvString.indices) {
            val c = csvString[i]
            if (c == '"') {
                inQuotes = !inQuotes
            }

            if (!inQuotes && (c == '\n' || c == '\r')) {
                if (c == '\n' || (c == '\r' && i + 1 < csvString.length && csvString[i + 1] != '\n')) {
                    lines.add(currentLine.toString())
                    currentLine.clear()
                }
            } else {
                currentLine.append(c)
            }
        }
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine.toString())
        }
        return lines
    }

    private fun parseLine(line: String): List<String> {
        val values = mutableListOf<String>()
        var inQuotes = false
        val currentValue = StringBuilder()

        var i = 0
        while (i < line.length) {
            val c = line[i]

            if (c == '"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                    currentValue.append('"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            } else if (c == ',' && !inQuotes) {
                values.add(currentValue.toString())
                currentValue.clear()
            } else {
                currentValue.append(c)
            }
            i++
        }
        values.add(currentValue.toString())
        return values
    }
}
