/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui.tabs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.DetailFieldData
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.MarketStates
import org.edranor.omnix.feature.valuation.ui.ValuationWorkbenchSection
import org.edranor.omnix.feature.valuation.ui.resolveValuationViewModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.table.ColumnAlignment
import org.edranor.omnix.ui.components.table.DetailLayoutSettings

/**
 * Details tab for viewing structured, custom-schema, and dynamic fields of a [ReferenceItemModel].
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongMethod")
fun DetailsTab(
    item: ReferenceItemModel,
    detailSettings: DetailLayoutSettings? = null,
    onLoadImageBlob: suspend (String) -> ByteArray?,
    schema: List<FieldDefinition>,
    showCatalogsSection: Boolean = false,
    showTagsSection: Boolean = false,
    allTags: List<String> = emptyList(),
    onToggleTag: ((String, Boolean) -> Unit)? = null,
    tagsFieldName: String = "",
    aliases: List<String> = emptyList(),
    imageBackground: String = "white",
    columnAlignments: Map<String, ColumnAlignment> = emptyMap(),
    catalogBaselines: List<CatalogBaselineModel> = emptyList(),
    currencies: List<CurrencyModel> = emptyList(),
    onOpenValuationAssistant: (() -> Unit)? = null,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.paddingLarge, vertical = Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        val sectionsToRender =
            remember(schema, detailSettings, item) {
                computeDetailLayoutSections(schema, detailSettings, item)
            }

        val itemContext =
            remember(item) {
                Json.encodeToJsonElement(
                    ReferenceItemModel.serializer(),
                    item,
                ) as JsonObject
            }

        val panelRows = mutableListOf<List<DetailLayoutSection>>()
        var currentRow = mutableListOf<DetailLayoutSection>()
        var currentRowCols = 0

        sectionsToRender.forEach { sec ->
            val widthStr = if (sec.sectionName.equals("Images", ignoreCase = true)) "small" else "full"
            val cols =
                when (widthStr.lowercase()) {
                    "tiny" -> 2
                    "x-small" -> 3
                    "small" -> 4
                    "medium" -> 6
                    "large" -> 8
                    "x-large" -> 9
                    "full" -> 12
                    else -> 6
                }

            if (currentRowCols + cols > 12 && currentRow.isNotEmpty()) {
                panelRows.add(currentRow)
                currentRow = mutableListOf()
                currentRowCols = 0
            }
            currentRow.add(sec)
            currentRowCols += cols
        }
        if (currentRow.isNotEmpty()) {
            panelRows.add(currentRow)
        }

        panelRows.forEach { rowPanels ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
                verticalAlignment = Alignment.Top,
            ) {
                var rowTotalCols = 0
                rowPanels.forEach { sec ->
                    val wStr = if (sec.sectionName.equals("Images", ignoreCase = true)) "small" else "full"
                    val cols =
                        when (wStr.lowercase()) {
                            "tiny" -> 2
                            "x-small" -> 3
                            "small" -> 4
                            "medium" -> 6
                            "large" -> 8
                            "x-large" -> 9
                            "full" -> 12
                            else -> 6
                        }
                    rowTotalCols += cols

                    Box(modifier = Modifier.weight(cols.toFloat())) {
                        val items =
                            sec.fields.map {
                                resolveDetailFieldValue(it.first, it.second, item, schema, detailSettings, columnAlignments, itemContext)
                            }
                        val secLabel = sec.sectionDefinition.label ?: sec.sectionName
                        DetailSection(
                            title = resolveDetailTitle(secLabel, item, schema, detailSettings),
                            items = items,
                            refItem = item,
                            onLoadImageBlob = onLoadImageBlob,
                            columns =
                                if (cols >= 8) {
                                    3
                                } else if (cols >= 6) {
                                    2
                                } else {
                                    1
                                },
                            imageBackground = imageBackground,
                        )
                    }
                }

                if (rowTotalCols < 12) {
                    Spacer(modifier = Modifier.weight((12 - rowTotalCols).toFloat()))
                }
            }
        }

        if (showCatalogsSection) {
            if (item.allCatalogs.isNotEmpty()) {
                val maxLabelLen = item.allCatalogs.maxOfOrNull { it.name.length } ?: 0
                val catalogLabelWidth = maxOf(48.dp, (maxLabelLen * 9 + 12).dp).coerceAtMost(140.dp)
                DetailSection(
                    title = "Catalog References",
                    items = item.allCatalogs.sortedBy { it.name }.map { DetailFieldData(it.name, it.value, "small", alignment = "left") },
                    columns = 3,
                    arrangeVertically = false,
                    labelWidth = catalogLabelWidth,
                )
            } else {
                Text("No catalog references available", style = MaterialTheme.typography.bodyLarge)
            }

            val resolvedValuationViewModel = resolveValuationViewModel()
            if (resolvedValuationViewModel != null) {
                HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))
                ValuationWorkbenchSection(
                    item = item,
                    currencies = currencies,
                    viewModel = resolvedValuationViewModel,
                    onOpenValuationAssistant = onOpenValuationAssistant,
                )
            } else if (catalogBaselines.isNotEmpty()) {
                Spacer(Modifier.height(Dimens.paddingSmall))
                DetailSection(
                    title = "Catalog Baselines",
                    items =
                        catalogBaselines.map { baseline ->
                            val stateLabel = MarketStates.displayName(baseline.marketState)
                            val label = "${baseline.catalogSource.ifBlank { "Catalog" }} ($stateLabel)"
                            val formattedPrice = formatCatalogPrice(baseline.catalogValue, baseline.currencyCode)
                            DetailFieldData(label, formattedPrice, "small", alignment = "left")
                        },
                    columns = 3,
                    arrangeVertically = false,
                )
            }
        }

        if (showTagsSection) {
            TagsSection(item, allTags, onToggleTag = null, tagsFieldName, aliases, showUnassigned = false)
        }
    }
}
