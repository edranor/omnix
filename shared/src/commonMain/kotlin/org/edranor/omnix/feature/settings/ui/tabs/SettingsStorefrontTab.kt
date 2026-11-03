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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.storefront.data.StorefrontApiClient
import org.edranor.omnix.feature.storefront.domain.StorefrontBranding
import org.edranor.omnix.feature.storefront.domain.StorefrontConfigPayload
import org.edranor.omnix.feature.storefront.domain.StorefrontContactPage
import org.edranor.omnix.feature.storefront.domain.StorefrontSyncOrchestrator
import org.edranor.omnix.feature.storefront.domain.StorefrontTermsPage
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField

private const val DEFAULT_TERMS_TEMPLATE = """### Authenticity Guarantee
All coins, banknotes, and philatelic items are personally inspected and guaranteed genuine for life without time limit.

### Grading Standards
British coins are graded to traditional UK standards alongside Sheldon scale equivalents. Detailed condition reports and high-resolution photographs are available upon request.

### Payment Methods
We accommodate standard electronic payments as well as traditional collector workflows. If preferred, you may submit a postal order slip accompanied by a cheque or postal order, or request a direct PayPal invoice.

### Insured Shipping & Returns
Orders over £100 ship via Royal Mail Special Delivery Guaranteed by 1pm with full transit insurance. A 14-day no-quibble inspection and return privilege applies to all raw and slabbed items in their original holders."""

private const val DEFAULT_CONTACT_TEMPLATE = """Welcome to our collector showcase. We specialize in historical numismatics and classic philately.

### Bourse & Fair Schedule
Available by appointment and regularly attending major collector fairs including the London Coin Fair and Midland Coin Fair.

### Inquiries
Use the form below to inquire about specific specimens, propose numismatic trades, or request want-list matching."""

@Composable
fun SettingsStorefrontTab(
    settingsRepository: SettingsRepository,
    syncOrchestrator: StorefrontSyncOrchestrator,
    apiClient: StorefrontApiClient,
    database: org.edranor.omnix.database.OmnixDatabase? = null,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val resolvedDb =
        database
            ?: org.koin.mp.KoinPlatformTools.defaultContext().getOrNull()?.getOrNull<org.edranor.omnix.database.OmnixDatabase>()

    val currentUrl by settingsRepository.storefrontUrl.collectAsState()
    val currentToken by settingsRepository.storefrontApiToken.collectAsState()
    val currentInterval by settingsRepository.storefrontSyncIntervalMinutes.collectAsState()
    val capabilities by syncOrchestrator.cachedCapabilities.collectAsState()

    var urlInput by remember(currentUrl) { mutableStateOf(currentUrl) }
    var tokenInput by remember(currentToken) { mutableStateOf(currentToken) }

    var isTestingConnection by remember { mutableStateOf(false) }
    var connectionTestStatus by remember { mutableStateOf<String?>(null) }
    var connectionTestSuccess by remember { mutableStateOf<Boolean?>(null) }

    var isAuditingListings by remember { mutableStateOf(false) }
    var auditStatusMessage by remember { mutableStateOf<String?>(null) }
    var orphanedListings by remember { mutableStateOf<List<org.edranor.omnix.feature.storefront.domain.StorefrontRemoteListing>?>(null) }
    var isPurgingOrphans by remember { mutableStateOf(false) }
    var showAuditDialog by remember { mutableStateOf(false) }

    // Storefront Config fields
    var storeName by remember { mutableStateOf("Albion Numismatics & Philately") }
    var tagline by remember { mutableStateOf("Curated Numismatics & Historical Philately") }
    var themePreset by remember { mutableStateOf("OMNIX_CLASSIC") }
    var accentColorHex by remember { mutableStateOf("#1976D2") }
    var logoImageHash by remember { mutableStateOf("") }
    var heroBannerImageHash by remember { mutableStateOf("") }

    var termsMarkdown by remember { mutableStateOf(DEFAULT_TERMS_TEMPLATE) }
    var requireTermsAck by remember { mutableStateOf(true) }

    var contactMarkdown by remember { mutableStateOf(DEFAULT_CONTACT_TEMPLATE) }
    var publicEmail by remember { mutableStateOf("") }
    var locationSummary by remember { mutableStateOf("") }
    var enableGeneralInquiry by remember { mutableStateOf(true) }

    var isPublishingConfig by remember { mutableStateOf(false) }
    var publishConfigStatus by remember { mutableStateOf<String?>(null) }
    var publishConfigSuccess by remember { mutableStateOf<Boolean?>(null) }

    // Attempt to pull existing config if URL/Token are present
    LaunchedEffect(currentUrl, currentToken) {
        if (currentUrl.isNotBlank() && currentToken.isNotBlank()) {
            val result = apiClient.getStorefrontConfig(currentUrl, currentToken)
            result.onSuccess { cfg ->
                storeName = cfg.branding.storeName
                tagline = cfg.branding.tagline
                themePreset = cfg.branding.themePreset
                accentColorHex = cfg.branding.accentColorHex
                logoImageHash = cfg.branding.logoImageHash ?: ""
                heroBannerImageHash = cfg.branding.heroBannerImageHash ?: ""

                if (cfg.termsPage.termsMarkdown.isNotBlank()) {
                    termsMarkdown = cfg.termsPage.termsMarkdown
                }
                requireTermsAck = cfg.termsPage.requireTermsAcknowledgementOnInquiry

                if (cfg.contactPage.bodyMarkdown.isNotBlank()) {
                    contactMarkdown = cfg.contactPage.bodyMarkdown
                }
                publicEmail = cfg.contactPage.publicEmail ?: ""
                locationSummary = cfg.contactPage.locationSummary ?: ""
                enableGeneralInquiry = cfg.contactPage.enableGeneralInquiryForm
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth().padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        // Section 1: Connection & Sync Controls
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(Dimens.paddingLarge),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Storefront,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                    Text(
                        text = "Storefront Connection & Channel Sync",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Text(
                    text = "Connect Omnix Desktop to your omnix-storefront instance to publish inventory, manage your web showcase, and synchronize sales from eBay, Colnect, and direct inquiries.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

                DesktopFormField(
                    value = urlInput,
                    onValueChange = {
                        urlInput = it
                        settingsRepository.updateStorefrontUrl(it)
                    },
                    label = "Storefront Base URL",
                    placeholder = "https://coins.example.co.uk",
                    modifier = Modifier.fillMaxWidth(),
                )

                DesktopFormField(
                    value = tokenInput,
                    onValueChange = {
                        tokenInput = it
                        settingsRepository.updateStorefrontApiToken(it)
                    },
                    label = "API Bearer Token",
                    placeholder = "omnix_sk_...",
                    modifier = Modifier.fillMaxWidth(),
                )

                val intervalOptions =
                    listOf(
                        0 to "Manual Only (Off)",
                        5 to "Every 5 mins",
                        15 to "Every 15 mins (Recommended)",
                        30 to "Every 30 mins",
                        60 to "Every 60 mins",
                    )
                val currentOptionLabel = intervalOptions.find { it.first == currentInterval }?.second ?: "Every 15 mins (Recommended)"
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = {
                            isTestingConnection = true
                            connectionTestStatus = null
                            scope.launch {
                                val healthRes = apiClient.getHealth(urlInput, tokenInput)
                                if (healthRes.isSuccess) {
                                    val capsRes = syncOrchestrator.refreshCapabilities(urlInput, tokenInput)
                                    if (capsRes.isSuccess) {
                                        connectionTestSuccess = true
                                        connectionTestStatus = "Connection successful. Capabilities refreshed."
                                    } else {
                                        connectionTestSuccess = false
                                        connectionTestStatus = "Connected to server, but capabilities failed: ${capsRes.exceptionOrNull()?.message}"
                                    }
                                } else {
                                    connectionTestSuccess = false
                                    connectionTestStatus = "Connection failed: ${healthRes.exceptionOrNull()?.message}"
                                }
                                isTestingConnection = false
                            }
                        },
                        enabled = !isTestingConnection && urlInput.isNotBlank() && tokenInput.isNotBlank(),
                    ) {
                        if (isTestingConnection) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                            Text("Testing...")
                        } else {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                            Text("Test Connection & Refresh Capabilities")
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                syncOrchestrator.syncNow()
                            }
                        },
                        enabled = urlInput.isNotBlank() && tokenInput.isNotBlank(),
                    ) {
                        Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                        Text("Sync Now")
                    }
                }

                if (connectionTestStatus != null) {
                    val isSuccess = connectionTestSuccess == true
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .background(
                                    color =
                                        if (isSuccess) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(
                                                alpha = 0.4f,
                                            )
                                        } else {
                                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                                        },
                                    shape = RoundedCornerShape(8.dp),
                                )
                                .padding(Dimens.paddingMedium),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isSuccess) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = if (isSuccess) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                        Text(
                            text = connectionTestStatus ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isSuccess) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }

                // Adapter Capabilities Status Badges
                Text(
                    text = "Discovered Marketplace & Showcase Channels",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = Dimens.paddingSmall),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                ) {
                    ChannelBadge(
                        title = "Omnix Showcase",
                        subtitle = "Mandatory Hub",
                        icon = Icons.Outlined.Lock,
                        isConfigured = true,
                        isMandatory = true,
                    )

                    val ebayCap = capabilities.find { it.adapterId.equals("ebay", ignoreCase = true) }
                    ChannelBadge(
                        title = "eBay UK / US",
                        subtitle = if (ebayCap?.isConfigured == true) "Active & Ready" else "Not Configured",
                        icon = if (ebayCap?.isConfigured == true) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                        isConfigured = ebayCap?.isConfigured == true,
                    )

                    val colnectCap = capabilities.find { it.adapterId.equals("colnect", ignoreCase = true) }
                    ChannelBadge(
                        title = "Colnect",
                        subtitle = if (colnectCap?.isConfigured == true) "Active & Ready" else "Not Configured",
                        icon = if (colnectCap?.isConfigured == true) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                        isConfigured = colnectCap?.isConfigured == true,
                    )
                }
            }
        }

        // Section 2: Storefront Branding & Co-Branding Policy
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(Dimens.paddingLarge),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                Text(
                    text = "Storefront Branding & Co-Branding",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                // Mandatory Co-Branding Preview Notice
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(Dimens.paddingMedium),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                        Text(
                            text = "Mandatory Co-Branding: Omnix Storefront attribution ('Powered by Omnix Storefront') is permanently displayed in the public showcase footer chrome.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }

                DesktopFormField(
                    value = storeName,
                    onValueChange = { storeName = it },
                    label = "Store Name",
                    placeholder = "e.g. Albion Numismatics & Philately",
                    modifier = Modifier.fillMaxWidth(),
                )

                DesktopFormField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = "Tagline",
                    placeholder = "e.g. Curated Numismatics & Historical Philately",
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium)) {
                    DesktopFormField(
                        value = logoImageHash,
                        onValueChange = { logoImageHash = it },
                        label = "Logo Image Hash (SHA-256)",
                        placeholder = "Optional logo SHA-256 hash",
                        modifier = Modifier.weight(1f),
                    )
                    DesktopFormField(
                        value = heroBannerImageHash,
                        onValueChange = { heroBannerImageHash = it },
                        label = "Hero Banner Image Hash (SHA-256)",
                        placeholder = "Optional banner SHA-256 hash",
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium)) {
                    val themePresets = listOf("OMNIX_CLASSIC", "HERITAGE_GOLD", "ROYAL_NAVY", "PHILATELIC_CRIMSON", "MODERN_SLATE")
                    var themeDropdownExpanded by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.weight(1f)) {
                        DesktopDropdownField(
                            label = "Theme Preset",
                            value = themePreset,
                            expanded = themeDropdownExpanded,
                            onExpandedChange = { themeDropdownExpanded = it },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            themePresets.forEach { preset ->
                                DropdownMenuItem(
                                    text = { Text(preset) },
                                    onClick = {
                                        themePreset = preset
                                        themeDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }
                    DesktopFormField(
                        value = accentColorHex,
                        onValueChange = { accentColorHex = it },
                        label = "Accent Color Hex",
                        placeholder = "#1976D2",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Section 3: Terms & Conditions (/terms) Page Editor
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(Dimens.paddingLarge),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                Text(
                    text = "Terms & Conditions of Sale (/terms)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Collector policies covering Authenticity Guarantees, British grading standards, traditional payment workflows (cheques, postal orders, PayPal requests), and insured shipping.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = termsMarkdown,
                    onValueChange = { termsMarkdown = it },
                    label = { Text("Terms & Conditions Markdown") },
                    modifier = Modifier.fillMaxWidth().height(180.dp),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Require Terms Acknowledgement on Inquiries",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "Forces buyers to tick 'I agree to the Terms & Conditions' before submitting direct showcase inquiries.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = requireTermsAck,
                        onCheckedChange = { requireTermsAck = it },
                    )
                }
            }
        }

        // Section 4: Contact Page (/contact) Editor
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(Dimens.paddingLarge),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                Text(
                    text = "Contact & Bourse Schedule (/contact)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                OutlinedTextField(
                    value = contactMarkdown,
                    onValueChange = { contactMarkdown = it },
                    label = { Text("Contact Intro & Bourse Schedule Markdown") },
                    modifier = Modifier.fillMaxWidth().height(140.dp),
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium)) {
                    DesktopFormField(
                        value = publicEmail,
                        onValueChange = { publicEmail = it },
                        label = "Public Inquiries Email",
                        placeholder = "enquiries@coins.example.co.uk",
                        modifier = Modifier.weight(1f),
                    )
                    DesktopFormField(
                        value = locationSummary,
                        onValueChange = { locationSummary = it },
                        label = "Location Summary",
                        placeholder = "Surrey, United Kingdom",
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Enable General Collector Inquiry Form",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "Permits visitors to send general messages or want-lists that flow straight into Omnix Desktop.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = enableGeneralInquiry,
                        onCheckedChange = { enableGeneralInquiry = it },
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = {
                            isPublishingConfig = true
                            publishConfigStatus = null
                            scope.launch {
                                val payload =
                                    StorefrontConfigPayload(
                                        branding =
                                            StorefrontBranding(
                                                storeName = storeName,
                                                tagline = tagline,
                                                logoImageHash = logoImageHash.ifBlank { null },
                                                heroBannerImageHash = heroBannerImageHash.ifBlank { null },
                                                themePreset = themePreset,
                                                accentColorHex = accentColorHex,
                                            ),
                                        contactPage =
                                            StorefrontContactPage(
                                                bodyMarkdown = contactMarkdown,
                                                publicEmail = publicEmail.ifBlank { null },
                                                locationSummary = locationSummary.ifBlank { null },
                                                enableGeneralInquiryForm = enableGeneralInquiry,
                                            ),
                                        termsPage =
                                            StorefrontTermsPage(
                                                termsMarkdown = termsMarkdown,
                                                requireTermsAcknowledgementOnInquiry = requireTermsAck,
                                            ),
                                    )
                                val res = apiClient.updateStorefrontConfig(urlInput, tokenInput, payload)
                                if (res.isSuccess) {
                                    publishConfigSuccess = true
                                    publishConfigStatus = "Storefront branding, terms, and contact settings successfully published."
                                } else {
                                    publishConfigSuccess = false
                                    publishConfigStatus = "Failed to publish: ${res.exceptionOrNull()?.message}"
                                }
                                isPublishingConfig = false
                            }
                        },
                        enabled = !isPublishingConfig && urlInput.isNotBlank() && tokenInput.isNotBlank(),
                    ) {
                        if (isPublishingConfig) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                            Text("Publishing...")
                        } else {
                            Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                            Text("Publish Storefront Settings")
                        }
                    }

                    if (publishConfigStatus != null) {
                        Text(
                            text = publishConfigStatus ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (publishConfigSuccess == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }

        // Section 5: Storefront Listings & Remote Maintenance
        val uriHandler = LocalUriHandler.current

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(Dimens.paddingLarge),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                Text(
                    text = "Storefront Listings & Remote Maintenance",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                Text(
                    text = "Audit remote listings hosted on your storefront server against your local inventory catalog. You can detect unlinked or demo sample items and purge them, or manage them directly in the web Storefront Admin.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = {
                            isAuditingListings = true
                            auditStatusMessage = null
                            scope.launch {
                                val res = apiClient.getListings(urlInput, tokenInput, status = "all")
                                isAuditingListings = false
                                if (res.isSuccess) {
                                    val allListings = res.getOrNull() ?: emptyList()
                                    val orphans =
                                        allListings.filter { listing ->
                                            val invId = listing.inventoryItemId
                                            if (invId == null) {
                                                true
                                            } else {
                                                val localItem =
                                                    resolvedDb?.collectiblesQueries?.getInventoryItemById(
                                                        invId,
                                                    )?.executeAsOneOrNull()
                                                val localStorefront =
                                                    resolvedDb?.storefrontQueries?.getStorefrontListingByStorefrontId(
                                                        listing.storefrontListingId,
                                                    )?.executeAsOneOrNull()
                                                localItem == null && localStorefront == null
                                            }
                                        }
                                    orphanedListings = orphans
                                    showAuditDialog = true
                                    auditStatusMessage =
                                        if (orphans.isEmpty()) {
                                            "Audit complete: all ${allListings.size} remote listing(s) match items in your local catalog."
                                        } else {
                                            "Audit complete: found ${orphans.size} orphaned / sample listing(s) out of ${allListings.size} total."
                                        }
                                } else {
                                    auditStatusMessage = "Audit failed: ${res.exceptionOrNull()?.message}"
                                }
                            }
                        },
                        enabled = !isAuditingListings && urlInput.isNotBlank() && tokenInput.isNotBlank(),
                    ) {
                        if (isAuditingListings) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                            Text("Auditing...")
                        } else {
                            Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                            Text("Audit Remote Listings")
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val adminUrl = urlInput.trimEnd('/') + "/admin"
                            uriHandler.openUri(adminUrl)
                        },
                        enabled = urlInput.isNotBlank(),
                    ) {
                        Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                        Text("Open Storefront Admin (/admin)")
                    }
                }

                if (auditStatusMessage != null) {
                    Text(
                        text = auditStatusMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }

    if (showAuditDialog) {
        val orphans = orphanedListings ?: emptyList()
        AlertDialog(
            onDismissRequest = { if (!isPurgingOrphans) showAuditDialog = false },
            title = {
                Text("Storefront Listings Audit")
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                ) {
                    if (orphans.isEmpty()) {
                        Text(
                            text = "No orphaned listings found. All remote listings correspond to records in your Omnix inventory database.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        Text(
                            text = "Found ${orphans.size} listing(s) on your remote storefront that do not correspond to any item in your local Omnix database (including Storefront sample/demo items):",
                            style = MaterialTheme.typography.bodyMedium,
                        )

                        LazyColumn(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(260.dp),
                            verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                        ) {
                            items(orphans, key = { it.storefrontListingId }) { listing ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(Dimens.paddingSmall),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = listing.item?.title ?: listing.storefrontListingId,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            val priceVal = listing.pricing?.askingPrice
                                            val currencyCode = listing.pricing?.currency ?: "GBP"
                                            val priceStr = if (priceVal != null) "$currencyCode $priceVal" else ""
                                            val channelStr = listing.targetChannel.uppercase()
                                            Text(
                                                text = "ID: ${listing.storefrontListingId} • Channel: $channelStr ${if (priceStr.isNotBlank()) "• $priceStr" else ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }

                                        TextButton(
                                            onClick = {
                                                scope.launch {
                                                    val res =
                                                        apiClient.endListing(
                                                            baseUrl = urlInput,
                                                            token = tokenInput,
                                                            remoteId = listing.storefrontListingId,
                                                            purge = true,
                                                        )
                                                    if (res.isSuccess) {
                                                        orphanedListings = orphans.filterNot { it.storefrontListingId == listing.storefrontListingId }
                                                    }
                                                }
                                            },
                                            enabled = !isPurgingOrphans,
                                        ) {
                                            Icon(
                                                Icons.Outlined.Delete,
                                                contentDescription = "Purge",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Purge", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (orphans.isNotEmpty()) {
                    Button(
                        onClick = {
                            isPurgingOrphans = true
                            scope.launch {
                                for (item in orphans) {
                                    apiClient.endListing(
                                        baseUrl = urlInput,
                                        token = tokenInput,
                                        remoteId = item.storefrontListingId,
                                        purge = true,
                                    )
                                }
                                orphanedListings = emptyList()
                                isPurgingOrphans = false
                                auditStatusMessage = "Successfully purged ${orphans.size} orphaned listing(s)."
                                showAuditDialog = false
                            }
                        },
                        enabled = !isPurgingOrphans,
                        colors =
                            androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                            ),
                    ) {
                        if (isPurgingOrphans) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onError)
                            Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                            Text("Purging...")
                        } else {
                            Text("Purge All (${orphans.size})")
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAuditDialog = false },
                    enabled = !isPurgingOrphans,
                ) {
                    Text("Close")
                }
            },
        )
    }
}

@Composable
private fun ChannelBadge(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isConfigured: Boolean,
    isMandatory: Boolean = false,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isConfigured) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainer,
        modifier =
            Modifier.border(
                width = 1.dp,
                color =
                    if (isConfigured) {
                        MaterialTheme.colorScheme.outlineVariant
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(
                            alpha = 0.3f,
                        )
                    },
                shape = RoundedCornerShape(8.dp),
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.paddingMedium, vertical = Dimens.paddingSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint =
                    if (isConfigured) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(
                            alpha = 0.4f,
                        )
                    },
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(Dimens.paddingSmall))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color =
                        if (isConfigured) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(
                                alpha = 0.5f,
                            )
                        },
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color =
                        if (isConfigured) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                alpha = 0.5f,
                            )
                        },
                )
            }
        }
    }
}
