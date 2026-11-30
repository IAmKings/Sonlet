package com.sonlet.app.feature.settings

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.sonlet.app.R

/**
 * ModelShelf beta.12 起 `Auto` 不再静默落到私有目录,首次下载前必须让用户明确选一次。
 *
 * 共享目录的好处是模型只存一份、多个 App 共用;私有目录省事但不共享。
 */
@Composable
internal fun ModelStorageDialog(
    onChooseShared: () -> Unit,
    onChoosePrivate: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.storage_choice_title)) },
        text = { Text(stringResource(R.string.storage_choice_message)) },
        confirmButton = {
            TextButton(onClick = onChooseShared) {
                Text(stringResource(R.string.storage_choice_shared))
            }
        },
        dismissButton = {
            TextButton(onClick = onChoosePrivate) {
                Text(stringResource(R.string.storage_choice_private))
            }
        },
    )
}
