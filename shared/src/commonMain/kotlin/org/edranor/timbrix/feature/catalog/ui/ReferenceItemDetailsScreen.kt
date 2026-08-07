package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel
import org.edranor.timbrix.feature.catalog.presentation.ItemDetailsViewModel
import org.edranor.timbrix.theme.Dimens
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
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
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun DetailsTab(
    item: ReferenceItemModel,
    imageBlob: ByteArray?,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.paddingLarge, vertical = Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        // Hero Section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
            verticalAlignment = Alignment.Top,
        ) {
            // Left: Large prominent image
            CatalogItemImage(
                item = item,
                onLoadImageBlob = { imageBlob },
                modifier =
                    Modifier
                        .size(240.dp)
                        .shadow(elevation = 8.dp, shape = RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp)),
            )

            // Right: Core Identity fields bold and beautiful
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(percent = 50),
                    ) {
                        Text(
                            text = item.displayCountry ?: "Unknown Country",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }

                    Text(
                        text = "•",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Text(
                        text = item.catalogCode ?: "Unknown Code",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // High-level overview attributes
                DetailGrid(
                    listOf(
                        "Source Ref" to item.sourceRef,
                        "Issue Date" to item.issueDate,
                        "Face Value" to item.displayFaceValue,
                        "Denomination" to item.displayDenominationName,
                    ),
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = Dimens.paddingMedium),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        )

        // Characteristics Section
        val physicalKeys = listOf("format", "emission", "color", "colour", "watermark", "perforation", "size")
        val physicalMap = item.details.filterKeys { it.lowercase() in physicalKeys }
        if (physicalMap.isNotEmpty()) {
            DetailSection(
                title = "Physical Characteristics",
                items =
                    physicalMap.map { (key, value) ->
                        key.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() } to value.jsonPrimitive.content
                    },
            )
        }

        // Production Section
        val productionKeys = listOf("printer", "printing method", "designers", "print run")
        val productionMap = item.details.filterKeys { it.lowercase() in productionKeys }
        if (productionMap.isNotEmpty()) {
            DetailSection(
                title = "Production",
                items =
                    productionMap.map { (key, value) ->
                        key.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() } to value.jsonPrimitive.content
                    },
            )
        }

        // Other attributes
        val usedKeys = physicalKeys + productionKeys
        val otherDetails = item.details.filterKeys { it.lowercase() !in usedKeys }
        if (otherDetails.isNotEmpty()) {
            DetailSection(
                title = "Other Attributes",
                items =
                    otherDetails.map { (key, value) ->
                        key.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() } to value.jsonPrimitive.content
                    },
            )
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun DetailGrid(items: List<Pair<String, String?>>) {
    val validItems = items.filter { !it.second.isNullOrBlank() }
    if (validItems.isEmpty()) return

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        val rows = validItems.chunked(2)
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    DetailRow(rowItems[0].first, rowItems[0].second)
                }
                Box(modifier = Modifier.weight(1f)) {
                    if (rowItems.size > 1) {
                        DetailRow(rowItems[1].first, rowItems[1].second)
                    }
                }
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun DetailSection(
    title: String,
    items: List<Pair<String, String?>>,
) {
    val validItems = items.filter { !it.second.isNullOrBlank() }
    if (validItems.isEmpty()) return

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = Dimens.paddingMedium),
            letterSpacing = TextUnit(1.5f, TextUnitType.Sp),
        )
        DetailGrid(validItems)
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun DetailRow(
    label: String,
    value: String?,
) {
    if (value.isNullOrBlank()) return
    Column(modifier = Modifier.widthIn(min = 120.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun PlaceholderTab(title: String) {
    Box(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "$title tab coming soon!",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}
