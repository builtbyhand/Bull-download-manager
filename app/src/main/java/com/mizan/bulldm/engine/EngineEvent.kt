package com.mizan.bulldm.engine

import com.mizan.bulldm.core.model.DownloadTask

sealed interface EngineEvent {
    data class Completed(val task: DownloadTask) : EngineEvent
    data class Failed(val task: DownloadTask, val reason: String) : EngineEvent
}
