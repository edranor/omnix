package org.edranor.timbrix.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import org.edranor.timbrix.theme.Dimens
import org.jetbrains.compose.resources.stringResource
import timbrix_kmp.shared.generated.resources.*

/**
 * A composable that provides pagination controls (Previous, Next, and Page indicator).
 *
 * @param currentPage The current zero-based page index.
 * @param totalPages The total number of available pages.
 * @param onNext Callback invoked when the user clicks the "Next" button.
 * @param onPrev Callback invoked when the user clicks the "Previous" button.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun PaginationControls(
    currentPage: Int,
    totalPages: Int,
    onNext: () -> Unit,
    onPrev: () -> Unit,
) {
    if (totalPages <= 1) return

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = Dimens.paddingSmall, bottom = Dimens.paddingSmall),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (currentPage > 0) {
                TextButton(onClick = onPrev) {
                    Text(stringResource(Res.string.previous))
                }
            }
        }

        Text(
            text = "Page ${currentPage + 1} of $totalPages",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
        )

        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            if (currentPage < totalPages - 1) {
                TextButton(onClick = onNext) {
                    Text(stringResource(Res.string.next))
                }
            }
        }
    }
}
