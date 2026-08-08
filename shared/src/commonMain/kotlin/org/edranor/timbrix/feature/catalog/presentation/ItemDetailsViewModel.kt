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
}
