package com.mizan.bulldm.ui.screens.welcome

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mizan.bulldm.R
import com.mizan.bulldm.ui.theme.BullHapticEvent
import com.mizan.bulldm.ui.theme.BullMotion
import com.mizan.bulldm.ui.theme.Dimens
import com.mizan.bulldm.ui.theme.LocalAnimationMode
import com.mizan.bulldm.ui.theme.LocalReduceMotion
import com.mizan.bulldm.ui.theme.pressScale
import com.mizan.bulldm.ui.theme.rememberBullHaptics
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WelcomeScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WelcomeViewModel = hiltViewModel(),
) {
    val saveLocationName by viewModel.saveLocationName.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = rememberBullHaptics()
    val reduceMotion = LocalReduceMotion.current
    val animationMode = LocalAnimationMode.current
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { 3 })

    val finishWelcome = {
        viewModel.onCompleteWelcome(onFinished)
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching { context.contentResolver.takePersistableUriPermission(uri, flags) }
            viewModel.onSaveTreeUriChanged(uri.toString())
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        finishWelcome()
    }

    val requestNotificationsOrFinish = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val alreadyGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (alreadyGranted) {
                finishWelcome()
            } else {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            finishWelcome()
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = Dimens.Space24, vertical = Dimens.Space16),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                val skipSource = remember { MutableInteractionSource() }
                TextButton(
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        finishWelcome()
                    },
                    interactionSource = skipSource,
                    modifier = Modifier
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(skipSource),
                ) {
                    Text(stringResource(R.string.welcome_skip))
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = Dimens.MaxContentWidth)
                    .fillMaxWidth(),
            ) { page ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = Dimens.Space16),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    when (page) {
                        0 -> {
                            WelcomeDownloadsIllustration()
                            Spacer(modifier = Modifier.height(Dimens.Space24))
                            Text(
                                text = stringResource(R.string.welcome_page1_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(Dimens.Space12))
                            Text(
                                text = stringResource(R.string.welcome_page1_body),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                        1 -> {
                            WelcomeFolderIllustration()
                            Spacer(modifier = Modifier.height(Dimens.Space24))
                            Text(
                                text = stringResource(R.string.welcome_page2_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(Dimens.Space12))
                            Text(
                                text = stringResource(R.string.welcome_page2_body),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(Dimens.Space16))
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                Text(
                                    text = saveLocationName ?: stringResource(R.string.settings_save_location_default),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(
                                        horizontal = Dimens.Space16,
                                        vertical = Dimens.Space12,
                                    ),
                                )
                            }
                            Spacer(modifier = Modifier.height(Dimens.Space16))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
                                verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
                            ) {
                                val chooseSource = remember { MutableInteractionSource() }
                                OutlinedButton(
                                    onClick = {
                                        haptics.perform(BullHapticEvent.Tap)
                                        folderPickerLauncher.launch(null)
                                    },
                                    interactionSource = chooseSource,
                                    modifier = Modifier
                                        .heightIn(min = Dimens.MinTouchTarget)
                                        .pressScale(chooseSource),
                                ) {
                                    Text(stringResource(R.string.welcome_choose_folder))
                                }
                                if (saveLocationName != null) {
                                    val defaultSource = remember { MutableInteractionSource() }
                                    TextButton(
                                        onClick = {
                                            haptics.perform(BullHapticEvent.Tap)
                                            viewModel.onSaveTreeUriChanged(null)
                                        },
                                        interactionSource = defaultSource,
                                        modifier = Modifier
                                            .heightIn(min = Dimens.MinTouchTarget)
                                            .pressScale(defaultSource),
                                    ) {
                                        Text(stringResource(R.string.welcome_keep_default))
                                    }
                                }
                            }
                        }
                        else -> {
                            WelcomeNotificationsIllustration()
                            Spacer(modifier = Modifier.height(Dimens.Space24))
                            Text(
                                text = stringResource(R.string.welcome_page3_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(Dimens.Space12))
                            Text(
                                text = stringResource(R.string.welcome_page3_body),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(Dimens.Space16))
                            val notNowSource = remember { MutableInteractionSource() }
                            TextButton(
                                onClick = {
                                    haptics.perform(BullHapticEvent.Tap)
                                    finishWelcome()
                                },
                                interactionSource = notNowSource,
                                modifier = Modifier
                                    .heightIn(min = Dimens.MinTouchTarget)
                                    .pressScale(notNowSource),
                            ) {
                                Text(stringResource(R.string.welcome_not_now))
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .widthIn(max = Dimens.MaxContentWidth)
                    .fillMaxWidth()
                    .padding(top = Dimens.Space16),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(3) { index ->
                        val selected = pagerState.currentPage == index
                        val width by animateDpAsState(
                            targetValue = if (selected) {
                                Dimens.WelcomeIndicatorSelectedWidth
                            } else {
                                Dimens.WelcomeIndicatorWidth
                            },
                            animationSpec = if (reduceMotion) {
                                BullMotion.reducedFadeTween(animationMode)
                            } else {
                                BullMotion.snappySpring()
                            },
                            label = "welcome_indicator_width_$index",
                        )
                        val color by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            animationSpec = if (reduceMotion) {
                                BullMotion.reducedFadeTween(animationMode)
                            } else {
                                BullMotion.feedbackTween()
                            },
                            label = "welcome_indicator_color_$index",
                        )
                        Box(
                            modifier = Modifier
                                .width(width)
                                .height(Dimens.WelcomeIndicatorHeight)
                                .clip(CircleShape)
                                .background(color),
                        )
                    }
                }

                val nextSource = remember { MutableInteractionSource() }
                val isLastPage = pagerState.currentPage == 2
                Button(
                    onClick = {
                        haptics.perform(BullHapticEvent.Tap)
                        if (isLastPage) {
                            requestNotificationsOrFinish()
                        } else {
                            coroutineScope.launch {
                                val next = (pagerState.currentPage + 1).coerceAtMost(2)
                                if (reduceMotion) {
                                    pagerState.scrollToPage(next)
                                } else {
                                    pagerState.animateScrollToPage(next)
                                }
                            }
                        }
                    },
                    interactionSource = nextSource,
                    modifier = Modifier
                        .heightIn(min = Dimens.MinTouchTarget)
                        .pressScale(nextSource),
                ) {
                    Text(
                        stringResource(
                            if (isLastPage) R.string.welcome_allow_notifications else R.string.welcome_next,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeDownloadsIllustration() {
    val primary = MaterialTheme.colorScheme.primary
    val container = MaterialTheme.colorScheme.primaryContainer
    val tertiary = MaterialTheme.colorScheme.tertiary
    Canvas(modifier = Modifier.size(Dimens.WelcomeIllustrationSize)) {
        val w = size.width
        val h = size.height
        drawCircle(color = container, radius = w * 0.45f)

        val barLeft = w * 0.28f
        val barWidth = w * 0.44f
        val barHeight = Dimens.WelcomeIndicatorHeight.toPx()
        drawRoundRect(
            color = primary.copy(alpha = 0.35f),
            topLeft = Offset(barLeft, h * 0.26f),
            size = Size(barWidth, barHeight),
            cornerRadius = CornerRadius(barHeight / 2f),
        )
        drawRoundRect(
            color = primary,
            topLeft = Offset(barLeft, h * 0.26f),
            size = Size(barWidth * 0.72f, barHeight),
            cornerRadius = CornerRadius(barHeight / 2f),
        )
        drawRoundRect(
            color = tertiary.copy(alpha = 0.35f),
            topLeft = Offset(barLeft, h * 0.38f),
            size = Size(barWidth, barHeight),
            cornerRadius = CornerRadius(barHeight / 2f),
        )
        drawRoundRect(
            color = tertiary,
            topLeft = Offset(barLeft, h * 0.38f),
            size = Size(barWidth * 0.48f, barHeight),
            cornerRadius = CornerRadius(barHeight / 2f),
        )

        val arrowPath = Path().apply {
            moveTo(w * 0.5f, h * 0.52f)
            lineTo(w * 0.5f, h * 0.76f)
            moveTo(w * 0.38f, h * 0.65f)
            lineTo(w * 0.5f, h * 0.77f)
            lineTo(w * 0.62f, h * 0.65f)
        }
        drawPath(
            path = arrowPath,
            color = primary,
            style = Stroke(
                width = Dimens.WelcomeIllustrationEmphasisStroke.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

@Composable
private fun WelcomeFolderIllustration() {
    val primary = MaterialTheme.colorScheme.primary
    val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer
    val onSecondary = MaterialTheme.colorScheme.onSecondaryContainer
    Canvas(modifier = Modifier.size(Dimens.WelcomeIllustrationSize)) {
        val w = size.width
        val h = size.height
        drawCircle(color = secondaryContainer, radius = w * 0.45f)

        val folderPath = Path().apply {
            moveTo(w * 0.24f, h * 0.36f)
            lineTo(w * 0.44f, h * 0.36f)
            lineTo(w * 0.50f, h * 0.43f)
            lineTo(w * 0.76f, h * 0.43f)
            lineTo(w * 0.76f, h * 0.70f)
            lineTo(w * 0.24f, h * 0.70f)
            close()
        }
        drawPath(
            path = folderPath,
            color = primary.copy(alpha = 0.22f),
        )
        drawPath(
            path = folderPath,
            color = onSecondary,
            style = Stroke(
                width = Dimens.WelcomeIllustrationStroke.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

@Composable
private fun WelcomeNotificationsIllustration() {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val container = MaterialTheme.colorScheme.tertiaryContainer
    Canvas(modifier = Modifier.size(Dimens.WelcomeIllustrationSize)) {
        val w = size.width
        val h = size.height
        drawCircle(color = container, radius = w * 0.45f)

        val bellPath = Path().apply {
            moveTo(w * 0.34f, h * 0.62f)
            cubicTo(w * 0.34f, h * 0.36f, w * 0.42f, h * 0.30f, w * 0.50f, h * 0.30f)
            cubicTo(w * 0.58f, h * 0.30f, w * 0.66f, h * 0.36f, w * 0.66f, h * 0.62f)
            lineTo(w * 0.72f, h * 0.68f)
            lineTo(w * 0.28f, h * 0.68f)
            close()
        }
        drawPath(
            path = bellPath,
            color = primary.copy(alpha = 0.24f),
        )
        drawPath(
            path = bellPath,
            color = primary,
            style = Stroke(
                width = Dimens.WelcomeIllustrationStroke.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
        drawCircle(
            color = tertiary,
            radius = Dimens.WelcomeIllustrationDotRadius.toPx(),
            center = Offset(w * 0.64f, h * 0.34f),
        )
        drawLine(
            color = primary,
            start = Offset(w * 0.45f, h * 0.75f),
            end = Offset(w * 0.55f, h * 0.75f),
            strokeWidth = Dimens.WelcomeIllustrationStroke.toPx(),
            cap = StrokeCap.Round,
        )
    }
}
