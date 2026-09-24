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
        )
}
