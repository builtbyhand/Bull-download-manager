package com.mizan.bulldm.core.network

import android.content.Context
import com.mizan.bulldm.R
import com.mizan.bulldm.core.model.Category
import com.mizan.bulldm.core.storage.CategoryResolver
import com.mizan.bulldm.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.charset.Charset
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class ExtractedWebLink(
    val url: String,
    val host: String,
    val fileName: String,
    val isKnownFile: Boolean,
    val category: Category,
)

sealed interface WebPageExtractOutcome {
    data class Success(
        val links: List<ExtractedWebLink>,
        val totalFound: Int,
        val hasMoreThan500: Boolean,
    ) : WebPageExtractOutcome

    data class Failure(val message: String) : WebPageExtractOutcome
}

@Singleton
class WebPageLinkExtractor @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    private val pageClient: OkHttpClient by lazy {
        okHttpClient.newBuilder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .callTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    suspend fun extractLinks(rawPageUrl: String): WebPageExtractOutcome = withContext(ioDispatcher) {
        val parsed = rawPageUrl.trim().toHttpUrlOrNull()
        if (parsed == null || (parsed.scheme != "http" && parsed.scheme != "https") || parsed.host.isBlank()) {
            return@withContext WebPageExtractOutcome.Failure(context.getString(R.string.error_invalid_url))
        }

        val request = Request.Builder()
            .url(parsed)
            .get()
            .build()
        val call = pageClient.newCall(request)

        try {
            coroutineScope {
                val cancelWatcher = launch {
                    try {
                        awaitCancellation()
                    } finally {
                        call.cancel()
                    }
                }
                try {
                    call.execute().use { response ->
                        if (!response.isSuccessful) {
                            return@coroutineScope WebPageExtractOutcome.Failure(
                                context.getString(R.string.webpage_error_cannot_reach),
                            )
                        }

                        val contentType = response.header("Content-Type")
                            ?.substringBefore(';')
                            ?.trim()
                            ?.lowercase(Locale.ROOT)
                            .orEmpty()
                        if (contentType != "text/html" && contentType != "application/xhtml+xml") {
                            return@coroutineScope WebPageExtractOutcome.Failure(
                                context.getString(R.string.webpage_error_not_html),
                            )
                        }

                        val contentLength = response.header("Content-Length")?.toLongOrNull() ?: -1L
                        if (contentLength > MAX_HTML_BYTES) {
                            return@coroutineScope WebPageExtractOutcome.Failure(
                                context.getString(R.string.webpage_error_too_large),
                            )
                        }

                        val body = response.body
                        val charset = body.contentType()?.charset(Charsets.UTF_8) ?: Charsets.UTF_8
                        val html = readLimitedHtml(body.byteStream(), charset)
                            ?: return@coroutineScope WebPageExtractOutcome.Failure(
                                context.getString(R.string.webpage_error_too_large),
                            )

                        val finalUrl = response.request.url.toString()
                        val allLinks = parseHtmlLinks(html, finalUrl)
                        val capped = if (allLinks.size > MAX_RESULTS) {
                            allLinks.take(MAX_RESULTS)
                        } else {
                            allLinks
                        }
                        WebPageExtractOutcome.Success(
                            links = capped,
                            totalFound = allLinks.size,
                            hasMoreThan500 = allLinks.size > MAX_RESULTS,
                        )
                    }
                } finally {
                    cancelWatcher.cancel()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            WebPageExtractOutcome.Failure(context.getString(R.string.webpage_error_cannot_reach))
        }
    }

    private fun readLimitedHtml(stream: java.io.InputStream, charset: Charset): String? {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0L
        stream.use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                total += read
                if (total > MAX_HTML_BYTES) return null
                out.write(buffer, 0, read)
            }
        }
        return out.toString(charset.name())
    }

    private fun parseHtmlLinks(html: String, baseUrl: String): List<ExtractedWebLink> {
        val doc = Jsoup.parse(html, baseUrl)
        val seen = LinkedHashSet<String>()
        val results = ArrayList<ExtractedWebLink>()

        fun consider(rawAttr: String, resolvedUrl: String) {
            val trimmed = rawAttr.trim()
            if (trimmed.isEmpty() ||
                trimmed.startsWith("#") ||
                trimmed.startsWith("javascript:", ignoreCase = true) ||
                trimmed.startsWith("mailto:", ignoreCase = true)
            ) {
                return
            }
            val httpUrl = resolvedUrl.trim().toHttpUrlOrNull() ?: return
            if (httpUrl.scheme != "http" && httpUrl.scheme != "https") return
            if (httpUrl.host.isBlank()) return

            val normalized = httpUrl.newBuilder().fragment(null).build().toString()
            if (!seen.add(normalized)) return

            val lastSeg = httpUrl.pathSegments.lastOrNull { it.isNotBlank() }
            val fileName = lastSeg ?: httpUrl.host
            val isKnownFile = CategoryResolver.hasKnownFileExtension(normalized)
            val category = CategoryResolver.resolve(fileName, null)
            results.add(
                ExtractedWebLink(
                    url = normalized,
                    host = httpUrl.host,
                    fileName = fileName,
                    isKnownFile = isKnownFile,
                    category = category,
                ),
            )
        }

        doc.select("a[href]").forEach { el ->
            consider(el.attr("href"), el.absUrl("href"))
        }
        doc.select("source[src], video[src], audio[src]").forEach { el ->
            consider(el.attr("src"), el.absUrl("src"))
        }
        doc.select("link[rel=alternate][href]").forEach { el ->
            val type = el.attr("type").substringBefore(';').trim().lowercase(Locale.ROOT)
            val abs = el.absUrl("href")
            if (isFileAlternateLink(type, abs)) {
                consider(el.attr("href"), abs)
            }
        }
        return results
    }

    private fun isFileAlternateLink(type: String, absUrl: String): Boolean {
        if (CategoryResolver.hasKnownFileExtension(absUrl)) return true
        if (type.isEmpty()) return false
        if (type in NON_FILE_ALTERNATE_TYPES) return false
        return type.startsWith("video/") ||
            type.startsWith("audio/") ||
            type.startsWith("image/") ||
            type.startsWith("application/")
    }

    companion object {
        private const val MAX_HTML_BYTES = 5L * 1024L * 1024L
        private const val MAX_RESULTS = 500
        private val NON_FILE_ALTERNATE_TYPES = setOf(
            "text/html",
            "application/xhtml+xml",
            "application/rss+xml",
            "application/atom+xml",
            "application/json",
            "application/ld+json",
            "application/xml",
            "text/xml",
        )
    }
}
