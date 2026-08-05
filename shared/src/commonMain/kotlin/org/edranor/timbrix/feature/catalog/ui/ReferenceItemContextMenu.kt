package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel

@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun ReferenceItemContextMenu(
    item: ReferenceItemModel,
    onImageDropped: ((ByteArray) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val externalUrl = item.getExternalUrl()
    val hasImage = !item.primaryImage.isNullOrBlank()
    val pickImage = if (onImageDropped != null) rememberImagePickerLauncher(onImageDropped) else null

    if (pickImage == null && externalUrl == null) {
        return
    }

    var expanded by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    Box(modifier = modifier) {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "More options",
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            if (pickImage != null) {
                DropdownMenuItem(
                    text = { Text(if (hasImage) "Change Image..." else "Add Image...") },
                    leadingIcon = {
                        Icon(
                            imageVector = if (hasImage) Icons.Default.Image else Icons.Default.Add,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        expanded = false
                        pickImage()
                    },
                )
            }

            if (externalUrl != null) {
                DropdownMenuItem(
                    text = { Text("Open in Browser") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        expanded = false
                        uriHandler.openUri(externalUrl)
                    },
                )
            }
        }
    }
}
