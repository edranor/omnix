package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.timbrix.core.utils.getAppImagesDirectory
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel
import org.edranor.timbrix.feature.catalog.presentation.CatalogColumn
import org.edranor.timbrix.theme.Dimens

/**
 * A composable that displays a single catalog item in a card layout.
 *
 * It shows the item's title, variant badges, country, catalog code, issue date, and face value.
 *
 * @param item The [ReferenceItemModel] to display.
 * @param visibleColumns The list of columns configured to be visible.
 * @param modifier The modifier to be applied to the card.
 * @param variantCache Cache containing loaded variants.
 * @param onLoadMajorVariants Callback to load major variants.
 * @param onLoadMinorVariants Callback to load minor variants.
 * @param onLoadOverprintVariants Callback to load overprint variants.
 * @param columnSpacing The spacing between body columns within the card.
 * @param maxHeight The maximum height the body columns container is allowed to grow.
 * @param titleFieldCount The number of fields to extract for the title area.
 * @param repeatedTitleColumnIds The set of column IDs from the title that should also be repeated in the card body.
 */

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun ReferenceItemCard(
    item: ReferenceItemModel,
    visibleColumns: List<CatalogColumn>,
    modifier: Modifier = Modifier,
    variantCache: Map<String, List<ReferenceItemModel>>,
    onLoadMajorVariants: ((String) -> Unit)? = null,
    onLoadMinorVariants: ((String) -> Unit)? = null,
    onLoadOverprintVariants: ((String) -> Unit)? = null,
    columnSpacing: Float = 32f,
    maxHeight: Float = 120f,
    titleFieldCount: Int = 1,
    repeatedTitleColumnIds: Set<String> = emptySet(),
    onImageDropped: ((ByteArray) -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
) {
    var isDraggingOver by remember { mutableStateOf(false) }
    var loadedBlob by remember { mutableStateOf<ByteArray?>(null) }
    var imageResource by remember(item.primaryImage) { mutableStateOf<Any?>(null) }

    LaunchedEffect(item.primaryImage) {
        if (item.primaryImage?.startsWith("db://image/") == true) {
            val id = item.primaryImage.removePrefix("db://image/")
            if (onLoadImageBlob != null) {
                loadedBlob = onLoadImageBlob.invoke(id)
                imageResource = loadedBlob
            }
        } else if (item.primaryImage?.startsWith("local://") == true) {
            val filename = item.primaryImage.removePrefix("local://")
            val appDir = getAppImagesDirectory()
            imageResource = "file://$appDir/$filename"
        } else {
            imageResource = item.primaryImage?.let { "file://$it" }
        }
    }

    Card(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = Dimens.paddingSmall)
                .let { m ->
                    if (onImageDropped != null) {
                        m.onExternalImageDrop(
                            onDragStateChanged = { isDraggingOver = it },
                            onDrop = { bytes -> onImageDropped(bytes) },
                        )
                    } else {
                        m
                    }
                },
        elevation = CardDefaults.cardElevation(Dimens.cardElevation),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
        border = if (isDraggingOver) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Column(modifier = Modifier.padding(Dimens.paddingMedium)) {
            val nonVariantColumns = visibleColumns.filter { it !is CatalogColumn.Variant }
            val titleColumns = nonVariantColumns.take(titleFieldCount)
            val bodyColumns = visibleColumns.filter { it !in titleColumns || repeatedTitleColumnIds.contains(it.id) }

            val showVariants = visibleColumns.any { it is CatalogColumn.Variant }

            if (titleColumns.isNotEmpty() || showVariants || item.getExternalUrl() != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (titleColumns.isNotEmpty()) {
                        val titleText =
                            titleColumns.mapNotNull { column ->
                                when (column) {
                                    is CatalogColumn.Title -> item.title
                                    is CatalogColumn.Country -> item.displayCountry
                                    is CatalogColumn.SourceRef -> item.sourceRef
                                    is CatalogColumn.CatalogCode -> item.catalogCode
                                    is CatalogColumn.Issued -> item.issueDate
                                    is CatalogColumn.IssueYear -> item.issueYear?.toString()
                                    is CatalogColumn.FaceValue -> item.displayFaceValue
                                    is CatalogColumn.Denomination -> item.displayDenominationName
                                    is CatalogColumn.DynamicDetail -> item.details[column.jsonKey]?.jsonPrimitive?.contentOrNull
                                    else -> null
                                }?.takeIf { it.isNotBlank() }
                            }.joinToString(" - ")

                        Text(
                            text = titleText.ifBlank { "Untitled" },
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    if (showVariants) {
                        VariantBadges(
                            item = item,
                            variantCache = variantCache,
                            onLoadMajorVariants = onLoadMajorVariants,
                            onLoadMinorVariants = onLoadMinorVariants,
                            onLoadOverprintVariants = onLoadOverprintVariants,
                        )
                    }
                    ReferenceItemContextMenu(item = item)
                }
                Spacer(modifier = Modifier.height(Dimens.spacingSmall))
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                if (imageResource != null) {
                    if (imageResource is ByteArray) {
                        val bitmap =
                            remember(imageResource) {
                                org.edranor.timbrix.core.utils.decodeImageBitmap(
                                    imageResource as ByteArray,
                                )
                            }
                        if (bitmap != null) {
                            androidx.compose.foundation.Image(
                                bitmap = bitmap,
                                contentDescription = "Item Image",
                                modifier =
                                    Modifier
                                        .size(120.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .padding(end = Dimens.spacingMedium),
                                contentScale = ContentScale.Crop,
                            )
                        }
                    } else {
                        KamelImage(
                            resource = asyncPainterResource(data = imageResource!!),
                            contentDescription = "Item Image",
                            modifier =
                                Modifier
                                    .size(120.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .padding(end = Dimens.spacingMedium),
                            contentScale = ContentScale.Crop,
                        )
                    }
                }

                androidx.compose.foundation.layout.FlowColumn(
                    modifier = Modifier.weight(1f).heightIn(max = maxHeight.dp),
                    horizontalArrangement = Arrangement.spacedBy(columnSpacing.dp),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                ) {
                    bodyColumns.forEach { column ->
                        when (column) {
                            is CatalogColumn.Variant -> {} // Rendered in header
                            is CatalogColumn.Title -> {
                                Text(
                                    text = "Title: ${item.title}",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            is CatalogColumn.Country -> {
                                if (item.displayCountry != null) {
                                    Text(
                                        text = "Country: ${item.displayCountry}",
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                            is CatalogColumn.SourceRef -> {
                                if (item.sourceRef != null) {
                                    Text(
                                        text = "Source Ref: ${item.sourceRef}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                            }
                            is CatalogColumn.CatalogCode -> {
                                if (item.catalogCode != null) {
                                    Text(
                                        text = "Publisher: ${item.catalogCode}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            is CatalogColumn.Issued -> {
                                Text(
                                    text = "Issued: ${item.issueDate ?: "Unknown"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            is CatalogColumn.IssueYear -> {
                                Text(
                                    text = "Year: ${item.issueYear?.toString() ?: "Unknown"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            is CatalogColumn.FaceValue -> {
                                if (item.faceValue != null) {
                                    Text(
                                        text = "Face Value: ${item.displayFaceValue}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            is CatalogColumn.Denomination -> {
                                if (item.displayDenominationName != null) {
                                    Text(
                                        text = "Denomination: ${item.displayDenominationName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            is CatalogColumn.DynamicDetail -> {
                                val rawValue = item.details[column.jsonKey]?.jsonPrimitive?.contentOrNull
                                if (!rawValue.isNullOrBlank()) {
                                    Text(
                                        text = "${column.title}: $rawValue",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
