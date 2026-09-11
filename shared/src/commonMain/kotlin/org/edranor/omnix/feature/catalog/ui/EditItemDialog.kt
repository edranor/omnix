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

@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material3.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.theme.Dimens

/**
 * A dialog screen for creating or editing a reference item in the catalog.
 * It provides tabs for editing standard properties, dynamic category-specific details,
 * images, and catalog reference codes.
 *
 * @param item The existing ReferenceItemModel to edit, or a new empty model.
 * @param itemImages A list of images currently associated with this item.
 * @param availableDynamicKeys List of keys available for dynamic attributes based on the category.
 * @param validationRules A map defining the UI and validation schema for dynamic fields.
 * @param autocompleteValues Historical values across the catalog used for text autocompletion.
 * @param allTags Available tags in the workspace for selection.
 * @param publishers A list of catalog publishers (e.g., Michel, Scott) for mapping codes.
 * @param detailGeneralFields Ordered list of keys that belong to the "General" section.
 * @param detailSpecificsFields Ordered list of keys that belong to the "Specifics" section.
 * @param onDismiss Callback to close the dialog without saving.
 * @param onSave Callback invoked with the updated fields when the user confirms their changes.
 * @param onAddImage Callback invoked when a new image file is uploaded.
 * @param onSetPrimaryImage Callback to set a specific image as the primary cover.
 * @param onDeleteImage Callback to remove an image.
 * @param onReorderImages Callback invoked when the image order is changed via drag-and-drop.
 * @param onUpdateSchema Optional callback to update the validation schema rules.
 * @param dataSources A list of data sources for fetching reference data for variants.
 * @param onSearchReferenceItem Optional callback to search for another reference item.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditItemDialog(
    item: ReferenceItemModel,
    itemImages: List<org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel>,
    availableDynamicKeys: List<String>,
    validationRules: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>,
    onUpdateSchema: ((List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>) -> Unit)? = null,
    autocompleteValues: Map<String, List<String>> = emptyMap(),
    allTags: List<String>,
    publishers: List<org.edranor.omnix.feature.catalog.domain.PublisherModel>,
    editVisibleFields: List<org.edranor.omnix.ui.components.table.LayoutNode> = emptyList(),
    onUpdateEditSettings: ((List<org.edranor.omnix.ui.components.table.LayoutNode>) -> Unit)? = null,
    initialTab: String = "Details",
    onTabChanged: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
    dataSources: List<org.edranor.omnix.feature.referencedata.domain.DataSourceModel>,
    onSave: (
        title: String,
        issueDate: String?,
        faceValue: String?,
        denominationText: String?,
        updatedDetails: Map<String, String>,
        updatedCatalogs: List<org.edranor.omnix.feature.catalog.domain.CatalogReference>,
        majorVariantSourceId: String?,
        majorVariantSourceRef: String?,
        minorVariantSourceId: String?,
        minorVariantSourceRef: String?,
        overprintSourceId: String?,
        overprintSourceRef: String?,
    ) -> Unit,
    onAddImage: (ByteArray) -> Unit,
    onSetPrimaryImage: (String) -> Unit,
    onDeleteImage: (String) -> Unit,
    onToggleAltImage: (String, Boolean) -> Unit,
    onReorderImages: (List<String>) -> Unit,
    onSearchReferenceItem: (suspend (String) -> List<ReferenceItemModel>)? = null,
) {
    var title by remember { mutableStateOf(item.title) }
    var issueDate by remember { mutableStateOf(item.issueDate ?: "") }
    var faceValue by remember { mutableStateOf(item.faceValue ?: "") }
    var displayCountry by remember {
        mutableStateOf(
            item.details["Country"] ?: item.displayCountry ?: "",
        )
    }
    var publisherName by remember {
        mutableStateOf(
            item.details["Publisher"] ?: item.defaultCatalogFullName ?: item.defaultCatalogName ?: "",
        )
    }
    var catalogRef by remember {
        mutableStateOf(
            item.details["Catalog Ref"] ?: item.catalogCode ?: "",
        )
    }
    var denominationText by remember {
        mutableStateOf(
            if (!item.denominationName.isNullOrBlank()) {
                item.denominationName
            } else if (!item.denominationSymbol.isNullOrBlank()) {
                item.denominationSymbol
            } else {
                ""
            },
        )
    }
    val userAddedKeys =
        remember {
            item.details["_user_added_keys"]?.let {
                it.split(",").filter { key -> key.isNotBlank() }.toSet()
            } ?: emptySet()
        }

    val detailsList =
        remember {
            val initialMap = mutableMapOf<String, String>()
            val reverseAliasMap =
                validationRules.flatMap { rule ->
                    (rule.import_aliases ?: emptyList()).map { alias -> alias.lowercase() to rule.name }
                }.toMap()
            item.details.forEach { (k, v) ->
                val primaryKey = reverseAliasMap[k.lowercase()] ?: k
                if (primaryKey == "_user_added_keys") return@forEach
                val rule = validationRules.firstOrNull { it.name.equals(primaryKey, ignoreCase = true) }
                if (rule?.ignored == true) return@forEach
                val strVal = v
                if (strVal.isNotBlank()) {
                    initialMap[primaryKey] = strVal
                }
            }
            // Add any missing fields from validation rules that should be in editor
            validationRules.forEach { rule ->
                if (!initialMap.containsKey(rule.name) && !rule.ignored) {
                    initialMap[rule.name] = ""
                }
            }
            val schemaOrder = validationRules.map { it.name }
            val sortedEntries =
                initialMap.entries.map { it.key to it.value }.sortedWith { a, b ->
                    val indexASchema = schemaOrder.indexOfFirst { it.equals(a.first, ignoreCase = true) }
                    val indexBSchema = schemaOrder.indexOfFirst { it.equals(b.first, ignoreCase = true) }

                    if (indexASchema != -1 && indexBSchema != -1) {
                        indexASchema.compareTo(indexBSchema)
                    } else if (indexASchema != -1) {
                        -1
                    } else if (indexBSchema != -1) {
                        1
                    } else {
                        a.first.compareTo(b.first)
                    }
                }
            mutableStateListOf(*sortedEntries.toTypedArray())
        }

    val isTitleBlank = title.isBlank()
    val isDynamicFieldBlank =
        detailsList.any { (key, value) ->
            if (key.isBlank()) return@any true

            val rule =
                validationRules.firstOrNull {
                    it.name.equals(key, ignoreCase = true) || it.import_aliases?.any {
                            alias ->
                        alias.equals(key, ignoreCase = true)
                    } == true
                }

            if (value.isBlank()) {
                if (rule?.required == true) return@any true
                return@any false
            }

            if (rule != null) {
                if (rule.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.NUMBER && value.toDoubleOrNull() == null) return@any true
                if (rule.regex != null && !Regex(rule.regex).matches(value)) return@any true
            }
            false
        }
    val isFormValid = !isTitleBlank && !isDynamicFieldBlank

    val readOnlyKeys =
        remember(validationRules) {
            val hardcoded =
                listOf("Colnect ID", "url", "Stamp ID", "Coin ID", "Banknote ID", "DataSource", "Data Source", "Source", "data_source.name")
            val fromSchema = validationRules.filter { it.read_only }.map { it.name }
            val aliases = validationRules.filter { it.read_only }.flatMap { it.import_aliases ?: emptyList() }
            (hardcoded + fromSchema + aliases).distinct()
        }

    val tabs = listOf("Details", "Images", "Catalogs", "Tags", "Variants")
    var selectedTabIndex by remember { mutableIntStateOf(tabs.indexOf(initialTab).coerceAtLeast(0)) }
    val catalogsList = remember { mutableStateListOf(*item.allCatalogs.toTypedArray()) }

    var majorVariantSourceId by remember { mutableStateOf(item.majorVariantRootSourceId?.value ?: item.sourceId?.value ?: "") }
    var majorVariantSourceRef by remember { mutableStateOf(item.majorVariantRootSourceRef ?: "") }
    var minorVariantSourceId by remember { mutableStateOf(item.minorVariantRootSourceId?.value ?: item.sourceId?.value ?: "") }
    var minorVariantSourceRef by remember { mutableStateOf(item.minorVariantRootSourceRef ?: "") }
    var overprintSourceId by remember { mutableStateOf(item.overprintRootSourceId?.value ?: item.sourceId?.value ?: "") }
    var overprintSourceRef by remember { mutableStateOf(item.overprintRootSourceRef ?: "") }

    var searchVariantFor by remember { mutableStateOf<String?>(null) }

    if (searchVariantFor != null && onSearchReferenceItem != null) {
        VariantSearchDialog(
            onSearch = onSearchReferenceItem,
            onItemSelected = { sId, sRef ->
                when (searchVariantFor) {
                    "Major" -> {
                        majorVariantSourceId = sId
                        majorVariantSourceRef = sRef
                    }
                    "Minor" -> {
                        minorVariantSourceId = sId
                        minorVariantSourceRef = sRef
                    }
                    "Overprint" -> {
                        overprintSourceId = sId
                        overprintSourceRef = sRef
                    }
                }
                searchVariantFor = null
            },
            onDismissRequest = { searchVariantFor = null },
        )
    }

    var showConfirmClose by remember { mutableStateOf(false) }
    var isSchemaEditMode by remember { mutableStateOf(false) }
    var showGlobalSchemaEditor by remember { mutableStateOf(false) }
    val initialDetailsStr = remember { detailsList.joinToString { "${it.first}=${it.second}" } }
    val initialCatalogsStr = remember { catalogsList.joinToString { "${it.code}=${it.name}=${it.value}" } }

    val hasUnsavedChanges by remember {
        derivedStateOf {
            title != item.title ||
                issueDate != (item.issueDate ?: "") ||
                faceValue != (item.faceValue ?: "") ||
                majorVariantSourceId != (item.majorVariantRootSourceId ?: item.sourceId ?: "") ||
                majorVariantSourceRef != (item.majorVariantRootSourceRef ?: "") ||
                minorVariantSourceId != (item.minorVariantRootSourceId ?: item.sourceId ?: "") ||
                minorVariantSourceRef != (item.minorVariantRootSourceRef ?: "") ||
                overprintSourceId != (item.overprintRootSourceId ?: item.sourceId ?: "") ||
                overprintSourceRef != (item.overprintRootSourceRef ?: "") ||
                initialDetailsStr != detailsList.joinToString { "${it.first}=${it.second}" } ||
                initialCatalogsStr != catalogsList.joinToString { "${it.code}=${it.name}=${it.value}" }
        }
    }

    val attemptClose = {
        if (hasUnsavedChanges) {
            showConfirmClose = true
        } else {
            onDismiss()
        }
    }

    if (showConfirmClose) {
        AlertDialog(
            onDismissRequest = { showConfirmClose = false },
            title = { Text("Discard changes?") },
            text = { Text("You have unsaved changes. Are you sure you want to discard them?") },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmClose = false
                    onDismiss()
                }) { Text("Discard") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClose = false }) { Text("Keep Editing") }
            },
        )
    }

    Dialog(
        onDismissRequest = attemptClose,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnClickOutside = false,
            ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(1f),
            shape = androidx.compose.ui.graphics.RectangleShape,
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier =
                        Modifier.fillMaxWidth().height(64.dp).background(
                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                colors =
                                    listOf(
                                        MaterialTheme.colorScheme.primaryContainer,
                                        MaterialTheme.colorScheme.surfaceVariant,
                                    ),
                            ),
                        ).padding(horizontal = Dimens.paddingLarge),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Edit Item",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TooltipBox(
                            positionProvider =
                                TooltipDefaults.rememberTooltipPositionProvider(
                                    positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                                ),
                            tooltip = { PlainTooltip { Text("Detail Layout Settings") } },
                            state = rememberTooltipState(),
                        ) {
                            androidx.compose.material3.IconButton(onClick = { isSchemaEditMode = !isSchemaEditMode }) {
                                androidx.compose.material3.Icon(
                                    androidx.compose.material.icons.Icons.Outlined.DisplaySettings,
                                    contentDescription = "Detail Layout Settings",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        TooltipBox(
                            positionProvider =
                                TooltipDefaults.rememberTooltipPositionProvider(
                                    positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                                ),
                            tooltip = { PlainTooltip { Text("Close") } },
                            state = rememberTooltipState(),
                        ) {
                            androidx.compose.material3.IconButton(onClick = attemptClose) {
                                androidx.compose.material3.Icon(
                                    androidx.compose.material.icons.Icons.Outlined.Close,
                                    contentDescription = "Close",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                HorizontalDivider()

                Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        PrimaryTabRow(selectedTabIndex = selectedTabIndex) {
                            tabs.forEachIndexed { index, tabTitle ->
                                Tab(
                                    selected = selectedTabIndex == index,
                                    onClick = {
                                        selectedTabIndex = index
                                        onTabChanged?.invoke(tabs[index])
                                    },
                                    text = { Text(tabTitle) },
                                    enabled = !isSchemaEditMode,
                                )
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(Dimens.paddingLarge)) {
                            when (selectedTabIndex) {
                                0 ->
                                    EditDetailsTab(
                                        title = title,
                                        onTitleChange = { title = it },
                                        issueDate = issueDate,
                                        onIssueDateChange = { issueDate = it },
                                        faceValue = faceValue,
                                        onFaceValueChange = { faceValue = it },
                                        denominationText = denominationText,
                                        onDenominationTextChange = { denominationText = it },
                                        displayCountry = displayCountry,
                                        onDisplayCountryChange = { displayCountry = it },
                                        publisherName = publisherName,
                                        onPublisherNameChange = { publisherName = it },
                                        catalogRef = catalogRef,
                                        onCatalogRefChange = { newValue ->
                                            catalogRef = newValue
                                            val pubCode = item.defaultCatalogName
                                            val pubFullName = item.defaultCatalogFullName
                                            if (pubCode != null && pubFullName != null) {
                                                val index = catalogsList.indexOfFirst { it.code == pubCode }
                                                if (index != -1) {
                                                    catalogsList[index] = catalogsList[index].copy(value = newValue)
                                                } else {
                                                    catalogsList.add(
                                                        org.edranor.omnix.feature.catalog.domain.CatalogReference(
                                                            code = pubCode,
                                                            name = pubFullName,
                                                            value = newValue,
                                                        ),
                                                    )
                                                }
                                            }
                                        },
                                        sourceRef = item.sourceRef ?: "",
                                        item = item,
                                        detailsList = detailsList,
                                        availableDynamicKeys = availableDynamicKeys,
                                        validationRules = validationRules,
                                        editSettings = org.edranor.omnix.ui.components.table.EditLayoutSettings(editVisibleFields),
                                        autocompleteValues = autocompleteValues,
                                        readOnlyKeys = readOnlyKeys,
                                        userAddedKeys = userAddedKeys,
                                    )
                                1 ->
                                    EditImagesTab(
                                        itemImages,
                                        onAddImage,
                                        onSetPrimaryImage,
                                        onDeleteImage,
                                        onToggleAltImage,
                                        onReorderImages,
                                        imageBackground = "white",
                                    )
                                2 -> EditCatalogsTab(catalogsList, publishers)
                                3 -> EditTagsTab(detailsList, autocompleteValues, validationRules)
                                4 ->
                                    EditVariantsTab(
                                        dataSources = dataSources,
                                        majorVariantSourceId = majorVariantSourceId,
                                        majorVariantSourceRef = majorVariantSourceRef,
                                        onMajorVariantChange = { id, ref ->
                                            majorVariantSourceId = id
                                            majorVariantSourceRef = ref
                                        },
                                        minorVariantSourceId = minorVariantSourceId,
                                        minorVariantSourceRef = minorVariantSourceRef,
                                        onMinorVariantChange = { id, ref ->
                                            minorVariantSourceId = id
                                            minorVariantSourceRef = ref
                                        },
                                        overprintSourceId = overprintSourceId,
                                        overprintSourceRef = overprintSourceRef,
                                        onOverprintChange = { id, ref ->
                                            overprintSourceId = id
                                            overprintSourceRef = ref
                                        },
                                        onSearchVariant = { type -> searchVariantFor = type },
                                    )
                                else ->
                                    Box(
                                        Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center,
                                    ) { Text("${tabs[selectedTabIndex]} Coming Soon") }
                            }
                        }

                        // Footer
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium)) {
                                TextButton(onClick = attemptClose, enabled = !isSchemaEditMode) { Text("Cancel") }
                                Button(
                                    onClick = {
                                        val newDetails = detailsList.associate { it.first to it.second }.toMutableMap()
                                        val reverseAliasMap =
                                            validationRules.flatMap { rule ->
                                                (rule.import_aliases ?: emptyList()).map { alias -> alias.lowercase() to rule.name }
                                            }.toMap()
                                        item.details.forEach { (k, v) ->
                                            val primaryKey = reverseAliasMap[k.lowercase()] ?: k
                                            val rule =
                                                validationRules.firstOrNull {
                                                    it.name.equals(primaryKey, ignoreCase = true)
                                                }
                                            if (rule?.ignored == true) {
                                                newDetails[primaryKey] = v
                                            }
                                        }
                                        if (userAddedKeys.isNotEmpty()) {
                                            val userKeysStr = userAddedKeys.joinToString("\",\"", "[\"", "\"]")
                                            newDetails["_user_added_keys"] = userKeysStr
                                        }
                                        onSave(
                                            title,
                                            issueDate.takeIf { it.isNotBlank() },
                                            faceValue.takeIf { it.isNotBlank() },
                                            denominationText.takeIf { it.isNotBlank() },
                                            newDetails,
                                            catalogsList.toList(),
                                            majorVariantSourceId.takeIf { majorVariantSourceRef.isNotBlank() },
                                            majorVariantSourceRef.takeIf { it.isNotBlank() },
                                            minorVariantSourceId.takeIf { minorVariantSourceRef.isNotBlank() },
                                            minorVariantSourceRef.takeIf { it.isNotBlank() },
                                            overprintSourceId.takeIf { overprintSourceRef.isNotBlank() },
                                            overprintSourceRef.takeIf { it.isNotBlank() },
                                        )
                                    },
                                    enabled = isFormValid && !isSchemaEditMode,
                                ) {
                                    Text("Save")
                                }
                            }
                        }
                    }

                    if (isSchemaEditMode) {
                        VerticalDivider()
                        if (showGlobalSchemaEditor) {
                            Surface(
                                modifier =
                                    Modifier.width(
                                        360.dp,
                                    ).fillMaxHeight(),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp,
                                shadowElevation = 8.dp,
                            ) {
                                SchemaEditorView(
                                    schema = validationRules,
                                    onUpdateSchema = { onUpdateSchema?.invoke(it) },
                                    onClose = { showGlobalSchemaEditor = false },
                                )
                            }
                        } else {
                            EditLayoutSettingsPanel(
                                allFields = validationRules,
                                editSettings = org.edranor.omnix.ui.components.table.EditLayoutSettings(editVisibleFields),
                                onUpdateEditSettings = { onUpdateEditSettings?.invoke(it) },
                                onOpenSchemaEditor = { showGlobalSchemaEditor = true },
                                onClose = { isSchemaEditMode = false },
                            )
                        }
                    }
                }
            }
        }
    }
}
