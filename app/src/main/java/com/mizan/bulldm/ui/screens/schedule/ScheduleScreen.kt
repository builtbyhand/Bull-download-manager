package com.mizan.bulldm.ui.screens.schedule

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mizan.bulldm.R
import com.mizan.bulldm.core.model.AppSettings
import com.mizan.bulldm.core.util.Formatters
import com.mizan.bulldm.engine.ScheduleWindowCalculator
import com.mizan.bulldm.ui.components.BullAlertDialog
import com.mizan.bulldm.ui.theme.BullHapticEvent
import com.mizan.bulldm.ui.theme.BullMotion
import com.mizan.bulldm.ui.theme.Dimens
import com.mizan.bulldm.ui.theme.LocalAnimationMode
import com.mizan.bulldm.ui.theme.LocalReduceMotion
import com.mizan.bulldm.ui.theme.pressScale
import com.mizan.bulldm.ui.theme.rememberBullHaptics
import com.mizan.bulldm.ui.theme.withTabularNumerals
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

private val scheduleSpeedOptions: List<Long> = listOf(
    0L,
    256L * 1024L,
    512L * 1024L,
    1024L * 1024L,
    2L * 1024L * 1024L,
    5L * 1024L * 1024L,
    10L * 1024L * 1024L,
)

@Composable
fun ScheduleScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScheduleViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshExactAlarmPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    ScheduleScreenContent(
        uiState = uiState,
        onBack = onBack,
        onEnabledChanged = viewModel::onEnabledChanged,
        onStartTimeChanged = viewModel::onStartTimeChanged,
        onStopAtEndChanged = viewModel::onStopAtEndChanged,
        onEndTimeChanged = viewModel::onEndTimeChanged,
        onToggleDay = viewModel::onToggleDay,
        onSpeedLimitChanged = viewModel::onSpeedLimitChanged,
        onWifiOnlyChanged = viewModel::onWifiOnlyChanged,
        onRequestExactAlarm = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
                runCatching { context.startActivity(intent) }
            }
        },
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScheduleScreenContent(
    uiState: ScheduleUiState,
    onBack: () -> Unit,
    onEnabledChanged: (Boolean) -> Unit,
    onStartTimeChanged: (Int, Int) -> Unit,
    onStopAtEndChanged: (Boolean) -> Unit,
    onEndTimeChanged: (Int, Int) -> Unit,
    onToggleDay: (DayOfWeek) -> Unit,
    onSpeedLimitChanged: (Long) -> Unit,
    onWifiOnlyChanged: (Boolean) -> Unit,
    onRequestExactAlarm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBullHaptics()
    var showStartPicker by rememberSaveable { mutableStateOf(false) }
    var showEndPicker by rememberSaveable { mutableStateOf(false) }
    var showSpeedDialog by rememberSaveable { mutableStateOf(false) }
    val reduceMotion = LocalReduceMotion.current
    val animationMode = LocalAnimationMode.current

    val locale = LocalLocale.current.platformLocale
    val timeFormatter = remember(locale) {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
    }
    val startText = LocalTime.of(uiState.startHour, uiState.startMinute).format(timeFormatter)
    val endText = LocalTime.of(uiState.endHour, uiState.endMinute).format(timeFormatter)

    val nextStatusText = rememberNextStatusLine(uiState, timeFormatter)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.schedule_title)) },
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
                    .padding(bottom = Dimens.Space24),
            ) {
                val enableRowSource = remember { MutableInteractionSource() }
                val enableSwitchSource = remember { MutableInteractionSource() }
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(enableRowSource)
                        .clickable(
                            interactionSource = enableRowSource,
                            indication = LocalIndication.current,
                        ) {
                            val next = !uiState.enabled
                            haptics.performToggle(next)
                            onEnabledChanged(next)
                        },
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.schedule_enable_title),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = uiState.enabled,
                            onCheckedChange = {
                                haptics.performToggle(it)
                                onEnabledChanged(it)
                            },
                            interactionSource = enableSwitchSource,
                            modifier = Modifier.pressScale(enableSwitchSource),
                        )
                    },
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.Space16, vertical = Dimens.Space8),
                ) {
                    AnimatedContent(
                        targetState = nextStatusText,
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(BullMotion.reducedFadeTween(animationMode)) togetherWith
                                    fadeOut(BullMotion.reducedFadeTween(animationMode))
                            } else {
                                fadeIn(BullMotion.containerTween(BullMotion.DurationShortMs)) togetherWith
                                    fadeOut(BullMotion.containerTween(BullMotion.DurationShortMs))
                            }
                        },
                        label = "schedule_next_line",
                        modifier = Modifier.padding(Dimens.Space16),
                    ) { text ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium.withTabularNumerals(),
                            color = if (uiState.enabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !uiState.canScheduleExactAlarms) {
                    val exactSource = remember { MutableInteractionSource() }
                    ListItem(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimens.MinTouchTarget)
                            .pressScale(exactSource)
                            .clickable(
                                interactionSource = exactSource,
                                indication = LocalIndication.current,
                            ) {
                                haptics.perform(BullHapticEvent.Tap)
                                onRequestExactAlarm()
                            },
                        headlineContent = {
                            Text(
                                text = stringResource(R.string.schedule_exact_alarm_title),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                        supportingContent = {
                            Text(
                                text = stringResource(R.string.schedule_exact_alarm_summary),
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

                val startSource = remember { MutableInteractionSource() }
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(startSource)
                        .clickable(
                            interactionSource = startSource,
                            indication = LocalIndication.current,
                        ) {
                            haptics.perform(BullHapticEvent.Tap)
                            showStartPicker = true
                        },
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.schedule_start_time),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = startText,
                            style = MaterialTheme.typography.bodyMedium.withTabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )

                val stopRowSource = remember { MutableInteractionSource() }
                val stopSwitchSource = remember { MutableInteractionSource() }
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(stopRowSource)
                        .clickable(
                            interactionSource = stopRowSource,
                            indication = LocalIndication.current,
                        ) {
                            val next = !uiState.stopAtEnd
                            haptics.performToggle(next)
                            onStopAtEndChanged(next)
                        },
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.schedule_stop_at_end),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = stringResource(R.string.schedule_stop_at_end_summary),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = uiState.stopAtEnd,
                            onCheckedChange = {
                                haptics.performToggle(it)
                                onStopAtEndChanged(it)
                            },
                            interactionSource = stopSwitchSource,
                            modifier = Modifier.pressScale(stopSwitchSource),
                        )
                    },
                )

                if (uiState.stopAtEnd) {
                    val endSource = remember { MutableInteractionSource() }
                    ListItem(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimens.MinTouchTarget)
                            .pressScale(endSource)
                            .clickable(
                                interactionSource = endSource,
                                indication = LocalIndication.current,
                            ) {
                                haptics.perform(BullHapticEvent.Tap)
                                showEndPicker = true
                            },
                        headlineContent = {
                            Text(
                                text = stringResource(R.string.schedule_end_time),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                        supportingContent = {
                            Text(
                                text = endText,
                                style = MaterialTheme.typography.bodyMedium.withTabularNumerals(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.Space16, vertical = Dimens.Space12),
                    verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
                ) {
                    Text(
                        text = stringResource(R.string.schedule_days_label),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    val orderedDays = remember(locale) {
                        val firstDay = WeekFields.of(locale).firstDayOfWeek
                        List(7) { offset -> firstDay.plus(offset.toLong()) }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
                        verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
                    ) {
                        orderedDays.forEach { day ->
                            val selected = day in uiState.days
                            val daySource = remember { MutableInteractionSource() }
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    haptics.performToggle(!selected)
                                    onToggleDay(day)
                                },
                                label = {
                                    Text(day.getDisplayName(TextStyle.SHORT, locale))
                                },
                                interactionSource = daySource,
                                modifier = Modifier
                                    .heightIn(min = Dimens.MinTouchTarget)
                                    .pressScale(daySource),
                            )
                        }
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = Dimens.Space16, vertical = Dimens.Space8),
                )

                val speedLabel = if (uiState.speedLimitBytesPerSec <= 0L) {
                    stringResource(R.string.schedule_speed_no_extra)
                } else {
                    Formatters.formatSpeed(uiState.speedLimitBytesPerSec)
                }
                val speedRowSource = remember { MutableInteractionSource() }
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(speedRowSource)
                        .clickable(
                            interactionSource = speedRowSource,
                            indication = LocalIndication.current,
                        ) {
                            haptics.perform(BullHapticEvent.Tap)
                            showSpeedDialog = true
                        },
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.schedule_speed_limit_title),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = speedLabel,
                            style = MaterialTheme.typography.bodyMedium.withTabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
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
                            text = stringResource(R.string.schedule_wifi_only_title),
                            style = MaterialTheme.typography.bodyLarge,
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
            }
        }
    }

    if (showStartPicker) {
        TimePickerDialog(
            initialHour = uiState.startHour,
            initialMinute = uiState.startMinute,
            title = stringResource(R.string.schedule_start_time),
            onConfirm = { h, m ->
                onStartTimeChanged(h, m)
                showStartPicker = false
            },
            onDismiss = { showStartPicker = false },
        )
    }

    if (showEndPicker) {
        TimePickerDialog(
            initialHour = uiState.endHour,
            initialMinute = uiState.endMinute,
            title = stringResource(R.string.schedule_end_time),
            onConfirm = { h, m ->
                onEndTimeChanged(h, m)
                showEndPicker = false
            },
            onDismiss = { showEndPicker = false },
        )
    }

    if (showSpeedDialog) {
        BullAlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text(stringResource(R.string.schedule_speed_limit_title)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    scheduleSpeedOptions.forEach { limit ->
                        val label = if (limit == 0L) {
                            stringResource(R.string.schedule_speed_no_extra)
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
                                    showSpeedDialog = false
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = uiState.speedLimitBytesPerSec == limit,
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    onSpeedLimitChanged(limit)
                                    showSpeedDialog = false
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
                        showSpeedDialog = false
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    title: String,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBullHaptics()
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
    )
    BullAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            TimePicker(state = state)
        },
        confirmButton = {
            val okSource = remember { MutableInteractionSource() }
            TextButton(
                onClick = {
                    haptics.perform(BullHapticEvent.Tap)
                    onConfirm(state.hour, state.minute)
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
                    onDismiss()
                },
                interactionSource = cancelSource,
                modifier = Modifier.pressScale(cancelSource),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun rememberNextStatusLine(
    uiState: ScheduleUiState,
    timeFormatter: DateTimeFormatter,
): String {
    if (!uiState.enabled || uiState.days.isEmpty()) {
        return stringResource(R.string.schedule_next_off)
    }
    val settings = AppSettings(
        scheduleEnabled = uiState.enabled,
        scheduleStartHour = uiState.startHour,
        scheduleStartMinute = uiState.startMinute,
        scheduleStopAtEnd = uiState.stopAtEnd,
        scheduleEndHour = uiState.endHour,
        scheduleEndMinute = uiState.endMinute,
        scheduleDays = uiState.days,
    )
    val now = ZonedDateTime.now()
    if (ScheduleWindowCalculator.isWithinWindow(settings, now)) {
        val end = ScheduleWindowCalculator.nextWindowEnd(settings, now)
        if (end != null) {
            return stringResource(R.string.schedule_next_active, end.toLocalTime().format(timeFormatter))
        }
    }
    val nextStart = ScheduleWindowCalculator.nextWindowStart(settings, now)
        ?: return stringResource(R.string.schedule_next_off)
    val formattedTime = nextStart.toLocalTime().format(timeFormatter)
    val today = now.toLocalDate()
    return when (nextStart.toLocalDate()) {
        today -> {
            if (nextStart.hour >= 18) {
                stringResource(R.string.schedule_next_tonight, formattedTime)
            } else {
                stringResource(R.string.schedule_next_today, formattedTime)
            }
        }
        else -> {
            val locale = LocalLocale.current.platformLocale
            val dayName = nextStart.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
            stringResource(R.string.schedule_next_day, dayName, formattedTime)
        }
    }
}
