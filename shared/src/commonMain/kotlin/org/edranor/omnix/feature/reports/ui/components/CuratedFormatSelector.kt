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

package org.edranor.omnix.feature.reports.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.edranor.omnix.feature.reports.domain.ReportFormatDescriptor
import org.edranor.omnix.feature.reports.domain.ReportOutputFormat

/**
 * Returns the contextual icon representing a given report format.
 */
fun formatIcon(format: ReportOutputFormat): ImageVector =
    when (format) {
        ReportOutputFormat.PDF -> Icons.Outlined.PictureAsPdf
        ReportOutputFormat.HTML, ReportOutputFormat.MARKDOWN -> Icons.Outlined.Description
        ReportOutputFormat.CSV, ReportOutputFormat.JSON, ReportOutputFormat.TEXT -> Icons.Outlined.DataObject
        ReportOutputFormat.PLUGIN -> Icons.Outlined.Code
    }

/**
 * Returns the contextual icon representing a given report format descriptor.
 */
fun formatIcon(descriptor: ReportFormatDescriptor): ImageVector =
    if (descriptor.isPlugin) {
        Icons.Outlined.Code
    } else {
        descriptor.coreFormat?.let { formatIcon(it) } ?: Icons.Outlined.DataObject
    }

/**
 * Categorized dropdown selector displaying curated output format descriptors (core formats + plugin exporters).
 */
@Composable
fun CuratedFormatDescriptorDropdown(
    selectedDescriptor: ReportFormatDescriptor,
    onDescriptorSelected: (ReportFormatDescriptor) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Output Format",
    availableDescriptors: List<ReportFormatDescriptor>,
    enabled: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 3.dp),
        )

        Box {
            Surface(
                shape = RoundedCornerShape(6.dp),
                border =
                    BorderStroke(
                        1.dp,
                        if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    ),
                color = MaterialTheme.colorScheme.surface,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .clickable(enabled = enabled) { expanded = !expanded },
            ) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = formatIcon(selectedDescriptor),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = selectedDescriptor.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        FormatBadge(selectedDescriptor.extension)
                    }

                    Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.widthIn(min = 360.dp, max = 460.dp),
            ) {
                val effectiveDescriptors = if (availableDescriptors.isNotEmpty()) availableDescriptors else listOf(selectedDescriptor)
                val grouped = effectiveDescriptors.groupBy { it.category }

                grouped.entries.forEachIndexed { index, (category, descriptors) ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        )
                    }

                    // Category Header
                    Text(
                        text = category.displayName.uppercase(),
                        style =
                            MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                            ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )

                    for (desc in descriptors) {
                        val isSelected = desc.id == selectedDescriptor.id
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            imageVector = formatIcon(desc),
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Column {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = desc.displayName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                )
                                                FormatBadge(desc.extension)
                                            }
                                            Text(
                                                text = desc.description,
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }

                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            },
                            onClick = {
                                onDescriptorSelected(desc)
                                expanded = false
                            },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Categorized dropdown selector displaying curated output formats with extensions and descriptions.
 */
@Composable
fun CuratedFormatDropdown(
    selectedFormat: ReportOutputFormat,
    onFormatSelected: (ReportOutputFormat) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Output Format",
    availableFormats: List<ReportOutputFormat> = ReportOutputFormat.entries.filter { it != ReportOutputFormat.PLUGIN },
    enabled: Boolean = true,
) {
    val descriptors = availableFormats.map { ReportFormatDescriptor.fromCore(it) }
    val selectedDesc = descriptors.firstOrNull { it.coreFormat == selectedFormat } ?: descriptors.first()
    CuratedFormatDescriptorDropdown(
        selectedDescriptor = selectedDesc,
        onDescriptorSelected = { desc ->
            desc.coreFormat?.let { onFormatSelected(it) }
        },
        modifier = modifier,
        label = label,
        availableDescriptors = descriptors,
        enabled = enabled,
    )
}

/**
 * Compact pill badge displaying file extensions (.pdf, .html, etc.).
 */
@Composable
fun FormatBadge(
    extension: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))
                .padding(horizontal = 5.dp, vertical = 1.dp),
    ) {
        Text(
            text = extension,
            style =
                MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                ),
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Compact pill badge displaying format extension given a ReportOutputFormat.
 */
@Composable
fun FormatBadge(
    format: ReportOutputFormat,
    modifier: Modifier = Modifier,
) {
    FormatBadge(extension = format.extension, modifier = modifier)
}

/**
 * Row of quick-format chips organized by category for fast switching in run dialogs.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CuratedFormatChipSelector(
    selectedFormat: ReportOutputFormat,
    onFormatSelected: (ReportOutputFormat) -> Unit,
    modifier: Modifier = Modifier,
    availableFormats: List<ReportOutputFormat> = ReportOutputFormat.entries,
    enabled: Boolean = true,
) {
    val formats = if (availableFormats.isNotEmpty()) availableFormats else ReportOutputFormat.entries
    Column(modifier = modifier) {
        Text(
            text = "Target Format",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp),
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            formats.forEach { format ->
                val isSelected = format == selectedFormat
                val shape = RoundedCornerShape(8.dp)

                val bgColor =
                    if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    }

                val borderColor =
                    if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    }

                val contentColor =
                    if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }

                Row(
                    modifier =
                        Modifier
                            .clip(shape)
                            .background(bgColor)
                            .border(1.dp, borderColor, shape)
                            .clickable(enabled = enabled) { onFormatSelected(format) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = formatIcon(format),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = format.displayName,
                        style =
                            MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            ),
                        color = contentColor,
                    )
                    FormatBadge(format.extension)
                }
            }
        }
    }
}

/**
 * Interactive checklist allowing report authors to curate which output formats
 * (both core built-ins and plugin exporters) are supported and presented to runners.
 */
@Composable
fun CuratedFormatDescriptorChecklist(
    selectedKeys: Set<String>,
    onKeysChanged: (Set<String>) -> Unit,
    defaultKey: String,
    onDefaultKeyChanged: (String) -> Unit,
    availableDescriptors: List<ReportFormatDescriptor>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Supported Output Formats",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Curate which formats can be selected when running this report (${selectedKeys.size} enabled)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = { onKeysChanged(availableDescriptors.map { it.id }.toSet()) },
                    enabled = enabled && selectedKeys.size < availableDescriptors.size,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                    Text("Select All", style = MaterialTheme.typography.labelSmall)
                }
                TextButton(
                    onClick = {
                        onKeysChanged(setOf(defaultKey))
                    },
                    enabled = enabled && selectedKeys.size > 1,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                    Text("Default Only", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        val grouped = availableDescriptors.groupBy { it.category }

        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surface),
        ) {
            grouped.entries.forEachIndexed { groupIndex, (category, descriptors) ->
                if (groupIndex > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                }

                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(
                        text = category.displayName.uppercase(),
                        style =
                            MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                            ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )

                    descriptors.forEach { desc ->
                        val isChecked = desc.id in selectedKeys
                        val isDefault = desc.id == defaultKey

                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(enabled = enabled) {
                                        if (isChecked) {
                                            if (selectedKeys.size > 1) {
                                                val updated = selectedKeys - desc.id
                                                onKeysChanged(updated)
                                                if (isDefault) {
                                                    onDefaultKeyChanged(updated.first())
                                                }
                                            }
                                        } else {
                                            onKeysChanged(selectedKeys + desc.id)
                                        }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        if (checked) {
                                            onKeysChanged(selectedKeys + desc.id)
                                        } else if (selectedKeys.size > 1) {
                                            val updated = selectedKeys - desc.id
                                            onKeysChanged(updated)
                                            if (isDefault) {
                                                onDefaultKeyChanged(updated.first())
                                            }
                                        }
                                    },
                                    enabled = enabled && (!isChecked || selectedKeys.size > 1),
                                    modifier = Modifier.size(20.dp),
                                )

                                Icon(
                                    imageVector = formatIcon(desc),
                                    contentDescription = null,
                                    tint =
                                        if (isChecked) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                                alpha = 0.6f,
                                            )
                                        },
                                    modifier = Modifier.size(16.dp),
                                )

                                Text(
                                    text = desc.displayName,
                                    style =
                                        MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isChecked) FontWeight.Medium else FontWeight.Normal,
                                        ),
                                    color = if (isChecked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                FormatBadge(desc.extension)

                                Spacer(modifier = Modifier.width(4.dp))

                                Text(
                                    text = desc.description,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                            }

                            if (isDefault) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.padding(start = 8.dp),
                                ) {
                                    Text(
                                        text = "DEFAULT",
                                        style =
                                            MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            } else if (isChecked && enabled) {
                                TextButton(
                                    onClick = { onDefaultKeyChanged(desc.id) },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                    modifier = Modifier.height(24.dp).padding(start = 8.dp),
                                ) {
                                    Text(
                                        "Set Default",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive checklist allowing report authors to curate which output formats
 * are supported and presented to runners at execution time.
 */
@Composable
fun CuratedFormatChecklist(
    selectedFormats: Set<ReportOutputFormat>,
    onFormatsChanged: (Set<ReportOutputFormat>) -> Unit,
    defaultFormat: ReportOutputFormat,
    onDefaultFormatChanged: (ReportOutputFormat) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val descriptors =
        ReportOutputFormat.entries
            .filter { it != ReportOutputFormat.PLUGIN }
            .map { ReportFormatDescriptor.fromCore(it) }
    CuratedFormatDescriptorChecklist(
        selectedKeys = selectedFormats.map { it.name }.toSet(),
        onKeysChanged = { keys ->
            onFormatsChanged(
                keys.mapNotNull { k ->
                    try {
                        ReportOutputFormat.valueOf(k)
                    } catch (_: Exception) {
                        null
                    }
                }.toSet(),
            )
        },
        defaultKey = defaultFormat.name,
        onDefaultKeyChanged = { k ->
            try {
                onDefaultFormatChanged(ReportOutputFormat.valueOf(k))
            } catch (_: Exception) {
            }
        },
        availableDescriptors = descriptors,
        modifier = modifier,
        enabled = enabled,
    )
}
