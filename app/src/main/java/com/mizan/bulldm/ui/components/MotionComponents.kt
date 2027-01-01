package com.mizan.bulldm.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import com.mizan.bulldm.ui.theme.BullMotion
import com.mizan.bulldm.ui.theme.Dimens
import com.mizan.bulldm.ui.theme.LocalAnimationMode
import com.mizan.bulldm.ui.theme.LocalReduceMotion
import com.mizan.bulldm.ui.theme.withTabularNumerals

@Composable
fun RollingText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val animationMode = LocalAnimationMode.current
    val tabularStyle = style.withTabularNumerals()
    val hasRtl = text.any { ch ->
        val dir = Character.getDirectionality(ch)
        dir == Character.DIRECTIONALITY_RIGHT_TO_LEFT ||
            dir == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC
    }

    if (reduceMotion) {
        Text(
            text = text,
            style = tabularStyle,
            color = color,
            modifier = modifier,
        )
        return
    }

    if (hasRtl) {
        AnimatedContent(
            targetState = text,
            transitionSpec = {
                fadeIn(BullMotion.feedbackTween()) togetherWith
                    fadeOut(BullMotion.feedbackTween())
            },
            label = "rolling_rtl_text",
            modifier = modifier,
        ) { value ->
            Text(
                text = value,
                style = tabularStyle,
                color = color,
            )
        }
        return
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier = modifier) {
            text.forEachIndexed { index, char ->
                AnimatedContent(
                    targetState = char,
                    transitionSpec = {
                        if (targetState != initialState) {
                            (slideInVertically(BullMotion.feedbackTween()) { it / 2 } +
                                fadeIn(BullMotion.feedbackTween())) togetherWith
                                (slideOutVertically(BullMotion.feedbackTween()) { -it / 2 } +
                                    fadeOut(BullMotion.feedbackTween()))
                        } else {
                            fadeIn(BullMotion.reducedFadeTween(animationMode)) togetherWith
                                fadeOut(BullMotion.reducedFadeTween(animationMode))
                        }
                    },
                    label = "rolling_char_$index",
                ) { targetChar ->
                    Text(
                        text = targetChar.toString(),
                        style = tabularStyle,
                        color = color,
                    )
                }
            }
        }
    }
}

@Composable
fun ActivityRing(
    isActive: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val pulseState = if (isActive && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "activity_ring")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = BullMotion.DurationActivityRingMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "activity_pulse",
        )
    } else {
        null
    }

    Box(
        modifier = modifier
            .size(Dimens.ActivityRingSize)
            .drawBehind {
                if (isActive) {
                    val pulse = pulseState?.value ?: 0f
                    val radius = (size.minDimension / 2f) * (0.86f + pulse * 0.14f)
                    val alpha = if (reduceMotion) 0.45f else (1f - pulse) * 0.55f
                    drawCircle(
                        color = color.copy(alpha = alpha),
                        radius = radius,
                        style = Stroke(width = Dimens.ActivityRingStrokeWidth.toPx()),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
fun AnimatedDownloadProgressBar(
    progress: Float?,
    accentColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val animationMode = LocalAnimationMode.current
    val animatedProgress by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = if (reduceMotion) {
            BullMotion.reducedFadeTween(animationMode)
        } else {
            BullMotion.snappySpring()
        },
        label = "download_progress",
    )

    val sweepState = if (!reduceMotion) {
        val transition = rememberInfiniteTransition(label = "progress_sweep")
        transition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = BullMotion.DurationProgressSweepMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "sweep_offset",
        )
    } else {
        null
    }

    val highlightColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f)
    val semanticsModifier = if (progress == null) {
        Modifier.semantics {
            progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        }
    } else {
        Modifier.semantics {
            progressBarRangeInfo = ProgressBarRangeInfo(animatedProgress, 0f..1f)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(Dimens.ProgressTrackHeight)
            .then(semanticsModifier),
    ) {
        val sweepFraction = sweepState?.value ?: 0f
        val corner = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = trackColor,
            cornerRadius = corner,
        )

        if (progress == null) {
            val segWidth = size.width * 0.35f
            val left = (sweepFraction * size.width).coerceIn(-segWidth, size.width)
            val right = (left + segWidth).coerceIn(0f, size.width)
            if (right > left) {
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(left.coerceAtLeast(0f), 0f),
                    size = Size(right - left.coerceAtLeast(0f), size.height),
                    cornerRadius = corner,
                )
            }
        } else if (animatedProgress > 0f) {
            val fillWidth = (size.width * animatedProgress).coerceAtLeast(size.height)
            val fillLeft = if (layoutDirection == LayoutDirection.Rtl) size.width - fillWidth else 0f
            val gradient = Brush.horizontalGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.85f),
                    accentColor,
                ),
                startX = fillLeft,
                endX = fillLeft + fillWidth,
            )
            drawRoundRect(
                brush = gradient,
                topLeft = Offset(fillLeft, 0f),
                size = Size(fillWidth, size.height),
                cornerRadius = corner,
            )

            if (!reduceMotion && fillWidth > size.height * 2f) {
                val highlightStart = (sweepFraction * fillWidth) - (fillWidth * 0.2f)
                val highlightEnd = highlightStart + (fillWidth * 0.2f)
                val clampedStart = highlightStart.coerceIn(0f, fillWidth)
                val clampedEnd = highlightEnd.coerceIn(0f, fillWidth)
                if (clampedEnd > clampedStart) {
                    val drawLeft = if (layoutDirection == LayoutDirection.Rtl) {
                        size.width - clampedEnd
                    } else {
                        clampedStart
                    }
                    drawRoundRect(
                        color = highlightColor,
                        topLeft = Offset(drawLeft, 0f),
                        size = Size(clampedEnd - clampedStart, size.height),
                        cornerRadius = corner,
                    )
                }
            }
        }
    }
}

@Composable
fun rememberFailureShakeOffset(isFailed: Boolean): Float {
    val reduceMotion = LocalReduceMotion.current
    val shake = remember { Animatable(0f) }

    LaunchedEffect(isFailed, reduceMotion) {
        if (isFailed && !reduceMotion) {
            repeat(3) {
                shake.animateTo(6f, tween(BullMotion.DurationShakeStepMs))
                shake.animateTo(-6f, tween(BullMotion.DurationShakeStepMs))
            }
            shake.animateTo(0f, tween(BullMotion.DurationShakeStepMs))
        } else {
            shake.snapTo(0f)
        }
    }
    return shake.value
}
