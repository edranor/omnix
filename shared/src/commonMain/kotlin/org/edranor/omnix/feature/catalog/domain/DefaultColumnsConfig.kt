package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.Serializable

@Serializable
data class DefaultColumnsConfig(
    val defaultColumnsByCategory: Map<String, List<String>>,
    val defaultDetailGeneralByCategory: Map<String, List<String>> = emptyMap(),
    val defaultDetailSpecificsByCategory: Map<String, List<String>> = emptyMap(),
    val defaultDetailHiddenByCategory: Map<String, List<String>> = emptyMap(),
    val defaultEditFieldsByCategory: Map<String, List<String>> = emptyMap(),
    // Layout Blueprints Expansion
    val defaultLayoutModeByCategory: Map<String, String> = emptyMap(),
    val defaultColumnAlignmentsByCategory: Map<String, Map<String, String>> = emptyMap(),
    val defaultColumnWeightsByCategory: Map<String, Map<String, Float>> = emptyMap(),
    // Card Settings Blueprints
    val defaultCardSettingsByCategory: Map<String, CardBlueprint> = emptyMap(),
    val defaultGallerySettingsByCategory: Map<String, GalleryBlueprint> = emptyMap(),
    val defaultSchemaDefinitionsByCategory: Map<String, String> = emptyMap(),
)

@Serializable
data class CardBlueprint(
    val columnSpacing: Float? = null,
    val imageSpacing: Float? = null,
    val imageSize: Float? = null,
    val maxHeight: Float? = null,
    val titleFieldCount: Int? = null,
    val titleFontSize: Float? = null,
    val titleSpacing: Float? = null,
    val showImages: Boolean? = null,
)

@Serializable
data class GalleryBlueprint(
    val itemSize: Float? = null,
    val captionFieldId: String? = null,
    val captionFieldId2: String? = null,
    val forceSquareAspect: Boolean? = null,
    val showImages: Boolean? = null,
)
