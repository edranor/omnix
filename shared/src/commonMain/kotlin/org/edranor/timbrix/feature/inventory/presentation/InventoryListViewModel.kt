package org.edranor.timbrix.feature.inventory.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import org.edranor.timbrix.feature.inventory.data.InventoryRepository
import org.edranor.timbrix.feature.inventory.domain.InventoryItemModel

class InventoryListViewModel(
    inventoryRepository: InventoryRepository
) : ViewModel() {

    val inventoryItems: StateFlow<List<InventoryItemModel>> = inventoryRepository.getAllInventoryItems()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
}
