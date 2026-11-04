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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import kotlinx.coroutines.launch
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.storefront.data.StorefrontApiClient
import org.edranor.omnix.feature.storefront.domain.StorefrontSyncOrchestrator
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField

/**
 * Selling and Omnix BackOffice connection tab in settings.
 *
 * @param settingsRepository Repository for persisting connection preferences.
 * @param syncOrchestrator Orchestrator handling background inventory sync.
 * @param apiClient Client for communicating with BackOffice and Storefront services.
 * @param database Optional Omnix database reference.
 * @param modifier Composable modifier.
 */
@Composable
fun SettingsSellingTab(
    settingsRepository: SettingsRepository,
    syncOrchestrator: StorefrontSyncOrchestrator,
    apiClient: StorefrontApiClient,
    database: org.edranor.omnix.database.OmnixDatabase? = null,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()

    val isSellingEnabled by settingsRepository.isSellingEnabled.collectAsState()
    val primaryUrl by settingsRepository.storefrontUrl.collectAsState()
    val alternateUrl by settingsRepository.storefrontAlternateUrl.collectAsState()
    val apiToken by settingsRepository.storefrontApiToken.collectAsState()
    val currentInterval by settingsRepository.storefrontSyncIntervalMinutes.collectAsState()

    var primaryUrlInput by remember(primaryUrl) { mutableStateOf(primaryUrl) }
    var alternateUrlInput by remember(alternateUrl) { mutableStateOf(alternateUrl) }
    var tokenInput by remember(apiToken) { mutableStateOf(apiToken) }

    var isTestingConnection by remember { mutableStateOf(false) }
    var connectionTestStatus by remember { mutableStateOf<String?>(null) }
    var connectionTestSuccess by remember { mutableStateOf<Boolean?>(null) }

    var isOpeningBackoffice by remember { mutableStateOf(false) }
    var openBackofficeStatus by remember { mutableStateOf<String?>(null) }
    var openBackofficeSuccess by remember { mutableStateOf<Boolean?>(null) }

    val intervalOptions =
        remember {
            listOf(
                0 to "Manual Only (Background Sync Disabled)",
                5 to "Every 5 minutes",
                15 to "Every 15 minutes (Recommended)",
                30 to "Every 30 minutes",
                60 to "Every 60 minutes",
            )
        }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        // Toggle Card: Enable Selling Integration
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Enable Selling Integration",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text =
                            "Activates commercial operations, marketplace publishing (Storefront, eBay, Colnect), " +
                                "and the Selling panel in inventory.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(Dimens.paddingMedium))
                Switch(
                    checked = isSellingEnabled,
                    onCheckedChange = { settingsRepository.updateSellingEnabled(it) },
                )
            }
        }

        if (!isSellingEnabled) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Selling integration is currently disabled. Toggle the switch above to connect to Omnix BackOffice and enable selling features.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return
        }

        // BackOffice Connection Settings Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Storefront,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "Omnix BackOffice Connection",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Text(
                    text =
                        "Configure connectivity to the Omnix BackOffice daemon or remote showcase server. " +
                            "BackOffice manages SKUs, marketplace syndication, and fulfillment.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                DesktopFormField(
                    label = "Primary BackOffice URL",
                    value = primaryUrlInput,
                    onValueChange = {
                        primaryUrlInput = it
                        settingsRepository.updateStorefrontUrl(it)
                    },
                    placeholder = "http://127.0.0.1:8090",
                    modifier = Modifier.fillMaxWidth(),
                )

                DesktopFormField(
                    label = "Alternate Publish Queue URL (Optional)",
                    value = alternateUrlInput,
                    onValueChange = {
                        alternateUrlInput = it
                        settingsRepository.updateStorefrontAlternateUrl(it)
                    },
                    placeholder = "https://coins.example.co.uk",
                    modifier = Modifier.fillMaxWidth(),
                )

                DesktopFormField(
                    label = "API Bearer Token",
                    value = tokenInput,
                    onValueChange = {
                        tokenInput = it
                        settingsRepository.updateStorefrontApiToken(it)
                    },
                    placeholder = "Enter your secret API bearer token",
                    modifier = Modifier.fillMaxWidth(),
                )

                val currentOptionLabel = intervalOptions.find { it.first == currentInterval }?.second ?: "Every 15 minutes (Recommended)"
                var intervalDropdownExpanded by remember { mutableStateOf(false) }

                DesktopDropdownField(
                    label = "Sync Polling Interval",
                    value = currentOptionLabel,
                    expanded = intervalDropdownExpanded,
                    onExpandedChange = { intervalDropdownExpanded = it },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    intervalOptions.forEach { (mins, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                settingsRepository.updateStorefrontSyncIntervalMinutes(mins)
                                intervalDropdownExpanded = false
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = {
                            isTestingConnection = true
                            connectionTestStatus = null
                            openBackofficeStatus = null
                            scope.launch {
                                val target = primaryUrlInput.ifBlank { "http://127.0.0.1:8090" }
                                val res = apiClient.getHealth(target, tokenInput)
                                isTestingConnection = false
                                if (res.isSuccess) {
                                    val health = res.getOrThrow()
                                    connectionTestSuccess = true
                                    connectionTestStatus = "Connected to ${health.role ?: "service"} (v${health.version ?: "1.0"}) at $target"
                                } else {
                                    connectionTestSuccess = false
                                    connectionTestStatus = "Connection failed: ${res.exceptionOrNull()?.message ?: "Unreachable"}"
                                }
                            }
                        },
                        enabled = !isTestingConnection && !isOpeningBackoffice,
                    ) {
                        if (isTestingConnection) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text("Test Connection")
                    }

                    Button(
                        onClick = {
                            isOpeningBackoffice = true
                            openBackofficeStatus = null
                            connectionTestStatus = null
                            scope.launch {
                                val target = primaryUrlInput.ifBlank { "http://127.0.0.1:8090" }
                                val res = apiClient.showBackofficeWindow(target, tokenInput)
                                isOpeningBackoffice = false
                                if (res.isSuccess) {
                                    openBackofficeSuccess = true
                                    openBackofficeStatus = "Sent focus command to Omnix BackOffice window."
                                } else {
                                    openBackofficeSuccess = false
                                    openBackofficeStatus = "Failed to open BackOffice: ${res.exceptionOrNull()?.message ?: "Unreachable"}"
                                }
                            }
                        },
                        enabled = !isTestingConnection && !isOpeningBackoffice,
                    ) {
                        if (isOpeningBackoffice) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text("Open Omnix BackOffice")
                    }
                }

                // Feedback banners
                if (connectionTestStatus != null) {
                    val isSuccess = connectionTestSuccess == true
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color =
                            if (isSuccess) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            },
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(Dimens.paddingMedium),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                        ) {
                            Icon(
                                imageVector = if (isSuccess) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint =
                                    if (isSuccess) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    },
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = connectionTestStatus ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color =
                                    if (isSuccess) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    },
                            )
                        }
                    }
                }

                if (openBackofficeStatus != null) {
                    val isSuccess = openBackofficeSuccess == true
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color =
                            if (isSuccess) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            },
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(Dimens.paddingMedium),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                        ) {
                            Icon(
                                imageVector = if (isSuccess) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint =
                                    if (isSuccess) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    },
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = openBackofficeStatus ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color =
                                    if (isSuccess) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compatibility alias for [SettingsSellingTab].
 */
@Composable
fun SettingsStorefrontTab(
    settingsRepository: SettingsRepository,
    syncOrchestrator: StorefrontSyncOrchestrator,
    apiClient: StorefrontApiClient,
    database: org.edranor.omnix.database.OmnixDatabase? = null,
    modifier: Modifier = Modifier,
) {
    SettingsSellingTab(
        settingsRepository = settingsRepository,
        syncOrchestrator = syncOrchestrator,
        apiClient = apiClient,
        database = database,
        modifier = modifier,
    )
}
