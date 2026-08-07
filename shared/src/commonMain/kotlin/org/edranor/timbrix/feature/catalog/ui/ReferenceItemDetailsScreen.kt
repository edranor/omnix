package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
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
    val imageBlob by viewModel.imageBlob.collectAsState()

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
                        0 -> DetailsTab(currentItem, imageBlob)
                        1 -> PlaceholderTab("Images")
                        2 -> PlaceholderTab("References")
                        3 -> PlaceholderTab("Variants")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Suppress("ktlint:standard:function-naming", "FunctionName")
@Composable
private fun DetailsTab(
    item: ReferenceItemModel,
    imageBlob: ByteArray?,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.paddingMedium),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        // Top section with Image and Identity Card
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
        ) {
            // Identity Card takes remaining width
            DetailCard(
                title = "Identity",
                modifier = Modifier.weight(1f),
            ) {
                DetailRow("Title", item.title)
                DetailRow("Country", item.displayCountry)
                DetailRow("Catalog Code", item.catalogCode)
                DetailRow("Source Ref", item.sourceRef)
            }

            // Image on the right
            CatalogItemImage(
                item = item,
                onLoadImageBlob = { imageBlob },
                modifier =
                    Modifier
                        .size(160.dp)
                        .clip(RoundedCornerShape(8.dp)),
            )
        }

        // Characteristics Card
        DetailCard(title = "Characteristics") {
            DetailRow("Issue Date", item.issueDate)
            DetailRow("Face Value", item.displayFaceValue)
            DetailRow("Denomination", item.displayDenominationName)

            // Look for known physical characteristics in JSON
            val physicalKeys = listOf("format", "emission", "color", "colour", "watermark", "perforation", "size")
            item.details.filterKeys { it.lowercase() in physicalKeys }.forEach { (key, value) ->
                val formattedKey = key.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                DetailRow(formattedKey, value.jsonPrimitive.content)
            }
        }

        // Production Card
        DetailCard(title = "Production") {
            val productionKeys = listOf("printer", "printing method", "designers", "print run")
            item.details.filterKeys { it.lowercase() in productionKeys }.forEach { (key, value) ->
                val formattedKey = key.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                DetailRow(formattedKey, value.jsonPrimitive.content)
            }
        }

        // Other attributes
        val usedKeys =
            listOf(
                "format", "emission", "color", "colour", "watermark",
                "perforation", "size", "printer", "printing method",
                "designers", "print run",
            )
        val otherDetails = item.details.filterKeys { it.lowercase() !in usedKeys }
        if (otherDetails.isNotEmpty()) {
            DetailCard(title = "Other Attributes") {
                otherDetails.forEach { (key, value) ->
                    val formattedKey = key.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                    DetailRow(formattedKey, value.jsonPrimitive.content)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Suppress("ktlint:standard:function-naming", "FunctionName")
@Composable
private fun DetailCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.padding(Dimens.paddingMedium)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = Dimens.paddingMedium),
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                content()
            }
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
    Column {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
