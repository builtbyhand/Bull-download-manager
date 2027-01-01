package com.mizan.bulldm.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object DownloadsRoute

@Serializable
data class DetailsRoute(val id: String)

@Serializable
data object SettingsRoute

@Serializable
data object ScheduleRoute

@Serializable
data object AboutRoute

@Serializable
data object WelcomeRoute

@Serializable
data object TipsRoute
