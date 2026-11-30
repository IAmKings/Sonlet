package com.sonlet.app.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.sonlet.app.R
import com.sonlet.app.asr.model.ModelDistribution
import com.sonlet.app.asr.model.ModelInspection
import com.sonlet.app.asr.model.ModelStorageMode
import com.sonlet.app.asr.model.ModelVerification

/**
 * 模型设置面:只看两件事 —— 它占了多少、还在不在。
 *
 * 不做删除与重新下载:managed 用户误点删除要多等一份 239 MB,
 * 校验失败的正确处置是重装或重下,由下载入口负责。
 */
@Composable
internal fun ModelSettingsDialog(
    inspection: ModelInspection?,
    verifying: Boolean,
    verification: ModelVerification?,
    storage: ModelStorageMode? = null,
    hasSharedTree: Boolean = false,
    onVerify: () -> Unit,
    onChangeStorage: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (inspection == null) {
                    Text(
                        text = stringResource(R.string.settings_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    ModelRows(
                        inspection = inspection,
                        storage = storage,
                        hasSharedTree = hasSharedTree,
                        onChangeStorage = onChangeStorage,
                    )
                }
                when {
                    verifying -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Text(
                            text = stringResource(R.string.settings_verifying),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    verification != null -> Text(
                        text = verificationText(verification),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.settings_close))
                    }
                    TextButton(onClick = onVerify, enabled = !verifying) {
                        Text(stringResource(R.string.settings_verify))
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelRows(
    inspection: ModelInspection,
    storage: ModelStorageMode?,
    hasSharedTree: Boolean,
    onChangeStorage: () -> Unit,
) {
    SettingRow(
        label = stringResource(R.string.settings_distribution),
        value = when (inspection.distribution) {
            ModelDistribution.BUNDLED -> stringResource(R.string.settings_distribution_bundled)
            ModelDistribution.MANAGED -> stringResource(R.string.settings_distribution_managed)
        },
    )
    when (inspection) {
        is ModelInspection.Installed -> {
            SettingRow(stringResource(R.string.settings_size), formatBytes(inspection.sizeBytes))
            SettingRow(stringResource(R.string.settings_location), inspection.location)
        }
        is ModelInspection.Absent -> SettingRow(stringResource(R.string.settings_size), inspection.reason)
    }
    if (storage != null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingRow(
                stringResource(R.string.settings_storage),
                storageLabel(storage, hasSharedTree),
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onChangeStorage) {
                Text(stringResource(R.string.settings_storage_change))
            }
        }
    }
}

@Composable
private fun storageLabel(storage: ModelStorageMode, hasSharedTree: Boolean): String =
    when (storage) {
        ModelStorageMode.PRIVATE -> stringResource(R.string.storage_private_label)
        ModelStorageMode.SHARED ->
            if (hasSharedTree) stringResource(R.string.storage_shared_label)
            else stringResource(R.string.storage_unset_label)
        ModelStorageMode.UNSET -> stringResource(R.string.storage_unset_label)
    }

@Composable
private fun verificationText(result: ModelVerification): String = when (result) {
    is ModelVerification.Ok -> stringResource(R.string.settings_verify_ok, result.millis)
    is ModelVerification.Mismatch -> stringResource(R.string.settings_verify_mismatch)
    is ModelVerification.Failed -> stringResource(R.string.settings_verify_failed, result.reason)
}

@Composable
private fun SettingRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            overflow = TextOverflow.Ellipsis,
        )
    }
}


/** 239233841 → "228.1 MB"(1024 进制,保留一位小数) */
internal fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = listOf("B", "KB", "MB", "GB")
    var value = bytes.toDouble()
    var unit = 0
    while (value >= 1024 && unit < units.lastIndex) {
        value /= 1024
        unit++
    }
    return if (unit == 0) "$bytes B" else "%.1f %s".format(value, units[unit])
}
