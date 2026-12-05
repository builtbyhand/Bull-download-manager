package com.mizan.bulldm.ui.screens.add

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mizan.bulldm.R
import com.mizan.bulldm.core.datastore.SettingsRepository
import com.mizan.bulldm.core.model.Category
import com.mizan.bulldm.core.model.ChecksumType
import com.mizan.bulldm.core.network.ProbeOutcome
import com.mizan.bulldm.core.network.UrlProbe
import com.mizan.bulldm.core.storage.CategoryResolver
import com.mizan.bulldm.core.storage.StorageManager
import com.mizan.bulldm.data.DownloadController
import com.mizan.bulldm.di.IoDispatcher
import com.mizan.bulldm.engine.hls.HlsDownloader
import com.mizan.bulldm.engine.hls.M3u8Parser
import com.mizan.bulldm.engine.hls.M3u8Playlist
import com.mizan.bulldm.engine.torrent.TorrentEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

sealed interface AddDownloadEvent {
    data object Dismiss : AddDownloadEvent
}

@OptIn(FlowPreview::class)
@HiltViewModel
class AddDownloadViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val urlProbe: UrlProbe,
    private val hlsDownloader: HlsDownloader,
    private val torrentEngine: TorrentEngine,
    private val downloadController: DownloadController,
    private val settingsRepository: SettingsRepository,
    private val storageManager: StorageManager,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AddDownloadUiState())
    val uiState: StateFlow<AddDownloadUiState> = _uiState.asStateFlow()

    private val _events = Channel<AddDownloadEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val urlInputFlow = MutableStateFlow("")
    private var probeJob: Job? = null
    private var pendingTorrentBytes: ByteArray? = null

    init {
        viewModelScope.launch {
            val settings = settingsRepository.getSettings()
            val treeUri = settings.saveTreeUri
            val treeName = treeUri?.let { storageManager.getTreeDisplayName(it) }
            _uiState.update {
                it.copy(
                    connections = settings.connectionsPerDownload,
                    treeUri = treeUri,
                    saveToName = treeName,
                )
            }
        }

        viewModelScope.launch {
            urlInputFlow
                .debounce(600L)
                .distinctUntilChanged()
                .collect { rawUrl ->
                    if (rawUrl.isBlank()) {
                        _uiState.update {
                            it.copy(
                                probeState = ProbeUiState.Idle,
                                isDuplicate = false,
                                duplicateConfirmed = false,
                            )
                        }
                    } else {
                        runProbe(rawUrl)
                    }
                }
        }
    }

    fun onUrlChanged(newUrl: String) {
        _uiState.update {
            it.copy(
                url = newUrl,
                isDuplicate = false,
                duplicateConfirmed = false,
            )
        }
        urlInputFlow.value = newUrl
    }

    fun setInitialUrl(rawUrl: String) {
        if (rawUrl.isBlank()) return
        _uiState.update {
            it.copy(
                url = rawUrl,
                isDuplicate = false,
                duplicateConfirmed = false,
            )
        }
        urlInputFlow.value = rawUrl
        runProbe(rawUrl)
    }

    fun onTreeUriChanged(treeUri: String?) {
        val displayName = treeUri?.let { storageManager.getTreeDisplayName(it) }
        _uiState.update {
            it.copy(
                treeUri = treeUri,
                saveToName = displayName,
            )
        }
    }

    fun onFileNameChanged(newName: String) {
        _uiState.update { state ->
            val currentProbe = (state.probeState as? ProbeUiState.Success)?.result
            state.copy(
                fileName = newName,
                category = CategoryResolver.resolve(newName, currentProbe?.mimeType),
            )
        }
    }

    fun onToggleAdvanced() {
        _uiState.update { it.copy(showAdvanced = !it.showAdvanced) }
    }

    fun onConnectionsChanged(connections: Int) {
        _uiState.update { it.copy(connections = connections.coerceIn(1, 16)) }
    }

    fun onRefererChanged(referer: String) {
        _uiState.update { it.copy(referer = referer) }
    }

    fun onCookieChanged(cookie: String) {
        _uiState.update { it.copy(cookie = cookie) }
    }

    fun onUserAgentChanged(userAgent: String) {
        _uiState.update { it.copy(userAgent = userAgent) }
    }

    fun onChecksumTypeChanged(type: ChecksumType) {
        _uiState.update {
            it.copy(
                checksumType = type,
                checksumValue = if (type == ChecksumType.NONE) "" else it.checksumValue,
            )
        }
    }

    fun onChecksumValueChanged(value: String) {
        _uiState.update { it.copy(checksumValue = value) }
    }

    fun onRetryProbe() {
        val currentUrl = _uiState.value.url
        if (currentUrl.isNotBlank()) {
            runProbe(currentUrl)
        }
    }

    fun onConfirmDuplicate() {
        _uiState.update { it.copy(duplicateConfirmed = true) }
    }

    fun onReset() {
        probeJob?.cancel()
        urlInputFlow.value = ""
        pendingTorrentBytes = null
        viewModelScope.launch {
            val settings = settingsRepository.getSettings()
            val treeUri = settings.saveTreeUri
            val treeName = treeUri?.let { storageManager.getTreeDisplayName(it) }
            _uiState.value = AddDownloadUiState(
                connections = settings.connectionsPerDownload,
                treeUri = treeUri,
                saveToName = treeName,
            )
        }
    }

    fun onToggleTorrentFile(index: Int) {
        _uiState.update { state ->
            val updated = state.selectedFileIndices.toMutableSet()
            if (!updated.add(index)) {
                updated.remove(index)
            }
            state.copy(selectedFileIndices = updated)
        }
    }

    fun onSelectAllTorrentFiles() {
        _uiState.update { state ->
            state.copy(selectedFileIndices = state.torrentFiles.map { it.index }.toSet())
        }
    }

    fun onSelectNoTorrentFiles() {
        _uiState.update { state ->
            state.copy(selectedFileIndices = emptySet())
        }
    }

    fun onTorrentUriSelected(uriString: String) {
        probeJob?.cancel()
        probeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    url = uriString,
                    probeState = ProbeUiState.Loading,
                    isDuplicate = false,
                    duplicateConfirmed = false,
                )
            }
            urlInputFlow.value = uriString
            val duplicate = downloadController.findDuplicateByUrl(uriString)
            val parsed = withContext(ioDispatcher) {
                torrentEngine.parseTorrentUri(uriString)
            }
            if (parsed != null) {
                pendingTorrentBytes = parsed.torrentBytes
                _uiState.update {
                    it.copy(
                        isTorrent = true,
                        torrentInfoHash = parsed.infoHash,
                        fileName = parsed.name,
                        category = Category.TORRENT,
                        torrentFiles = parsed.files,
                        selectedFileIndices = parsed.files.map { f -> f.index }.toSet(),
                        probeState = ProbeUiState.Idle,
                        isDuplicate = duplicate != null,
                        duplicateConfirmed = false,
                    )
                }
            } else {
                pendingTorrentBytes = null
                _uiState.update {
                    it.copy(
                        isTorrent = false,
                        torrentInfoHash = null,
                        torrentFiles = emptyList(),
                        selectedFileIndices = emptySet(),
                        probeState = ProbeUiState.Error(context.getString(R.string.error_torrent_invalid_file)),
                    )
                }
            }
        }
    }

    fun onConfirmIpWarning(dontShowAgain: Boolean) {
        viewModelScope.launch {
            if (dontShowAgain) {
                settingsRepository.setShowTorrentIpWarning(false)
            }
            _uiState.update { it.copy(showIpWarningDialog = false) }
            startTorrentDownload(_uiState.value)
        }
    }

    fun onDismissIpWarning() {
        _uiState.update { it.copy(showIpWarningDialog = false) }
    }

    fun onHlsVariantSelected(variantUrl: String) {
        _uiState.update { it.copy(selectedHlsVariantUrl = variantUrl) }
    }

    fun onDownloadClick() {
        val state = _uiState.value
        if (!state.canDownload) return

        if (state.isTorrent) {
            viewModelScope.launch {
                val settings = settingsRepository.getSettings()
                if (settings.showTorrentIpWarning) {
                    _uiState.update { it.copy(showIpWarningDialog = true) }
                } else {
                    startTorrentDownload(state)
                }
            }
            return
        }

        val probe = (state.probeState as? ProbeUiState.Success)?.result ?: return

        val headersMap = buildHeadersMap(state)
        val headersJson = if (headersMap.isEmpty()) "{}" else Json.encodeToString(headersMap)

        _uiState.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            if (state.isHls) {
                downloadController.addHlsDownload(
                    url = state.url,
                    finalUrl = probe.finalUrl,
                    hlsVariantUrl = state.selectedHlsVariantUrl ?: probe.finalUrl,
                    desiredFileName = state.fileName.trim(),
                    headersJson = headersJson,
                    connections = state.connections,
                    treeUri = state.treeUri,
                )
            } else {
                downloadController.addHttpDownload(
                    url = state.url,
                    finalUrl = probe.finalUrl,
                    desiredFileName = state.fileName.trim(),
                    mimeType = probe.mimeType,
                    category = state.category,
                    totalBytes = probe.totalBytes,
                    supportsRanges = probe.supportsRanges,
                    etag = probe.etag,
                    lastModified = probe.lastModified,
                    headersJson = headersJson,
                    connections = state.connections,
                    checksumType = state.checksumType,
                    checksumExpected = state.checksumValue.trim().lowercase().takeIf {
                        state.checksumType != ChecksumType.NONE && it.isNotEmpty()
                    },
                    treeUri = state.treeUri,
                )
            }
            onReset()
            _events.send(AddDownloadEvent.Dismiss)
        }
    }

    private suspend fun startTorrentDownload(state: AddDownloadUiState) {
        _uiState.update { it.copy(isSubmitting = true) }
        val sourceUrl = if (state.url.startsWith("magnet:", ignoreCase = true)) {
            state.url
        } else {
            val bytes = pendingTorrentBytes ?: withContext(ioDispatcher) {
                torrentEngine.parseTorrentUri(state.url)?.torrentBytes
            }
            val infoHash = state.torrentInfoHash
            if (bytes == null || infoHash.isNullOrBlank()) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        probeState = ProbeUiState.Error(context.getString(R.string.error_torrent_invalid_file)),
                    )
                }
                return
            }
            withContext(ioDispatcher) {
                storageManager.savePrivateTorrentFile(infoHash, bytes).absolutePath
            }
        }
        val total = if (state.torrentFiles.isNotEmpty()) state.selectedTorrentBytes else -1L
        downloadController.addTorrentDownload(
            url = sourceUrl,
            desiredName = state.fileName.trim().ifBlank { "torrent" },
            totalBytes = total,
            infoHash = state.torrentInfoHash,
            selectedFileIndices = state.selectedFileIndices.sorted(),
            treeUri = state.treeUri,
        )
        onReset()
        _events.send(AddDownloadEvent.Dismiss)
    }

    private fun runProbe(rawUrl: String) {
        val cleanPath = rawUrl.substringBefore('?').substringBefore('#')
        if (rawUrl.startsWith("content://", ignoreCase = true) ||
            rawUrl.startsWith("file://", ignoreCase = true) ||
            cleanPath.endsWith(".torrent", ignoreCase = true)
        ) {
            onTorrentUriSelected(rawUrl)
            return
        }
        pendingTorrentBytes = null
        if (rawUrl.startsWith("magnet:", ignoreCase = true)) {
            probeJob?.cancel()
            probeJob = viewModelScope.launch {
                val duplicate = downloadController.findDuplicateByUrl(rawUrl)
                val magnet = torrentEngine.parseMagnetBasic(rawUrl)
                if (magnet != null) {
                    _uiState.update {
                        it.copy(
                            isTorrent = true,
                            torrentInfoHash = magnet.infoHash,
                            fileName = magnet.displayName ?: "torrent",
                            category = Category.TORRENT,
                            torrentFiles = emptyList(),
                            selectedFileIndices = emptySet(),
                            probeState = ProbeUiState.Idle,
                            isDuplicate = duplicate != null,
                            duplicateConfirmed = false,
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isTorrent = false,
                            torrentInfoHash = null,
                            torrentFiles = emptyList(),
                            selectedFileIndices = emptySet(),
                            probeState = ProbeUiState.Error(context.getString(R.string.error_invalid_url)),
                        )
                    }
                }
            }
            return
        }

        probeJob?.cancel()
        probeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isTorrent = false,
                    torrentInfoHash = null,
                    torrentFiles = emptyList(),
                    selectedFileIndices = emptySet(),
                    isHls = false,
                    hlsVariants = emptyList(),
                    selectedHlsVariantUrl = null,
                    probeState = ProbeUiState.Loading,
                )
            }
            val duplicate = downloadController.findDuplicateByUrl(rawUrl)
            val headers = buildHeadersMap(_uiState.value)
            when (val outcome = urlProbe.probe(rawUrl, headers)) {
                is ProbeOutcome.Success -> {
                    val result = outcome.result
                    if (M3u8Parser.isHls(result.finalUrl, result.mimeType)) {
                        val playlist = withContext(ioDispatcher) {
                            hlsDownloader.fetchPlaylist(result.finalUrl, headers)
                        }
                        when (playlist) {
                            is M3u8Playlist.Master -> {
                                val baseName = result.suggestedFileName
                                    .substringBeforeLast('.')
                                    .ifBlank { "video" }
                                _uiState.update {
                                    it.copy(
                                        isHls = true,
                                        hlsVariants = playlist.variants,
                                        selectedHlsVariantUrl = playlist.variants.firstOrNull()?.url,
                                        probeState = ProbeUiState.Success(result),
                                        fileName = "$baseName.mp4",
                                        category = Category.VIDEO,
                                        isDuplicate = duplicate != null,
                                        duplicateConfirmed = false,
                                    )
                                }
                            }
                            is M3u8Playlist.Media -> {
                                if (!playlist.isVod) {
                                    _uiState.update {
                                        it.copy(
                                            probeState = ProbeUiState.Error(
                                                context.getString(R.string.error_hls_live_unsupported),
                                            ),
                                            isDuplicate = duplicate != null,
                                        )
                                    }
                                } else if (playlist.hasUnsupportedKey) {
                                    _uiState.update {
                                        it.copy(
                                            probeState = ProbeUiState.Error(
                                                context.getString(R.string.error_hls_drm_unsupported),
                                            ),
                                            isDuplicate = duplicate != null,
                                        )
                                    }
                                } else {
                                    val baseName = result.suggestedFileName
                                        .substringBeforeLast('.')
                                        .ifBlank { "video" }
                                    _uiState.update {
                                        it.copy(
                                            isHls = true,
                                            hlsVariants = emptyList(),
                                            selectedHlsVariantUrl = result.finalUrl,
                                            probeState = ProbeUiState.Success(result),
                                            fileName = "$baseName.mp4",
                                            category = Category.VIDEO,
                                            isDuplicate = duplicate != null,
                                            duplicateConfirmed = false,
                                        )
                                    }
                                }
                            }
                            null -> {
                                _uiState.update {
                                    it.copy(
                                        probeState = ProbeUiState.Error(
                                            context.getString(R.string.error_unexpected),
                                        ),
                                        isDuplicate = duplicate != null,
                                    )
                                }
                            }
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isHls = false,
                                hlsVariants = emptyList(),
                                selectedHlsVariantUrl = null,
                                probeState = ProbeUiState.Success(result),
                                fileName = result.suggestedFileName,
                                category = result.category,
                                isDuplicate = duplicate != null,
                                duplicateConfirmed = false,
                            )
                        }
                    }
                }
                is ProbeOutcome.Failure -> {
                    _uiState.update {
                        it.copy(
                            probeState = ProbeUiState.Error(outcome.message),
                            isDuplicate = duplicate != null,
                        )
                    }
                }
            }
        }
    }

    private fun buildHeadersMap(state: AddDownloadUiState): Map<String, String> {
        val map = linkedMapOf<String, String>()
        state.referer.trim().takeIf { it.isNotEmpty() }?.let { map["Referer"] = it }
        state.cookie.trim().takeIf { it.isNotEmpty() }?.let { map["Cookie"] = it }
        state.userAgent.trim().takeIf { it.isNotEmpty() }?.let { map["User-Agent"] = it }
        return map
    }
}
