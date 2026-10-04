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

package org.edranor.omnix.feature.settings.ui.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.reports.data.ReportsRepository
import org.edranor.omnix.feature.reports.domain.ReportDefinitionModel
import org.edranor.omnix.feature.reports.domain.ReportTriggerEvents
import org.edranor.omnix.feature.reports.domain.TriggerEventDefinition
import org.edranor.omnix.ui.components.TooltipIconButton
import org.koin.compose.koinInject

/**
 * Settings tab for configuring automated report triggers mapped to application lifecycle events.
 */
@Composable
fun SettingsReportTriggersTab(
    modifier: Modifier = Modifier,
    reportsRepository: ReportsRepository = koinInject(),
) {
    val allReports by reportsRepository.getAllReportDefinitions().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var attachingEvent by remember { mutableStateOf<TriggerEventDefinition?>(null) }

    val collectionEvents =
        listOf(
            ReportTriggerEvents.CATALOG_CHANGED,
            ReportTriggerEvents.INVENTORY_CHANGED,
            ReportTriggerEvents.IMAGES_CHANGED,
        )

    val systemEvents =
        listOf(
            ReportTriggerEvents.IMPORT_COMPLETED,
            ReportTriggerEvents.BACKUP_COMPLETED,
        )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Column 1: Catalog & Collection Events Card
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Catalog & Collection Triggers",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Automatically execute reports when items, conditions, or gallery images change.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                collectionEvents.forEachIndexed { index, eventDef ->
                    TriggerEventRow(
                        eventDef = eventDef,
                        reports = allReports.filter { it.triggerEvents.contains(eventDef.id) },
                        onAddReport = { attachingEvent = eventDef },
                        onRemoveReport = { report ->
                            scope.launch {
                                val updated = report.triggerEvents - eventDef.id
                                reportsRepository.setTriggerEventsForReport(report.id, updated)
                            }
                        },
                    )

                    if (index < collectionEvents.size - 1) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            thickness = 1.dp,
                        )
                    }
                }
            }
        }

        // Column 2: Transfer & Maintenance Events Card
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Transfer & Maintenance Triggers",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Automatically execute reports when imports or database backups complete.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                systemEvents.forEachIndexed { index, eventDef ->
                    TriggerEventRow(
                        eventDef = eventDef,
                        reports = allReports.filter { it.triggerEvents.contains(eventDef.id) },
                        onAddReport = { attachingEvent = eventDef },
                        onRemoveReport = { report ->
                            scope.launch {
                                val updated = report.triggerEvents - eventDef.id
                                reportsRepository.setTriggerEventsForReport(report.id, updated)
                            }
                        },
                    )

                    if (index < systemEvents.size - 1) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            thickness = 1.dp,
                        )
                    }
                }
            }
        }
    }

    // Attachment Dialog
    attachingEvent?.let { eventDef ->
        val availableReports = allReports.filter { !it.triggerEvents.contains(eventDef.id) }

        AlertDialog(
            onDismissRequest = { attachingEvent = null },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Attach Report to Event", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = eventDef.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            },
            text = {
                if (availableReports.isEmpty()) {
                    Text(
                        text = "All configured reports are already attached to this event.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                        ) {
                            availableReports.forEachIndexed { index, report ->
                                Row(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Description,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = report.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                    }

                                    FilledTonalButton(
                                        onClick = {
                                            scope.launch {
                                                val updated = report.triggerEvents + eventDef.id
                                                reportsRepository.setTriggerEventsForReport(report.id, updated)
                                                attachingEvent = null
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    ) {
                                        Text("Attach", style = MaterialTheme.typography.labelSmall)
                                    }
                                }

                                if (index < availableReports.size - 1) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                        thickness = 1.dp,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { attachingEvent = null }) {
                    Text("Close")
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TriggerEventRow(
    eventDef: TriggerEventDefinition,
    reports: List<ReportDefinitionModel>,
    onAddReport: () -> Unit,
    onRemoveReport: (ReportDefinitionModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Event Row Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = eventDef.name,
                    style = MaterialTheme.typography.titleSmall,
                )
                if (eventDef.description.isNotBlank()) {
                    Text(
                        text = eventDef.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            FilledTonalButton(
                onClick = onAddReport,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Attach Report",
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add", style = MaterialTheme.typography.labelSmall)
            }
        }

        // Bound Reports or Empty State
        if (reports.isEmpty()) {
            Text(
                text = "No automated reports bound to this event.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        } else {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                reports.forEach { report ->
                    Box(
                        modifier =
                            Modifier
                                .background(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = MaterialTheme.shapes.small,
                                )
                                .border(
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    shape = MaterialTheme.shapes.small,
                                )
                                .padding(start = 8.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = report.name,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            TooltipIconButton(
                                text = "Remove ${report.name} from trigger",
                                onClick = { onRemoveReport(report) },
                                modifier = Modifier.size(20.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Remove ${report.name} from trigger",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
