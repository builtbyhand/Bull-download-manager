package com.mizan.bulldm.intake

import android.content.Intent
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

object IncomingLinkParser {
    private val urlRegex = Regex("https?://[^\\s<>\"']+", RegexOption.IGNORE_CASE)

    fun extractFromIntent(intent: Intent?): String? {
        if (intent == null) return null
        return when (intent.action) {
            Intent.ACTION_SEND -> {
                if (intent.type?.startsWith("text/") == true) {
                    extractFirstHttpUrl(intent.getStringExtra(Intent.EXTRA_TEXT))
                } else {
                    null
                }
            }
            Intent.ACTION_VIEW -> {
                val dataString = intent.dataString ?: return null
                val parsed = dataString.toHttpUrlOrNull() ?: return null
                if (parsed.scheme == "http" || parsed.scheme == "https") {
                    parsed.toString()
                } else {
                    null
                }
            }
            else -> null
        }
    }

    fun extractFirstHttpUrl(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val match = urlRegex.find(text) ?: return null
        val candidate = match.value.trimEnd('.', ',', ';', ':', ')', ']', '!')
        val parsed = candidate.toHttpUrlOrNull() ?: return null
        return if ((parsed.scheme == "http" || parsed.scheme == "https") && parsed.host.isNotBlank()) {
            parsed.toString()
        } else {
            null
        }
    }
}
