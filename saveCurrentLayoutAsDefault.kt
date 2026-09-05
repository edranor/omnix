    fun saveCurrentLayoutAsDefault(
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        val catId = activeCategoryId.value
        if (catId == null) {
            onError("Cannot save default layout for All Categories")
            return
        }
        viewModelScope.launch(Dispatchers.Default) {
            val category = categoriesRepository?.getCategoryById(catId) ?: return@launch

            // Build new layout blueprints from current state
            val s = _state.value

            val defaultsManager = org.edranor.omnix.feature.catalog.domain.LayoutDefaultsManager()

            // For now, we just export empty as the prompt implies we shouldn't worry about legacy saving formats
            // Actually, wait, let's collect the blueprints from settingsManager and export them

            val tableLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_TABLE)
            val cardLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_CARD)
            val galleryLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_GALLERY)
            val detailLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_DETAILS)
            val editLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_EDIT)

            val invTableLayout =
                settingsManager.loadLayout(
                    catId,
                    org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_LIST_TABLE,
                    activeCategoryId.value?.let { categoriesRepository?.getCategoryById(it)?.code },
                )
            val invCardLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_LIST_CARD)
            val invGalleryLayout =
                settingsManager.loadLayout(
                    catId,
                    org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_LIST_GALLERY,
                )
            val invDetailLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_DETAILS)
            val invEditLayout = settingsManager.loadLayout(catId, org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_EDIT)

            val layouts =
                org.edranor.omnix.feature.catalog.domain.CategoryLayouts(
                    layouts = listOf(tableLayout, cardLayout, galleryLayout, detailLayout, editLayout, invTableLayout, invCardLayout, invGalleryLayout, invDetailLayout, invEditLayout),
                    schemaDefinition = category.schemaDefinition,
                )

            val customPath = settingsRepository?.defaultLayoutsLocation?.value
            defaultsManager.exportLayouts(category.name, layouts, customPath)

            withContext(Dispatchers.Main) {
                onSuccess()
            }
        }
    }

    fun setGalleryItemSize(size: Float) {
        _state.update { it.copy(gallerySettings = it.gallerySettings.copy(itemSize = size)) }
        settingsManager.updateLayoutProperty(
            activeCategoryId.value,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_GALLERY,
            "itemSize",
            size.toString(),
