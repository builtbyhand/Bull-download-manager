package com.mizan.bulldm.core.model

enum class DownloadType {
    HTTP,
    TORRENT,
    HLS,
    FTP,
    DASH,
}

enum class DownloadStatus {
    QUEUED,
    SCHEDULED,
    CONNECTING,
    DOWNLOADING,
    PAUSED,
    WAITING_NETWORK,
    WAITING_WIFI,
    PROCESSING,
    COMPLETED,
    FAILED,
}

enum class Category {
    VIDEO,
    AUDIO,
    IMAGE,
    DOCUMENT,
    ARCHIVE,
    APK,
    TORRENT,
    OTHER,
}

enum class DestinationType {
    MEDIASTORE,
    SAF_TREE,
    LEGACY_FILE,
}

enum class ChecksumType {
    NONE,
    MD5,
    SHA1,
    SHA256,
}

enum class ChecksumResult {
    NOT_CHECKED,
    MATCH,
    MISMATCH,
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class SortOrder {
    NEWEST_FIRST,
    OLDEST_FIRST,
    NAME_AZ,
    LARGEST_FIRST,
}

enum class AccentColor {
    TERRACOTTA,
    BLUE,
    GREEN,
    VIOLET,
    ROSE,
    SLATE,
}

enum class AnimationMode {
    SYSTEM,
    FULL,
    REDUCED,
    OFF,
}
