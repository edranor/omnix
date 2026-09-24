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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CertificationServiceModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.CrudColumn
import org.edranor.omnix.ui.components.CrudListEditor

/**
 * Composable for managing third-party certification and grading services in reference data.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@OptIn(ExperimentalMaterial3Api::class)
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
        title = "Manage Certification Services",
        items = filteredServices,
        columns = columns,
        onAddClick = { onSetAdding(true) },
        onEditClick = { onSetEditing(it) },
        onDeleteClick = { onAttemptDelete(it) },
        headerContent = {
            if (categories.isNotEmpty()) {
                ExposedDropdownMenuBox(
                    expanded = categoryFilterExpanded,
                    onExpandedChange = { categoryFilterExpanded = !categoryFilterExpanded },
                    modifier = Modifier.padding(bottom = Dimens.paddingMedium),
                ) {
                    val currentFilterText =
                        categories.find { it.id == selectedCategoryFilter }?.name ?: "All Categories"
                    OutlinedTextField(
                        value = currentFilterText,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Filter by Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryFilterExpanded) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true),
                    )
                    ExposedDropdownMenu(
                        expanded = categoryFilterExpanded,
                        onDismissRequest = { categoryFilterExpanded = false },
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
            }
        },
        dialogContent = {
            if (isAdding || editingService != null) {
                CertificationServiceDialog(
                    service = editingService,
                    categories = categories,
                    onDismiss = {
                        onSetAdding(false)
                        onSetEditing(null)
                    },
                    onSave = onSave,
                )
            }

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CertificationServiceDialog(
    service: CertificationServiceModel?,
    categories: List<CategoryModel>,
    onDismiss: () -> Unit,
    onSave: (code: String, name: String, categoryId: String?, websiteUrl: String?, verificationUrlPattern: String?) -> Unit,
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (service != null) "Edit Certification Service" else "Add Certification Service") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.paddingSmall),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase() },
                    label = { Text("Service Code (e.g. PSA, PCGS)") },
                    enabled = service == null,
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name (e.g. Professional Sports Authenticator)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                if (categories.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = categoryDropdownExpanded,
                        onExpandedChange = { categoryDropdownExpanded = !categoryDropdownExpanded },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val selectedCategoryText =
                            categories.find { it.id == selectedCategoryId }?.name ?: "All Categories (Universal)"
                        OutlinedTextField(
                            value = selectedCategoryText,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Specialized Category") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryDropdownExpanded) },
                            modifier =
                                Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                                    .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = categoryDropdownExpanded,
                            onDismissRequest = { categoryDropdownExpanded = false },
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
                }

                OutlinedTextField(
                    value = websiteUrl,
                    onValueChange = { websiteUrl = it },
                    label = { Text("Website URL (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = verificationUrlPattern,
                    onValueChange = { verificationUrlPattern = it },
                    label = { Text("Verification Lookup URL Pattern (Optional)") },
                    supportingText = { Text("Use {certNumber} for the cert ID, e.g. https://www.psacard.com/cert/{certNumber}") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        code.trim(),
                        name.trim(),
                        selectedCategoryId,
                        websiteUrl.trim().takeIf { it.isNotBlank() },
                        verificationUrlPattern.trim().takeIf { it.isNotBlank() },
                    )
                },
                enabled = code.isNotBlank() && name.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
