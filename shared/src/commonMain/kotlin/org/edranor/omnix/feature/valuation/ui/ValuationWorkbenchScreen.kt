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

package org.edranor.omnix.feature.valuation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.valuation.presentation.ValuationToolsViewModel
import org.koin.compose.viewmodel.koinViewModel

/**
 * Top-level `Tools > Valuation Workbench` screen providing:
 * 1. 80/20 Triage Queue
 * 2. Realization % & Bulk-Floor Rules with safe Batch Apply Preview
 * 3. Inline Quick-Pricing Grid for rapid manual state baseline entry
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun ValuationWorkbenchScreen(
    onBack: () -> Unit,
    onOpenReferenceItem: (String) -> Unit,
    viewModel: ValuationToolsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("80/20 Triage", "Rules & Batch Apply", "Quick-Pricing Grid")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Valuation Workbench", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        ) {
            state.statusMessage?.let { msg ->
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(msg, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { viewModel.clearStatusMessage() }) {
                            Text("Dismiss")
                        }
                    }
                }
            }

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label) },
                    )
                }
            }

            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                when (selectedTab) {
                    0 ->
                        ValuationTriageTab(
                            triageItems = state.triageItems,
                            onApplyMeltFloor = { viewModel.applyMeltFloorToItem(it) },
                            onOpenReferenceItem = onOpenReferenceItem,
                        )
                    1 ->
                        ValuationRulesBatchTab(
                            state = state,
                            onSaveRule = { viewModel.saveRule(it) },
                            onDeleteRule = { viewModel.deleteRule(it) },
                            onApplyAllApplicable = { viewModel.applyBatchPreview() },
                        )
                    else ->
                        QuickPricingGridTab(
                            state = state,
                            onSearchChange = { query, categoryId, countryId ->
                                viewModel.updateQuickPricingSearch(query, categoryId, countryId)
                            },
                            fetchSuggestions = { field, prefix ->
                                viewModel.fetchQuickPricingSuggestions(field, prefix)
                            },
                            fetchMatchCount = { query -> viewModel.fetchQuickPricingMatchCount(query) },
                            onSaveBaseline = { refId, mState, value, curr, source ->
                                viewModel.saveQuickBaseline(refId, mState, value, curr, source)
                            },
                            onSaveBaselinesBatch = { baselines ->
                                viewModel.saveQuickBaselinesBatch(baselines)
                            },
                            onOpenReferenceItem = onOpenReferenceItem,
                        )
                }
            }
        }
    }
}
