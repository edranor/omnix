package org.edranor.timbrix.feature.catalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel

class ItemDetailsViewModel(
    private val referenceItemsRepository: ReferenceItemsRepository,
) : ViewModel() {
    private val _item = MutableStateFlow<ReferenceItemModel?>(null)
    val item: StateFlow<ReferenceItemModel?> = _item.asStateFlow()

    private val _imageBlob = MutableStateFlow<ByteArray?>(null)
    val imageBlob: StateFlow<ByteArray?> = _imageBlob.asStateFlow()

    private val _majorVariants = MutableStateFlow<List<ReferenceItemModel>>(emptyList())
    val majorVariants: StateFlow<List<ReferenceItemModel>> = _majorVariants.asStateFlow()

    private val _minorVariants = MutableStateFlow<List<ReferenceItemModel>>(emptyList())
    val minorVariants: StateFlow<List<ReferenceItemModel>> = _minorVariants.asStateFlow()

    private val _overprintVariants = MutableStateFlow<List<ReferenceItemModel>>(emptyList())
    val overprintVariants: StateFlow<List<ReferenceItemModel>> = _overprintVariants.asStateFlow()

    private val _allTags = MutableStateFlow<List<String>>(emptyList())
    val allTags: StateFlow<List<String>> = _allTags.asStateFlow()

    init {
        viewModelScope.launch {
            referenceItemsRepository.getAllTags().collect { _allTags.value = it }
        }
    }

    fun loadItem(id: String) {
        viewModelScope.launch {
            referenceItemsRepository.getReferenceItemById(id).collect { item ->
                _item.value = item
                item?.majorVariantRootSourceRef?.let { ref ->
                    viewModelScope.launch {
                        referenceItemsRepository.getMajorVariants(ref).collect { _majorVariants.value = it }
                    }
                }
                item?.minorVariantRootSourceRef?.let { ref ->
                    viewModelScope.launch {
                        referenceItemsRepository.getMinorVariants(ref).collect { _minorVariants.value = it }
                    }
                }
                item?.overprintRootSourceRef?.let { ref ->
                    viewModelScope.launch {
                        referenceItemsRepository.getOverprintVariants(ref).collect { _overprintVariants.value = it }
                    }
                }
            }
        }
        viewModelScope.launch {
            _imageBlob.value = referenceItemsRepository.getImageBlob(id)
        }
    }

    suspend fun loadImageBlob(id: String): ByteArray? {
        return referenceItemsRepository.getImageBlob(id)
    }

    fun updateItemDetails(
        title: String,
        issueYear: Long?,
        faceValue: String?,
        updatedDetailsMap: Map<String, String>,
    ) {
        val currentItem = _item.value ?: return

        val updatedDetails =
            kotlinx.serialization.json.buildJsonObject {
                // First, copy all existing details
                currentItem.details.forEach { (key, value) ->
                    if (!updatedDetailsMap.containsKey(key)) {
                        put(key, value)
                    }
                }
                // Then overwrite/add the ones from the editor map
                updatedDetailsMap.forEach { (key, value) ->
                    if (value.isNotBlank()) put(key, kotlinx.serialization.json.JsonPrimitive(value))
                }
            }

        viewModelScope.launch {
            referenceItemsRepository.updateReferenceItem(
                id = currentItem.id,
                title = title,
                issueYear = issueYear,
                faceValue = faceValue,
                detailsJson = updatedDetails.toString(),
            )
            loadItem(currentItem.id)
        }
    }

    fun toggleTag(
        tag: String,
        assign: Boolean,
    ) {
        val currentItem = _item.value ?: return
        val currentTagsStr =
            currentItem.details["Themes"]?.let {
                if (it is kotlinx.serialization.json.JsonPrimitive) it.content else it.toString().replace("\"", "")
            } ?: ""

        val tagsList = currentTagsStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()

        if (assign) tagsList.add(tag) else tagsList.remove(tag)

        val updatedDetails =
            kotlinx.serialization.json.buildJsonObject {
                currentItem.details.forEach { (key, value) -> put(key, value) }
                val newThemes = tagsList.joinToString(", ")
                if (newThemes.isNotEmpty()) {
                    put("Themes", kotlinx.serialization.json.JsonPrimitive(newThemes))
                }
            }

        viewModelScope.launch {
            referenceItemsRepository.updateReferenceItem(
                id = currentItem.id,
                title = currentItem.title,
                issueYear = currentItem.issueYear,
                faceValue = currentItem.faceValue,
                detailsJson = updatedDetails.toString(),
            )
            loadItem(currentItem.id)
        }
    }
}
