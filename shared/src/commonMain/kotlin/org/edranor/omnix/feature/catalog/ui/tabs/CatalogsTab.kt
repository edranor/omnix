package org.edranor.omnix.feature.catalog.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.*
import org.edranor.omnix.feature.catalog.ui.components.*
import org.edranor.omnix.theme.Dimens

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun CatalogsTab(item: org.edranor.omnix.feature.catalog.domain.ReferenceItemModel) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.paddingLarge, vertical = Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        if (item.allCatalogs.isNotEmpty()) {
            DetailSection(
                title = "Catalog References",
                items = item.allCatalogs.sortedBy { it.name }.map { DetailFieldData(it.name, it.value, "small") },
                columns = 3,
                arrangeVertically = false,
            )
        } else {
            Text("No catalog references available", style = MaterialTheme.typography.bodyLarge)
        }
    }
}
