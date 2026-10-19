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

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.dsl.ReportTheme
import org.edranor.omnix.feature.settings.presentation.SettingsViewState
import org.edranor.omnix.feature.settings.ui.AlbumEasyCustomFontsSettingsPanel
import org.edranor.omnix.theme.Dimens

/**
 * Settings tab for reports configuration including theme selection, safety confirmation thresholds,
 * performance warning limits, and custom page fonts.
 */
@Composable
fun SettingsReportsTab(
    state: SettingsViewState,
    onUpdateLargeReportWarningEnabled: (Boolean) -> Unit,
    onUpdateLargeReportThreshold: (Int) -> Unit,
    onUpdateDefaultReportTheme: (String) -> Unit = {},
    onUpdateOverrideReportTemplateTheme: (Boolean) -> Unit = {},
    onOpenThemesFolder: () -> Unit = {},
    onCreateSampleTheme: () -> Unit = {},
    onAddFont: (AlbumEasyCustomFont) -> Unit = {},
    onUpdateFont: (oldAlias: String, font: AlbumEasyCustomFont) -> Unit = { _, _ -> },
    onDeleteFont: (alias: String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
    ) {
        // Report Themes & Styling Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Report Themes & Styling",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Visual design themes, color palettes, and typography for generated PDF, HTML, and Markdown reports.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                val selectedTheme =
                    state.availableReportThemes.find { it.id == state.defaultReportTheme }
                        ?: ReportTheme.fromId(state.defaultReportTheme)

                // Default Theme Dropdown Row
                var themeDropdownExpanded by remember { mutableStateOf(false) }
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Default Report Theme",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Primary styling applied to reports unless specified otherwise.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Box {
                        OutlinedButton(
                            onClick = { themeDropdownExpanded = true },
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier =
                                        Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColor(selectedTheme.accentColor))
                                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape),
                                )
                                Text(selectedTheme.name)
                            }
                        }

                        DropdownMenu(
                            expanded = themeDropdownExpanded,
                            onDismissRequest = { themeDropdownExpanded = false },
                        ) {
                            state.availableReportThemes.forEach { theme ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Box(
                                                    modifier =
                                                        Modifier
                                                            .size(14.dp)
                                                            .clip(CircleShape)
                                                            .background(parseHexColor(theme.accentColor))
                                                            .border(
                                                                1.dp,
                                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                                                CircleShape,
                                                            ),
                                                )
                                                Box(
                                                    modifier =
                                                        Modifier
                                                            .size(14.dp)
                                                            .clip(CircleShape)
                                                            .background(parseHexColor(theme.surfaceColor))
                                                            .border(
                                                                1.dp,
                                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                                                CircleShape,
                                                            ),
                                                )
                                                Box(
                                                    modifier =
                                                        Modifier
                                                            .size(14.dp)
                                                            .clip(CircleShape)
                                                            .background(parseHexColor(theme.borderColor))
                                                            .border(
                                                                1.dp,
                                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                                                CircleShape,
                                                            ),
                                                )
                                            }
                                            Text(theme.name)
                                        }
                                    },
                                    onClick = {
                                        onUpdateDefaultReportTheme(theme.id)
                                        themeDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                // Override Template Theme Switch Row
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Always Use Default Theme",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Force this default theme across all templates, overriding any template-specified theme.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.overrideReportTemplateTheme,
                        onCheckedChange = onUpdateOverrideReportTemplateTheme,
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                // Theme Live Visual Preview Box
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Theme Preview",
                        style = MaterialTheme.typography.titleSmall,
                    )

                    val previewBg = parseHexColor(selectedTheme.surfaceColor)
                    val previewBorder = parseHexColor(selectedTheme.borderColor)
                    val previewAccent = parseHexColor(selectedTheme.accentColor)
                    val previewText = parseHexColor(selectedTheme.textColorPrimary)
                    val previewTextSecondary = parseHexColor(selectedTheme.textColorSecondary)
                    val previewZebra = parseHexColor(selectedTheme.zebraColor)

                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(selectedTheme.cardRadiusMm.dp.coerceIn(2.dp, 8.dp)))
                                .border(1.dp, previewBorder, RoundedCornerShape(selectedTheme.cardRadiusMm.dp.coerceIn(2.dp, 8.dp)))
                                .background(previewBg)
                                .padding(12.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Header bar with accent stripe
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier =
                                        Modifier
                                            .width(4.dp)
                                            .height(28.dp)
                                            .background(previewAccent, RoundedCornerShape(2.dp)),
                                )
                                Column {
                                    Text(
                                        text = "Sample Collection Report",
                                        color = previewText,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Theme: ${selectedTheme.name} • Font: ${selectedTheme.fontFamily} • Density: ${selectedTheme.tableDensity}",
                                        color = previewTextSecondary,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.sp,
                                    )
                                }
                            }

                            // Mini Table
                            Column(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, previewBorder, RoundedCornerShape(2.dp))
                                        .clip(RoundedCornerShape(2.dp)),
                            ) {
                                // Table Header
                                Row(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .background(previewZebra)
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("Item", color = previewText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("Country", color = previewText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("Condition", color = previewText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("Catalog #", color = previewText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                HorizontalDivider(color = previewBorder, thickness = 1.dp)
                                // Row 1
                                Row(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .background(previewBg)
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("Penny Black 1d", color = previewText, fontSize = 11.sp)
                                    Text("Great Britain", color = previewTextSecondary, fontSize = 11.sp)
                                    Text("Mint", color = previewTextSecondary, fontSize = 11.sp)
                                    Text("SG 1", color = previewAccent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                                HorizontalDivider(color = previewBorder.copy(alpha = 0.5f), thickness = 0.5.dp)
                                // Row 2 (Zebra)
                                Row(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .background(previewZebra)
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("Two Pence Blue", color = previewText, fontSize = 11.sp)
                                    Text("Great Britain", color = previewTextSecondary, fontSize = 11.sp)
                                    Text("Used", color = previewTextSecondary, fontSize = 11.sp)
                                    Text("SG 5", color = previewAccent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                // Custom Themes Folder Section
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Custom Theme JSON Files",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Add custom .json themes into your Config/Themes folder to create personalized palettes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onCreateSampleTheme,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text("Create Starter Theme")
                        }
                        OutlinedButton(
                            onClick = onOpenThemesFolder,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text("Open Folder")
                        }
                    }
                }
            }
        }

        // Reports & Generation Safety Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Safety & Performance",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Safety confirmation thresholds and performance limits for generating reports.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                // Warn on Large Reports Row
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Warn on Large Reports",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Require confirmation before generating reports with a large number of items to prevent long render times or memory pressure.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.largeReportWarningEnabled,
                        onCheckedChange = onUpdateLargeReportWarningEnabled,
                    )
                }

                if (state.largeReportWarningEnabled) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        thickness = 1.dp,
                    )

                    // Large Report Threshold Row
                    var thresholdDropdownExpanded by remember { mutableStateOf(false) }
                    val thresholdOptions = listOf(100, 250, 500, 1000, 2500, 5000)
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Large Report Item Threshold",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "Prompt for confirmation when a report matches or exceeds this number of items.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Box {
                            OutlinedButton(
                                onClick = { thresholdDropdownExpanded = true },
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text("${state.largeReportThreshold} items")
                            }

                            DropdownMenu(
                                expanded = thresholdDropdownExpanded,
                                onDismissRequest = { thresholdDropdownExpanded = false },
                            ) {
                                thresholdOptions.forEach { count ->
                                    DropdownMenuItem(
                                        text = { Text("$count items") },
                                        onClick = {
                                            onUpdateLargeReportThreshold(count)
                                            thresholdDropdownExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AlbumEasyCustomFontsSettingsPanel(
            customFonts = state.albumEasyCustomFonts,
            onAddFont = onAddFont,
            onUpdateFont = onUpdateFont,
            onDeleteFont = onDeleteFont,
        )
    }
}

private fun parseHexColor(
    hexString: String,
    fallback: Color = Color.Gray,
): Color {
    val clean = hexString.trim().removePrefix("#")
    return try {
        when (clean.length) {
            6 -> Color(clean.toLong(16) or 0xFF000000)
            8 -> Color(clean.toLong(16))
            3 -> {
                val r = clean.substring(0, 1).repeat(2)
                val g = clean.substring(1, 2).repeat(2)
                val b = clean.substring(2, 3).repeat(2)
                Color("$r$g$b".toLong(16) or 0xFF000000)
            }
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}
