package com.mizan.bulldm.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mizan.bulldm.ui.theme.BullHapticEvent
import com.mizan.bulldm.ui.theme.BullMotion
import com.mizan.bulldm.ui.theme.Dimens
import com.mizan.bulldm.ui.theme.LocalReduceMotion
import com.mizan.bulldm.ui.theme.pressScale
import com.mizan.bulldm.ui.theme.rememberBullHaptics

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val reduceMotion = LocalReduceMotion.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val containerColor = MaterialTheme.colorScheme.surfaceContainerHigh

    val phase = if (reduceMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "empty_artwork")
        val animatedPhase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = BullMotion.DurationAmbientCycleMs,
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "empty_orbit",
        )
        animatedPhase
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Dimens.Space24)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(Dimens.EmptyArtworkSize),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val strokeWidth = 2.5.dp.toPx()
                val center = Offset(size.width / 2f, size.height / 2f)

                drawCircle(
                    color = containerColor,
                    radius = size.minDimension * 0.34f,
                    center = center,
                )

                drawCircle(
                    color = outlineColor,
                    radius = size.minDimension * 0.46f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )

                val outerRadius = size.minDimension * 0.46f
                drawArc(
                    color = primaryColor.copy(alpha = 0.72f),
                    startAngle = phase,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                    size = Size(outerRadius * 2f, outerRadius * 2f),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )

                val innerRadius = size.minDimension * 0.39f
                drawArc(
                    color = tertiaryColor.copy(alpha = 0.65f),
                    startAngle = -phase * 0.75f + 140f,
                    sweepAngle = 54f,
                    useCenter = false,
                    topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
                    size = Size(innerRadius * 2f, innerRadius * 2f),
                    style = Stroke(width = strokeWidth * 0.8f, cap = StrokeCap.Round),
                )
            }

            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = primaryColor,
                modifier = Modifier.size(32.dp),
            )
        }

        Spacer(modifier = Modifier.height(Dimens.Space16))

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        if (subtitle != null) {
            Spacer(modifier = Modifier.height(Dimens.Space8))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        if (actionLabel != null && onAction != null) {
            val haptics = rememberBullHaptics()
            val interactionSource = androidx.compose.runtime.remember { MutableInteractionSource() }
            Spacer(modifier = Modifier.height(Dimens.Space16))
            Button(
                onClick = {
                    haptics.perform(BullHapticEvent.Tap)
                    onAction()
                },
                interactionSource = interactionSource,
                modifier = Modifier.pressScale(interactionSource = interactionSource),
            ) {
                Text(text = actionLabel)
            }
        }
    }
}
