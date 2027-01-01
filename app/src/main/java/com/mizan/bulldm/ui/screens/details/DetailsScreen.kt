package com.mizan.bulldm.ui.screens.details

import android.content.ActivityNotFoundException
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mizan.bulldm.R
import com.mizan.bulldm.core.model.ChecksumResult
import com.mizan.bulldm.core.model.ChecksumType
import com.mizan.bulldm.core.model.DestinationType
import com.mizan.bulldm.core.model.DownloadStatus
import com.mizan.bulldm.core.model.DownloadTask
import com.mizan.bulldm.core.model.DownloadType
import com.mizan.bulldm.core.model.Segment
import com.mizan.bulldm.core.util.Formatters
import com.mizan.bulldm.ui.components.AnimatedDownloadProgressBar
import com.mizan.bulldm.ui.components.CancelDownloadDialog
import com.mizan.bulldm.ui.components.DeleteDownloadDialog
import com.mizan.bulldm.ui.components.RollingText
import com.mizan.bulldm.ui.components.StatusChip
import com.mizan.bulldm.ui.components.categoryIconVector
import com.mizan.bulldm.ui.theme.BullHapticEvent
import com.mizan.bulldm.ui.theme.BullMotion
import com.mizan.bulldm.ui.theme.Dimens
import com.mizan.bulldm.ui.theme.LocalAnimationMode
import com.mizan.bulldm.ui.theme.LocalReduceMotion
import com.mizan.bulldm.ui.theme.pressScale
import com.mizan.bulldm.ui.theme.rememberBullHaptics
import com.mizan.bulldm.ui.theme.withTabularNumerals
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun DetailsScreen(
    downloadId: String,
    showBackButton: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    viewModel: DetailsViewModel = hiltViewModel(),
) {
    LaunchedEffect(downloadId) {
        viewModel.setDownloadId(downloadId)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val noAppError = stringResource(R.string.error_no_app_to_open)

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is DetailsEvent.ShowSnackbar -> snackbarHostState.showSnackbar(event.message)
                is DetailsEvent.LaunchIntent -> {
                    try {
                        context.startActivity(event.intent)
                    } catch (_: ActivityNotFoundException) {
                        snackbarHostState.showSnackbar(noAppError)
                    }
                }
                is DetailsEvent.LaunchIntents -> {
                    var launched = false
                    for (intent in event.intents) {
                        try {
                            context.startActivity(intent)
                            launched = true
                            break
                        } catch (_: ActivityNotFoundException) {
                            // Try fallback intent.
                        }
                    }
                    if (!launched) {
                        snackbarHostState.showSnackbar(event.notFoundMessage)
                    }
                }
                DetailsEvent.Deleted -> onBack()
            }
        }
    }

    DetailsScreenContent(
        uiState = uiState,
        speedHistoryFlow = viewModel.speedHistory,
        showBackButton = showBackButton,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onPause = viewModel::onPause,
        onResume = viewModel::onResume,
        onStartNow = viewModel::onStartNow,
        onRetry = viewModel::onRetry,
        onCancel = viewModel::onCancel,
        onDelete = viewModel::onDelete,
        onOpen = viewModel::onOpen,
        onShowInFolder = viewModel::onShowInFolder,
        onShare = viewModel::onShare,
        onCopyUrl = viewModel::onCopyUrl,
        onCopyValue = viewModel::onCopyValue,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun DetailsScreenContent(
    uiState: DetailsUiState,
    showBackButton: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onStartNow: (String) -> Unit,
    onRetry: (String) -> Unit,
    onCancel: (String) -> Unit,
    onDelete: (String, Boolean) -> Unit,
    onOpen: (DownloadTask) -> Unit,
    onShowInFolder: (DownloadTask) -> Unit,
    onShare: (DownloadTask) -> Unit,
    onCopyUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
    speedHistoryFlow: StateFlow<List<Long>> = remember { MutableStateFlow(emptyList()) },
    onCopyValue: (String) -> Unit = onCopyUrl,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val haptics = rememberBullHaptics()
    val reduceMotion = LocalReduceMotion.current
    val animationMode = LocalAnimationMode.current
    var showCancelDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.details_title)) },
                navigationIcon = {
                    if (showBackButton) {
                        val backSource = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = {
                                haptics.perform(BullHapticEvent.Tap)
                                onBack()
                            },
                            interactionSource = backSource,
                            modifier = Modifier.pressScale(backSource),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_navigate_up),
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            val task = uiState.task
            if (task != null && task.status != DownloadStatus.PROCESSING) {
                DetailsBottomActionBar(
                    task = task,
                    reduceMotion = reduceMotion,
                    animationMode = animationMode,
                    onPause = { onPause(task.id) },
                    onResume = { onResume(task.id) },
                    onStartNow = { onStartNow(task.id) },
                    onRetry = { onRetry(task.id) },
                    onRequestCancel = { showCancelDialog = true },
                    onRequestDelete = { showDeleteDialog = true },
                    onOpen = { onOpen(task) },
                    onShare = { onShare(task) },
                    onCopyUrl = { onCopyUrl(task.url) },
                )
            }
        },
    ) { innerPadding ->
        val task = uiState.task
        if (task == null) {
            if (!uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.details_not_found),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return@Scaffold
        }

        val statusColor = when (task.status) {
            DownloadStatus.DOWNLOADING, DownloadStatus.CONNECTING -> MaterialTheme.colorScheme.primary
            DownloadStatus.COMPLETED -> MaterialTheme.colorScheme.tertiary
            DownloadStatus.FAILED -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }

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

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = Dimens.MaxContentWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(Dimens.Space16),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
            ) {
                DetailsSectionHeading(text = stringResource(R.string.details_section_progress))

                DetailsAnimatedHeader(
                    task = task,
                    uiState = uiState,
                    statusColor = statusColor,
                    iconModifier = iconSharedModifier,
                    titleModifier = titleSharedModifier,
                    progressModifier = progressSharedModifier,
                )

                SpeedSparklineCard(
                    speedHistoryFlow = speedHistoryFlow,
                    isTorrent = task.type == DownloadType.TORRENT,
                    isActive = task.status == DownloadStatus.DOWNLOADING || task.status == DownloadStatus.CONNECTING,
                    accentColor = statusColor,
                )

                if (task.checksumResult == ChecksumResult.MISMATCH) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(Dimens.Space16),
                            verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
                        ) {
                            Text(
                                text = stringResource(R.string.checksum_mismatch_warning),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                text = "${task.checksumType.name}: ${task.checksumExpected.orEmpty()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }

                if (task.type == DownloadType.HLS &&
                    task.status == DownloadStatus.COMPLETED &&
                    task.fileName.endsWith(".ts", ignoreCase = true)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.hls_remux_fallback_note),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(Dimens.Space16),
                        )
                    }
                }

                if (task.errorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(Dimens.Space16),
                            verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
                        ) {
                            Text(
                                text = stringResource(R.string.details_error_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                text = task.errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }

                if (task.type == DownloadType.TORRENT) {
                    val torrentFiles = uiState.liveProgress?.torrentFiles.orEmpty()
                    var torrentSectionVisible by remember(task.id) { mutableStateOf(reduceMotion) }
                    LaunchedEffect(task.id, reduceMotion) {
                        if (!reduceMotion) torrentSectionVisible = true
                    }
                    AnimatedVisibility(
                        visible = torrentSectionVisible,
                        enter = if (reduceMotion) {
                            fadeIn(BullMotion.reducedFadeTween(animationMode))
                        } else {
                            fadeIn(BullMotion.containerTween(BullMotion.DurationPanelEnterMs)) + expandVertically()
                        },
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(Dimens.Space16),
                                verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
                                    Text(
                                        text = stringResource(R.string.details_peers_seeds),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    RollingText(
                                        text = stringResource(
                                            R.string.details_peers_seeds_value,
                                            uiState.liveProgress?.peers ?: 0,
                                            uiState.liveProgress?.seeds ?: 0,
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                if (torrentFiles.isNotEmpty()) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Text(
                                        text = stringResource(R.string.details_torrent_files),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    torrentFiles.forEach { file ->
                                        val fraction = if (file.size > 0L) {
                                            (file.downloadedBytes.toFloat() / file.size.toFloat()).coerceIn(0f, 1f)
                                        } else {
                                            0f
                                        }
                                        val animatedFraction by animateFloatAsState(
                                            targetValue = fraction,
                                            animationSpec = BullMotion.defaultSpring(),
                                            label = "torrentFileProgress",
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = file.path,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.MiddleEllipsis,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(end = Dimens.Space8),
                                                )
                                                RollingText(
                                                    text = "${Formatters.formatBytes(file.downloadedBytes)} / ${Formatters.formatBytes(file.size)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            LinearProgressIndicator(
                                                progress = { animatedFraction },
                                                modifier = Modifier.fillMaxWidth(),
                                                color = statusColor,
                                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    var segmentSectionVisible by remember(task.id) { mutableStateOf(reduceMotion) }
                    LaunchedEffect(task.id, reduceMotion) {
                        if (!reduceMotion) segmentSectionVisible = true
                    }
                    AnimatedVisibility(
                        visible = segmentSectionVisible,
                        enter = if (reduceMotion) {
                            fadeIn(BullMotion.reducedFadeTween(animationMode))
                        } else {
                            fadeIn(BullMotion.containerTween(BullMotion.DurationPanelEnterMs)) + expandVertically()
                        },
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(Dimens.Space16),
                                verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
                            ) {
                                Text(
                                    text = stringResource(R.string.details_segments_label),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                SegmentMapBar(
                                    segments = uiState.segments,
                                    liveSegmentProgress = uiState.liveProgress?.segmentProgress,
                                    downloadedBytes = uiState.downloadedBytes,
                                    totalBytes = uiState.totalBytes,
                                    accentColor = statusColor,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                )
                            }
                        }
                    }
                }

                // File section
                val context = LocalContext.current
                val savedPath = when (task.destinationType) {
                    DestinationType.MEDIASTORE -> stringResource(
                        R.string.details_saved_public,
                        task.fileName,
                    )
                    DestinationType.LEGACY_FILE,
                    DestinationType.SAF_TREE,
                    -> task.destinationUri ?: stringResource(
                        R.string.details_saved_public,
                        task.fileName,
                    )
                }
                DetailsSectionHeading(text = stringResource(R.string.details_section_file))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(Dimens.Space16),
                        verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
                    ) {
                        CopyableDetailRow(
                            label = stringResource(R.string.details_saved_to),
                            value = savedPath,
                            onCopy = { onCopyValue(savedPath) },
                            trailingExtra = if (task.status == DownloadStatus.COMPLETED && uiState.fileExists) {
                                {
                                    val folderSource = remember { MutableInteractionSource() }
                                    IconButton(
                                        onClick = {
                                            haptics.perform(BullHapticEvent.Tap)
                                            onShowInFolder(task)
                                        },
                                        interactionSource = folderSource,
                                        modifier = Modifier.pressScale(folderSource),
                                    ) {
                                        Icon(
                                            imageVector = ImageVector.vectorResource(R.drawable.ic_folder),
                                            contentDescription = stringResource(R.string.cd_show_in_folder),
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        DetailInfoRow(
                            label = stringResource(R.string.details_created_at),
                            value = Formatters.formatDate(context, task.createdAt),
                        )
                        if (task.completedAt != null) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            DetailInfoRow(
                                label = stringResource(R.string.details_completed_at),
                                value = Formatters.formatDate(context, task.completedAt),
                            )
                        }
                    }
                }

                // Source section
                DetailsSectionHeading(text = stringResource(R.string.details_section_source))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(Dimens.Space16),
                        verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
                    ) {
                        CopyableDetailRow(
                            label = stringResource(R.string.details_original_url),
                            value = task.url,
                            onCopy = { onCopyValue(task.url) },
                        )
                        if (!task.finalUrl.isNullOrBlank() && task.finalUrl != task.url) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            CopyableDetailRow(
                                label = stringResource(R.string.details_final_url),
                                value = task.finalUrl,
                                onCopy = { onCopyValue(task.finalUrl) },
                            )
                        }
                    }
                }

                // Connection section
                DetailsSectionHeading(text = stringResource(R.string.details_section_connection))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(Dimens.Space16),
                        verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
                    ) {
                        DetailInfoRow(
                            label = stringResource(R.string.details_resume_support),
                            value = if (task.supportsRanges) {
                                stringResource(R.string.add_can_resume)
                            } else {
                                stringResource(R.string.details_resume_unsupported)
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        DetailInfoRow(
                            label = stringResource(R.string.details_connections_label),
                            value = stringResource(R.string.details_connections_count, task.connections),
                        )
                        uiState.hostLimitConnections?.let { limitedCount ->
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = pluralStringResource(
                                    R.plurals.details_connections_limited,
                                    limitedCount,
                                    limitedCount,
                                ),
                                style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Checksum section
                DetailsSectionHeading(text = stringResource(R.string.details_section_checksum))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(Dimens.Space16),
                        verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
                    ) {
                        val checksumValue = if (task.checksumType == ChecksumType.NONE) {
                            stringResource(R.string.details_checksum_none)
                        } else {
                            val resultText = when (task.checksumResult) {
                                ChecksumResult.NOT_CHECKED -> ""
                                ChecksumResult.MATCH -> " (${stringResource(R.string.details_checksum_match)})"
                                ChecksumResult.MISMATCH -> " (${stringResource(R.string.details_checksum_mismatch)})"
                            }
                            "${task.checksumType.name}: ${task.checksumExpected.orEmpty()}$resultText"
                        }
                        if (task.checksumType != ChecksumType.NONE && !task.checksumExpected.isNullOrBlank()) {
                            CopyableDetailRow(
                                label = stringResource(R.string.details_checksum),
                                value = checksumValue,
                                onCopy = { onCopyValue(task.checksumExpected) },
                            )
                        } else {
                            DetailInfoRow(
                                label = stringResource(R.string.details_checksum),
                                value = checksumValue,
                            )
                        }
                    }
                }
            }
        }
    }

    val task = uiState.task
    if (showCancelDialog && task != null) {
        CancelDownloadDialog(
            fileName = task.fileName,
            onConfirm = {
                showCancelDialog = false
                onCancel(task.id)
            },
            onDismiss = { showCancelDialog = false },
        )
    }

    if (showDeleteDialog && task != null) {
        DeleteDownloadDialog(
            fileName = task.fileName,
            onConfirm = { deleteFile ->
                showDeleteDialog = false
                onDelete(task.id, deleteFile)
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}

@Composable
private fun DetailsAnimatedHeader(
    task: DownloadTask,
    uiState: DetailsUiState,
    statusColor: androidx.compose.ui.graphics.Color,
    iconModifier: Modifier,
    titleModifier: Modifier,
    progressModifier: Modifier,
) {
    val context = LocalContext.current
    val baseColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val accentTop = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    val accentBottom = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f)
    val reduceMotion = LocalReduceMotion.current

    val timeSeconds = if (!reduceMotion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val transition = rememberInfiniteTransition(label = "details_header_shader")
        val t by transition.animateFloat(
            initialValue = 0f,
            targetValue = 6.28318f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = BullMotion.DurationDetailsShaderMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "shader_time",
        )
        t
    } else {
        0f
    }

    val headerModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Modifier.agslGradientBackground(
            baseColor = baseColor.toArgb(),
            accentA = accentTop.toArgb(),
            accentB = accentBottom.toArgb(),
            time = timeSeconds,
        )
    } else {
        Modifier.drawBehind {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(baseColor, accentTop, accentBottom),
                ),
            )
        }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = androidx.compose.ui.graphics.Color.Transparent,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = headerModifier
                .fillMaxWidth()
                .padding(Dimens.Space24),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
            ) {
                Surface(
                    shape = CircleShape,
                    color = statusColor.copy(alpha = 0.16f),
                    modifier = iconModifier.size(Dimens.DetailsIconContainerSize),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = categoryIconVector(task.category),
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(Dimens.IconSizeLarge),
                        )
                    }
                }
                StatusChip(status = task.status)
            }

            Text(
                text = task.fileName,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = titleModifier,
            )

            val doneStr = Formatters.formatBytes(uiState.downloadedBytes)
            val totalStr = if (uiState.totalBytes > 0L) Formatters.formatBytes(uiState.totalBytes) else null
            val hlsTotal = uiState.liveProgress?.hlsTotalSegments?.takeIf { it > 0 }
                ?: task.hlsTotalSegments
            val hlsDone = uiState.liveProgress?.hlsDoneSegments ?: task.hlsDoneSegments
            val progressFraction = if ((task.type == DownloadType.HLS || task.type == DownloadType.DASH) && hlsTotal > 0) {
                (hlsDone.toFloat() / hlsTotal.toFloat()).coerceIn(0f, 1f)
            } else if (uiState.totalBytes > 0L) {
                (uiState.downloadedBytes.toFloat() / uiState.totalBytes.toFloat()).coerceIn(0f, 1f)
            } else {
                null
            }

            AnimatedDownloadProgressBar(
                progress = progressFraction,
                accentColor = statusColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = progressModifier,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val sizeLabel = if ((task.type == DownloadType.HLS || task.type == DownloadType.DASH) && hlsTotal > 0) {
                    "${stringResource(R.string.hls_segments_progress, hlsDone, hlsTotal)} · $doneStr"
                } else if (totalStr != null) {
                    stringResource(R.string.details_downloaded_of, doneStr, totalStr)
                } else {
                    stringResource(R.string.details_downloaded_unknown, doneStr)
                }
                RollingText(
                    text = sizeLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (progressFraction != null) {
                    RollingText(
                        text = stringResource(R.string.details_percent, (progressFraction * 100f).toInt()),
                        style = MaterialTheme.typography.labelLarge,
                        color = statusColor,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val activeConnections = if (task.status == DownloadStatus.DOWNLOADING ||
                    task.status == DownloadStatus.CONNECTING
                ) {
                    uiState.liveProgress?.segmentProgress?.count { it < 1f }?.coerceAtLeast(1) ?: 1
                } else {
                    0
                }
                MetricCell(
                    label = stringResource(R.string.details_speed_label),
                    value = Formatters.formatSpeed(uiState.speedBytesPerSec),
                )
                MetricCell(
                    label = stringResource(R.string.details_eta_label),
                    value = Formatters.formatEta(
                        context,
                        if (uiState.totalBytes > 0L) (uiState.totalBytes - uiState.downloadedBytes).coerceAtLeast(0L) else -1L,
                        uiState.speedBytesPerSec,
                    ),
                )
                MetricCell(
                    label = stringResource(R.string.details_connections_label),
                    value = activeConnections.toString(),
                )
            }
        }
    }
}

@Composable
private fun MetricCell(
    label: String,
    value: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        RollingText(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun SegmentMapBar(
    segments: List<Segment>,
    liveSegmentProgress: List<Float>?,
    downloadedBytes: Long,
    totalBytes: Long,
    accentColor: androidx.compose.ui.graphics.Color,
    trackColor: androidx.compose.ui.graphics.Color,
) {
    val reduceMotion = LocalReduceMotion.current
    val animationMode = LocalAnimationMode.current
    val targetFractions: List<Float> = when {
        !liveSegmentProgress.isNullOrEmpty() -> liveSegmentProgress
        segments.isNotEmpty() -> segments.map { seg ->
            val segLen = if (seg.endByte >= seg.startByte && seg.endByte >= 0L) {
                (seg.endByte - seg.startByte + 1L)
            } else {
                totalBytes
            }
            if (segLen > 0L) (seg.downloadedBytes.toFloat() / segLen.toFloat()).coerceIn(0f, 1f) else 0f
        }
        else -> {
            val f = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
            listOf(f)
        }
    }

    val animatedFractions = targetFractions.mapIndexed { index, target ->
        val animated by animateFloatAsState(
            targetValue = target.coerceIn(0f, 1f),
            animationSpec = if (reduceMotion) {
                BullMotion.reducedFadeTween(animationMode)
            } else {
                BullMotion.defaultSpring()
            },
            label = "segment_fill_$index",
        )
        animated
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(Dimens.SegmentMapHeight),
    ) {
        val gap = Dimens.SegmentMapGap.toPx()
        val segmentCornerRadius = Dimens.SegmentMapCornerRadius.toPx()
        val corner = CornerRadius(segmentCornerRadius, segmentCornerRadius)
        val count = animatedFractions.size.coerceAtLeast(1)
        val cellWidth = (size.width - gap * (count - 1)) / count.toFloat()
        animatedFractions.forEachIndexed { index, fraction ->
            val left = index * (cellWidth + gap)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(left, 0f),
                size = Size(cellWidth, size.height),
                cornerRadius = corner,
            )
            if (fraction > 0f) {
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(left, 0f),
                    size = Size(cellWidth * fraction, size.height),
                    cornerRadius = corner,
                )
            }
        }
    }
}

@Composable
private fun DetailsSectionHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = Dimens.Space4),
    )
}

@Composable
private fun SpeedSparklineCard(
    speedHistoryFlow: StateFlow<List<Long>>,
    isTorrent: Boolean,
    isActive: Boolean,
    accentColor: Color,
) {
    val speedHistoryState: State<List<Long>> = speedHistoryFlow.collectAsStateWithLifecycle()
    val samplesForVisibility = speedHistoryState.value
    val hasSpeedData = samplesForVisibility.any { it > 0L }
    if (isTorrent && !hasSpeedData) return
    if (!isActive && !hasSpeedData) return

    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Dimens.Space16),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.details_speed_chart_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.details_speed_chart_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Dimens.SparklineHeight),
            ) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                    val y = h * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = Dimens.SparklineGridStroke.toPx(),
                    )
                }

                val samples = speedHistoryState.value
                if (samples.size < 2) return@Canvas
                val maxSpeed = (samples.maxOrNull() ?: 0L).coerceAtLeast(1L).toFloat()
                val padTop = Dimens.SparklineTopPadding.toPx()
                val padBottom = Dimens.SparklineBottomPadding.toPx()
                val usableH = (h - padTop - padBottom).coerceAtLeast(1f)
                val stepX = w / (samples.size - 1).coerceAtLeast(1)

                val points = samples.mapIndexed { index, speed ->
                    val x = index * stepX
                    val normalized = (speed.toFloat() / maxSpeed).coerceIn(0f, 1f)
                    val y = padTop + usableH * (1f - normalized)
                    Offset(x, y)
                }

                val linePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 1 until points.size) {
                        val prev = points[i - 1]
                        val curr = points[i]
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(points.last().x, h)
                    lineTo(points.first().x, h)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(accentColor.copy(alpha = 0.24f), Color.Transparent),
                        startY = padTop,
                        endY = h,
                    ),
                )
                drawPath(
                    path = linePath,
                    color = accentColor,
                    style = Stroke(
                        width = Dimens.SparklineStroke.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
    }
}

@Composable
private fun DetailsBottomActionBar(
    task: DownloadTask,
    reduceMotion: Boolean,
    animationMode: com.mizan.bulldm.core.model.AnimationMode,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStartNow: () -> Unit,
    onRetry: () -> Unit,
    onRequestCancel: () -> Unit,
    onRequestDelete: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onCopyUrl: () -> Unit,
) {
    val haptics = rememberBullHaptics()
    Surface(
        tonalElevation = Dimens.BottomBarTonalElevation,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            AnimatedContent(
                targetState = task.status,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(BullMotion.reducedFadeTween(animationMode)) togetherWith
                            fadeOut(BullMotion.reducedFadeTween(animationMode))
                    } else {
                        (fadeIn(BullMotion.feedbackTween()) + scaleIn(initialScale = 0.96f)) togetherWith
                            (fadeOut(BullMotion.feedbackTween()) + scaleOut(targetScale = 0.96f))
                    }
                },
                label = "details_bottom_bar",
            ) { status ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.Space16, vertical = Dimens.Space12),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val primarySource = remember(status) { MutableInteractionSource() }
                    val secondSource = remember(status) { MutableInteractionSource() }
                    val thirdSource = remember(status) { MutableInteractionSource() }

                    when (status) {
                        DownloadStatus.QUEUED,
                        DownloadStatus.CONNECTING,
                        DownloadStatus.DOWNLOADING,
                        DownloadStatus.WAITING_NETWORK,
                        DownloadStatus.WAITING_WIFI,
                        -> {
                            Button(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onPause()
                                },
                                interactionSource = primarySource,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Dimens.MinTouchTarget)
                                    .pressScale(primarySource),
                            ) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.ic_pause),
                                    contentDescription = null,
                                    modifier = Modifier.size(Dimens.IconSizeSmall),
                                )
                                Spacer(modifier = Modifier.width(Dimens.Space8))
                                Text(stringResource(R.string.action_pause))
                            }
                            OutlinedButton(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onRequestCancel()
                                },
                                interactionSource = secondSource,
                                modifier = Modifier
                                    .heightIn(min = Dimens.MinTouchTarget)
                                    .pressScale(secondSource),
                            ) {
                                Text(stringResource(R.string.action_cancel))
                            }
                            IconButton(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onCopyUrl()
                                },
                                interactionSource = thirdSource,
                                modifier = Modifier.pressScale(thirdSource),
                            ) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.ic_content_copy),
                                    contentDescription = stringResource(R.string.action_copy_link),
                                )
                            }
                        }
                        DownloadStatus.PAUSED -> {
                            Button(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onResume()
                                },
                                interactionSource = primarySource,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Dimens.MinTouchTarget)
                                    .pressScale(primarySource),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(Dimens.IconSizeSmall),
                                )
                                Spacer(modifier = Modifier.width(Dimens.Space8))
                                Text(stringResource(R.string.action_resume))
                            }
                            OutlinedButton(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onRequestCancel()
                                },
                                interactionSource = secondSource,
                                modifier = Modifier
                                    .heightIn(min = Dimens.MinTouchTarget)
                                    .pressScale(secondSource),
                            ) {
                                Text(stringResource(R.string.action_cancel))
                            }
                            IconButton(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onCopyUrl()
                                },
                                interactionSource = thirdSource,
                                modifier = Modifier.pressScale(thirdSource),
                            ) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.ic_content_copy),
                                    contentDescription = stringResource(R.string.action_copy_link),
                                )
                            }
                        }
                        DownloadStatus.SCHEDULED -> {
                            Button(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onStartNow()
                                },
                                interactionSource = primarySource,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Dimens.MinTouchTarget)
                                    .pressScale(primarySource),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(Dimens.IconSizeSmall),
                                )
                                Spacer(modifier = Modifier.width(Dimens.Space8))
                                Text(stringResource(R.string.action_start_now))
                            }
                            OutlinedButton(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onPause()
                                },
                                interactionSource = secondSource,
                                modifier = Modifier
                                    .heightIn(min = Dimens.MinTouchTarget)
                                    .pressScale(secondSource),
                            ) {
                                Text(stringResource(R.string.action_pause))
                            }
                            OutlinedButton(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onRequestCancel()
                                },
                                interactionSource = thirdSource,
                                modifier = Modifier
                                    .heightIn(min = Dimens.MinTouchTarget)
                                    .pressScale(thirdSource),
                            ) {
                                Text(stringResource(R.string.action_cancel))
                            }
                        }
                        DownloadStatus.FAILED -> {
                            Button(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onRetry()
                                },
                                interactionSource = primarySource,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Dimens.MinTouchTarget)
                                    .pressScale(primarySource),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(Dimens.IconSizeSmall),
                                )
                                Spacer(modifier = Modifier.width(Dimens.Space8))
                                Text(stringResource(R.string.action_retry))
                            }
                            OutlinedButton(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onRequestCancel()
                                },
                                interactionSource = secondSource,
                                modifier = Modifier
                                    .heightIn(min = Dimens.MinTouchTarget)
                                    .pressScale(secondSource),
                            ) {
                                Text(stringResource(R.string.action_cancel))
                            }
                            IconButton(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onCopyUrl()
                                },
                                interactionSource = thirdSource,
                                modifier = Modifier.pressScale(thirdSource),
                            ) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.ic_content_copy),
                                    contentDescription = stringResource(R.string.action_copy_link),
                                )
                            }
                        }
                        DownloadStatus.COMPLETED -> {
                            Button(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onOpen()
                                },
                                interactionSource = primarySource,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Dimens.MinTouchTarget)
                                    .pressScale(primarySource),
                            ) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.ic_open_in_new),
                                    contentDescription = null,
                                    modifier = Modifier.size(Dimens.IconSizeSmall),
                                )
                                Spacer(modifier = Modifier.width(Dimens.Space8))
                                Text(stringResource(R.string.action_open))
                            }
                            OutlinedButton(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onShare()
                                },
                                interactionSource = secondSource,
                                modifier = Modifier
                                    .heightIn(min = Dimens.MinTouchTarget)
                                    .pressScale(secondSource),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(Dimens.IconSizeSmall),
                                )
                                Spacer(modifier = Modifier.width(Dimens.Space4))
                                Text(stringResource(R.string.action_share))
                            }
                            IconButton(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onRequestDelete()
                                },
                                interactionSource = thirdSource,
                                modifier = Modifier.pressScale(thirdSource),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = stringResource(R.string.action_delete),
                                )
                            }
                        }
                        DownloadStatus.PROCESSING -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun CopyableDetailRow(
    label: String,
    value: String,
    onCopy: () -> Unit,
    trailingExtra: (@Composable () -> Unit)? = null,
) {
    val haptics = rememberBullHaptics()
    val rowSource = remember { MutableInteractionSource() }
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1_500L)
            copied = false
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(rowSource)
            .clickable(
                interactionSource = rowSource,
                indication = LocalIndication.current,
            ) {
                haptics.perform(BullHapticEvent.Tap)
                copied = true
                onCopy()
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AnimatedVisibility(visible = copied) {
                    Text(
                        text = stringResource(R.string.details_copied),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (trailingExtra != null) {
            trailingExtra()
        }
        val copyIconSource = remember { MutableInteractionSource() }
        IconButton(
            onClick = {
                haptics.perform(BullHapticEvent.Tap)
                copied = true
                onCopy()
            },
            interactionSource = copyIconSource,
            modifier = Modifier.pressScale(copyIconSource),
        ) {
            Icon(
                imageVector = if (copied) Icons.Rounded.Check else ImageVector.vectorResource(R.drawable.ic_content_copy),
                contentDescription = stringResource(R.string.cd_copy_value),
                tint = if (copied) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DetailInfoRow(
    label: String,
    value: String,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.withTabularNumerals(),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun Modifier.agslGradientBackground(
    baseColor: Int,
    accentA: Int,
    accentB: Int,
    time: Float,
): Modifier = drawBehind {
    val shader = RuntimeShader(AGSL_HEADER_SHADER)
    shader.setFloatUniform("uResolution", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
    shader.setFloatUniform("uTime", time)
    shader.setColorUniform("uBase", baseColor)
    shader.setColorUniform("uAccentA", accentA)
    shader.setColorUniform("uAccentB", accentB)
    drawRect(brush = ShaderBrush(shader))
}

private const val AGSL_HEADER_SHADER = """
    uniform float2 uResolution;
    uniform float uTime;
    layout(color) uniform half4 uBase;
    layout(color) uniform half4 uAccentA;
    layout(color) uniform half4 uAccentB;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / uResolution;
        float waveA = 0.5 + 0.5 * sin(uv.x * 2.2 + uTime);
        float waveB = 0.5 + 0.5 * cos(uv.y * 2.0 - uTime * 0.8);
        half4 mixA = mix(uBase, uAccentA, half(waveA * 0.65));
        return mix(mixA, uAccentB, half(waveB * 0.5));
    }
"""
