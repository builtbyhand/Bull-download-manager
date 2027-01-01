package com.mizan.bulldm

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.mizan.bulldm.core.datastore.SettingsRepository
import com.mizan.bulldm.core.model.AppSettings
import com.mizan.bulldm.core.model.ThemeMode
import com.mizan.bulldm.data.DownloadController
import com.mizan.bulldm.intake.ClipboardLinkDetector
import com.mizan.bulldm.intake.IncomingLinkParser
import com.mizan.bulldm.service.ScheduleAlarmManager
import com.mizan.bulldm.ui.components.SplashOverlay
import com.mizan.bulldm.ui.navigation.BullNavHost
import com.mizan.bulldm.ui.theme.BullTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var clipboardLinkDetector: ClipboardLinkDetector

    @Inject
    lateinit var downloadController: DownloadController

    @Inject
    lateinit var scheduleAlarmManager: ScheduleAlarmManager

    private val pendingIncomingUrl = MutableStateFlow<String?>(null)
    private val copiedLinkEvents = Channel<String>(Channel.BUFFERED)
    private val startInWelcome = MutableStateFlow<Boolean?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        splashScreen.setOnExitAnimationListener { splashScreenView ->
            splashScreenView.remove()
        }

        IncomingLinkParser.extractFromIntent(intent)?.let { url ->
            pendingIncomingUrl.value = url
        }

        lifecycleScope.launch {
            downloadController.flushPendingDeletions()
            val hasDownloads = downloadController.allDownloads.first().isNotEmpty()
            startInWelcome.value = settingsRepository.shouldShowWelcomeOnLaunch(hasDownloads)
            downloadController.startScheduledIfInWindow()
        }

        enableEdgeToEdge()
        setContent {
            val settings by settingsRepository.settingsFlow.collectAsStateWithLifecycle(
                initialValue = AppSettings(),
            )
            val incomingUrl by pendingIncomingUrl.collectAsStateWithLifecycle()
            val showWelcomeOnStart by startInWelcome.collectAsStateWithLifecycle()
            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            BullTheme(
                darkTheme = darkTheme,
                dynamicColor = settings.dynamicColor,
                accentColor = settings.accentColor,
                animationMode = settings.animationMode,
                hapticsEnabled = settings.hapticsEnabled,
            ) {
                var showSplash by rememberSaveable { mutableStateOf(true) }
                Box(modifier = Modifier.fillMaxSize()) {
                    if (showWelcomeOnStart != null) {
                        BullNavHost(
                            startInWelcome = showWelcomeOnStart == true,
                            incomingUrl = incomingUrl,
                            onConsumeIncomingUrl = { pendingIncomingUrl.value = null },
                            copiedLinkFlow = copiedLinkEvents.receiveAsFlow(),
                        )
                    }
                    if (showSplash) {
                        SplashOverlay(onFinished = { showSplash = false })
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch {
            scheduleAlarmManager.rearmAlarms()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        IncomingLinkParser.extractFromIntent(intent)?.let { url ->
            pendingIncomingUrl.value = url
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return
        lifecycleScope.launch {
            val settings = settingsRepository.getSettings()
            if (settings.detectCopiedLinks) {
                clipboardLinkDetector.detectNewCopiedUrl()?.let { url ->
                    copiedLinkEvents.trySend(url)
                }
            }
        }
    }
}
