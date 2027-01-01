package com.mizan.bulldm.ui.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.mizan.bulldm.ui.screens.about.AboutScreen
import com.mizan.bulldm.ui.screens.details.DetailsScreen
import com.mizan.bulldm.ui.screens.downloads.DownloadsScreen
import com.mizan.bulldm.ui.screens.schedule.ScheduleScreen
import com.mizan.bulldm.ui.screens.settings.SettingsScreen
import com.mizan.bulldm.ui.theme.BullMotion
import com.mizan.bulldm.ui.theme.LocalAnimationMode
import com.mizan.bulldm.ui.theme.LocalReduceMotion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlin.math.roundToInt

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun BullNavHost(
    modifier: Modifier = Modifier,
    incomingUrl: String? = null,
    onConsumeIncomingUrl: () -> Unit = {},
    copiedLinkFlow: Flow<String> = emptyFlow(),
) {
    val navController = rememberNavController()
    val reduceMotion = LocalReduceMotion.current
    val animationMode = LocalAnimationMode.current
    val sharedAxisOffsetPx = with(LocalDensity.current) {
        BullMotion.SharedAxisOffset.toPx().roundToInt()
    }

    LaunchedEffect(incomingUrl) {
        if (!incomingUrl.isNullOrBlank()) {
            navController.popBackStack(DownloadsRoute, inclusive = false)
        }
    }

    SharedTransitionLayout {
        NavHost(
            navController = navController,
            startDestination = DownloadsRoute,
            modifier = modifier,
            enterTransition = {
                if (reduceMotion) {
                    fadeIn(BullMotion.reducedFadeTween(animationMode))
                } else {
                    slideInHorizontally(BullMotion.slideTween()) { sharedAxisOffsetPx } +
                        fadeIn(BullMotion.containerTween())
                }
            },
            exitTransition = {
                if (reduceMotion) {
                    fadeOut(BullMotion.reducedFadeTween(animationMode))
                } else {
                    slideOutHorizontally(BullMotion.slideTween()) { -sharedAxisOffsetPx } +
                        fadeOut(BullMotion.containerTween())
                }
            },
            popEnterTransition = {
                if (reduceMotion) {
                    fadeIn(BullMotion.reducedFadeTween(animationMode))
                } else {
                    slideInHorizontally(BullMotion.popSlideTween()) { -sharedAxisOffsetPx } +
                        fadeIn(BullMotion.popContainerTween())
                }
            },
            popExitTransition = {
                if (reduceMotion) {
                    fadeOut(BullMotion.reducedFadeTween(animationMode))
                } else {
                    slideOutHorizontally(BullMotion.popSlideTween()) { sharedAxisOffsetPx } +
                        fadeOut(BullMotion.popContainerTween())
                }
            },
        ) {
            composable<DownloadsRoute> {
                DownloadsScreen(
                    onOpenDetails = { id -> navController.navigate(DetailsRoute(id)) },
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                    onOpenScheduleSettings = { navController.navigate(ScheduleRoute) },
                    incomingUrl = incomingUrl,
                    onConsumeIncomingUrl = onConsumeIncomingUrl,
                    copiedLinkFlow = copiedLinkFlow,
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable,
                )
            }
            composable<DetailsRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<DetailsRoute>()
                DetailsScreen(
                    downloadId = route.id,
                    showBackButton = true,
                    onBack = { navController.popBackStack() },
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable,
                )
            }
            composable<SettingsRoute> {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSchedule = { navController.navigate(ScheduleRoute) },
                    onOpenAbout = { navController.navigate(AboutRoute) },
                )
            }
            composable<ScheduleRoute> {
                ScheduleScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable<AboutRoute> {
                AboutScreen(
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
