package com.mizan.bulldm.ui.screens.tips

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.mizan.bulldm.R
import com.mizan.bulldm.ui.theme.BullHapticEvent
import com.mizan.bulldm.ui.theme.Dimens
import com.mizan.bulldm.ui.theme.pressScale
import com.mizan.bulldm.ui.theme.rememberBullHaptics

enum class TipAction {
    OPEN_ADD_SHEET,
    OPEN_DOWNLOADS,
    OPEN_SCHEDULE,
}

private data class TipCardData(
    val titleRes: Int,
    val bodyRes: Int,
    val action: TipAction,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TipsScreen(
    onBack: () -> Unit,
    onTryTip: (TipAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBullHaptics()
    val tips = remember {
        listOf(
            TipCardData(R.string.tips_paste_title, R.string.tips_paste_body, TipAction.OPEN_ADD_SHEET),
            TipCardData(R.string.tips_swipe_title, R.string.tips_swipe_body, TipAction.OPEN_DOWNLOADS),
            TipCardData(R.string.tips_select_title, R.string.tips_select_body, TipAction.OPEN_DOWNLOADS),
            TipCardData(R.string.tips_schedule_title, R.string.tips_schedule_body, TipAction.OPEN_SCHEDULE),
            TipCardData(R.string.tips_webpage_title, R.string.tips_webpage_body, TipAction.OPEN_ADD_SHEET),
            TipCardData(R.string.tips_streams_title, R.string.tips_streams_body, TipAction.OPEN_ADD_SHEET),
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tips_title)) },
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
                    .padding(Dimens.Space16),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
            ) {
                tips.forEach { tip ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(Dimens.Space16),
                            verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
                        ) {
                            Text(
                                text = stringResource(tip.titleRes),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(tip.bodyRes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                val trySource = remember { MutableInteractionSource() }
                                TextButton(
                                    onClick = {
                                        haptics.perform(BullHapticEvent.Tap)
                                        onTryTip(tip.action)
                                    },
                                    interactionSource = trySource,
                                    modifier = Modifier
                                        .heightIn(min = Dimens.MinTouchTarget)
                                        .pressScale(trySource),
                                ) {
                                    Text(stringResource(R.string.tips_try_it))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
