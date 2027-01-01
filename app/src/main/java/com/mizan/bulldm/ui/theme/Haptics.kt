package com.mizan.bulldm.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

enum class BullHapticEvent {
    Tap,
    Toggle,
    Success,
    Warning,
    Error,
    SwipeThreshold,
}

@Immutable
class BullHaptics(
    private val hapticFeedback: HapticFeedback,
    private val enabled: Boolean,
) {
    fun perform(event: BullHapticEvent) {
        if (!enabled) return
        val type = when (event) {
            BullHapticEvent.Tap -> HapticFeedbackType.VirtualKey
            BullHapticEvent.Toggle -> HapticFeedbackType.ToggleOn
            BullHapticEvent.Success -> HapticFeedbackType.Confirm
            BullHapticEvent.Warning -> HapticFeedbackType.Reject
            BullHapticEvent.Error -> HapticFeedbackType.Reject
            BullHapticEvent.SwipeThreshold -> HapticFeedbackType.GestureThresholdActivate
        }
        hapticFeedback.performHapticFeedback(type)
    }

    fun performToggle(checked: Boolean) {
        if (!enabled) return
        val type = if (checked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
        hapticFeedback.performHapticFeedback(type)
    }
}

val LocalHapticsEnabled = staticCompositionLocalOf { true }

@Composable
fun rememberBullHaptics(): BullHaptics {
    val hapticFeedback = LocalHapticFeedback.current
    val enabled = LocalHapticsEnabled.current
    return remember(hapticFeedback, enabled) {
        BullHaptics(hapticFeedback, enabled)
    }
}
