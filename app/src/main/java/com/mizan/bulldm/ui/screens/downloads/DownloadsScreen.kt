package com.mizan.bulldm.ui.screens.downloads

import android.Manifest
import android.content.ActivityNotFoundException
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.mizan.bulldm.R
import com.mizan.bulldm.core.model.DownloadTask
import com.mizan.bulldm.ui.components.EmptyState
import com.mizan.bulldm.ui.screens.add.AddDownloadSheet
import com.mizan.bulldm.ui.theme.BullMotion
import com.mizan.bulldm.ui.theme.Dimens
import com.mizan.bulldm.ui.theme.LocalReduceMotion
import kotlinx.coroutines.delay

@Composable
fun DownloadsScreen(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DownloadsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val noAppError = stringResource(R.string.error_no_app_to_open)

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
                is DownloadsEvent.OpenFile -> {
                    try {
                        context.startActivity(event.intent)
                    } catch (_: ActivityNotFoundException) {
                        snackbarHostState.showSnackbar(noAppError)
                    }
                }
            }
        }
    }

    DownloadsScreenContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onOpenSettings = onOpenSettings,
        onAddClick = viewModel::onAddClick,
        onPause = viewModel::onPause,
        onResume = viewModel::onResume,
        onRetry = viewModel::onRetry,
        onOpenFile = viewModel::onOpenFile,
        modifier = modifier,
    )

    if (uiState.showAddSheet) {
        AddDownloadSheet(
            onDismiss = viewModel::onDismissAddSheet,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun DownloadsScreenContent(
    uiState: DownloadsUiState,
    snackbarHostState: SnackbarHostState,
    onOpenSettings: () -> Unit,
    onAddClick: () -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onRetry: (String) -> Unit,
    onOpenFile: (DownloadTask) -> Unit,
    modifier: Modifier = Modifier,
) {
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val isExpandedWidth = adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND,
    )
    val isCompactHeight = !adaptiveInfo.windowSizeClass.isHeightAtLeastBreakpoint(
        WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND,
    )

    val scrollBehavior = if (isCompactHeight) {
        TopAppBarDefaults.pinnedScrollBehavior()
    } else {
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    }

    var menuExpanded by rememberSaveable { mutableStateOf(false) }
    val fabInteractionSource = remember { MutableInteractionSource() }
    val isFabPressed by fabInteractionSource.collectIsPressedAsState()
    val reduceMotion = LocalReduceMotion.current
    val fabScale by animateFloatAsState(
        targetValue = if (isFabPressed && !reduceMotion) 0.94f else 1f,
        animationSpec = BullMotion.feedbackTween(120),
        label = "fab_press_scale",
    )

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddClick,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                    )
                },
                text = { Text(stringResource(R.string.fab_add)) },
                interactionSource = fabInteractionSource,
                modifier = Modifier.graphicsLayer {
                    scaleX = fabScale
                    scaleY = fabScale
                },
            )
        },
        topBar = {
            val actions: @Composable () -> Unit = {
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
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
        },
    ) { innerPadding ->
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
                            DownloadsListOrEmpty(
                                items = uiState.items,
                                onPause = onPause,
                                onResume = onResume,
                                onRetry = onRetry,
                                onOpenFile = onOpenFile,
                            )
                        }
                    }
                },
                detailPane = {
                    AnimatedPane {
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
                },
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                DownloadsListOrEmpty(
                    items = uiState.items,
                    onPause = onPause,
                    onResume = onResume,
                    onRetry = onRetry,
                    onOpenFile = onOpenFile,
                )
            }
        }
    }
}

@Composable
private fun DownloadsListOrEmpty(
    items: List<DownloadItemUi>,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onRetry: (String) -> Unit,
    onOpenFile: (DownloadTask) -> Unit,
) {
    if (items.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            EmptyState(
                icon = ImageVector.vectorResource(R.drawable.ic_download),
                title = stringResource(R.string.empty_downloads_title),
            )
        }
        return
    }

    val reduceMotion = LocalReduceMotion.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Dimens.Space16,
            end = Dimens.Space16,
            top = Dimens.Space8,
            bottom = navBarBottom + 88.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        itemsIndexed(
            items = items,
            key = { _, item -> item.task.id },
        ) { index, item ->
            var visible by remember(item.task.id) { mutableStateOf(reduceMotion) }
            LaunchedEffect(item.task.id, reduceMotion) {
                if (!reduceMotion && !visible) {
                    val staggerMs = (index.coerceAtMost(7) * 30L)
                    if (staggerMs > 0L) delay(staggerMs)
                    visible = true
                }
            }
            val alpha by animateFloatAsState(
                targetValue = if (visible) 1f else 0f,
                animationSpec = BullMotion.containerTween(220),
                label = "item_entrance_${item.task.id}",
            )

            DownloadListItem(
                item = item,
                onPause = onPause,
                onResume = onResume,
                onRetry = onRetry,
                onOpen = onOpenFile,
                modifier = Modifier
                    .animateItem(
                        placementSpec = BullMotion.defaultSpring(),
                    )
                    .graphicsLayer { this.alpha = alpha },
            )
        }
    }
}
