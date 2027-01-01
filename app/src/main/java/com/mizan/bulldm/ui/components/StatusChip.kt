package com.mizan.bulldm.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import com.mizan.bulldm.R
import com.mizan.bulldm.core.model.DownloadStatus
import com.mizan.bulldm.ui.theme.BullMotion
import com.mizan.bulldm.ui.theme.Dimens
import com.mizan.bulldm.ui.theme.LocalAnimationMode
import com.mizan.bulldm.ui.theme.LocalReduceMotion

@Composable
fun StatusChip(
    status: DownloadStatus,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val animationMode = LocalAnimationMode.current

    AnimatedContent(
        targetState = status,
        transitionSpec = {
            if (reduceMotion) {
                fadeIn(BullMotion.reducedFadeTween(animationMode)) togetherWith
                    fadeOut(BullMotion.reducedFadeTween(animationMode))
            } else {
                (fadeIn(BullMotion.feedbackTween()) + scaleIn(initialScale = 0.9f, animationSpec = BullMotion.snappySpring())) togetherWith
                    (fadeOut(BullMotion.feedbackTween()) + scaleOut(targetScale = 0.9f, animationSpec = BullMotion.snappySpring()))
            }
        },
        label = "status_chip",
        modifier = modifier,
    ) { currentStatus ->
        val (labelRes, icon, tint) = when (currentStatus) {
            DownloadStatus.QUEUED -> Triple(
                R.string.details_status_queued,
                ImageVector.vectorResource(R.drawable.ic_schedule),
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DownloadStatus.SCHEDULED -> Triple(
                R.string.details_status_scheduled,
                ImageVector.vectorResource(R.drawable.ic_schedule),
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DownloadStatus.CONNECTING -> Triple(
                R.string.details_status_connecting,
                ImageVector.vectorResource(R.drawable.ic_download),
                MaterialTheme.colorScheme.primary,
            )
            DownloadStatus.DOWNLOADING -> Triple(
                R.string.details_status_downloading,
                ImageVector.vectorResource(R.drawable.ic_download),
                MaterialTheme.colorScheme.primary,
            )
            DownloadStatus.PAUSED -> Triple(
                R.string.details_status_paused,
                ImageVector.vectorResource(R.drawable.ic_pause),
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DownloadStatus.WAITING_NETWORK -> Triple(
                R.string.details_status_waiting_network,
                ImageVector.vectorResource(R.drawable.ic_schedule),
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DownloadStatus.WAITING_WIFI -> Triple(
                R.string.details_status_waiting_wifi,
                ImageVector.vectorResource(R.drawable.ic_schedule),
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DownloadStatus.PROCESSING -> Triple(
                R.string.details_status_processing,
                Icons.Rounded.Refresh,
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DownloadStatus.COMPLETED -> Triple(
                R.string.details_status_completed,
                ImageVector.vectorResource(R.drawable.ic_check_circle),
                MaterialTheme.colorScheme.tertiary,
            )
            DownloadStatus.FAILED -> Triple(
                R.string.details_status_failed,
                Icons.Rounded.Warning,
                MaterialTheme.colorScheme.error,
            )
        }

        Surface(
            color = tint.copy(alpha = 0.12f),
            shape = MaterialTheme.shapes.small,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = Dimens.Space8, vertical = Dimens.Space4),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Space4),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    color = tint,
                )
            }
        }
    }
}
