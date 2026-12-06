package com.mizan.bulldm.core.storage

import com.mizan.bulldm.core.model.Category

object CategoryResolver {
    private val videoExts = setOf("mp4", "mkv", "webm", "avi", "mov", "m4v", "3gp", "ts", "m3u8", "mpd")
    private val audioExts = setOf("mp3", "m4a", "aac", "flac", "wav", "ogg", "opus")
    private val imageExts = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "svg")
    private val documentExts = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "epub", "csv")
    private val archiveExts = setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz")
    private val apkExts = setOf("apk", "apks", "xapk")
    private val torrentExts = setOf("torrent")

    val knownFileExtensions: Set<String> =
        videoExts + audioExts + imageExts + documentExts + archiveExts + apkExts + torrentExts + setOf("m3u8", "mpd", "torrent")

    fun hasKnownFileExtension(url: String): Boolean {
        val cleanPath = url.substringBefore('?').substringBefore('#')
        val lastSegment = cleanPath.substringAfterLast('/', "")
        val ext = lastSegment.substringAfterLast('.', "").lowercase()
        return ext.isNotEmpty() && ext in knownFileExtensions
    }

    fun resolve(fileName: String, mimeType: String?): Category {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        if (ext.isNotEmpty()) {
            when (ext) {
                in videoExts -> return Category.VIDEO
                in audioExts -> return Category.AUDIO
                in imageExts -> return Category.IMAGE
                in documentExts -> return Category.DOCUMENT
                in archiveExts -> return Category.ARCHIVE
                in apkExts -> return Category.APK
                in torrentExts -> return Category.TORRENT
            }
        }

        val mime = mimeType?.substringBefore(';')?.trim()?.lowercase().orEmpty()
        return when {
            mime == "application/x-bittorrent" -> Category.TORRENT
            mime == "application/vnd.android.package-archive" -> Category.APK
            mime.startsWith("video/") -> Category.VIDEO
            mime.startsWith("audio/") -> Category.AUDIO
            mime.startsWith("image/") -> Category.IMAGE
            mime in setOf(
                "application/pdf",
                "application/msword",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "application/vnd.ms-excel",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "application/vnd.ms-powerpoint",
                "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                "application/epub+zip",
                "text/plain",
                "text/csv",
            ) -> Category.DOCUMENT
            mime in setOf(
                "application/zip",
                "application/x-rar-compressed",
                "application/vnd.rar",
                "application/x-7z-compressed",
                "application/x-tar",
                "application/gzip",
                "application/x-bzip2",
                "application/x-xz",
            ) -> Category.ARCHIVE
            else -> Category.OTHER
        }
    }
}
