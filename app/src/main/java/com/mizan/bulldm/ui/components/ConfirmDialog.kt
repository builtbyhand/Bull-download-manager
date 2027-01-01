package com.mizan.bulldm.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.mizan.bulldm.R
import com.mizan.bulldm.ui.theme.BullHapticEvent
import com.mizan.bulldm.ui.theme.Dimens
import com.mizan.bulldm.ui.theme.pressScale
import com.mizan.bulldm.ui.theme.rememberBullHaptics

@Composable
fun CancelDownloadDialog(
    fileName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBullHaptics()
    BullAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_cancel_title)) },
        text = {
            Column {
                Text(
                    text = fileName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(Dimens.Space8))
                Text(
                    text = stringResource(R.string.dialog_cancel_message),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        confirmButton = {
            val confirmSource = remember { MutableInteractionSource() }
            Button(
                onClick = {
                    haptics.perform(BullHapticEvent.Tap)
                    onConfirm()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                interactionSource = confirmSource,
                modifier = Modifier.pressScale(confirmSource),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        dismissButton = {
            val dismissSource = remember { MutableInteractionSource() }
            TextButton(
                onClick = {
                    haptics.perform(BullHapticEvent.Tap)
                    onDismiss()
                },
                interactionSource = dismissSource,
                modifier = Modifier.pressScale(dismissSource),
            ) {
                Text(stringResource(R.string.action_resume))
            }
        },
    )
}

@Composable
fun DeleteDownloadDialog(
    fileName: String,
    onConfirm: (deleteFile: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBullHaptics()
    var deleteFile by rememberSaveable { mutableStateOf(false) }

    BullAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_delete_title)) },
        text = {
            Column {
                Text(
                    text = fileName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(Dimens.Space12))
                val rowSource = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(rowSource)
                        .clickable(
                            interactionSource = rowSource,
                            indication = LocalIndication.current,
                        ) {
                            val next = !deleteFile
                            deleteFile = next
                            haptics.performToggle(next)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = deleteFile,
                        onCheckedChange = {
                            deleteFile = it
                            haptics.performToggle(it)
                        },
                    )
                    Spacer(modifier = Modifier.width(Dimens.Space8))
                    Text(
                        text = stringResource(R.string.dialog_delete_file_checkbox),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            val confirmSource = remember { MutableInteractionSource() }
            Button(
                onClick = {
                    haptics.perform(BullHapticEvent.Tap)
                    onConfirm(deleteFile)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                interactionSource = confirmSource,
                modifier = Modifier.pressScale(confirmSource),
            ) {
                Text(stringResource(R.string.action_delete))
            }
        },
        dismissButton = {
            val dismissSource = remember { MutableInteractionSource() }
            TextButton(
                onClick = {
                    haptics.perform(BullHapticEvent.Tap)
                    onDismiss()
                },
                interactionSource = dismissSource,
                modifier = Modifier.pressScale(dismissSource),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
fun ClearCompletedDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBullHaptics()
    BullAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_clear_completed_title)) },
        text = {
            Text(
                text = stringResource(R.string.dialog_clear_completed_message),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            val confirmSource = remember { MutableInteractionSource() }
            Button(
                onClick = {
                    haptics.perform(BullHapticEvent.Tap)
                    onConfirm()
                },
                interactionSource = confirmSource,
                modifier = Modifier.pressScale(confirmSource),
            ) {
                Text(stringResource(R.string.dialog_confirm_clear))
            }
        },
        dismissButton = {
            val dismissSource = remember { MutableInteractionSource() }
            TextButton(
                onClick = {
                    haptics.perform(BullHapticEvent.Tap)
                    onDismiss()
                },
                interactionSource = dismissSource,
                modifier = Modifier.pressScale(dismissSource),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
