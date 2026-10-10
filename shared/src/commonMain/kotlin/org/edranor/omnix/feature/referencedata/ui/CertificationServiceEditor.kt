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

package org.edranor.omnix.feature.referencedata.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CertificationServiceModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.CrudColumn
import org.edranor.omnix.ui.components.CrudListEditor
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.DesktopInspectorFooter
import org.edranor.omnix.ui.components.DesktopInspectorHeader

/**
 * Composable for managing third-party certification and grading services in reference data.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CertificationServiceEditor(
    services: List<CertificationServiceModel>,
    categories: List<CategoryModel>,
    editingService: CertificationServiceModel?,
    deletingService: CertificationServiceModel?,
    isAdding: Boolean,
    appError: String?,
    onSetAdding: (Boolean) -> Unit,
    onSetEditing: (CertificationServiceModel?) -> Unit,
    onAttemptDelete: (CertificationServiceModel) -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onSave: (code: String, name: String, categoryId: String?, websiteUrl: String?, verificationUrlPattern: String?) -> Unit,
    onClearError: () -> Unit,
) {
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
    val filteredServices =
        remember(services, selectedCategoryFilter) {
            if (selectedCategoryFilter == null) {
                services
            } else {
                services.filter { it.categoryId == null || it.categoryId == selectedCategoryFilter }
            }
        }

    val columns =
        listOf(
            CrudColumn<CertificationServiceModel>("Code", 1f) {
                Text(it.code, fontWeight = FontWeight.Bold)
            },
            CrudColumn<CertificationServiceModel>("Name", 2.5f) {
                Text(it.name)
            },
            CrudColumn<CertificationServiceModel>("Category", 1.5f) {
                val catName = categories.find { cat -> cat.id == it.categoryId }?.name ?: "All Categories"
                Text(catName, color = if (it.categoryId == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            },
            CrudColumn<CertificationServiceModel>("Website", 2f) {
                Text(it.websiteUrl ?: "-", maxLines = 1)
            },
            CrudColumn<CertificationServiceModel>("Verification URL Pattern", 2.5f) {
                Text(it.verificationUrlPattern ?: "-", maxLines = 1)
            },
        )

    var categoryFilterExpanded by remember { mutableStateOf(false) }

    CrudListEditor(
        title = "Certification Services",
        items = filteredServices,
        columns = columns,
        onAddClick = { onSetAdding(true) },
        onEditClick = { onSetEditing(it) },
        onDeleteClick = { onAttemptDelete(it) },
        selectedItem = editingService,
        onRowClick = { onSetEditing(it) },
        headerContent = {
            if (categories.isNotEmpty()) {
                val currentFilterText =
                    categories.find { it.id == selectedCategoryFilter }?.name ?: "All Categories"
                DesktopDropdownField(
                    label = "Filter by Category",
                    value = currentFilterText,
                    expanded = categoryFilterExpanded,
                    onExpandedChange = { categoryFilterExpanded = it },
                    modifier = Modifier.width(220.dp),
                ) {
                    DropdownMenuItem(
                        text = { Text("All Categories") },
                        onClick = {
                            selectedCategoryFilter = null
                            categoryFilterExpanded = false
                        },
                    )
                    categories.forEach { category ->
                        DropdownMenuItem(
                            text = { Text(category.name) },
                            onClick = {
                                selectedCategoryFilter = category.id
                                categoryFilterExpanded = false
                            },
                        )
                    }
                }
            }
        },
        inspectorContent =
            if (isAdding || editingService != null) {
                {
                    CertificationServiceInspectorPane(
                        service = editingService,
                        categories = categories,
                        onClose = {
                            onSetAdding(false)
                            onSetEditing(null)
                        },
                        onSave = onSave,
                        onDelete =
                            if (!isAdding && editingService != null) {
                                { onAttemptDelete(editingService) }
                            } else {
                                null
                            },
                    )
                }
            } else {
                null
            },
        dialogContent = {
            deletingService?.let { service ->
                AlertDialog(
                    onDismissRequest = onCancelDelete,
                    title = { Text("Delete Certification Service") },
                    text = { Text("Are you sure you want to delete ${service.code} (${service.name})?") },
                    confirmButton = {
                        Button(onClick = onConfirmDelete) {
                            Text("Delete")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = onCancelDelete) {
                            Text("Cancel")
                        }
                    },
                )
            }

            appError?.let { error ->
                AlertDialog(
                    onDismissRequest = onClearError,
                    title = { Text("Error") },
                    text = { Text(error) },
                    confirmButton = {
                        Button(onClick = onClearError) {
                            Text("OK")
                        }
                    },
                )
            }
        },
    )
}

@Composable
private fun CertificationServiceInspectorPane(
    service: CertificationServiceModel?,
    categories: List<CategoryModel>,
    onClose: () -> Unit,
    onSave: (code: String, name: String, categoryId: String?, websiteUrl: String?, verificationUrlPattern: String?) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var code by remember { mutableStateOf(service?.code ?: "") }
    var name by remember { mutableStateOf(service?.name ?: "") }
    var selectedCategoryId by remember { mutableStateOf(service?.categoryId) }
    var websiteUrl by remember { mutableStateOf(service?.websiteUrl ?: "") }
    var verificationUrlPattern by remember { mutableStateOf(service?.verificationUrlPattern ?: "") }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (service == null) {
            focusRequester.requestFocus()
        }
    }

    val saveAction = {
        onSave(
            code.trim(),
            name.trim(),
            selectedCategoryId,
            websiteUrl.trim().takeIf { it.isNotBlank() },
            verificationUrlPattern.trim().takeIf { it.isNotBlank() },
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        DesktopInspectorHeader(
            parentTitle = "Certification Services",
            title = if (service == null) "New Certification Service" else service.name,
            subtitle = if (service == null) "Register grading service (e.g. PSA, PCGS)" else "Service: ${service.name}",
            onClose = onClose,
        )

        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(Dimens.paddingMedium),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
        ) {
            DesktopFormField(
                label = "Service Code",
                value = code,
                onValueChange = { code = it.uppercase() },
                placeholder = "e.g. PSA, PCGS, CGC",
                readOnly = service != null,
                focusRequester = focusRequester,
            )

            DesktopFormField(
                label = "Full Name",
                value = name,
                onValueChange = { name = it },
                placeholder = "e.g. Professional Sports Authenticator",
            )

            if (categories.isNotEmpty()) {
                val selectedCategoryText =
                    categories.find { it.id == selectedCategoryId }?.name ?: "All Categories (Universal)"
                DesktopDropdownField(
                    label = "Specialized Category",
                    value = selectedCategoryText,
                    expanded = categoryDropdownExpanded,
                    onExpandedChange = { categoryDropdownExpanded = it },
                ) {
                    DropdownMenuItem(
                        text = { Text("All Categories (Universal)") },
                        onClick = {
                            selectedCategoryId = null
                            categoryDropdownExpanded = false
                        },
                    )
                    categories.forEach { category ->
                        DropdownMenuItem(
                            text = { Text(category.name) },
                            onClick = {
                                selectedCategoryId = category.id
                                categoryDropdownExpanded = false
                            },
                        )
                    }
                }
            }

            DesktopFormField(
                label = "Website URL (Optional)",
                value = websiteUrl,
                onValueChange = { websiteUrl = it },
                placeholder = "e.g. https://www.psacard.com",
            )

            DesktopFormField(
                label = "Verification URL Pattern (Optional)",
                value = verificationUrlPattern,
                onValueChange = { verificationUrlPattern = it },
                placeholder = "e.g. https://www.psacard.com/cert/{certNumber}",
            )
            Text(
                text = "Use {certNumber} token for live cert lookups.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        DesktopInspectorFooter(
            onCancel = onClose,
            onSave = saveAction,
            onDelete = onDelete,
            saveEnabled = code.isNotBlank() && name.isNotBlank(),
            saveText = if (service == null) "Create Service" else "Save Changes",
        )
    }
}
