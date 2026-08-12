package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Palette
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel
import org.edranor.timbrix.feature.catalog.presentation.ItemDetailsViewModel
import org.edranor.timbrix.theme.Dimens
import org.koin.compose.viewmodel.koinViewModel

/**
 * Displays the comprehensive details for a specific catalog item.
 * This screen provides tabs for viewing the item's properties (split by general and specifics based on the schema),
 * viewing associated images, managing tags, and exploring related variant items.
 *
 * @param itemId The unique ID of the reference item to load and display.
 * @param startInEditMode If true, automatically opens the EditItemDialog when the screen loads.
 * @param onBack Callback invoked to navigate back to the previous screen.
 * @param viewModel The view model managing the state for this specific item's details.
 * @param layoutViewModel The view model providing the ordered lists of fields for the UI schema.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun ReferenceItemDetailsScreen(
    itemId: String,
    startInEditMode: Boolean = false,
    onBack: () -> Unit,
    viewModel: ItemDetailsViewModel = koinViewModel(),
    layoutViewModel: org.edranor.timbrix.feature.catalog.presentation.CatalogLayoutViewModel = koinViewModel(),
) {
    val item by viewModel.item.collectAsState()
    val detailGeneralFields by layoutViewModel.detailGeneralFields.collectAsState()
    val detailSpecificsFields by layoutViewModel.detailSpecificsFields.collectAsState()
    val imageBlob by viewModel.imageBlob.collectAsState()
    val itemImages by viewModel.itemImages.collectAsState()
    val majorVariants by viewModel.majorVariants.collectAsState()
    val minorVariants by viewModel.minorVariants.collectAsState()
    val overprintVariants by viewModel.overprintVariants.collectAsState()
    val allTags by viewModel.allTags.collectAsState()
    val tagsFieldName by viewModel.tagsFieldName.collectAsState()
    val allColumns by layoutViewModel.allColumns.collectAsState()

    LaunchedEffect(itemId) {
        viewModel.loadItem(itemId)
    }

    LaunchedEffect(item?.categoryId) {
        item?.categoryId?.let {
            layoutViewModel.setActiveCategory(it)
        }
    }

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("Details", "Images", "Tags", "Variants")

    var showSettings by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(startInEditMode) }
    var panelOnLeft by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Item Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.loadItem(itemId)
                            showEditDialog = true
                        },
                    ) {
                        Icon(imageVector = Icons.Outlined.Edit, contentDescription = "Edit")
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(imageVector = Icons.Outlined.Palette, contentDescription = "Layout Settings")
                    }
                },
            )
        },
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            Column(
                modifier = Modifier.fillMaxSize(),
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
                            0 ->
                                DetailsTab(
                                    currentItem,
                                    viewModel::loadImageBlob,
                                    detailGeneralFields,
                                    detailSpecificsFields,
                                    layoutViewModel.detailColumnAbbreviations.collectAsState().value,
                                    viewModel.validationRules.collectAsState().value,
                                )
                            1 -> ImagesTab(currentItem, viewModel::loadImageBlob)
                            2 -> {
                                val validationRulesMap = viewModel.validationRules.collectAsState().value
                                val aliases =
                                    validationRulesMap.entries.firstOrNull {
                                        it.key.equals(tagsFieldName, ignoreCase = true)
                                    }?.value?.import_aliases ?: emptyList()
                                TagsTab(currentItem, allTags, viewModel::toggleTag, tagsFieldName, aliases)
                            }
                            3 -> VariantsTab(currentItem, majorVariants, minorVariants, overprintVariants)
                        }
                    }
                }
            }

            if (showSettings) {
                val panelAlignment = if (panelOnLeft) Alignment.CenterStart else Alignment.CenterEnd
                Box(modifier = Modifier.align(panelAlignment)) {
                    DetailSettingsPanel(
                        onDismissRequest = { showSettings = false },
                        onToggleSide = { panelOnLeft = !panelOnLeft },
                        allColumns = allColumns,
                        generalFields = detailGeneralFields,
                        specificsFields = detailSpecificsFields,
                        hiddenFields = layoutViewModel.detailHiddenFields.collectAsState().value,
                        abbreviations = layoutViewModel.detailColumnAbbreviations.collectAsState().value,
                        onSave = { gen, spec, hid ->
                            layoutViewModel.updateDetailFields(gen, spec, hid)
                        },
                        onSaveAsDefault = {
                            layoutViewModel.saveDetailFieldsAsDefault()
                            showSettings = false
                        },
                        onAbbreviationChange = layoutViewModel::setDetailColumnAbbreviation,
                    )
                }
            }
        }

        if (showEditDialog && item != null) {
            val availableDynamicKeys =
                allColumns
                    .filterIsInstance<org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.DynamicDetail>()
                    .map { it.jsonKey }
            val validationRules by viewModel.validationRules.collectAsState()
            val autocompleteValues by viewModel.autocompleteValues.collectAsState()
            val publishers by viewModel.publishers.collectAsState()
            val dataSources by viewModel.dataSources.collectAsState()
            EditItemDialog(
                item = item!!,
                itemImages = itemImages,
                availableDynamicKeys = availableDynamicKeys,
                validationRules = validationRules,
                autocompleteValues = autocompleteValues,
                allTags = allTags,
                publishers = publishers,
                dataSources = dataSources,
                detailGeneralFields = detailGeneralFields,
                detailSpecificsFields = detailSpecificsFields,
                onDismiss = {
                    showEditDialog = false
                    if (startInEditMode) onBack()
                },
                onSave = {
                        title,
                        issueDate,
                        faceValue,
                        denominationText,
                        updatedDetails,
                        updatedCatalogs,
                        majorVariantSourceId,
                        majorVariantSourceRef,
                        minorVariantSourceId,
                        minorVariantSourceRef,
                        overprintSourceId,
                        overprintSourceRef,
                    ->
                    viewModel.updateItemDetails(
                        title = title,
                        issueDate = issueDate,
                        faceValue = faceValue,
                        denominationText = denominationText,
                        updatedDetailsMap = updatedDetails,
                        majorVariantRootSourceId = majorVariantSourceId,
                        majorVariantRootSourceRef = majorVariantSourceRef,
                        minorVariantRootSourceId = minorVariantSourceId,
                        minorVariantRootSourceRef = minorVariantSourceRef,
                        overprintRootSourceId = overprintSourceId,
                        overprintRootSourceRef = overprintSourceRef,
                        updatedCatalogs = updatedCatalogs,
                    )
                    showEditDialog = false
                    if (startInEditMode) onBack()
                },
                onAddImage = viewModel::addImage,
                onSetPrimaryImage = viewModel::setPrimaryImage,
                onDeleteImage = viewModel::deleteImage,
                onReorderImages = viewModel::reorderImages,
                onSearchReferenceItem = { query -> viewModel.searchReferenceItems(query, item!!.categoryId) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun DetailsTab(
    item: ReferenceItemModel,
    onLoadImageBlob: suspend (String) -> ByteArray?,
    generalFields: List<String>,
    specificsFields: List<String>,
    abbreviations: Map<String, String>,
    validationRules: Map<String, org.edranor.timbrix.feature.catalog.domain.FieldDefinition> = emptyMap(),
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.paddingLarge, vertical = Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        fun getFieldValue(columnId: String): Pair<String, String?> {
            val baseTitle =
                when (columnId) {
                    org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.Country.id -> "Country" to item.displayCountry
                    org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.Title.id -> "Title" to item.title
                    org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.SourceRef.id -> "Source Ref" to item.sourceRef
                    org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.DataSource.id ->
                        "Data Source" to
                            (item.sourceFullName ?: item.sourceId)
                    org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.CatalogCode.id ->
                        "Catalog Code" to
                            item.catalogCode
                    org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.Publisher.id ->
                        "Publisher" to
                            (item.defaultCatalogFullName ?: item.defaultCatalogName)
                    org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.Category.id ->
                        "Category" to
                            item.categoryId?.removePrefix("cat_")?.replaceFirstChar {
                                if (it.isLowerCase()) it.titlecase() else it.toString()
                            }
                    org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.Issued.id -> "Issue Date" to item.issueDate
                    org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.IssueYear.id ->
                        "Issue Year" to
                            (item.issueDate?.take(4) ?: "")
                    org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.FaceValue.id ->
                        "Face Value" to
                            item.displayFaceValue
                    org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.Denomination.id ->
                        "Denomination" to
                            item.displayDenominationName
                    org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.MajorVariant.id ->
                        "Major Variant" to
                            item.majorVariantRootSourceRef
                    org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.MinorVariant.id ->
                        "Minor Variant" to
                            item.minorVariantRootSourceRef
                    org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.Overprint.id ->
                        "Overprint" to
                            item.overprintRootSourceRef
                    else -> {
                        if (columnId.startsWith("blank_")) {
                            "Blank" to "BLANK_VALUE"
                        } else if (columnId.startsWith("dyn_")) {
                            val key = columnId.removePrefix("dyn_")
                            val rule = validationRules.entries.firstOrNull { it.key.equals(key, ignoreCase = true) }?.value
                            if (rule?.visibility?.in_details == false || rule?.type == "spacer") {
                                columnId to null
                            } else {
                                val displayKey = key.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                                val aliases = rule?.import_aliases ?: emptyList()
                                val value =
                                    item.details[key]?.jsonPrimitive?.content
                                        ?: aliases.firstNotNullOfOrNull { item.details[it]?.jsonPrimitive?.content }
                                displayKey to value
                            }
                        } else {
                            columnId to null
                        }
                    }
                }
            val title = abbreviations[columnId]?.takeIf { it.isNotBlank() } ?: baseTitle.first
            return title to baseTitle.second
        }

        val generalInfo = generalFields.map { getFieldValue(it) }
        val itemSpecifics = specificsFields.map { getFieldValue(it) }

        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
            verticalAlignment = Alignment.Top,
        ) {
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
                    }
                }

                DetailSection(
                    title = "General Information",
                    items = generalInfo,
                    columns = 2,
                    arrangeVertically = true,
                    modifier = Modifier.fillMaxHeight(),
                )
            }

            Card(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = MaterialTheme.shapes.medium,
            ) {
                IntrinsicMeasurementBarrier(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(Dimens.paddingLarge),
                        contentAlignment = Alignment.Center,
                    ) {
                        val allImages =
                            buildList {
                                item.primaryImage?.let { add(it) }
                                addAll(item.images)
                            }.distinct()

                        if (allImages.isEmpty()) {
                            CatalogItemImage(
                                item = item,
                                onLoadImageBlob = onLoadImageBlob,
                                modifier = Modifier.fillMaxSize(),
                                backgroundColor = null,
                                enableHoverZoom = false,
                            )
                        } else {
                            val pagerState = rememberPagerState(pageCount = { allImages.size })
                            val coroutineScope = rememberCoroutineScope()
                            Box(modifier = Modifier.fillMaxSize()) {
                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier.fillMaxSize(),
                                ) { page ->
                                    CatalogItemImage(
                                        item = item,
                                        imagePath = allImages[page],
                                        onLoadImageBlob = onLoadImageBlob,
                                        modifier = Modifier.fillMaxSize(),
                                        backgroundColor = Color.Black,
                                        contentPadding = PaddingValues(horizontal = 48.dp, vertical = 40.dp),
                                        enableHoverZoom = false,
                                        onLightboxDismissed = { newPage ->
                                            coroutineScope.launch {
                                                pagerState.scrollToPage(newPage)
                                            }
                                        },
                                    )
                                }

                                if (allImages.size > 1) {
                                    if (pagerState.currentPage > 0) {
                                        IconButton(
                                            onClick = {
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(
                                                        pagerState.currentPage - 1,
                                                    )
                                                }
                                            },
                                            modifier = Modifier.align(Alignment.CenterStart),
                                        ) {
                                            Icon(Icons.Outlined.ChevronLeft, "Previous", tint = Color.White)
                                        }
                                    }
                                    if (pagerState.currentPage < allImages.size - 1) {
                                        IconButton(
                                            onClick = {
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(
                                                        pagerState.currentPage + 1,
                                                    )
                                                }
                                            },
                                            modifier = Modifier.align(Alignment.CenterEnd),
                                        ) {
                                            Icon(Icons.Outlined.ChevronRight, "Next", tint = Color.White)
                                        }
                                    }
                                    Text(
                                        text = "${pagerState.currentPage + 1} of ${allImages.size}",
                                        color = Color.White,
                                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (itemSpecifics.isNotEmpty()) {
            DetailSection(title = "Other Properties", items = itemSpecifics, columns = 3, arrangeVertically = true)
        }

        if (item.allCatalogs.isNotEmpty()) {
            DetailSection(
                title = "Catalog References",
                items = item.allCatalogs.sortedBy { it.name }.map { it.name to it.value },
                columns = 3,
                arrangeVertically = true,
            )
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun DetailGrid(
    items: List<Pair<String, String?>>,
    columns: Int = 2,
    arrangeVertically: Boolean = false,
) {
    val validItems = items.filter { !it.second.isNullOrBlank() }
    if (validItems.isEmpty()) return

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        val rows =
            if (arrangeVertically) {
                val numRows = (validItems.size + columns - 1) / columns
                (0 until numRows).map { r ->
                    (0 until columns).mapNotNull { c ->
                        validItems.getOrNull(c * numRows + r)
                    }
                }
            } else {
                validItems.chunked(columns)
            }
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
    arrangeVertically: Boolean = false,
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
                DetailGrid(validItems, columns, arrangeVertically)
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
    if (value == "BLANK_VALUE") {
        Box(modifier = Modifier.fillMaxWidth().height(24.dp))
        return
    }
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
        if (value.isNullOrBlank()) {
            Box(
                modifier =
                    Modifier
                        .weight(2f)
                        .height(24.dp)
                        .border(
                            androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                            MaterialTheme.shapes.extraSmall,
                        ),
            )
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(2f),
            )
        }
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
    onToggleTag: (String, Boolean) -> Unit,
    tagsFieldName: String,
    aliases: List<String> = emptyList(),
) {
    val assignedThemesStr =
        item.details[tagsFieldName]?.let {
            if (it is kotlinx.serialization.json.JsonPrimitive) it.content else it.toString().replace("\"", "")
        } ?: aliases.firstNotNullOfOrNull { alias ->
            item.details[alias]?.let {
                if (it is kotlinx.serialization.json.JsonPrimitive) it.content else it.toString().replace("\"", "")
            }
        } ?: ""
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
                                onClick = { onToggleTag(tag, false) },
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
                                item = item,
                                imagePath = allImages[index],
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
                color =
                    if (isCurrentItem) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        androidx.compose.material3.LocalContentColor.current
                    },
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
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IntrinsicMeasurementBarrier(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    androidx.compose.ui.layout.Layout(
        modifier = modifier,
        content = content,
        measurePolicy =
            object : androidx.compose.ui.layout.MeasurePolicy {
                override fun androidx.compose.ui.layout.MeasureScope.measure(
                    measurables: List<androidx.compose.ui.layout.Measurable>,
                    constraints: androidx.compose.ui.unit.Constraints,
                ): androidx.compose.ui.layout.MeasureResult {
                    val placeables = measurables.map { it.measure(constraints) }
                    val width = placeables.maxOfOrNull { it.width } ?: 0
                    val height = placeables.maxOfOrNull { it.height } ?: 0
                    return layout(width, height) {
                        placeables.forEach { it.placeRelative(0, 0) }
                    }
                }

                override fun androidx.compose.ui.layout.IntrinsicMeasureScope.maxIntrinsicHeight(
                    measurables: List<androidx.compose.ui.layout.IntrinsicMeasurable>,
                    width: Int,
                ): Int = 0

                override fun androidx.compose.ui.layout.IntrinsicMeasureScope.minIntrinsicHeight(
                    measurables: List<androidx.compose.ui.layout.IntrinsicMeasurable>,
                    width: Int,
                ): Int = 0

                override fun androidx.compose.ui.layout.IntrinsicMeasureScope.maxIntrinsicWidth(
                    measurables: List<androidx.compose.ui.layout.IntrinsicMeasurable>,
                    height: Int,
                ): Int = 0

                override fun androidx.compose.ui.layout.IntrinsicMeasureScope.minIntrinsicWidth(
                    measurables: List<androidx.compose.ui.layout.IntrinsicMeasurable>,
                    height: Int,
                ): Int = 0
            },
    )
}
