package org.edranor.timbrix.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.edranor.timbrix.presentation.CatalogsViewModel
import org.edranor.timbrix.presentation.CategoriesViewModel
import org.edranor.timbrix.presentation.ConditionsViewModel
import org.edranor.timbrix.presentation.CountriesViewModel
import org.edranor.timbrix.theme.Dimens
import org.koin.compose.viewmodel.koinViewModel

/**
 * The screen for managing application reference data.
 *
 * It provides a split-pane layout with a list of tables on the left and
 * an editor for the selected table on the right. Supported editors include
 * Catalogs, Countries, Categories, and Conditions.
 *
 * @param repository The repository for accessing collectibles data.
 * @param onBack Callback invoked when the user navigates back.
 * @param viewModel The ViewModel providing state for this screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun ReferenceDataScreen(onBack: () -> Unit) {
    var selectedTable by remember { mutableStateOf("Catalogs") }
    val tables = listOf("Catalogs", "Countries", "Denominations", "Categories", "Conditions")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reference Data") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("←", style = MaterialTheme.typography.titleLarge)
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
            )
        },
    ) { padding ->
        Row(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Master Pane (Left)
            Column(modifier = Modifier.width(Dimens.sidePanelWidth).fillMaxHeight().padding(Dimens.paddingMedium)) {
                Text("Tables", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = Dimens.paddingMedium))
                tables.forEach { table ->
                    TextButton(
                        onClick = { selectedTable = table },
                        modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.paddingExtraSmall),
                    ) {
                        Text(
                            table,
                            color = if (selectedTable == table) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Divider
            Box(
                modifier =
                    Modifier.width(
                        Dimens.dividerThickness,
                    ).fillMaxHeight().background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)),
            )

            // Detail Pane (Right)
            Box(modifier = Modifier.weight(1f).fillMaxHeight().padding(Dimens.paddingMedium)) {
                when (selectedTable) {
                    "Catalogs" -> {
                        val catalogsViewModel: CatalogsViewModel = koinViewModel()
                        CatalogEditor(catalogsViewModel)
                    }
                    "Countries" -> {
                        val countriesViewModel: CountriesViewModel = koinViewModel()
                        CountryEditor(countriesViewModel)
                    }
                    "Categories" -> {
                        val categoriesViewModel: CategoriesViewModel = koinViewModel()
                        CategoryEditor(categoriesViewModel)
                    }
                    "Denominations" -> {
                        val denominationsViewModel: org.edranor.timbrix.presentation.DenominationsViewModel = koinViewModel()
                        DenominationEditor(denominationsViewModel)
                    }
                    "Conditions" -> {
                        val conditionsViewModel: ConditionsViewModel = koinViewModel()
                        ConditionEditor(conditionsViewModel)
                    }
                    else -> Text("Editor for $selectedTable coming soon...", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
