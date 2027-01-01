package com.mizan.bulldm.ui.screens.downloads

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mizan.bulldm.R
import com.mizan.bulldm.core.model.ChecksumResult
import com.mizan.bulldm.core.model.DownloadStatus
import com.mizan.bulldm.core.model.DownloadTask
import com.mizan.bulldm.core.model.DownloadType
import com.mizan.bulldm.core.util.Formatters
import com.mizan.bulldm.ui.components.ActivityRing
import com.mizan.bulldm.ui.components.AnimatedDownloadProgressBar
import com.mizan.bulldm.ui.components.RollingText
import com.mizan.bulldm.ui.components.categoryIconVector
import com.mizan.bulldm.ui.components.rememberFailureShakeOffset
import com.mizan.bulldm.ui.theme.BullHapticEvent
import com.mizan.bulldm.ui.theme.BullMotion
import com.mizan.bulldm.ui.theme.Dimens
import com.mizan.bulldm.ui.theme.LocalReduceMotion
import com.mizan.bulldm.ui.theme.pressScale
import com.mizan.bulldm.ui.theme.rememberBullHaptics
import com.mizan.bulldm.ui.theme.withTabularNumerals

@OptIn(ExperimentalFoundationApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun DownloadListItem(
    item: DownloadItemUi,
    isSelected: Boolean,
    scheduleStartLabel: String,
    onClick: (String) -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onStartNow: (String) -> Unit,
    onRetry: (String) -> Unit,
    onRequestCancel: (DownloadTask) -> Unit,
    onRequestDelete: (DownloadTask) -> Unit,
    onOpen: (DownloadTask) -> Unit,
    onShowInFolder: (DownloadTask) -> Unit,
    onShare: (DownloadTask) -> Unit,
    onCopyLink: (String) -> Unit,
    onRedownload: (DownloadTask) -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val context = LocalContext.current
    val haptics = rememberBullHaptics()
    val reduceMotion = LocalReduceMotion.current
    val task = item.task

    var itemMenuExpanded by rememberSaveable(task.id) { mutableStateOf(false) }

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

    val iconSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedElement(
                sharedContentState = rememberSharedContentState(key = "icon_${task.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
            )
        }
    } else {
        Modifier
    }

    val titleSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "title_${task.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
            )
        }
    } else {
        Modifier
    }

    val progressSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "progress_${task.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
            )
        }
    } else {
        Modifier
    }

    val cardInteractionSource = remember { MutableInteractionSource() }
    Surface(
        color = if (isSelected) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .pressScale(cardInteractionSource)
            .graphicsLayer { translationX = shakeOffset }
            .combinedClickable(
                interactionSource = cardInteractionSource,
                indication = LocalIndication.current,
                onClick = {
                    haptics.perform(BullHapticEvent.Tap)
                    onClick(task.id)
                },
                onLongClick = {
                    haptics.perform(BullHapticEvent.Tap)
                    itemMenuExpanded = true
                },
            )
            .semantics(mergeDescendants = true) {},
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Dimens.Space16, end = Dimens.Space4, top = Dimens.Space12, bottom = Dimens.Space12),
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
                        modifier = iconSharedModifier.size(40.dp),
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
                        modifier = titleSharedModifier,
                    )

                    val isChecksumMismatch = task.status == DownloadStatus.COMPLETED &&
                        task.checksumResult == ChecksumResult.MISMATCH
                    val secondaryText = buildStatusLine(context, item, scheduleStartLabel)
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
                            color = if (task.status == DownloadStatus.FAILED || isChecksumMismatch) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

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
                    val actionInteractionSource = remember(status) { MutableInteractionSource() }
                    when (status) {
                        DownloadStatus.QUEUED,
                        DownloadStatus.CONNECTING,
                        DownloadStatus.DOWNLOADING,
                        DownloadStatus.WAITING_NETWORK,
                        DownloadStatus.WAITING_WIFI,
                        -> {
                            IconButton(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onPause(task.id)
                                },
                                interactionSource = actionInteractionSource,
                                modifier = Modifier.pressScale(actionInteractionSource),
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
                                    haptics.perform(BullHapticEvent.Tap)
                                    onResume(task.id)
                                },
                                interactionSource = actionInteractionSource,
                                modifier = Modifier.pressScale(actionInteractionSource),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.cd_resume),
                                )
                            }
                        }
                        DownloadStatus.SCHEDULED -> {
                            IconButton(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onStartNow(task.id)
                                },
                                interactionSource = actionInteractionSource,
                                modifier = Modifier.pressScale(actionInteractionSource),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.action_start_now),
                                )
                            }
                        }
                        DownloadStatus.FAILED -> {
                            IconButton(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onRetry(task.id)
                                },
                                interactionSource = actionInteractionSource,
                                modifier = Modifier.pressScale(actionInteractionSource),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.cd_retry),
                                )
                            }
                        }
                        DownloadStatus.COMPLETED -> {
                            IconButton(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onOpen(task)
                                },
                                interactionSource = actionInteractionSource,
                                modifier = Modifier.pressScale(actionInteractionSource),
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

                Box {
                    val moreInteractionSource = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            haptics.perform(BullHapticEvent.Tap)
                            itemMenuExpanded = true
                        },
                        interactionSource = moreInteractionSource,
                        modifier = Modifier.pressScale(moreInteractionSource),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.cd_more_options),
                        )
                    }

                    DropdownMenu(
                        expanded = itemMenuExpanded,
                        onDismissRequest = { itemMenuExpanded = false },
                    ) {
                        when (task.status) {
                            DownloadStatus.QUEUED,
                            DownloadStatus.CONNECTING,
                            DownloadStatus.DOWNLOADING,
                            DownloadStatus.WAITING_NETWORK,
                            DownloadStatus.WAITING_WIFI,
                            -> {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_pause)) },
                                    onClick = {
                                        itemMenuExpanded = false
                                        onPause(task.id)
                                    },
                                )
                            }
                            DownloadStatus.PAUSED -> {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_resume)) },
                                    onClick = {
                                        itemMenuExpanded = false
                                        onResume(task.id)
                                    },
                                )
                            }
                            DownloadStatus.SCHEDULED -> {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_start_now)) },
                                    onClick = {
                                        itemMenuExpanded = false
                                        onStartNow(task.id)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_pause)) },
                                    onClick = {
                                        itemMenuExpanded = false
                                        onPause(task.id)
                                    },
                                )
                            }
                            DownloadStatus.FAILED -> {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_retry)) },
                                    onClick = {
                                        itemMenuExpanded = false
                                        onRetry(task.id)
                                    },
                                )
                            }
                            else -> Unit
                        }

                        if (task.status == DownloadStatus.COMPLETED) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_open)) },
                                onClick = {
                                    itemMenuExpanded = false
                                    onOpen(task)
                                },
                            )
                            if (item.fileExists) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_show_in_folder)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = ImageVector.vectorResource(R.drawable.ic_folder),
                                            contentDescription = stringResource(R.string.cd_show_in_folder),
                                        )
                                    },
                                    onClick = {
                                        itemMenuExpanded = false
                                        onShowInFolder(task)
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_share)) },
                                onClick = {
                                    itemMenuExpanded = false
                                    onShare(task)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_delete)) },
                                onClick = {
                                    itemMenuExpanded = false
                                    onRequestDelete(task)
                                },
                            )
                        } else if (task.status != DownloadStatus.PROCESSING) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_cancel)) },
                                onClick = {
                                    itemMenuExpanded = false
                                    onRequestCancel(task)
                                },
                            )
                        }

                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_copy_link)) },
                            onClick = {
                                itemMenuExpanded = false
                                onCopyLink(task.url)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_redownload)) },
                            onClick = {
                                itemMenuExpanded = false
                                onRedownload(task)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_details)) },
                            onClick = {
                                itemMenuExpanded = false
                                onClick(task.id)
                            },
                        )
                    }
                }
            }

            if (isActiveProgress) {
                Spacer(modifier = Modifier.height(Dimens.Space8))
                val hlsTotal = item.liveProgress?.hlsTotalSegments?.takeIf { it > 0 }
                    ?: task.hlsTotalSegments
                val hlsDone = item.liveProgress?.hlsDoneSegments ?: task.hlsDoneSegments
                val progressFraction = if ((task.type == DownloadType.HLS || task.type == DownloadType.DASH) && hlsTotal > 0) {
                    (hlsDone.toFloat() / hlsTotal.toFloat()).coerceIn(0f, 1f)
                } else if (item.totalBytes > 0L) {
                    (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f)
                } else {
                    null
                }
                AnimatedDownloadProgressBar(
                    progress = progressFraction,
                    accentColor = statusColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = progressSharedModifier.padding(end = Dimens.Space12),
                )
            }
        }
    }
}

private fun buildStatusLine(
    context: android.content.Context,
    item: DownloadItemUi,
    scheduleStartLabel: String,
): String {
    val task = item.task
    val done = Formatters.formatBytes(item.downloadedBytes)
    val total = if (item.totalBytes > 0L) Formatters.formatBytes(item.totalBytes) else null

    return when (task.status) {
        DownloadStatus.QUEUED -> context.getString(R.string.status_queued)
        DownloadStatus.SCHEDULED -> context.getString(R.string.status_scheduled_time, scheduleStartLabel)
        DownloadStatus.CONNECTING -> context.getString(R.string.status_connecting)
        DownloadStatus.DOWNLOADING -> {
            val speed = Formatters.formatSpeed(item.speedBytesPerSec)
            val hlsTotal = item.liveProgress?.hlsTotalSegments?.takeIf { it > 0 }
                ?: task.hlsTotalSegments
            val hlsDone = item.liveProgress?.hlsDoneSegments ?: task.hlsDoneSegments
            if ((task.type == DownloadType.HLS || task.type == DownloadType.DASH) && hlsTotal > 0) {
                val segText = context.getString(R.string.hls_segments_progress, hlsDone, hlsTotal)
                "$segText · $done · $speed"
            } else if (total != null) {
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
            val hlsTotal = item.liveProgress?.hlsTotalSegments?.takeIf { it > 0 }
                ?: task.hlsTotalSegments
            val hlsDone = item.liveProgress?.hlsDoneSegments ?: task.hlsDoneSegments
            if ((task.type == DownloadType.HLS || task.type == DownloadType.DASH) && hlsTotal > 0) {
                val segText = context.getString(R.string.hls_segments_progress, hlsDone, hlsTotal)
                "${context.getString(R.string.status_paused_unknown, done)} · $segText"
            } else if (total != null) {
                context.getString(R.string.status_paused_known, done, total)
            } else {
                context.getString(R.string.status_paused_unknown, done)
            }
        }
        DownloadStatus.WAITING_NETWORK -> context.getString(R.string.status_waiting_network)
        DownloadStatus.WAITING_WIFI -> context.getString(R.string.status_waiting_wifi)
        DownloadStatus.PROCESSING -> context.getString(R.string.status_processing)
        DownloadStatus.COMPLETED -> {
            if (task.checksumResult == ChecksumResult.MISMATCH) {
                context.getString(R.string.checksum_mismatch_warning)
            } else {
                val size = Formatters.formatBytes(item.totalBytes.coerceAtLeast(item.downloadedBytes))
                val date = Formatters.formatDate(context, task.completedAt ?: task.createdAt)
                context.getString(R.string.status_completed, size, date)
            }
        }
        DownloadStatus.FAILED -> {
            task.errorMessage ?: context.getString(R.string.status_failed_fallback)
        }
    }
}
