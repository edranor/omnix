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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AltRoute
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.OmnixDialogSurface
import org.edranor.omnix.ui.components.TooltipIconButton

private val EDIT_ITEM_TABS = listOf("Details", "Images", "Catalogs", "Tags", "Variants")

private fun getEditItemTabIcon(tabTitle: String): ImageVector =
    when (tabTitle) {
        "Details" -> Icons.Outlined.Info
        "Images" -> Icons.Outlined.Image
        "Catalogs" -> Icons.AutoMirrored.Outlined.MenuBook
        "Tags" -> Icons.AutoMirrored.Outlined.Label
        "Variants" -> Icons.AutoMirrored.Outlined.AltRoute
        else -> Icons.Outlined.Info
    }

private val ID_FIELDS = setOf("item uuid", "item_uuid", "item id", "item_id", "id", "uuid")

private val SOURCE_ID_FIELDS =
    setOf(
        "data source item id", "data_source_item_id", "data source id", "data_source_id",
        "source id", "source_id", "source_ref", "source ref", "sourceid", "sourceref",
    )

private val HARDCODED_READ_ONLY_KEYS =
    listOf("Colnect ID", "url", "Stamp ID", "Coin ID", "Banknote ID", "DataSource", "Data Source", "Source", "data_source.name")

/**
 * Encapsulates all edited catalog item fields submitted when saving from [EditItemDialog].
 */
data class EditItemSavePayload(
    val title: String?,
    val subject: String?,
    val issueDate: String?,
    val faceValue: String?,
    val faceValueInscription: String?,
    val additionalText: String?,
    val denominationText: String?,
    val updatedDetails: Map<String, String>,
    val updatedCatalogs: List<org.edranor.omnix.feature.catalog.domain.CatalogReference>,
    val majorVariantSourceId: String?,
    val majorVariantSourceRef: String?,
    val minorVariantSourceId: String?,
    val minorVariantSourceRef: String?,
    val overprintSourceId: String?,
    val overprintSourceRef: String?,
    val primaryImageId: String?,
    val sectionId: String?,
)

/**
 * A dialog screen for creating or editing a reference item in the catalog.
 * It provides tabs for editing standard properties, dynamic category-specific details,
 * images, and catalog reference codes.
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
    countries: List<org.edranor.omnix.feature.referencedata.domain.CountryModel> = emptyList(),
    countryGroups: List<org.edranor.omnix.feature.referencedata.domain.CountryGroupModel> = emptyList(),
    availableSections: List<org.edranor.omnix.feature.catalog.domain.CatalogSectionModel> = emptyList(),
    editVisibleFields: List<org.edranor.omnix.ui.components.table.LayoutNode> = emptyList(),
    onUpdateEditSettings: ((List<org.edranor.omnix.ui.components.table.LayoutNode>) -> Unit)? = null,
    onResetToBlueprint: (() -> Unit)? = null,
    initialTab: String = "Details",
    onTabChanged: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
    dataSources: List<org.edranor.omnix.feature.referencedata.domain.DataSourceModel>,
    onSave: (EditItemSavePayload) -> Unit,
    onAddImage: (ByteArray) -> Unit,
    onSetPrimaryImage: (String) -> Unit,
    onDeleteImage: (String) -> Unit,
    onToggleAltImage: (String, Boolean) -> Unit,
    onReorderImages: (List<String>) -> Unit,
    onCaptionChange: ((String, String?) -> Unit)? = null,
    onSearchReferenceItem: (suspend (String) -> List<ReferenceItemModel>)? = null,
    isCreateMode: Boolean = false,
) {
    var selectedPrimaryImageId by remember {
        mutableStateOf(
            itemImages.firstOrNull { it.isPrimary == 1L }?.id
                ?: itemImages.firstOrNull()?.id,
        )
    }

    LaunchedEffect(itemImages) {
        if (selectedPrimaryImageId == null || itemImages.none { it.id == selectedPrimaryImageId }) {
            selectedPrimaryImageId =
                itemImages.firstOrNull { it.isPrimary == 1L }?.id
                    ?: itemImages.firstOrNull()?.id
        }
    }

    val initialTitle = remember { item.title ?: "" }
    val initialSubject = remember { item.subject ?: "" }
    val initialIssueDate = remember { item.issueDate ?: "" }
    val initialFaceValue = remember { item.faceValue ?: "" }
    val initialFaceValueInscription = remember { item.faceValueInscription ?: "" }
    val initialAdditionalText = remember { item.additionalText ?: "" }
    val initialDisplayCountry =
        remember {
            if (item.isCountryUnknown) {
                ""
            } else {
                item.displayCountry ?: item.countryName ?: ""
            }
        }
    val initialPublisherName =
        remember {
            item.details["Publisher"] ?: item.defaultCatalogFullName ?: item.defaultCatalogName ?: ""
        }
    val initialCatalogRef =
        remember {
            item.details["Catalog Ref"] ?: item.catalogCode ?: ""
        }
    val initialDenominationText =
        remember {
            if (!item.displayDenominationName.isNullOrBlank()) {
                item.displayDenominationName
            } else if (!item.denominationName.isNullOrBlank()) {
                item.denominationName
            } else if (!item.denominationSymbol.isNullOrBlank()) {
                item.denominationSymbol
            } else {
                ""
            }
        }

    var title by remember { mutableStateOf(initialTitle) }
    var subject by remember { mutableStateOf(initialSubject) }
    var issueDate by remember { mutableStateOf(initialIssueDate) }
    var faceValue by remember { mutableStateOf(initialFaceValue) }
    var faceValueInscription by remember { mutableStateOf(initialFaceValueInscription) }
    var additionalText by remember { mutableStateOf(initialAdditionalText) }
    var displayCountry by remember { mutableStateOf(initialDisplayCountry) }
    var publisherName by remember { mutableStateOf(initialPublisherName) }
    var catalogRef by remember { mutableStateOf(initialCatalogRef) }
    var denominationText by remember { mutableStateOf(initialDenominationText) }
    var sectionId by remember { mutableStateOf(item.sectionId) }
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
                val isIdField = rule.core_mapping == "id" || rule.name.lowercase() in ID_FIELDS
                if (!rule.ignored && !isIdField) {
                    val isSourceIdField =
                        rule.name.removePrefix("fix_").removePrefix("dyn_").lowercase() in SOURCE_ID_FIELDS ||
                            rule.core_mapping?.removePrefix("fix_")?.removePrefix("dyn_")?.lowercase() in SOURCE_ID_FIELDS
                    if (isSourceIdField) {
                        val sourceVal = org.edranor.omnix.feature.catalog.domain.CoreFieldResolver.resolveSourceRef(item)
                        if (sourceVal.isNotBlank()) {
                            initialMap[rule.name] = sourceVal
                        } else if (!initialMap.containsKey(rule.name)) {
                            initialMap[rule.name] = ""
                        }
                    } else if (!initialMap.containsKey(rule.name)) {
                        initialMap[rule.name] = ""
                    }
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
                val regex = rule.regex
                if (regex != null && !Regex(regex).matches(value)) return@any true
            }
            false
        }
    val isFormValid = !isDynamicFieldBlank

    val readOnlyKeys =
        remember(validationRules) {
            val fromSchema = validationRules.filter { it.read_only }.map { it.name }
            val aliases = validationRules.filter { it.read_only }.flatMap { it.import_aliases ?: emptyList() }
            (HARDCODED_READ_ONLY_KEYS + fromSchema + aliases).distinct()
        }

    val tabs = EDIT_ITEM_TABS
    var selectedTabIndex by remember { mutableIntStateOf(tabs.indexOf(initialTab).coerceAtLeast(0)) }
    val catalogsList = remember { mutableStateListOf(*item.allCatalogs.toTypedArray()) }

    val initialMajorVariantSourceId =
        remember { item.majorVariantRootSourceId?.value ?: item.sourceId?.value ?: "" }
    val initialMajorVariantSourceRef = remember { item.majorVariantRootSourceRef ?: "" }
    val initialMinorVariantSourceId =
        remember { item.minorVariantRootSourceId?.value ?: item.sourceId?.value ?: "" }
    val initialMinorVariantSourceRef = remember { item.minorVariantRootSourceRef ?: "" }
    val initialOverprintSourceId =
        remember { item.overprintRootSourceId?.value ?: item.sourceId?.value ?: "" }
    val initialOverprintSourceRef = remember { item.overprintRootSourceRef ?: "" }

    var majorVariantSourceId by remember { mutableStateOf(initialMajorVariantSourceId) }
    var majorVariantSourceRef by remember { mutableStateOf(initialMajorVariantSourceRef) }
    var minorVariantSourceId by remember { mutableStateOf(initialMinorVariantSourceId) }
    var minorVariantSourceRef by remember { mutableStateOf(initialMinorVariantSourceRef) }
    var overprintSourceId by remember { mutableStateOf(initialOverprintSourceId) }
    var overprintSourceRef by remember { mutableStateOf(initialOverprintSourceRef) }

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

    var currentEditVisibleFields by remember(editVisibleFields) {
        mutableStateOf(editVisibleFields)
    }

    LaunchedEffect(editVisibleFields) {
        currentEditVisibleFields = editVisibleFields
    }

    var showConfirmClose by remember { mutableStateOf(false) }
    var isSchemaEditMode by remember { mutableStateOf(false) }
    var panelOnLeft by remember { mutableStateOf(false) }
    var showGlobalSchemaEditor by remember { mutableStateOf(false) }
    val initialDetailsList = remember { detailsList.toList() }
    val initialCatalogsList = remember { catalogsList.toList() }

    val hasUnsavedChanges by remember {
        derivedStateOf {
            title != initialTitle ||
                subject != initialSubject ||
                issueDate != initialIssueDate ||
                faceValue != initialFaceValue ||
                faceValueInscription != initialFaceValueInscription ||
                additionalText != initialAdditionalText ||
                denominationText != initialDenominationText ||
                displayCountry != initialDisplayCountry ||
                sectionId != item.sectionId ||
                publisherName != initialPublisherName ||
                catalogRef != initialCatalogRef ||
                majorVariantSourceId != initialMajorVariantSourceId ||
                majorVariantSourceRef != initialMajorVariantSourceRef ||
                minorVariantSourceId != initialMinorVariantSourceId ||
                minorVariantSourceRef != initialMinorVariantSourceRef ||
                overprintSourceId != initialOverprintSourceId ||
                overprintSourceRef != initialOverprintSourceRef ||
                detailsList.toList() != initialDetailsList ||
                catalogsList.toList() != initialCatalogsList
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
        OmnixDialogSurface(
            modifier =
                Modifier
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight(0.92f)
                    .padding(16.dp),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isCreateMode) "Add Catalog Item" else "Edit Item",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val subtitle =
                            if (isCreateMode) {
                                listOfNotNull(
                                    item.categoryName,
                                    displayCountry.takeIf { it.isNotBlank() },
                                ).filter { it.isNotBlank() }.joinToString(" • ")
                            } else {
                                listOfNotNull(
                                    item.displayTitle.takeIf { it.isNotBlank() },
                                    item.catalogCode ?: item.defaultCatalogFullName,
                                    item.categoryName,
                                ).filter { it.isNotBlank() }.joinToString(" • ")
                            }
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TooltipIconButton(
                            text = "Detail Layout Settings",
                            onClick = { isSchemaEditMode = !isSchemaEditMode },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DisplaySettings,
                                contentDescription = "Detail Layout Settings",
                                tint =
                                    if (isSchemaEditMode) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            )
                        }
                        TooltipIconButton(
                            text = "Close",
                            onClick = attemptClose,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        val sidebarWidth =
                            Dimens.scaledSidePanelWidth(MaterialTheme.typography.labelLarge.fontSize.value)
                        Surface(
                            modifier = Modifier.width(sidebarWidth).fillMaxHeight(),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Column(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(Dimens.paddingSmall),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                tabs.forEachIndexed { index, tabTitle ->
                                    val badgeCount =
                                        when (tabTitle) {
                                            "Images" -> itemImages.size.takeIf { it > 0 }
                                            "Catalogs" -> catalogsList.size.takeIf { it > 0 }
                                            else -> null
                                        }
                                    val hasError =
                                        when (tabTitle) {
                                            "Details" -> isDynamicFieldBlank
                                            else -> false
                                        }
                                    val isSelected = selectedTabIndex == index
                                    NavigationDrawerItem(
                                        icon = {
                                            Icon(
                                                imageVector = getEditItemTabIcon(tabTitle),
                                                contentDescription = null,
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tabTitle,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                            )
                                        },
                                        badge =
                                            if (hasError) {
                                                {
                                                    Badge(
                                                        containerColor = MaterialTheme.colorScheme.error,
                                                        contentColor = MaterialTheme.colorScheme.onError,
                                                    ) {
                                                        Text("!")
                                                    }
                                                }
                                            } else if (badgeCount != null) {
                                                {
                                                    Badge(
                                                        containerColor =
                                                            if (isSelected) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.surfaceVariant
                                                            },
                                                        contentColor =
                                                            if (isSelected) {
                                                                MaterialTheme.colorScheme.onPrimary
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                            },
                                                    ) {
                                                        Text("$badgeCount")
                                                    }
                                                }
                                            } else {
                                                null
                                            },
                                        selected = isSelected,
                                        onClick = {
                                            if (!isSchemaEditMode) {
                                                selectedTabIndex = index
                                                onTabChanged?.invoke(tabs[index])
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }

                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        Box(modifier = Modifier.weight(1f).fillMaxHeight().padding(Dimens.paddingLarge)) {
                            when (selectedTabIndex) {
                                0 ->
                                    EditDetailsTab(
                                        state =
                                            EditDetailsFormState(
                                                title = title,
                                                onTitleChange = { title = it },
                                                subject = subject,
                                                onSubjectChange = { subject = it },
                                                issueDate = issueDate,
                                                onIssueDateChange = { issueDate = it },
                                                faceValue = faceValue,
                                                onFaceValueChange = { faceValue = it },
                                                faceValueInscription = faceValueInscription,
                                                onFaceValueInscriptionChange = { faceValueInscription = it },
                                                additionalText = additionalText,
                                                onAdditionalTextChange = { additionalText = it },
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
                                                sourceRef =
                                                    org.edranor.omnix.feature.catalog.domain.CoreFieldResolver.resolveSourceRef(
                                                        item,
                                                    ),
                                                item = item,
                                                detailsList = detailsList,
                                                availableDynamicKeys = availableDynamicKeys,
                                                validationRules = validationRules,
                                                editSettings =
                                                    org.edranor.omnix.ui.components.table.EditLayoutSettings(
                                                        currentEditVisibleFields,
                                                    ),
                                                autocompleteValues = autocompleteValues,
                                                readOnlyKeys = readOnlyKeys,
                                                userAddedKeys = userAddedKeys,
                                                sectionId = sectionId,
                                                onSectionIdChange = { sectionId = it },
                                                availableSections =
                                                    if (isCreateMode || item.isCountryUnknown) {
                                                        val trimmed = displayCountry.trim()
                                                        val matchedCountry =
                                                            if (trimmed.isNotBlank() &&
                                                                !trimmed.equals("Unknown Country", ignoreCase = true) &&
                                                                !trimmed.equals("Unknown", ignoreCase = true)
                                                            ) {
                                                                countries.find {
                                                                    it.name.equals(trimmed, ignoreCase = true) ||
                                                                        it.displayName?.equals(trimmed, ignoreCase = true) == true ||
                                                                        it.code?.equals(trimmed, ignoreCase = true) == true
                                                                }
                                                            } else {
                                                                null
                                                            }
                                                        if (matchedCountry != null) {
                                                            availableSections.filter {
                                                                it.appliesToCountry(matchedCountry.id, countryGroups)
                                                            }
                                                        } else {
                                                            emptyList()
                                                        }
                                                    } else {
                                                        availableSections
                                                    },
                                                availableCountries = countries,
                                                allowCountryEdit = isCreateMode || item.isCountryUnknown,
                                            ),
                                    )
                                1 ->
                                    EditImagesTab(
                                        itemImages = itemImages,
                                        onAddImage = onAddImage,
                                        onSetPrimaryImage = { imageId ->
                                            selectedPrimaryImageId = imageId
                                            onSetPrimaryImage(imageId)
                                        },
                                        onDeleteImage = onDeleteImage,
                                        onToggleAltImage = onToggleAltImage,
                                        onReorderImages = onReorderImages,
                                        onCaptionChange = onCaptionChange,
                                        imageBackground = "white",
                                        selectedPrimaryId = selectedPrimaryImageId,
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
                    }

                    if (isSchemaEditMode) {
                        val panelAlignment = if (panelOnLeft) Alignment.CenterStart else Alignment.CenterEnd
                        Box(modifier = Modifier.align(panelAlignment).fillMaxHeight()) {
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
                                        onToggleSide = { panelOnLeft = !panelOnLeft },
                                        onClose = { showGlobalSchemaEditor = false },
                                    )
                                }
                            } else {
                                EditLayoutSettingsPanel(
                                    allFields = validationRules,
                                    editSettings = org.edranor.omnix.ui.components.table.EditLayoutSettings(currentEditVisibleFields),
                                    onUpdateEditSettings = { newLayout ->
                                        currentEditVisibleFields = newLayout
                                        onUpdateEditSettings?.invoke(newLayout)
                                    },
                                    onOpenSchemaEditor = { showGlobalSchemaEditor = true },
                                    onToggleSide = { panelOnLeft = !panelOnLeft },
                                    onResetToBlueprint = { onResetToBlueprint?.invoke() },
                                    panelOnLeft = panelOnLeft,
                                    onClose = { isSchemaEditMode = false },
                                    onUpdateSchema = onUpdateSchema,
                                )
                            }
                        }
                    }
                }

                // Footer
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium)) {
                            OutlinedButton(
                                onClick = attemptClose,
                                enabled = !isSchemaEditMode,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text("Cancel")
                            }
                            Button(
                                onClick = {
                                    val newDetails = detailsList.associate { it.first to it.second }.toMutableMap()
                                    val idKeys = setOf("id", "uuid", "item_uuid", "item uuid", "item id", "item_id")
                                    newDetails.keys.filter { it.lowercase() in idKeys }.forEach { newDetails.remove(it) }
                                    if (isCreateMode || item.isCountryUnknown) {
                                        val trimmedCountry = displayCountry.trim()
                                        if (trimmedCountry.isNotBlank() &&
                                            !trimmedCountry.equals("Unknown Country", ignoreCase = true) &&
                                            !trimmedCountry.equals("Unknown", ignoreCase = true)
                                        ) {
                                            newDetails["Country"] = trimmedCountry
                                        }
                                    }
                                    if (publisherName.isNotBlank()) {
                                        newDetails["Publisher"] = publisherName
                                    }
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
                                        EditItemSavePayload(
                                            title = title.trim().takeIf { it.isNotBlank() },
                                            subject = subject.trim().takeIf { it.isNotBlank() },
                                            issueDate = issueDate.takeIf { it.isNotBlank() },
                                            faceValue = faceValue.takeIf { it.isNotBlank() },
                                            faceValueInscription = faceValueInscription.trim().takeIf { it.isNotBlank() },
                                            additionalText = additionalText.trim().takeIf { it.isNotBlank() },
                                            denominationText = denominationText?.takeIf { it.isNotBlank() },
                                            updatedDetails = newDetails,
                                            updatedCatalogs = catalogsList.toList(),
                                            majorVariantSourceId = majorVariantSourceId.takeIf { majorVariantSourceRef.isNotBlank() },
                                            majorVariantSourceRef = majorVariantSourceRef.takeIf { it.isNotBlank() },
                                            minorVariantSourceId = minorVariantSourceId.takeIf { minorVariantSourceRef.isNotBlank() },
                                            minorVariantSourceRef = minorVariantSourceRef.takeIf { it.isNotBlank() },
                                            overprintSourceId = overprintSourceId.takeIf { overprintSourceRef.isNotBlank() },
                                            overprintSourceRef = overprintSourceRef.takeIf { it.isNotBlank() },
                                            primaryImageId = selectedPrimaryImageId,
                                            sectionId = sectionId,
                                        ),
                                    )
                                },
                                enabled = isFormValid && !isSchemaEditMode,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Save,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isCreateMode) "Add Item" else "Save")
                            }
                        }
                    }
                }
            }
        }
    }
}
