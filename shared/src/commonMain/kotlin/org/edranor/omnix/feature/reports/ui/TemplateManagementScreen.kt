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

package org.edranor.omnix.feature.reports.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Preview
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.utils.BuiltInTemplates
import org.edranor.omnix.feature.reports.presentation.TemplateManagementViewModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.pageUpDownScroll
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateManagementScreen(
    onBack: () -> Unit,
    viewModel: TemplateManagementViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val templates = state.templates
    val errorMessage = state.errorMessage

    var showCreateDialog by remember { mutableStateOf(false) }
    var newTemplateName by remember { mutableStateOf("") }
    var useDefaultStartingPoint by remember { mutableStateOf(true) }

    var templateToDelete by remember { mutableStateOf<String?>(null) }

    errorMessage?.let { errorText ->
        AlertDialog(
            onDismissRequest = { viewModel.processIntent(TemplateManagementViewModel.Action.ClearError) },
            title = { Text("Notice") },
            text = { Text(errorText) },
            confirmButton = {
                TextButton(onClick = { viewModel.processIntent(TemplateManagementViewModel.Action.ClearError) }) {
                    Text("OK")
                }
            },
        )
    }

    val focusRequester = remember { androidx.compose.ui.focus.FocusRequester() }

    if (showCreateDialog) {
        androidx.compose.runtime.LaunchedEffect(Unit) {
            focusRequester.requestFocus()
        }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Template") },
            text = {
                Column {
                    Text("Enter a name for the new template:")
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    OutlinedTextField(
                        value = newTemplateName,
                        onValueChange = { newTemplateName = it },
                        singleLine = true,
                        placeholder = { Text("e.g. standard_album") },
                        modifier =
                            Modifier
                                .focusRequester(focusRequester)
                                .onKeyEvent {
                                    if (it.type == KeyEventType.KeyUp &&
                                        it.key == Key.Enter
                                    ) {
                                        if (newTemplateName.isNotBlank()) {
                                            viewModel.processIntent(
                                                TemplateManagementViewModel.Action.CreateTemplate(
                                                    newTemplateName,
                                                    useDefaultStartingPoint,
                                                ),
                                            )
                                            showCreateDialog = false
                                            newTemplateName = ""
                                            useDefaultStartingPoint = true
                                        }
                                        true
                                    } else {
                                        false
                                    }
                                },
                    )
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = Dimens.paddingSmall),
                    ) {
                        androidx.compose.material3.Checkbox(
                            checked = useDefaultStartingPoint,
                            onCheckedChange = { useDefaultStartingPoint = it },
                        )
                        Column(modifier = Modifier.padding(start = Dimens.paddingSmall)) {
                            Text(
                                text = "Use default template as starting point",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                text = "Copies the built-in default template as the base layout",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newTemplateName.isNotBlank()) {
                        viewModel.processIntent(
                            TemplateManagementViewModel.Action.CreateTemplate(
                                newTemplateName,
                                useDefaultStartingPoint,
                            ),
                        )
                        showCreateDialog = false
                        newTemplateName = ""
                        useDefaultStartingPoint = true
                    }
                }) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    templateToDelete?.let { targetTemplate ->
        AlertDialog(
            onDismissRequest = { templateToDelete = null },
            title = { Text("Confirm Deletion") },
            text = {
                Text("Are you sure you want to delete '$targetTemplate'?")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.processIntent(TemplateManagementViewModel.Action.DeleteTemplate(targetTemplate))
                    templateToDelete = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { templateToDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    Scaffold(
        contentWindowInsets = org.edranor.omnix.theme.scaffoldFlushBottomInsets,
        topBar = {
            TopAppBar(
                title = { Text("Page Templates") },
                navigationIcon = {
                    TooltipIconButton(
                        text = "Back",
                        onClick = onBack,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                actions = {
                    TooltipIconButton(
                        text = "Refresh Templates",
                        onClick = { viewModel.processIntent(TemplateManagementViewModel.Action.LoadTemplates) },
                    ) {
                        Icon(imageVector = Icons.Outlined.Refresh, contentDescription = "Refresh")
                    }
                    TooltipIconButton(
                        text = "New Template",
                        onClick = { showCreateDialog = true },
                    ) {
                        Icon(imageVector = Icons.Outlined.Add, contentDescription = "New Template")
                    }
                },
                modifier =
                    Modifier.background(
                        Brush.horizontalGradient(
                            colors =
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.surfaceVariant,
                                ),
                        ),
                    ),
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
            )
        },
    ) { paddingValues ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
        ) {
            if (templates.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(Dimens.paddingLarge),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = "No templates",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    )
                    Spacer(modifier = Modifier.size(Dimens.spacingMedium))
                    Text(
                        text = "No templates found.",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Check your Templates Location in Settings, or create a new one.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(Dimens.paddingMedium)
                            .pageUpDownScroll(listState),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                ) {
                    items(templates, key = { it }) { filename ->
                        val isDefault = filename == BuiltInTemplates.DEFAULT_TEMPLATE_NAME
                        Card(
                            modifier =
                                if (!isDefault) {
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.processIntent(TemplateManagementViewModel.Action.OpenTemplate(filename)) }
                                } else {
                                    Modifier.fillMaxWidth()
                                },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        ) {
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = Dimens.paddingMedium, vertical = Dimens.paddingSmall),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.width(Dimens.spacingMedium))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = filename,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    if (isDefault) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier.padding(start = Dimens.spacingSmall),
                                        ) {
                                            Text(
                                                text = "Built-in Default",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                TooltipIconButton(
                                    text = "Preview Template",
                                    onClick = { viewModel.processIntent(TemplateManagementViewModel.Action.GenerateSamplePdf(filename)) },
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Preview,
                                        contentDescription = "Preview Template",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                if (!isDefault) {
                                    TooltipIconButton(
                                        text = "Edit Template",
                                        onClick = { viewModel.processIntent(TemplateManagementViewModel.Action.OpenTemplate(filename)) },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Edit Template",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                TooltipIconButton(
                                    text = "Copy Template",
                                    onClick = { viewModel.processIntent(TemplateManagementViewModel.Action.CopyTemplate(filename)) },
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = "Copy Template",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                if (!isDefault) {
                                    TooltipIconButton(
                                        text = "Delete Template",
                                        onClick = { templateToDelete = filename },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "Delete Template",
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
}
