package org.edranor.omnix.feature.catalog.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.*
import org.edranor.omnix.feature.catalog.ui.components.*
import org.edranor.omnix.theme.Dimens

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun ImagesTab(
    item: ReferenceItemModel,
    onLoadImageBlob: suspend (String) -> ByteArray?,
    imageBackground: String = "white",
) {
    val allImages =
        buildList {
            item.primaryImage?.let { add(it) }
            addAll(item.images)
        }.distinct()

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        if (allImages.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No images available", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(minSize = 220.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(Dimens.paddingMedium),
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
            ) {
                items(allImages.size) { index ->
                    val isBanknote = item.isBanknote
                    Card(
                        modifier = Modifier.fillMaxWidth().aspectRatio(if (isBanknote) 1.6f else 1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(if (isBanknote) 16.dp else 32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                color = parseImageBackground(imageBackground),
                                modifier = Modifier.wrapContentSize(),
                            ) {
                                CatalogItemImage(
                                    item = item,
                                    imagePath = allImages[index],
                                    onLoadImageBlob = onLoadImageBlob,
                                    modifier = Modifier.padding(2.dp),
                                    backgroundColor = androidx.compose.ui.graphics.Color.Transparent,
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                                    enableHoverZoom = false,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
