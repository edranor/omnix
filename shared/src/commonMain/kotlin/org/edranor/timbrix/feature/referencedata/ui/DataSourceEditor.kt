package org.edranor.timbrix.feature.referencedata.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.edranor.timbrix.feature.referencedata.domain.DataSourceModel
import org.edranor.timbrix.theme.Dimens
import timbrix_kmp.shared.generated.resources.*

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun DataSourceEditor(
    dataSources: List<DataSourceModel>,
    editingDataSource: DataSourceModel?,
    deletingDataSource: DataSourceModel?,
    isAdding: Boolean,
    appError: String?,
    onSetAdding: (Boolean) -> Unit,
    onSetEditing: (DataSourceModel?) -> Unit,
    onAttemptDelete: (DataSourceModel) -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onSave: (String, String, String?) -> Unit,
    onClearError: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Data Sources", style = MaterialTheme.typography.titleLarge)
            Button(onClick = { onSetAdding(true) }) {
                Icon(Icons.Default.Add, contentDescription = "Add Data Source")
                Text(" Add Data Source", modifier = Modifier.padding(start = Dimens.paddingSmall))
            }
        }

        if (appError != null) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
                colors =
                    androidx.compose.material3.CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
            ) {
                Row(
                    modifier = Modifier.padding(Dimens.paddingMedium).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(appError, color = MaterialTheme.colorScheme.onErrorContainer)
                    TextButton(onClick = onClearError) {
                        Text("Dismiss", color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
        }

        if (isAdding || editingDataSource != null) {
            DataSourceForm(
                initialId = editingDataSource?.id ?: "",
                initialName = editingDataSource?.name ?: "",
                initialBaseUrl = editingDataSource?.baseUrl ?: "",
                isEditing = editingDataSource != null,
                onSave = { id, name, baseUrl -> onSave(id, name, baseUrl) },
                onCancel = {
                    onSetAdding(false)
                    onSetEditing(null)
                },
            )
        } else {
            LazyColumn {
                items(dataSources) { source ->
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.paddingExtraSmall)) {
                        Row(
                            modifier = Modifier.padding(Dimens.paddingMedium).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(source.name, style = MaterialTheme.typography.bodyLarge)
                                Text("ID: ${source.id}", style = MaterialTheme.typography.bodyMedium)
                                if (source.baseUrl != null) {
                                    Text("URL: ${source.baseUrl}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Row {
                                IconButton(onClick = { onSetEditing(source) }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit")
                                }
                                IconButton(onClick = { onAttemptDelete(source) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (deletingDataSource != null) {
            AlertDialog(
                onDismissRequest = onCancelDelete,
                title = { Text("Confirm Delete") },
                text = { Text("Are you sure you want to delete the data source '${deletingDataSource.name}'?") },
                confirmButton = {
                    Button(
                        onClick = onConfirmDelete,
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    ) {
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
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun DataSourceForm(
    initialId: String,
    initialName: String,
    initialBaseUrl: String,
    isEditing: Boolean,
    onSave: (String, String, String?) -> Unit,
    onCancel: () -> Unit,
) {
    var id by remember(initialId) { mutableStateOf(initialId) }
    var name by remember(initialName) { mutableStateOf(initialName) }
    var baseUrl by remember(initialBaseUrl) { mutableStateOf(initialBaseUrl) }
    val isValid = id.isNotBlank() && name.isNotBlank()

    Card(modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium)) {
        Column(modifier = Modifier.padding(Dimens.paddingMedium)) {
            Text(
                if (isEditing) "Edit Data Source" else "New Data Source",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = Dimens.paddingMedium),
            )

            OutlinedTextField(
                value = id,
                onValueChange = { id = it },
                label = { Text("ID (e.g. src_custom)") },
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                enabled = !isEditing,
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
            )

            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = { Text("Base URL (optional)") },
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onCancel, modifier = Modifier.padding(end = Dimens.paddingSmall)) {
                    Text("Cancel")
                }
                Button(onClick = { onSave(id, name, baseUrl.takeIf { it.isNotBlank() }) }, enabled = isValid) {
                    Text("Save")
                }
            }
        }
    }
}
