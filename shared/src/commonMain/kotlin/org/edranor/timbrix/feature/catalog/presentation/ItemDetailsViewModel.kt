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

    fun loadItem(id: String) {
        viewModelScope.launch {
            referenceItemsRepository.getReferenceItemById(id).collect {
                _item.value = it
            }
        }
        viewModelScope.launch {
            _imageBlob.value = referenceItemsRepository.getImageBlob(id)
        }
    }
}
