package com.mizan.bulldm.core.storage

import com.mizan.bulldm.core.model.DestinationType
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DestinationWriter @Inject constructor(
    private val storageManager: StorageManager,
) {
    fun open(destinationType: DestinationType, destinationUri: String): DestinationHandle {
        return storageManager.openChannel(destinationType, destinationUri)
    }

    fun writeAt(handle: DestinationHandle, position: Long, buffer: ByteArray, length: Int) {
        val byteBuffer = ByteBuffer.wrap(buffer, 0, length)
        var offset = position
        while (byteBuffer.hasRemaining()) {
            val written = handle.channel.write(byteBuffer, offset)
            offset += written
        }
    }
}
