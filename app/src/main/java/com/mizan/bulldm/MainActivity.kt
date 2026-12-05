package com.mizan.bulldm

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.mizan.bulldm.core.datastore.SettingsRepository
import com.mizan.bulldm.core.model.AppSettings
import com.mizan.bulldm.core.model.ThemeMode
import com.mizan.bulldm.intake.ClipboardLinkDetector
import com.mizan.bulldm.intake.IncomingLinkParser
import com.mizan.bulldm.ui.navigation.BullNavHost
import com.mizan.bulldm.ui.theme.BullMotion
import com.mizan.bulldm.ui.theme.BullTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var clipboardLinkDetector: ClipboardLinkDetector

    private val pendingIncomingUrl = MutableStateFlow<String?>(null)
    private val copiedLinkEvents = Channel<String>(Channel.BUFFERED)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        splashScreen.setOnExitAnimationListener { splashScreenView ->
            val reduceMotion = Settings.Global.getFloat(
                contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f

            if (reduceMotion) {
                splashScreenView.remove()
                return@setOnExitAnimationListener
            }

            val iconView = splashScreenView.iconView
            val fadeOut = ObjectAnimator.ofFloat(splashScreenView.view, View.ALPHA, 1f, 0f)
            val scaleX = ObjectAnimator.ofFloat(iconView, View.SCALE_X, 1f, 1.15f)
            val scaleY = ObjectAnimator.ofFloat(iconView, View.SCALE_Y, 1f, 1.15f)
            val iconFade = ObjectAnimator.ofFloat(iconView, View.ALPHA, 1f, 0f)

            AnimatorSet().apply {
                playTogether(fadeOut, scaleX, scaleY, iconFade)
                duration = BullMotion.DurationSplashExitMs
                interpolator = DecelerateInterpolator()
                doOnEnd { splashScreenView.remove() }
                start()
            }
        }

        IncomingLinkParser.extractFromIntent(intent)?.let { url ->
            pendingIncomingUrl.value = url
        }

        enableEdgeToEdge()
        setContent {
            val settings by settingsRepository.settingsFlow.collectAsStateWithLifecycle(
                initialValue = AppSettings(),
            )
            val incomingUrl by pendingIncomingUrl.collectAsStateWithLifecycle()
            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            BullTheme(
                darkTheme = darkTheme,
                dynamicColor = settings.dynamicColor,
            ) {
                BullNavHost(
                    incomingUrl = incomingUrl,
                    onConsumeIncomingUrl = { pendingIncomingUrl.value = null },
                    copiedLinkFlow = copiedLinkEvents.receiveAsFlow(),
                )
            }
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
