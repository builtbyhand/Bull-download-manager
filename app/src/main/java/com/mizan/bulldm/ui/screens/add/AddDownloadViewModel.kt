package com.mizan.bulldm.ui.screens.add

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mizan.bulldm.R
import com.mizan.bulldm.core.datastore.SettingsRepository
import com.mizan.bulldm.core.model.Category
import com.mizan.bulldm.core.model.ChecksumType
import com.mizan.bulldm.core.network.ProbeOutcome
import com.mizan.bulldm.core.network.UrlProbe
import com.mizan.bulldm.core.network.WebPageExtractOutcome
import com.mizan.bulldm.core.network.WebPageLinkExtractor
import com.mizan.bulldm.core.storage.CategoryResolver
import com.mizan.bulldm.core.storage.StorageManager
import com.mizan.bulldm.data.DownloadController
import com.mizan.bulldm.di.IoDispatcher
import com.mizan.bulldm.engine.dash.DashDownloader
import com.mizan.bulldm.engine.dash.MpdParseOutcome
import com.mizan.bulldm.engine.dash.MpdParser
import com.mizan.bulldm.engine.ftp.FtpProbe
import com.mizan.bulldm.engine.ftp.FtpUrlParser
import com.mizan.bulldm.engine.hls.HlsDownloader
import com.mizan.bulldm.engine.hls.M3u8Parser
import com.mizan.bulldm.engine.hls.M3u8Playlist
import com.mizan.bulldm.engine.torrent.TorrentEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.ByteArrayOutputStream
import javax.inject.Inject

sealed interface AddDownloadEvent {
    data class Added(val firstAddedId: String? = null) : AddDownloadEvent
}

@OptIn(FlowPreview::class)
@HiltViewModel
class AddDownloadViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val urlProbe: UrlProbe,
    private val ftpProbe: FtpProbe,
    private val webPageLinkExtractor: WebPageLinkExtractor,
    private val hlsDownloader: HlsDownloader,
    private val dashDownloader: DashDownloader,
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
    private val batchInputFlow = MutableStateFlow("")
    private var probeJob: Job? = null
    private var batchProbeJob: Job? = null
    private var webPageFetchJob: Job? = null
    private var webPageProbeJob: Job? = null
    private var pendingTorrentBytes: ByteArray? = null

    init {
        viewModelScope.launch {
            val settings = settingsRepository.getSettings()
            val treeUri = settings.lastAddFolderUri
            val treeName = treeUri?.let { storageManager.getTreeDisplayName(it) }
            _uiState.update {
                it.copy(
                    showAdvanced = settings.addMoreOptionsExpanded,
                    connections = settings.lastAddConnections,
                    treeUri = treeUri,
                    saveToName = treeName,
                    scheduleEnabled = settings.scheduleEnabled && settings.scheduleDays.isNotEmpty(),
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

        viewModelScope.launch {
            batchInputFlow
                .debounce(350L)
                .distinctUntilChanged()
                .collect { rawText ->
                    parseAndProbeBatch(rawText)
                }
        }
    }

    fun onAddModeChanged(mode: AddMode) {
        _uiState.update { it.copy(addMode = mode) }
    }

    fun onStartScheduledChanged(scheduled: Boolean) {
        _uiState.update { state ->
            state.copy(startScheduled = scheduled && state.scheduleEnabled)
        }
    }

    fun onBatchTextChanged(text: String) {
        _uiState.update { it.copy(batchRawText = text, batchFileError = null) }
        batchInputFlow.value = text
    }

    fun onBatchFileSelected(uriString: String) {
        viewModelScope.launch {
            val loaded = withContext(ioDispatcher) {
                runCatching {
                    val uri = Uri.parse(uriString)
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val maxBytes = 1024 * 1024
                        val out = ByteArrayOutputStream()
                        val buf = ByteArray(8192)
                        var total = 0
                        while (total < maxBytes) {
                            val toRead = minOf(buf.size, maxBytes - total)
                            val read = input.read(buf, 0, toRead)
                            if (read <= 0) break
                            out.write(buf, 0, read)
                            total += read
                        }
                        out.toByteArray().toString(Charsets.UTF_8)
                    }
                }.getOrNull()
            }
            if (loaded == null) {
                _uiState.update {
                    it.copy(batchFileError = context.getString(R.string.add_batch_file_read_error))
                }
                return@launch
            }
            val combined = if (_uiState.value.batchRawText.isBlank()) {
                loaded
            } else {
                _uiState.value.batchRawText.trimEnd() + "\n" + loaded
            }
            onBatchTextChanged(combined)
            parseAndProbeBatch(combined)
        }
    }

    fun onBatchToggleItem(url: String) {
        _uiState.update { state ->
            state.copy(
                batchItems = state.batchItems.map { item ->
                    if (item.url == url) item.copy(isChecked = !item.isChecked) else item
                },
            )
        }
    }

    fun onBatchSelectAll() {
        _uiState.update { state ->
            state.copy(batchItems = state.batchItems.map { it.copy(isChecked = true) })
        }
    }

    fun onBatchSelectNone() {
        _uiState.update { state ->
            state.copy(batchItems = state.batchItems.map { it.copy(isChecked = false) })
        }
    }

    fun onBatchStartNowChanged(startNow: Boolean) {
        _uiState.update { it.copy(batchStartNow = startNow) }
    }

    fun onWebPageUrlChanged(newUrl: String) {
        _uiState.update { it.copy(webPageUrl = newUrl, webPageError = null) }
    }

    fun onFindWebPageLinks() {
        val rawUrl = _uiState.value.webPageUrl.trim()
        if (rawUrl.isEmpty()) return

        webPageFetchJob?.cancel()
        webPageProbeJob?.cancel()
        webPageFetchJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    webPageLoading = true,
                    webPageError = null,
                    webPageSearched = false,
                    webPageItems = emptyList(),
                    webPageTotalFound = 0,
                    webPageHasMoreThan500 = false,
                )
            }
            when (val outcome = webPageLinkExtractor.extractLinks(rawUrl)) {
                is WebPageExtractOutcome.Failure -> {
                    _uiState.update {
                        it.copy(
                            webPageLoading = false,
                            webPageError = outcome.message,
                        )
                    }
                }
                is WebPageExtractOutcome.Success -> {
                    val items = withContext(ioDispatcher) {
                        outcome.links.map { link ->
                            val isDup = downloadController.findDuplicateByUrl(link.url) != null
                            val isTorrentLink = isTorrentFileUrl(link.url)
                            val startChecked = link.isKnownFile && !isDup && !isTorrentLink
                            BatchLinkItem(
                                url = link.url,
                                isMagnet = false,
                                fileName = link.fileName,
                                host = link.host,
                                category = link.category,
                                isKnownFile = link.isKnownFile,
                                isProbed = false,
                                status = if (startChecked) BatchLinkStatus.CHECKING else BatchLinkStatus.READY,
                                isDuplicate = isDup,
                                isChecked = startChecked,
                            )
                        }
                    }
                    _uiState.update {
                        it.copy(
                            webPageLoading = false,
                            webPageSearched = true,
                            webPageItems = items,
                            webPageTotalFound = outcome.totalFound,
                            webPageHasMoreThan500 = outcome.hasMoreThan500,
                            webPageCategoryFilter = null,
                        )
                    }
                    val toProbe = items.filter { it.isChecked }.map { it.url }
                    if (toProbe.isNotEmpty()) {
                        launchWebPageProbes(toProbe)
                    }
                }
            }
        }
    }

    fun onWebPageFilterChanged(filter: WebPageFilter) {
        _uiState.update { state ->
            val nextBase = when (filter) {
                WebPageFilter.FILES_ONLY -> state.webPageItems.filter { it.isKnownFile }
                WebPageFilter.ALL_LINKS -> state.webPageItems
            }
            val keepCat = state.webPageCategoryFilter?.takeIf { cat -> nextBase.any { it.category == cat } }
            val updatedItems = state.webPageItems.map { item ->
                val inBase = filter == WebPageFilter.ALL_LINKS || item.isKnownFile
                val inCat = keepCat == null || item.category == keepCat
                if (inBase && inCat) item else item.copy(isChecked = false)
            }
            state.copy(
                webPageFilter = filter,
                webPageCategoryFilter = keepCat,
                webPageItems = updatedItems,
            )
        }
    }

    fun onWebPageCategoryFilterChanged(category: Category?) {
        _uiState.update { state ->
            val nextCat = if (state.webPageCategoryFilter == category) null else category
            val updatedItems = state.webPageItems.map { item ->
                val inBase = state.webPageFilter == WebPageFilter.ALL_LINKS || item.isKnownFile
                val inCat = nextCat == null || item.category == nextCat
                if (inBase && inCat) item else item.copy(isChecked = false)
            }
            state.copy(
                webPageCategoryFilter = nextCat,
                webPageItems = updatedItems,
            )
        }
    }

    fun onWebPageToggleItem(url: String) {
        var needsProbe = false
        _uiState.update { state ->
            state.copy(
                webPageItems = state.webPageItems.map { item ->
                    if (item.url == url) {
                        val nextChecked = !item.isChecked
                        if (nextChecked && !item.isProbed && !item.isMagnet) {
                            needsProbe = true
                            item.copy(isChecked = true, status = BatchLinkStatus.CHECKING)
                        } else {
                            item.copy(isChecked = nextChecked)
                        }
                    } else {
                        item
                    }
                },
            )
        }
        if (needsProbe) {
            launchWebPageProbes(listOf(url))
        }
    }

    fun onWebPageSelectAll() {
        val state = _uiState.value
        val visibleUrls = state.webPageVisibleItems.map { it.url }.toSet()
        val toProbe = ArrayList<String>()
        _uiState.update { current ->
            current.copy(
                webPageItems = current.webPageItems.map { item ->
                    if (item.url in visibleUrls) {
                        if (!item.isProbed && !item.isMagnet) {
                            toProbe.add(item.url)
                            item.copy(isChecked = true, status = BatchLinkStatus.CHECKING)
                        } else {
                            item.copy(isChecked = true)
                        }
                    } else {
                        item
                    }
                },
            )
        }
        if (toProbe.isNotEmpty()) {
            launchWebPageProbes(toProbe)
        }
    }

    fun onWebPageSelectNone() {
        val visibleUrls = _uiState.value.webPageVisibleItems.map { it.url }.toSet()
        _uiState.update { state ->
            state.copy(
                webPageItems = state.webPageItems.map { item ->
                    if (item.url in visibleUrls) item.copy(isChecked = false) else item
                },
            )
        }
    }

    fun onWebPageStartNowChanged(startNow: Boolean) {
        _uiState.update { it.copy(webPageStartNow = startNow) }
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

    fun setClipboardLink(link: String?) {
        _uiState.update { it.copy(clipboardLink = link) }
    }

    fun onUseClipboardLink() {
        val link = _uiState.value.clipboardLink ?: return
        _uiState.update { it.copy(clipboardLink = null) }
        setInitialUrl(link)
    }

    fun onTreeUriChanged(treeUri: String?) {
        val displayName = treeUri?.let { storageManager.getTreeDisplayName(it) }
        _uiState.update {
            it.copy(
                treeUri = treeUri,
                saveToName = displayName,
            )
        }
        viewModelScope.launch {
            settingsRepository.setLastAddFolderUri(treeUri)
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
        val next = !_uiState.value.showAdvanced
        _uiState.update { it.copy(showAdvanced = next) }
        viewModelScope.launch {
            settingsRepository.setAddMoreOptionsExpanded(next)
        }
    }

    fun onConnectionsChanged(connections: Int) {
        val clamped = connections.coerceIn(1, 32)
        _uiState.update { it.copy(connections = clamped) }
        viewModelScope.launch {
            settingsRepository.setLastAddConnections(clamped)
        }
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

    fun onFtpUsernameChanged(username: String) {
        _uiState.update { it.copy(ftpUsername = username) }
    }

    fun onFtpPasswordChanged(password: String) {
        _uiState.update { it.copy(ftpPassword = password) }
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
        batchProbeJob?.cancel()
        webPageFetchJob?.cancel()
        webPageProbeJob?.cancel()
        urlInputFlow.value = ""
        batchInputFlow.value = ""
        pendingTorrentBytes = null
        viewModelScope.launch {
            val settings = settingsRepository.getSettings()
            val treeUri = settings.lastAddFolderUri
            val treeName = treeUri?.let { storageManager.getTreeDisplayName(it) }
            _uiState.value = AddDownloadUiState(
                showAdvanced = settings.addMoreOptionsExpanded,
                connections = settings.lastAddConnections,
                treeUri = treeUri,
                saveToName = treeName,
                scheduleEnabled = settings.scheduleEnabled && settings.scheduleDays.isNotEmpty(),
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

    fun onDashVideoSelected(id: String) {
        _uiState.update { it.copy(selectedDashVideoId = id) }
    }

    fun onDashAudioSelected(id: String) {
        _uiState.update { it.copy(selectedDashAudioId = id) }
    }

    fun onDownloadClick() {
        val state = _uiState.value
        if (!state.canDownload) return

        if (state.addMode == AddMode.MULTIPLE) {
            val startScheduled = state.startScheduled && state.scheduleEnabled
            val startPaused = !startScheduled && !state.batchStartNow
            submitBatchItems(
                selected = state.batchItems.filter { it.isChecked },
                state = state,
                startPaused = startPaused,
                startScheduled = startScheduled,
            )
            return
        }

        if (state.addMode == AddMode.WEB_PAGE) {
            val startScheduled = state.startScheduled && state.scheduleEnabled
            val startPaused = !startScheduled && !state.webPageStartNow
            submitBatchItems(
                selected = state.webPageVisibleItems.filter { it.isChecked },
                state = state,
                startPaused = startPaused,
                startScheduled = startScheduled,
            )
            return
        }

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
            val startScheduled = state.startScheduled && state.scheduleEnabled
            val addedId = if (state.isFtp) {
                downloadController.addFtpDownload(
                    rawUrl = state.url,
                    desiredFileName = state.fileName.trim(),
                    category = state.category,
                    totalBytes = probe.totalBytes,
                    supportsRanges = probe.supportsRanges,
                    lastModified = probe.lastModified,
                    username = state.ftpUsername,
                    password = state.ftpPassword,
                    checksumType = state.checksumType,
                    checksumExpected = state.checksumValue,
                    treeUri = state.treeUri,
                    startScheduled = startScheduled,
                )
            } else if (state.isDash) {
                val chosenVideo = state.dashVideoReps.firstOrNull { it.id == state.selectedDashVideoId }
                val chosenAudio = state.dashAudioReps.firstOrNull { it.id == state.selectedDashAudioId }
                val singleUrl = when {
                    chosenVideo?.singleFileUrl != null && chosenAudio == null -> chosenVideo.singleFileUrl
                    chosenAudio?.singleFileUrl != null && chosenVideo == null -> chosenAudio.singleFileUrl
                    else -> null
                }
                if (singleUrl != null) {
                    downloadController.addHttpDownload(
                        url = singleUrl,
                        finalUrl = singleUrl,
                        desiredFileName = state.fileName.trim(),
                        mimeType = "video/mp4",
                        category = Category.VIDEO,
                        totalBytes = -1L,
                        supportsRanges = true,
                        etag = null,
                        lastModified = null,
                        headersJson = headersJson,
                        connections = state.connections,
                        treeUri = state.treeUri,
                        startScheduled = startScheduled,
                    )
                } else {
                    downloadController.addDashDownload(
                        url = state.url,
                        finalUrl = probe.finalUrl,
                        desiredFileName = state.fileName.trim(),
                        dashVideoRepId = state.selectedDashVideoId,
                        dashAudioRepId = state.selectedDashAudioId,
                        headersJson = headersJson,
                        connections = state.connections,
                        treeUri = state.treeUri,
                        startScheduled = startScheduled,
                    )
                }
            } else if (state.isHls) {
                downloadController.addHlsDownload(
                    url = state.url,
                    finalUrl = probe.finalUrl,
                    hlsVariantUrl = state.selectedHlsVariantUrl ?: probe.finalUrl,
                    desiredFileName = state.fileName.trim(),
                    headersJson = headersJson,
                    connections = state.connections,
                    treeUri = state.treeUri,
                    startScheduled = startScheduled,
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
                    startScheduled = startScheduled,
                )
            }
            onReset()
            _events.send(AddDownloadEvent.Added(addedId))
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
        val addedId = downloadController.addTorrentDownload(
            url = sourceUrl,
            desiredName = state.fileName.trim().ifBlank { "torrent" },
            totalBytes = total,
            infoHash = state.torrentInfoHash,
            selectedFileIndices = state.selectedFileIndices.sorted(),
            treeUri = state.treeUri,
            startScheduled = state.startScheduled && state.scheduleEnabled,
        )
        onReset()
        _events.send(AddDownloadEvent.Added(addedId))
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
                    isDash = false,
                    dashVideoReps = emptyList(),
                    dashAudioReps = emptyList(),
                    selectedDashVideoId = null,
                    selectedDashAudioId = null,
                    probeState = ProbeUiState.Loading,
                )
            }
            val stateSnapshot = _uiState.value
            val isFtp = FtpUrlParser.isFtpUrl(rawUrl)
            val duplicateLookupUrl = if (isFtp) {
                FtpUrlParser.parse(rawUrl)?.sanitizedUrl ?: rawUrl
            } else {
                rawUrl
            }
            val duplicate = downloadController.findDuplicateByUrl(duplicateLookupUrl)
            val headers = buildHeadersMap(stateSnapshot)
            val probeOutcome = if (isFtp) {
                ftpProbe.probe(rawUrl, stateSnapshot.ftpUsername, stateSnapshot.ftpPassword)
            } else {
                urlProbe.probe(rawUrl, headers)
            }
            when (probeOutcome) {
                is ProbeOutcome.Success -> {
                    val result = probeOutcome.result
                    if (!isFtp && MpdParser.isDash(result.finalUrl, result.mimeType)) {
                        val mpdText = withContext(ioDispatcher) {
                            dashDownloader.fetchManifest(result.finalUrl, headers)
                        }
                        if (mpdText == null) {
                            _uiState.update {
                                it.copy(
                                    probeState = ProbeUiState.Error(context.getString(R.string.error_server_no_response)),
                                    isDuplicate = duplicate != null,
                                )
                            }
                        } else {
                            when (val parsed = MpdParser.parse(result.finalUrl, mpdText)) {
                                is MpdParseOutcome.Error -> {
                                    _uiState.update {
                                        it.copy(
                                            probeState = ProbeUiState.Error(
                                                dashDownloader.mapErrorMessage(parsed.error),
                                            ),
                                            isDuplicate = duplicate != null,
                                        )
                                    }
                                }
                                is MpdParseOutcome.Success -> {
                                    val m = parsed.manifest
                                    val baseName = result.suggestedFileName
                                        .substringBeforeLast('.')
                                        .ifBlank { "video" }
                                    _uiState.update {
                                        it.copy(
                                            isDash = true,
                                            dashVideoReps = m.videoRepresentations,
                                            dashAudioReps = m.audioRepresentations,
                                            selectedDashVideoId = m.videoRepresentations.firstOrNull()?.id,
                                            selectedDashAudioId = m.audioRepresentations.firstOrNull()?.id,
                                            probeState = ProbeUiState.Success(result),
                                            fileName = "$baseName.mp4",
                                            category = Category.VIDEO,
                                            isDuplicate = duplicate != null,
                                            duplicateConfirmed = false,
                                        )
                                    }
                                }
                            }
                        }
                    } else if (!isFtp && M3u8Parser.isHls(result.finalUrl, result.mimeType)) {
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
                            probeState = ProbeUiState.Error(probeOutcome.message),
                            isDuplicate = duplicate != null,
                        )
                    }
                }
            }
        }
    }

    private fun submitBatchItems(
        selected: List<BatchLinkItem>,
        state: AddDownloadUiState,
        startPaused: Boolean,
        startScheduled: Boolean,
    ) {
        if (selected.isEmpty()) return

        _uiState.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            var firstAddedId: String? = null
            for (item in selected) {
                val addedId: String? = if (item.isMagnet) {
                    val magnet = torrentEngine.parseMagnetBasic(item.url)
                    downloadController.addTorrentDownload(
                        url = item.url,
                        desiredName = item.fileName.ifBlank { magnet?.displayName ?: "torrent" },
                        totalBytes = 0L,
                        infoHash = magnet?.infoHash,
                        selectedFileIndices = emptyList(),
                        treeUri = state.treeUri,
                        startPaused = startPaused,
                        startScheduled = startScheduled,
                    )
                } else if (isTorrentFileUrl(item.url)) {
                    val parsed = withContext(ioDispatcher) { torrentEngine.parseTorrentUri(item.url) }
                    if (parsed != null) {
                        val privatePath = withContext(ioDispatcher) {
                            storageManager.savePrivateTorrentFile(
                                parsed.infoHash,
                                parsed.torrentBytes,
                            ).absolutePath
                        }
                        downloadController.addTorrentDownload(
                            url = privatePath,
                            desiredName = parsed.name.ifBlank { "torrent" },
                            totalBytes = parsed.files.sumOf { it.size },
                            infoHash = parsed.infoHash,
                            selectedFileIndices = parsed.files.map { it.index }.sorted(),
                            treeUri = state.treeUri,
                            startPaused = startPaused,
                            startScheduled = startScheduled,
                        )
                    } else {
                        null
                    }
                } else if (item.isFtp && item.status == BatchLinkStatus.READY) {
                    val name = item.fileName.ifBlank { "download" }
                    downloadController.addFtpDownload(
                        rawUrl = item.url,
                        desiredFileName = name,
                        category = CategoryResolver.resolve(name, null),
                        totalBytes = item.totalBytes,
                        supportsRanges = item.supportsRanges,
                        lastModified = item.lastModified,
                        treeUri = state.treeUri,
                        startPaused = startPaused,
                        startScheduled = startScheduled,
                    )
                } else if (item.isFtp) {
                    when (val outcome = withContext(ioDispatcher) { ftpProbe.probe(item.url) }) {
                        is ProbeOutcome.Success -> {
                            val res = outcome.result
                            downloadController.addFtpDownload(
                                rawUrl = item.url,
                                desiredFileName = res.suggestedFileName,
                                category = res.category,
                                totalBytes = res.totalBytes,
                                supportsRanges = res.supportsRanges,
                                lastModified = res.lastModified,
                                treeUri = state.treeUri,
                                startPaused = startPaused,
                                startScheduled = startScheduled,
                            )
                        }
                        is ProbeOutcome.Failure -> {
                            val name = item.fileName.ifBlank { "download" }
                            downloadController.addFtpDownload(
                                rawUrl = item.url,
                                desiredFileName = name,
                                category = CategoryResolver.resolve(name, null),
                                totalBytes = -1L,
                                supportsRanges = false,
                                lastModified = null,
                                treeUri = state.treeUri,
                                startPaused = startPaused,
                                startScheduled = startScheduled,
                            )
                        }
                    }
                } else if (item.status == BatchLinkStatus.READY) {
                    val effectiveFinalUrl = item.finalUrl ?: item.url
                    if (MpdParser.isDash(effectiveFinalUrl, item.mimeType)) {
                        enqueueDashFromList(
                            url = item.url,
                            finalUrl = effectiveFinalUrl,
                            suggestedFileName = item.fileName,
                            connections = state.connections,
                            treeUri = state.treeUri,
                            startPaused = startPaused,
                            startScheduled = startScheduled,
                        )
                    } else if (M3u8Parser.isHls(effectiveFinalUrl, item.mimeType)) {
                        val baseName = item.fileName.substringBeforeLast('.').ifBlank { "video" }
                        downloadController.addHlsDownload(
                            url = item.url,
                            finalUrl = effectiveFinalUrl,
                            hlsVariantUrl = effectiveFinalUrl,
                            desiredFileName = "$baseName.mp4",
                            connections = state.connections,
                            treeUri = state.treeUri,
                            startPaused = startPaused,
                            startScheduled = startScheduled,
                        )
                    } else {
                        val name = item.fileName.ifBlank { "download" }
                        downloadController.addHttpDownload(
                            url = item.url,
                            finalUrl = item.finalUrl,
                            desiredFileName = name,
                            mimeType = item.mimeType,
                            category = CategoryResolver.resolve(name, item.mimeType),
                            totalBytes = item.totalBytes,
                            supportsRanges = item.supportsRanges,
                            etag = item.etag,
                            lastModified = item.lastModified,
                            connections = state.connections,
                            treeUri = state.treeUri,
                            startPaused = startPaused,
                            startScheduled = startScheduled,
                        )
                    }
                } else {
                    when (val outcome = withContext(ioDispatcher) { urlProbe.probe(item.url, emptyMap()) }) {
                        is ProbeOutcome.Success -> {
                            val res = outcome.result
                            if (MpdParser.isDash(res.finalUrl, res.mimeType)) {
                                enqueueDashFromList(
                                    url = item.url,
                                    finalUrl = res.finalUrl,
                                    suggestedFileName = res.suggestedFileName,
                                    connections = state.connections,
                                    treeUri = state.treeUri,
                                    startPaused = startPaused,
                                    startScheduled = startScheduled,
                                )
                            } else if (M3u8Parser.isHls(res.finalUrl, res.mimeType)) {
                                val baseName = res.suggestedFileName.substringBeforeLast('.').ifBlank { "video" }
                                downloadController.addHlsDownload(
                                    url = item.url,
                                    finalUrl = res.finalUrl,
                                    hlsVariantUrl = res.finalUrl,
                                    desiredFileName = "$baseName.mp4",
                                    connections = state.connections,
                                    treeUri = state.treeUri,
                                    startPaused = startPaused,
                                    startScheduled = startScheduled,
                                )
                            } else {
                                downloadController.addHttpDownload(
                                    url = item.url,
                                    finalUrl = res.finalUrl,
                                    desiredFileName = res.suggestedFileName,
                                    mimeType = res.mimeType,
                                    category = res.category,
                                    totalBytes = res.totalBytes,
                                    supportsRanges = res.supportsRanges,
                                    etag = res.etag,
                                    lastModified = res.lastModified,
                                    connections = if (res.supportsRanges) state.connections else 1,
                                    treeUri = state.treeUri,
                                    startPaused = startPaused,
                                    startScheduled = startScheduled,
                                )
                            }
                        }
                        is ProbeOutcome.Failure -> {
                            val name = item.fileName.ifBlank { "download" }
                            downloadController.addHttpDownload(
                                url = item.url,
                                finalUrl = null,
                                desiredFileName = name,
                                mimeType = null,
                                category = CategoryResolver.resolve(name, null),
                                totalBytes = -1L,
                                supportsRanges = false,
                                etag = null,
                                lastModified = null,
                                connections = 1,
                                treeUri = state.treeUri,
                                startPaused = startPaused,
                                startScheduled = startScheduled,
                            )
                        }
                    }
                }
                if (firstAddedId == null && addedId != null) {
                    firstAddedId = addedId
                }
            }
            onReset()
            _events.send(AddDownloadEvent.Added(firstAddedId))
        }
    }

    private fun parseAndProbeBatch(rawText: String) {
        batchProbeJob?.cancel()
        if (rawText.isBlank()) {
            _uiState.update {
                it.copy(
                    batchItems = emptyList(),
                    batchSkippedCount = 0,
                    batchDuplicateCount = 0,
                    batchTruncated = false,
                    batchHasTorrentFileHint = false,
                )
            }
            return
        }

        batchProbeJob = viewModelScope.launch {
            val maxLinks = 200
            val seen = LinkedHashSet<String>()
            val validUrls = ArrayList<String>()
            var skipped = 0
            var truncated = false
            var hasTorrentHint = false

            for (rawLine in rawText.lines()) {
                val line = rawLine.trim()
                if (line.isEmpty() || line.startsWith("#")) continue

                val isHttp = line.toHttpUrlOrNull() != null
                val isFtp = FtpUrlParser.isFtpUrl(line) && FtpUrlParser.parse(line) != null
                val isMagnet = line.startsWith("magnet:", ignoreCase = true) &&
                    torrentEngine.parseMagnetBasic(line) != null

                if (!isHttp && !isFtp && !isMagnet) {
                    skipped++
                    continue
                }
                if (!seen.add(line)) {
                    continue
                }
                if (validUrls.size >= maxLinks) {
                    truncated = true
                    continue
                }
                validUrls.add(line)
            }

            var duplicateCount = 0
            val parsedItems = withContext(ioDispatcher) {
                validUrls.map { url ->
                    val isFtp = FtpUrlParser.isFtpUrl(url)
                    val lookupUrl = if (isFtp) FtpUrlParser.parse(url)?.sanitizedUrl ?: url else url
                    val isDup = downloadController.findDuplicateByUrl(lookupUrl) != null
                    if (isDup) duplicateCount++
                    val isMagnet = url.startsWith("magnet:", ignoreCase = true)
                    if (isMagnet) {
                        val magnet = torrentEngine.parseMagnetBasic(url)
                        BatchLinkItem(
                            url = url,
                            isMagnet = true,
                            fileName = magnet?.displayName ?: "torrent",
                            status = BatchLinkStatus.READY,
                            isDuplicate = isDup,
                            isChecked = !isDup,
                        )
                    } else {
                        val fallbackName = if (isFtp) {
                            FtpUrlParser.parse(url)?.fileName ?: url
                        } else {
                            Uri.parse(url).lastPathSegment?.takeIf { it.isNotBlank() } ?: url
                        }
                        BatchLinkItem(
                            url = url,
                            isMagnet = false,
                            isFtp = isFtp,
                            fileName = fallbackName,
                            status = BatchLinkStatus.CHECKING,
                            isDuplicate = isDup,
                            isChecked = !isDup,
                        )
                    }
                }
            }

            _uiState.update {
                it.copy(
                    batchItems = parsedItems,
                    batchSkippedCount = skipped,
                    batchDuplicateCount = duplicateCount,
                    batchTruncated = truncated,
                    batchHasTorrentFileHint = hasTorrentHint,
                )
            }

            val semaphore = Semaphore(4)
            coroutineScope {
                parsedItems
                    .filter { !it.isMagnet }
                    .map { item ->
                        async(ioDispatcher) {
                            semaphore.withPermit {
                                if (isTorrentFileUrl(item.url)) {
                                    val parsed = torrentEngine.parseTorrentUri(item.url)
                                    if (parsed != null) {
                                        updateBatchItem(item.url) { current ->
                                            current.copy(
                                                fileName = parsed.name.ifBlank { current.fileName },
                                                category = Category.TORRENT,
                                                totalBytes = parsed.files.sumOf { it.size },
                                                isProbed = true,
                                                status = BatchLinkStatus.READY,
                                            )
                                        }
                                    } else {
                                        updateBatchItem(item.url) { current ->
                                            current.copy(
                                                isProbed = true,
                                                status = BatchLinkStatus.UNREACHABLE,
                                                isChecked = false,
                                            )
                                        }
                                    }
                                } else {
                                    val outcome = if (item.isFtp) {
                                        ftpProbe.probe(item.url)
                                    } else {
                                        urlProbe.probe(item.url, emptyMap())
                                    }
                                    when (outcome) {
                                        is ProbeOutcome.Success -> {
                                            val updated = applyHttpOrDashProbe(item, outcome.result)
                                            updateBatchItem(item.url) { updated }
                                        }
                                        is ProbeOutcome.Failure -> {
                                            updateBatchItem(item.url) { current ->
                                                current.copy(
                                                    status = BatchLinkStatus.UNREACHABLE,
                                                    isChecked = false,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    .awaitAll()
            }
        }
    }

    private fun updateBatchItem(url: String, transform: (BatchLinkItem) -> BatchLinkItem) {
        _uiState.update { state ->
            state.copy(
                batchItems = state.batchItems.map { item ->
                    if (item.url == url) transform(item) else item
                },
            )
        }
    }

    private fun launchWebPageProbes(urls: List<String>) {
        val previous = webPageProbeJob
        webPageProbeJob = viewModelScope.launch {
            previous?.join()
            val semaphore = Semaphore(4)
            coroutineScope {
                urls.map { url ->
                    async(ioDispatcher) {
                        semaphore.withPermit {
                            if (isTorrentFileUrl(url)) {
                                val parsed = torrentEngine.parseTorrentUri(url)
                                if (parsed != null) {
                                    updateWebPageItem(url) { current ->
                                        current.copy(
                                            fileName = parsed.name.ifBlank { current.fileName },
                                            category = Category.TORRENT,
                                            totalBytes = parsed.files.sumOf { it.size },
                                            isProbed = true,
                                            status = BatchLinkStatus.READY,
                                        )
                                    }
                                } else {
                                    updateWebPageItem(url) { current ->
                                        current.copy(
                                            isProbed = true,
                                            status = BatchLinkStatus.UNREACHABLE,
                                            isChecked = false,
                                        )
                                    }
                                }
                            } else {
                                when (val outcome = urlProbe.probe(url, emptyMap())) {
                                    is ProbeOutcome.Success -> {
                                        val snapshot = _uiState.value.webPageItems.firstOrNull { it.url == url }
                                            ?: BatchLinkItem(url = url)
                                        val updated = applyHttpOrDashProbe(snapshot, outcome.result)
                                        updateWebPageItem(url) { updated }
                                    }
                                    is ProbeOutcome.Failure -> {
                                        updateWebPageItem(url) { current ->
                                            current.copy(
                                                isProbed = true,
                                                status = BatchLinkStatus.UNREACHABLE,
                                                isChecked = false,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }.awaitAll()
            }
        }
    }

    private suspend fun applyHttpOrDashProbe(
        current: BatchLinkItem,
        res: com.mizan.bulldm.core.network.ProbeResult,
    ): BatchLinkItem {
        if (!current.isFtp && MpdParser.isDash(res.finalUrl, res.mimeType)) {
            val mpdText = dashDownloader.fetchManifest(res.finalUrl, emptyMap())
            val parsed = mpdText?.let { MpdParser.parse(res.finalUrl, it) }
            if (parsed is MpdParseOutcome.Success) {
                val manifest = parsed.manifest
                val bestVideo = manifest.videoRepresentations.firstOrNull()
                val bestAudio = manifest.audioRepresentations.firstOrNull()
                val estSum = listOfNotNull(
                    bestVideo?.estimatedBytes?.takeIf { it > 0L },
                    bestAudio?.estimatedBytes?.takeIf { it > 0L },
                ).sum()
                val baseName = res.suggestedFileName.substringBeforeLast('.').ifBlank { "video" }
                return current.copy(
                    fileName = "$baseName.mp4",
                    category = Category.VIDEO,
                    totalBytes = if (estSum > 0L) estSum else -1L,
                    mimeType = res.mimeType ?: "application/dash+xml",
                    supportsRanges = true,
                    etag = res.etag,
                    lastModified = res.lastModified,
                    finalUrl = res.finalUrl,
                    isProbed = true,
                    status = BatchLinkStatus.READY,
                )
            }
            return current.copy(
                isProbed = true,
                status = BatchLinkStatus.UNREACHABLE,
                isChecked = false,
            )
        }
        return current.copy(
            fileName = res.suggestedFileName,
            category = res.category,
            totalBytes = res.totalBytes,
            mimeType = res.mimeType,
            supportsRanges = res.supportsRanges,
            etag = res.etag,
            lastModified = res.lastModified,
            finalUrl = res.finalUrl,
            isProbed = true,
            status = BatchLinkStatus.READY,
        )
    }

    private suspend fun enqueueDashFromList(
        url: String,
        finalUrl: String,
        suggestedFileName: String,
        connections: Int,
        treeUri: String?,
        startPaused: Boolean,
        startScheduled: Boolean,
    ): String? {
        val mpdText = withContext(ioDispatcher) { dashDownloader.fetchManifest(finalUrl, emptyMap()) } ?: return null
        val parsed = MpdParser.parse(finalUrl, mpdText) as? MpdParseOutcome.Success ?: return null
        val manifest = parsed.manifest
        val bestVideo = manifest.videoRepresentations.firstOrNull()
        val bestAudio = manifest.audioRepresentations.firstOrNull()
        val baseName = suggestedFileName.substringBeforeLast('.').ifBlank { "video" }
        return downloadController.addDashDownload(
            url = url,
            finalUrl = finalUrl,
            desiredFileName = "$baseName.mp4",
            dashVideoRepId = bestVideo?.id,
            dashAudioRepId = bestAudio?.id,
            connections = connections,
            treeUri = treeUri,
            startPaused = startPaused,
            startScheduled = startScheduled,
        )
    }

    private fun isTorrentFileUrl(url: String): Boolean {
        val cleanPath = url.substringBefore('?').substringBefore('#')
        return (url.startsWith("http://", ignoreCase = true) ||
            url.startsWith("https://", ignoreCase = true)) &&
            cleanPath.endsWith(".torrent", ignoreCase = true)
    }

    private fun updateWebPageItem(url: String, transform: (BatchLinkItem) -> BatchLinkItem) {
        _uiState.update { state ->
            state.copy(
                webPageItems = state.webPageItems.map { item ->
                    if (item.url == url) transform(item) else item
                },
            )
        }
    }

    override fun onCleared() {
        probeJob?.cancel()
        batchProbeJob?.cancel()
        webPageFetchJob?.cancel()
        webPageProbeJob?.cancel()
    }

    private fun buildHeadersMap(state: AddDownloadUiState): Map<String, String> {
        val map = linkedMapOf<String, String>()
        state.referer.trim().takeIf { it.isNotEmpty() }?.let { map["Referer"] = it }
        state.cookie.trim().takeIf { it.isNotEmpty() }?.let { map["Cookie"] = it }
        state.userAgent.trim().takeIf { it.isNotEmpty() }?.let { map["User-Agent"] = it }
        return map
    }
}
