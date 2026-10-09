package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import omnix.shared.generated.resources.*

@Composable
fun ImageBackgroundDropdown(
    currentValue: String?,
    onValueChange: (String?) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.Text("Image Background", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium)
        var expanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
        androidx.compose.foundation.layout.Box {
            androidx.compose.material3.OutlinedButton(
                onClick = { expanded = true },
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.height(32.dp),
            ) {
                androidx.compose.material3.Text(
                    (currentValue ?: "white").replaceFirstChar { it.uppercase() },
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                )
                androidx.compose.material3.Icon(
                    Icons.Outlined.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
            androidx.compose.material3.DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                listOf("neutral", "white", "black", "transparent").forEach { bg ->
                    androidx.compose.material3.DropdownMenuItem(
                        text = { androidx.compose.material3.Text(bg.replaceFirstChar { it.uppercase() }) },
                        onClick = {
                            onValueChange(bg)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}
