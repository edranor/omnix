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

import kotlin.test.Test
import kotlin.test.assertTrue

class ReportHtmlFormatterTest {
    @Test
    fun `formats CSV into HTML table with sticky headers and zebra rows`() {
        val csv =
            """
            Code,Name,Price,Status
            SG 1,"Penny Black, 1d",£250.00,Owned
            SG 2,"2d Blue",£450.00,Wanted
            """.trimIndent()

        val html = ReportHtmlFormatter.formatCsvToHtml(csv, "Stamp Inventory")

        assertTrue(html.contains("<title>Stamp Inventory</title>"))
        assertTrue(html.contains("<h2>Stamp Inventory</h2>"))
        assertTrue(html.contains("<table>"))
        assertTrue(html.contains("<th>Code</th>"))
        assertTrue(html.contains("<th>Name</th>"))
        assertTrue(html.contains("<td>SG 1</td>"))
        assertTrue(html.contains("<td>Penny Black, 1d</td>"))
        assertTrue(html.contains("<td>£250.00</td>"))
        assertTrue(html.contains("<td>Owned</td>"))
        assertTrue(html.contains("<td>SG 2</td>"))
        assertTrue(html.contains("<td>2d Blue</td>"))
    }

    @Test
    fun `formats empty CSV cleanly`() {
        val html = ReportHtmlFormatter.formatCsvToHtml("")
        assertTrue(html.contains("No data available"))
    }

    @Test
    fun `formats Markdown into rich HTML with headers tables and lists`() {
        val md =
            """
            ---
            report: valuation
            version: 1.0
            ---
            # Valuation Summary
            Here is the **summary** of *rare* stamps:
            
            - Item 1
            - Item 2
            
            | Code | Description | Value |
            | --- | --- | --- |
            | US C3a | Inverted Jenny | $500,000 |
            
            > Special inspection recommended
            
            ```
            RAW DATA DUMP
            ```
            """.trimIndent()

        val html = ReportHtmlFormatter.formatMarkdownToHtml(md, "Valuation Report")

        assertTrue(html.contains("<code>report</code>: valuation"))
        assertTrue(html.contains("<h1>Valuation Summary</h1>"))
        assertTrue(html.contains("<strong>summary</strong>"))
        assertTrue(html.contains("<em>rare</em>"))
        assertTrue(html.contains("<ul>"))
        assertTrue(html.contains("<li>Item 1</li>"))
        assertTrue(html.contains("<div class=\"table-container\"><table>"))
        assertTrue(html.contains("<th style=\"text-align: left;\">Code</th>"))
        assertTrue(html.contains("<td style=\"text-align: left;\">US C3a</td>"))
        assertTrue(html.contains("<blockquote><p>Special inspection recommended</p></blockquote>"))
        assertTrue(html.contains("<pre><code>RAW DATA DUMP\n</code></pre>"))
    }

    @Test
    fun `decodes html entities and strips raw tags in markdown table cells without double escaping`() {
        val md =
            """
            | Code | Status | Progress |
            | :--- | :---: | ---: |
            | SG 1 | <span class="badge badge-missing">&#9675; Missing</span> | 0% |
            | SG 2 | <span class="badge badge-owned">&check; Owned</span> | 100% |
            | SG 3 | &starf; Wanted | 50% |
            """.trimIndent()

        val html = ReportHtmlFormatter.formatMarkdownToHtml(md, "Checklist")

        // Must decode entities cleanly without &amp;#9675;
        assertTrue(html.contains("○ Missing"))
        assertTrue(!html.contains("&#9675;"))
        assertTrue(!html.contains("&amp;#9675;"))
        assertTrue(html.contains("✓ Owned"))
        assertTrue(!html.contains("&check;"))
        assertTrue(html.contains("★ Wanted"))
        assertTrue(!html.contains("&starf;"))
        // Must preserve column alignment
        assertTrue(html.contains("<td style=\"text-align: center;\">○ Missing</td>"))
        assertTrue(html.contains("<td style=\"text-align: right;\">0%</td>"))
    }

    @Test
    fun `formats raw text into pre block with HTML escaping`() {
        val raw = "Line 1 <script>alert('xss')</script> & more\nLine 2"
        val html = ReportHtmlFormatter.formatRawTextToHtml(raw, "Raw View")

        assertTrue(html.contains("&lt;script&gt;alert(&#39;xss&#39;)&lt;/script&gt; &amp; more"))
        assertTrue(html.contains("<pre><code>"))
    }

    @Test
    fun `closes header-only markdown tables cleanly before code fences and at EOF`() {
        val md =
            """
            | Col A | Col B |
            ```
            code line
            ```
            | Tail 1 | Tail 2 |
            """.trimIndent()

        val html = ReportHtmlFormatter.formatMarkdownToHtml(md, "Edge Tables")

        assertTrue(html.contains("<th>Col A</th>"))
        assertTrue(html.contains("<th>Col B</th>"))
        assertTrue(html.contains("<pre><code>code line\n</code></pre>"))
        assertTrue(html.contains("<th>Tail 1</th>"))
        assertTrue(html.contains("<th>Tail 2</th>"))
        assertTrue(html.contains("</tbody></table></div>"))
    }
}
