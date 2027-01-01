package com.mizan.bulldm.ui.screens.downloads

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.mizan.bulldm.ui.theme.LocalAnimationMode
import com.mizan.bulldm.ui.theme.LocalReduceMotion
import com.mizan.bulldm.ui.theme.pressScale
import com.mizan.bulldm.ui.theme.rememberBullHaptics
import com.mizan.bulldm.ui.theme.withTabularNumerals
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    val animationMode = LocalAnimationMode.current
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

    val targetStatusColor = when (task.status) {
        DownloadStatus.DOWNLOADING, DownloadStatus.CONNECTING -> MaterialTheme.colorScheme.primary
        DownloadStatus.COMPLETED -> MaterialTheme.colorScheme.tertiary
        DownloadStatus.FAILED -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusColor by animateColorAsState(
        targetValue = targetStatusColor,
        animationSpec = if (reduceMotion) {
            BullMotion.reducedFadeTween(animationMode)
        } else {
            BullMotion.containerTween(220)
        },
        label = "status_color_${task.id}",
    )

    var previousStatus by remember { mutableStateOf(task.status) }
    var hasPlayedCompletion by rememberSaveable(task.id) { mutableStateOf(false) }
    var showCompletionMoment by remember { mutableStateOf(false) }
    var hasPlayedFailure by rememberSaveable(task.id) { mutableStateOf(false) }
    val completionPulse = remember { Animatable(1f) }
    val checkDrawProgress = remember { Animatable(0f) }
    val failureTintAlpha = remember { Animatable(0f) }

    LaunchedEffect(task.status) {
        if (previousStatus != DownloadStatus.COMPLETED &&
            task.status == DownloadStatus.COMPLETED &&
            !hasPlayedCompletion
        ) {
            hasPlayedCompletion = true
            showCompletionMoment = true
            haptics.perform(BullHapticEvent.Success)
            if (reduceMotion) {
                checkDrawProgress.snapTo(1f)
                delay(600L)
            } else {
                launch {
                    checkDrawProgress.snapTo(0f)
                    checkDrawProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(260, easing = BullMotion.EmphasizedEaseOut),
                    )
                }
                completionPulse.animateTo(1.025f, BullMotion.gentleSpring())
                completionPulse.animateTo(1f, BullMotion.gentleSpring())
                delay(800L)
            }
            showCompletionMoment = false
        } else if (previousStatus != DownloadStatus.FAILED &&
            task.status == DownloadStatus.FAILED &&
            !hasPlayedFailure
        ) {
            hasPlayedFailure = true
            haptics.perform(BullHapticEvent.Warning)
            if (!reduceMotion) {
                failureTintAlpha.snapTo(0.35f)
                failureTintAlpha.animateTo(0f, tween(BullMotion.DurationLongMs))
            }
        }
        previousStatus = task.status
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

    val canSwipeToggle = task.status != DownloadStatus.COMPLETED &&
        task.status != DownloadStatus.PROCESSING
    val dismissState = rememberSwipeToDismissBoxState()

    LaunchedEffect(dismissState.currentValue) {
        when (dismissState.currentValue) {
            SwipeToDismissBoxValue.StartToEnd -> {
                when (task.status) {
                    DownloadStatus.QUEUED,
                    DownloadStatus.CONNECTING,
                    DownloadStatus.DOWNLOADING,
                    DownloadStatus.WAITING_NETWORK,
                    DownloadStatus.WAITING_WIFI,
                    -> onPause(task.id)
                    DownloadStatus.PAUSED -> onResume(task.id)
                    DownloadStatus.SCHEDULED -> onStartNow(task.id)
                    DownloadStatus.FAILED -> onRetry(task.id)
                    else -> Unit
                }
                dismissState.reset()
            }
            SwipeToDismissBoxValue.EndToStart -> {
                onRequestDelete(task)
                dismissState.reset()
            }
            SwipeToDismissBoxValue.Settled -> Unit
        }
    }

    LaunchedEffect(dismissState.targetValue) {
        if (dismissState.targetValue != SwipeToDismissBoxValue.Settled) {
            haptics.perform(BullHapticEvent.SwipeThreshold)
        }
    }

    val cardInteractionSource = remember { MutableInteractionSource() }
    val failureTintColor = MaterialTheme.colorScheme.errorContainer

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium),
        enableDismissFromStartToEnd = canSwipeToggle,
        enableDismissFromEndToStart = true,
        gesturesEnabled = !isSelected,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val isStartToEnd = direction == SwipeToDismissBoxValue.StartToEnd
            val bgColor = if (isStartToEnd) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.errorContainer
            }
            val fgColor = if (isStartToEnd) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onErrorContainer
            }
            val swipeScale = if (reduceMotion) {
                1f
            } else {
                0.75f + 0.25f * dismissState.progress.coerceIn(0f, 1f)
            }
            val (swipeIcon, swipeLabelRes) = when {
                !isStartToEnd -> Icons.Rounded.Delete to R.string.action_delete
                task.status == DownloadStatus.PAUSED -> Icons.Rounded.PlayArrow to R.string.action_resume
                task.status == DownloadStatus.SCHEDULED -> Icons.Rounded.PlayArrow to R.string.action_start_now
                task.status == DownloadStatus.FAILED -> Icons.Rounded.Refresh to R.string.action_retry
                else -> ImageVector.vectorResource(R.drawable.ic_pause) to R.string.action_pause
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgColor)
                    .padding(horizontal = Dimens.Space24),
                contentAlignment = if (isStartToEnd) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                Row(
                    modifier = Modifier.graphicsLayer {
                        scaleX = swipeScale
                        scaleY = swipeScale
                    },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
                ) {
                    if (!isStartToEnd) {
                        Text(
                            text = stringResource(swipeLabelRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = fgColor,
                        )
                    }
                    Icon(
                        imageVector = swipeIcon,
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(20.dp),
                    )
                    if (isStartToEnd) {
                        Text(
                            text = stringResource(swipeLabelRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = fgColor,
                        )
                    }
                }
            }
        },
    ) {
        Surface(
            color = if (isSelected) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .pressScale(cardInteractionSource)
                .graphicsLayer {
                    translationX = shakeOffset
                    scaleX = completionPulse.value
                    scaleY = completionPulse.value
                }
                .drawBehind {
                    val alpha = failureTintAlpha.value
                    if (alpha > 0f) {
                        drawRect(color = failureTintColor.copy(alpha = alpha))
                    }
                }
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

            if (showCompletionMoment) {
                Spacer(modifier = Modifier.height(Dimens.Space8))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = Dimens.Space12),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
                ) {
                    AnimatedDownloadProgressBar(
                        progress = 1f,
                        accentColor = statusColor,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = progressSharedModifier.weight(1f),
                    )
                    CompletionCheckMark(
                        progress = checkDrawProgress.value,
                        color = statusColor,
                    )
                }
            } else if (isActiveProgress) {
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
}

@Composable
private fun CompletionCheckMark(
    progress: Float,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(16.dp)) {
        val fullPath = Path().apply {
            moveTo(size.width * 0.18f, size.height * 0.52f)
            lineTo(size.width * 0.42f, size.height * 0.76f)
            lineTo(size.width * 0.84f, size.height * 0.26f)
        }
        val measure = PathMeasure().apply { setPath(fullPath, false) }
        val drawnPath = Path()
        measure.getSegment(0f, measure.length * progress.coerceIn(0f, 1f), drawnPath, true)
        drawPath(
            path = drawnPath,
            color = color,
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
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
