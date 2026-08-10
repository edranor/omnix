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
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
    val allTags by viewModel.allTags.collectAsState()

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
            PrimaryTabRow(selectedTabIndex = selectedTabIndex) {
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
                        1 -> TagsTab(currentItem, allTags)
                        2 -> ImagesTab(currentItem, viewModel::loadImageBlob)
                        3 -> ReferencesTab(currentItem)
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
                        enableHoverZoom = false,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun TagsTab(
    item: ReferenceItemModel,
    allTags: List<String>,
) {
    val assignedThemesStr = item.details["Themes"]?.jsonPrimitive?.content ?: ""
    val assignedTags = assignedThemesStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    val availableTags = allTags.filter { it !in assignedTags }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        if (assignedTags.isNotEmpty()) {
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
                    Text(
                        text = "ASSIGNED TAGS",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = TextUnit(1.5f, TextUnitType.Sp),
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                        verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                    ) {
                        assignedTags.forEach { tag ->
                            androidx.compose.material3.FilterChip(
                                selected = true,
                                onClick = { /* Future edit functionality */ },
                                label = { Text(tag) },
                            )
                        }
                    }
                }
            }
        }

        if (availableTags.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge),
                    verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                ) {
                    Text(
                        text = "UNASSIGNED TAGS",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = TextUnit(1.5f, TextUnitType.Sp),
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                        verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                    ) {
                        availableTags.forEach { tag ->
                            androidx.compose.material3.FilterChip(
                                selected = false,
                                onClick = { /* Future edit functionality */ },
                                label = { Text(tag) },
                            )
                        }
                    }
                }
            }
        }

        if (assignedTags.isEmpty() && availableTags.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No tags available", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun ImagesTab(
    item: ReferenceItemModel,
    onLoadImageBlob: suspend (String) -> ByteArray?,
) {
    val allImages =
        buildList {
            item.primaryImage?.let { add(it) }
            addAll(item.images)
        }.distinct()

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        if (allImages.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No images available", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(minSize = 200.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(Dimens.paddingMedium),
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
            ) {
                items(allImages.size) { index ->
                    Card(
                        modifier = Modifier.fillMaxWidth().height(250.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Black),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(Dimens.paddingMedium), contentAlignment = Alignment.Center) {
                            CatalogItemImage(
                                // In the future, this should load the specific image by ID, not just primary
                                item = item,
                                onLoadImageBlob = onLoadImageBlob,
                                modifier = Modifier.fillMaxSize(),
                                backgroundColor = Color.Black,
                                enableHoverZoom = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun ReferencesTab(item: ReferenceItemModel) {
    if (item.allCatalogs.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No catalog references available", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        item.allCatalogs.forEach { catRef ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${catRef.name} (${catRef.code}): ${catRef.value}",
                        style = MaterialTheme.typography.bodyLarge,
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
    if (majorVariants.size <= 1 && minorVariants.size <= 1 && overprintVariants.size <= 1) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No other variants loaded", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    var selectedFilter by remember { mutableStateOf("All") }
    val filters =
        buildList {
            add("All")
            if (majorVariants.size > 1) add("Major")
            if (minorVariants.size > 1) add("Minor")
            if (overprintVariants.size > 1) add("Overprint")
        }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        ) {
            filters.forEach { filter ->
                androidx.compose.material3.FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter) },
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
        ) {
            if (majorVariants.size > 1 && (selectedFilter == "All" || selectedFilter == "Major")) {
                VariantSection("Major Variant Group", majorVariants, item.majorVariantRootSourceRef, item.id)
            }
            if (minorVariants.size > 1 && (selectedFilter == "All" || selectedFilter == "Minor")) {
                VariantSection("Minor Variant Group", minorVariants, item.minorVariantRootSourceRef, item.id)
            }
            if (overprintVariants.size > 1 && (selectedFilter == "All" || selectedFilter == "Overprint")) {
                VariantSection("Overprint Variant Group", overprintVariants, item.overprintRootSourceRef, item.id)
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun VariantSection(
    title: String,
    variants: List<ReferenceItemModel>,
    rootSourceRef: String?,
    currentItemId: String,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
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

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            ) {
                val baseItem = variants.find { it.sourceRef != null && it.sourceRef == rootSourceRef }
                val children = variants.filter { it.id != baseItem?.id }

                if (baseItem != null) {
                    VariantRow(baseItem, rootSourceRef, baseItem.id == currentItemId, isChild = false)
                }

                children.forEachIndexed { index, variant ->
                    VariantRow(variant, rootSourceRef, variant.id == currentItemId, isChild = baseItem != null)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun VariantRow(
    variant: ReferenceItemModel,
    rootSourceRef: String?,
    isCurrentItem: Boolean,
    isChild: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.paddingSmall),
    ) {
        if (isChild) {
            Text(
                text = "└─ ",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.padding(end = Dimens.paddingSmall),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        ) {
            val catalogCodeStr = variant.catalogCode?.let { "[${variant.defaultCatalogName ?: "?"}: $it] " } ?: ""
            val currentStr = if (isCurrentItem) " (Current)" else ""
            val titleText = catalogCodeStr + variant.title + currentStr

            Text(
                text = titleText,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isCurrentItem) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isCurrentItem) MaterialTheme.colorScheme.primary else androidx.compose.material3.LocalContentColor.current,
            )

            val details =
                buildList {
                    variant.issueDate?.let { add("Issued: $it") }
                    variant.faceValue?.let { add("Face Value: $it") }
                    variant.details["Watermark"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }?.let { add("Wmk: $it") }
                    variant.details["Colors"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }?.let { add("Colour: $it") }
                    variant.details["Perforation"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }?.let { add("Perf: $it") }
                }

            if (details.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                    verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                ) {
                    details.forEach { detail ->
                        Text(text = detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
