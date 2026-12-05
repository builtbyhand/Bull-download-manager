package com.mizan.bulldm.core.network

import android.content.Context
import com.mizan.bulldm.R
import com.mizan.bulldm.core.model.Category
import com.mizan.bulldm.core.storage.CategoryResolver
import com.mizan.bulldm.core.storage.FileNameResolver
import com.mizan.bulldm.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

data class ProbeResult(
    val finalUrl: String,
    val totalBytes: Long,
    val supportsRanges: Boolean,
    val etag: String?,
    val lastModified: String?,
    val mimeType: String?,
    val suggestedFileName: String,
    val category: Category,
)

sealed interface ProbeOutcome {
    data class Success(val result: ProbeResult) : ProbeOutcome
    data class Failure(val message: String) : ProbeOutcome
}

@Singleton
class UrlProbe @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    suspend fun probe(
        rawUrl: String,
        headers: Map<String, String> = emptyMap(),
    ): ProbeOutcome = withContext(ioDispatcher) {
        val parsed = rawUrl.trim().toHttpUrlOrNull()
        if (parsed == null || (parsed.scheme != "http" && parsed.scheme != "https") || parsed.host.isBlank()) {
            return@withContext ProbeOutcome.Failure(context.getString(R.string.error_invalid_url))
        }

        try {
            withTimeout(20_000L) {
                executeProbe(parsed.toString(), headers)
            }
        } catch (_: TimeoutCancellationException) {
            ProbeOutcome.Failure(context.getString(R.string.error_server_no_response))
        } catch (_: IOException) {
            ProbeOutcome.Failure(context.getString(R.string.error_server_no_response))
        }
    }

    private fun executeProbe(
        url: String,
        headers: Map<String, String>,
    ): ProbeOutcome {
        val headRequest = buildRequest(url, headers).head().build()
        val headResponse = runCatching { okHttpClient.newCall(headRequest).execute() }.getOrNull()

        if (headResponse != null) {
            headResponse.use { resp ->
                val code = resp.code
                val contentLength = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                val needsRangeFallback = code in setOf(403, 405, 501) || contentLength < 0L
                if (resp.isSuccessful && !needsRangeFallback) {
                    return ProbeOutcome.Success(parseResponse(resp, isRangeResponse = false))
                }
                if (!resp.isSuccessful && code !in setOf(403, 405, 501)) {
                    return ProbeOutcome.Failure(mapHttpError(code))
                }
            }
        }

        val rangeRequest = buildRequest(url, headers)
            .get()
            .header("Range", "bytes=0-0")
            .build()

        okHttpClient.newCall(rangeRequest).execute().use { resp ->
            if (!resp.isSuccessful && resp.code != 206) {
                return ProbeOutcome.Failure(mapHttpError(resp.code))
            }
            return ProbeOutcome.Success(parseResponse(resp, isRangeResponse = resp.code == 206))
        }
    }

    private fun buildRequest(url: String, headers: Map<String, String>): Request.Builder {
        val builder = Request.Builder().url(url)
        headers.forEach { (key, value) ->
            if (key.isNotBlank()) {
                builder.header(key, value)
            }
        }
        return builder
    }

    private fun parseResponse(response: Response, isRangeResponse: Boolean): ProbeResult {
        val finalUrl = response.request.url.toString()
        val contentRange = response.header("Content-Range")
        val totalBytes = if (isRangeResponse && !contentRange.isNullOrBlank()) {
            contentRange.substringAfter('/', "").toLongOrNull() ?: -1L
        } else {
            response.header("Content-Length")?.toLongOrNull() ?: -1L
        }
        val acceptRanges = response.header("Accept-Ranges")?.lowercase() == "bytes"
        val supportsRanges = acceptRanges || (isRangeResponse && !contentRange.isNullOrBlank())
        val rawContentType = response.header("Content-Type")
        val mimeType = rawContentType?.substringBefore(';')?.trim()?.takeIf { it.isNotBlank() }
        val suggestedName = FileNameResolver.resolveFromHeadersAndUrl(
            contentDisposition = response.header("Content-Disposition"),
            finalUrl = finalUrl,
            mimeType = mimeType,
        )
        val category = CategoryResolver.resolve(suggestedName, mimeType)

        return ProbeResult(
            finalUrl = finalUrl,
            totalBytes = totalBytes,
            supportsRanges = supportsRanges,
            etag = response.header("ETag"),
            lastModified = response.header("Last-Modified"),
            mimeType = mimeType,
            suggestedFileName = suggestedName,
            category = category,
        )
    }

    private fun mapHttpError(code: Int): String = when (code) {
        401, 403 -> context.getString(R.string.error_access_denied)
        404 -> context.getString(R.string.error_not_found)
        410 -> context.getString(R.string.error_link_expired)
        else -> context.getString(R.string.error_server_code, code)
    }
}
