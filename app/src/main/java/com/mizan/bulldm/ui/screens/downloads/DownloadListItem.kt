package com.mizan.bulldm.ui.screens.downloads

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mizan.bulldm.R
import com.mizan.bulldm.core.model.DownloadStatus
import com.mizan.bulldm.core.model.DownloadTask
import com.mizan.bulldm.core.util.Formatters
import com.mizan.bulldm.ui.components.ActivityRing
import com.mizan.bulldm.ui.components.AnimatedDownloadProgressBar
import com.mizan.bulldm.ui.components.RollingText
import com.mizan.bulldm.ui.components.categoryIconVector
import com.mizan.bulldm.ui.components.rememberFailureShakeOffset
import com.mizan.bulldm.ui.theme.BullMotion
import com.mizan.bulldm.ui.theme.Dimens
import com.mizan.bulldm.ui.theme.LocalReduceMotion
import com.mizan.bulldm.ui.theme.withTabularNumerals

@Composable
fun DownloadListItem(
    item: DownloadItemUi,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onRetry: (String) -> Unit,
    onOpen: (DownloadTask) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current
    val task = item.task

    val isDownloading = task.status == DownloadStatus.DOWNLOADING ||
        task.status == DownloadStatus.CONNECTING
    val isActiveProgress = task.status == DownloadStatus.QUEUED ||
        task.status == DownloadStatus.CONNECTING ||
        task.status == DownloadStatus.DOWNLOADING ||
        task.status == DownloadStatus.PAUSED ||
        task.status == DownloadStatus.WAITING_NETWORK ||
        task.status == DownloadStatus.WAITING_WIFI ||
        task.status == DownloadStatus.PROCESSING

    val statusColor = when (task.status) {
        DownloadStatus.DOWNLOADING, DownloadStatus.CONNECTING -> MaterialTheme.colorScheme.primary
        DownloadStatus.COMPLETED -> MaterialTheme.colorScheme.tertiary
        DownloadStatus.FAILED -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val shakeOffset = rememberFailureShakeOffset(task.status == DownloadStatus.FAILED)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = shakeOffset }
            .semantics(mergeDescendants = true) {},
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.Space16, vertical = Dimens.Space12),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ActivityRing(
                    isActive = isDownloading,
                    color = statusColor,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = statusColor.copy(alpha = 0.14f),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = categoryIconVector(task.category),
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(Dimens.Space12))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
                ) {
                    Text(
                        text = task.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.MiddleEllipsis,
                    )

                    val secondaryText = buildStatusLine(context, item)
                    if (isDownloading) {
                        RollingText(
                            text = secondaryText,
                            style = MaterialTheme.typography.bodySmall,
                            color = statusColor,
                        )
                    } else {
                        Text(
                            text = secondaryText,
                            style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                            color = if (task.status == DownloadStatus.FAILED) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(Dimens.Space8))

                AnimatedContent(
                    targetState = task.status,
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(BullMotion.feedbackTween()) togetherWith
                                fadeOut(BullMotion.feedbackTween())
                        } else {
                            (fadeIn(BullMotion.feedbackTween()) + scaleIn(initialScale = 0.85f)) togetherWith
                                (fadeOut(BullMotion.feedbackTween()) + scaleOut(targetScale = 0.85f))
                        }
                    },
                    label = "trailing_action_${task.id}",
                ) { status ->
                    when (status) {
                        DownloadStatus.QUEUED,
                        DownloadStatus.CONNECTING,
                        DownloadStatus.DOWNLOADING,
                        DownloadStatus.WAITING_NETWORK,
                        DownloadStatus.WAITING_WIFI,
                        -> {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onPause(task.id)
                                },
                            ) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.ic_pause),
                                    contentDescription = stringResource(R.string.cd_pause),
                                )
                            }
                        }
                        DownloadStatus.PAUSED -> {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onResume(task.id)
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.cd_resume),
                                )
                            }
                        }
                        DownloadStatus.FAILED -> {
                            IconButton(
                                onClick = { onRetry(task.id) },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.cd_retry),
                                )
                            }
                        }
                        DownloadStatus.COMPLETED -> {
                            IconButton(
                                onClick = { onOpen(task) },
                            ) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.ic_open_in_new),
                                    contentDescription = stringResource(R.string.cd_open_file),
                                )
                            }
                        }
                        DownloadStatus.PROCESSING -> {
                            Spacer(modifier = Modifier.size(Dimens.MinTouchTarget))
                        }
                    }
                }
            }

            if (isActiveProgress) {
                Spacer(modifier = Modifier.height(Dimens.Space8))
                val progressFraction = if (item.totalBytes > 0L) {
                    (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f)
                } else {
                    null
                }
                AnimatedDownloadProgressBar(
                    progress = progressFraction,
                    accentColor = statusColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            }
        }
    }
}

private fun buildStatusLine(
    context: android.content.Context,
    item: DownloadItemUi,
): String {
    val task = item.task
    val done = Formatters.formatBytes(item.downloadedBytes)
    val total = if (item.totalBytes > 0L) Formatters.formatBytes(item.totalBytes) else null

    return when (task.status) {
        DownloadStatus.QUEUED -> context.getString(R.string.status_queued)
        DownloadStatus.CONNECTING -> context.getString(R.string.status_connecting)
        DownloadStatus.DOWNLOADING -> {
            val speed = Formatters.formatSpeed(item.speedBytesPerSec)
            if (total != null) {
                val eta = Formatters.formatEta(
                    context,
                    (item.totalBytes - item.downloadedBytes).coerceAtLeast(0L),
                    item.speedBytesPerSec,
                )
                context.getString(R.string.status_downloading_known, done, total, speed, eta)
            } else {
                context.getString(R.string.status_downloading_unknown, done, speed)
            }
        }
        DownloadStatus.PAUSED -> {
            if (total != null) {
                context.getString(R.string.status_paused_known, done, total)
            } else {
                context.getString(R.string.status_paused_unknown, done)
            }
        }
        DownloadStatus.WAITING_NETWORK -> context.getString(R.string.status_waiting_network)
        DownloadStatus.WAITING_WIFI -> context.getString(R.string.status_waiting_wifi)
        DownloadStatus.PROCESSING -> context.getString(R.string.status_processing)
        DownloadStatus.COMPLETED -> {
            val size = Formatters.formatBytes(item.totalBytes.coerceAtLeast(item.downloadedBytes))
            val date = Formatters.formatDate(context, task.completedAt ?: task.createdAt)
            context.getString(R.string.status_completed, size, date)
        }
        DownloadStatus.FAILED -> {
            task.errorMessage ?: context.getString(R.string.status_failed_fallback)
        }
    }
}
