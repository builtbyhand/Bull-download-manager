package com.mizan.bulldm.intake

import android.content.ClipboardManager
import android.content.Context
import com.mizan.bulldm.core.datastore.SettingsRepository
import com.mizan.bulldm.data.DownloadController
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ClipboardLinkDetector @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val downloadController: DownloadController,
) {
    private val offeredUrls = mutableSetOf<String>()

    suspend fun detectNewCopiedUrl(): String? {
        if (!settingsRepository.getSettings().detectCopiedLinks) return null

        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val rawText = clipboard.primaryClip
            ?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(context)
            ?.toString()
            ?.trim()

        val url = IncomingLinkParser.extractFirstHttpUrl(rawText) ?: return null
        if (!offeredUrls.add(url)) return null

        val existing = downloadController.findDuplicateByUrl(url)
        if (existing != null) return null

        return url
    }
}
