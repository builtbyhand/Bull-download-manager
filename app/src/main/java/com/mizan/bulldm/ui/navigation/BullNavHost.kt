package com.mizan.bulldm.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.mizan.bulldm.ui.screens.about.AboutScreen
import com.mizan.bulldm.ui.screens.downloads.DownloadsScreen
import com.mizan.bulldm.ui.screens.settings.SettingsScreen
import com.mizan.bulldm.ui.theme.BullMotion
import com.mizan.bulldm.ui.theme.LocalReduceMotion
import kotlin.math.roundToInt

@Composable
fun BullNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val reduceMotion = LocalReduceMotion.current
    val sharedAxisOffsetPx = with(LocalDensity.current) {
        BullMotion.SharedAxisOffset.toPx().roundToInt()
    }

    NavHost(
        navController = navController,
        startDestination = DownloadsRoute,
        modifier = modifier,
        enterTransition = {
            if (reduceMotion) {
                fadeIn(BullMotion.feedbackTween())
            } else {
                slideInHorizontally(BullMotion.slideTween()) { sharedAxisOffsetPx } +
                    fadeIn(BullMotion.containerTween())
            }
        },
        exitTransition = {
            if (reduceMotion) {
                fadeOut(BullMotion.feedbackTween())
            } else {
                slideOutHorizontally(BullMotion.slideTween()) { -sharedAxisOffsetPx } +
                    fadeOut(BullMotion.containerTween())
            }
        },
        popEnterTransition = {
            if (reduceMotion) {
                fadeIn(BullMotion.feedbackTween())
            } else {
                slideInHorizontally(BullMotion.slideTween()) { -sharedAxisOffsetPx } +
                    fadeIn(BullMotion.containerTween())
            }
        },
        popExitTransition = {
            if (reduceMotion) {
                fadeOut(BullMotion.feedbackTween())
            } else {
                slideOutHorizontally(BullMotion.slideTween()) { sharedAxisOffsetPx } +
                    fadeOut(BullMotion.containerTween())
            }
        },
    ) {
        composable<DownloadsRoute> {
            DownloadsScreen(
                onOpenSettings = { navController.navigate(SettingsRoute) },
            )
        }
        composable<SettingsRoute> {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenAbout = { navController.navigate(AboutRoute) },
            )
        }
        composable<AboutRoute> {
            AboutScreen(
                onBack = { navController.popBackStack() },
            )
        }
    }
}
