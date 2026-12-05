package com.mizan.bulldm

import android.app.Application
import com.mizan.bulldm.data.DownloadController
import com.mizan.bulldm.service.NotificationHelper
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class BullApp : Application() {
    @Inject
    lateinit var downloadController: DownloadController

    @Inject
    lateinit var notificationHelper: NotificationHelper

    override fun onCreate() {
        super.onCreate()
        notificationHelper.ensureChannels()
        downloadController.recoverOnAppLaunch()
    }
}
