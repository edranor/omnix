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

package org.edranor.omnix.feature.storefront.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.feature.storefront.domain.BulkPublishChannelMode
import org.edranor.omnix.feature.storefront.domain.BulkPublishPlan
import org.edranor.omnix.feature.storefront.domain.BulkPublishProgress
import org.edranor.omnix.feature.storefront.domain.BulkPublishResult
import org.edranor.omnix.feature.storefront.domain.BulkPublishStorefrontUseCase
import org.edranor.omnix.feature.storefront.domain.SalesChannelRegistry
import org.edranor.omnix.feature.storefront.domain.StorefrontTargetChannel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.OmnixDialogSurface
import org.koin.compose.koinInject

@Composable
fun BulkPublishStorefrontDialog(
    showDialog: Boolean,
    items: List<InventoryItemDetailsModel>,
    onDismissRequest: () -> Unit,
    useCase: BulkPublishStorefrontUseCase,
    settingsRepository: SettingsRepository,
    salesChannelRegistry: SalesChannelRegistry = koinInject(),
    onPublishCompleted: (BulkPublishResult) -> Unit,
) {
    if (!showDialog) return

    val scope = rememberCoroutineScope()
    val storefrontUrl by settingsRepository.storefrontUrl.collectAsState()
    val apiToken by settingsRepository.storefrontApiToken.collectAsState()
    val channels by salesChannelRegistry.channels.collectAsState()

    var useCountryDefaults by remember { mutableStateOf(true) }
    var overrideChannelId by remember { mutableStateOf("EBAY") }
    var keepRestrictedDirect by remember { mutableStateOf(true) }

    var plan by remember { mutableStateOf<BulkPublishPlan?>(null) }
    var isCalculatingPlan by remember { mutableStateOf(true) }

    var isPublishing by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<BulkPublishProgress?>(null) }
    var publishResult by remember { mutableStateOf<BulkPublishResult?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Re-calculate plan whenever mode or items change
    LaunchedEffect(items, useCountryDefaults, overrideChannelId, keepRestrictedDirect) {
        isCalculatingPlan = true
        val (targetChannel, customName) =
            when (overrideChannelId.uppercase()) {
                "DIRECT" -> StorefrontTargetChannel.DIRECT to null
                "EBAY" -> StorefrontTargetChannel.EBAY to null
                "COLNECT" -> StorefrontTargetChannel.COLNECT to null
                else -> StorefrontTargetChannel.DIRECT to overrideChannelId.uppercase()
            }
        val mode =
            if (useCountryDefaults) {
                BulkPublishChannelMode.CountryDefault
            } else {
                BulkPublishChannelMode.Override(targetChannel, customName)
            }
        plan = useCase.preparePlan(items, mode, keepRestrictedDirect)
        isCalculatingPlan = false
    }

    Dialog(
        onDismissRequest = {
            if (!isPublishing) onDismissRequest()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        OmnixDialogSurface(
            modifier = Modifier.width(620.dp).padding(Dimens.paddingLarge),
        ) {
            Column(
                modifier = Modifier.padding(Dimens.paddingLarge).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                // Header
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Storefront,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(modifier = Modifier.width(Dimens.paddingMedium))
                    Column {
                        Text(
                            text = if (items.size == 1) "Publish to Storefront" else "Bulk Publish to Storefront",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (items.size == 1) "1 item selected" else "${items.size} item(s) selected from current filter",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider()

                if (storefrontUrl.isBlank() || apiToken.isBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(Dimens.paddingMedium), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                            Text(
                                text = "Storefront is not configured. Please enter your Base URL and API Token in Settings -> Storefront.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onDismissRequest) { Text("Close") }
                    }
                    return@Column
                }

                val res = publishResult
                if (res != null) {
                    // Completion View
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(Dimens.paddingLarge),
                            verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                Text("Publishing Complete", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Text("Successfully published ${res.successCount} of ${res.totalProcessed} items.")
                            if (res.failedCount > 0) {
                                Text("${res.failedCount} items failed to publish.", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Button(onClick = {
                            onPublishCompleted(res)
                            onDismissRequest()
                        }) {
                            Text("Done")
                        }
                    }
                    return@Column
                }

                if (isPublishing) {
                    // Running View
                    val p = progress
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.paddingLarge),
                        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                    ) {
                        Text(
                            text = "Publishing items to Storefront...",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (p != null) {
                            val progressFloat = if (p.totalCount > 0) p.currentIndex.toFloat() / p.totalCount else 0f
                            LinearProgressIndicator(
                                progress = { progressFloat },
                                modifier = Modifier.fillMaxWidth().height(8.dp),
                            )
                            Text(
                                text = "Item ${p.currentIndex} of ${p.totalCount}: ${p.currentTitle}",
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium)) {
                                Text(
                                    "Success: ${p.successCount}",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium,
                                )
                                if (p.failedCount > 0) {
                                    Text(
                                        "Failed: ${p.failedCount}",
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                    return@Column
                }

                // Eligibility Summary
                val currentPlan = plan
                if (isCalculatingPlan) {
                    Box(modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                } else if (currentPlan != null) {
                    val p = currentPlan
                    val eligibleCount = p.eligibleItems.size
                    val skippedCount = p.skippedItems.size

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(Dimens.paddingMedium),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Ready to publish: $eligibleCount items",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (skippedCount > 0) {
                                Text(
                                    text = "$skippedCount skipped (sold, wanted, or missing all photos)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (p.copyrightRestrictedImageCount > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(Dimens.paddingMedium),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                Column {
                                    Text(
                                        text = "Copyright Notice",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    )
                                    Text(
                                        text =
                                            if (p.copyrightRestrictedImageCount == 1) {
                                                "This item contains images flagged as third-party copyrighted. Please ensure you have the appropriate copyright permissions or rights before syndicating externally."
                                            } else {
                                                "${p.copyrightRestrictedImageCount} item(s) contain images flagged as third-party copyrighted. Please ensure you have the appropriate copyright permissions or rights before syndicating externally."
                                            },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    )
                                }
                            }
                        }
                    }

                    // Mode 1: Use Country Defaults
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color =
                            if (useCountryDefaults) {
                                MaterialTheme.colorScheme.primaryContainer.copy(
                                    alpha = 0.15f,
                                )
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.dp,
                                    color =
                                        if (useCountryDefaults) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant.copy(
                                                alpha = 0.5f,
                                            )
                                        },
                                    shape = RoundedCornerShape(8.dp),
                                )
                                .clickable { useCountryDefaults = true }
                                .padding(Dimens.paddingMedium),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (useCountryDefaults) Icons.Outlined.RadioButtonChecked else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (useCountryDefaults) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                Text(
                                    text = "Use Country Defaults (Recommended)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = "Each item is routed to its country's default channel (e.g. eBay for unrestricted countries, Direct for sanctioned countries).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 28.dp),
                            )
                        }
                    }

                    // Mode 2: Override Channel
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color =
                            if (!useCountryDefaults) {
                                MaterialTheme.colorScheme.primaryContainer.copy(
                                    alpha = 0.15f,
                                )
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.dp,
                                    color =
                                        if (!useCountryDefaults) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant.copy(
                                                alpha = 0.5f,
                                            )
                                        },
                                    shape = RoundedCornerShape(8.dp),
                                )
                                .clickable { useCountryDefaults = false }
                                .padding(Dimens.paddingMedium),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (!useCountryDefaults) Icons.Outlined.RadioButtonChecked else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (!useCountryDefaults) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                Text(
                                    text = "Override Channel for Entire Selection",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            if (!useCountryDefaults) {
                                Column(
                                    modifier = Modifier.padding(start = 28.dp),
                                    verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                                ) {
                                    val currentChannelObj = channels.find { it.id.equals(overrideChannelId, ignoreCase = true) }
                                    val currentLabel = currentChannelObj?.displayName ?: overrideChannelId
                                    var dropdownExpanded by remember { mutableStateOf(false) }

                                    DesktopDropdownField(
                                        label = "Target Channel",
                                        value = currentLabel,
                                        expanded = dropdownExpanded,
                                        onExpandedChange = { dropdownExpanded = it },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        channels.forEach { ch ->
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Text(ch.displayName, fontWeight = FontWeight.Medium)
                                                        if (ch.description.isNotBlank()) {
                                                            Text(
                                                                ch.description,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            )
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    overrideChannelId = ch.id
                                                    dropdownExpanded = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Sanctions Safeguard Warning (if eBay selected and restricted countries present)
                    val showsSanctionsWarning = (!useCountryDefaults && overrideChannelId.uppercase() == "EBAY" && p.restrictedCountryCount > 0)
                    if (showsSanctionsWarning) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(Dimens.paddingMedium),
                                verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                    Text(
                                        text = "Sanctions Safeguard Warning",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                                Text(
                                    text = "This selection includes ${p.restrictedCountryCount} item(s) from restricted jurisdictions (${p.restrictedCountryNames.joinToString()}). eBay policy strictly prohibits listing collectibles from sanctioned countries.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = keepRestrictedDirect,
                                        onCheckedChange = { keepRestrictedDirect = it },
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Keep restricted countries as Direct (Recommended)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }

                    // Channel Breakdown Summary
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(Dimens.paddingMedium), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Planned Publishing Dispatch:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            p.channelCounts.forEach { (chId, count) ->
                                val chDisplay = channels.find { it.id.equals(chId, ignoreCase = true) }?.displayName ?: chId
                                val restrictedNote =
                                    if (chId.equals("DIRECT", ignoreCase = true) && p.restrictedCountryCount > 0) {
                                        " (includes ${p.restrictedCountryCount} from ${p.restrictedCountryNames.joinToString()})"
                                    } else {
                                        ""
                                    }
                                Text("• $chDisplay: $count items$restrictedNote", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                errorMessage?.let { msg ->
                    Text(text = msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = Dimens.paddingSmall),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(onClick = onDismissRequest) {
                        Text("Cancel")
                    }

                    val eligibleTotal = plan?.eligibleItems?.size ?: 0
                    Button(
                        onClick = {
                            val eligibleCandidates = plan?.eligibleItems ?: return@Button
                            if (eligibleCandidates.isEmpty()) return@Button

                            isPublishing = true
                            errorMessage = null
                            scope.launch {
                                try {
                                    val res =
                                        useCase.executePublish(
                                            candidates = eligibleCandidates,
                                            onProgress = { p -> progress = p },
                                        )
                                    publishResult = res
                                } catch (ce: kotlinx.coroutines.CancellationException) {
                                    throw ce
                                } catch (e: Exception) {
                                    errorMessage = "Publishing error: ${e.message}"
                                } finally {
                                    isPublishing = false
                                }
                            }
                        },
                        enabled = !isCalculatingPlan && eligibleTotal > 0,
                    ) {
                        Text(if (eligibleTotal > 0) "Publish $eligibleTotal Items" else "Publish Items")
                    }
                }
            }
        }
    }
}
