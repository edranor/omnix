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

package org.edranor.omnix.feature.referencedata.data

import org.edranor.omnix.database.Category_schema
import org.edranor.omnix.database.Category_summary_view
import org.edranor.omnix.database.Condition_grade
import org.edranor.omnix.database.Country
import org.edranor.omnix.database.Country_denomination
import org.edranor.omnix.database.Country_summary_view
import org.edranor.omnix.database.Data_source
import org.edranor.omnix.database.Denomination_import_rule
import org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CategorySummaryModel
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.CountrySummaryModel
import org.edranor.omnix.feature.referencedata.domain.DataSourceModel
import org.edranor.omnix.feature.referencedata.domain.DenominationImportRuleModel
import org.edranor.omnix.feature.referencedata.domain.DenominationModel

/**
 * Converts a database Category_schema entity to a domain CategoryModel.
 */
fun Category_schema.toDomainModel(gradingDefaultsManager: CategoryGradingDefaultsManager): CategoryModel {
    return CategoryModel(
        id = id,
        code = code,
        name = name,
        displayName = display_name,
        schemaDefinition = schema_definition ?: "[]",
        inventorySchemaDefinition =
            inventory_schema_definition?.takeIf { it != "[]" }
                ?: gradingDefaultsManager.getDefaultInventorySchemaJson(code),
        defaultCatalogId = default_publisher_id,
        defaultEditionYear = default_edition_year?.toInt(),
    )
}

/**
 * Converts a database Category_summary_view entity to a domain CategorySummaryModel.
 */
fun Category_summary_view.toDomainModel(gradingDefaultsManager: CategoryGradingDefaultsManager): CategorySummaryModel {
    return CategorySummaryModel(
        id = id,
        code = code,
        name = name,
        displayName = display_name,
        uiSchema = ui_schema,
        validationSchema = validation_schema,
        schemaDefinition = schema_definition ?: "[]",
        inventorySchemaDefinition =
            inventory_schema_definition?.takeIf { it != "[]" }
                ?: gradingDefaultsManager.getDefaultInventorySchemaJson(code),
        defaultCatalogId = default_publisher_id,
        defaultEditionYear = default_edition_year?.toInt(),
        createdAt = created_at,
        totalReferenceItems = total_reference_items,
        totalInventoryItems = total_inventory_items,
        ownedCount = owned_count,
        wantedCount = wanted_count,
        totalPurchaseCost = total_purchase_cost,
        totalCurrentValue = total_current_value,
    )
}

/**
 * Converts a database Condition_grade entity to a domain ConditionModel.
 */
fun Condition_grade.toDomainModel(): ConditionModel {
    return ConditionModel(
        id = id,
        code = code,
        description = description,
        categoryId = category_id,
        valueMultiplier = value_multiplier,
        marketState = market_state,
    )
}

/**
 * Converts a database Country entity to a domain CountryModel.
 */
fun Country.toDomainModel(): CountryModel {
    return CountryModel(
        id = id,
        name = name,
        code = code,
        displayName = display_name,
        defaultChannel = default_channel,
    )
}

/**
 * Converts a database Country_summary_view entity to a domain CountrySummaryModel.
 */
fun Country_summary_view.toDomainModel(): CountrySummaryModel {
    return CountrySummaryModel(
        id = id,
        name = name,
        code = code,
        displayName = display_name,
        createdAt = created_at,
        totalReferenceItems = total_reference_items,
        totalInventoryItems = total_inventory_items,
        ownedCount = owned_count,
        wantedCount = wanted_count,
        totalPurchaseCost = total_purchase_cost,
        totalCurrentValue = total_current_value,
    )
}

/**
 * Converts a database Country_denomination entity to a domain DenominationModel.
 */
fun Country_denomination.toDomainModel(): DenominationModel =
    DenominationModel(
        id = id,
        countryId = country_id,
        name = name,
        symbol = symbol,
        displayName = display_name,
        isSymbolPrefix = is_symbol_prefix == 1L,
        baseMultiplier = base_multiplier,
    )

/**
 * Converts a database Denomination_import_rule entity to a domain DenominationImportRuleModel.
 */
fun Denomination_import_rule.toDomainModel(): DenominationImportRuleModel =
    DenominationImportRuleModel(
        id = id,
        categoryId = category_id,
        countryId = country_id,
        importMatchString = import_match_string,
        targetDenominationId = target_denomination_id,
        valueMultiplier = value_multiplier,
        asFraction = as_fraction == 1L,
    )

/**
 * Converts a database Data_source entity to a domain DataSourceModel.
 */
fun Data_source.toDomainModel(): DataSourceModel =
    DataSourceModel(
        id = id,
        name = name,
        code = code,
    )
