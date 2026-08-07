package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.SuggestionChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
    val majorVariants by viewModel.majorVariants.collectAsState()
    val minorVariants by viewModel.minorVariants.collectAsState()
    val overprintVariants by viewModel.overprintVariants.collectAsState()

    LaunchedEffect(itemId) {
        viewModel.loadItem(itemId)
    }

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("Details", "Tags", "Images", "References", "Variants")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Item Details") },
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
                        0 -> DetailsTab(currentItem, viewModel::loadImageBlob)
                        1 -> TagsTab(currentItem)
                        2 -> PlaceholderTab("Images")
                        3 -> PlaceholderTab("References")
                        4 -> VariantsTab(currentItem, majorVariants, minorVariants, overprintVariants)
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
    onLoadImageBlob: suspend (String) -> ByteArray?,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.paddingLarge, vertical = Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        val itemSpecifics =
            item.details.filterKeys { it.lowercase() !in listOf("source", "themes") }.map { (key, value) ->
                key.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() } to value.jsonPrimitive.content
            }

        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
            verticalAlignment = Alignment.Top,
        ) {
            val headerInfo =
                listOf(
                    "Country" to item.displayCountry,
                    "Title" to item.title,
                )

            val generalInfo =
                listOf(
                    "Source Ref" to item.sourceRef,
                    "Data Source" to (item.sourceFullName ?: item.sourceId),
                    "Catalog Code" to item.catalogCode,
                    "Publisher" to (item.defaultCatalogFullName ?: item.defaultCatalogName),
                    "Category" to
                        item.categoryId?.removePrefix("cat_")?.replaceFirstChar {
                            if (it.isLowerCase()) it.titlecase() else it.toString()
                        },
                    "Issue Date" to item.issueDate,
                    "Face Value" to item.displayFaceValue,
                    "Denomination" to item.displayDenominationName,
                    "Major Variant" to item.majorVariantRootSourceRef,
                    "Minor Variant" to item.minorVariantRootSourceRef,
                    "Overprint" to item.overprintRootSourceRef,
                )

            // Top Half: Info (2.5 cols) + Image (1 col)
            Column(
                modifier = Modifier.weight(2.5f),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge),
                        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                    ) {
                        val categoryTitle =
                            item.categoryId
                                ?.removePrefix("cat_")
                                ?.removeSuffix("s")
                                ?.uppercase() ?: "ITEM"

                        Text(
                            text = categoryTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = Dimens.paddingSmall),
                            letterSpacing = TextUnit(1.5f, TextUnitType.Sp),
                        )

                        headerInfo.forEach { item ->
                            if (!item.second.isNullOrBlank()) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "${item.first}:",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(0.166f),
                                    )
                                    Text(
                                        text = item.second ?: "",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(0.834f),
                                    )
                                }
                            }
                        }
                    }
                }

                DetailSection(
                    title = "General Information",
                    items = generalInfo,
                    columns = 2,
                    modifier = Modifier.fillMaxHeight(),
                )
            }

            Card(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = MaterialTheme.shapes.medium,
            ) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(Dimens.paddingLarge),
                    contentAlignment = Alignment.Center,
                ) {
                    CatalogItemImage(
                        item = item,
                        onLoadImageBlob = onLoadImageBlob,
                        modifier = Modifier.fillMaxSize(),
                        backgroundColor = Color.Transparent,
                    )
                }
            }
        }

        if (itemSpecifics.isNotEmpty()) {
            DetailSection(title = "Item Specifics", items = itemSpecifics, columns = 3)
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun DetailGrid(
    items: List<Pair<String, String?>>,
    columns: Int = 2,
) {
    val validItems = items.filter { !it.second.isNullOrBlank() }
    if (validItems.isEmpty()) return

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        val rows = validItems.chunked(columns)
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
            ) {
                rowItems.forEach { item ->
                    Box(modifier = Modifier.weight(1f)) {
                        DetailRow(item.first, item.second)
                    }
                }
                repeat(columns - rowItems.size) {
                    Box(modifier = Modifier.weight(1f))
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
    columns: Int = 2,
    modifier: Modifier = Modifier,
) {
    val validItems = items.filter { !it.second.isNullOrBlank() }
    if (validItems.isEmpty()) return

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge)) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = Dimens.paddingMedium),
                letterSpacing = TextUnit(1.5f, TextUnitType.Sp),
            )

            if (validItems.isNotEmpty()) {
                DetailGrid(validItems, columns)
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun DetailRow(
    label: String,
    value: String?,
) {
    if (value.isNullOrBlank()) return
    Row(
        modifier = Modifier.widthIn(min = 120.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(2f),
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

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun TagsTab(item: ReferenceItemModel) {
    val themesStr = item.details["Themes"]?.jsonPrimitive?.content ?: ""
    val tags = themesStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    if (tags.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No tags available", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(Dimens.paddingLarge),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(Dimens.paddingLarge),
            verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
        ) {
            Text(
                text = "THEMES",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = TextUnit(1.5f, TextUnitType.Sp),
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            ) {
                tags.forEach { tag ->
                    SuggestionChip(
                        onClick = { },
                        label = { Text(tag) },
                    )
                }
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun VariantsTab(
    item: ReferenceItemModel,
    majorVariants: List<ReferenceItemModel>,
    minorVariants: List<ReferenceItemModel>,
    overprintVariants: List<ReferenceItemModel>,
) {
    if (majorVariants.isEmpty() && minorVariants.isEmpty() && overprintVariants.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No variants available", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        if (majorVariants.isNotEmpty()) {
            VariantSection("Major Variants", majorVariants)
        }
        if (minorVariants.isNotEmpty()) {
            VariantSection("Minor Variants", minorVariants)
        }
        if (overprintVariants.isNotEmpty()) {
            VariantSection("Overprint Variants", overprintVariants)
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun VariantSection(
    title: String,
    variants: List<ReferenceItemModel>,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = TextUnit(1.5f, TextUnitType.Sp),
        )
        variants.forEach { variant ->
            VariantCard(variant)
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun VariantCard(variant: ReferenceItemModel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(text = variant.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(text = variant.catalogCode ?: "Unknown Code", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
