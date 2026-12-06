package com.mizan.bulldm.engine.hls

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TsToMp4Remuxer @Inject constructor() {
    fun remux(inputTsFile: File, outputMp4File: File): Boolean {
        if (!inputTsFile.exists() || inputTsFile.length() <= 0L) return false

        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        return try {
            extractor.setDataSource(inputTsFile.absolutePath)
            val trackCount = extractor.trackCount
            if (trackCount <= 0) return false

            muxer = MediaMuxer(outputMp4File.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val trackMap = mutableMapOf<Int, Int>()
            var maxBufferSize = DEFAULT_BUFFER_SIZE

            for (i in 0 until trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                    val muxerTrack = muxer.addTrack(format)
                    trackMap[i] = muxerTrack
                    extractor.selectTrack(i)
                    if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        val size = format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
                        if (size > maxBufferSize) {
                            maxBufferSize = size
                        }
                    }
                }
            }

            if (trackMap.isEmpty()) return false

            muxer.start()
            muxerStarted = true

            val buffer = ByteBuffer.allocate(maxBufferSize)
            val bufferInfo = MediaCodec.BufferInfo()

            while (true) {
                val trackIndex = extractor.sampleTrackIndex
                if (trackIndex < 0) break

                val muxerTrack = trackMap[trackIndex]
                if (muxerTrack != null) {
                    buffer.clear()
                    val sampleSize = extractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) break

                    val sampleFlags = extractor.sampleFlags
                    var codecFlags = 0
                    if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                        codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_KEY_FRAME
                    }
                    if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME) != 0) {
                        codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
                    }
                    bufferInfo.offset = 0
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = extractor.sampleTime
                    bufferInfo.flags = codecFlags
                    muxer.writeSampleData(muxerTrack, buffer, bufferInfo)
                }
                if (!extractor.advance()) break
            }

            true
        } catch (_: Exception) {
            runCatching { outputMp4File.delete() }
            false
        } finally {
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        } && outputMp4File.exists() && outputMp4File.length() > 0L
    }

    fun muxTracks(trackFiles: List<File>, outputMp4File: File): Boolean {
        val validFiles = trackFiles.filter { it.exists() && it.length() > 0L }
        if (validFiles.isEmpty()) return false

        val extractors = mutableListOf<MediaExtractor>()
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        return try {
            muxer = MediaMuxer(outputMp4File.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var maxBufferSize = DEFAULT_BUFFER_SIZE
            val trackMappings = mutableListOf<Pair<MediaExtractor, Map<Int, Int>>>()

            for (file in validFiles) {
                val extractor = MediaExtractor()
                extractors.add(extractor)
                extractor.setDataSource(file.absolutePath)
                val map = mutableMapOf<Int, Int>()
                for (i in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                    if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                        val muxerTrack = muxer.addTrack(format)
                        map[i] = muxerTrack
                        extractor.selectTrack(i)
                        if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                            val size = format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
                            if (size > maxBufferSize) {
                                maxBufferSize = size
                            }
                        }
                    }
                }
                if (map.isNotEmpty()) {
                    trackMappings.add(extractor to map)
                }
            }

            if (trackMappings.isEmpty()) return false

            muxer.start()
            muxerStarted = true

            val buffer = ByteBuffer.allocate(maxBufferSize)
            val bufferInfo = MediaCodec.BufferInfo()

            val active = trackMappings.filter { it.first.sampleTrackIndex >= 0 }.toMutableList()
            while (active.isNotEmpty()) {
                val bestIndex = active.indices.minBy { idx -> active[idx].first.sampleTime }
                val (extractor, map) = active[bestIndex]
                val trackIndex = extractor.sampleTrackIndex
                val muxerTrack = if (trackIndex >= 0) map[trackIndex] else null
                if (muxerTrack != null) {
                    buffer.clear()
                    val sampleSize = extractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) {
                        active.removeAt(bestIndex)
                        continue
                    }

                    val sampleFlags = extractor.sampleFlags
                    var codecFlags = 0
                    if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                        codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_KEY_FRAME
                    }
                    if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME) != 0) {
                        codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
                    }
                    bufferInfo.offset = 0
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = extractor.sampleTime
                    bufferInfo.flags = codecFlags
                    muxer.writeSampleData(muxerTrack, buffer, bufferInfo)
                }
                if (!extractor.advance() || extractor.sampleTrackIndex < 0) {
                    active.removeAt(bestIndex)
                }
            }
            true
        } catch (_: Exception) {
            runCatching { outputMp4File.delete() }
            false
        } finally {
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
            extractors.forEach { runCatching { it.release() } }
        } && outputMp4File.exists() && outputMp4File.length() > 0L
    }

    private companion object {
        const val DEFAULT_BUFFER_SIZE = 1024 * 1024
    }
}
