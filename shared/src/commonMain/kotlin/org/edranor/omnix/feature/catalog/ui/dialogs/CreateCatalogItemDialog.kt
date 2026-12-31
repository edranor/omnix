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

package org.edranor.omnix.feature.catalog.ui.dialogs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.usecase.CreateReferenceItemParams
import org.edranor.omnix.feature.catalog.domain.usecase.DraftCatalogItemImage
import org.edranor.omnix.feature.catalog.presentation.CreateItemMetadata
import org.edranor.omnix.feature.catalog.ui.EditItemDialog
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.ui.components.table.LayoutNode

/**
 * Dialog wrapper around [EditItemDialog] in create mode for manually adding a new catalog item.
 */
@Composable
fun CreateCatalogItemDialog(
    activeCategory: CategoryModel,
    initialCountry: CountryModel?,
    initialSectionId: String?,
    countries: List<CountryModel>,
    countryGroups: List<org.edranor.omnix.feature.referencedata.domain.CountryGroupModel> = emptyList(),
    availableSections: List<CatalogSectionModel>,
    availableDynamicKeys: List<String>,
    editVisibleFields: List<LayoutNode>,
    loadMetadata: suspend () -> CreateItemMetadata,
    onSearchReferenceItem: suspend (String) -> List<ReferenceItemModel>,
    onDismiss: () -> Unit,
    onCreate: (CreateReferenceItemParams) -> Unit,
) {
    var metadata by remember(activeCategory.id) { mutableStateOf<CreateItemMetadata?>(null) }
    val draftImages = remember { mutableStateListOf<DraftCatalogItemImage>() }
    var imageCounter by remember { mutableIntStateOf(0) }

    LaunchedEffect(activeCategory.id) {
        metadata = loadMetadata()
    }

    val loadedMetadata = metadata ?: return

    val draftItem =
        remember(activeCategory.id, initialCountry?.id, initialSectionId) {
            ReferenceItemModel(
                id = "",
                categoryId = CategoryId(activeCategory.id),
                categoryCode = activeCategory.code,
                categoryName = activeCategory.name,
                countryId = initialCountry?.id?.let { CountryId(it) },
                countryName = initialCountry?.name,
                countryShortName = initialCountry?.displayName,
                countryCode = initialCountry?.code,
                sectionId = initialSectionId,
                details = emptyMap(),
            )
        }

    val previewImages =
        draftImages.mapIndexed { index, draft ->
            ReferenceItemImageModel(
                id = draft.id,
                referenceItemId = "",
                originalFilename = null,
                imageData = draft.bytes,
                isPrimary = if (draft.isPrimary) 1L else 0L,
                isAltImage = if (draft.isAltImage) 1L else 0L,
                sortOrder = (index + 1).toLong(),
                createdAt = null,
                caption = draft.caption,
            )
        }

    EditItemDialog(
        item = draftItem,
        itemImages = previewImages,
        availableDynamicKeys = availableDynamicKeys,
        validationRules = loadedMetadata.validationRules,
        allTags = loadedMetadata.allTags,
        publishers = loadedMetadata.publishers,
        countries = countries,
        countryGroups = countryGroups,
        availableSections = availableSections,
        editVisibleFields = editVisibleFields,
        dataSources = loadedMetadata.dataSources,
        onDismiss = onDismiss,
        onSave = { payload ->
            onCreate(
                CreateReferenceItemParams(
                    categoryId = activeCategory.id,
                    validationRules = loadedMetadata.validationRules,
                    title = payload.title,
                    subject = payload.subject,
                    issueDate = payload.issueDate,
                    faceValue = payload.faceValue,
                    faceValueInscription = payload.faceValueInscription,
                    additionalText = payload.additionalText,
                    denominationText = payload.denominationText,
                    countryName = payload.updatedDetails["Country"],
                    detailsMap = payload.updatedDetails,
                    catalogs = payload.updatedCatalogs,
                    majorVariantRootSourceId = payload.majorVariantSourceId,
                    majorVariantRootSourceRef = payload.majorVariantSourceRef,
                    minorVariantRootSourceId = payload.minorVariantSourceId,
                    minorVariantRootSourceRef = payload.minorVariantSourceRef,
                    overprintRootSourceId = payload.overprintSourceId,
                    overprintRootSourceRef = payload.overprintSourceRef,
                    sectionId = payload.sectionId,
                    draftImages = draftImages.toList(),
                ),
            )
        },
        onAddImage = { bytes ->
            imageCounter += 1
            val isFirst = draftImages.isEmpty()
            draftImages.add(
                DraftCatalogItemImage(
                    id = "draft_img_$imageCounter",
                    bytes = bytes,
                    isPrimary = isFirst,
                ),
            )
        },
        onSetPrimaryImage = { imageId ->
            for (i in draftImages.indices) {
                draftImages[i] = draftImages[i].copy(isPrimary = draftImages[i].id == imageId)
            }
        },
        onDeleteImage = { imageId ->
            val removedWasPrimary = draftImages.firstOrNull { it.id == imageId }?.isPrimary == true
            draftImages.removeAll { it.id == imageId }
            if (removedWasPrimary && draftImages.isNotEmpty()) {
                draftImages[0] = draftImages[0].copy(isPrimary = true)
            }
        },
        onToggleAltImage = { imageId, isAlt ->
            val idx = draftImages.indexOfFirst { it.id == imageId }
            if (idx != -1) {
                draftImages[idx] = draftImages[idx].copy(isAltImage = isAlt)
            }
        },
        onReorderImages = { orderedIds ->
            val byId = draftImages.associateBy { it.id }
            val reordered = orderedIds.mapNotNull { byId[it] }
            if (reordered.size == draftImages.size) {
                draftImages.clear()
                draftImages.addAll(reordered)
            }
        },
        onCaptionChange = { imageId, caption ->
            val idx = draftImages.indexOfFirst { it.id == imageId }
            if (idx != -1) {
                draftImages[idx] = draftImages[idx].copy(caption = caption)
            }
        },
        onSearchReferenceItem = onSearchReferenceItem,
        isCreateMode = true,
    )
}
