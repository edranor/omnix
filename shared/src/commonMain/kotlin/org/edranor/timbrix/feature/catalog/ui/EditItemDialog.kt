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

package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import org.edranor.timbrix.feature.catalog.domain.FieldDefinition
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel
import org.edranor.timbrix.theme.Dimens
import sh.calvin.reorderable.ReorderableItem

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
    itemImages: List<org.edranor.timbrix.database.Reference_item_image>,
    availableDynamicKeys: List<String>,
    validationRules: List<org.edranor.timbrix.feature.catalog.domain.FieldDefinition>,
    onUpdateSchema: ((List<org.edranor.timbrix.feature.catalog.domain.FieldDefinition>) -> Unit)? = null,
    autocompleteValues: Map<String, List<String>> = emptyMap(),
    allTags: List<String>,
    publishers: List<org.edranor.timbrix.database.Publisher>,
    detailGeneralFields: List<String> = emptyList(),
    detailSpecificsFields: List<String> = emptyList(),
    onDismiss: () -> Unit,
    dataSources: List<org.edranor.timbrix.feature.referencedata.domain.DataSourceModel>,
    onSave: (
        title: String,
        issueDate: String?,
        faceValue: String?,
        denominationText: String?,
        updatedDetails: Map<String, String>,
        updatedCatalogs: List<org.edranor.timbrix.feature.catalog.domain.CatalogReference>,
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
    onReorderImages: (List<String>) -> Unit,
    onSearchReferenceItem: (suspend (String) -> List<ReferenceItemModel>)? = null,
) {
    var title by remember { mutableStateOf(item.title) }
    var issueDate by remember { mutableStateOf(item.issueDate ?: "") }
    var faceValue by remember { mutableStateOf(item.faceValue ?: "") }
    var displayCountry by remember {
        mutableStateOf(
            item.details["Country"]?.let {
                if (it is kotlinx.serialization.json.JsonPrimitive) it.content else null
            } ?: item.displayCountry ?: "",
        )
    }
    var publisherName by remember {
        mutableStateOf(
            item.details["Publisher"]?.let {
                if (it is kotlinx.serialization.json.JsonPrimitive) it.content else null
            } ?: item.defaultCatalogFullName ?: item.defaultCatalogName ?: "",
        )
    }
    var catalogRef by remember {
        mutableStateOf(
            item.details["Catalog Ref"]?.let {
                if (it is kotlinx.serialization.json.JsonPrimitive) it.content else null
            } ?: item.catalogCode ?: "",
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
                if (it is JsonArray) {
                    it.map { el -> if (el is JsonPrimitive) el.content else el.toString() }.toSet()
                } else {
                    emptySet()
                }
            } ?: emptySet()
        }

    val detailsList =
        remember(detailGeneralFields, detailSpecificsFields) {
            val initialMap = mutableMapOf<String, String>()
            val reverseAliasMap =
                validationRules.flatMap { rule ->
                    (rule.import_aliases ?: emptyList()).map { alias -> alias.lowercase() to rule.name }
                }.toMap()
            item.details.forEach { (k, v) ->
                val primaryKey = reverseAliasMap[k.lowercase()] ?: k
                if (primaryKey == "_user_added_keys") return@forEach
                val rule = validationRules.firstOrNull { it.name.equals(primaryKey, ignoreCase = true) }
                if (rule?.visibility?.ignored == true) return@forEach
                val strVal = if (v is JsonPrimitive) v.content else v.toString().replace("\"", "")
                if (strVal.isNotBlank()) {
                    initialMap[primaryKey] = strVal
                }
            }
            // Add any missing fields from validation rules that should be in editor
            validationRules.forEach { rule ->
                if (!initialMap.containsKey(rule.name) && rule.visibility.in_editor && !rule.visibility.ignored) {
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
            if (key.isBlank() || value.isBlank()) return@any true
            val rule =
                validationRules.firstOrNull {
                    it.name.equals(key, ignoreCase = true) || it.import_aliases?.any {
                            alias ->
                        alias.equals(key, ignoreCase = true)
                    } == true
                }
            if (rule != null) {
                if (rule.type == "number" && value.toDoubleOrNull() == null) return@any true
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

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("Details", "Images", "Catalogs", "Tags", "Variants")
    val catalogsList = remember { mutableStateListOf(*item.allCatalogs.toTypedArray()) }

    var majorVariantSourceId by remember { mutableStateOf(item.majorVariantRootSourceId ?: item.sourceId ?: "") }
    var majorVariantSourceRef by remember { mutableStateOf(item.majorVariantRootSourceRef ?: "") }
    var minorVariantSourceId by remember { mutableStateOf(item.minorVariantRootSourceId ?: item.sourceId ?: "") }
    var minorVariantSourceRef by remember { mutableStateOf(item.minorVariantRootSourceRef ?: "") }
    var overprintSourceId by remember { mutableStateOf(item.overprintRootSourceId ?: item.sourceId ?: "") }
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
                            tooltip = { PlainTooltip { Text("Toggle Layout Edit") } },
                            state = rememberTooltipState(),
                        ) {
                            androidx.compose.material3.IconButton(onClick = { isSchemaEditMode = !isSchemaEditMode }) {
                                androidx.compose.material3.Icon(
                                    androidx.compose.material.icons.Icons.Outlined.Dashboard,
                                    contentDescription = "Toggle Layout Edit",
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
                                    onClick = { selectedTabIndex = index },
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
                                                        org.edranor.timbrix.feature.catalog.domain.CatalogReference(
                                                            code = pubCode,
                                                            name = pubFullName,
                                                            value = newValue,
                                                        ),
                                                    )
                                                }
                                            }
                                        },
                                        item = item,
                                        detailsList = detailsList,
                                        availableDynamicKeys = availableDynamicKeys,
                                        validationRules = validationRules,
                                        autocompleteValues = autocompleteValues,
                                        readOnlyKeys = readOnlyKeys,
                                        userAddedKeys = userAddedKeys,
                                    )
                                1 -> EditImagesTab(itemImages, onAddImage, onSetPrimaryImage, onDeleteImage, onReorderImages)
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
                                            if (rule?.visibility?.ignored == true) {
                                                val strVal = if (v is JsonPrimitive) v.content else v.toString().replace("\"", "")
                                                newDetails[primaryKey] = strVal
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
                                onClose = { isSchemaEditMode = false },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * A tab content composable that renders the dynamic and fixed details fields for the item being edited.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EditDetailsTab(
    title: String,
    onTitleChange: (String) -> Unit,
    issueDate: String,
    onIssueDateChange: (String) -> Unit,
    faceValue: String,
    onFaceValueChange: (String) -> Unit,
    denominationText: String?,
    onDenominationTextChange: (String) -> Unit,
    displayCountry: String,
    onDisplayCountryChange: (String) -> Unit,
    publisherName: String,
    onPublisherNameChange: (String) -> Unit,
    catalogRef: String,
    onCatalogRefChange: (String) -> Unit,
    item: ReferenceItemModel,
    detailsList: androidx.compose.runtime.snapshots.SnapshotStateList<Pair<String, String>>,
    availableDynamicKeys: List<String>,
    validationRules: List<org.edranor.timbrix.feature.catalog.domain.FieldDefinition>,
    onUpdateSchema: ((List<org.edranor.timbrix.feature.catalog.domain.FieldDefinition>) -> Unit)? = null,
    autocompleteValues: Map<String, List<String>>,
    readOnlyKeys: List<String>,
    userAddedKeys: Set<String>,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        val defaultSection = validationRules.firstOrNull { it.type == "section" }?.name ?: "General Information"
        val allSections = validationRules.map { it.section?.takeIf { s -> s.isNotBlank() } ?: defaultSection }.distinct().toMutableSet()

        val orderedSections = mutableListOf<String>()
        validationRules.forEach { rule ->
            val sec = rule.section?.takeIf { it.isNotBlank() } ?: defaultSection
            if (!orderedSections.any { it.equals(sec, ignoreCase = true) }) {
                orderedSections.add(sec)
            }
        }

        val orphanKeysExist =
            detailsList.any { (key, _) ->
                !validationRules.any {
                    it.name.equals(key, ignoreCase = true) || it.import_aliases?.any { a -> a.equals(key, ignoreCase = true) } == true
                }
            }
        // Ensure defaultSection is first if it exists
        if (orderedSections.any { it.equals(defaultSection, ignoreCase = true) }) {
            orderedSections.removeAll { it.equals(defaultSection, ignoreCase = true) }
            orderedSections.add(0, defaultSection)
        }

        val sortedSections = orderedSections

        sortedSections.forEach { sectionName ->
            val sectionRules =
                validationRules.filter {
                    val sec = it.section?.takeIf { s -> s.isNotBlank() } ?: defaultSection
                    it.type != "section" && it.visibility.in_editor != false &&
                        sec.lowercase() == sectionName.lowercase()
                }

            // For the default section, we also need to include keys from detailsList that don't have a schema rule
            val orphanKeysInDetails =
                if (sectionName.equals(defaultSection, ignoreCase = true)) {
                    detailsList.map { it.first }.filter { key ->
                        !validationRules.any {
                            it.name.equals(key, ignoreCase = true) || it.import_aliases?.any {
                                    a ->
                                a.equals(key, ignoreCase = true)
                            } == true
                        }
                    }
                } else {
                    emptyList()
                }

            if (sectionRules.isEmpty() && orphanKeysInDetails.isEmpty()) return@forEach

            androidx.compose.material3.Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
                colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val sectionLabel =
                            validationRules.firstOrNull {
                                it.type == "section" && it.name.equals(sectionName, ignoreCase = true)
                            }?.label ?: sectionName
                        Text(
                            sectionLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )

                        if (sectionName.equals(defaultSection, ignoreCase = true)) {
                            val unusedKeys =
                                availableDynamicKeys.filter {
                                        key ->
                                    detailsList.none { it.first == key } &&
                                        !validationRules.any {
                                            it.name.equals(key, ignoreCase = true) || it.import_aliases?.any {
                                                    a ->
                                                a.equals(key, ignoreCase = true)
                                            } == true
                                        }
                                }
                            if (unusedKeys.isNotEmpty()) {
                                TextButton(
                                    onClick = { detailsList.add(unusedKeys.first() to "") },
                                ) { Text("Add Custom Field") }
                            } else {
                                TextButton(
                                    onClick = { detailsList.add("Field ${detailsList.size + 1}" to "") },
                                ) { Text("Add Custom Field") }
                            }
                        }
                    }

                    androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val maxW = maxWidth
                        val space = Dimens.paddingMedium
                        var currentRowEighths = 0

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(space),
                            verticalArrangement = Arrangement.spacedBy(space),
                        ) {
                            val itemsToRender = mutableListOf<Any>() // Can be a Rule (FieldDefinition) or a String (orphan key)
                            itemsToRender.addAll(sectionRules)
                            itemsToRender.addAll(orphanKeysInDetails)

                            for (itemToRender in itemsToRender) {
                                val ruleForRemovable = itemToRender as? org.edranor.timbrix.feature.catalog.domain.FieldDefinition
                                val key = ruleForRemovable?.name ?: (itemToRender as String)
                                val isFixed = org.edranor.timbrix.feature.catalog.domain.FixedFields.isFixedField(key)

                                val editorWidthStr = ruleForRemovable?.visibility?.editor_width?.lowercase() ?: "medium"
                                val itemEighths =
                                    when (editorWidthStr) {
                                        "tiny" -> 1
                                        "small" -> 2
                                        "medium" -> 4
                                        else -> 8
                                    }

                                if (currentRowEighths > 0 && currentRowEighths + itemEighths > 8) {
                                    currentRowEighths = 0
                                }

                                // Subtract 0.5.dp per eighth to absorb Dp to Pixel floating point rounding errors in FlowRow
                                val widthModifier =
                                    Modifier.width(
                                        (maxW - space * 7) / 8 * itemEighths + space * (itemEighths - 1) - (0.5.dp * itemEighths),
                                    )

                                if (ruleForRemovable?.type == "spacer") {
                                    androidx.compose.foundation.layout.Spacer(modifier = widthModifier.height(56.dp))
                                    currentRowEighths += itemEighths
                                    continue
                                }

                                // Render Fixed Field
                                if (isFixed) {
                                    Row(
                                        modifier = widthModifier,
                                        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        when (key) {
                                            org.edranor.timbrix.feature.catalog.domain.FixedFields.TITLE -> {
                                                OutlinedTextField(
                                                    value = title,
                                                    onValueChange = onTitleChange,
                                                    label = { Text(ruleForRemovable?.label ?: "Title") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    isError = title.isBlank(),
                                                    supportingText = { if (title.isBlank()) Text("Title cannot be empty.") },
                                                    singleLine = !(ruleForRemovable?.wrap ?: false),
                                                )
                                            }
                                            org.edranor.timbrix.feature.catalog.domain.FixedFields.COUNTRY -> {
                                                OutlinedTextField(
                                                    value = displayCountry,
                                                    onValueChange = onDisplayCountryChange,
                                                    label = { Text(ruleForRemovable?.label ?: "Country") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    singleLine = true,
                                                )
                                            }
                                            org.edranor.timbrix.feature.catalog.domain.FixedFields.PUBLISHER -> {
                                                OutlinedTextField(
                                                    value = publisherName,
                                                    onValueChange = onPublisherNameChange,
                                                    label = { Text(ruleForRemovable?.label ?: "Publisher") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    singleLine = true,
                                                )
                                            }
                                            org.edranor.timbrix.feature.catalog.domain.FixedFields.CATALOG_REF -> {
                                                OutlinedTextField(
                                                    value = catalogRef,
                                                    onValueChange = onCatalogRefChange,
                                                    label = { Text(ruleForRemovable?.label ?: "Catalog Ref") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    singleLine = true,
                                                )
                                            }
                                            org.edranor.timbrix.feature.catalog.domain.FixedFields.ISSUE_DATE -> {
                                                OutlinedTextField(
                                                    value = issueDate,
                                                    onValueChange = onIssueDateChange,
                                                    label = { Text(ruleForRemovable?.label ?: "Issue Date") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    singleLine = true,
                                                )
                                            }
                                            org.edranor.timbrix.feature.catalog.domain.FixedFields.FACE_VALUE -> {
                                                OutlinedTextField(
                                                    value = faceValue,
                                                    onValueChange = onFaceValueChange,
                                                    label = { Text(ruleForRemovable?.label ?: "Face Value") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    singleLine = true,
                                                )
                                            }
                                            org.edranor.timbrix.feature.catalog.domain.FixedFields.DENOMINATION -> {
                                                val isReadOnly =
                                                    readOnlyKeys.any {
                                                        it.equals(
                                                            org.edranor.timbrix.feature.catalog.domain.FixedFields.DENOMINATION,
                                                            ignoreCase = true,
                                                        )
                                                    }
                                                if (!isReadOnly) {
                                                    var expanded by remember { mutableStateOf(false) }
                                                    var isTyping by remember { mutableStateOf(false) }
                                                    val lookupKey = org.edranor.timbrix.feature.catalog.domain.FixedFields.DENOMINATION
                                                    val allOptions = autocompleteValues[lookupKey] ?: emptyList()
                                                    val suggestions =
                                                        if (isTyping && !denominationText.isNullOrBlank()) {
                                                            allOptions.filter { it.contains(denominationText, ignoreCase = true) }
                                                        } else {
                                                            allOptions
                                                        }
                                                    ExposedDropdownMenuBox(
                                                        expanded = expanded,
                                                        onExpandedChange = {
                                                            expanded = it
                                                            if (!it) isTyping = false
                                                        },
                                                    ) {
                                                        OutlinedTextField(
                                                            value = denominationText ?: "",
                                                            onValueChange = { newValue ->
                                                                onDenominationTextChange(newValue)
                                                                isTyping = true
                                                                expanded = true
                                                            },
                                                            label = { Text(ruleForRemovable?.label ?: "Denomination") },
                                                            modifier =
                                                                Modifier
                                                                    .menuAnchor(
                                                                        type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryEditable,
                                                                    )
                                                                    .fillMaxWidth(),
                                                            trailingIcon = {
                                                                ExposedDropdownMenuDefaults.TrailingIcon(
                                                                    expanded = expanded,
                                                                )
                                                            },
                                                            singleLine = true,
                                                        )
                                                        ExposedDropdownMenu(
                                                            expanded = expanded,
                                                            onDismissRequest = { expanded = false },
                                                        ) {
                                                            if (suggestions.isEmpty()) {
                                                                DropdownMenuItem(
                                                                    text = {
                                                                        Text(
                                                                            "No suggestions",
                                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                        )
                                                                    },
                                                                    onClick = {},
                                                                    enabled = false,
                                                                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                                                                )
                                                            } else {
                                                                suggestions.forEach { selectionOption ->
                                                                    DropdownMenuItem(
                                                                        text = { Text(selectionOption) },
                                                                        onClick = {
                                                                            onDenominationTextChange(selectionOption)
                                                                            isTyping = false
                                                                            expanded = false
                                                                        },
                                                                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    OutlinedTextField(
                                                        value = denominationText ?: "",
                                                        onValueChange = { onDenominationTextChange(it) },
                                                        label = { Text(ruleForRemovable?.label ?: "Denomination") },
                                                        modifier = Modifier.fillMaxWidth(),
                                                        enabled = true,
                                                        readOnly = isReadOnly,
                                                        singleLine = true,
                                                        trailingIcon = {
                                                            if (isReadOnly) {
                                                                Icon(
                                                                    Icons.Outlined.Lock,
                                                                    contentDescription = "Read Only",
                                                                    modifier = Modifier.size(16.dp),
                                                                )
                                                            }
                                                        },
                                                    )
                                                }
                                            }
                                            // org.edranor.timbrix.feature.catalog.domain.FixedFields.VARIANT_DESCRIPTION -> {
                                            "skip" -> {
                                                OutlinedTextField(
                                                    value = "",
                                                    onValueChange = {},
                                                    label = { Text(ruleForRemovable?.label ?: "Variant Description") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    enabled = false,
                                                    singleLine = !(ruleForRemovable?.wrap ?: false),
                                                )
                                            }
                                            // org.edranor.timbrix.feature.catalog.domain.FixedFields.CATEGORY -> {
                                            "skip2" -> {
                                                val categoryStr =
                                                    item.categoryId?.removePrefix("cat_")?.replaceFirstChar {
                                                        if (it.isLowerCase()) it.titlecase() else it.toString()
                                                    } ?: "Category"
                                                OutlinedTextField(
                                                    value = categoryStr,
                                                    onValueChange = { },
                                                    label = { Text(ruleForRemovable?.label ?: "Category") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    enabled = false,
                                                )
                                            }
                                        }
                                    }
                                    currentRowEighths += itemEighths
                                } else {
                                    // Dynamic Field
                                    // Find index in detailsList, or create a placeholder logic
                                    val index = detailsList.indexOfFirst { it.first.equals(key, ignoreCase = true) }
                                    val isBlankKey = key.isEmpty()
                                    val value = if (index != -1) detailsList[index].second else ""
                                    val isReadOnly = readOnlyKeys.any { it.equals(key, ignoreCase = true) }

                                    val isRemovable = ruleForRemovable?.visibility?.in_editor != true
                                    val unusedKeys =
                                        availableDynamicKeys.filter {
                                                availableKey ->
                                            detailsList.none { it.first.equals(availableKey, ignoreCase = true) }
                                        }

                                    Row(
                                        modifier = widthModifier,
                                        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (isBlankKey) {
                                            var expanded by remember { mutableStateOf(false) }
                                            Box(modifier = Modifier.weight(1f)) {
                                                OutlinedButton(
                                                    onClick = { expanded = true },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    shape = MaterialTheme.shapes.extraSmall,
                                                ) {
                                                    Text("Select Field")
                                                }
                                                DropdownMenu(
                                                    expanded = expanded,
                                                    onDismissRequest = { expanded = false },
                                                ) {
                                                    unusedKeys.sorted().forEach { availableKey ->
                                                        DropdownMenuItem(
                                                            text = { Text(availableKey) },
                                                            onClick = {
                                                                if (index != -1) {
                                                                    detailsList[index] = availableKey to value
                                                                } else {
                                                                    detailsList.add(availableKey to value)
                                                                }
                                                                expanded = false
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            val rule = ruleForRemovable
                                            val isValueBlank = value.isBlank()
                                            val isRequired = rule?.required == true
                                            var isError = isValueBlank && isRequired
                                            var errorMsg = if (isValueBlank && isRequired) "Required" else null

                                            if (!isValueBlank && rule != null) {
                                                if (rule.type == "number" && value.toDoubleOrNull() == null) {
                                                    isError = true
                                                    errorMsg = "Invalid"
                                                } else if (rule.regex != null && !Regex(rule.regex).matches(value)) {
                                                    isError = true
                                                    errorMsg = "Format"
                                                }
                                            }

                                            if (rule?.type == "enum" && rule.allowed_values != null) {
                                                var expanded by remember { mutableStateOf(false) }
                                                ExposedDropdownMenuBox(
                                                    expanded = expanded,
                                                    onExpandedChange = { expanded = it },
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    OutlinedTextField(
                                                        value = value,
                                                        onValueChange = {},
                                                        readOnly = true,
                                                        label = { Text(ruleForRemovable.label ?: key) },
                                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                                        modifier =
                                                            Modifier
                                                                .menuAnchor(
                                                                    type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                                                )
                                                                .fillMaxWidth(),
                                                        isError = isError,
                                                        supportingText = { errorMsg?.let { Text(it) } },
                                                    )
                                                    ExposedDropdownMenu(
                                                        expanded = expanded,
                                                        onDismissRequest = { expanded = false },
                                                    ) {
                                                        rule.allowed_values.forEach { opt ->
                                                            DropdownMenuItem(
                                                                text = { Text(opt) },
                                                                onClick = {
                                                                    if (index != -1) {
                                                                        detailsList[index] = key to opt
                                                                    } else {
                                                                        detailsList.add(
                                                                            key to opt,
                                                                        )
                                                                    }
                                                                    expanded = false
                                                                },
                                                                contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                                                            )
                                                        }
                                                    }
                                                }
                                            } else {
                                                val isTagsField = rule?.type == "tags"
                                                val isAutocomplete = rule?.autocomplete == true && !isTagsField

                                                if (isAutocomplete) {
                                                    var expanded by remember { mutableStateOf(false) }
                                                    var isTyping by remember { mutableStateOf(false) }
                                                    val lookupKey = rule.name
                                                    val allOptions = autocompleteValues[lookupKey] ?: emptyList()
                                                    val suggestions =
                                                        if (isTyping && value.isNotBlank()) {
                                                            allOptions.filter { it.contains(value, ignoreCase = true) }
                                                        } else {
                                                            allOptions
                                                        }

                                                    ExposedDropdownMenuBox(
                                                        expanded = expanded,
                                                        onExpandedChange = {
                                                            expanded = it
                                                            if (!it) isTyping = false
                                                        },
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        OutlinedTextField(
                                                            value = value,
                                                            onValueChange = { newValue ->
                                                                if (index != -1) {
                                                                    detailsList[index] = key to newValue
                                                                } else {
                                                                    detailsList.add(
                                                                        key to newValue,
                                                                    )
                                                                }
                                                                isTyping = true
                                                                expanded = true
                                                            },
                                                            label = { Text(ruleForRemovable.label ?: key) },
                                                            trailingIcon = {
                                                                if (isReadOnly) {
                                                                    Icon(
                                                                        Icons.Outlined.Lock,
                                                                        contentDescription = "Read Only",
                                                                        modifier = Modifier.size(16.dp),
                                                                    )
                                                                } else {
                                                                    ExposedDropdownMenuDefaults.TrailingIcon(
                                                                        expanded = expanded,
                                                                    )
                                                                }
                                                            },
                                                            modifier =
                                                                if (isReadOnly) {
                                                                    Modifier.fillMaxWidth()
                                                                } else {
                                                                    Modifier
                                                                        .menuAnchor(
                                                                            type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryEditable,
                                                                        )
                                                                        .fillMaxWidth()
                                                                },
                                                            enabled = true,
                                                            readOnly = isReadOnly,
                                                            singleLine = !rule.wrap,
                                                            isError = isError,
                                                            supportingText = { errorMsg?.let { Text(it) } },
                                                        )
                                                        ExposedDropdownMenu(
                                                            expanded = expanded,
                                                            onDismissRequest = { expanded = false },
                                                        ) {
                                                            if (suggestions.isEmpty()) {
                                                                DropdownMenuItem(
                                                                    text = {
                                                                        Text(
                                                                            "No suggestions",
                                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                        )
                                                                    },
                                                                    onClick = {},
                                                                    enabled = false,
                                                                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                                                                )
                                                            } else {
                                                                suggestions.forEach { selectionOption ->
                                                                    DropdownMenuItem(
                                                                        text = { Text(selectionOption) },
                                                                        onClick = {
                                                                            if (index != -1) {
                                                                                detailsList[index] = key to selectionOption
                                                                            } else {
                                                                                detailsList.add(key to selectionOption)
                                                                            }
                                                                            expanded = false
                                                                        },
                                                                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    OutlinedTextField(
                                                        value = value,
                                                        onValueChange = { newValue ->
                                                            if (index != -1) {
                                                                detailsList[index] = key to newValue
                                                            } else {
                                                                detailsList.add(key to newValue)
                                                            }
                                                        },
                                                        label = { Text(ruleForRemovable?.label ?: key) },
                                                        modifier = Modifier.weight(1f),
                                                        enabled = !isTagsField,
                                                        readOnly = isReadOnly,
                                                        trailingIcon = {
                                                            if (isReadOnly) {
                                                                Icon(
                                                                    Icons.Outlined.Lock,
                                                                    contentDescription = "Read Only",
                                                                    modifier = Modifier.size(16.dp),
                                                                )
                                                            }
                                                        },
                                                        singleLine = !(rule?.wrap ?: false),
                                                        isError = isError,
                                                        supportingText = {
                                                            if (isTagsField) {
                                                                Text("Edit in Tags Tab")
                                                            } else {
                                                                errorMsg?.let { Text(it) }
                                                            }
                                                        },
                                                        keyboardOptions =
                                                            if (rule?.type == "number") {
                                                                androidx.compose.foundation.text.KeyboardOptions(
                                                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                                                                )
                                                            } else {
                                                                androidx.compose.foundation.text.KeyboardOptions.Default
                                                            },
                                                    )
                                                }
                                            }
                                        }

                                        if (isRemovable && !isReadOnly && index != -1) {
                                            IconButton(
                                                onClick = { detailsList.removeAt(index) },
                                                modifier = Modifier.size(24.dp),
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Delete,
                                                    contentDescription = "Remove field",
                                                )
                                            }
                                        } else if (!isReadOnly && !isBlankKey) {
                                            Spacer(modifier = Modifier.size(24.dp))
                                        }
                                    }
                                    currentRowEighths += itemEighths
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * A tab content composable that allows managing the images associated with an item.
 */
@Composable
fun EditImagesTab(
    itemImages: List<org.edranor.timbrix.database.Reference_item_image>,
    onAddImage: (ByteArray) -> Unit,
    onSetPrimaryImage: (String) -> Unit,
    onDeleteImage: (String) -> Unit,
    onReorderImages: (List<String>) -> Unit,
    onSearchReferenceItem: (suspend (String) -> List<ReferenceItemModel>)? = null,
) {
    var isDraggingOver by remember { mutableStateOf(false) }
    val pickImage = rememberImagePickerLauncher(onAddImage)

    val dragModifier =
        Modifier.onExternalImageDrop(
            onDragStateChanged = { isDraggingOver = it },
            onDrop = onAddImage,
        )

    var localImages by remember(itemImages) { mutableStateOf(itemImages) }
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val reorderableState =
        sh.calvin.reorderable.rememberReorderableLazyGridState(gridState) { from, to ->
            localImages =
                localImages.toMutableList().apply {
                    add(to.index, removeAt(from.index))
                }
        }

    LaunchedEffect(reorderableState.isAnyItemDragging) {
        if (!reorderableState.isAnyItemDragging) {
            val currentIds = itemImages.map { it.id }
            val newIds = localImages.map { it.id }
            if (currentIds != newIds) {
                onReorderImages(newIds)
            }
        }
    }

    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
        state = gridState,
        columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(minSize = 300.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Dimens.paddingMedium),
        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        items(
            count = localImages.size,
            key = { localImages[it].id },
        ) { index ->
            val image = localImages[index]
            ReorderableItem(reorderableState, key = image.id) { isDragging ->
                ImageCard(
                    modifier =
                        Modifier.draggableHandle(
                            onDragStarted = { },
                            onDragStopped = { },
                        ),
                    image = image,
                    isPrimary = image.is_primary == 1L,
                    onSetPrimary = { onSetPrimaryImage(image.id) },
                    onDelete = { onDeleteImage(image.id) },
                    onMoveLeft =
                        if (index > 0) {
                            {
                                val newList = localImages.map { it.id }.toMutableList()
                                val temp = newList[index]
                                newList[index] = newList[index - 1]
                                newList[index - 1] = temp
                                onReorderImages(newList)
                            }
                        } else {
                            null
                        },
                    onMoveRight =
                        if (index < localImages.lastIndex) {
                            {
                                val newList = localImages.map { it.id }.toMutableList()
                                val temp = newList[index]
                                newList[index] = newList[index + 1]
                                newList[index + 1] = temp
                                onReorderImages(newList)
                            }
                        } else {
                            null
                        },
                )
            }
        }
        item {
            val containerColor =
                if (isDraggingOver) {
                    MaterialTheme.colorScheme.primaryContainer.copy(
                        alpha = 0.8f,
                    )
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                }
            val border = if (isDraggingOver) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null

            Card(
                modifier = dragModifier.fillMaxWidth().aspectRatio(1.33f),
                colors = CardDefaults.cardColors(containerColor = containerColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = border,
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                    ) {
                        ImageAddIcon(contentDescription = "Add Image", iconSize = 48.dp)
                        Text(if (isDraggingOver) "Drop Image Now" else "Drop files here")
                        OutlinedButton(onClick = pickImage) {
                            Text("Open file dialog")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImageCard(
    modifier: Modifier = Modifier,
    image: org.edranor.timbrix.database.Reference_item_image,
    isPrimary: Boolean,
    onSetPrimary: () -> Unit,
    onDelete: () -> Unit,
    onMoveLeft: (() -> Unit)? = null,
    onMoveRight: (() -> Unit)? = null,
) {
    Card(
        modifier = modifier.fillMaxWidth().aspectRatio(1.33f),
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Black),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = if (isPrimary) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (image.image_data != null) {
                    val bitmap = remember(image.image_data) { org.edranor.timbrix.core.utils.decodeImageBitmap(image.image_data) }
                    if (bitmap != null) {
                        androidx.compose.foundation.Image(
                            bitmap = bitmap,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize().padding(Dimens.paddingSmall),
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                        )
                    }
                } else {
                    Text("No image data", color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.align(Alignment.Center))
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = Dimens.paddingSmall),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onMoveLeft != null) {
                        IconButton(onClick = onMoveLeft) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Move Left") }
                    }
                    if (onMoveRight != null) {
                        IconButton(
                            onClick = onMoveRight,
                        ) { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Move Right") }
                    }
                    Spacer(Modifier.weight(1f))
                    if (!isPrimary) {
                        TextButton(onClick = onSetPrimary) {
                            Text("Set Primary")
                        }
                    }
                    IconButton(onClick = onDelete) {
                        Icon(imageVector = androidx.compose.material.icons.Icons.Outlined.Delete, contentDescription = "Delete")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditTagsTab(
    detailsList: androidx.compose.runtime.snapshots.SnapshotStateList<Pair<String, String>>,
    autocompleteValues: Map<String, List<String>>,
    validationRules: List<org.edranor.timbrix.feature.catalog.domain.FieldDefinition>,
    onUpdateSchema: ((List<org.edranor.timbrix.feature.catalog.domain.FieldDefinition>) -> Unit)? = null,
) {
    val tagFields =
        remember(validationRules) {
            val fields = validationRules.filter { it.type == "tags" && !it.visibility.ignored }.map { it.name }
            if (fields.isEmpty()) listOf("Themes") else fields
        }
    var selectedField by remember { mutableStateOf(tagFields.first()) }

    val fieldIndex = detailsList.indexOfFirst { it.first == selectedField }
    val assignedStr = if (fieldIndex >= 0) detailsList[fieldIndex].second else ""

    val assignedTags = assignedStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    val availableTags = (autocompleteValues[selectedField] ?: emptyList()).filter { it !in assignedTags }.sorted()

    fun updateTags(newTags: Set<String>) {
        val newString = newTags.joinToString(", ")
        if (fieldIndex >= 0) {
            detailsList[fieldIndex] = selectedField to newString
        } else {
            detailsList.add(selectedField to newString)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        if (tagFields.size > 1) {
            var expanded by remember { mutableStateOf(false) }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                Text("Editing Field:")
                Box {
                    OutlinedButton(onClick = { expanded = true }) {
                        Text(selectedField)
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        tagFields.forEach { field ->
                            DropdownMenuItem(
                                text = { Text(field) },
                                onClick = {
                                    selectedField = field
                                    expanded = false
                                },
                            )
                        }
                    }
                }
            }
        }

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
                        text = "ASSIGNED TAGS (Click to remove)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = androidx.compose.ui.unit.TextUnit(1.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                        verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                    ) {
                        assignedTags.forEach { tag ->
                            androidx.compose.material3.FilterChip(
                                selected = true,
                                onClick = { updateTags(assignedTags - tag) },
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
                        text = "UNASSIGNED TAGS (Click to add)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = androidx.compose.ui.unit.TextUnit(1.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                        verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                    ) {
                        availableTags.forEach { tag ->
                            androidx.compose.material3.FilterChip(
                                selected = false,
                                onClick = { updateTags(assignedTags + tag) },
                                label = { Text(tag) },
                            )
                        }
                    }
                }
            }
        }

        var newTag by remember { mutableStateOf("") }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
        ) {
            OutlinedTextField(
                value = newTag,
                onValueChange = { newTag = it },
                label = { Text("Create New Tag") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            Button(
                onClick = {
                    if (newTag.isNotBlank() && newTag !in assignedTags) {
                        updateTags(assignedTags + newTag.trim())
                        newTag = ""
                    }
                },
                enabled = newTag.isNotBlank(),
            ) {
                Text("Add")
            }
        }
    }
}

/**
 * A tab content composable that allows managing the catalog references for an item.
 */
@Composable
fun EditCatalogsTab(
    catalogsList: MutableList<org.edranor.timbrix.feature.catalog.domain.CatalogReference>,
    publishers: List<org.edranor.timbrix.database.Publisher>,
) {
    var expanded by remember { mutableStateOf(false) }
    var selectedPublisher: org.edranor.timbrix.database.Publisher? by remember { mutableStateOf(null) }
    var newCatalogCode by remember { mutableStateOf("") }
    var catalogToDelete by remember { mutableStateOf<org.edranor.timbrix.feature.catalog.domain.CatalogReference?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        Text("Catalog References", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        // Add new catalog ref
        val availablePublishers = publishers.filter { pub -> !catalogsList.any { it.code == pub.id } }
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                OutlinedButton(
                    onClick = { expanded = true },
                    enabled = availablePublishers.isNotEmpty(),
                ) {
                    val displayedName = availablePublishers.find { it.id == selectedPublisher?.id }?.name
                    Text(displayedName ?: if (availablePublishers.isNotEmpty()) "Select Publisher" else "No more publishers")
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    availablePublishers.forEach { publisher ->
                        DropdownMenuItem(
                            text = { Text(publisher.name) },
                            onClick = {
                                selectedPublisher = publisher
                                expanded = false
                            },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = newCatalogCode,
                onValueChange = { newCatalogCode = it },
                label = { Text("Catalog Ref") },
                modifier = Modifier.width(250.dp),
                singleLine = true,
            )

            Button(
                onClick = {
                    val pub = selectedPublisher
                    if (pub != null && newCatalogCode.isNotBlank()) {
                        // Avoid duplicates
                        if (!catalogsList.any { it.code == pub.id }) {
                            catalogsList.add(
                                org.edranor.timbrix.feature.catalog.domain.CatalogReference(
                                    code = pub.id,
                                    name = pub.name,
                                    value = newCatalogCode,
                                ),
                            )
                        }
                        newCatalogCode = ""
                        selectedPublisher = null
                    }
                },
                enabled = selectedPublisher != null && newCatalogCode.isNotBlank(),
            ) {
                Text("Add")
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingMedium))

        // List existing catalogs
        if (catalogsList.isEmpty()) {
            Text("No catalog references found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(minSize = 320.dp),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            ) {
                items(catalogsList.size) { index ->
                    val catalog = catalogsList[index]
                    Row(
                        modifier = Modifier.padding(vertical = Dimens.paddingSmall),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = catalog.value,
                            onValueChange = { newValue ->
                                catalogsList[index] = catalog.copy(value = newValue)
                            },
                            label = { Text(catalog.name) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            trailingIcon = {
                                IconButton(onClick = { catalogToDelete = catalog }) {
                                    Icon(androidx.compose.material.icons.Icons.Outlined.Delete, contentDescription = "Remove")
                                }
                            },
                        )
                    }
                }
            }
        }

        if (catalogToDelete != null) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { catalogToDelete = null },
                title = { Text("Delete Catalog Reference") },
                text = { Text("Are you sure you want to remove this catalog reference? This will take effect when you save the item.") },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = {
                        val index = catalogsList.indexOf(catalogToDelete)
                        if (index >= 0) {
                            catalogsList.removeAt(index)
                        }
                        catalogToDelete = null
                    }) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(onClick = { catalogToDelete = null }) {
                        Text("Cancel")
                    }
                },
            )
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun EditVariantsTab(
    dataSources: List<org.edranor.timbrix.feature.referencedata.domain.DataSourceModel>,
    majorVariantSourceId: String,
    majorVariantSourceRef: String,
    onMajorVariantChange: (String, String) -> Unit,
    minorVariantSourceId: String,
    minorVariantSourceRef: String,
    onMinorVariantChange: (String, String) -> Unit,
    overprintSourceId: String,
    overprintSourceRef: String,
    onOverprintChange: (String, String) -> Unit,
    onSearchVariant: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        Text(
            "These fields link this item to a root item to form a variant group. Ensure the reference ID matches exactly.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(Dimens.paddingMedium))

        VariantInputRow("Major Variant Root", majorVariantSourceId, majorVariantSourceRef, dataSources, onMajorVariantChange) {
            onSearchVariant("Major")
        }
        VariantInputRow("Minor Variant Root", minorVariantSourceId, minorVariantSourceRef, dataSources, onMinorVariantChange) {
            onSearchVariant("Minor")
        }
        VariantInputRow(
            "Overprint Root",
            overprintSourceId,
            overprintSourceRef,
            dataSources,
            onOverprintChange,
        ) { onSearchVariant("Overprint") }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun VariantInputRow(
    label: String,
    sourceId: String,
    sourceRef: String,
    dataSources: List<org.edranor.timbrix.feature.referencedata.domain.DataSourceModel>,
    onChange: (String, String) -> Unit,
    onSearch: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium), verticalAlignment = Alignment.CenterVertically) {
        var expanded by remember { mutableStateOf(false) }
        val currentDataSource = dataSources.find { it.id == sourceId }
        val displayText = currentDataSource?.name ?: sourceId.takeIf { it.isNotBlank() } ?: "Select Source"

        androidx.compose.material3.ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = Modifier.weight(1f),
        ) {
            OutlinedTextField(
                value = displayText,
                onValueChange = {},
                readOnly = true,
                label = { Text("$label Source") },
                trailingIcon = { androidx.compose.material3.ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier =
                    Modifier.menuAnchor(
                        type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                    ).fillMaxWidth(),
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                dataSources.forEach { ds ->
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(ds.name) },
                        onClick = {
                            onChange(ds.id, sourceRef)
                            expanded = false
                        },
                    )
                }
            }
        }

        OutlinedTextField(
            value = sourceRef,
            onValueChange = { onChange(sourceId, it) },
            label = { Text("Reference ID") },
            singleLine = true,
            modifier = Modifier.weight(1f),
            trailingIcon = {
                androidx.compose.material3.IconButton(onClick = onSearch) {
                    androidx.compose.material3.Icon(
                        androidx.compose.material.icons.Icons.Outlined.Search,
                        contentDescription = "Search Catalog",
                    )
                }
            },
        )
    }
}
