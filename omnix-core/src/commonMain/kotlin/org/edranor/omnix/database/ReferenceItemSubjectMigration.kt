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

package org.edranor.omnix.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver

/**
 * Adds the core `subject` column to `reference_item` and refreshes `reference_item_view` and
 * `inventory_item_view` on existing databases.
 */
@Suppress("LongMethod")
internal fun ensureReferenceItemSubjectColumn(driver: SqlDriver) {
    val cols =
        driver.executeQuery(
            identifier = null,
            sql = "PRAGMA table_info(reference_item);",
            mapper = { cursor ->
                val names = mutableSetOf<String>()
                while (cursor.next().value) {
                    cursor.getString(1)?.let { names.add(it.lowercase()) }
                }
                QueryResult.Value(names)
            },
            parameters = 0,
            binders = null,
        ).value
    if (cols.isEmpty()) return

    var needsViewRefresh = false
    if ("subject" !in cols) {
        driver.execute(
            null,
            "ALTER TABLE reference_item ADD COLUMN subject TEXT CHECK (subject IS NULL OR length(trim(subject)) > 0);",
            0,
        )
        needsViewRefresh = true
    }

    if (!needsViewRefresh) {
        val viewSql =
            driver.executeQuery(
                identifier = null,
                sql = "SELECT sql FROM sqlite_master WHERE type = 'view' AND name = 'reference_item_view';",
                mapper = { cursor ->
                    QueryResult.Value(if (cursor.next().value) cursor.getString(0) else null)
                },
                parameters = 0,
                binders = null,
            ).value
        if (viewSql != null && !viewSql.contains("c.subject", ignoreCase = true)) {
            needsViewRefresh = true
        }
    }

    if (!needsViewRefresh) return

    driver.execute(null, "DROP VIEW IF EXISTS inventory_item_view;", 0)
    driver.execute(null, "DROP VIEW IF EXISTS reference_item_view;", 0)
    driver.execute(
        null,
        """
        CREATE VIEW reference_item_view AS
        SELECT
            c.id,
            c.category_id,
            c.country_id,
            c.section_id,
            sec.name AS section_name,
            sec.display_name AS section_display_name,
            c.title,
            c.subject,
            c.issue_year,
            c.issue_date,
            c.issue_date_num,
            c.face_value,
            c.face_value_num,
            c.face_value_inscription,
            c.additional_text,
            c.denomination_id,
            c.data_source_id,
            c.data_source_item_id,
            riv_major.root_data_source_id AS major_variant_root_data_source_id,
            riv_major.root_data_source_item_id AS major_variant_root_data_source_item_id,
            riv_minor.root_data_source_id AS minor_variant_root_data_source_id,
            riv_minor.root_data_source_item_id AS minor_variant_root_data_source_item_id,
            riv_overprint.root_data_source_id AS overprint_root_data_source_id,
            riv_overprint.root_data_source_item_id AS overprint_root_data_source_item_id,
            c.details,
            c.created_at,
            c.updated_at,
            cs.code AS category_code,
            cs.name AS category_name,
            co.name AS country_name,
            co.code AS country_code,
            co.display_name AS country_display_name,
            co.display_name AS country_short_name,
            icc.code_value AS catalog_code,
            icc.code_prefix AS catalog_code_prefix,
            icc.code_number AS catalog_code_number,
            icc.code_suffix AS catalog_code_suffix,
            cat.code AS default_catalog_name,
            cat.name AS default_catalog_full_name,
            COALESCE((SELECT GROUP_CONCAT(p.id || '::' || p.name || '::' || ripc.code_value, '|||') FROM reference_item_publisher_code ripc JOIN publisher p ON p.id = ripc.publisher_id WHERE ripc.reference_item_id = c.id), '') AS all_catalogs_string,
            ds.code AS source_code,
            ds.name AS source_full_name,
            cd.name AS denomination_name,
            cd.symbol AS denomination_symbol,
            cd.display_name AS denomination_display_name,
            cd.is_symbol_prefix AS denomination_is_symbol_prefix,
            NULLIF((SELECT 'db://image/' || id FROM reference_item_image WHERE reference_item_id = c.id ORDER BY is_primary DESC, sort_order ASC, created_at ASC LIMIT 1), '') AS primary_image_path,
            NULLIF((SELECT 'db://image/' || id FROM reference_item_image WHERE reference_item_id = c.id AND is_alt_image = 1 ORDER BY sort_order ASC, created_at ASC LIMIT 1), '') AS alt_image_path,
            COALESCE((SELECT GROUP_CONCAT('db://image/' || id, '|||') FROM (SELECT id FROM reference_item_image WHERE reference_item_id = c.id ORDER BY sort_order ASC, created_at ASC)), '') AS all_images_string
        FROM reference_item c
        LEFT JOIN country co ON c.country_id = co.id
        LEFT JOIN category_schema cs ON cs.id = c.category_id
        LEFT JOIN catalog_section sec ON c.section_id = sec.id
        LEFT JOIN data_source ds ON ds.id = c.data_source_id
        LEFT JOIN country_default_publisher cdc ON cdc.country_id = c.country_id AND cdc.category_id = c.category_id
        LEFT JOIN reference_item_publisher_code icc ON icc.reference_item_id = c.id AND icc.publisher_id = COALESCE(cdc.publisher_id, cs.default_publisher_id)
        LEFT JOIN publisher cat ON cat.id = COALESCE(cdc.publisher_id, cs.default_publisher_id)
        LEFT JOIN country_denomination cd ON cd.id = c.denomination_id
        LEFT JOIN reference_item_variant riv_major ON riv_major.reference_item_id = c.id AND riv_major.variant_type = 'MAJOR'
        LEFT JOIN reference_item_variant riv_minor ON riv_minor.reference_item_id = c.id AND riv_minor.variant_type = 'MINOR'
        LEFT JOIN reference_item_variant riv_overprint ON riv_overprint.reference_item_id = c.id AND riv_overprint.variant_type = 'OVERPRINT';
        """.trimIndent(),
        0,
    )
    driver.execute(null, CREATE_INVENTORY_ITEM_VIEW_SQL, 0)
}

internal val CREATE_INVENTORY_ITEM_VIEW_SQL: String =
    """
    CREATE VIEW inventory_item_view AS
    SELECT
        i.id,
        i.lot_id,
        lot.name AS lot_name,
        lot.lot_type AS lot_type,
        i.reference_item_id,
        i.condition_id,
        i.status,
        i.custom_attributes,
        i.created_at,
        iif.currency,
        iif.purchase_price,
        iif.original_purchase_price,
        iif.original_currency,
        iif.cost_additional,
        iif.current_value,
        iif.replacement_value,
        iif.sold_price,
        COALESCE(iif.valuation_basis, 'MANUAL') AS valuation_basis,
        iif.valuation_reviewed_at,
        COALESCE(iif.valuation_locked, 0) AS valuation_locked,
        COALESCE(iif.specimen_format, 'SINGLE') AS specimen_format,
        COALESCE(iif.units_per_specimen, 1) AS units_per_specimen,
        COALESCE(iif.format_multiplier, 1.0) AS format_multiplier,
        i.acquisition_date,
        i.acquisition_date_num,
        i.sold_date,
        i.sold_date_num,
        i.acquired_from,
        i.sold_to,
        i.disposition_notes,
        iic.cert_service,
        iic.cert_number,
        iic.cert_grade,
        iic.cert_url,
        COALESCE(
            NULLIF(TRIM(iis.sku), ''),
            NULLIF(TRIM(json_extract(riv.details, '$.SKU')), ''),
            NULLIF(TRIM(json_extract(riv.details, '$.sku')), '')
        ) AS sku,
        CASE
            WHEN iif.sold_price IS NOT NULL THEN iif.sold_price - (COALESCE(iif.purchase_price, 0.0) + COALESCE(iif.cost_additional, 0.0))
            ELSE NULL
        END AS realized_gain_loss,
        CASE
            WHEN iif.current_value IS NOT NULL THEN iif.current_value - (COALESCE(iif.purchase_price, 0.0) + COALESCE(iif.cost_additional, 0.0))
            ELSE NULL
        END AS unrealized_gain_loss,
        cond.code AS condition_code,
        cond.code AS condition_grade,
        cond.description AS condition_description,
        riv.title,
        riv.subject,
        riv.category_id,
        riv.country_name,
        riv.issue_year,
        riv.section_id,
        riv.section_name,
        riv.section_display_name,
        NULLIF(COALESCE(
            (SELECT 'db://image/' || id FROM inventory_item_image WHERE inventory_item_id = i.id ORDER BY is_primary DESC, sort_order ASC, created_at ASC LIMIT 1),
            riv.primary_image_path
        ), '') AS primary_image_path,
        NULLIF((SELECT 'db://image/' || id FROM inventory_item_image WHERE inventory_item_id = i.id ORDER BY is_primary DESC, sort_order ASC, created_at ASC LIMIT 1), '') AS inventory_image_path,
        COALESCE(
            (SELECT GROUP_CONCAT('db://image/' || id, '|||') FROM (SELECT id FROM inventory_item_image WHERE inventory_item_id = i.id ORDER BY sort_order ASC, created_at ASC)),
            ''
        ) AS all_inventory_images_string,
        riv.catalog_code,
        riv.catalog_code_prefix,
        riv.catalog_code_number,
        riv.catalog_code_suffix,
        riv.face_value,
        riv.face_value_num,
        riv.face_value_inscription,
        riv.additional_text,
        riv.issue_date,
        riv.issue_date_num,
        riv.details,
        COALESCE(
            (SELECT SUM(loc.quantity)
             FROM inventory_item_location_view loc
             WHERE loc.inventory_item_id = i.id),
            0
        ) AS quantity,
        COALESCE(
            (SELECT loc.location_name
             FROM inventory_item_location_view loc
             WHERE loc.inventory_item_id = i.id
             ORDER BY loc.location_name ASC LIMIT 1),
            ''
        ) AS location,
        COALESCE(
            (SELECT GROUP_CONCAT(loc.location_id || '::' || COALESCE(loc.location_name, '') || '::' || loc.quantity, '|||')
             FROM inventory_item_location_view loc
             WHERE loc.inventory_item_id = i.id),
            ''
        ) AS locations_string
    FROM inventory_item i
    LEFT JOIN inventory_lot lot ON i.lot_id = lot.id
    LEFT JOIN inventory_item_financial iif ON i.id = iif.inventory_item_id
    LEFT JOIN inventory_item_certification iic ON i.id = iic.inventory_item_id
    LEFT JOIN inventory_item_storefront iis ON i.id = iis.inventory_item_id
    LEFT JOIN condition_grade cond ON i.condition_id = cond.id
    LEFT JOIN reference_item_view riv ON i.reference_item_id = riv.id;
    """.trimIndent()
