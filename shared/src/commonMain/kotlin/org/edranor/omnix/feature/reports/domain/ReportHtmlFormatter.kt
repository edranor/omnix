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

package org.edranor.omnix.feature.reports.domain

/**
 * Formats report outputs (CSV, Markdown, Plain Text) into high-fidelity,
 * self-contained HTML documents suitable for in-app web view rendering.
 */
object ReportHtmlFormatter {
    private const val COMMON_CSS = """
        :root {
            color-scheme: light dark;
        }
        body {
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
            margin: 0;
            padding: 20px;
            color: #1f2328;
            background-color: #ffffff;
            line-height: 1.6;
            -webkit-text-size-adjust: 100%;
        }
        @media (prefers-color-scheme: dark) {
            body {
                color: #e6edf3;
                background-color: #0d1117;
            }
            th {
                background-color: #161b22 !important;
                border-color: #30363d !important;
            }
            td {
                border-color: #30363d !important;
            }
            tr:nth-child(even) {
                background-color: #161b22 !important;
            }
            tr:hover {
                background-color: #1f242c !important;
            }
            pre, code {
                background-color: #161b22 !important;
                color: #e6edf3 !important;
                border-color: #30363d !important;
            }
            blockquote {
                border-left-color: #388bfd !important;
                color: #8b949e !important;
            }
            hr {
                border-color: #30363d !important;
            }
            .metadata-card {
                background-color: #161b22 !important;
                border-color: #30363d !important;
            }
        }
        .table-container {
            width: 100%;
            overflow-x: auto;
            margin: 16px 0;
            -webkit-overflow-scrolling: touch;
        }
        table {
            border-collapse: collapse;
            width: 100%;
            min-width: 650px;
            margin: 0;
            font-size: 13.5px;
            table-layout: auto;
        }
        th, td {
            border: 1px solid #d0d7de;
            padding: 10px 14px;
            text-align: left;
            vertical-align: top;
            white-space: normal;
            word-break: normal;
            overflow-wrap: break-word;
        }
        th {
            background-color: #f6f8fa;
            font-weight: 600;
            position: sticky;
            top: 0;
            z-index: 1;
            white-space: nowrap;
        }
        tr:nth-child(even) {
            background-color: #fbfcfd;
        }
        tr:hover {
            background-color: #f0f4f8;
        }
        pre {
            font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, "Liberation Mono", monospace;
            font-size: 12.5px;
            padding: 14px;
            background-color: #f6f8fa;
            border: 1px solid #d0d7de;
            border-radius: 6px;
            overflow-x: auto;
            white-space: pre-wrap;
            word-break: break-all;
            line-height: 1.45;
        }
        code {
            font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, "Liberation Mono", monospace;
            font-size: 12.5px;
            background-color: rgba(175, 184, 193, 0.2);
            padding: 2px 5px;
            border-radius: 4px;
        }
        pre code {
            background-color: transparent;
            padding: 0;
            border-radius: 0;
        }
        h1, h2, h3, h4, h5, h6 {
            margin-top: 24px;
            margin-bottom: 12px;
            font-weight: 600;
            line-height: 1.25;
        }
        h1 { font-size: 24px; border-bottom: 1px solid #d0d7de; padding-bottom: 8px; }
        h2 { font-size: 20px; border-bottom: 1px solid #d0d7de; padding-bottom: 6px; }
        h3 { font-size: 16px; }
        p { margin-top: 0; margin-bottom: 14px; }
        ul, ol { padding-left: 24px; margin-top: 0; margin-bottom: 14px; }
        li { margin-bottom: 4px; }
        blockquote {
            margin: 14px 0;
            padding: 0 16px;
            color: #57606a;
            border-left: 4px solid #0969da;
        }
        hr {
            height: 1px;
            background-color: #d0d7de;
            border: 0;
            margin: 20px 0;
        }
        .metadata-card {
            border: 1px solid #d0d7de;
            border-radius: 6px;
            background-color: #f6f8fa;
            padding: 10px 14px;
            margin-bottom: 16px;
            font-size: 12.5px;
        }
    """

    /**
     * Formats raw CSV text into a styled HTML table.
     */
    fun formatCsvToHtml(
        csvText: String,
        title: String? = null,
    ): String {
        val cleanCsv = csvText.replace("\uFEFF", "").trim()
        if (cleanCsv.isEmpty()) {
            return wrapInHtml("Empty CSV", "<i>No data available</i>")
        }

        val parsedRows = parseCsvRows(cleanCsv)
        if (parsedRows.isEmpty()) {
            return wrapInHtml(title ?: "CSV Report", "<i>No records</i>")
        }

        val sb = StringBuilder()
        if (!title.isNullOrBlank()) {
            sb.append("<h2>").append(escapeHtml(title)).append("</h2>\n")
        }

        sb.append("<div class=\"table-container\">\n")
        sb.append("<table>\n")

        val headerRow = parsedRows.first()
        sb.append("<thead><tr>\n")
        for (col in headerRow) {
            sb.append("  <th>").append(escapeHtml(col)).append("</th>\n")
        }
        sb.append("</tr></thead>\n")

        sb.append("<tbody>\n")
        for (i in 1 until parsedRows.size) {
            val row = parsedRows[i]
            if (row.all { it.isBlank() }) continue
            sb.append("<tr>\n")
            for (cellIdx in headerRow.indices) {
                val cellValue = row.getOrElse(cellIdx) { "" }
                sb.append("  <td>").append(escapeHtml(cellValue)).append("</td>\n")
            }
            sb.append("</tr>\n")
        }
        sb.append("</tbody>\n")
        sb.append("</table>\n")
        sb.append("</div>\n")

        return wrapInHtml(title ?: "CSV Report", sb.toString())
    }

    /**
     * Formats Markdown text into rich, styled HTML.
     */
    fun formatMarkdownToHtml(
        markdownText: String,
        title: String? = null,
    ): String {
        val cleanMd = markdownText.replace("\uFEFF", "")
        val lines = cleanMd.lines()
        val sb = StringBuilder()

        var inCodeBlock = false
        var inList = false
        var inTable = false
        var tableAlignments = listOf<String>()
        var pendingHeaderCells: List<String>? = null
        var inFrontmatter = false
        val frontmatterLines = mutableListOf<String>()
        var lineIdx = 0

        while (lineIdx < lines.size) {
            val rawLine = lines[lineIdx]
            val line = rawLine.trimEnd()
            val trimmed = line.trim()

            // Check frontmatter
            if (lineIdx == 0 && trimmed == "---") {
                inFrontmatter = true
                lineIdx++
                continue
            }
            if (inFrontmatter) {
                if (trimmed == "---") {
                    inFrontmatter = false
                    if (frontmatterLines.isNotEmpty()) {
                        sb.append("<div class=\"metadata-card\">\n")
                        sb.append("<strong>Document Metadata</strong><br/>\n")
                        for (fLine in frontmatterLines) {
                            val colonIdx = fLine.indexOf(':')
                            if (colonIdx > 0) {
                                val key = escapeHtml(fLine.substring(0, colonIdx).trim())
                                val value = escapeHtml(fLine.substring(colonIdx + 1).trim().removeSurrounding("\""))
                                sb.append("<code>$key</code>: $value<br/>\n")
                            } else if (fLine.isNotBlank()) {
                                sb.append(escapeHtml(fLine)).append("<br/>\n")
                            }
                        }
                        sb.append("</div>\n")
                    }
                } else {
                    frontmatterLines.add(line)
                }
                lineIdx++
                continue
            }

            // Check code block fences
            if (trimmed.startsWith("```")) {
                if (inCodeBlock) {
                    sb.append("</code></pre>\n")
                    inCodeBlock = false
                } else {
                    if (inList) {
                        sb.append("</ul>\n")
                        inList = false
                    }
                    if (inTable) {
                        if (pendingHeaderCells != null) {
                            sb.append("<div class=\"table-container\"><table>\n<thead><tr>\n")
                            for (c in pendingHeaderCells!!) {
                                sb.append("  <th>").append(renderInlineMarkdown(c)).append("</th>\n")
                            }
                            sb.append("</tr></thead><tbody>\n")
                            pendingHeaderCells = null
                        }
                        sb.append("</tbody></table></div>\n")
                        inTable = false
                        tableAlignments = emptyList()
                    }
                    sb.append("<pre><code>")
                    inCodeBlock = true
                }
                lineIdx++
                continue
            }

            if (inCodeBlock) {
                sb.append(escapeHtml(rawLine)).append("\n")
                lineIdx++
                continue
            }

            // Check table rows
            if (trimmed.startsWith("|") && trimmed.endsWith("|")) {
                if (inList) {
                    sb.append("</ul>\n")
                    inList = false
                }
                val cells = trimmed.trim('|').split('|').map { it.trim() }

                // Check divider row
                val isDivider = cells.all { it.all { ch -> ch == '-' || ch == ':' || ch == ' ' } }
                if (isDivider) {
                    tableAlignments =
                        cells.map { cell ->
                            val trimmedCell = cell.trim()
                            val starts = trimmedCell.startsWith(":")
                            val ends = trimmedCell.endsWith(":")
                            when {
                                starts && ends -> "center"
                                ends -> "right"
                                else -> "left"
                            }
                        }
                    lineIdx++
                    continue
                }

                if (!inTable) {
                    inTable = true
                    tableAlignments = emptyList()
                    pendingHeaderCells = cells
                } else {
                    if (pendingHeaderCells != null) {
                        sb.append("<div class=\"table-container\"><table>\n")
                        sb.append("<thead><tr>\n")
                        for ((idx, c) in pendingHeaderCells!!.withIndex()) {
                            val align = tableAlignments.getOrNull(idx) ?: "left"
                            sb.append("  <th style=\"text-align: $align;\">").append(renderInlineMarkdown(c)).append("</th>\n")
                        }
                        sb.append("</tr></thead><tbody>\n")
                        pendingHeaderCells = null
                    }
                    sb.append("<tr>\n")
                    for ((idx, c) in cells.withIndex()) {
                        val align = tableAlignments.getOrNull(idx) ?: "left"
                        sb.append("  <td style=\"text-align: $align;\">").append(renderInlineMarkdown(c)).append("</td>\n")
                    }
                    sb.append("</tr>\n")
                }
                lineIdx++
                continue
            } else if (inTable) {
                if (pendingHeaderCells != null) {
                    sb.append("<div class=\"table-container\"><table>\n<thead><tr>\n")
                    for (c in pendingHeaderCells!!) {
                        sb.append("  <th>").append(renderInlineMarkdown(c)).append("</th>\n")
                    }
                    sb.append("</tr></thead><tbody>\n")
                    pendingHeaderCells = null
                }
                sb.append("</tbody></table></div>\n")
                inTable = false
                tableAlignments = emptyList()
            }

            // Check list items
            if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
                if (!inList) {
                    inList = true
                    sb.append("<ul>\n")
                }
                val content = trimmed.substring(2).trim()
                sb.append("  <li>").append(renderInlineMarkdown(content)).append("</li>\n")
                lineIdx++
                continue
            } else if (inList) {
                sb.append("</ul>\n")
                inList = false
            }

            // Blank line
            if (trimmed.isEmpty()) {
                lineIdx++
                continue
            }

            // Headings
            if (trimmed.startsWith("#")) {
                val hashCount = trimmed.takeWhile { it == '#' }.length
                if (hashCount in 1..6 && trimmed.length > hashCount && trimmed[hashCount] == ' ') {
                    val hText = trimmed.substring(hashCount + 1).trim()
                    sb.append("<h$hashCount>").append(renderInlineMarkdown(hText)).append("</h$hashCount>\n")
                    lineIdx++
                    continue
                }
            }

            // Horizontal rules
            if (trimmed == "---" || trimmed == "***" || trimmed == "___") {
                sb.append("<hr/>\n")
                lineIdx++
                continue
            }

            // Blockquotes
            if (trimmed.startsWith(">")) {
                val bText = trimmed.removePrefix(">").trim()
                sb.append("<blockquote><p>").append(renderInlineMarkdown(bText)).append("</p></blockquote>\n")
                lineIdx++
                continue
            }

            // Regular paragraph
            sb.append("<p>").append(renderInlineMarkdown(trimmed)).append("</p>\n")
            lineIdx++
        }

        if (inCodeBlock) sb.append("</code></pre>\n")
        if (inList) sb.append("</ul>\n")
        if (inTable) {
            if (pendingHeaderCells != null) {
                sb.append("<div class=\"table-container\"><table>\n<thead><tr>\n")
                for (c in pendingHeaderCells!!) {
                    sb.append("  <th>").append(renderInlineMarkdown(c)).append("</th>\n")
                }
                sb.append("</tr></thead><tbody>\n")
            }
            sb.append("</tbody></table></div>\n")
        }

        return wrapInHtml(title ?: "Markdown Report", sb.toString())
    }

    /**
     * Formats raw text inside a styled monospace `<pre>` block.
     */
    fun formatRawTextToHtml(
        rawText: String,
        title: String? = null,
    ): String {
        val clean = rawText.replace("\uFEFF", "")
        val content = "<pre><code>${escapeHtml(clean)}</code></pre>"
        return wrapInHtml(title ?: "Raw Report", content)
    }

    private fun wrapInHtml(
        pageTitle: String,
        bodyHtml: String,
    ): String =
        """<!DOCTYPE html>
<html>
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>${escapeHtml(pageTitle)}</title>
    <style>$COMMON_CSS</style>
</head>
<body>
$bodyHtml
</body>
</html>"""

    private fun renderInlineMarkdown(text: String): String {
        // Strip HTML tags if any (e.g. <span class="badge ...">)
        var decoded = Regex("<[^>]*>").replace(text, "")
        // Pre-decode HTML entities so they aren't double-escaped into e.g. &amp;#9675;
        decoded =
            decoded
                .replace("&#9675;", "○")
                .replace("&check;", "✓")
                .replace("&starf;", "★")
                .replace("&nbsp;", " ")
                .replace("&bull;", "•")
                .replace("&mdash;", "—")
                .replace("&ndash;", "–")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
                .replace("&#39;", "'")
                .replace("&amp;", "&")
        decoded =
            Regex("&#(\\d+);").replace(decoded) { match ->
                val code = match.groupValues[1].toIntOrNull()
                if (code != null && code in 32..65535) code.toChar().toString() else match.value
            }

        var result = escapeHtml(decoded)
        // Inline code `code`
        result = result.replace(Regex("`([^`]+)`")) { "<code>${it.groupValues[1]}</code>" }
        // Bold **text**
        result = result.replace(Regex("\\*\\*([^*]+)\\*\\*")) { "<strong>${it.groupValues[1]}</strong>" }
        // Italic *text*
        result = result.replace(Regex("(?<!\\*)\\*([^*]+)\\*(?!\\*)")) { "<em>${it.groupValues[1]}</em>" }
        // Links [text](url)
        result = result.replace(Regex("\\[([^\\]]+)\\]\\(([^)]+)\\)")) { "<a href=\"${it.groupValues[2]}\">${it.groupValues[1]}</a>" }
        return result
    }

    private fun parseCsvRows(csv: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var insideQuotes = false
        var i = 0

        while (i < csv.length) {
            val c = csv[i]
            when (c) {
                '"' -> {
                    if (insideQuotes && i + 1 < csv.length && csv[i + 1] == '"') {
                        currentField.append('"')
                        i++ // Skip escaped quote
                    } else {
                        insideQuotes = !insideQuotes
                    }
                }
                ',' -> {
                    if (insideQuotes) {
                        currentField.append(c)
                    } else {
                        currentRow.add(currentField.toString().trim())
                        currentField.clear()
                    }
                }
                '\n', '\r' -> {
                    if (insideQuotes) {
                        currentField.append(c)
                    } else {
                        if (c == '\r' && i + 1 < csv.length && csv[i + 1] == '\n') {
                            i++ // Skip \n in CRLF
                        }
                        currentRow.add(currentField.toString().trim())
                        currentField.clear()
                        if (currentRow.isNotEmpty() && currentRow.any { it.isNotEmpty() }) {
                            rows.add(currentRow)
                        }
                        currentRow = mutableListOf()
                    }
                }
                else -> currentField.append(c)
            }
            i++
        }

        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString().trim())
            if (currentRow.any { it.isNotEmpty() }) {
                rows.add(currentRow)
            }
        }

        return rows
    }

    fun escapeHtml(str: String): String =
        str.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
}
