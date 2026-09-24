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

package org.edranor.omnix.feature.reports.data

import org.edranor.omnix.feature.reports.domain.ReportDefinitionModel
import org.edranor.omnix.feature.reports.domain.ReportExecutionMode
import org.edranor.omnix.feature.reports.domain.ReportOutputFormat
import org.edranor.omnix.feature.reports.domain.ReportType

/**
 * Pre-seeded built-in system reports and static web publishing templates.
 */
@Suppress("LargeClass")
object BuiltInReports {
    /**
     * Self-contained instant single-file web showcase with embedded styling, client-side search, and lightbox.
     */
    val WEB_SHOWCASE_HTML =
        ReportDefinitionModel(
            id = "sys_rep_web_showcase",
            name = "Self-Contained Web Showcase",
            description = "Instant zero-dependency standalone static website with responsive gallery, client-side live search, and lightbox modal.",
            reportType = ReportType.CATALOG,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            isSystem = true,
            isFavorite = true,
            sortOrder = 1L,
            templateContent =
                """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>{{ report.name }} - Collection Showcase</title>
                    <style>
                        :root {
                            --bg-color: #0d1117;
                            --surface-color: #161b22;
                            --surface-hover: #21262d;
                            --border-color: #30363d;
                            --text-primary: #f0f6fc;
                            --text-secondary: #8b949e;
                            --accent-color: #58a6ff;
                            --badge-bg: #1f6feb26;
                            --badge-text: #58a6ff;
                            --card-radius: 12px;
                        }
                        @media (prefers-color-scheme: light) {
                            :root {
                                --bg-color: #f6f8fa;
                                --surface-color: #ffffff;
                                --surface-hover: #f3f4f6;
                                --border-color: #d0d7de;
                                --text-primary: #1f2328;
                                --text-secondary: #656d76;
                                --accent-color: #0969da;
                                --badge-bg: #ddf4ff;
                                --badge-text: #0969da;
                            }
                        }
                        * { box-sizing: border-box; margin: 0; padding: 0; }
                        body {
                            font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif;
                            background-color: var(--bg-color);
                            color: var(--text-primary);
                            padding: 24px;
                            line-height: 1.5;
                        }
                        .container { max-width: 1280px; margin: 0 auto; }
                        header {
                            margin-bottom: 32px;
                            border-bottom: 1px solid var(--border-color);
                            padding-bottom: 24px;
                        }
                        .header-title { font-size: 2rem; font-weight: 700; margin-bottom: 8px; }
                        .header-subtitle { color: var(--text-secondary); font-size: 0.95rem; }
                        .stats-bar {
                            display: flex;
                            gap: 20px;
                            margin-top: 16px;
                            flex-wrap: wrap;
                        }
                        .stat-pill {
                            background-color: var(--surface-color);
                            border: 1px solid var(--border-color);
                            padding: 6px 14px;
                            border-radius: 20px;
                            font-size: 0.85rem;
                            color: var(--text-secondary);
                        }
                        .stat-pill strong { color: var(--text-primary); }
                        .controls {
                            display: flex;
                            gap: 16px;
                            margin-bottom: 28px;
                            flex-wrap: wrap;
                            align-items: center;
                        }
                        .search-box {
                            flex: 1;
                            min-width: 260px;
                            padding: 10px 16px;
                            border-radius: 8px;
                            border: 1px solid var(--border-color);
                            background-color: var(--surface-color);
                            color: var(--text-primary);
                            font-size: 0.95rem;
                            outline: none;
                            transition: border-color 0.2s;
                        }
                        .search-box:focus { border-color: var(--accent-color); }
                        .grid {
                            display: grid;
                            grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
                            gap: 20px;
                        }
                        .card {
                            background-color: var(--surface-color);
                            border: 1px solid var(--border-color);
                            border-radius: var(--card-radius);
                            overflow: hidden;
                            display: flex;
                            flex-direction: column;
                            cursor: pointer;
                            transition: transform 0.2s, box-shadow 0.2s, border-color 0.2s;
                        }
                        .card:hover {
                            transform: translateY(-3px);
                            border-color: var(--accent-color);
                            box-shadow: 0 8px 24px rgba(0,0,0,0.15);
                        }
                        .card-img-wrap {
                            width: 100%;
                            height: 200px;
                            background-color: var(--bg-color);
                            display: flex;
                            align-items: center;
                            justify-content: center;
                            overflow: hidden;
                        }
                        .card-img {
                            max-width: 90%;
                            max-height: 90%;
                            object-fit: contain;
                            border-radius: 4px;
                        }
                        .card-body {
                            padding: 16px;
                            display: flex;
                            flex-direction: column;
                            flex: 1;
                        }
                        .card-title {
                            font-size: 1.05rem;
                            font-weight: 600;
                            margin-bottom: 6px;
                            color: var(--text-primary);
                        }
                        .card-meta {
                            font-size: 0.85rem;
                            color: var(--text-secondary);
                            margin-bottom: 8px;
                        }
                        .card-tags {
                            margin-top: auto;
                            display: flex;
                            gap: 6px;
                            flex-wrap: wrap;
                        }
                        .tag {
                            background-color: var(--badge-bg);
                            color: var(--badge-text);
                            padding: 2px 8px;
                            border-radius: 4px;
                            font-size: 0.75rem;
                            font-weight: 500;
                        }
                        .modal {
                            display: none;
                            position: fixed;
                            z-index: 1000;
                            left: 0; top: 0; width: 100%; height: 100%;
                            background-color: rgba(0,0,0,0.85);
                            align-items: center;
                            justify-content: center;
                            padding: 20px;
                        }
                        .modal.active { display: flex; }
                        .modal-content {
                            background-color: var(--surface-color);
                            border: 1px solid var(--border-color);
                            border-radius: var(--card-radius);
                            max-width: 600px;
                            width: 100%;
                            padding: 24px;
                            position: relative;
                            max-height: 90vh;
                            overflow-y: auto;
                        }
                        .close-btn {
                            position: absolute;
                            top: 16px; right: 16px;
                            font-size: 1.5rem;
                            cursor: pointer;
                            color: var(--text-secondary);
                            border: none;
                            background: none;
                        }
                        .close-btn:hover { color: var(--text-primary); }
                        .modal-img {
                            max-width: 100%;
                            max-height: 420px;
                            object-fit: contain;
                            border-radius: 8px;
                            margin-bottom: 16px;
                            display: none;
                            margin-left: auto;
                            margin-right: auto;
                        }
                    </style>
                </head>
                <body>
                <div class="container">
                    <header>
                        <h1 class="header-title">{{ report.name }}</h1>
                        <p class="header-subtitle">Generated on {{ report.generatedAt }}</p>
                        <div class="stats-bar">
                            <span class="stat-pill">Total Items: <strong>{{ summary.totalItems }}</strong></span>
                            <span class="stat-pill">Total Quantity: <strong>{{ summary.totalQuantity }}</strong></span>
                            <span class="stat-pill">Owned: <strong>{{ summary.ownedCount }}</strong></span>
                            {% if summary.wantedCount > 0 %}
                            <span class="stat-pill">Wanted: <strong>{{ summary.wantedCount }}</strong></span>
                            {% endif %}
                            {% if not parameters.redact_financials and summary.totalCurrentValue > 0 %}
                            <span class="stat-pill">Valuation: <strong>{{ currency.symbol }}{{ summary.totalCurrentValue }}</strong></span>
                            {% endif %}
                        </div>
                    </header>

                    <div class="controls">
                        <input type="text" id="searchInput" class="search-box" placeholder="Search collection by title, catalog code, country, year..." oninput="filterItems()">
                    </div>

                    <div class="grid" id="itemsGrid">
                        {% for item in items %}
                        <div class="card" data-title="{{ item.title | lower }}" data-code="{{ item.catalogCode | lower }}" data-country="{{ item.countryName | lower }}" data-year="{{ item.issueYear }}" data-display-title="{{ item.title | escape }}" data-display-code="{{ item.catalogCode | escape }}" data-display-country="{{ item.countryName | escape }}" data-display-year="{{ item.issueYear }}" data-condition="{{ item.conditionName | escape }}" data-status="{{ item.status }}" data-image="{{ item.imagePath }}" onclick="openModalFromCard(this)">
                            <div class="card-img-wrap">
                                {% if item.imagePath %}
                                <img src="{{ item.imagePath }}" alt="{{ item.title }}" class="card-img" loading="lazy">
                                {% else %}
                                <div style="color: var(--text-secondary); font-size: 0.85rem;">No Image</div>
                                {% endif %}
                            </div>
                            <div class="card-body">
                                <h3 class="card-title">{{ item.title }}</h3>
                                <div class="card-meta">{{ item.countryName }}{% if item.issueYear %} ({{ item.issueYear }}){% endif %}</div>
                                <div class="card-tags">
                                    {% if item.catalogCode %}<span class="tag">{{ item.catalogCode }}</span>{% endif %}
                                    {% if item.conditionCode %}<span class="tag">{{ item.conditionCode }}</span>{% endif %}
                                    <span class="tag">{{ item.status }}</span>
                                </div>
                            </div>
                        </div>
                        {% endfor %}
                    </div>
                </div>

                <div id="itemModal" class="modal" onclick="closeModalOnBackdrop(event)">
                    <div class="modal-content">
                        <button class="close-btn" onclick="closeModal()">&times;</button>
                        <img id="modalImage" class="modal-img" alt="Collectible Photo">
                        <h2 id="modalTitle" style="margin-bottom: 12px;"></h2>
                        <p id="modalMeta" style="color: var(--text-secondary); margin-bottom: 16px;"></p>
                        <div id="modalDetails"></div>
                    </div>
                </div>

                <script>
                    function filterItems() {
                        const query = document.getElementById('searchInput').value.toLowerCase().trim();
                        const cards = document.querySelectorAll('#itemsGrid .card');
                        cards.forEach(card => {
                            const title = card.getAttribute('data-title') || '';
                            const code = card.getAttribute('data-code') || '';
                            const country = card.getAttribute('data-country') || '';
                            const year = card.getAttribute('data-year') || '';
                            const match = title.includes(query) || code.includes(query) || country.includes(query) || year.includes(query);
                            card.style.display = match ? 'flex' : 'none';
                        });
                    }

                    function openModalFromCard(card) {
                        const title = card.getAttribute('data-display-title') || '';
                        const code = card.getAttribute('data-display-code') || '';
                        const country = card.getAttribute('data-display-country') || '';
                        const year = card.getAttribute('data-display-year') || '';
                        const condition = card.getAttribute('data-condition') || '';
                        const status = card.getAttribute('data-status') || '';
                        const img = card.getAttribute('data-image') || '';

                        const imgElem = document.getElementById('modalImage');
                        if (img) {
                            imgElem.src = img;
                            imgElem.style.display = 'block';
                        } else {
                            imgElem.style.display = 'none';
                        }

                        document.getElementById('modalTitle').textContent = title;
                        document.getElementById('modalMeta').textContent = [country, year].filter(Boolean).join(' • ');
                        const detailsHtml = `
                            <p><strong>Catalog Code:</strong> ` + (code || 'N/A') + `</p>
                            <p><strong>Condition:</strong> ` + (condition || 'N/A') + `</p>
                            <p><strong>Status:</strong> ` + status + `</p>
                        `;
                        document.getElementById('modalDetails').innerHTML = detailsHtml;
                        document.getElementById('itemModal').classList.add('active');
                    }

                    function closeModal() {
                        document.getElementById('itemModal').classList.remove('active');
                    }

                    function closeModalOnBackdrop(e) {
                        if (e.target.id === 'itemModal') closeModal();
                    }
                </script>
                </body>
                </html>
                """.trimIndent(),
        )

    /**
     * Astro and Hugo static site generator bundle markdown template.
     */
    val ASTRO_WEB_BUNDLE_MD =
        ReportDefinitionModel(
            id = "sys_rep_astro_bundle",
            name = "Astro / Hugo Static Site Bundle",
            description = "Directory bundle exporting Markdown files with YAML frontmatter and image assets for modern static site generators.",
            reportType = ReportType.CATALOG,
            executionMode = ReportExecutionMode.DIRECTORY_BUNDLE,
            outputFormat = ReportOutputFormat.MARKDOWN,
            isSystem = true,
            isFavorite = true,
            sortOrder = 2L,
            templateContent =
                """
                ---
                id: "{{ item.id }}"
                title: "{{ item.title | replace({'"': '\"'}) }}"
                catalog_code: "{{ item.catalogCode }}"
                category: "{{ item.categoryName }}"
                country: "{{ item.countryName }}"
                {% if item.issueYear is not empty %}
                issue_year: {{ item.issueYear }}
                {% endif %}
                status: "{{ item.status }}"
                condition_name: "{{ item.conditionName }}"
                condition_code: "{{ item.conditionCode }}"
                quantity: {{ item.quantity }}
                {% if item.imagePath is not empty %}
                image: "{{ item.imagePath }}"
                {% endif %}
                {% if not parameters.redact_financials and item.currentValue is not null %}
                current_value: {{ item.currentValue }}
                {% endif %}
                {% if not parameters.redact_financials and item.purchasePrice is not null %}
                purchase_price: {{ item.purchasePrice }}
                {% endif %}
                ---

                # {{ item.title }}

                - **Catalog Reference**: {{ item.catalogCode }}
                - **Country / Issuer**: {{ item.countryName }}
                - **Year of Issue**: {{ item.issueYear }}
                - **Condition**: {{ item.conditionName }} ({{ item.conditionCode }})
                - **Status**: {{ item.status }}
                {% if not parameters.redact_locations and item.locationName is not empty %}
                - **Location**: {{ item.locationName }}
                {% endif %}

                {% if item.details is not empty %}
                ## Specifications & Details
                {% for entry in item.details %}
                - **{{ entry.key }}**: {{ entry.value }}
                {% endfor %}
                {% endif %}
                """.trimIndent(),
        )

    /**
     * Portfolio valuation and insurance appraisal schedule printable HTML report.
     */
    val VALUATION_INSURANCE_HTML =
        ReportDefinitionModel(
            id = "sys_rep_valuation_insurance",
            name = "Portfolio Valuation & Insurance Schedule",
            description = "Comprehensive valuation schedule formatted for insurance appraisal, print-ready with totals and replacement values.",
            reportType = ReportType.VALUATION,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            isSystem = true,
            sortOrder = 3L,
            templateContent =
                """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <title>Portfolio Valuation & Insurance Schedule</title>
                    <style>
                        body { font-family: 'Helvetica Neue', Arial, sans-serif; margin: 40px; color: #222; }
                        h1 { font-size: 24px; margin-bottom: 4px; }
                        .meta { color: #666; font-size: 13px; margin-bottom: 24px; }
                        .kpi-row { display: flex; gap: 24px; margin-bottom: 28px; }
                        .kpi-card { border: 1px solid #ddd; border-radius: 8px; padding: 14px 20px; background: #fafafa; }
                        .kpi-val { font-size: 20px; font-weight: bold; color: #111; }
                        .kpi-lbl { font-size: 12px; color: #666; text-transform: uppercase; margin-top: 4px; }
                        table { width: 100%; border-collapse: collapse; font-size: 13px; }
                        th { text-align: left; padding: 10px; border-bottom: 2px solid #ccc; background: #f5f5f5; font-weight: 600; }
                        td { padding: 8px 10px; border-bottom: 1px solid #eee; }
                        .num { text-align: right; }
                        tfoot tr td { font-weight: bold; border-top: 2px solid #333; padding-top: 10px; }
                        @media print {
                            body { margin: 1.5cm; }
                            .kpi-card { background: none; }
                        }
                    </style>
                </head>
                <body>
                    <h1>Portfolio Valuation & Insurance Schedule</h1>
                    <div class="meta">Generated: {{ report.generatedAt }} | Base Currency: {{ currency.code }}</div>

                    <div class="kpi-row">
                        <div class="kpi-card">
                            <div class="kpi-val">{{ summary.totalItems }}</div>
                            <div class="kpi-lbl">Total Items</div>
                        </div>
                        <div class="kpi-card">
                            <div class="kpi-val">{{ summary.totalQuantity }}</div>
                            <div class="kpi-lbl">Total Quantity</div>
                        </div>
                        <div class="kpi-card">
                            <div class="kpi-val">{{ currency.symbol }}{{ summary.totalPurchaseCost }}</div>
                            <div class="kpi-lbl">Total Cost Basis</div>
                        </div>
                        <div class="kpi-card">
                            <div class="kpi-val">{{ currency.symbol }}{{ summary.totalCurrentValue }}</div>
                            <div class="kpi-lbl">Total Insured Value</div>
                        </div>
                    </div>

                    <table>
                        <thead>
                            <tr>
                                <th>Catalog Code</th>
                                <th>Item Title</th>
                                <th>Country</th>
                                <th>Year</th>
                                <th>Condition</th>
                                <th class="num">Qty</th>
                                <th class="num">Cost ({{ currency.code }})</th>
                                <th class="num">Valuation ({{ currency.code }})</th>
                            </tr>
                        </thead>
                        <tbody>
                            {% for item in items %}
                            <tr>
                                <td>{{ item.catalogCode }}</td>
                                <td>{{ item.title }}</td>
                                <td>{{ item.countryName }}</td>
                                <td>{{ item.issueYear }}</td>
                                <td>{{ item.conditionName }}</td>
                                <td class="num">{{ item.quantity }}</td>
                                <td class="num">{{ item.purchasePrice }}</td>
                                <td class="num">{{ item.currentValue }}</td>
                            </tr>
                            {% endfor %}
                        </tbody>
                        <tfoot>
                            <tr>
                                <td colspan="5">Grand Totals</td>
                                <td class="num">{{ summary.totalQuantity }}</td>
                                <td class="num">{{ currency.symbol }}{{ summary.totalPurchaseCost }}</td>
                                <td class="num">{{ currency.symbol }}{{ summary.totalCurrentValue }}</td>
                            </tr>
                        </tfoot>
                    </table>
                </body>
                </html>
                """.trimIndent(),
        )

    /**
     * Location and inventory audit checklist printable HTML report.
     */
    val LOCATION_AUDIT_HTML =
        ReportDefinitionModel(
            id = "sys_rep_location_audit",
            name = "Location & Inventory Audit Checklist",
            description = "Physical inventory audit checklist grouped by storage box, binder, and tray with verification checkboxes.",
            reportType = ReportType.INVENTORY,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            isSystem = true,
            sortOrder = 4L,
            templateContent =
                """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <title>Location & Inventory Audit Checklist</title>
                    <style>
                        body { font-family: Arial, sans-serif; margin: 30px; font-size: 13px; color: #111; }
                        h1 { font-size: 22px; margin-bottom: 6px; }
                        .meta { color: #555; margin-bottom: 20px; }
                        table { width: 100%; border-collapse: collapse; margin-top: 10px; }
                        th, td { border: 1px solid #bbb; padding: 6px 10px; text-align: left; }
                        th { background-color: #eee; font-weight: bold; }
                        .chk { width: 40px; text-align: center; }
                        .qty { width: 50px; text-align: right; }
                    </style>
                </head>
                <body>
                    <h1>Location & Inventory Audit Checklist</h1>
                    <div class="meta">Audit Date: {{ report.generatedAt }} | Total Records: {{ summary.totalItems }}</div>

                    <table>
                        <thead>
                            <tr>
                                <th class="chk">[ &check; ]</th>
                                <th>Storage Location</th>
                                <th>Catalog Code</th>
                                <th>Title</th>
                                <th>Condition</th>
                                <th class="qty">Qty</th>
                                <th>Audit Notes</th>
                            </tr>
                        </thead>
                        <tbody>
                            {% for item in items %}
                            <tr>
                                <td class="chk">[&nbsp;&nbsp;&nbsp;]</td>
                                <td>{% if item.locationName is not empty %}{{ item.locationName }}{% else %}Unassigned{% endif %}</td>
                                <td>{{ item.catalogCode }}</td>
                                <td>{{ item.title }}</td>
                                <td>{{ item.conditionName }}</td>
                                <td class="qty">{{ item.quantity }}</td>
                                <td></td>
                            </tr>
                            {% endfor %}
                        </tbody>
                    </table>
                </body>
                </html>
                """.trimIndent(),
        )

    /**
     * Want list and target acquisitions printable HTML report.
     */
    val WANTLIST_HTML =
        ReportDefinitionModel(
            id = "sys_rep_wantlist",
            name = "Want List / Acquisition Targets",
            description = "Missing items and acquisition wishlist with target conditions and reference catalog codes.",
            reportType = ReportType.WANTLIST,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            queryOverride = "status = WANTED",
            isSystem = true,
            sortOrder = 5L,
            templateContent =
                """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <title>Want List / Acquisition Targets</title>
                    <style>
                        body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; margin: 36px; color: #222; }
                        h1 { font-size: 24px; margin-bottom: 6px; }
                        .meta { color: #666; font-size: 13px; margin-bottom: 24px; }
                        table { width: 100%; border-collapse: collapse; font-size: 13px; }
                        th { text-align: left; padding: 10px; border-bottom: 2px solid #333; background: #f8f9fa; }
                        td { padding: 9px 10px; border-bottom: 1px solid #ddd; }
                        .tag { background: #e7f5ff; color: #1971c2; padding: 2px 6px; border-radius: 4px; font-size: 12px; }
                    </style>
                </head>
                <body>
                    <h1>Want List / Acquisition Targets</h1>
                    <div class="meta">Generated: {{ report.generatedAt }} | Target Items: {{ summary.wantedCount > 0 ? summary.wantedCount : summary.totalItems }}</div>

                    <table>
                        <thead>
                            <tr>
                                <th>Catalog Code</th>
                                <th>Target Item</th>
                                <th>Country</th>
                                <th>Year</th>
                                <th>Target Condition</th>
                                <th>Status</th>
                            </tr>
                        </thead>
                        <tbody>
                            {% for item in items %}
                            {% if item.status == 'WANTED' or report.type != 'WANTLIST' %}
                            <tr>
                                <td><strong>{{ item.catalogCode }}</strong></td>
                                <td>{{ item.title }}</td>
                                <td>{{ item.countryName }}</td>
                                <td>{{ item.issueYear }}</td>
                                <td>{{ item.conditionName }}</td>
                                <td><span class="tag">{{ item.status }}</span></td>
                            </tr>
                            {% endif %}
                            {% endfor %}
                        </tbody>
                    </table>
                </body>
                </html>
                """.trimIndent(),
        )

    /**
     * Financial performance and gain/loss ROI HTML report.
     */
    val FINANCIAL_PERFORMANCE_HTML =
        ReportDefinitionModel(
            id = "sys_rep_financial_performance",
            name = "Financial Performance & Gain/Loss Summary",
            description = "Detailed ROI analysis showing cost basis, current valuations, realized profits, and unrealized gains.",
            reportType = ReportType.FINANCIAL,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            isSystem = true,
            sortOrder = 6L,
            templateContent =
                """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <title>Financial Performance & Gain/Loss Summary</title>
                    <style>
                        body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; margin: 36px; color: #1f2328; }
                        h1 { font-size: 24px; margin-bottom: 6px; }
                        .meta { color: #656d76; font-size: 13px; margin-bottom: 24px; }
                        .kpi-row { display: flex; gap: 20px; margin-bottom: 24px; flex-wrap: wrap; }
                        .kpi-box { flex: 1; min-width: 160px; padding: 14px 18px; border-radius: 8px; background: #f6f8fa; border: 1px solid #d0d7de; }
                        .kpi-box .val { font-size: 22px; font-weight: 700; color: #1f2328; }
                        .kpi-box .lbl { font-size: 12px; color: #656d76; text-transform: uppercase; margin-top: 4px; }
                        .positive { color: #1a7f37 !important; }
                        .negative { color: #cf222e !important; }
                        table { width: 100%; border-collapse: collapse; font-size: 13px; margin-top: 16px; }
                        th { text-align: left; padding: 10px; border-bottom: 2px solid #d0d7de; background: #f6f8fa; font-weight: 600; }
                        td { padding: 9px 10px; border-bottom: 1px solid #e1e4e8; }
                        .num { text-align: right; }
                    </style>
                </head>
                <body>
                    <h1>Financial Performance & Gain/Loss Summary</h1>
                    <div class="meta">Report Generated: {{ report.generatedAt }} | Base Currency: {{ currency.code }}</div>

                    <div class="kpi-row">
                        <div class="kpi-box">
                            <div class="val">{{ currency.symbol }}{{ summary.totalPurchaseCost }}</div>
                            <div class="lbl">Total Cost Basis</div>
                        </div>
                        <div class="kpi-box">
                            <div class="val">{{ currency.symbol }}{{ summary.totalCurrentValue }}</div>
                            <div class="lbl">Current Portfolio Value</div>
                        </div>
                        <div class="kpi-box">
                            <div class="val {% if summary.totalUnrealizedGain < 0 %}negative{% else %}positive{% endif %}">{{ currency.symbol }}{{ summary.totalUnrealizedGain }}</div>
                            <div class="lbl">Unrealized Gain / Loss</div>
                        </div>
                        <div class="kpi-box">
                            <div class="val {% if summary.totalRealizedGain < 0 %}negative{% elseif summary.totalRealizedGain > 0 %}positive{% endif %}">{{ currency.symbol }}{{ summary.totalRealizedGain }}</div>
                            <div class="lbl">Realized Profit / Loss</div>
                        </div>
                    </div>

                    <table>
                        <thead>
                            <tr>
                                <th>Catalog Code</th>
                                <th>Item Title</th>
                                <th>Status</th>
                                <th class="num">Purchase Cost</th>
                                <th class="num">Current Value</th>
                                <th class="num">Unrealized Gain</th>
                            </tr>
                        </thead>
                        <tbody>
                            {% for item in items %}
                            <tr>
                                <td>{{ item.catalogCode }}</td>
                                <td>{{ item.title }}</td>
                                <td>{{ item.status }}</td>
                                <td class="num">{{ item.purchasePrice }}</td>
                                <td class="num">{{ item.currentValue }}</td>
                                <td class="num {% if item.unrealizedGainLoss != null and item.unrealizedGainLoss < 0 %}negative{% elseif item.unrealizedGainLoss != null and item.unrealizedGainLoss > 0 %}positive{% endif %}">{{ item.unrealizedGainLoss }}</td>
                            </tr>
                            {% endfor %}
                        </tbody>
                    </table>
                </body>
                </html>
                """.trimIndent(),
        )

    /**
     * Complete inventory spreadsheet RFC 4180 CSV report.
     */
    val FULL_INVENTORY_CSV =
        ReportDefinitionModel(
            id = "sys_rep_inventory_csv",
            name = "Complete Inventory Spreadsheet (CSV)",
            description = "Standard RFC 4180 CSV export containing all inventory attributes, costs, and locations.",
            reportType = ReportType.INVENTORY,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.CSV,
            isSystem = true,
            sortOrder = 7L,
            templateContent =
                "\"ID\",\"Title\",\"CatalogCode\",\"Category\",\"Country\",\"Year\",\"Status\",\"Condition\",\"Quantity\",\"PurchasePrice\",\"CurrentValue\",\"Location\",\"AcquisitionDate\"\n" +
                    "{% for item in items %}\n" +
                    "\"{{ item.id }}\",\"{{ item.title | replace({'\"': '\"\"'}) }}\",\"{{ item.catalogCode | replace({'\"': '\"\"'}) }}\",\"{{ item.categoryName | replace({'\"': '\"\"'}) }}\",\"{{ item.countryName | replace({'\"': '\"\"'}) }}\",\"{{ item.issueYear }}\",\"{{ item.status }}\",\"{{ item.conditionName | replace({'\"': '\"\"'}) }}\",\"{{ item.quantity }}\",\"{{ item.purchasePrice }}\",\"{{ item.currentValue }}\",\"{{ item.locationName | replace({'\"': '\"\"'}) }}\",\"{{ item.acquisitionDate }}\"\n" +
                    "{% endfor %}",
        )

    /**
     * Interactive digital exhibit compiled from a PageSet.
     */
    val INTERACTIVE_DIGITAL_EXHIBIT_HTML =
        ReportDefinitionModel(
            id = "sys_rep_digital_exhibit",
            name = "Interactive Digital Exhibit",
            description = "Compiles an AlbumEasy PageSet into a responsive, interactive digital exhibit website.",
            reportType = ReportType.PAGE_SET,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            isSystem = true,
            sortOrder = 8L,
            templateContent =
                """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>{{ page_set.name }}</title>
                    <style>
                        body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; background-color: #f6f8fa; color: #1f2328; padding: 24px; line-height: 1.5; }
                        .container { max-width: 1200px; margin: 0 auto; }
                        .page { background: white; border: 1px solid #d0d7de; border-radius: 8px; margin-bottom: 32px; padding: 32px; box-shadow: 0 4px 12px rgba(0,0,0,0.05); }
                        .page-title { font-size: 1.8rem; font-weight: bold; margin-bottom: 24px; text-align: center; border-bottom: 2px solid #eaecef; padding-bottom: 12px; }
                        .grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(240px, 1fr)); gap: 24px; }
                        .text-block { font-size: 1.1rem; margin-bottom: 16px; color: #444; }
                        .item-card { border: 1px solid #eaecef; border-radius: 6px; padding: 16px; text-align: center; background: #fafbfc; transition: transform 0.2s; }
                        .item-card:hover { transform: translateY(-4px); box-shadow: 0 8px 24px rgba(0,0,0,0.1); }
                        .item-image { max-width: 100%; max-height: 200px; object-fit: contain; margin-bottom: 12px; border-radius: 4px; }
                        .item-title { font-weight: 600; font-size: 1rem; margin-bottom: 4px; }
                        .item-meta { font-size: 0.85rem; color: #656d76; }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <h1 style="text-align:center; margin-bottom: 40px; font-size: 2.5rem;">{{ page_set.name }}</h1>
                        {% for page in pages %}
                        <div class="page">
                            {% if page.title %}
                            <h2 class="page-title">{{ page.title }}</h2>
                            {% endif %}
                            
                            <div class="grid">
                            {% for element in page.elements %}
                                {% if element.type == 'TEXT' or element.type == 'PARAGRAPH' %}
                                <div class="text-block" style="grid-column: 1 / -1;">
                                    {{ element.text }}
                                </div>
                                {% elseif element.type == 'ITEM' and element.item != null %}
                                <div class="item-card">
                                    {% if element.item.imagePath %}
                                    <img src="{{ element.item.imagePath }}" class="item-image" alt="{{ element.item.title }}">
                                    {% endif %}
                                    <div class="item-title">{{ element.item.title }}</div>
                                    <div class="item-meta">{{ element.item.countryName }} ({{ element.item.issueYear }})</div>
                                </div>
                                {% endif %}
                            {% endfor %}
                            </div>
                        </div>
                        {% endfor %}
                    </div>
                </body>
                </html>
                """.trimIndent(),
        )

    /**
     * Graded and certified specimen census schedule printable HTML report.
     */
    val CERTIFIED_REGISTRY_HTML =
        ReportDefinitionModel(
            id = "sys_rep_certified_registry",
            name = "Graded & Certified Census Schedule",
            description = "Specialized census and appraisal registry of third-party graded collectibles (PCGS, NGC, PSE, etc.) with certification numbers, grades, valuations, and provenance.",
            reportType = ReportType.VALUATION,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            isSystem = true,
            sortOrder = 9L,
            templateContent =
                """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Graded & Certified Census Schedule</title>
                    <style>
                        :root {
                            --bg-color: #0d1117;
                            --surface-color: #161b22;
                            --surface-hover: #21262d;
                            --border-color: #30363d;
                            --text-primary: #f0f6fc;
                            --text-secondary: #8b949e;
                            --accent-color: #58a6ff;
                            --gold-color: #d29922;
                            --green-color: #3fb950;
                            --card-radius: 8px;
                        }
                        @media (prefers-color-scheme: light) {
                            :root {
                                --bg-color: #f6f8fa;
                                --surface-color: #ffffff;
                                --surface-hover: #f3f4f6;
                                --border-color: #d0d7de;
                                --text-primary: #1f2328;
                                --text-secondary: #656d76;
                                --accent-color: #0969da;
                                --gold-color: #9a6700;
                                --green-color: #1a7f37;
                            }
                        }
                        * { box-sizing: border-box; margin: 0; padding: 0; }
                        body {
                            font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif;
                            background-color: var(--bg-color);
                            color: var(--text-primary);
                            padding: 32px;
                            line-height: 1.5;
                        }
                        .container { max-width: 1200px; margin: 0 auto; }
                        header { margin-bottom: 24px; border-bottom: 1px solid var(--border-color); padding-bottom: 16px; }
                        h1 { font-size: 24px; font-weight: 700; margin-bottom: 6px; }
                        .meta { color: var(--text-secondary); font-size: 13px; }
                        .kpi-row { display: flex; gap: 16px; margin: 20px 0 24px; flex-wrap: wrap; }
                        .kpi-box {
                            flex: 1;
                            min-width: 180px;
                            padding: 14px 18px;
                            background-color: var(--surface-color);
                            border: 1px solid var(--border-color);
                            border-radius: var(--card-radius);
                        }
                        .kpi-val { font-size: 22px; font-weight: 700; color: var(--text-primary); }
                        .kpi-lbl { font-size: 12px; color: var(--text-secondary); text-transform: uppercase; margin-top: 4px; }
                        table { width: 100%; border-collapse: collapse; font-size: 13px; margin-top: 12px; }
                        th {
                            text-align: left;
                            padding: 10px 12px;
                            background-color: var(--surface-color);
                            border-bottom: 2px solid var(--border-color);
                            color: var(--text-secondary);
                            font-weight: 600;
                        }
                        td { padding: 10px 12px; border-bottom: 1px solid var(--border-color); vertical-align: middle; }
                        .num { text-align: right; }
                        .agency-badge {
                            display: inline-block;
                            font-weight: 700;
                            font-size: 11px;
                            padding: 3px 8px;
                            border-radius: 4px;
                            background: #1f6feb26;
                            color: var(--accent-color);
                            border: 1px solid var(--border-color);
                            text-transform: uppercase;
                            letter-spacing: 0.5px;
                        }
                        .grade-badge {
                            display: inline-block;
                            font-weight: 700;
                            font-size: 12px;
                            padding: 2px 8px;
                            border-radius: 4px;
                            background: #d2992226;
                            color: var(--gold-color);
                        }
                        .cert-num { font-family: monospace; font-size: 12px; color: var(--text-primary); }
                        .thumb-cell { width: 50px; text-align: center; }
                        .thumb-img { width: 44px; height: 44px; object-fit: contain; border-radius: 4px; border: 1px solid var(--border-color); }
                        .empty-box {
                            text-align: center;
                            padding: 48px 24px;
                            background: var(--surface-color);
                            border: 1px dashed var(--border-color);
                            border-radius: var(--card-radius);
                            color: var(--text-secondary);
                            margin-top: 24px;
                        }
                        @media print {
                            body { background: #fff !important; color: #000 !important; padding: 1.5cm; }
                            .kpi-box { border: 1px solid #ccc; background: none; }
                            th { background: #eee !important; color: #000 !important; }
                            td { border-bottom: 1px solid #ddd !important; }
                        }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <header>
                            <h1>Graded & Certified Census Schedule</h1>
                            <div class="meta">Generated: {{ report.generatedAt }} | Base Currency: {{ currency.code }}</div>
                        </header>

                        <div class="kpi-row">
                            <div class="kpi-box">
                                <div class="kpi-val">{{ summary.certifiedCount }}</div>
                                <div class="kpi-lbl">Certified Specimens</div>
                            </div>
                            {% if not parameters.redact_financials %}
                            <div class="kpi-box">
                                <div class="kpi-val">{{ currency.symbol }}{{ summary.totalCertifiedValuation }}</div>
                                <div class="kpi-lbl">Total Certified Valuation</div>
                            </div>
                            <div class="kpi-box">
                                <div class="kpi-val">{{ currency.symbol }}{{ summary.totalCertifiedCost }}</div>
                                <div class="kpi-lbl">Total Cost Basis</div>
                            </div>
                            {% endif %}
                            <div class="kpi-box">
                                <div class="kpi-val">{{ summary.totalItems }}</div>
                                <div class="kpi-lbl">Total Collection Size</div>
                            </div>
                        </div>

                        {% set cert_list = summary.certifiedItems %}
                        {% if cert_list is not empty %}
                        <table>
                            <thead>
                                <tr>
                                    <th class="thumb-cell"></th>
                                    <th>Agency</th>
                                    <th>Cert #</th>
                                    <th>Grade</th>
                                    <th>Catalog Code</th>
                                    <th>Description</th>
                                    <th>Country / Year</th>
                                    {% if not parameters.redact_financials %}
                                    <th class="num">Cost</th>
                                    <th class="num">Valuation</th>
                                    {% endif %}
                                    <th>Provenance</th>
                                </tr>
                            </thead>
                            <tbody>
                                {% for item in cert_list %}
                                <tr>
                                    <td class="thumb-cell">
                                        {% if item.imagePath is not empty %}
                                        <img src="{{ item.imagePath }}" class="thumb-img" alt="{{ item.title }}">
                                        {% else %}
                                        <div style="font-size:10px; color:var(--text-secondary);">N/A</div>
                                        {% endif %}
                                    </td>
                                    <td>
                                        <span class="agency-badge">{{ item.certService is not empty ? item.certService : 'CERTIFIED' }}</span>
                                    </td>
                                    <td>
                                        {% if item.certUrl is not empty and item.certNumber is not empty %}
                                        <a href="{{ item.certUrl }}" target="_blank" style="color:var(--accent-color); text-decoration:underline;" class="cert-num">{{ item.certNumber }}</a>
                                        {% elseif item.certNumber is not empty %}
                                        <span class="cert-num">{{ item.certNumber }}</span>
                                        {% else %}
                                        <span class="cert-num">{% if parameters.redact_cert_numbers %}[REDACTED]{% else %}-{% endif %}</span>
                                        {% endif %}
                                    </td>
                                    <td><span class="grade-badge">{{ item.certGrade is not empty ? item.certGrade : (item.conditionName is not empty ? item.conditionName : '-') }}</span></td>
                                    <td><strong>{{ item.catalogCode }}</strong></td>
                                    <td>{{ item.title }}</td>
                                    <td>{{ item.countryName }}{% if item.issueYear %} ({{ item.issueYear }}){% endif %}</td>
                                    {% if not parameters.redact_financials %}
                                    <td class="num">{{ item.purchasePrice is not null ? (currency.symbol ~ item.purchasePrice) : '-' }}</td>
                                    <td class="num"><strong>{{ item.currentValue is not null ? (currency.symbol ~ item.currentValue) : '-' }}</strong></td>
                                    {% endif %}
                                    <td>{{ item.acquiredFrom is not empty ? item.acquiredFrom : '-' }}</td>
                                </tr>
                                {% endfor %}
                            </tbody>
                        </table>
                        {% else %}
                        <div class="empty-box">
                            <h3>No Certified Items Recorded</h3>
                            <p>None of the items in this scope have certification details. Enter a certificate number or grading service (e.g. PCGS, NGC, PSE) on your inventory items to display them in this schedule.</p>
                        </div>
                        {% endif %}
                    </div>
                </body>
                </html>
                """.trimIndent(),
        )

    /**
     * Duplicates, traders, and disposal inventory HTML report.
     */
    val DUPLICATES_TRADERS_HTML =
        ReportDefinitionModel(
            id = "sys_rep_duplicates_traders",
            name = "Duplicates, Traders & Disposal Sheet",
            description = "Surplus, duplicate, and trade inventory sheet with quantities, condition grades, physical locations, and market asking prices for bourses and swaps.",
            reportType = ReportType.INVENTORY,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            isSystem = true,
            sortOrder = 10L,
            templateContent =
                """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Duplicates, Traders & Disposal Sheet</title>
                    <style>
                        :root {
                            --bg-color: #0d1117;
                            --surface-color: #161b22;
                            --border-color: #30363d;
                            --text-primary: #f0f6fc;
                            --text-secondary: #8b949e;
                            --accent-color: #58a6ff;
                            --trade-color: #bc8cff;
                            --sale-color: #3fb950;
                            --card-radius: 8px;
                        }
                        @media (prefers-color-scheme: light) {
                            :root {
                                --bg-color: #f6f8fa;
                                --surface-color: #ffffff;
                                --border-color: #d0d7de;
                                --text-primary: #1f2328;
                                --text-secondary: #656d76;
                                --accent-color: #0969da;
                                --trade-color: #8250df;
                                --sale-color: #1a7f37;
                            }
                        }
                        * { box-sizing: border-box; margin: 0; padding: 0; }
                        body {
                            font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif;
                            background-color: var(--bg-color);
                            color: var(--text-primary);
                            padding: 32px;
                            line-height: 1.5;
                        }
                        .container { max-width: 1200px; margin: 0 auto; }
                        header { margin-bottom: 24px; border-bottom: 1px solid var(--border-color); padding-bottom: 16px; }
                        h1 { font-size: 24px; font-weight: 700; margin-bottom: 6px; }
                        .meta { color: var(--text-secondary); font-size: 13px; }
                        .kpi-row { display: flex; gap: 16px; margin: 20px 0 24px; flex-wrap: wrap; }
                        .kpi-box {
                            flex: 1;
                            min-width: 180px;
                            padding: 14px 18px;
                            background-color: var(--surface-color);
                            border: 1px solid var(--border-color);
                            border-radius: var(--card-radius);
                        }
                        .kpi-val { font-size: 22px; font-weight: 700; color: var(--text-primary); }
                        .kpi-lbl { font-size: 12px; color: var(--text-secondary); text-transform: uppercase; margin-top: 4px; }
                        table { width: 100%; border-collapse: collapse; font-size: 13px; margin-top: 12px; }
                        th {
                            text-align: left;
                            padding: 10px 12px;
                            background-color: var(--surface-color);
                            border-bottom: 2px solid var(--border-color);
                            color: var(--text-secondary);
                            font-weight: 600;
                        }
                        td { padding: 9px 12px; border-bottom: 1px solid var(--border-color); vertical-align: middle; }
                        .num { text-align: right; }
                        .chk { width: 36px; text-align: center; }
                        .status-badge {
                            display: inline-block;
                            font-weight: 600;
                            font-size: 11px;
                            padding: 2px 7px;
                            border-radius: 4px;
                            text-transform: uppercase;
                        }
                        .status-trade { background: #bc8cff26; color: var(--trade-color); }
                        .status-sale { background: #3fb95026; color: var(--sale-color); }
                        .status-dup { background: #1f6feb26; color: var(--accent-color); }
                        .location-tag { color: var(--accent-color); font-weight: 500; }
                        .empty-box {
                            text-align: center;
                            padding: 48px 24px;
                            background: var(--surface-color);
                            border: 1px dashed var(--border-color);
                            border-radius: var(--card-radius);
                            color: var(--text-secondary);
                            margin-top: 24px;
                        }
                        @media print {
                            body { background: #fff !important; color: #000 !important; padding: 1.5cm; }
                            .kpi-box { border: 1px solid #ccc; background: none; }
                            th { background: #eee !important; color: #000 !important; }
                            td { border-bottom: 1px solid #ddd !important; }
                        }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <header>
                            <h1>Duplicates, Traders & Disposal Sheet</h1>
                            <div class="meta">Generated: {{ report.generatedAt }} | Base Currency: {{ currency.code }}</div>
                        </header>

                        <div class="kpi-row">
                            <div class="kpi-box">
                                <div class="kpi-val">{{ summary.duplicateCount }}</div>
                                <div class="kpi-lbl">Surplus References</div>
                            </div>
                            <div class="kpi-box">
                                <div class="kpi-val">{{ summary.totalDuplicateQuantity }}</div>
                                <div class="kpi-lbl">Total Copies Available</div>
                            </div>
                            {% if not parameters.redact_financials %}
                            <div class="kpi-box">
                                <div class="kpi-val">{{ currency.symbol }}{{ summary.totalDuplicateValuation }}</div>
                                <div class="kpi-lbl">Estimated Trade / Sale Value</div>
                            </div>
                            {% endif %}
                            <div class="kpi-box">
                                <div class="kpi-val">{{ summary.totalItems }}</div>
                                <div class="kpi-lbl">Total Records Filtered</div>
                            </div>
                        </div>

                        {% set dup_list = summary.duplicateItems %}
                        {% if dup_list is not empty %}
                        <table>
                            <thead>
                                <tr>
                                    <th class="chk">[ &check; ]</th>
                                    <th>Storage Location</th>
                                    <th>Catalog Code</th>
                                    <th>Item Title</th>
                                    <th>Country / Year</th>
                                    <th>Condition</th>
                                    <th class="num">Available Qty</th>
                                    <th>Status</th>
                                    {% if not parameters.redact_financials %}
                                    <th class="num">Asking / Market Price</th>
                                    {% endif %}
                                    <th>Deal Notes</th>
                                </tr>
                            </thead>
                            <tbody>
                                {% for item in dup_list %}
                                <tr>
                                    <td class="chk">[&nbsp;&nbsp;&nbsp;]</td>
                                    <td class="location-tag">{% if not parameters.redact_locations and item.locationName is not empty %}{{ item.locationName }}{% else %}Unassigned / Box{% endif %}</td>
                                    <td><strong>{{ item.catalogCode }}</strong></td>
                                    <td>{{ item.title }}</td>
                                    <td>{{ item.countryName }}{% if item.issueYear %} ({{ item.issueYear }}){% endif %}</td>
                                    <td>{{ item.conditionName }}{% if item.conditionCode %} ({{ item.conditionCode }}){% endif %}</td>
                                    <td class="num"><strong>{{ item.quantity }}</strong></td>
                                    <td>
                                        {% if item.status == 'FOR_SALE' %}
                                        <span class="status-badge status-sale">For Sale</span>
                                        {% elseif item.status == 'TRADED' %}
                                        <span class="status-badge status-trade">Traded</span>
                                        {% else %}
                                        <span class="status-badge status-dup">Surplus ({{ item.quantity }}x)</span>
                                        {% endif %}
                                    </td>
                                    {% if not parameters.redact_financials %}
                                    <td class="num">{{ item.currentValue is not null ? (currency.symbol ~ item.currentValue) : (item.purchasePrice is not null ? (currency.symbol ~ item.purchasePrice) : '-') }}</td>
                                    {% endif %}
                                    <td style="color:var(--text-secondary); font-size:12px;"></td>
                                </tr>
                                {% endfor %}
                            </tbody>
                        </table>
                        {% else %}
                        <div class="empty-box">
                            <h3>No Duplicates or Trade Items Found</h3>
                            <p>No items in the current selection have a quantity greater than 1 or a status of TRADED or FOR_SALE.</p>
                        </div>
                        {% endif %}
                    </div>
                </body>
                </html>
                """.trimIndent(),
        )

    /**
     * Executive collection KPI dashboard responsive HTML report.
     */
    val COLLECTION_DASHBOARD_HTML =
        ReportDefinitionModel(
            id = "sys_rep_collection_dashboard",
            name = "Executive Collection KPI Dashboard",
            description = "High-level executive overview with top-line KPI cards, crown jewel top-10 leaderboard, country breakdown, and condition grade distribution.",
            reportType = ReportType.VALUATION,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            isSystem = true,
            isFavorite = true,
            sortOrder = 11L,
            templateContent =
                """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Executive Collection KPI Dashboard</title>
                    <style>
                        :root {
                            --bg-color: #0d1117;
                            --surface-color: #161b22;
                            --surface-hover: #21262d;
                            --border-color: #30363d;
                            --text-primary: #f0f6fc;
                            --text-secondary: #8b949e;
                            --accent-color: #58a6ff;
                            --green-color: #3fb950;
                            --red-color: #f85149;
                            --gold-color: #d29922;
                            --card-radius: 10px;
                        }
                        @media (prefers-color-scheme: light) {
                            :root {
                                --bg-color: #f6f8fa;
                                --surface-color: #ffffff;
                                --surface-hover: #f3f4f6;
                                --border-color: #d0d7de;
                                --text-primary: #1f2328;
                                --text-secondary: #656d76;
                                --accent-color: #0969da;
                                --green-color: #1a7f37;
                                --red-color: #cf222e;
                                --gold-color: #9a6700;
                            }
                        }
                        * { box-sizing: border-box; margin: 0; padding: 0; }
                        body {
                            font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif;
                            background-color: var(--bg-color);
                            color: var(--text-primary);
                            padding: 32px;
                            line-height: 1.5;
                        }
                        .container { max-width: 1280px; margin: 0 auto; }
                        header {
                            margin-bottom: 24px;
                            border-bottom: 1px solid var(--border-color);
                            padding-bottom: 20px;
                            display: flex;
                            justify-content: space-between;
                            align-items: flex-end;
                            flex-wrap: wrap;
                            gap: 12px;
                        }
                        h1 { font-size: 26px; font-weight: 700; }
                        .meta { color: var(--text-secondary); font-size: 13px; }
                        .kpi-grid {
                            display: grid;
                            grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
                            gap: 16px;
                            margin-bottom: 32px;
                        }
                        .kpi-card {
                            background-color: var(--surface-color);
                            border: 1px solid var(--border-color);
                            border-radius: var(--card-radius);
                            padding: 16px 20px;
                        }
                        .kpi-val { font-size: 24px; font-weight: 700; color: var(--text-primary); }
                        .kpi-lbl { font-size: 11px; color: var(--text-secondary); text-transform: uppercase; margin-top: 4px; font-weight: 600; }
                        .positive { color: var(--green-color) !important; }
                        .negative { color: var(--red-color) !important; }
                        .dashboard-grid {
                            display: grid;
                            grid-template-columns: 3fr 2fr;
                            gap: 24px;
                            margin-bottom: 32px;
                        }
                        @media (max-width: 900px) {
                            .dashboard-grid { grid-template-columns: 1fr; }
                        }
                        .section-card {
                            background-color: var(--surface-color);
                            border: 1px solid var(--border-color);
                            border-radius: var(--card-radius);
                            padding: 20px;
                        }
                        .section-title {
                            font-size: 16px;
                            font-weight: 700;
                            margin-bottom: 16px;
                            display: flex;
                            align-items: center;
                            justify-content: space-between;
                        }
                        table { width: 100%; border-collapse: collapse; font-size: 13px; }
                        th {
                            text-align: left;
                            padding: 8px 10px;
                            border-bottom: 2px solid var(--border-color);
                            color: var(--text-secondary);
                            font-size: 12px;
                        }
                        td { padding: 9px 10px; border-bottom: 1px solid var(--border-color); }
                        .num { text-align: right; }
                        .rank-badge {
                            display: inline-block;
                            width: 22px;
                            height: 22px;
                            line-height: 22px;
                            text-align: center;
                            border-radius: 50%;
                            background: var(--surface-hover);
                            font-size: 11px;
                            font-weight: 700;
                            color: var(--accent-color);
                        }
                        .bar-container { display: flex; align-items: center; gap: 8px; }
                        .bar-bg { flex: 1; height: 8px; background: var(--surface-hover); border-radius: 4px; overflow: hidden; }
                        .bar-fill { height: 100%; background: var(--accent-color); border-radius: 4px; }
                        @media print {
                            body { background: #fff !important; color: #000 !important; padding: 1cm; }
                            .kpi-card, .section-card { border: 1px solid #ddd; background: none; }
                            th { background: #f5f5f5 !important; color: #000 !important; }
                            .dashboard-grid { display: block; }
                            .section-card { margin-bottom: 20px; page-break-inside: avoid; }
                        }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <header>
                            <div>
                                <h1>Executive Collection KPI Dashboard</h1>
                                <div class="meta">Generated: {{ report.generatedAt }} | Base Currency: {{ currency.code }}</div>
                            </div>
                            <div class="meta">Omnix Collection Intelligence</div>
                        </header>

                        <div class="kpi-grid">
                            <div class="kpi-card">
                                <div class="kpi-val">{{ summary.totalItems }}</div>
                                <div class="kpi-lbl">Total Catalog Items</div>
                            </div>
                            <div class="kpi-card">
                                <div class="kpi-val">{{ summary.totalQuantity }}</div>
                                <div class="kpi-lbl">Physical Specimens</div>
                            </div>
                            {% if not parameters.redact_financials %}
                            <div class="kpi-card">
                                <div class="kpi-val">{{ currency.symbol }}{{ summary.totalCurrentValue }}</div>
                                <div class="kpi-lbl">Portfolio Valuation</div>
                            </div>
                            <div class="kpi-card">
                                <div class="kpi-val">{{ currency.symbol }}{{ summary.totalPurchaseCost }}</div>
                                <div class="kpi-lbl">Total Cost Basis</div>
                            </div>
                            <div class="kpi-card">
                                <div class="kpi-val {% if summary.totalUnrealizedGain < 0 %}negative{% else %}positive{% endif %}">
                                    {{ currency.symbol }}{{ summary.totalUnrealizedGain }}
                                </div>
                                <div class="kpi-lbl">Net Equity / Gain</div>
                            </div>
                            <div class="kpi-card">
                                <div class="kpi-val {% if summary.netReturnPercentage < 0 %}negative{% else %}positive{% endif %}">
                                    {{ summary.netReturnPercentage }}%
                                </div>
                                <div class="kpi-lbl">Net Return (ROI)</div>
                            </div>
                            {% endif %}
                        </div>

                        <div class="dashboard-grid">
                            <!-- Top 10 Most Valuable Items Leaderboard -->
                            <div class="section-card">
                                <div class="section-title">
                                    <span>👑 Crown Jewels: Top 10 Most Valuable Items</span>
                                    <span style="font-size:12px; color:var(--text-secondary); font-weight:normal;">Ranked by market valuation</span>
                                </div>
                                {% set top_items = summary.topValuableItems %}
                                {% if top_items is not empty %}
                                <table>
                                    <thead>
                                        <tr>
                                            <th style="width:32px;">#</th>
                                            <th style="width:38px;"></th>
                                            <th>Item Title</th>
                                            <th>Catalog Code</th>
                                            <th>Country</th>
                                            <th>Condition</th>
                                            {% if not parameters.redact_financials %}
                                            <th class="num">Valuation</th>
                                            {% endif %}
                                        </tr>
                                    </thead>
                                    <tbody>
                                        {% for item in top_items %}
                                        <tr>
                                            <td><span class="rank-badge">{{ loop.index + 1 }}</span></td>
                                            <td style="width:38px; text-align:center;">
                                                {% if item.imagePath is not empty %}
                                                <img src="{{ item.imagePath }}" style="width:30px; height:30px; object-fit:contain; border-radius:3px; border:1px solid var(--border-color);" alt="{{ item.title }}">
                                                {% endif %}
                                            </td>
                                            <td><strong>{{ item.title }}</strong></td>
                                            <td>{{ item.catalogCode }}</td>
                                            <td>{{ item.countryName }}{% if item.issueYear %} ({{ item.issueYear }}){% endif %}</td>
                                            <td>{{ item.conditionName }}</td>
                                            {% if not parameters.redact_financials %}
                                            <td class="num"><strong>{{ currency.symbol }}{{ item.currentValue }}</strong></td>
                                            {% endif %}
                                        </tr>
                                        {% endfor %}
                                    </tbody>
                                </table>
                                {% else %}
                                <div style="color:var(--text-secondary); font-size:13px; padding:20px; text-align:center;">No item valuation data recorded.</div>
                                {% endif %}
                            </div>

                            <!-- Country & Geographic Distribution -->
                            <div class="section-card">
                                <div class="section-title">
                                    <span>🌍 Country Distribution</span>
                                    <span style="font-size:12px; color:var(--text-secondary); font-weight:normal;">Specimen count & share</span>
                                </div>
                                {% set countries = summary.countryBreakdown %}
                                {% if countries is not empty %}
                                <table>
                                    <thead>
                                        <tr>
                                            <th>Country</th>
                                            <th class="num">Count</th>
                                            <th style="width:100px;">Share</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        {% for c in countries %}
                                        <tr>
                                            <td><strong>{{ c.country }}</strong></td>
                                            <td class="num">{{ c.count }}</td>
                                            <td>
                                                <div class="bar-container">
                                                    <div class="bar-bg"><div class="bar-fill" style="width: {{ c.percentage }}%;"></div></div>
                                                    <span style="font-size:11px; width:34px; text-align:right;">{{ c.percentage }}%</span>
                                                </div>
                                            </td>
                                        </tr>
                                        {% endfor %}
                                    </tbody>
                                </table>
                                {% else %}
                                <div style="color:var(--text-secondary); font-size:13px; padding:20px; text-align:center;">No country data available.</div>
                                {% endif %}
                            </div>
                        </div>

                        <div class="dashboard-grid">
                            <!-- Condition Distribution -->
                            <div class="section-card">
                                <div class="section-title">
                                    <span>⭐ Condition Grade Distribution</span>
                                    <span style="font-size:12px; color:var(--text-secondary); font-weight:normal;">Quality breakdown</span>
                                </div>
                                {% set conditions = summary.conditionBreakdown %}
                                {% if conditions is not empty %}
                                <table>
                                    <thead>
                                        <tr>
                                            <th>Condition</th>
                                            <th class="num">Items</th>
                                            <th style="width:120px;">Percentage</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        {% for cond in conditions %}
                                        <tr>
                                            <td><strong>{{ cond.condition }}</strong></td>
                                            <td class="num">{{ cond.count }}</td>
                                            <td>
                                                <div class="bar-container">
                                                    <div class="bar-bg"><div class="bar-fill" style="width: {{ cond.percentage }}%; background: var(--green-color);"></div></div>
                                                    <span style="font-size:11px; width:34px; text-align:right;">{{ cond.percentage }}%</span>
                                                </div>
                                            </td>
                                        </tr>
                                        {% endfor %}
                                    </tbody>
                                </table>
                                {% else %}
                                <div style="color:var(--text-secondary); font-size:13px; padding:20px; text-align:center;">No condition data recorded.</div>
                                {% endif %}
                            </div>

                            <!-- Collection Status Summary -->
                            <div class="section-card">
                                <div class="section-title">
                                    <span>📊 Collection Status Overview</span>
                                    <span style="font-size:12px; color:var(--text-secondary); font-weight:normal;">Inventory breakdown</span>
                                </div>
                                <table>
                                    <thead>
                                        <tr>
                                            <th>Status</th>
                                            <th class="num">Count</th>
                                            <th class="num">Status Note</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <tr>
                                            <td><strong>Owned & In Collection</strong></td>
                                            <td class="num"><strong>{{ summary.ownedCount }}</strong></td>
                                            <td class="num" style="color:var(--green-color);">Physical Specimen</td>
                                        </tr>
                                        <tr>
                                            <td><strong>Wanted / Wishlist Targets</strong></td>
                                            <td class="num"><strong>{{ summary.wantedCount }}</strong></td>
                                            <td class="num" style="color:var(--accent-color);">Target Acquisition</td>
                                        </tr>
                                        <tr>
                                            <td><strong>Sold / Disposed</strong></td>
                                            <td class="num"><strong>{{ summary.soldCount }}</strong></td>
                                            <td class="num" style="color:var(--text-secondary);">Realized Outflow</td>
                                        </tr>
                                        <tr>
                                            <td><strong>Certified / Graded</strong></td>
                                            <td class="num"><strong>{{ summary.certifiedCount }}</strong></td>
                                            <td class="num" style="color:var(--gold-color);">3rd Party Encapsulated</td>
                                        </tr>
                                        <tr>
                                            <td><strong>Duplicate / Surplus Copies</strong></td>
                                            <td class="num"><strong>{{ summary.duplicateCount }}</strong></td>
                                            <td class="num" style="color:var(--accent-color);">Available for Trade</td>
                                        </tr>
                                    </tbody>
                                </table>
                            </div>
                        </div>
                    </div>
                </body>
                </html>
                """.trimIndent(),
        )

    /**
     * Album and stockbook index sheet printable HTML report.
     */
    val LOCATION_INDEX_SHEET_HTML =
        ReportDefinitionModel(
            id = "sys_rep_location_index_sheet",
            name = "Album & Stockbook Index Sheet",
            description = "Compact physical binder insert sheet grouped by storage location hierarchy with catalog codes, years, face values, and condition grades.",
            reportType = ReportType.INVENTORY,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            isSystem = true,
            sortOrder = 12L,
            templateContent =
                """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Album & Stockbook Index Sheet</title>
                    <style>
                        body {
                            font-family: 'Helvetica Neue', Arial, sans-serif;
                            margin: 30px;
                            font-size: 12px;
                            color: #1f2328;
                            background: #ffffff;
                            line-height: 1.4;
                        }
                        .container { max-width: 1100px; margin: 0 auto; }
                        header {
                            border-bottom: 2px solid #24292f;
                            padding-bottom: 12px;
                            margin-bottom: 20px;
                            display: flex;
                            justify-content: space-between;
                            align-items: flex-end;
                        }
                        h1 { font-size: 22px; font-weight: 700; color: #24292f; margin-bottom: 4px; }
                        .meta { font-size: 11px; color: #57606a; }
                        .location-section {
                            margin-bottom: 28px;
                            page-break-inside: avoid;
                            break-inside: avoid;
                        }
                        .location-header {
                            background-color: #f6f8fa;
                            border: 1px solid #d0d7de;
                            border-left: 4px solid #0969da;
                            padding: 8px 14px;
                            font-size: 14px;
                            font-weight: 700;
                            color: #24292f;
                            margin-bottom: 8px;
                            display: flex;
                            justify-content: space-between;
                            align-items: center;
                        }
                        .count-pill {
                            font-size: 11px;
                            font-weight: 600;
                            background: #eaeef2;
                            color: #57606a;
                            padding: 2px 8px;
                            border-radius: 12px;
                        }
                        table { width: 100%; border-collapse: collapse; font-size: 12px; margin-bottom: 10px; }
                        th {
                            text-align: left;
                            padding: 6px 8px;
                            background-color: #f6f8fa;
                            border-bottom: 1px solid #d0d7de;
                            color: #57606a;
                            font-weight: 600;
                            font-size: 11px;
                            text-transform: uppercase;
                        }
                        td { padding: 5px 8px; border-bottom: 1px solid #eaeef2; vertical-align: middle; }
                        tr:nth-child(even) td { background-color: #fafbfc; }
                        .code-col { font-weight: 700; width: 110px; color: #0969da; }
                        .year-col { width: 55px; }
                        .val-col { width: 80px; }
                        .cond-col { width: 120px; }
                        .qty-col { width: 45px; text-align: right; }
                        .idx-col { width: 35px; color: #8c959f; font-size: 11px; }
                        @media print {
                            body { margin: 1cm; font-size: 10.5px; }
                            .location-section { page-break-inside: avoid; break-inside: avoid; }
                            .location-header { background-color: #f0f0f0 !important; }
                            tr:nth-child(even) td { background-color: #f9f9f9 !important; }
                        }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <header>
                            <div>
                                <h1>Album & Stockbook Index Sheet</h1>
                                <div class="meta">Inventory Index | Generated: {{ report.generatedAt }}</div>
                            </div>
                            <div class="meta" style="text-align:right;">
                                <strong>{{ summary.totalItems }} Total Items</strong> • <strong>{{ summary.totalQuantity }} Specimens</strong>
                            </div>
                        </header>

                        {% set loc_groups = summary.locationGroups %}
                        {% for group in loc_groups %}
                        <div class="location-section">
                            <div class="location-header">
                                <span>📁 {{ group.locationName }}</span>
                                <span class="count-pill">{{ group.count }} item{% if group.count != 1 %}s{% endif %}</span>
                            </div>
                            <table>
                                <thead>
                                    <tr>
                                        <th class="idx-col">#</th>
                                        <th class="code-col">Catalog Code</th>
                                        <th class="year-col">Year</th>
                                        <th class="val-col">Face Value</th>
                                        <th>Title / Description</th>
                                        <th>Country</th>
                                        <th class="cond-col">Condition</th>
                                        <th class="qty-col">Qty</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {% for item in group.items %}
                                    <tr>
                                        <td class="idx-col">{{ loop.index + 1 }}</td>
                                        <td class="code-col">{{ item.catalogCode }}</td>
                                        <td class="year-col">{{ item.issueYear }}</td>
                                        <td class="val-col">{{ item.faceValue }}</td>
                                        <td>{{ item.title }}</td>
                                        <td>{{ item.countryName }}</td>
                                        <td class="cond-col">{{ item.conditionName }}{% if item.conditionCode %} ({{ item.conditionCode }}){% endif %}</td>
                                        <td class="qty-col">{{ item.quantity }}</td>
                                    </tr>
                                    {% endfor %}
                                </tbody>
                            </table>
                        </div>
                        {% endfor %}
                    </div>
                </body>
                </html>
                """.trimIndent(),
        )

    /**
     * Catalog completion and gap checklist printable HTML report.
     */
    val COMPLETION_CHECKLIST_HTML =
        ReportDefinitionModel(
            id = "sys_rep_completion_checklist",
            name = "Catalog Completion & Gap Checklist",
            description = "Chronological completion checklist showing owned vs missing catalog gaps with status badges and completion progress bar.",
            reportType = ReportType.CATALOG,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            isSystem = true,
            sortOrder = 13L,
            templateContent =
                """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Catalog Completion & Gap Checklist</title>
                    <style>
                        :root {
                            --bg-color: #0d1117;
                            --surface-color: #161b22;
                            --surface-hover: #21262d;
                            --border-color: #30363d;
                            --text-primary: #f0f6fc;
                            --text-secondary: #8b949e;
                            --accent-color: #58a6ff;
                            --green-color: #3fb950;
                            --wanted-color: #d29922;
                            --missing-color: #8b949e;
                            --card-radius: 8px;
                        }
                        @media (prefers-color-scheme: light) {
                            :root {
                                --bg-color: #f6f8fa;
                                --surface-color: #ffffff;
                                --surface-hover: #f3f4f6;
                                --border-color: #d0d7de;
                                --text-primary: #1f2328;
                                --text-secondary: #656d76;
                                --accent-color: #0969da;
                                --green-color: #1a7f37;
                                --wanted-color: #9a6700;
                                --missing-color: #656d76;
                            }
                        }
                        * { box-sizing: border-box; margin: 0; padding: 0; }
                        body {
                            font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif;
                            background-color: var(--bg-color);
                            color: var(--text-primary);
                            padding: 32px;
                            line-height: 1.5;
                        }
                        .container { max-width: 1200px; margin: 0 auto; }
                        header { margin-bottom: 24px; border-bottom: 1px solid var(--border-color); padding-bottom: 18px; }
                        h1 { font-size: 24px; font-weight: 700; margin-bottom: 6px; }
                        .meta { color: var(--text-secondary); font-size: 13px; }
                        .progress-box {
                            background-color: var(--surface-color);
                            border: 1px solid var(--border-color);
                            border-radius: var(--card-radius);
                            padding: 20px;
                            margin-bottom: 28px;
                        }
                        .progress-header {
                            display: flex;
                            justify-content: space-between;
                            align-items: center;
                            margin-bottom: 12px;
                        }
                        .progress-title { font-size: 16px; font-weight: 700; }
                        .progress-stat { font-size: 18px; font-weight: 700; color: var(--green-color); }
                        .bar-bg { width: 100%; height: 12px; background: var(--surface-hover); border-radius: 6px; overflow: hidden; }
                        .bar-fill { height: 100%; background: var(--green-color); border-radius: 6px; transition: width 0.3s; }
                        .progress-pills { display: flex; gap: 16px; margin-top: 14px; flex-wrap: wrap; }
                        .pill { font-size: 12px; color: var(--text-secondary); }
                        .pill strong { color: var(--text-primary); }
                        table { width: 100%; border-collapse: collapse; font-size: 13px; }
                        th {
                            text-align: left;
                            padding: 10px 12px;
                            background-color: var(--surface-color);
                            border-bottom: 2px solid var(--border-color);
                            color: var(--text-secondary);
                            font-weight: 600;
                        }
                        td { padding: 9px 12px; border-bottom: 1px solid var(--border-color); vertical-align: middle; }
                        .badge {
                            display: inline-block;
                            font-size: 11px;
                            font-weight: 700;
                            padding: 3px 8px;
                            border-radius: 4px;
                            text-transform: uppercase;
                            letter-spacing: 0.5px;
                        }
                        .badge-owned { background: #3fb95026; color: var(--green-color); }
                        .badge-wanted { background: #d2992226; color: var(--wanted-color); }
                        .badge-missing { background: #8b949e26; color: var(--missing-color); border: 1px dashed var(--border-color); }
                        @media print {
                            body { background: #fff !important; color: #000 !important; padding: 1.5cm; }
                            .progress-box { border: 1px solid #ccc; background: none; }
                            th { background: #eee !important; color: #000 !important; }
                            td { border-bottom: 1px solid #ddd !important; }
                        }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <header>
                            <h1>Catalog Completion & Gap Checklist</h1>
                            <div class="meta">Generated: {{ report.generatedAt }} | Scope: {{ report.name }}</div>
                        </header>

                        <div class="progress-box">
                            <div class="progress-header">
                                <span class="progress-title">Collection Completion</span>
                                <span class="progress-stat">{{ summary.completionPercentage }}% Complete</span>
                            </div>
                            <div class="bar-bg">
                                <div class="bar-fill" style="width: {{ summary.completionPercentage }}%;"></div>
                            </div>
                            <div class="progress-pills">
                                <span class="pill">Owned: <strong>{{ summary.ownedCount }}</strong></span>
                                <span class="pill">Wanted: <strong>{{ summary.wantedCount }}</strong></span>
                                <span class="pill">Missing: <strong>{{ summary.missingCount }}</strong></span>
                                <span class="pill">Total References: <strong>{{ summary.totalItems }}</strong></span>
                            </div>
                        </div>

                        <table>
                            <thead>
                                <tr>
                                    <th style="width:120px;">Catalog Code</th>
                                    <th style="width:60px;">Year</th>
                                    <th style="width:90px;">Face Value</th>
                                    <th>Title / Description</th>
                                    <th>Country</th>
                                    <th style="width:140px;">Status</th>
                                    <th>Owned Condition</th>
                                </tr>
                            </thead>
                            <tbody>
                                {% for item in items %}
                                <tr>
                                    <td><strong>{{ item.catalogCode }}</strong></td>
                                    <td>{{ item.issueYear }}</td>
                                    <td>{{ item.faceValue }}</td>
                                    <td>{{ item.title }}</td>
                                    <td>{{ item.countryName }}</td>
                                    <td>
                                        {% if item.status == 'OWNED' %}
                                        <span class="badge badge-owned">&check; Owned</span>
                                        {% elseif item.status == 'WANTED' %}
                                        <span class="badge badge-wanted">&starf; Wanted</span>
                                        {% else %}
                                        <span class="badge badge-missing">&#9675; Missing</span>
                                        {% endif %}
                                    </td>
                                    <td>
                                        {% if item.status == 'OWNED' %}
                                        {{ item.conditionName }}{% if item.conditionCode %} ({{ item.conditionCode }}){% endif %}
                                        {% else %}
                                        <span style="color:var(--text-secondary);">-</span>
                                        {% endif %}
                                    </td>
                                </tr>
                                {% endfor %}
                            </tbody>
                        </table>
                    </div>
                </body>
                </html>
                """.trimIndent(),
        )

    /**
     * List of all system report definitions to seed into new or upgraded databases.
     */
    val ALL_SYSTEM_REPORTS =
        listOf(
            WEB_SHOWCASE_HTML,
            ASTRO_WEB_BUNDLE_MD,
            VALUATION_INSURANCE_HTML,
            LOCATION_AUDIT_HTML,
            WANTLIST_HTML,
            FINANCIAL_PERFORMANCE_HTML,
            FULL_INVENTORY_CSV,
            INTERACTIVE_DIGITAL_EXHIBIT_HTML,
            CERTIFIED_REGISTRY_HTML,
            DUPLICATES_TRADERS_HTML,
            COLLECTION_DASHBOARD_HTML,
            LOCATION_INDEX_SHEET_HTML,
            COMPLETION_CHECKLIST_HTML,
        )
}
