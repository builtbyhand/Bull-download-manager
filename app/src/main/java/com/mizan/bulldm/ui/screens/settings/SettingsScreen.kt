package com.mizan.bulldm.ui.screens.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mizan.bulldm.R
import com.mizan.bulldm.core.model.AccentColor
import com.mizan.bulldm.core.model.AnimationMode
import com.mizan.bulldm.core.model.ThemeMode
import com.mizan.bulldm.core.util.Formatters
import com.mizan.bulldm.ui.components.BullAlertDialog
import com.mizan.bulldm.ui.theme.BullHapticEvent
import com.mizan.bulldm.ui.theme.BullMotion
import com.mizan.bulldm.ui.theme.Dimens
import com.mizan.bulldm.ui.theme.LocalAnimationMode
import com.mizan.bulldm.ui.theme.LocalReduceMotion
import com.mizan.bulldm.ui.theme.accentSwatchColor
import com.mizan.bulldm.ui.theme.pressScale
import com.mizan.bulldm.ui.theme.rememberBullHaptics
import com.mizan.bulldm.ui.theme.withTabularNumerals
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val SpeedLimitOptionsBytesPerSec = listOf(
    0L,
    256L * 1024L,
    512L * 1024L,
    1024L * 1024L,
    2L * 1024L * 1024L,
    5L * 1024L * 1024L,
    10L * 1024L * 1024L,
)

private val TorrentUploadLimitOptionsBytesPerSec = listOf(
    0L,
    50L * 1024L,
    100L * 1024L,
    500L * 1024L,
    1024L * 1024L,
)

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenTips: () -> Unit = {},
    onShowWelcomeAgain: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val resetDoneMessage = stringResource(R.string.settings_reset_all_done)
    val undoLabel = stringResource(R.string.action_undo)

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                SettingsEvent.ShowResetUndo -> {
                    val result = snackbarHostState.showSnackbar(
                        message = resetDoneMessage,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.onUndoResetAllSettings()
                    }
                }
            }
        }
    }
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            viewModel.onSaveTreeUriChanged(uri.toString())
        }
    }

    SettingsScreenContent(
        uiState = uiState,
        onBack = onBack,
        onSimultaneousDownloadsChanged = viewModel::onSimultaneousDownloadsChanged,
        onConnectionsPerDownloadChanged = viewModel::onConnectionsPerDownloadChanged,
        onSpeedLimitChanged = viewModel::onSpeedLimitChanged,
        onWifiOnlyChanged = viewModel::onWifiOnlyChanged,
        onResumeOnAppOpenChanged = viewModel::onResumeOnAppOpenChanged,
        onResetSaveLocation = { viewModel.onSaveTreeUriChanged(null) },
        onChooseSaveLocation = { folderPickerLauncher.launch(null) },
        onDetectCopiedLinksChanged = viewModel::onDetectCopiedLinksChanged,
        onTorrentUploadLimitChanged = viewModel::onTorrentUploadLimitChanged,
        onShowIpWarningAgain = viewModel::onShowIpWarningAgain,
        onOpenNotifications = {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
            context.startActivity(intent)
        },
        onOpenBatteryOptimization = {
            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            runCatching { context.startActivity(intent) }
        },
        onThemeModeSelected = viewModel::onThemeModeSelected,
        onDynamicColorChanged = viewModel::onDynamicColorChanged,
        onAccentColorSelected = viewModel::onAccentColorSelected,
        onAnimationModeSelected = viewModel::onAnimationModeSelected,
        onHapticsEnabledChanged = viewModel::onHapticsEnabledChanged,
        onOpenLanguage = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val intent = Intent(Settings.ACTION_APP_LOCALE_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
                runCatching { context.startActivity(intent) }
            }
        },
        onOpenSchedule = onOpenSchedule,
        onResetHostLimits = viewModel::onResetHostLimits,
        onOpenAbout = onOpenAbout,
        snackbarHostState = snackbarHostState,
        onOpenTips = onOpenTips,
        onShowWelcomeAgain = onShowWelcomeAgain,
        onResetAllSettings = viewModel::onResetAllSettings,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreenContent(
    uiState: SettingsUiState,
    onBack: () -> Unit,
    onSimultaneousDownloadsChanged: (Int) -> Unit,
    onConnectionsPerDownloadChanged: (Int) -> Unit,
    onSpeedLimitChanged: (Long) -> Unit,
    onWifiOnlyChanged: (Boolean) -> Unit,
    onResumeOnAppOpenChanged: (Boolean) -> Unit,
    onResetSaveLocation: () -> Unit,
    onChooseSaveLocation: () -> Unit,
    onDetectCopiedLinksChanged: (Boolean) -> Unit,
    onTorrentUploadLimitChanged: (Long) -> Unit,
    onShowIpWarningAgain: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenBatteryOptimization: () -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit,
    onAccentColorSelected: (AccentColor) -> Unit,
    onAnimationModeSelected: (AnimationMode) -> Unit,
    onHapticsEnabledChanged: (Boolean) -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenSchedule: () -> Unit,
    onResetHostLimits: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onOpenTips: () -> Unit = {},
    onShowWelcomeAgain: () -> Unit = {},
    onResetAllSettings: () -> Unit = {},
) {
    val haptics = rememberBullHaptics()
    val reduceMotion = LocalReduceMotion.current
    val animationMode = LocalAnimationMode.current
    var showSimultaneousDialog by rememberSaveable { mutableStateOf(false) }
    var showConnectionsDialog by rememberSaveable { mutableStateOf(false) }
    var showSpeedLimitDialog by rememberSaveable { mutableStateOf(false) }
    var showUploadLimitDialog by rememberSaveable { mutableStateOf(false) }
    var showSaveLocationDialog by rememberSaveable { mutableStateOf(false) }
    var showThemeDialog by rememberSaveable { mutableStateOf(false) }
    var showAnimationsDialog by rememberSaveable { mutableStateOf(false) }
    var showResetHostLimitsDialog by rememberSaveable { mutableStateOf(false) }
    var showResetAllDialog by rememberSaveable { mutableStateOf(false) }
    var advancedExpanded by rememberSaveable { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val ipWarningResetMessage = stringResource(R.string.settings_show_ip_warning_done)
    val hostLimitsResetMessage = stringResource(R.string.settings_reset_host_limits_done)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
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
                },
            )
        },
    ) { innerPadding ->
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
                    .padding(vertical = Dimens.Space8),
            ) {
                SectionHeader(
                    title = stringResource(R.string.settings_section_downloads),
                    icon = ImageVector.vectorResource(R.drawable.ic_download),
                )

                val simSource = remember { MutableInteractionSource() }
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(simSource)
                        .clickable(
                            interactionSource = simSource,
                            indication = LocalIndication.current,
                        ) {
                            haptics.perform(BullHapticEvent.Tap)
                            showSimultaneousDialog = true
                        },
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.settings_simultaneous_title),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = "${uiState.simultaneousDownloads} · ${stringResource(R.string.settings_simultaneous_helper)}",
                            style = MaterialTheme.typography.bodyMedium.withTabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )

                val connSource = remember { MutableInteractionSource() }
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(connSource)
                        .clickable(
                            interactionSource = connSource,
                            indication = LocalIndication.current,
                        ) {
                            haptics.perform(BullHapticEvent.Tap)
                            showConnectionsDialog = true
                        },
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.settings_connections_title),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = "${uiState.connectionsPerDownload} · ${stringResource(R.string.settings_connections_helper)}",
                            style = MaterialTheme.typography.bodyMedium.withTabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )

                val resumeRowSource = remember { MutableInteractionSource() }
                val resumeSwitchSource = remember { MutableInteractionSource() }
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(resumeRowSource)
                        .clickable(
                            interactionSource = resumeRowSource,
                            indication = LocalIndication.current,
                        ) {
                            val next = !uiState.resumeOnAppOpen
                            haptics.performToggle(next)
                            onResumeOnAppOpenChanged(next)
                        },
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.settings_resume_on_open_title),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = stringResource(R.string.settings_resume_on_open_helper),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = uiState.resumeOnAppOpen,
                            onCheckedChange = {
                                haptics.performToggle(it)
                                onResumeOnAppOpenChanged(it)
                            },
                            interactionSource = resumeSwitchSource,
                            modifier = Modifier.pressScale(resumeSwitchSource),
                        )
                    },
                )

                val detectRowSource = remember { MutableInteractionSource() }
                val detectSwitchSource = remember { MutableInteractionSource() }
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(detectRowSource)
                        .clickable(
                            interactionSource = detectRowSource,
                            indication = LocalIndication.current,
                        ) {
                            val next = !uiState.detectCopiedLinks
                            haptics.performToggle(next)
                            onDetectCopiedLinksChanged(next)
                        },
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.settings_detect_copied_links_title),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = stringResource(R.string.settings_detect_copied_links_helper),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = uiState.detectCopiedLinks,
                            onCheckedChange = {
                                haptics.performToggle(it)
                                onDetectCopiedLinksChanged(it)
                            },
                            interactionSource = detectSwitchSource,
                            modifier = Modifier.pressScale(detectSwitchSource),
                        )
                    },
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = Dimens.Space16, vertical = Dimens.Space8),
                )

                SectionHeader(
                    title = stringResource(R.string.settings_section_network),
                    icon = Icons.Rounded.Settings,
                )

                val wifiRowSource = remember { MutableInteractionSource() }
                val wifiSwitchSource = remember { MutableInteractionSource() }
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(wifiRowSource)
                        .clickable(
                            interactionSource = wifiRowSource,
                            indication = LocalIndication.current,
                        ) {
                            val next = !uiState.wifiOnly
                            haptics.performToggle(next)
                            onWifiOnlyChanged(next)
                        },
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.settings_wifi_only_title),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = stringResource(R.string.settings_wifi_only_helper),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = uiState.wifiOnly,
                            onCheckedChange = {
                                haptics.performToggle(it)
                                onWifiOnlyChanged(it)
                            },
                            interactionSource = wifiSwitchSource,
                            modifier = Modifier.pressScale(wifiSwitchSource),
                        )
                    },
                )

                val speedSource = remember { MutableInteractionSource() }
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(speedSource)
                        .clickable(
                            interactionSource = speedSource,
                            indication = LocalIndication.current,
                        ) {
                            haptics.perform(BullHapticEvent.Tap)
                            showSpeedLimitDialog = true
                        },
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.settings_speed_limit_title),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    supportingContent = {
                        val speedText = if (uiState.speedLimitBytesPerSec <= 0L) {
                            stringResource(R.string.settings_speed_unlimited)
                        } else {
                            Formatters.formatSpeed(uiState.speedLimitBytesPerSec)
                        }
                        Text(
                            text = "$speedText · ${stringResource(R.string.settings_speed_limit_helper)}",
                            style = MaterialTheme.typography.bodyMedium.withTabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )

                val uploadLimitText = if (uiState.torrentUploadLimitBytesPerSec <= 0L) {
                    stringResource(R.string.settings_speed_unlimited)
                } else {
                    Formatters.formatSpeed(uiState.torrentUploadLimitBytesPerSec)
                }
                val uploadLimitSource = remember { MutableInteractionSource() }
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(uploadLimitSource)
                        .clickable(
                            interactionSource = uploadLimitSource,
                            indication = LocalIndication.current,
                        ) {
                            haptics.perform(BullHapticEvent.Tap)
                            showUploadLimitDialog = true
                        },
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.settings_upload_limit_title),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = "$uploadLimitText · ${stringResource(R.string.settings_upload_limit_helper)}",
                            style = MaterialTheme.typography.bodyMedium.withTabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )

                val ipWarningSource = remember { MutableInteractionSource() }
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(ipWarningSource)
                        .clickable(
                            interactionSource = ipWarningSource,
                            indication = LocalIndication.current,
                        ) {
                            haptics.perform(BullHapticEvent.Tap)
                            onShowIpWarningAgain()
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(ipWarningResetMessage)
                            }
                        },
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.settings_show_ip_warning_title),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = stringResource(R.string.settings_show_ip_warning_helper),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = Dimens.Space16, vertical = Dimens.Space8),
                )

                SectionHeader(
                    title = stringResource(R.string.settings_section_schedule),
                    icon = ImageVector.vectorResource(R.drawable.ic_schedule),
                )

                val scheduleSource = remember { MutableInteractionSource() }
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(scheduleSource)
                        .clickable(
                            interactionSource = scheduleSource,
                            indication = LocalIndication.current,
                        ) {
                            haptics.perform(BullHapticEvent.Tap)
                            onOpenSchedule()
                        },
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.settings_schedule_title),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = "${uiState.scheduleSummary.ifEmpty { stringResource(R.string.settings_schedule_off) }} · ${stringResource(R.string.settings_schedule_helper)}",
                            style = MaterialTheme.typography.bodyMedium.withTabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                        )
                    },
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = Dimens.Space16, vertical = Dimens.Space8),
                )

                SectionHeader(
                    title = stringResource(R.string.settings_section_appearance),
                    icon = ImageVector.vectorResource(R.drawable.ic_palette),
                )

                val themeLabel = when (uiState.themeMode) {
                    ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_system)
                    ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light)
                    ThemeMode.DARK -> stringResource(R.string.settings_theme_dark)
                }

                val themeSource = remember { MutableInteractionSource() }
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(themeSource)
                        .clickable(
                            interactionSource = themeSource,
                            indication = LocalIndication.current,
                        ) {
                            haptics.perform(BullHapticEvent.Tap)
                            showThemeDialog = true
                        },
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.settings_theme_title),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = themeLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val dynRowSource = remember { MutableInteractionSource() }
                    val dynSwitchSource = remember { MutableInteractionSource() }
                    ListItem(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimens.MinTouchTarget)
                            .pressScale(dynRowSource)
                            .clickable(
                                interactionSource = dynRowSource,
                                indication = LocalIndication.current,
                            ) {
                                val next = !uiState.dynamicColor
                                haptics.performToggle(next)
                                onDynamicColorChanged(next)
                            },
                        headlineContent = {
                            Text(
                                text = stringResource(R.string.settings_dynamic_color_title),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                        supportingContent = {
                            Text(
                                text = stringResource(R.string.settings_dynamic_color_helper),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        trailingContent = {
                            Switch(
                                checked = uiState.dynamicColor,
                                onCheckedChange = {
                                    haptics.performToggle(it)
                                    onDynamicColorChanged(it)
                                },
                                interactionSource = dynSwitchSource,
                                modifier = Modifier.pressScale(dynSwitchSource),
                            )
                        },
                    )
                }

                AccentColorRow(
                    selectedAccent = uiState.accentColor,
                    isDynamicColorActive = uiState.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                    themeMode = uiState.themeMode,
                    onAccentSelected = {
                        haptics.perform(BullHapticEvent.Tap)
                        onAccentColorSelected(it)
                    },
                )

                val animationsLabel = when (uiState.animationMode) {
                    AnimationMode.SYSTEM -> stringResource(R.string.settings_animations_system)
                    AnimationMode.FULL -> stringResource(R.string.settings_animations_full)
                    AnimationMode.REDUCED -> stringResource(R.string.settings_animations_reduced)
                    AnimationMode.OFF -> stringResource(R.string.settings_animations_off)
                }

                val animRowSource = remember { MutableInteractionSource() }
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(animRowSource)
                        .clickable(
                            interactionSource = animRowSource,
                            indication = LocalIndication.current,
                        ) {
                            haptics.perform(BullHapticEvent.Tap)
                            showAnimationsDialog = true
                        },
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.settings_animations_title),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = animationsLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )

                val hapticsRowSource = remember { MutableInteractionSource() }
                val hapticsSwitchSource = remember { MutableInteractionSource() }
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(hapticsRowSource)
                        .clickable(
                            interactionSource = hapticsRowSource,
                            indication = LocalIndication.current,
                        ) {
                            val next = !uiState.hapticsEnabled
                            if (next) haptics.performToggle(true)
                            onHapticsEnabledChanged(next)
                        },
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.settings_haptics_title),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = stringResource(R.string.settings_haptics_helper),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = uiState.hapticsEnabled,
                            onCheckedChange = {
                                if (it) haptics.performToggle(true)
                                onHapticsEnabledChanged(it)
                            },
                            interactionSource = hapticsSwitchSource,
                            modifier = Modifier.pressScale(hapticsSwitchSource),
                        )
                    },
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val langSource = remember { MutableInteractionSource() }
                    ListItem(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimens.MinTouchTarget)
                            .pressScale(langSource)
                            .clickable(
                                interactionSource = langSource,
                                indication = LocalIndication.current,
                            ) {
                                haptics.perform(BullHapticEvent.Tap)
                                onOpenLanguage()
                            },
                        headlineContent = {
                            Text(
                                text = stringResource(R.string.settings_language_title),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                        supportingContent = {
                            Text(
                                text = uiState.currentLanguageName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        trailingContent = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                            )
                        },
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = Dimens.Space16, vertical = Dimens.Space8),
                )

                SectionHeader(
                    title = stringResource(R.string.settings_section_storage),
                    icon = ImageVector.vectorResource(R.drawable.ic_folder),
                )

                val saveLocSource = remember { MutableInteractionSource() }
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(saveLocSource)
                        .clickable(
                            interactionSource = saveLocSource,
                            indication = LocalIndication.current,
                        ) {
                            haptics.perform(BullHapticEvent.Tap)
                            showSaveLocationDialog = true
                        },
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.settings_save_location_title),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = "${uiState.saveLocationName ?: stringResource(R.string.settings_save_location_default)} · ${stringResource(R.string.settings_save_location_helper)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = Dimens.Space16, vertical = Dimens.Space8),
                )

                val advHeaderSource = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(advHeaderSource)
                        .clickable(
                            interactionSource = advHeaderSource,
                            indication = LocalIndication.current,
                        ) {
                            haptics.perform(BullHapticEvent.Tap)
                            advancedExpanded = !advancedExpanded
                        }
                        .padding(horizontal = Dimens.Space16, vertical = Dimens.Space8),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(Dimens.IconSizeSmall),
                        )
                        Text(
                            text = stringResource(R.string.settings_section_advanced),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Icon(
                        imageVector = if (advancedExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }

                AnimatedVisibility(
                    visible = advancedExpanded,
                    enter = if (reduceMotion) {
                        fadeIn(BullMotion.reducedFadeTween(animationMode))
                    } else {
                        expandVertically(BullMotion.containerTween(BullMotion.DurationPanelEnterMs)) +
                            fadeIn(BullMotion.containerTween(BullMotion.DurationFastEnterMs))
                    },
                    exit = if (reduceMotion) {
                        fadeOut(BullMotion.reducedFadeTween(animationMode))
                    } else {
                        shrinkVertically(BullMotion.feedbackTween(BullMotion.DurationFastExitMs)) +
                            fadeOut(BullMotion.feedbackTween(BullMotion.DurationShortMs))
                    },
                ) {
                    Column {
                        val notifSource = remember { MutableInteractionSource() }
                        ListItem(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Dimens.MinTouchTarget)
                                .pressScale(notifSource)
                                .clickable(
                                    interactionSource = notifSource,
                                    indication = LocalIndication.current,
                                ) {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onOpenNotifications()
                                },
                            headlineContent = {
                                Text(
                                    text = stringResource(R.string.settings_notifications_title),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            },
                            supportingContent = {
                                Text(
                                    text = stringResource(R.string.settings_notifications_helper),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = null,
                                )
                            },
                            trailingContent = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                )
                            },
                        )

                        val batterySource = remember { MutableInteractionSource() }
                        ListItem(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Dimens.MinTouchTarget)
                                .pressScale(batterySource)
                                .clickable(
                                    interactionSource = batterySource,
                                    indication = LocalIndication.current,
                                ) {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onOpenBatteryOptimization()
                                },
                            headlineContent = {
                                Text(
                                    text = stringResource(R.string.settings_battery_optimization_title),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            },
                            supportingContent = {
                                Text(
                                    text = stringResource(R.string.settings_battery_optimization_summary),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            trailingContent = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                )
                            },
                        )

                        val resetHostSource = remember { MutableInteractionSource() }
                        ListItem(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Dimens.MinTouchTarget)
                                .pressScale(resetHostSource)
                                .clickable(
                                    interactionSource = resetHostSource,
                                    indication = LocalIndication.current,
                                ) {
                                    haptics.perform(BullHapticEvent.Tap)
                                    showResetHostLimitsDialog = true
                                },
                            headlineContent = {
                                Text(
                                    text = stringResource(R.string.settings_reset_host_limits_title),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            },
                            supportingContent = {
                                Text(
                                    text = if (uiState.learnedHostLimitsCount == 0) {
                                        stringResource(R.string.settings_reset_host_limits_none)
                                    } else {
                                        pluralStringResource(
                                            R.plurals.settings_reset_host_limits_count,
                                            uiState.learnedHostLimitsCount,
                                            uiState.learnedHostLimitsCount,
                                        )
                                    },
                                    style = MaterialTheme.typography.bodyMedium.withTabularNumerals(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                        )

                        val resetAllSource = remember { MutableInteractionSource() }
                        ListItem(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Dimens.MinTouchTarget)
                                .pressScale(resetAllSource)
                                .clickable(
                                    interactionSource = resetAllSource,
                                    indication = LocalIndication.current,
                                ) {
                                    haptics.perform(BullHapticEvent.Tap)
                                    showResetAllDialog = true
                                },
                            headlineContent = {
                                Text(
                                    text = stringResource(R.string.settings_reset_all_title),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            },
                            supportingContent = {
                                Text(
                                    text = stringResource(R.string.settings_reset_all_helper),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = Dimens.Space16, vertical = Dimens.Space8),
                )

                SectionHeader(
                    title = stringResource(R.string.settings_section_about),
                    icon = Icons.Rounded.Info,
                )

                val tipsSource = remember { MutableInteractionSource() }
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(tipsSource)
                        .clickable(
                            interactionSource = tipsSource,
                            indication = LocalIndication.current,
                        ) {
                            haptics.perform(BullHapticEvent.Tap)
                            onOpenTips()
                        },
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.tips_title),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = stringResource(R.string.settings_tips_helper),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                        )
                    },
                )

                val welcomeAgainSource = remember { MutableInteractionSource() }
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(welcomeAgainSource)
                        .clickable(
                            interactionSource = welcomeAgainSource,
                            indication = LocalIndication.current,
                        ) {
                            haptics.perform(BullHapticEvent.Tap)
                            onShowWelcomeAgain()
                        },
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.settings_show_welcome_title),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = stringResource(R.string.settings_show_welcome_helper),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                        )
                    },
                )

                val aboutSource = remember { MutableInteractionSource() }
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(aboutSource)
                        .clickable(
                            interactionSource = aboutSource,
                            indication = LocalIndication.current,
                        ) {
                            haptics.perform(BullHapticEvent.Tap)
                            onOpenAbout()
                        },
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.settings_about_title),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                        )
                    },
                    trailingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                        )
                    },
                )
            }
        }
    }

    if (showSimultaneousDialog) {
        BullAlertDialog(
            onDismissRequest = { showSimultaneousDialog = false },
            title = { Text(stringResource(R.string.settings_simultaneous_title)) },
            text = {
                Column {
                    (1..5).forEach { count ->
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
                                    haptics.perform(BullHapticEvent.Tap)
                                    onSimultaneousDownloadsChanged(count)
                                    showSimultaneousDialog = false
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = uiState.simultaneousDownloads == count,
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onSimultaneousDownloadsChanged(count)
                                    showSimultaneousDialog = false
                                },
                            )
                            Spacer(modifier = Modifier.width(Dimens.Space8))
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.bodyLarge.withTabularNumerals(),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                val cancelSource = remember { MutableInteractionSource() }
                TextButton(
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        showSimultaneousDialog = false
                    },
                    interactionSource = cancelSource,
                    modifier = Modifier.pressScale(cancelSource),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showResetHostLimitsDialog) {
        BullAlertDialog(
            onDismissRequest = { showResetHostLimitsDialog = false },
            title = { Text(stringResource(R.string.settings_reset_host_limits_confirm_title)) },
            text = { Text(stringResource(R.string.settings_reset_host_limits_confirm_body)) },
            confirmButton = {
                val resetSource = remember { MutableInteractionSource() }
                TextButton(
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        showResetHostLimitsDialog = false
                        onResetHostLimits()
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(hostLimitsResetMessage)
                        }
                    },
                    interactionSource = resetSource,
                    modifier = Modifier.pressScale(resetSource),
                ) {
                    Text(stringResource(R.string.action_reset))
                }
            },
            dismissButton = {
                val cancelSource = remember { MutableInteractionSource() }
                TextButton(
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        showResetHostLimitsDialog = false
                    },
                    interactionSource = cancelSource,
                    modifier = Modifier.pressScale(cancelSource),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showConnectionsDialog) {
        var sliderValue by remember(uiState.connectionsPerDownload) {
            mutableIntStateOf(uiState.connectionsPerDownload)
        }
        BullAlertDialog(
            onDismissRequest = { showConnectionsDialog = false },
            title = { Text(stringResource(R.string.settings_connections_title)) },
            text = {
                Column {
                    Text(
                        text = sliderValue.toString(),
                        style = MaterialTheme.typography.titleMedium.withTabularNumerals(),
                    )
                    Slider(
                        value = sliderValue.toFloat(),
                        onValueChange = { sliderValue = it.roundToInt() },
                        valueRange = 1f..32f,
                        steps = 30,
                    )
                }
            },
            confirmButton = {
                val okSource = remember { MutableInteractionSource() }
                TextButton(
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        onConnectionsPerDownloadChanged(sliderValue)
                        showConnectionsDialog = false
                    },
                    interactionSource = okSource,
                    modifier = Modifier.pressScale(okSource),
                ) {
                    Text(stringResource(R.string.action_ok))
                }
            },
            dismissButton = {
                val cancelSource = remember { MutableInteractionSource() }
                TextButton(
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        showConnectionsDialog = false
                    },
                    interactionSource = cancelSource,
                    modifier = Modifier.pressScale(cancelSource),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showSpeedLimitDialog) {
        BullAlertDialog(
            onDismissRequest = { showSpeedLimitDialog = false },
            title = { Text(stringResource(R.string.settings_speed_limit_title)) },
            text = {
                Column {
                    SpeedLimitOptionsBytesPerSec.forEach { limit ->
                        val label = if (limit <= 0L) {
                            stringResource(R.string.settings_speed_unlimited)
                        } else {
                            Formatters.formatSpeed(limit)
                        }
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
                                    haptics.perform(BullHapticEvent.Tap)
                                    onSpeedLimitChanged(limit)
                                    showSpeedLimitDialog = false
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = uiState.speedLimitBytesPerSec == limit,
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onSpeedLimitChanged(limit)
                                    showSpeedLimitDialog = false
                                },
                            )
                            Spacer(modifier = Modifier.width(Dimens.Space8))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge.withTabularNumerals(),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                val cancelSource = remember { MutableInteractionSource() }
                TextButton(
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        showSpeedLimitDialog = false
                    },
                    interactionSource = cancelSource,
                    modifier = Modifier.pressScale(cancelSource),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showUploadLimitDialog) {
        BullAlertDialog(
            onDismissRequest = { showUploadLimitDialog = false },
            title = { Text(stringResource(R.string.settings_upload_limit_title)) },
            text = {
                Column {
                    TorrentUploadLimitOptionsBytesPerSec.forEach { limit ->
                        val label = if (limit <= 0L) {
                            stringResource(R.string.settings_speed_unlimited)
                        } else {
                            Formatters.formatSpeed(limit)
                        }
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
                                    haptics.perform(BullHapticEvent.Tap)
                                    onTorrentUploadLimitChanged(limit)
                                    showUploadLimitDialog = false
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = uiState.torrentUploadLimitBytesPerSec == limit,
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onTorrentUploadLimitChanged(limit)
                                    showUploadLimitDialog = false
                                },
                            )
                            Spacer(modifier = Modifier.width(Dimens.Space8))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge.withTabularNumerals(),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                val cancelSource = remember { MutableInteractionSource() }
                TextButton(
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        showUploadLimitDialog = false
                    },
                    interactionSource = cancelSource,
                    modifier = Modifier.pressScale(cancelSource),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showSaveLocationDialog) {
        BullAlertDialog(
            onDismissRequest = { showSaveLocationDialog = false },
            title = { Text(stringResource(R.string.settings_save_location_title)) },
            text = {
                Column {
                    val defaultSource = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimens.MinTouchTarget)
                            .pressScale(defaultSource)
                            .clickable(
                                interactionSource = defaultSource,
                                indication = LocalIndication.current,
                            ) {
                                haptics.perform(BullHapticEvent.Tap)
                                onResetSaveLocation()
                                showSaveLocationDialog = false
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = uiState.saveLocationName == null,
                            onClick = {
                                haptics.perform(BullHapticEvent.Tap)
                                onResetSaveLocation()
                                showSaveLocationDialog = false
                            },
                        )
                        Spacer(modifier = Modifier.width(Dimens.Space8))
                        Text(
                            text = stringResource(R.string.settings_save_location_default),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    val chooseSource = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimens.MinTouchTarget)
                            .pressScale(chooseSource)
                            .clickable(
                                interactionSource = chooseSource,
                                indication = LocalIndication.current,
                            ) {
                                haptics.perform(BullHapticEvent.Tap)
                                showSaveLocationDialog = false
                                onChooseSaveLocation()
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = uiState.saveLocationName != null,
                            onClick = {
                                haptics.perform(BullHapticEvent.Tap)
                                showSaveLocationDialog = false
                                onChooseSaveLocation()
                            },
                        )
                        Spacer(modifier = Modifier.width(Dimens.Space8))
                        Text(
                            text = stringResource(R.string.settings_save_location_choose),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            },
            confirmButton = {
                val cancelSource = remember { MutableInteractionSource() }
                TextButton(
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        showSaveLocationDialog = false
                    },
                    interactionSource = cancelSource,
                    modifier = Modifier.pressScale(cancelSource),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showThemeDialog) {
        BullAlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text(stringResource(R.string.settings_theme_title)) },
            text = {
                Column {
                    ThemeMode.entries.forEach { mode ->
                        val label = when (mode) {
                            ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_system)
                            ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light)
                            ThemeMode.DARK -> stringResource(R.string.settings_theme_dark)
                        }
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
                                    haptics.perform(BullHapticEvent.Tap)
                                    onThemeModeSelected(mode)
                                    showThemeDialog = false
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = uiState.themeMode == mode,
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onThemeModeSelected(mode)
                                    showThemeDialog = false
                                },
                            )
                            Spacer(modifier = Modifier.width(Dimens.Space8))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                val cancelSource = remember { MutableInteractionSource() }
                TextButton(
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        showThemeDialog = false
                    },
                    interactionSource = cancelSource,
                    modifier = Modifier.pressScale(cancelSource),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showAnimationsDialog) {
        val choices = listOf(
            AnimationMode.SYSTEM to stringResource(R.string.settings_animations_system),
            AnimationMode.FULL to stringResource(R.string.settings_animations_full),
            AnimationMode.REDUCED to stringResource(R.string.settings_animations_reduced),
            AnimationMode.OFF to stringResource(R.string.settings_animations_off),
        )
        BullAlertDialog(
            onDismissRequest = { showAnimationsDialog = false },
            title = { Text(stringResource(R.string.settings_animations_title)) },
            text = {
                Column {
                    choices.forEach { (mode, label) ->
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
                                    haptics.perform(BullHapticEvent.Tap)
                                    onAnimationModeSelected(mode)
                                    showAnimationsDialog = false
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = uiState.animationMode == mode,
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onAnimationModeSelected(mode)
                                    showAnimationsDialog = false
                                },
                            )
                            Spacer(modifier = Modifier.width(Dimens.Space8))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                val cancelSource = remember { MutableInteractionSource() }
                TextButton(
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        showAnimationsDialog = false
                    },
                    interactionSource = cancelSource,
                    modifier = Modifier.pressScale(cancelSource),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
    if (showResetAllDialog) {
        BullAlertDialog(
            onDismissRequest = { showResetAllDialog = false },
            title = { Text(stringResource(R.string.settings_reset_all_confirm_title)) },
            text = { Text(stringResource(R.string.settings_reset_all_confirm_message)) },
            confirmButton = {
                val confirmSource = remember { MutableInteractionSource() }
                TextButton(
                    onClick = {
                        haptics.perform(BullHapticEvent.Warning)
                        showResetAllDialog = false
                        onResetAllSettings()
                    },
                    interactionSource = confirmSource,
                    modifier = Modifier.pressScale(confirmSource),
                ) {
                    Text(
                        text = stringResource(R.string.settings_reset_all_action),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                val cancelSource = remember { MutableInteractionSource() }
                TextButton(
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        showResetAllDialog = false
                    },
                    interactionSource = cancelSource,
                    modifier = Modifier.pressScale(cancelSource),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    icon: ImageVector? = null,
) {
    Row(
        modifier = Modifier.padding(
            horizontal = Dimens.Space16,
            vertical = Dimens.Space8,
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(Dimens.IconSizeSmall),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccentColorRow(
    selectedAccent: AccentColor,
    isDynamicColorActive: Boolean,
    themeMode: ThemeMode,
    onAccentSelected: (AccentColor) -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val animationMode = LocalAnimationMode.current
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.Space16, vertical = Dimens.Space12),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        Text(
            text = stringResource(R.string.settings_accent_color_title),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
        ) {
            AccentColor.entries.forEach { accent ->
                val isSelected = !isDynamicColorActive && selectedAccent == accent
                val swatchColor = accentSwatchColor(accent, darkTheme)
                val label = accentLabel(accent)

                val ringColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                    animationSpec = if (reduceMotion) {
                        BullMotion.reducedFadeTween(animationMode)
                    } else {
                        BullMotion.feedbackTween(BullMotion.DurationShortMs)
                    },
                    label = "accent_ring_color_${accent.name}",
                )
                val ringWidth by animateDpAsState(
                    targetValue = if (isSelected) Dimens.AccentSwatchRingStroke else 0.dp,
                    animationSpec = if (reduceMotion) {
                        BullMotion.reducedFadeTween(animationMode)
                    } else {
                        BullMotion.defaultSpring()
                    },
                    label = "accent_ring_width_${accent.name}",
                )

                val swatchSource = remember(accent) { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(Dimens.MinTouchTarget)
                        .pressScale(swatchSource)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = swatchSource,
                            indication = LocalIndication.current,
                            role = Role.RadioButton,
                        ) { onAccentSelected(accent) }
                        .semantics {
                            contentDescription = label
                            selected = isSelected
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(Dimens.AccentSwatchSize)
                            .then(
                                if (ringWidth > 0.dp) {
                                    Modifier.border(ringWidth, ringColor, CircleShape)
                                } else {
                                    Modifier
                                },
                            )
                            .padding(Dimens.Space4)
                            .clip(CircleShape)
                            .background(swatchColor),
                    )
                }
            }
        }
    }
}

@Composable
private fun accentLabel(accent: AccentColor): String = when (accent) {
    AccentColor.TERRACOTTA -> stringResource(R.string.accent_terracotta)
    AccentColor.BLUE -> stringResource(R.string.accent_blue)
    AccentColor.GREEN -> stringResource(R.string.accent_green)
    AccentColor.VIOLET -> stringResource(R.string.accent_violet)
    AccentColor.ROSE -> stringResource(R.string.accent_rose)
    AccentColor.SLATE -> stringResource(R.string.accent_slate)
}
