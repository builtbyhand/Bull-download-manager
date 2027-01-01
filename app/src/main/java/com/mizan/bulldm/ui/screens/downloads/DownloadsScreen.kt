package com.mizan.bulldm.ui.screens.downloads

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.mizan.bulldm.R
import com.mizan.bulldm.core.model.Category
import com.mizan.bulldm.core.model.DownloadTask
import com.mizan.bulldm.core.model.SortOrder
import com.mizan.bulldm.core.util.Formatters
import com.mizan.bulldm.ui.components.CancelDownloadDialog
import com.mizan.bulldm.ui.components.ClearCompletedDialog
import com.mizan.bulldm.ui.components.DeleteDownloadDialog
import com.mizan.bulldm.ui.components.EmptyState
import com.mizan.bulldm.ui.components.RollingText
import com.mizan.bulldm.ui.screens.add.AddDownloadSheet
import com.mizan.bulldm.ui.screens.details.DetailsScreen
import com.mizan.bulldm.ui.theme.BullHapticEvent
import com.mizan.bulldm.ui.theme.BullMotion
import com.mizan.bulldm.ui.theme.Dimens
import com.mizan.bulldm.ui.theme.LocalAnimationMode
import com.mizan.bulldm.ui.theme.LocalReduceMotion
import com.mizan.bulldm.ui.theme.pressScale
import com.mizan.bulldm.ui.theme.rememberBullHaptics
import com.mizan.bulldm.ui.theme.withTabularNumerals
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun DownloadsScreen(
    onOpenDetails: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenScheduleSettings: () -> Unit = {},
    incomingUrl: String? = null,
    onConsumeIncomingUrl: () -> Unit = {},
    openAddOnStart: Boolean = false,
    onConsumeOpenAddOnStart: () -> Unit = {},
    copiedLinkFlow: Flow<String> = emptyFlow(),
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    viewModel: DownloadsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val noAppError = stringResource(R.string.error_no_app_to_open)
    val undoActionLabel = stringResource(R.string.action_undo)
    val addedToDownloadsMsg = stringResource(R.string.snackbar_added_to_downloads)
    val viewActionLabel = stringResource(R.string.action_view)
    val copiedLinkPrompt = stringResource(R.string.snackbar_copied_link_prompt)
    val copiedLinkAction = stringResource(R.string.snackbar_copied_link_action)
    var pendingAddUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingViewDownloadId by rememberSaveable { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                viewModel.refreshCompletedFileChecks()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(incomingUrl) {
        if (!incomingUrl.isNullOrBlank()) {
            pendingAddUrl = incomingUrl
            onConsumeIncomingUrl()
            viewModel.onAddClick()
        }
    }

    LaunchedEffect(openAddOnStart) {
        if (openAddOnStart) {
            onConsumeOpenAddOnStart()
            viewModel.onAddClick()
        }
    }

    LaunchedEffect(copiedLinkFlow) {
        copiedLinkFlow.collect { url ->
            val result = snackbarHostState.showSnackbar(
                message = copiedLinkPrompt,
                actionLabel = copiedLinkAction,
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) {
                pendingAddUrl = url
                viewModel.onAddClick()
            }
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onNotificationPermissionResult(granted)
    }

    val storageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onStoragePermissionResult(granted)
    }

    LaunchedEffect(Unit) {
        var activeUndoJob: Job? = null
        viewModel.events.collect { event ->
            when (event) {
                DownloadsEvent.RequestNotificationPermission -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                DownloadsEvent.RequestStoragePermission -> {
                    storageLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
                is DownloadsEvent.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is DownloadsEvent.ShowUndoSnackbar -> {
                    activeUndoJob?.cancel()
                    snackbarHostState.currentSnackbarData?.dismiss()
                    activeUndoJob = launch {
                        val timerJob = launch {
                            delay(6_000L)
                            snackbarHostState.currentSnackbarData?.dismiss()
                        }
                        val result = snackbarHostState.showSnackbar(
                            message = event.message,
                            actionLabel = undoActionLabel,
                            duration = SnackbarDuration.Indefinite,
                        )
                        timerJob.cancel()
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.onUndoPendingDeletion()
                        } else {
                            viewModel.onCommitPendingDeletion()
                        }
                    }
                }
                is DownloadsEvent.LaunchIntent -> {
                    try {
                        context.startActivity(event.intent)
                    } catch (_: ActivityNotFoundException) {
                        snackbarHostState.showSnackbar(noAppError)
                    }
                }
                is DownloadsEvent.LaunchIntents -> {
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
            }
        }
    }

    DownloadsScreenContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onOpenDetails = onOpenDetails,
        onOpenSettings = onOpenSettings,
        onOpenScheduleSettings = onOpenScheduleSettings,
        onTabSelected = viewModel::onTabSelected,
        onCategorySelected = viewModel::onCategorySelected,
        onSearchActiveChanged = viewModel::onSearchActiveChanged,
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onSearchSubmitted = viewModel::onSearchSubmitted,
        onClearRecentSearches = viewModel::onClearRecentSearches,
        onSortOrderSelected = viewModel::onSortOrderSelected,
        onResetSortAndFilter = viewModel::onResetSortAndFilter,
        onClearAllFilters = viewModel::onClearAllFilters,
        onToggleSelection = viewModel::onToggleSelection,
        onClearSelection = viewModel::onClearSelection,
        onSelectAllVisible = viewModel::onSelectAllVisible,
        onPauseSelected = viewModel::onPauseSelected,
        onResumeSelected = viewModel::onResumeSelected,
        onShareSelectedLinks = viewModel::onShareSelectedLinks,
        onDeleteSelected = viewModel::onDeleteSelected,
        onAddClick = viewModel::onAddClick,
        onPasteLinkClick = {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clipText = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
            if (!clipText.isNullOrBlank() &&
                (clipText.startsWith("http://", ignoreCase = true) ||
                    clipText.startsWith("https://", ignoreCase = true) ||
                    clipText.startsWith("magnet:", ignoreCase = true))
            ) {
                pendingAddUrl = clipText
            }
            viewModel.onAddClick()
        },
        onPause = viewModel::onPause,
        onResume = viewModel::onResume,
        onStartNow = viewModel::onStartNow,
        onRetry = viewModel::onRetry,
        onCancel = viewModel::onCancel,
        onDelete = viewModel::onDelete,
        onPauseAll = viewModel::onPauseAll,
        onResumeAll = viewModel::onResumeAll,
        onClearCompleted = viewModel::onClearCompleted,
        onOpenFile = viewModel::onOpenFile,
        onShowInFolder = viewModel::onShowInFolder,
        onShare = viewModel::onShare,
        onCopyLink = viewModel::onCopyLink,
        onRedownload = viewModel::onRedownload,
        onQuickWifiOnlyChanged = viewModel::onQuickWifiOnlyChanged,
        onQuickSpeedLimitChanged = viewModel::onQuickSpeedLimitChanged,
        onQuickSimultaneousChanged = viewModel::onQuickSimultaneousChanged,
        scrollToDownloadId = pendingViewDownloadId,
        onScrolledToDownload = { pendingViewDownloadId = null },
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
        modifier = modifier,
    )

    if (uiState.showAddSheet) {
        AddDownloadSheet(
            initialUrl = pendingAddUrl,
            onOpenScheduleSettings = onOpenScheduleSettings,
            onDismiss = {
                pendingAddUrl = null
                viewModel.onDismissAddSheet()
            },
            onAdded = { addedId ->
                pendingAddUrl = null
                viewModel.onDismissAddSheet()
                if (addedId != null) {
                    coroutineScope.launch {
                        val result = snackbarHostState.showSnackbar(
                            message = addedToDownloadsMsg,
                            actionLabel = viewActionLabel,
                            duration = SnackbarDuration.Short,
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.onTabSelected(StatusTab.ALL)
                            viewModel.onSearchActiveChanged(false)
                            viewModel.onSearchQueryChanged("")
                            viewModel.onCategorySelected(null)
                            pendingViewDownloadId = addedId
                        }
                    }
                }
            },
        )
    }
}

private enum class TopBarMode {
    NORMAL,
    SEARCH,
    SELECTION,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3AdaptiveApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun DownloadsScreenContent(
    uiState: DownloadsUiState,
    snackbarHostState: SnackbarHostState,
    onOpenDetails: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onTabSelected: (StatusTab) -> Unit,
    onCategorySelected: (Category?) -> Unit,
    onSearchActiveChanged: (Boolean) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onSortOrderSelected: (SortOrder) -> Unit,
    onAddClick: () -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onStartNow: (String) -> Unit,
    onRetry: (String) -> Unit,
    onCancel: (String) -> Unit,
    onDelete: (String, Boolean) -> Unit,
    onPauseAll: () -> Unit,
    onResumeAll: () -> Unit,
    onClearCompleted: () -> Unit,
    onOpenFile: (DownloadTask) -> Unit,
    onShowInFolder: (DownloadTask) -> Unit,
    onShare: (DownloadTask) -> Unit,
    onCopyLink: (String) -> Unit,
    onRedownload: (DownloadTask) -> Unit,
    modifier: Modifier = Modifier,
    onOpenScheduleSettings: () -> Unit = {},
    onSearchSubmitted: (String) -> Unit = {},
    onClearRecentSearches: () -> Unit = {},
    onResetSortAndFilter: () -> Unit = {},
    onClearAllFilters: () -> Unit = {},
    onToggleSelection: (String) -> Unit = {},
    onClearSelection: () -> Unit = {},
    onSelectAllVisible: () -> Unit = {},
    onPauseSelected: () -> Unit = {},
    onResumeSelected: () -> Unit = {},
    onShareSelectedLinks: () -> Unit = {},
    onDeleteSelected: (Boolean) -> Unit = {},
    onPasteLinkClick: () -> Unit = onAddClick,
    onQuickWifiOnlyChanged: (Boolean) -> Unit = {},
    onQuickSpeedLimitChanged: (Long) -> Unit = {},
    onQuickSimultaneousChanged: (Int) -> Unit = {},
    scrollToDownloadId: String? = null,
    onScrolledToDownload: () -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val isExpandedWidth = adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND,
    )
    val isCompactHeight = !adaptiveInfo.windowSizeClass.isHeightAtLeastBreakpoint(
        WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND,
    )
    val reduceMotion = LocalReduceMotion.current
    val animationMode = LocalAnimationMode.current

    val scrollBehavior = if (isCompactHeight || uiState.isSearchActive || uiState.isSelectionMode) {
        TopAppBarDefaults.pinnedScrollBehavior()
    } else {
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    }

    var menuExpanded by rememberSaveable { mutableStateOf(false) }
    var selectionMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var showSortDialog by rememberSaveable { mutableStateOf(false) }
    var showQuickSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var showClearDialog by rememberSaveable { mutableStateOf(false) }
    var showBulkDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var cancelTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var cancelTargetName by rememberSaveable { mutableStateOf("") }
    var deleteTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteTargetName by rememberSaveable { mutableStateOf("") }
    var selectedDownloadId by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = uiState.isSelectionMode) {
        onClearSelection()
    }
    BackHandler(enabled = !uiState.isSelectionMode && uiState.isSearchActive) {
        onSearchActiveChanged(false)
    }
    BackHandler(enabled = !uiState.isSelectionMode && !uiState.isSearchActive && isExpandedWidth && selectedDownloadId != null) {
        selectedDownloadId = null
    }

    val listState = rememberLazyListState()
    var highlightedDownloadId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(scrollToDownloadId, uiState.items) {
        val targetId = scrollToDownloadId ?: return@LaunchedEffect
        val index = uiState.items.indexOfFirst { it.task.id == targetId }
        if (index >= 0) {
            if (reduceMotion) {
                listState.scrollToItem(index)
            } else {
                listState.animateScrollToItem(index)
            }
            onScrolledToDownload()
            highlightedDownloadId = targetId
        }
    }
    LaunchedEffect(scrollToDownloadId) {
        if (scrollToDownloadId != null) {
            delay(2_000L)
            onScrolledToDownload()
        }
    }
    LaunchedEffect(highlightedDownloadId) {
        if (highlightedDownloadId != null) {
            delay(1_600L)
            highlightedDownloadId = null
        }
    }
    var isFabExpanded by remember { mutableStateOf(true) }
    LaunchedEffect(listState) {
        var prevIndex = 0
        var prevOffset = 0
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.collect { (idx, off) ->
            if (idx == 0 && off == 0) {
                isFabExpanded = true
            } else if (idx > prevIndex || (idx == prevIndex && off > prevOffset + 12)) {
                isFabExpanded = false
            } else if (idx < prevIndex || (idx == prevIndex && off < prevOffset - 12)) {
                isFabExpanded = true
            }
            prevIndex = idx
            prevOffset = off
        }
    }

    val haptics = rememberBullHaptics()
    val fabInteractionSource = remember { MutableInteractionSource() }
    val searchFocusRequester = remember { FocusRequester() }

    val topBarMode = when {
        uiState.isSelectionMode -> TopBarMode.SELECTION
        uiState.isSearchActive -> TopBarMode.SEARCH
        else -> TopBarMode.NORMAL
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (!uiState.isSelectionMode) {
                ExtendedFloatingActionButton(
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        onAddClick()
                    },
                    expanded = isFabExpanded,
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.fab_add),
                        )
                    },
                    text = { Text(stringResource(R.string.fab_add)) },
                    interactionSource = fabInteractionSource,
                    modifier = Modifier.pressScale(interactionSource = fabInteractionSource),
                )
            }
        },
        topBar = {
            AnimatedContent(
                targetState = topBarMode,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(BullMotion.reducedFadeTween(animationMode)) togetherWith
                            fadeOut(BullMotion.reducedFadeTween(animationMode))
                    } else {
                        (fadeIn(BullMotion.feedbackTween()) + expandVertically()) togetherWith
                            (fadeOut(BullMotion.feedbackTween()) + shrinkVertically())
                    }
                },
                label = "top_bar_mode",
            ) { mode ->
                when (mode) {
                    TopBarMode.SELECTION -> {
                        TopAppBar(
                            navigationIcon = {
                                val closeSelSource = remember { MutableInteractionSource() }
                                IconButton(
                                    onClick = {
                                        haptics.perform(BullHapticEvent.Tap)
                                        onClearSelection()
                                    },
                                    interactionSource = closeSelSource,
                                    modifier = Modifier.pressScale(closeSelSource),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_close_selection),
                                    )
                                }
                            },
                            title = {
                                val count = uiState.selectedIds.size
                                RollingText(
                                    text = pluralStringResource(R.plurals.selection_count, count, count),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            },
                            actions = {
                                val pauseSelSource = remember { MutableInteractionSource() }
                                IconButton(
                                    onClick = {
                                        haptics.perform(BullHapticEvent.Tap)
                                        onPauseSelected()
                                    },
                                    interactionSource = pauseSelSource,
                                    modifier = Modifier.pressScale(pauseSelSource),
                                ) {
                                    Icon(
                                        imageVector = ImageVector.vectorResource(R.drawable.ic_pause),
                                        contentDescription = stringResource(R.string.action_pause),
                                    )
                                }
                                val resumeSelSource = remember { MutableInteractionSource() }
                                IconButton(
                                    onClick = {
                                        haptics.perform(BullHapticEvent.Tap)
                                        onResumeSelected()
                                    },
                                    interactionSource = resumeSelSource,
                                    modifier = Modifier.pressScale(resumeSelSource),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = stringResource(R.string.action_resume),
                                    )
                                }
                                val deleteSelSource = remember { MutableInteractionSource() }
                                IconButton(
                                    onClick = {
                                        haptics.perform(BullHapticEvent.Tap)
                                        showBulkDeleteDialog = true
                                    },
                                    interactionSource = deleteSelSource,
                                    modifier = Modifier.pressScale(deleteSelSource),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = stringResource(R.string.action_delete),
                                    )
                                }
                                Box {
                                    val moreSelSource = remember { MutableInteractionSource() }
                                    IconButton(
                                        onClick = {
                                            haptics.perform(BullHapticEvent.Tap)
                                            selectionMenuExpanded = true
                                        },
                                        interactionSource = moreSelSource,
                                        modifier = Modifier.pressScale(moreSelSource),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = stringResource(R.string.cd_more_options),
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = selectionMenuExpanded,
                                        onDismissRequest = { selectionMenuExpanded = false },
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.action_share_links)) },
                                            onClick = {
                                                selectionMenuExpanded = false
                                                onShareSelectedLinks()
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.action_select_all)) },
                                            onClick = {
                                                selectionMenuExpanded = false
                                                onSelectAllVisible()
                                            },
                                        )
                                    }
                                }
                            },
                            scrollBehavior = scrollBehavior,
                        )
                    }
                    TopBarMode.SEARCH -> {
                        LaunchedEffect(Unit) {
                            searchFocusRequester.requestFocus()
                        }
                        TopAppBar(
                            title = {
                                TextField(
                                    value = uiState.searchQuery,
                                    onValueChange = onSearchQueryChanged,
                                    placeholder = { Text(stringResource(R.string.search_hint)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = { onSearchSubmitted(uiState.searchQuery) },
                                    ),
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(searchFocusRequester),
                                )
                            },
                            navigationIcon = {
                                val closeSearchSource = remember { MutableInteractionSource() }
                                IconButton(
                                    onClick = {
                                        haptics.perform(BullHapticEvent.Tap)
                                        onSearchActiveChanged(false)
                                    },
                                    interactionSource = closeSearchSource,
                                    modifier = Modifier.pressScale(closeSearchSource),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = stringResource(R.string.cd_close_search),
                                    )
                                }
                            },
                            actions = {
                                if (uiState.searchQuery.isNotEmpty()) {
                                    val clearSearchSource = remember { MutableInteractionSource() }
                                    IconButton(
                                        onClick = {
                                            haptics.perform(BullHapticEvent.Tap)
                                            onSearchQueryChanged("")
                                        },
                                        interactionSource = clearSearchSource,
                                        modifier = Modifier.pressScale(clearSearchSource),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.cd_clear_search),
                                        )
                                    }
                                }
                            },
                            scrollBehavior = scrollBehavior,
                        )
                    }
                    TopBarMode.NORMAL -> {
                        val actions: @Composable () -> Unit = {
                            val searchSource = remember { MutableInteractionSource() }
                            IconButton(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onSearchActiveChanged(true)
                                },
                                interactionSource = searchSource,
                                modifier = Modifier.pressScale(searchSource),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = stringResource(R.string.cd_search),
                                )
                            }
                            Box {
                                val moreSource = remember { MutableInteractionSource() }
                                IconButton(
                                    onClick = {
                                        haptics.perform(BullHapticEvent.Tap)
                                        menuExpanded = true
                                    },
                                    interactionSource = moreSource,
                                    modifier = Modifier.pressScale(moreSource),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = stringResource(R.string.cd_more_options),
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.menu_pause_all)) },
                                        onClick = {
                                            menuExpanded = false
                                            onPauseAll()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.menu_resume_all)) },
                                        onClick = {
                                            menuExpanded = false
                                            onResumeAll()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.menu_clear_completed)) },
                                        onClick = {
                                            menuExpanded = false
                                            showClearDialog = true
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.sort_filter_title)) },
                                        onClick = {
                                            menuExpanded = false
                                            showSortDialog = true
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.menu_quick_settings)) },
                                        onClick = {
                                            menuExpanded = false
                                            showQuickSettingsSheet = true
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.menu_settings)) },
                                        onClick = {
                                            menuExpanded = false
                                            onOpenSettings()
                                        },
                                    )
                                }
                            }
                        }

                        if (isCompactHeight) {
                            TopAppBar(
                                title = { Text(stringResource(R.string.app_name)) },
                                actions = { actions() },
                                scrollBehavior = scrollBehavior,
                            )
                        } else {
                            MediumTopAppBar(
                                title = { Text(stringResource(R.string.app_name)) },
                                actions = { actions() },
                                scrollBehavior = scrollBehavior,
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        val onItemClick: (String) -> Unit = { id ->
            if (isExpandedWidth) {
                selectedDownloadId = id
            } else {
                onOpenDetails(id)
            }
        }

        val listContent: @Composable () -> Unit = {
            Column(modifier = Modifier.fillMaxSize()) {
                StatusTabRow(
                    selectedTab = uiState.selectedTab,
                    allCount = uiState.allCount,
                    activeCount = uiState.activeCount,
                    scheduledCount = uiState.scheduledCount,
                    completedCount = uiState.completedCount,
                    failedCount = uiState.failedCount,
                    onTabSelected = onTabSelected,
                )

                AnimatedVisibility(
                    visible = uiState.isSearchActive && uiState.searchQuery.isBlank() && uiState.recentSearches.isNotEmpty(),
                    enter = if (reduceMotion) {
                        fadeIn(BullMotion.reducedFadeTween(animationMode))
                    } else {
                        fadeIn(BullMotion.feedbackTween()) + expandVertically()
                    },
                    exit = if (reduceMotion) {
                        fadeOut(BullMotion.reducedFadeTween(animationMode))
                    } else {
                        fadeOut(BullMotion.feedbackTween()) + shrinkVertically()
                    },
                ) {
                    RecentSearchesRow(
                        recentSearches = uiState.recentSearches,
                        onSelectSearch = { query ->
                            onSearchQueryChanged(query)
                            onSearchSubmitted(query)
                        },
                        onClearRecentSearches = onClearRecentSearches,
                    )
                }

                AnimatedVisibility(
                    visible = uiState.selectedCategory != null || uiState.sortOrder != SortOrder.NEWEST_FIRST,
                    enter = if (reduceMotion) {
                        fadeIn(BullMotion.reducedFadeTween(animationMode))
                    } else {
                        fadeIn(BullMotion.feedbackTween()) + expandVertically()
                    },
                    exit = if (reduceMotion) {
                        fadeOut(BullMotion.reducedFadeTween(animationMode))
                    } else {
                        fadeOut(BullMotion.feedbackTween()) + shrinkVertically()
                    },
                ) {
                    ActiveSortFilterRow(
                        sortOrder = uiState.sortOrder,
                        selectedCategory = uiState.selectedCategory,
                        onOpenSheet = { showSortDialog = true },
                        onClear = onResetSortAndFilter,
                    )
                }

                SummaryHeader(
                    visible = uiState.items.isNotEmpty() && uiState.downloadingCount > 0,
                    downloadingCount = uiState.downloadingCount,
                    totalSpeedBytesPerSec = uiState.totalSpeedBytesPerSec,
                )

                DownloadsListOrEmpty(
                    items = uiState.items,
                    selectedTab = uiState.selectedTab,
                    isFiltering = uiState.selectedCategory != null || uiState.searchQuery.isNotBlank(),
                    isSelectionMode = uiState.isSelectionMode,
                    selectedIds = uiState.selectedIds,
                    highlightedDownloadId = highlightedDownloadId,
                    showPrimaryActionLabel = isExpandedWidth,
                    searchQuery = uiState.searchQuery,
                    selectedDownloadId = if (isExpandedWidth) selectedDownloadId else null,
                    scheduleStartLabel = uiState.scheduleStartLabel,
                    listState = listState,
                    onAddClick = onAddClick,
                    onPasteLinkClick = onPasteLinkClick,
                    onOpenScheduleSettings = onOpenScheduleSettings,
                    onShowAllTab = { onTabSelected(StatusTab.ALL) },
                    onClearAllFilters = onClearAllFilters,
                    onClick = onItemClick,
                    onToggleSelect = onToggleSelection,
                    onPause = onPause,
                    onResume = onResume,
                    onStartNow = onStartNow,
                    onRetry = onRetry,
                    onRequestCancel = { task ->
                        cancelTargetId = task.id
                        cancelTargetName = task.fileName
                    },
                    onRequestDelete = { task ->
                        deleteTargetId = task.id
                        deleteTargetName = task.fileName
                    },
                    onOpenFile = onOpenFile,
                    onShowInFolder = onShowInFolder,
                    onShare = onShare,
                    onCopyLink = onCopyLink,
                    onRedownload = onRedownload,
                    onChangeFolder = onOpenSettings,
                    onCheckConnection = onOpenSettings,
                    sharedTransitionScope = if (!isExpandedWidth) sharedTransitionScope else null,
                    animatedVisibilityScope = if (!isExpandedWidth) animatedVisibilityScope else null,
                )
            }
        }

        if (isExpandedWidth) {
            val navigator = rememberListDetailPaneScaffoldNavigator<String>()
            ListDetailPaneScaffold(
                directive = navigator.scaffoldDirective,
                value = navigator.scaffoldValue,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                listPane = {
                    AnimatedPane(
                        modifier = Modifier.preferredWidth(Dimens.ListPanePreferredWidth),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = Dimens.ListPanePreferredWidth),
                        ) {
                            listContent()
                        }
                    }
                },
                detailPane = {
                    AnimatedPane {
                        val activeDetailId = selectedDownloadId
                        if (activeDetailId != null) {
                            DetailsScreen(
                                downloadId = activeDetailId,
                                showBackButton = false,
                                onBack = { selectedDownloadId = null },
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(Dimens.Space24),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.empty_detail_placeholder),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                },
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                listContent()
            }
        }
    }

    if (showClearDialog) {
        ClearCompletedDialog(
            onConfirm = {
                showClearDialog = false
                onClearCompleted()
            },
            onDismiss = { showClearDialog = false },
        )
    }

    if (showSortDialog) {
        SortFilterBottomSheet(
            selectedSort = uiState.sortOrder,
            selectedCategory = uiState.selectedCategory,
            onSelectSort = onSortOrderSelected,
            onSelectCategory = onCategorySelected,
            onReset = onResetSortAndFilter,
            onDismiss = { showSortDialog = false },
        )
    }

    if (showQuickSettingsSheet) {
        QuickSettingsBottomSheet(
            wifiOnly = uiState.wifiOnly,
            speedLimitBytesPerSec = uiState.speedLimitBytesPerSec,
            simultaneousDownloads = uiState.simultaneousDownloads,
            onWifiOnlyChanged = onQuickWifiOnlyChanged,
            onSpeedLimitChanged = onQuickSpeedLimitChanged,
            onSimultaneousChanged = onQuickSimultaneousChanged,
            onPauseAll = onPauseAll,
            onResumeAll = onResumeAll,
            onDismiss = { showQuickSettingsSheet = false },
        )
    }

    if (showBulkDeleteDialog) {
        val count = uiState.selectedIds.size
        DeleteDownloadDialog(
            fileName = pluralStringResource(R.plurals.selection_count, count, count),
            onConfirm = { deleteFile ->
                showBulkDeleteDialog = false
                onDeleteSelected(deleteFile)
            },
            onDismiss = { showBulkDeleteDialog = false },
        )
    }

    val cId = cancelTargetId
    if (cId != null) {
        CancelDownloadDialog(
            fileName = cancelTargetName,
            onConfirm = {
                cancelTargetId = null
                onCancel(cId)
            },
            onDismiss = { cancelTargetId = null },
        )
    }

    val dId = deleteTargetId
    if (dId != null) {
        DeleteDownloadDialog(
            fileName = deleteTargetName,
            onConfirm = { deleteFile ->
                deleteTargetId = null
                onDelete(dId, deleteFile)
            },
            onDismiss = { deleteTargetId = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatusTabRow(
    selectedTab: StatusTab,
    allCount: Int,
    activeCount: Int,
    scheduledCount: Int,
    completedCount: Int,
    failedCount: Int,
    onTabSelected: (StatusTab) -> Unit,
) {
    val tabs = listOf(
        StatusTab.ALL to stringResource(R.string.tab_all, allCount),
        StatusTab.ACTIVE to stringResource(R.string.tab_active, activeCount),
        StatusTab.SCHEDULED to stringResource(R.string.tab_scheduled, scheduledCount),
        StatusTab.COMPLETED to stringResource(R.string.tab_completed, completedCount),
        StatusTab.FAILED to stringResource(R.string.tab_failed, failedCount),
    )

    val reduceMotion = LocalReduceMotion.current
    val animationMode = LocalAnimationMode.current
    val haptics = rememberBullHaptics()

    PrimaryScrollableTabRow(
        selectedTabIndex = selectedTab.ordinal,
        edgePadding = Dimens.Space16,
        indicator = {
            var targetLeft by remember { mutableStateOf(0.dp) }
            var targetWidth by remember { mutableStateOf(0.dp) }
            val springSpec = if (reduceMotion) {
                BullMotion.reducedFadeTween<androidx.compose.ui.unit.Dp>(animationMode)
            } else {
                BullMotion.snappySpring()
            }
            val animatedLeft by animateDpAsState(
                targetValue = targetLeft,
                animationSpec = springSpec,
                label = "tab_indicator_left",
            )
            val animatedWidth by animateDpAsState(
                targetValue = targetWidth,
                animationSpec = springSpec,
                label = "tab_indicator_width",
            )
            val selectedIdx = selectedTab.ordinal
            TabRowDefaults.PrimaryIndicator(
                modifier = Modifier.tabIndicatorLayout { measurable, constraints, tabPositions ->
                    val target = tabPositions.getOrNull(selectedIdx)
                    if (target == null) {
                        layout(0, 0) {}
                    } else {
                        targetWidth = target.contentWidth
                        targetLeft = target.left + (target.width - target.contentWidth) / 2
                        val widthPx = animatedWidth.roundToPx().coerceAtLeast(0)
                        val placeable = measurable.measure(
                            constraints.copy(minWidth = widthPx, maxWidth = widthPx),
                        )
                        layout(constraints.maxWidth, placeable.height) {
                            placeable.placeRelative(animatedLeft.roundToPx(), 0)
                        }
                    }
                },
            )
        },
    ) {
        tabs.forEach { (tab, label) ->
            Tab(
                selected = selectedTab == tab,
                onClick = {
                    haptics.perform(BullHapticEvent.Tap)
                    onTabSelected(tab)
                },
                text = {
                    Text(
                        text = label,
                    )
                },
            )
        }
    }
}

@Composable
private fun RecentSearchesRow(
    recentSearches: List<String>,
    onSelectSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
) {
    val haptics = rememberBullHaptics()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Dimens.Space4),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.Space16),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.search_recent_title),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val clearSource = remember { MutableInteractionSource() }
            TextButton(
                onClick = {
                    haptics.perform(BullHapticEvent.Tap)
                    onClearRecentSearches()
                },
                interactionSource = clearSource,
                modifier = Modifier.pressScale(clearSource),
            ) {
                Text(stringResource(R.string.action_clear))
            }
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = Dimens.Space16),
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
        ) {
            items(recentSearches, key = { it }) { query ->
                val chipSource = remember { MutableInteractionSource() }
                AssistChip(
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        onSelectSearch(query)
                    },
                    label = { Text(query, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    interactionSource = chipSource,
                    modifier = Modifier.pressScale(chipSource),
                )
            }
        }
    }
}

@Composable
private fun ActiveSortFilterRow(
    sortOrder: SortOrder,
    selectedCategory: Category?,
    onOpenSheet: () -> Unit,
    onClear: () -> Unit,
) {
    val haptics = rememberBullHaptics()
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Dimens.Space16, vertical = Dimens.Space8),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (sortOrder != SortOrder.NEWEST_FIRST) {
            item(key = "sort_chip") {
                val sortSource = remember { MutableInteractionSource() }
                FilterChip(
                    selected = true,
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        onOpenSheet()
                    },
                    label = { Text(stringResource(sortOrderLabelRes(sortOrder))) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(Dimens.IconSizeSmall),
                        )
                    },
                    interactionSource = sortSource,
                    modifier = Modifier.pressScale(sortSource),
                )
            }
        }
        if (selectedCategory != null) {
            item(key = "category_chip") {
                val catSource = remember { MutableInteractionSource() }
                FilterChip(
                    selected = true,
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        onOpenSheet()
                    },
                    label = { Text(stringResource(categoryLabelRes(selectedCategory))) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(Dimens.IconSizeSmall),
                        )
                    },
                    interactionSource = catSource,
                    modifier = Modifier.pressScale(catSource),
                )
            }
        }
        item(key = "clear_chip") {
            val clearSource = remember { MutableInteractionSource() }
            AssistChip(
                onClick = {
                    haptics.perform(BullHapticEvent.Tap)
                    onClear()
                },
                label = { Text(stringResource(R.string.action_clear)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.IconSizeSmall),
                    )
                },
                interactionSource = clearSource,
                modifier = Modifier.pressScale(clearSource),
            )
        }
    }
}

private fun sortOrderLabelRes(order: SortOrder): Int = when (order) {
    SortOrder.NEWEST_FIRST -> R.string.sort_newest
    SortOrder.OLDEST_FIRST -> R.string.sort_oldest
    SortOrder.NAME_AZ -> R.string.sort_name_az
    SortOrder.LARGEST_FIRST -> R.string.sort_largest
}

private fun categoryLabelRes(category: Category?): Int = when (category) {
    null -> R.string.category_all
    Category.VIDEO -> R.string.category_video
    Category.AUDIO -> R.string.category_audio
    Category.IMAGE -> R.string.category_image
    Category.DOCUMENT -> R.string.category_document
    Category.ARCHIVE -> R.string.category_archive
    Category.APK -> R.string.category_apk
    Category.TORRENT -> R.string.category_torrent
    Category.OTHER -> R.string.category_other
}

@Composable
private fun SummaryHeader(
    visible: Boolean,
    downloadingCount: Int,
    totalSpeedBytesPerSec: Long,
) {
    val reduceMotion = LocalReduceMotion.current
    val animationMode = LocalAnimationMode.current

    AnimatedVisibility(
        visible = visible,
        enter = if (reduceMotion) {
            fadeIn(BullMotion.reducedFadeTween(animationMode))
        } else {
            expandVertically(BullMotion.containerTween(BullMotion.DurationListStateMs)) +
                fadeIn(BullMotion.containerTween(BullMotion.DurationListStateMs))
        },
        exit = if (reduceMotion) {
            fadeOut(BullMotion.reducedFadeTween(animationMode))
        } else {
            shrinkVertically(BullMotion.feedbackTween()) +
                fadeOut(BullMotion.feedbackTween())
        },
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.Space16, vertical = Dimens.Space4),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.Space16, vertical = Dimens.Space12),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RollingText(
                        text = pluralStringResource(
                            R.plurals.summary_active_downloads,
                            downloadingCount,
                            downloadingCount,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    RollingText(
                        text = Formatters.formatSpeed(totalSpeedBytesPerSec),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                val sweepState = if (reduceMotion) {
                    null
                } else {
                    val transition = rememberInfiniteTransition(label = "summary_activity")
                    transition.animateFloat(
                        initialValue = -0.35f,
                        targetValue = 1.35f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = BullMotion.DurationSummarySweepMs, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart,
                        ),
                        label = "summary_sweep",
                    )
                }
                val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                val accentColor = MaterialTheme.colorScheme.primary
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(Dimens.ActivityBarHeight),
                ) {
                    val corner = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(color = trackColor, cornerRadius = corner)
                    val sweepFraction = sweepState?.value
                    if (sweepFraction == null) {
                        drawRoundRect(color = accentColor, cornerRadius = corner)
                    } else {
                        val segWidth = size.width * 0.32f
                        val left = (sweepFraction * size.width).coerceIn(-segWidth, size.width)
                        val right = (left + segWidth).coerceIn(0f, size.width)
                        val clampedLeft = left.coerceAtLeast(0f)
                        if (right > clampedLeft) {
                            drawRoundRect(
                                color = accentColor,
                                topLeft = Offset(clampedLeft, 0f),
                                size = Size(right - clampedLeft, size.height),
                                cornerRadius = corner,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun DownloadsListOrEmpty(
    items: List<DownloadItemUi>,
    selectedTab: StatusTab,
    isFiltering: Boolean,
    isSelectionMode: Boolean,
    selectedIds: Set<String>,
    highlightedDownloadId: String?,
    showPrimaryActionLabel: Boolean,
    searchQuery: String,
    selectedDownloadId: String?,
    scheduleStartLabel: String,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onAddClick: () -> Unit,
    onPasteLinkClick: () -> Unit,
    onOpenScheduleSettings: () -> Unit,
    onShowAllTab: () -> Unit,
    onClearAllFilters: () -> Unit,
    onClick: (String) -> Unit,
    onToggleSelect: (String) -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onStartNow: (String) -> Unit,
    onRetry: (String) -> Unit,
    onRequestCancel: (DownloadTask) -> Unit,
    onRequestDelete: (DownloadTask) -> Unit,
    onOpenFile: (DownloadTask) -> Unit,
    onShowInFolder: (DownloadTask) -> Unit,
    onShare: (DownloadTask) -> Unit,
    onCopyLink: (String) -> Unit,
    onRedownload: (DownloadTask) -> Unit,
    onChangeFolder: () -> Unit,
    onCheckConnection: () -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
) {
    val reduceMotion = LocalReduceMotion.current
    val animationMode = LocalAnimationMode.current
    val tabAlpha = remember { Animatable(1f) }
    val tabSlideY = remember { Animatable(0f) }
    var lastTab by remember { mutableStateOf(selectedTab) }

    LaunchedEffect(selectedTab) {
        if (lastTab != selectedTab) {
            lastTab = selectedTab
            listState.scrollToItem(0)
            if (reduceMotion) {
                tabSlideY.snapTo(0f)
                if (animationMode == com.mizan.bulldm.core.model.AnimationMode.OFF) {
                    tabAlpha.snapTo(1f)
                } else {
                    tabAlpha.snapTo(0f)
                    tabAlpha.animateTo(1f, BullMotion.reducedFadeTween(animationMode))
                }
            } else {
                tabAlpha.snapTo(0f)
                tabSlideY.snapTo(24f)
                launch {
                    tabAlpha.animateTo(1f, BullMotion.containerTween(BullMotion.DurationListStateMs))
                }
                tabSlideY.animateTo(0f, BullMotion.containerTween(BullMotion.DurationListStateMs))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = tabAlpha.value
                translationY = tabSlideY.value
            },
    ) {
        if (items.isEmpty()) {
            val (emptyTitle, emptyTip, actionLabel, onEmptyAction) = when {
                isFiltering -> listOf(
                    stringResource(R.string.empty_search_title),
                    stringResource(R.string.empty_search_tip),
                    stringResource(R.string.empty_clear_filters),
                    onClearAllFilters,
                )
                selectedTab == StatusTab.ALL -> listOf(
                    stringResource(R.string.empty_downloads_title),
                    stringResource(R.string.empty_downloads_tip),
                    stringResource(R.string.empty_paste_link),
                    onPasteLinkClick,
                )
                selectedTab == StatusTab.ACTIVE -> listOf(
                    stringResource(R.string.empty_active_title),
                    stringResource(R.string.empty_active_tip),
                    stringResource(R.string.empty_add_button),
                    onAddClick,
                )
                selectedTab == StatusTab.SCHEDULED -> listOf(
                    stringResource(R.string.empty_scheduled_title),
                    stringResource(R.string.empty_scheduled_tip),
                    stringResource(R.string.empty_schedule_settings),
                    onOpenScheduleSettings,
                )
                selectedTab == StatusTab.COMPLETED -> listOf(
                    stringResource(R.string.empty_completed_title),
                    stringResource(R.string.empty_completed_tip),
                    stringResource(R.string.empty_view_all),
                    onShowAllTab,
                )
                selectedTab == StatusTab.FAILED -> listOf(
                    stringResource(R.string.empty_failed_title),
                    stringResource(R.string.empty_failed_tip),
                    stringResource(R.string.empty_view_all),
                    onShowAllTab,
                )
                else -> listOf(
                    stringResource(R.string.empty_downloads_title),
                    stringResource(R.string.empty_downloads_tip),
                    stringResource(R.string.empty_paste_link),
                    onPasteLinkClick,
                )
            }
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                @Suppress("UNCHECKED_CAST")
                EmptyState(
                    icon = ImageVector.vectorResource(R.drawable.ic_download),
                    title = emptyTitle as String,
                    subtitle = emptyTip as String,
                    actionLabel = actionLabel as String,
                    onAction = onEmptyAction as () -> Unit,
                )
            }
        } else {
            var tabFirstLoadDone by remember(selectedTab) { mutableStateOf(reduceMotion) }
            LaunchedEffect(selectedTab, items.isNotEmpty()) {
                if (!reduceMotion && items.isNotEmpty() && !tabFirstLoadDone) {
                    delay((BullMotion.MaxStaggerItems * BullMotion.StaggerDelayMs).toLong() + 240L)
                    tabFirstLoadDone = true
                }
            }

            val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = Dimens.Space16,
                    end = Dimens.Space16,
                    top = Dimens.Space4,
                    bottom = navBarBottom + Dimens.DownloadListBottomClearance,
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
            ) {
                itemsIndexed(
                    items = items,
                    key = { _, item -> item.task.id },
                ) { index, item ->
                    val itemModifier = Modifier.animateItem(
                        fadeInSpec = if (reduceMotion) {
                            BullMotion.reducedFadeTween(animationMode)
                        } else {
                            BullMotion.containerTween(BullMotion.DurationListStateMs)
                        },
                        placementSpec = if (reduceMotion) null else BullMotion.gentleSpring(),
                        fadeOutSpec = if (reduceMotion) {
                            BullMotion.reducedFadeTween(animationMode)
                        } else {
                            BullMotion.feedbackTween(BullMotion.DurationShortMs)
                        },
                    )

                    var visible by remember(selectedTab, item.task.id) {
                        mutableStateOf(reduceMotion || tabFirstLoadDone)
                    }
                    LaunchedEffect(selectedTab, item.task.id, reduceMotion) {
                        if (!reduceMotion && !visible) {
                            val staggerMs = if (!tabFirstLoadDone) {
                                (index.coerceAtMost(BullMotion.MaxStaggerItems - 1) * BullMotion.StaggerDelayMs).toLong()
                            } else {
                                0L
                            }
                            if (staggerMs > 0L) delay(staggerMs)
                            visible = true
                        }
                    }
                    val alpha by animateFloatAsState(
                        targetValue = if (visible) 1f else 0f,
                        animationSpec = BullMotion.containerTween(BullMotion.DurationListStateMs),
                        label = "item_entrance_${item.task.id}",
                    )
                    val slideY by animateFloatAsState(
                        targetValue = if (visible || reduceMotion) 0f else 18f,
                        animationSpec = BullMotion.containerTween(BullMotion.DurationListStateMs),
                        label = "item_slide_${item.task.id}",
                    )

                    DownloadListItem(
                        item = item,
                        isSelected = if (isSelectionMode) {
                            item.task.id in selectedIds
                        } else {
                            selectedDownloadId == item.task.id
                        },
                        scheduleStartLabel = scheduleStartLabel,
                        isSelectionMode = isSelectionMode,
                        isHighlighted = item.task.id == highlightedDownloadId,
                        showPrimaryActionLabel = showPrimaryActionLabel,
                        searchQuery = searchQuery,
                        onClick = onClick,
                        onToggleSelect = onToggleSelect,
                        onPause = onPause,
                        onResume = onResume,
                        onStartNow = onStartNow,
                        onRetry = onRetry,
                        onRequestCancel = onRequestCancel,
                        onRequestDelete = onRequestDelete,
                        onOpen = onOpenFile,
                        onShowInFolder = onShowInFolder,
                        onShare = onShare,
                        onCopyLink = onCopyLink,
                        onRedownload = onRedownload,
                        onChangeFolder = onChangeFolder,
                        onCheckConnection = onCheckConnection,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        modifier = itemModifier.graphicsLayer {
                            this.alpha = alpha
                            translationY = slideY
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SortFilterBottomSheet(
    selectedSort: SortOrder,
    selectedCategory: Category?,
    onSelectSort: (SortOrder) -> Unit,
    onSelectCategory: (Category?) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBullHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sortOptions = listOf(
        SortOrder.NEWEST_FIRST to R.string.sort_newest,
        SortOrder.OLDEST_FIRST to R.string.sort_oldest,
        SortOrder.NAME_AZ to R.string.sort_name_az,
        SortOrder.LARGEST_FIRST to R.string.sort_largest,
    )
    val categories = listOf<Pair<Category?, Int>>(
        null to R.string.category_all,
        Category.VIDEO to R.string.category_video,
        Category.AUDIO to R.string.category_audio,
        Category.IMAGE to R.string.category_image,
        Category.DOCUMENT to R.string.category_document,
        Category.ARCHIVE to R.string.category_archive,
        Category.APK to R.string.category_apk,
        Category.TORRENT to R.string.category_torrent,
        Category.OTHER to R.string.category_other,
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.Space16)
                .padding(bottom = Dimens.Space24),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.sort_filter_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                if (selectedSort != SortOrder.NEWEST_FIRST || selectedCategory != null) {
                    val resetSource = remember { MutableInteractionSource() }
                    TextButton(
                        onClick = {
                            haptics.perform(BullHapticEvent.Tap)
                            onReset()
                            onDismiss()
                        },
                        interactionSource = resetSource,
                        modifier = Modifier.pressScale(resetSource),
                    ) {
                        Text(stringResource(R.string.action_clear))
                    }
                }
            }

            Text(
                text = stringResource(R.string.sort_by_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
            ) {
                sortOptions.forEach { (order, labelRes) ->
                    val source = remember { MutableInteractionSource() }
                    val isSelected = selectedSort == order
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            haptics.perform(BullHapticEvent.Tap)
                            onSelectSort(order)
                            onDismiss()
                        },
                        label = { Text(stringResource(labelRes)) },
                        leadingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(Dimens.IconSizeSmall),
                                )
                            }
                        } else {
                            null
                        },
                        interactionSource = source,
                        modifier = Modifier.pressScale(source),
                    )
                }
            }

            HorizontalDivider()

            Text(
                text = stringResource(R.string.filter_category_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
            ) {
                categories.forEach { (category, labelRes) ->
                    val source = remember { MutableInteractionSource() }
                    val isSelected = selectedCategory == category
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            haptics.perform(BullHapticEvent.Tap)
                            onSelectCategory(category)
                            onDismiss()
                        },
                        label = { Text(stringResource(labelRes)) },
                        leadingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(Dimens.IconSizeSmall),
                                )
                            }
                        } else {
                            null
                        },
                        interactionSource = source,
                        modifier = Modifier.pressScale(source),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickSettingsBottomSheet(
    wifiOnly: Boolean,
    speedLimitBytesPerSec: Long,
    simultaneousDownloads: Int,
    onWifiOnlyChanged: (Boolean) -> Unit,
    onSpeedLimitChanged: (Long) -> Unit,
    onSimultaneousChanged: (Int) -> Unit,
    onPauseAll: () -> Unit,
    onResumeAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBullHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isUnlimited = speedLimitBytesPerSec <= 0L
    val defaultLimitBytes = 2L * 1024L * 1024L
    val minLimitKb = 128f
    val maxLimitKb = 20_480f
    val sliderKb = if (isUnlimited) {
        2048f
    } else {
        (speedLimitBytesPerSec / 1024f).coerceIn(minLimitKb, maxLimitKb)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.Space16)
                .padding(bottom = Dimens.Space24),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
        ) {
            Text(
                text = stringResource(R.string.menu_quick_settings),
                style = MaterialTheme.typography.titleLarge,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.MinTouchTarget),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.settings_wifi_only),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Switch(
                    checked = wifiOnly,
                    onCheckedChange = { enabled ->
                        haptics.perform(BullHapticEvent.Toggle)
                        onWifiOnlyChanged(enabled)
                    },
                )
            }

            HorizontalDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.MinTouchTarget),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_speed_limit),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = if (isUnlimited) {
                            stringResource(R.string.settings_speed_unlimited)
                        } else {
                            Formatters.formatSpeed(speedLimitBytesPerSec)
                        },
                        style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
                ) {
                    Text(
                        text = stringResource(R.string.settings_speed_unlimited),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Switch(
                        checked = isUnlimited,
                        onCheckedChange = { unlimited ->
                            haptics.perform(BullHapticEvent.Toggle)
                            onSpeedLimitChanged(if (unlimited) 0L else defaultLimitBytes)
                        },
                    )
                }
            }
            if (!isUnlimited) {
                Slider(
                    value = sliderKb,
                    onValueChange = { kb ->
                        val roundedKb = (kb / 128f).roundToInt() * 128L
                        onSpeedLimitChanged((roundedKb * 1024L).coerceAtLeast(128L * 1024L))
                    },
                    valueRange = minLimitKb..maxLimitKb,
                )
            }

            HorizontalDivider()

            Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.settings_simultaneous),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = simultaneousDownloads.toString(),
                        style = MaterialTheme.typography.titleSmall.withTabularNumerals(),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = simultaneousDownloads.toFloat(),
                    onValueChange = { v -> onSimultaneousChanged(v.roundToInt().coerceIn(1, 5)) },
                    valueRange = 1f..5f,
                    steps = 3,
                )
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
            ) {
                val pauseSource = remember { MutableInteractionSource() }
                val resumeSource = remember { MutableInteractionSource() }
                OutlinedButton(
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        onPauseAll()
                        onDismiss()
                    },
                    interactionSource = pauseSource,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(pauseSource),
                ) {
                    Text(stringResource(R.string.menu_pause_all))
                }
                OutlinedButton(
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        onResumeAll()
                        onDismiss()
                    },
                    interactionSource = resumeSource,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(resumeSource),
                ) {
                    Text(stringResource(R.string.menu_resume_all))
                }
            }
        }
    }
}
