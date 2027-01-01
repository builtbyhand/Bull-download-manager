package com.mizan.bulldm.ui.screens.add

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.mizan.bulldm.R
import com.mizan.bulldm.core.model.Category
import com.mizan.bulldm.core.model.ChecksumType
import com.mizan.bulldm.core.util.Formatters
import com.mizan.bulldm.core.util.Hashing
import com.mizan.bulldm.ui.components.BullAlertDialog
import com.mizan.bulldm.ui.components.BullDialog
import com.mizan.bulldm.ui.components.RollingText
import com.mizan.bulldm.ui.components.categoryIconVector
import com.mizan.bulldm.ui.theme.BullHapticEvent
import com.mizan.bulldm.ui.theme.BullMotion
import com.mizan.bulldm.ui.theme.Dimens
import com.mizan.bulldm.ui.theme.LocalAnimationMode
import com.mizan.bulldm.ui.theme.LocalReduceMotion
import com.mizan.bulldm.ui.theme.pressScale
import com.mizan.bulldm.ui.theme.rememberBullHaptics
import com.mizan.bulldm.ui.theme.rememberShimmerBrush
import com.mizan.bulldm.ui.theme.withTabularNumerals
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDownloadSheet(
    onDismiss: () -> Unit,
    initialUrl: String? = null,
    onOpenScheduleSettings: () -> Unit = {},
    onAdded: (String?) -> Unit = { onDismiss() },
    viewModel: AddDownloadViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = rememberBullHaptics()
    val reduceMotion = LocalReduceMotion.current
    var showAddedConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(initialUrl) {
        if (!initialUrl.isNullOrBlank()) {
            viewModel.setClipboardLink(null)
            viewModel.setInitialUrl(initialUrl)
        } else {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clipText = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
            val supported = !clipText.isNullOrBlank() && (
                clipText.startsWith("http://", ignoreCase = true) ||
                    clipText.startsWith("https://", ignoreCase = true) ||
                    clipText.startsWith("ftp://", ignoreCase = true) ||
                    clipText.startsWith("ftps://", ignoreCase = true) ||
                    clipText.startsWith("magnet:", ignoreCase = true)
                )
            viewModel.setClipboardLink(if (supported) clipText else null)
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching { context.contentResolver.takePersistableUriPermission(uri, flags) }
            viewModel.onTreeUriChanged(uri.toString())
        }
    }

    val torrentFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.onTorrentUriSelected(uri.toString())
        }
    }

    val batchTextFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.onBatchFileSelected(uri.toString())
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is AddDownloadEvent.Added -> {
                    haptics.perform(BullHapticEvent.Success)
                    if (!reduceMotion) {
                        showAddedConfirm = true
                        delay(BullMotion.DurationPanelEnterMs.toLong())
                    }
                    showAddedConfirm = false
                    onAdded(event.firstAddedId)
                }
            }
        }
    }

    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val isCompactWidth = !adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND,
    )
    val isCompactHeight = !adaptiveInfo.windowSizeClass.isHeightAtLeastBreakpoint(
        WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND,
    )
    val contentSpacing = if (isCompactHeight) Dimens.Space8 else Dimens.Space12

    val handleDismiss = {
        viewModel.onReset()
        onDismiss()
    }

    val handlePaste = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
        if (!text.isNullOrBlank()) {
            viewModel.onUrlChanged(text)
        }
    }

    if (isCompactWidth) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = handleDismiss,
            sheetState = sheetState,
        ) {
            AddDownloadContent(
                uiState = uiState,
                showAddedConfirm = showAddedConfirm,
                onUseClipboardLink = viewModel::onUseClipboardLink,
                onAddModeChanged = viewModel::onAddModeChanged,
                onUrlChanged = viewModel::onUrlChanged,
                onFileNameChanged = viewModel::onFileNameChanged,
                onPasteClick = handlePaste,
                onRetryProbe = viewModel::onRetryProbe,
                onConfirmDuplicate = viewModel::onConfirmDuplicate,
                onToggleAdvanced = viewModel::onToggleAdvanced,
                onConnectionsChanged = viewModel::onConnectionsChanged,
                onRefererChanged = viewModel::onRefererChanged,
                onCookieChanged = viewModel::onCookieChanged,
                onUserAgentChanged = viewModel::onUserAgentChanged,
                onFtpUsernameChanged = viewModel::onFtpUsernameChanged,
                onFtpPasswordChanged = viewModel::onFtpPasswordChanged,
                onChecksumTypeChanged = viewModel::onChecksumTypeChanged,
                onChecksumValueChanged = viewModel::onChecksumValueChanged,
                onPickSaveFolder = { folderPickerLauncher.launch(null) },
                onResetSaveFolder = { viewModel.onTreeUriChanged(null) },
                onChooseTorrentFile = {
                    torrentFileLauncher.launch(arrayOf("application/x-bittorrent", "*/*"))
                },
                onToggleTorrentFile = viewModel::onToggleTorrentFile,
                onSelectAllTorrentFiles = viewModel::onSelectAllTorrentFiles,
                onSelectNoTorrentFiles = viewModel::onSelectNoTorrentFiles,
                onHlsVariantSelected = viewModel::onHlsVariantSelected,
                onDashVideoSelected = viewModel::onDashVideoSelected,
                onDashAudioSelected = viewModel::onDashAudioSelected,
                onBatchTextChanged = viewModel::onBatchTextChanged,
                onImportBatchFile = { batchTextFileLauncher.launch(arrayOf("text/plain")) },
                onBatchToggleItem = viewModel::onBatchToggleItem,
                onBatchSelectAll = viewModel::onBatchSelectAll,
                onBatchSelectNone = viewModel::onBatchSelectNone,
                onBatchStartNowChanged = viewModel::onBatchStartNowChanged,
                onWebPageUrlChanged = viewModel::onWebPageUrlChanged,
                onFindWebPageLinks = viewModel::onFindWebPageLinks,
                onWebPageFilterChanged = viewModel::onWebPageFilterChanged,
                onWebPageCategoryFilterChanged = viewModel::onWebPageCategoryFilterChanged,
                onWebPageToggleItem = viewModel::onWebPageToggleItem,
                onWebPageSelectAll = viewModel::onWebPageSelectAll,
                onWebPageSelectNone = viewModel::onWebPageSelectNone,
                onWebPageStartNowChanged = viewModel::onWebPageStartNowChanged,
                onStartScheduledChanged = viewModel::onStartScheduledChanged,
                onOpenScheduleSettings = {
                    handleDismiss()
                    onOpenScheduleSettings()
                },
                onCancel = handleDismiss,
                onDownload = viewModel::onDownloadClick,
                verticalSpacing = contentSpacing,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isCompactHeight) Modifier.fillMaxHeight() else Modifier)
                    .imePadding()
                    .padding(horizontal = Dimens.Space16)
                    .padding(bottom = Dimens.Space24),
            )
        }
    } else {
        BullDialog(onDismissRequest = handleDismiss) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .widthIn(max = Dimens.MaxDialogWidth)
                    .fillMaxWidth()
                    .then(if (isCompactHeight) Modifier.fillMaxHeight() else Modifier),
            ) {
                AddDownloadContent(
                    uiState = uiState,
                    showAddedConfirm = showAddedConfirm,
                    onUseClipboardLink = viewModel::onUseClipboardLink,
                    onAddModeChanged = viewModel::onAddModeChanged,
                    onUrlChanged = viewModel::onUrlChanged,
                    onFileNameChanged = viewModel::onFileNameChanged,
                    onPasteClick = handlePaste,
                    onRetryProbe = viewModel::onRetryProbe,
                    onConfirmDuplicate = viewModel::onConfirmDuplicate,
                    onToggleAdvanced = viewModel::onToggleAdvanced,
                    onConnectionsChanged = viewModel::onConnectionsChanged,
                    onRefererChanged = viewModel::onRefererChanged,
                    onCookieChanged = viewModel::onCookieChanged,
                    onUserAgentChanged = viewModel::onUserAgentChanged,
                    onFtpUsernameChanged = viewModel::onFtpUsernameChanged,
                    onFtpPasswordChanged = viewModel::onFtpPasswordChanged,
                    onChecksumTypeChanged = viewModel::onChecksumTypeChanged,
                    onChecksumValueChanged = viewModel::onChecksumValueChanged,
                    onPickSaveFolder = { folderPickerLauncher.launch(null) },
                    onResetSaveFolder = { viewModel.onTreeUriChanged(null) },
                    onChooseTorrentFile = {
                        torrentFileLauncher.launch(arrayOf("application/x-bittorrent", "*/*"))
                    },
                    onToggleTorrentFile = viewModel::onToggleTorrentFile,
                    onSelectAllTorrentFiles = viewModel::onSelectAllTorrentFiles,
                    onSelectNoTorrentFiles = viewModel::onSelectNoTorrentFiles,
                    onHlsVariantSelected = viewModel::onHlsVariantSelected,
                    onDashVideoSelected = viewModel::onDashVideoSelected,
                    onDashAudioSelected = viewModel::onDashAudioSelected,
                    onBatchTextChanged = viewModel::onBatchTextChanged,
                    onImportBatchFile = { batchTextFileLauncher.launch(arrayOf("text/plain")) },
                    onBatchToggleItem = viewModel::onBatchToggleItem,
                    onBatchSelectAll = viewModel::onBatchSelectAll,
                    onBatchSelectNone = viewModel::onBatchSelectNone,
                    onBatchStartNowChanged = viewModel::onBatchStartNowChanged,
                    onWebPageUrlChanged = viewModel::onWebPageUrlChanged,
                    onFindWebPageLinks = viewModel::onFindWebPageLinks,
                    onWebPageFilterChanged = viewModel::onWebPageFilterChanged,
                    onWebPageCategoryFilterChanged = viewModel::onWebPageCategoryFilterChanged,
                    onWebPageToggleItem = viewModel::onWebPageToggleItem,
                    onWebPageSelectAll = viewModel::onWebPageSelectAll,
                    onWebPageSelectNone = viewModel::onWebPageSelectNone,
                    onWebPageStartNowChanged = viewModel::onWebPageStartNowChanged,
                    onStartScheduledChanged = viewModel::onStartScheduledChanged,
                    onOpenScheduleSettings = {
                        handleDismiss()
                        onOpenScheduleSettings()
                    },
                    onCancel = handleDismiss,
                    onDownload = viewModel::onDownloadClick,
                    verticalSpacing = contentSpacing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isCompactHeight) Modifier.fillMaxHeight() else Modifier)
                        .imePadding()
                        .padding(Dimens.Space24),
                )
            }
        }
    }

    if (uiState.showIpWarningDialog) {
        BullAlertDialog(
            onDismissRequest = viewModel::onDismissIpWarning,
            text = {
                Text(stringResource(R.string.torrent_ip_warning_message))
            },
            confirmButton = {
                val okSource = remember { MutableInteractionSource() }
                Button(
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        viewModel.onConfirmIpWarning(dontShowAgain = false)
                    },
                    interactionSource = okSource,
                    modifier = Modifier.pressScale(okSource),
                ) {
                    Text(stringResource(R.string.action_ok))
                }
            },
            dismissButton = {
                val dontShowSource = remember { MutableInteractionSource() }
                TextButton(
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        viewModel.onConfirmIpWarning(dontShowAgain = true)
                    },
                    interactionSource = dontShowSource,
                    modifier = Modifier.pressScale(dontShowSource),
                ) {
                    Text(stringResource(R.string.torrent_ip_warning_dont_show))
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddDownloadContent(
    uiState: AddDownloadUiState,
    showAddedConfirm: Boolean,
    onUseClipboardLink: () -> Unit,
    onAddModeChanged: (AddMode) -> Unit,
    onUrlChanged: (String) -> Unit,
    onFileNameChanged: (String) -> Unit,
    onPasteClick: () -> Unit,
    onRetryProbe: () -> Unit,
    onConfirmDuplicate: () -> Unit,
    onToggleAdvanced: () -> Unit,
    onConnectionsChanged: (Int) -> Unit,
    onRefererChanged: (String) -> Unit,
    onCookieChanged: (String) -> Unit,
    onUserAgentChanged: (String) -> Unit,
    onFtpUsernameChanged: (String) -> Unit,
    onFtpPasswordChanged: (String) -> Unit,
    onChecksumTypeChanged: (ChecksumType) -> Unit,
    onChecksumValueChanged: (String) -> Unit,
    onPickSaveFolder: () -> Unit,
    onResetSaveFolder: () -> Unit,
    onChooseTorrentFile: () -> Unit,
    onToggleTorrentFile: (Int) -> Unit,
    onSelectAllTorrentFiles: () -> Unit,
    onSelectNoTorrentFiles: () -> Unit,
    onHlsVariantSelected: (String) -> Unit,
    onDashVideoSelected: (String) -> Unit,
    onDashAudioSelected: (String) -> Unit,
    onBatchTextChanged: (String) -> Unit,
    onImportBatchFile: () -> Unit,
    onBatchToggleItem: (String) -> Unit,
    onBatchSelectAll: () -> Unit,
    onBatchSelectNone: () -> Unit,
    onBatchStartNowChanged: (Boolean) -> Unit,
    onWebPageUrlChanged: (String) -> Unit,
    onFindWebPageLinks: () -> Unit,
    onWebPageFilterChanged: (WebPageFilter) -> Unit,
    onWebPageCategoryFilterChanged: (Category?) -> Unit,
    onWebPageToggleItem: (String) -> Unit,
    onWebPageSelectAll: () -> Unit,
    onWebPageSelectNone: () -> Unit,
    onWebPageStartNowChanged: (Boolean) -> Unit,
    onStartScheduledChanged: (Boolean) -> Unit,
    onOpenScheduleSettings: () -> Unit,
    onCancel: () -> Unit,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier,
    verticalSpacing: androidx.compose.ui.unit.Dp = Dimens.Space12,
) {
    val reduceMotion = LocalReduceMotion.current
    val animationMode = LocalAnimationMode.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        ) {
        Text(
            text = stringResource(R.string.add_sheet_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = uiState.addMode == AddMode.SINGLE,
                onClick = { onAddModeChanged(AddMode.SINGLE) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                modifier = Modifier.heightIn(min = Dimens.MinTouchTarget),
            ) {
                Text(
                    text = stringResource(R.string.add_mode_single),
                )
            }
            SegmentedButton(
                selected = uiState.addMode == AddMode.MULTIPLE,
                onClick = { onAddModeChanged(AddMode.MULTIPLE) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                modifier = Modifier.heightIn(min = Dimens.MinTouchTarget),
            ) {
                Text(
                    text = stringResource(R.string.add_mode_multiple),
                )
            }
            SegmentedButton(
                selected = uiState.addMode == AddMode.WEB_PAGE,
                onClick = { onAddModeChanged(AddMode.WEB_PAGE) },
                shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                modifier = Modifier.heightIn(min = Dimens.MinTouchTarget),
            ) {
                Text(
                    text = stringResource(R.string.add_mode_webpage),
                )
            }
        }

        AnimatedContent(
            targetState = uiState.addMode,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(BullMotion.reducedFadeTween(animationMode)) togetherWith
                        fadeOut(BullMotion.reducedFadeTween(animationMode))
                } else {
                    fadeIn(BullMotion.containerTween(BullMotion.DurationShortMs)) togetherWith
                        fadeOut(BullMotion.containerTween(BullMotion.DurationShortMs))
                }
            },
            label = "add_mode_content",
        ) { mode ->
            if (mode == AddMode.MULTIPLE) {
                MultipleModeContent(
                    uiState = uiState,
                    verticalSpacing = verticalSpacing,
                    onBatchTextChanged = onBatchTextChanged,
                    onImportBatchFile = onImportBatchFile,
                    onBatchToggleItem = onBatchToggleItem,
                    onBatchSelectAll = onBatchSelectAll,
                    onBatchSelectNone = onBatchSelectNone,
                    onPickSaveFolder = onPickSaveFolder,
                    onResetSaveFolder = onResetSaveFolder,
                    onConnectionsChanged = onConnectionsChanged,
                    onBatchStartNowChanged = onBatchStartNowChanged,
                    onStartScheduledChanged = onStartScheduledChanged,
                    onOpenScheduleSettings = onOpenScheduleSettings,
                )
            } else if (mode == AddMode.WEB_PAGE) {
                WebPageModeContent(
                    uiState = uiState,
                    verticalSpacing = verticalSpacing,
                    onWebPageUrlChanged = onWebPageUrlChanged,
                    onFindWebPageLinks = onFindWebPageLinks,
                    onWebPageFilterChanged = onWebPageFilterChanged,
                    onWebPageCategoryFilterChanged = onWebPageCategoryFilterChanged,
                    onWebPageToggleItem = onWebPageToggleItem,
                    onWebPageSelectAll = onWebPageSelectAll,
                    onWebPageSelectNone = onWebPageSelectNone,
                    onPickSaveFolder = onPickSaveFolder,
                    onResetSaveFolder = onResetSaveFolder,
                    onConnectionsChanged = onConnectionsChanged,
                    onWebPageStartNowChanged = onWebPageStartNowChanged,
                    onStartScheduledChanged = onStartScheduledChanged,
                    onOpenScheduleSettings = onOpenScheduleSettings,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(verticalSpacing)) {
                    AnimatedVisibility(
                        visible = uiState.clipboardLink != null && uiState.url.isBlank(),
                        enter = if (reduceMotion) {
                            fadeIn(BullMotion.reducedFadeTween(animationMode))
                        } else {
                            fadeIn(BullMotion.containerTween(BullMotion.DurationFastEnterMs)) + expandVertically()
                        },
                        exit = if (reduceMotion) {
                            fadeOut(BullMotion.reducedFadeTween(animationMode))
                        } else {
                            fadeOut(BullMotion.feedbackTween(BullMotion.DurationShortMs)) + shrinkVertically()
                        },
                    ) {
                        val clipLink = uiState.clipboardLink.orEmpty()
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(Dimens.Space12),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
                                ) {
                                    Text(
                                        text = stringResource(R.string.add_clipboard_card_title),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                    Text(
                                        text = clipLink,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                                        maxLines = 1,
                                        overflow = TextOverflow.MiddleEllipsis,
                                    )
                                }
                                val clipHaptics = rememberBullHaptics()
                                val useClipSource = remember { MutableInteractionSource() }
                                FilledTonalButton(
                                    onClick = {
                                        clipHaptics.perform(BullHapticEvent.Tap)
                                        onUseClipboardLink()
                                    },
                                    interactionSource = useClipSource,
                                    modifier = Modifier
                                        .heightIn(min = Dimens.MinTouchTarget)
                                        .pressScale(useClipSource),
                                ) {
                                    Text(stringResource(R.string.add_use_this_link))
                                }
                            }
                        }
                    }

        OutlinedTextField(
            value = uiState.url,
            onValueChange = onUrlChanged,
            label = { Text(stringResource(R.string.add_url_label)) },
            placeholder = { Text(stringResource(R.string.add_url_placeholder)) },
            singleLine = true,
            trailingIcon = {
                val haptics = rememberBullHaptics()
                val pasteSource = remember { MutableInteractionSource() }
                IconButton(
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        onPasteClick()
                    },
                    interactionSource = pasteSource,
                    modifier = Modifier.pressScale(pasteSource),
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_content_paste),
                        contentDescription = stringResource(R.string.cd_paste_url),
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )

        if (uiState.isUnencryptedFtp) {
            Text(
                text = stringResource(R.string.add_ftp_unencrypted_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        val torrentButtonHaptics = rememberBullHaptics()
        val torrentButtonSource = remember { MutableInteractionSource() }
        OutlinedButton(
            onClick = {
                torrentButtonHaptics.perform(BullHapticEvent.Tap)
                onChooseTorrentFile()
            },
            interactionSource = torrentButtonSource,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.MinTouchTarget)
                .pressScale(torrentButtonSource),
        ) {
            Text(stringResource(R.string.add_choose_torrent_file))
        }

        if (uiState.isTorrent) {
            OutlinedTextField(
                value = uiState.fileName,
                onValueChange = onFileNameChanged,
                label = { Text(stringResource(R.string.add_file_name_label)) },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = categoryIconVector(Category.TORRENT),
                        contentDescription = null,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )

            if (uiState.torrentFiles.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${
                            stringResource(
                                R.string.torrent_files_selected,
                                uiState.selectedFileIndices.size,
                                uiState.torrentFiles.size,
                            )
                        } · ${Formatters.formatBytes(uiState.selectedTorrentBytes)}",
                        style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
                        TextButton(onClick = onSelectAllTorrentFiles) {
                            Text(stringResource(R.string.torrent_select_all))
                        }
                        TextButton(onClick = onSelectNoTorrentFiles) {
                            Text(stringResource(R.string.torrent_select_none))
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
                    uiState.torrentFiles.forEach { file ->
                        val checked = file.index in uiState.selectedFileIndices
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Dimens.MinTouchTarget)
                                .clickable { onToggleTorrentFile(file.index) }
                                .padding(vertical = Dimens.Space4),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleTorrentFile(file.index) },
                            )
                            Text(
                                text = file.path,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.MiddleEllipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = Dimens.Space8),
                            )
                            Text(
                                text = Formatters.formatBytes(file.size),
                                style = MaterialTheme.typography.labelMedium.withTabularNumerals(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (uiState.isDuplicate && !uiState.duplicateConfirmed) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(Dimens.Space12),
                        verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
                    ) {
                        Text(
                            text = stringResource(R.string.add_duplicate_warning),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Space8)) {
                            TextButton(onClick = onCancel) {
                                Text(stringResource(R.string.action_cancel))
                            }
                            Button(onClick = onConfirmDuplicate) {
                                Text(stringResource(R.string.add_download_again))
                            }
                        }
                    }
                }
            }
        }

        AnimatedContent(
            targetState = uiState.probeState,
            contentKey = { it::class },
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(BullMotion.reducedFadeTween(animationMode)) togetherWith
                        fadeOut(BullMotion.reducedFadeTween(animationMode))
                } else {
                    BullMotion.sharedEnterTransition(false, animationMode) togetherWith
                        BullMotion.sharedExitTransition(false, animationMode)
                }
            },
            label = "probe_result",
        ) { probe ->
        when (probe) {
            ProbeUiState.Idle -> Unit
            ProbeUiState.Loading -> {
                ProbeSkeletonShimmer()
            }
            is ProbeUiState.Success -> {
                OutlinedTextField(
                    value = uiState.fileName,
                    onValueChange = onFileNameChanged,
                    label = { Text(stringResource(R.string.add_file_name_label)) },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = categoryIconVector(uiState.category),
                            contentDescription = null,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                if (uiState.isHls) {
                    Text(
                        text = stringResource(R.string.add_hls_detected),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (uiState.hlsVariants.isNotEmpty()) {
                        var qualityExpanded by remember { mutableStateOf(false) }
                        val selectedVariant = uiState.hlsVariants.firstOrNull {
                            it.url == uiState.selectedHlsVariantUrl
                        } ?: uiState.hlsVariants.first()
                        val selectedLabel = buildString {
                            append(selectedVariant.resolution ?: "Auto")
                            if (selectedVariant.bandwidth > 0L) {
                                append(" · ")
                                append(Formatters.formatSpeed(selectedVariant.bandwidth / 8L))
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = qualityExpanded,
                            onExpandedChange = { qualityExpanded = it },
                        ) {
                            OutlinedTextField(
                                value = selectedLabel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(R.string.add_hls_quality_label)) },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = qualityExpanded)
                                },
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth(),
                            )
                            ExposedDropdownMenu(
                                expanded = qualityExpanded,
                                onDismissRequest = { qualityExpanded = false },
                            ) {
                                uiState.hlsVariants.forEach { variant ->
                                    val label = buildString {
                                        append(variant.resolution ?: "Auto")
                                        if (variant.bandwidth > 0L) {
                                            append(" · ")
                                            append(Formatters.formatSpeed(variant.bandwidth / 8L))
                                        }
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.bodyMedium.withTabularNumerals(),
                                            )
                                        },
                                        onClick = {
                                            qualityExpanded = false
                                            onHlsVariantSelected(variant.url)
                                        },
                                    )
                                }
                            }
                        }
                    }
                } else if (uiState.isDash) {
                    Text(
                        text = stringResource(R.string.add_dash_detected),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (uiState.dashVideoReps.isNotEmpty()) {
                        var videoExpanded by remember { mutableStateOf(false) }
                        val selectedVideo = uiState.dashVideoReps.firstOrNull {
                            it.id == uiState.selectedDashVideoId
                        } ?: uiState.dashVideoReps.first()
                        val selectedVideoLabel = buildString {
                            if (selectedVideo.width > 0 && selectedVideo.height > 0) {
                                append("${selectedVideo.width}x${selectedVideo.height}")
                            } else {
                                append(selectedVideo.id)
                            }
                            if (selectedVideo.bandwidth > 0L) {
                                append(" · ")
                                append(Formatters.formatSpeed(selectedVideo.bandwidth / 8L))
                            }
                        }
                        ExposedDropdownMenuBox(
                            expanded = videoExpanded,
                            onExpandedChange = { videoExpanded = it },
                        ) {
                            OutlinedTextField(
                                value = selectedVideoLabel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(R.string.add_dash_video_label)) },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = videoExpanded)
                                },
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth(),
                            )
                            ExposedDropdownMenu(
                                expanded = videoExpanded,
                                onDismissRequest = { videoExpanded = false },
                            ) {
                                uiState.dashVideoReps.forEach { rep ->
                                    val label = buildString {
                                        if (rep.width > 0 && rep.height > 0) {
                                            append("${rep.width}x${rep.height}")
                                        } else {
                                            append(rep.id)
                                        }
                                        if (rep.bandwidth > 0L) {
                                            append(" · ")
                                            append(Formatters.formatSpeed(rep.bandwidth / 8L))
                                        }
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.bodyMedium.withTabularNumerals(),
                                            )
                                        },
                                        onClick = {
                                            videoExpanded = false
                                            onDashVideoSelected(rep.id)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.dashAudioReps.isNotEmpty()) {
                        var audioExpanded by remember { mutableStateOf(false) }
                        val selectedAudio = uiState.dashAudioReps.firstOrNull {
                            it.id == uiState.selectedDashAudioId
                        } ?: uiState.dashAudioReps.first()
                        val selectedAudioLabel = buildString {
                            append(selectedAudio.language?.uppercase() ?: stringResource(R.string.add_dash_audio_default))
                            if (selectedAudio.bandwidth > 0L) {
                                append(" · ")
                                append(Formatters.formatSpeed(selectedAudio.bandwidth / 8L))
                            }
                        }
                        ExposedDropdownMenuBox(
                            expanded = audioExpanded,
                            onExpandedChange = { audioExpanded = it },
                        ) {
                            OutlinedTextField(
                                value = selectedAudioLabel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(R.string.add_dash_audio_label)) },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = audioExpanded)
                                },
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth(),
                            )
                            ExposedDropdownMenu(
                                expanded = audioExpanded,
                                onDismissRequest = { audioExpanded = false },
                            ) {
                                uiState.dashAudioReps.forEach { rep ->
                                    val label = buildString {
                                        append(rep.language?.uppercase() ?: stringResource(R.string.add_dash_audio_default))
                                        if (rep.bandwidth > 0L) {
                                            append(" · ")
                                            append(Formatters.formatSpeed(rep.bandwidth / 8L))
                                        }
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.bodyMedium.withTabularNumerals(),
                                            )
                                        },
                                        onClick = {
                                            audioExpanded = false
                                            onDashAudioSelected(rep.id)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.dashEstimatedBytes > 0L) {
                        Text(
                            text = stringResource(
                                R.string.add_dash_estimated_size,
                                Formatters.formatBytes(uiState.dashEstimatedBytes),
                            ),
                            style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    val sizeText = if (probe.result.totalBytes > 0L) {
                        Formatters.formatBytes(probe.result.totalBytes)
                    } else {
                        stringResource(R.string.add_unknown_size)
                    }
                    val resumeText = if (probe.result.supportsRanges) {
                        stringResource(R.string.add_can_resume)
                    } else {
                        stringResource(R.string.add_cant_resume)
                    }

                    Text(
                        text = "$sizeText · $resumeText",
                        style = MaterialTheme.typography.bodyMedium.withTabularNumerals(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (uiState.isDuplicate && !uiState.duplicateConfirmed) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(Dimens.Space12),
                            verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
                        ) {
                            Text(
                                text = stringResource(R.string.add_duplicate_warning),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
                            ) {
                                TextButton(onClick = onCancel) {
                                    Text(stringResource(R.string.action_cancel))
                                }
                                Button(onClick = onConfirmDuplicate) {
                                    Text(stringResource(R.string.add_download_again))
                                }
                            }
                        }
                    }
                }
            }
            is ProbeUiState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Dimens.Space12),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = probe.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(Dimens.Space8))
                        OutlinedButton(onClick = onRetryProbe) {
                            Text(stringResource(R.string.add_try_again))
                        }
                    }
                }
            }
        }
        }

        val advHaptics = rememberBullHaptics()
        val advSource = remember { MutableInteractionSource() }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.MinTouchTarget)
                .pressScale(advSource)
                .clickable(
                    interactionSource = advSource,
                    indication = LocalIndication.current,
                ) {
                    advHaptics.perform(BullHapticEvent.Tap)
                    onToggleAdvanced()
                }
                .padding(vertical = Dimens.Space4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.add_more_options),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Icon(
                imageVector = if (uiState.showAdvanced) {
                    Icons.Rounded.KeyboardArrowUp
                } else {
                    Icons.Rounded.KeyboardArrowDown
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }

        AnimatedVisibility(
            visible = uiState.showAdvanced,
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
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space12)) {
                StartWhenSection(
                    scheduleEnabled = uiState.scheduleEnabled,
                    startScheduled = uiState.startScheduled,
                    onStartScheduledChanged = onStartScheduledChanged,
                    onOpenScheduleSettings = onOpenScheduleSettings,
                )
                SaveLocationSection(
                    saveToName = uiState.saveToName,
                    treeUri = uiState.treeUri,
                    onPickSaveFolder = onPickSaveFolder,
                    onResetSaveFolder = onResetSaveFolder,
                )

                if (!uiState.isFtp) {
                    ConnectionsSliderSection(
                        connections = uiState.connections,
                        onConnectionsChanged = onConnectionsChanged,
                    )

                    OutlinedTextField(
                        value = uiState.referer,
                        onValueChange = onRefererChanged,
                        label = { Text(stringResource(R.string.add_header_referer)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = uiState.cookie,
                        onValueChange = onCookieChanged,
                        label = { Text(stringResource(R.string.add_header_cookie)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = uiState.userAgent,
                        onValueChange = onUserAgentChanged,
                        label = { Text(stringResource(R.string.add_header_user_agent)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    var ftpPasswordVisible by remember { mutableStateOf(false) }
                    OutlinedTextField(
                        value = uiState.ftpUsername,
                        onValueChange = onFtpUsernameChanged,
                        label = { Text(stringResource(R.string.add_ftp_username_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = uiState.ftpPassword,
                        onValueChange = onFtpPasswordChanged,
                        label = { Text(stringResource(R.string.add_ftp_password_label)) },
                        singleLine = true,
                        visualTransformation = if (ftpPasswordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            TextButton(onClick = { ftpPasswordVisible = !ftpPasswordVisible }) {
                                Text(
                                    text = stringResource(
                                        if (ftpPasswordVisible) R.string.action_hide else R.string.action_show,
                                    ),
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                var checksumExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = checksumExpanded,
                    onExpandedChange = { checksumExpanded = it },
                ) {
                    OutlinedTextField(
                        value = checksumLabel(uiState.checksumType),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.add_checksum_type)) },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = checksumExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = checksumExpanded,
                        onDismissRequest = { checksumExpanded = false },
                    ) {
                        ChecksumType.entries.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(checksumLabel(type)) },
                                onClick = {
                                    checksumExpanded = false
                                    onChecksumTypeChanged(type)
                                },
                            )
                        }
                    }
                }

                if (uiState.checksumType != ChecksumType.NONE) {
                    val showError = uiState.checksumValue.isNotBlank() && !uiState.isChecksumValid
                    OutlinedTextField(
                        value = uiState.checksumValue,
                        onValueChange = onChecksumValueChanged,
                        label = { Text(stringResource(R.string.add_checksum_value)) },
                        isError = showError,
                        supportingText = if (showError) {
                            {
                                Text(
                                    stringResource(
                                        R.string.add_checksum_invalid,
                                        Hashing.expectedHexLength(uiState.checksumType),
                                        checksumLabel(uiState.checksumType),
                                    ),
                                )
                            }
                        } else {
                            null
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
            }
        }
        }
        }

        HorizontalDivider()

        val actionHaptics = rememberBullHaptics()
        val cancelSource = remember { MutableInteractionSource() }
        val downloadSource = remember { MutableInteractionSource() }
        if (uiState.addMode == AddMode.MULTIPLE || uiState.addMode == AddMode.WEB_PAGE) {
            val count = if (uiState.addMode == AddMode.MULTIPLE) {
                uiState.batchCheckedCount
            } else {
                uiState.webPageCheckedCount
            }
            val selectedBytes = if (uiState.addMode == AddMode.MULTIPLE) {
                uiState.batchSelectedBytes
            } else {
                uiState.webPageSelectedBytes
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val countText = pluralStringResource(R.plurals.add_selected_count, count, count)
                    val fullSummary = if (selectedBytes > 0L) {
                        stringResource(
                            R.string.add_selected_with_size,
                            countText,
                            Formatters.formatBytes(selectedBytes),
                        )
                    } else {
                        countText
                    }
                    RollingText(
                        text = fullSummary,
                        style = MaterialTheme.typography.titleSmall.withTabularNumerals(),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                TextButton(
                    onClick = {
                        actionHaptics.perform(BullHapticEvent.Tap)
                        onCancel()
                    },
                    interactionSource = cancelSource,
                    modifier = Modifier
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(cancelSource),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = {
                        actionHaptics.perform(BullHapticEvent.Tap)
                        onDownload()
                    },
                    enabled = uiState.canDownload && !showAddedConfirm,
                    interactionSource = downloadSource,
                    modifier = Modifier
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(downloadSource, enabled = uiState.canDownload && !showAddedConfirm),
                ) {
                    if (showAddedConfirm) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(Dimens.IconSizeSmall),
                        )
                        Spacer(modifier = Modifier.width(Dimens.Space4))
                    }
                    Text(stringResource(R.string.action_download))
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = {
                        actionHaptics.perform(BullHapticEvent.Tap)
                        onCancel()
                    },
                    interactionSource = cancelSource,
                    modifier = Modifier
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(cancelSource),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = {
                        actionHaptics.perform(BullHapticEvent.Tap)
                        onDownload()
                    },
                    enabled = uiState.canDownload && !showAddedConfirm,
                    interactionSource = downloadSource,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(downloadSource, enabled = uiState.canDownload && !showAddedConfirm),
                ) {
                    if (showAddedConfirm) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(Dimens.IconSizeSmall),
                        )
                        Spacer(modifier = Modifier.width(Dimens.Space4))
                    }
                    Text(stringResource(R.string.action_download))
                }
            }
        }
    }
}

@Composable
private fun ProbeSkeletonShimmer() {
    val brush = rememberShimmerBrush()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Dimens.Space4),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .height(Dimens.SkeletonRowHeight)
                .clip(MaterialTheme.shapes.small)
                .background(brush),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Space8)) {
            Box(
                modifier = Modifier
                    .width(Dimens.SkeletonPrimaryWidth)
                    .height(Dimens.SkeletonLineHeight)
                    .clip(MaterialTheme.shapes.small)
                    .background(brush),
            )
            Box(
                modifier = Modifier
                    .width(Dimens.SkeletonSecondaryWidth)
                    .height(Dimens.SkeletonLineHeight)
                    .clip(MaterialTheme.shapes.small)
                    .background(brush),
            )
        }
    }
}

@Composable
private fun MultipleModeContent(
    uiState: AddDownloadUiState,
    verticalSpacing: androidx.compose.ui.unit.Dp,
    onBatchTextChanged: (String) -> Unit,
    onImportBatchFile: () -> Unit,
    onBatchToggleItem: (String) -> Unit,
    onBatchSelectAll: () -> Unit,
    onBatchSelectNone: () -> Unit,
    onPickSaveFolder: () -> Unit,
    onResetSaveFolder: () -> Unit,
    onConnectionsChanged: (Int) -> Unit,
    onBatchStartNowChanged: (Boolean) -> Unit,
    onStartScheduledChanged: (Boolean) -> Unit,
    onOpenScheduleSettings: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(verticalSpacing)) {
        OutlinedTextField(
            value = uiState.batchRawText,
            onValueChange = onBatchTextChanged,
            label = { Text(stringResource(R.string.add_batch_links_label)) },
            placeholder = { Text(stringResource(R.string.add_batch_links_placeholder)) },
            minLines = 4,
            maxLines = 8,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedButton(
            onClick = onImportBatchFile,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.MinTouchTarget),
        ) {
            Text(stringResource(R.string.add_batch_import_file))
        }

        if (uiState.batchFileError != null) {
            Text(
                text = uiState.batchFileError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        if (uiState.batchHasTorrentFileHint) {
            Text(
                text = stringResource(R.string.add_batch_torrent_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (uiState.batchTruncated) {
            Text(
                text = stringResource(R.string.add_batch_truncated),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        val validCount = uiState.batchItems.size
        if (validCount > 0 || uiState.batchSkippedCount > 0 || uiState.batchDuplicateCount > 0) {
            val parts = buildList {
                add(pluralStringResource(R.plurals.batch_summary_valid, validCount, validCount))
                if (uiState.batchSkippedCount > 0) {
                    add(
                        pluralStringResource(
                            R.plurals.batch_summary_skipped,
                            uiState.batchSkippedCount,
                            uiState.batchSkippedCount,
                        ),
                    )
                }
                if (uiState.batchDuplicateCount > 0) {
                    add(
                        pluralStringResource(
                            R.plurals.batch_summary_duplicate,
                            uiState.batchDuplicateCount,
                            uiState.batchDuplicateCount,
                        ),
                    )
                }
            }
            Text(
                text = parts.joinToString(", "),
                style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (uiState.batchCheckingCheckedCount > 0) {
            Text(
                text = pluralStringResource(
                    R.plurals.add_batch_checking_links,
                    uiState.batchCheckingCheckedCount,
                    uiState.batchCheckingCheckedCount,
                ),
                style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                color = MaterialTheme.colorScheme.primary,
            )
        }

        if (uiState.batchItems.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
            ) {
                TextButton(onClick = onBatchSelectAll) {
                    Text(stringResource(R.string.add_batch_select_all))
                }
                TextButton(onClick = onBatchSelectNone) {
                    Text(stringResource(R.string.action_clear))
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                val reduceMotion = LocalReduceMotion.current
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = Dimens.BatchListMaxHeight),
                ) {
                    itemsIndexed(
                        items = uiState.batchItems,
                        key = { _, item -> item.url },
                    ) { index, item ->
                        StaggeredBatchRow(
                            index = index,
                            reduceMotion = reduceMotion,
                            key = item.url,
                        ) {
                            BatchLinkItemRow(
                                item = item,
                                showHost = false,
                                onToggle = { onBatchToggleItem(item.url) },
                            )
                        }
                    }
                }
            }
        }

        SaveLocationSection(
            saveToName = uiState.saveToName,
            treeUri = uiState.treeUri,
            onPickSaveFolder = onPickSaveFolder,
            onResetSaveFolder = onResetSaveFolder,
        )

        ConnectionsSliderSection(
            connections = uiState.connections,
            onConnectionsChanged = onConnectionsChanged,
        )

        StartWhenSection(
            scheduleEnabled = uiState.scheduleEnabled,
            startScheduled = uiState.startScheduled,
            onStartScheduledChanged = onStartScheduledChanged,
            onOpenScheduleSettings = onOpenScheduleSettings,
        )

        if (!uiState.startScheduled) {
            val startNowHaptics = rememberBullHaptics()
            val startNowRowSource = remember { MutableInteractionSource() }
            val startNowSwitchSource = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.MinTouchTarget)
                    .pressScale(startNowRowSource)
                    .clickable(
                        interactionSource = startNowRowSource,
                        indication = LocalIndication.current,
                    ) {
                        val next = !uiState.batchStartNow
                        startNowHaptics.performToggle(next)
                        onBatchStartNowChanged(next)
                    }
                    .semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.add_batch_start_now),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = Dimens.Space12),
                )
                Switch(
                    checked = uiState.batchStartNow,
                    onCheckedChange = {
                        startNowHaptics.performToggle(it)
                        onBatchStartNowChanged(it)
                    },
                    interactionSource = startNowSwitchSource,
                    modifier = Modifier.pressScale(startNowSwitchSource),
                )
            }
        }
    }
}

@Composable
private fun StartWhenSection(
    scheduleEnabled: Boolean,
    startScheduled: Boolean,
    onStartScheduledChanged: (Boolean) -> Unit,
    onOpenScheduleSettings: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
    ) {
        Text(
            text = stringResource(R.string.add_start_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val startHaptics = rememberBullHaptics()
        val startNowSegSource = remember { MutableInteractionSource() }
        val startSchedSegSource = remember { MutableInteractionSource() }
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = !startScheduled,
                onClick = {
                    startHaptics.perform(BullHapticEvent.Tap)
                    onStartScheduledChanged(false)
                },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                interactionSource = startNowSegSource,
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .pressScale(startNowSegSource),
            ) {
                Text(stringResource(R.string.add_start_now))
            }
            SegmentedButton(
                selected = startScheduled,
                enabled = scheduleEnabled,
                onClick = {
                    startHaptics.perform(BullHapticEvent.Tap)
                    onStartScheduledChanged(true)
                },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                interactionSource = startSchedSegSource,
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .pressScale(startSchedSegSource, enabled = scheduleEnabled),
            ) {
                Text(stringResource(R.string.add_start_scheduled))
            }
        }
        if (!scheduleEnabled) {
            Text(
                text = stringResource(R.string.add_schedule_disabled_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clickable(onClick = onOpenScheduleSettings)
                    .padding(vertical = Dimens.Space8),
            )
        }
    }
}

@Composable
private fun SaveLocationSection(
    saveToName: String?,
    treeUri: String?,
    onPickSaveFolder: () -> Unit,
    onResetSaveFolder: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
    ) {
        Text(
            text = stringResource(R.string.add_save_to_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.MinTouchTarget),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = saveToName ?: stringResource(R.string.settings_save_location_default),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
                if (treeUri != null) {
                    TextButton(onClick = onResetSaveFolder) {
                        Text(stringResource(R.string.settings_save_location_default))
                    }
                }
                TextButton(onClick = onPickSaveFolder) {
                    Text(stringResource(R.string.settings_save_location_choose))
                }
            }
        }
    }
}

@Composable
private fun ConnectionsSliderSection(
    connections: Int,
    onConnectionsChanged: (Int) -> Unit,
) {
    Column {
        Text(
            text = stringResource(R.string.add_connections_label, connections),
            style = MaterialTheme.typography.bodyMedium.withTabularNumerals(),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Slider(
            value = connections.toFloat(),
            onValueChange = { onConnectionsChanged(it.roundToInt()) },
            valueRange = 1f..32f,
            steps = 30,
        )
    }
}

@Composable
private fun BatchLinkItemRow(
    item: BatchLinkItem,
    showHost: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .clickable(onClick = onToggle)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Dimens.Space8, vertical = Dimens.Space4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = item.isChecked,
            onCheckedChange = { onToggle() },
        )
        Spacer(modifier = Modifier.width(Dimens.Space8))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.fileName.ifBlank { item.url },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.MiddleEllipsis,
            )
            val sizeText = if (item.totalBytes > 0L) {
                Formatters.formatBytes(item.totalBytes)
            } else {
                stringResource(R.string.add_unknown_size)
            }
            val statusText = when {
                item.isDuplicate -> stringResource(R.string.add_duplicate_warning)
                item.status == BatchLinkStatus.CHECKING ->
                    stringResource(R.string.add_batch_status_checking)
                item.status == BatchLinkStatus.READY ->
                    stringResource(R.string.add_batch_status_ready)
                else -> stringResource(R.string.add_batch_status_unreachable)
            }
            val subtitle = buildString {
                if (showHost && item.host.isNotBlank()) {
                    append(item.host)
                    append(" · ")
                }
                append(sizeText)
                append(" · ")
                append(statusText)
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                color = if (item.status == BatchLinkStatus.UNREACHABLE) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 2,
            )
        }
        if (item.status == BatchLinkStatus.CHECKING) {
            Spacer(modifier = Modifier.width(Dimens.Space8))
            CircularProgressIndicator(
                modifier = Modifier.size(Dimens.Space16),
                strokeWidth = 2.dp,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WebPageModeContent(
    uiState: AddDownloadUiState,
    verticalSpacing: androidx.compose.ui.unit.Dp,
    onWebPageUrlChanged: (String) -> Unit,
    onFindWebPageLinks: () -> Unit,
    onWebPageFilterChanged: (WebPageFilter) -> Unit,
    onWebPageCategoryFilterChanged: (Category?) -> Unit,
    onWebPageToggleItem: (String) -> Unit,
    onWebPageSelectAll: () -> Unit,
    onWebPageSelectNone: () -> Unit,
    onPickSaveFolder: () -> Unit,
    onResetSaveFolder: () -> Unit,
    onConnectionsChanged: (Int) -> Unit,
    onWebPageStartNowChanged: (Boolean) -> Unit,
    onStartScheduledChanged: (Boolean) -> Unit,
    onOpenScheduleSettings: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(verticalSpacing)) {
        OutlinedTextField(
            value = uiState.webPageUrl,
            onValueChange = onWebPageUrlChanged,
            label = { Text(stringResource(R.string.add_webpage_url_label)) },
            placeholder = { Text(stringResource(R.string.add_webpage_url_placeholder)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        val findHaptics = rememberBullHaptics()
        val findSource = remember { MutableInteractionSource() }
        Button(
            onClick = {
                findHaptics.perform(BullHapticEvent.Tap)
                onFindWebPageLinks()
            },
            enabled = uiState.webPageUrl.isNotBlank() && !uiState.webPageLoading,
            interactionSource = findSource,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.MinTouchTarget)
                .pressScale(findSource, enabled = uiState.webPageUrl.isNotBlank() && !uiState.webPageLoading),
        ) {
            if (uiState.webPageLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(Dimens.IconSizeSmall),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.width(Dimens.Space8))
            }
            Text(stringResource(R.string.add_webpage_find_links))
        }

        if (uiState.webPageError != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = uiState.webPageError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(Dimens.Space12),
                )
            }
        }

        val visibleItems = uiState.webPageVisibleItems
        if (uiState.webPageSearched && uiState.webPageItems.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.add_webpage_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(Dimens.Space12),
                )
            }
        }

        if (uiState.webPageItems.isNotEmpty()) {
            val filterHaptics = rememberBullHaptics()
            val filesChipSource = remember { MutableInteractionSource() }
            val allChipSource = remember { MutableInteractionSource() }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
            ) {
                FilterChip(
                    selected = uiState.webPageFilter == WebPageFilter.FILES_ONLY,
                    onClick = {
                        filterHaptics.perform(BullHapticEvent.Tap)
                        onWebPageFilterChanged(WebPageFilter.FILES_ONLY)
                    },
                    label = { Text(stringResource(R.string.add_webpage_filter_files)) },
                    interactionSource = filesChipSource,
                    modifier = Modifier.pressScale(filesChipSource),
                )
                FilterChip(
                    selected = uiState.webPageFilter == WebPageFilter.ALL_LINKS,
                    onClick = {
                        filterHaptics.perform(BullHapticEvent.Tap)
                        onWebPageFilterChanged(WebPageFilter.ALL_LINKS)
                    },
                    label = { Text(stringResource(R.string.add_webpage_filter_all)) },
                    interactionSource = allChipSource,
                    modifier = Modifier.pressScale(allChipSource),
                )
            }

            val counts = uiState.webPageCategoryCounts
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
            ) {
                Category.entries.forEach { category ->
                    val count = counts[category] ?: 0
                    val catSource = remember(category) { MutableInteractionSource() }
                    FilterChip(
                        selected = uiState.webPageCategoryFilter == category,
                        onClick = {
                            filterHaptics.perform(BullHapticEvent.Tap)
                            onWebPageCategoryFilterChanged(category)
                        },
                        label = {
                            Text(
                                text = "${webPageCategoryLabel(category)} ($count)",
                                style = MaterialTheme.typography.labelLarge.withTabularNumerals(),
                            )
                        },
                        interactionSource = catSource,
                        modifier = Modifier.pressScale(catSource),
                    )
                }
            }

            if (uiState.webPageHasMoreThan500) {
                Text(
                    text = stringResource(R.string.add_webpage_more_found, uiState.webPageTotalFound),
                    style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (visibleItems.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.add_webpage_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(Dimens.Space12),
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onWebPageSelectAll) {
                        Text(stringResource(R.string.torrent_select_all))
                    }
                    TextButton(onClick = onWebPageSelectNone) {
                        Text(stringResource(R.string.action_clear))
                    }
                }

                val checkingLeft = uiState.webPageCheckingCheckedCount
                if (checkingLeft > 0) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.add_batch_checking_links,
                            checkingLeft,
                            checkingLeft,
                        ),
                        style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val reduceMotion = LocalReduceMotion.current
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = Dimens.BatchListMaxHeight),
                    ) {
                        itemsIndexed(
                            items = visibleItems,
                            key = { _, item -> item.url },
                        ) { index, item ->
                            StaggeredBatchRow(
                                index = index,
                                reduceMotion = reduceMotion,
                                key = item.url,
                            ) {
                                BatchLinkItemRow(
                                    item = item,
                                    showHost = true,
                                    onToggle = { onWebPageToggleItem(item.url) },
                                )
                            }
                        }
                    }
                }
            }

            SaveLocationSection(
                saveToName = uiState.saveToName,
                treeUri = uiState.treeUri,
                onPickSaveFolder = onPickSaveFolder,
                onResetSaveFolder = onResetSaveFolder,
            )

            ConnectionsSliderSection(
                connections = uiState.connections,
                onConnectionsChanged = onConnectionsChanged,
            )

            StartWhenSection(
                scheduleEnabled = uiState.scheduleEnabled,
                startScheduled = uiState.startScheduled,
                onStartScheduledChanged = onStartScheduledChanged,
                onOpenScheduleSettings = onOpenScheduleSettings,
            )

            if (!uiState.startScheduled) {
                val webPageHaptics = rememberBullHaptics()
                val webPageRowSource = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(webPageRowSource)
                        .clickable(
                            interactionSource = webPageRowSource,
                            indication = LocalIndication.current,
                        ) {
                            val next = !uiState.webPageStartNow
                            webPageHaptics.performToggle(next)
                            onWebPageStartNowChanged(next)
                        }
                        .semantics(mergeDescendants = true) {},
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.add_batch_start_now),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = Dimens.Space12),
                    )
                    Switch(
                        checked = uiState.webPageStartNow,
                        onCheckedChange = onWebPageStartNowChanged,
                    )
                }
            }
        }
    }
}

@Composable
private fun webPageCategoryLabel(category: Category): String = when (category) {
    Category.VIDEO -> stringResource(R.string.category_video)
    Category.AUDIO -> stringResource(R.string.category_audio)
    Category.IMAGE -> stringResource(R.string.category_image)
    Category.DOCUMENT -> stringResource(R.string.category_document)
    Category.ARCHIVE -> stringResource(R.string.category_archive)
    Category.APK -> stringResource(R.string.category_apk)
    Category.TORRENT -> stringResource(R.string.category_torrent)
    Category.OTHER -> stringResource(R.string.category_other)
}

@Composable
private fun checksumLabel(type: ChecksumType): String = when (type) {
    ChecksumType.NONE -> stringResource(R.string.details_checksum_none)
    ChecksumType.MD5 -> "MD5"
    ChecksumType.SHA1 -> "SHA-1"
    ChecksumType.SHA256 -> "SHA-256"
}

@Composable
private fun StaggeredBatchRow(
    index: Int,
    reduceMotion: Boolean,
    key: String,
    content: @Composable () -> Unit,
) {
    var visible by remember(key) { mutableStateOf(reduceMotion) }
    LaunchedEffect(key, reduceMotion) {
        if (!reduceMotion && !visible) {
            val staggerMs = (index.coerceAtMost(BullMotion.MaxStaggerItems - 1) * BullMotion.StaggerDelayMs).toLong()
            if (staggerMs > 0L) delay(staggerMs)
            visible = true
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = BullMotion.containerTween(BullMotion.DurationFastEnterMs),
        label = "batch_alpha_$key",
    )
    val slideY by animateFloatAsState(
        targetValue = if (visible || reduceMotion) 0f else 14f,
        animationSpec = BullMotion.containerTween(BullMotion.DurationFastEnterMs),
        label = "batch_slide_$key",
    )
    Box(
        modifier = Modifier.graphicsLayer {
            this.alpha = alpha
            translationY = slideY
        },
    ) {
        content()
    }
}
