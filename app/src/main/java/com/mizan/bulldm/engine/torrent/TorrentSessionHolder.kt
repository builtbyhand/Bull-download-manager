package com.mizan.bulldm.engine.torrent

import com.mizan.bulldm.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.libtorrent4j.SessionManager
import org.libtorrent4j.SessionParams
import org.libtorrent4j.SettingsPack
import org.libtorrent4j.swig.settings_pack
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TorrentSessionHolder @Inject constructor(
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val mutex = Mutex()

    @Volatile
    private var session: SessionManager? = null
    private var activeCount: Int = 0
    private var idleStopJob: Job? = null

    suspend fun acquireSession(
        downloadLimitBytesPerSec: Long,
        uploadLimitBytesPerSec: Long,
    ): SessionManager = mutex.withLock {
        idleStopJob?.cancel()
        idleStopJob = null

        val existing = session
        if (existing != null && existing.isRunning) {
            applyLimits(existing, downloadLimitBytesPerSec, uploadLimitBytesPerSec)
            activeCount++
            return@withLock existing
        }

        val pack = SettingsPack().apply {
            setBoolean(settings_pack.bool_types.enable_dht.swigValue(), true)
            setBoolean(settings_pack.bool_types.enable_lsd.swigValue(), true)
            setBoolean(settings_pack.bool_types.enable_upnp.swigValue(), true)
            setBoolean(settings_pack.bool_types.enable_natpmp.swigValue(), true)
            setInteger(
                settings_pack.int_types.out_enc_policy.swigValue(),
                settings_pack.enc_policy.pe_enabled.swigValue(),
            )
            setInteger(
                settings_pack.int_types.in_enc_policy.swigValue(),
                settings_pack.enc_policy.pe_enabled.swigValue(),
            )
            downloadRateLimit(downloadLimitBytesPerSec.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt())
            uploadRateLimit(uploadLimitBytesPerSec.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt())
        }

        val manager = SessionManager()
        manager.start(SessionParams(pack))
        session = manager
        activeCount++
        manager
    }

    suspend fun releaseSession() = mutex.withLock {
        if (activeCount > 0) {
            activeCount--
        }
        if (activeCount == 0) {
            idleStopJob?.cancel()
            idleStopJob = scope.launch {
                delay(IDLE_STOP_DELAY_MS)
                mutex.withLock {
                    if (activeCount == 0) {
                        session?.stop()
                        session = null
                    }
                }
            }
        }
    }

    fun updateLimits(
        downloadLimitBytesPerSec: Long,
        uploadLimitBytesPerSec: Long,
    ) {
        val current = session ?: return
        if (!current.isRunning) return
        applyLimits(current, downloadLimitBytesPerSec, uploadLimitBytesPerSec)
    }

    private fun applyLimits(
        manager: SessionManager,
        downloadLimitBytesPerSec: Long,
        uploadLimitBytesPerSec: Long,
    ) {
        manager.downloadRateLimit(downloadLimitBytesPerSec.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt())
        manager.uploadRateLimit(uploadLimitBytesPerSec.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt())
    }

    private companion object {
        const val IDLE_STOP_DELAY_MS = 30_000L
    }
}
