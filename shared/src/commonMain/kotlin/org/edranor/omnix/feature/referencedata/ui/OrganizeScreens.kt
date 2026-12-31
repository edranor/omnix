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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import org.edranor.omnix.feature.inventory.presentation.LocationManagementViewModel
import org.edranor.omnix.feature.inventory.ui.LocationEditor
import org.edranor.omnix.feature.referencedata.presentation.SectionsViewModel
import org.edranor.omnix.feature.referencedata.presentation.ThemesViewModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.theme.scaffoldFlushBottomInsets
import org.edranor.omnix.ui.components.TooltipIconButton
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun OrganizeScreenScaffold(
    onBack: () -> Unit,
    onOpenDrawer: (() -> Unit)? = null,
    backLabel: String = "Back",
    content: @Composable () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val gradientColors =
        remember(colorScheme.primaryContainer, colorScheme.surfaceVariant) {
            listOf(colorScheme.primaryContainer, colorScheme.surfaceVariant)
        }

    Scaffold(
        contentWindowInsets = scaffoldFlushBottomInsets,
        topBar = {
            TopAppBar(
                title = { Text("Organize") },
                navigationIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onOpenDrawer != null) {
                            TooltipIconButton(
                                text = "Main Menu",
                                onClick = onOpenDrawer,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Menu,
                                    contentDescription = "Main Menu",
                                )
                            }
                        }
                        TooltipIconButton(
                            text = backLabel,
                            onClick = onBack,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = backLabel,
                            )
                        }
                    }
                },
                modifier =
                    Modifier.background(
                        Brush.horizontalGradient(
                            colors = gradientColors,
                        ),
                    ),
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
            )
        },
    ) { padding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(Dimens.paddingMedium),
        ) {
            content()
        }
    }
}

/**
 * Top-level screen for managing catalog sections under Organize.
 *
 * @param onBack Callback invoked when navigating back.
 * @param onOpenDrawer Optional callback to open the navigation drawer.
 * @param backLabel Accessible label for the back button.
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun SectionsScreen(
    onBack: () -> Unit,
    onOpenDrawer: (() -> Unit)? = null,
    backLabel: String = "Back",
) {
    OrganizeScreenScaffold(
        onBack = onBack,
        onOpenDrawer = onOpenDrawer,
        backLabel = backLabel,
    ) {
        val vm: SectionsViewModel = koinViewModel()
        val state by vm.state.collectAsState()
        val sections by vm.sections.collectAsState(initial = emptyList())
        val categories by vm.categories.collectAsState(initial = emptyList())
        val countries by vm.countries.collectAsState(initial = emptyList())
        val countryGroups by vm.countryGroups.collectAsState(initial = emptyList())

        SectionEditor(
            sections = sections,
            categories = categories,
            countries = countries,
            countryGroups = countryGroups,
            editingSection = state.editingSection,
            deletingSection = state.deletingSection,
            isAdding = state.isAddingSection,
            appError = state.appError,
            selectedCategoryId = state.selectedCategoryId,
            selectedCountryId = state.selectedCountryId,
            onSelectCategory = { vm.processIntent(SectionsViewModel.Intent.SelectCategory(it)) },
            onSelectCountry = { vm.processIntent(SectionsViewModel.Intent.SelectCountry(it)) },
            onSetAdding = { vm.processIntent(SectionsViewModel.Intent.SetAddingSection(it)) },
            onSetEditing = { vm.processIntent(SectionsViewModel.Intent.SetEditingSection(it)) },
            onAttemptDelete = { vm.processIntent(SectionsViewModel.Intent.AttemptDeleteSection(it)) },
            onConfirmDelete = { vm.processIntent(SectionsViewModel.Intent.ConfirmDeleteSection) },
            onCancelDelete = { vm.processIntent(SectionsViewModel.Intent.CancelDeleteSection) },
            onSave = { vm.processIntent(SectionsViewModel.Intent.SaveSection(it)) },
            onSaveWithNewGroup = { section, groupName, memberIds ->
                vm.processIntent(SectionsViewModel.Intent.SaveSectionWithNewGroup(section, groupName, memberIds))
            },
            onClearError = { vm.processIntent(SectionsViewModel.Intent.ClearError) },
        )
    }
}

/**
 * Top-level screen for managing topical themes under Organize.
 *
 * @param onBack Callback invoked when navigating back.
 * @param onOpenDrawer Optional callback to open the navigation drawer.
 * @param backLabel Accessible label for the back button.
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun ThemesScreen(
    onBack: () -> Unit,
    onOpenDrawer: (() -> Unit)? = null,
    backLabel: String = "Back",
) {
    OrganizeScreenScaffold(
        onBack = onBack,
        onOpenDrawer = onOpenDrawer,
        backLabel = backLabel,
    ) {
        val vm: ThemesViewModel = koinViewModel()
        val state by vm.state.collectAsState()
        val themes by vm.themes.collectAsState(initial = emptyList())

        ThemeEditor(
            themes = themes,
            editingTheme = state.editingTheme,
            deletingTheme = state.deletingTheme,
            isAdding = state.isAddingTheme,
            appError = state.appError,
            onSetAdding = { vm.processIntent(ThemesViewModel.Intent.SetAddingTheme(it)) },
            onSetEditing = { vm.processIntent(ThemesViewModel.Intent.SetEditingTheme(it)) },
            onAttemptDelete = { vm.processIntent(ThemesViewModel.Intent.AttemptDeleteTheme(it)) },
            onConfirmDelete = { vm.processIntent(ThemesViewModel.Intent.ConfirmDeleteTheme) },
            onCancelDelete = { vm.processIntent(ThemesViewModel.Intent.CancelDeleteTheme) },
            onSave = { vm.processIntent(ThemesViewModel.Intent.SaveTheme(it)) },
            onClearError = { vm.processIntent(ThemesViewModel.Intent.ClearError) },
        )
    }
}

/**
 * Top-level screen for managing physical inventory storage locations under Organize.
 *
 * @param onBack Callback invoked when navigating back.
 * @param onOpenDrawer Optional callback to open the navigation drawer.
 * @param backLabel Accessible label for the back button.
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun LocationsScreen(
    onBack: () -> Unit,
    onOpenDrawer: (() -> Unit)? = null,
    backLabel: String = "Back",
) {
    OrganizeScreenScaffold(
        onBack = onBack,
        onOpenDrawer = onOpenDrawer,
        backLabel = backLabel,
    ) {
        val vm: LocationManagementViewModel = koinViewModel()
        val state by vm.state.collectAsState()

        LocationEditor(
            locations = state.locations,
            availableCategories = state.categories,
            onAdd = { name, type, parentId, categoryId ->
                vm.processIntent(
                    LocationManagementViewModel.Intent.AddLocation(
                        name,
                        type,
                        parentId,
                        categoryId,
                    ),
                )
            },
            onEdit = { id, name, type, parentId, categoryId ->
                vm.processIntent(
                    LocationManagementViewModel.Intent.UpdateLocation(
                        id,
                        name,
                        type,
                        parentId,
                        categoryId,
                    ),
                )
            },
            onDelete = { id ->
                vm.processIntent(
                    LocationManagementViewModel.Intent.DeleteLocation(id),
                )
            },
        )
    }
}
