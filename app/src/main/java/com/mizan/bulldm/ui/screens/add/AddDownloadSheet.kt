package com.mizan.bulldm.ui.screens.add

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.mizan.bulldm.R
import com.mizan.bulldm.core.model.Category
import com.mizan.bulldm.core.model.ChecksumType
import com.mizan.bulldm.core.util.Formatters
import com.mizan.bulldm.core.util.Hashing
import com.mizan.bulldm.ui.components.categoryIconVector
import com.mizan.bulldm.ui.theme.Dimens
import com.mizan.bulldm.ui.theme.withTabularNumerals
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDownloadSheet(
    onDismiss: () -> Unit,
    initialUrl: String? = null,
    viewModel: AddDownloadViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(initialUrl) {
        if (!initialUrl.isNullOrBlank()) {
            viewModel.setInitialUrl(initialUrl)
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

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                AddDownloadEvent.Dismiss -> onDismiss()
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
        Dialog(onDismissRequest = handleDismiss) {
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
        AlertDialog(
            onDismissRequest = viewModel::onDismissIpWarning,
            text = {
                Text(stringResource(R.string.torrent_ip_warning_message))
            },
            confirmButton = {
                Button(onClick = { viewModel.onConfirmIpWarning(dontShowAgain = false) }) {
                    Text(stringResource(R.string.action_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onConfirmIpWarning(dontShowAgain = true) }) {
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
    onChecksumTypeChanged: (ChecksumType) -> Unit,
    onChecksumValueChanged: (String) -> Unit,
    onPickSaveFolder: () -> Unit,
    onResetSaveFolder: () -> Unit,
    onChooseTorrentFile: () -> Unit,
    onToggleTorrentFile: (Int) -> Unit,
    onSelectAllTorrentFiles: () -> Unit,
    onSelectNoTorrentFiles: () -> Unit,
    onHlsVariantSelected: (String) -> Unit,
    onCancel: () -> Unit,
    onDownload: () -> Unit,
    verticalSpacing: androidx.compose.ui.unit.Dp = Dimens.Space12,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
    ) {
        Text(
            text = stringResource(R.string.add_sheet_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )

        OutlinedTextField(
            value = uiState.url,
            onValueChange = onUrlChanged,
            label = { Text(stringResource(R.string.add_url_label)) },
            placeholder = { Text(stringResource(R.string.add_url_placeholder)) },
            singleLine = true,
            trailingIcon = {
                IconButton(onClick = onPasteClick) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_content_paste),
                        contentDescription = stringResource(R.string.cd_paste_url),
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedButton(
            onClick = onChooseTorrentFile,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.MinTouchTarget),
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

        when (val probe = uiState.probeState) {
            ProbeUiState.Idle -> Unit
            ProbeUiState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = Dimens.Space8),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                    Text(
                        text = stringResource(R.string.add_probing),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.MinTouchTarget)
                .clickable(onClick = onToggleAdvanced)
                .padding(vertical = Dimens.Space4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.add_advanced),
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

        AnimatedVisibility(visible = uiState.showAdvanced) {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space12)) {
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
                            text = uiState.saveToName ?: stringResource(R.string.settings_save_location_default),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Space4)) {
                            if (uiState.treeUri != null) {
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

                Column {
                    Text(
                        text = stringResource(R.string.add_connections_label, uiState.connections),
                        style = MaterialTheme.typography.bodyMedium.withTabularNumerals(),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Slider(
                        value = uiState.connections.toFloat(),
                        onValueChange = { onConnectionsChanged(it.roundToInt()) },
                        valueRange = 1f..16f,
                        steps = 14,
                    )
                }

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

        Spacer(modifier = Modifier.height(Dimens.Space4))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onCancel) {
                Text(stringResource(R.string.action_cancel))
            }
            Spacer(modifier = Modifier.width(Dimens.Space8))
            Button(
                onClick = onDownload,
                enabled = uiState.canDownload,
            ) {
                Text(stringResource(R.string.action_download))
            }
        }
    }
}

@Composable
private fun checksumLabel(type: ChecksumType): String = when (type) {
    ChecksumType.NONE -> stringResource(R.string.details_checksum_none)
    ChecksumType.MD5 -> "MD5"
    ChecksumType.SHA1 -> "SHA-1"
    ChecksumType.SHA256 -> "SHA-256"
}
