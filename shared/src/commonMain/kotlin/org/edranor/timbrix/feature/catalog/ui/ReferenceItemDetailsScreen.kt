package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel
import org.edranor.timbrix.feature.catalog.presentation.ItemDetailsViewModel
import org.edranor.timbrix.theme.Dimens
import org.koin.compose.viewmodel.koinViewModel

@Suppress("ktlint:standard:function-naming", "FunctionName")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReferenceItemDetailsScreen(
    itemId: String,
    onBack: () -> Unit,
    viewModel: ItemDetailsViewModel = koinViewModel(),
) {
    val item by viewModel.item.collectAsState()

    LaunchedEffect(itemId) {
        viewModel.loadItem(itemId)
    }

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("Details", "Images", "References", "Variants")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(item?.title ?: "Loading...") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { paddingValues ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
        ) {
            TabRow(selectedTabIndex = selectedTabIndex) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        text = { Text(title) },
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                val currentItem = item
                if (currentItem == null) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                } else {
                    when (selectedTabIndex) {
                        0 -> DetailsTab(currentItem)
                        1 -> PlaceholderTab("Images")
                        2 -> PlaceholderTab("References")
                        3 -> PlaceholderTab("Variants")
                    }
                }
            }
        }
    }
}

@Suppress("ktlint:standard:function-naming", "FunctionName")
@Composable
private fun DetailsTab(item: ReferenceItemModel) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.paddingMedium),
    ) {
        DetailRow("Title", item.title)
        DetailRow("Country", item.displayCountry)
        DetailRow("Catalog Code", item.catalogCode)
        DetailRow("Source Ref", item.sourceRef)
        DetailRow("Issue Date", item.issueDate)
        DetailRow("Face Value", item.displayFaceValue)
        DetailRow("Denomination", item.displayDenominationName)

        item.details.forEach { (key, value) ->
            DetailRow(key.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }, value.jsonPrimitive.content)
        }
    }
}

@Suppress("ktlint:standard:function-naming", "FunctionName")
@Composable
private fun DetailRow(
    label: String,
    value: String?,
) {
    if (value.isNullOrBlank()) return
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall)) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Suppress("ktlint:standard:function-naming", "FunctionName")
@Composable
private fun PlaceholderTab(title: String) {
    Box(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "$title tab coming soon!",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}
