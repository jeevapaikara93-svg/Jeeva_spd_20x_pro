package com.example.audio

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt
import kotlin.math.tanh

data class DecodedAudioResult(
    val samples: ShortArray,
    val durationMs: Long
)

data class RecordedAudioEvent(
    val sampleOffset: Int,
    val soundId: String,
    val gain: Float
)

object WavFileCodec {
    const val TARGET_SAMPLE_RATE = 44100

    fun writeWavFile(file: File, samples: ShortArray, sampleRate: Int = TARGET_SAMPLE_RATE) {
        file.parentFile?.mkdirs()
        val dataByteSize = samples.size * 2
        val totalFileSizeMinus8 = 36 + dataByteSize
        val byteRate = sampleRate * 2

        BufferedOutputStream(FileOutputStream(file)).use { out ->
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            header.put("RIFF".toByteArray(Charsets.US_ASCII))
            header.putInt(totalFileSizeMinus8)
            header.put("WAVE".toByteArray(Charsets.US_ASCII))
            header.put("fmt ".toByteArray(Charsets.US_ASCII))
            header.putInt(16) // PCM chunk size
            header.putShort(1) // PCM format
            header.putShort(1) // Mono
            header.putInt(sampleRate)
            header.putInt(byteRate)
            header.putShort(2) // Block align
            header.putShort(16) // Bits per sample
            header.put("data".toByteArray(Charsets.US_ASCII))
            header.putInt(dataByteSize)
            out.write(header.array())

            val buf = ByteBuffer.allocate(minOf(samples.size * 2, 16384)).order(ByteOrder.LITTLE_ENDIAN)
            var idx = 0
            while (idx < samples.size) {
                buf.clear()
                while (idx < samples.size && buf.remaining() >= 2) {
                    buf.putShort(samples[idx])
                    idx++
                }
                out.write(buf.array(), 0, buf.position())
            }
        }
    }

    fun readWavFile(file: File): ShortArray? {
        if (!file.exists() || file.length() < 44L) return null
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val bytes = ByteArray(raf.length().toInt())
                raf.readFully(bytes)
                if (bytes.size < 44) return null
                // Locate "data" chunk safely
                var pos = 12
                while (pos + 8 <= bytes.size) {
                    val chunkId = String(bytes, pos, 4, Charsets.US_ASCII)
                    val chunkSize = ByteBuffer.wrap(bytes, pos + 4, 4)
                        .order(ByteOrder.LITTLE_ENDIAN).int
                    if (chunkId == "data") {
                        val start = pos + 8
                        val available = (bytes.size - start).coerceAtMost(chunkSize.coerceAtLeast(0))
                        val count = available / 2
                        val bb = ByteBuffer.wrap(bytes, start, count * 2).order(ByteOrder.LITTLE_ENDIAN)
                        return ShortArray(count) { bb.short }
                    }
                    pos += 8 + chunkSize.coerceAtLeast(0)
                }
                null
            }
        }.getOrNull()
    }

    /**
     * Decodes MP3, WAV, M4A, OGG, or any Android-supported audio Uri into a 44.1 kHz
     * mono 16-bit PCM ShortArray (capped at maxDurationSeconds to protect RAM).
     */
    fun decodeAudioUriToPcm(
        context: Context,
        uri: Uri,
        maxDurationSeconds: Int = 10
    ): DecodedAudioResult {
        // Fast, universal WAV/RIFF PCM path (avoids MediaCodec "audio/raw" decoder error on Android)
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val headerProbe = ByteArray(12)
            val read = stream.read(headerProbe)
            if (read == 12 &&
                String(headerProbe, 0, 4, Charsets.US_ASCII) == "RIFF" &&
                String(headerProbe, 8, 4, Charsets.US_ASCII) == "WAVE"
            ) {
                context.contentResolver.openInputStream(uri)?.use { wavStream ->
                    decodeWavStreamToPcm(wavStream.readBytes(), maxDurationSeconds)?.let {
                        return it
                    }
                }
            }
        }

        val extractor = MediaExtractor()
        try {
            val afd = context.contentResolver.openAssetFileDescriptor(uri, "r")
                ?: throw IllegalStateException("Cannot open selected audio file.")
            afd.use {
                extractor.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }

            var trackIndex = -1
            var inputFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    inputFormat = fmt
                    break
                }
            }
            if (trackIndex < 0 || inputFormat == null) {
                throw IllegalArgumentException("No audio track found in selected file.")
            }

            extractor.selectTrack(trackIndex)
            val mime = inputFormat.getString(MediaFormat.KEY_MIME)!!
            var sampleRate = if (inputFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
            } else {
                TARGET_SAMPLE_RATE
            }
            var channelCount = if (inputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else {
                1
            }
            var outputPcmEncoding = if (inputFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                inputFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
            } else {
                AudioFormat.ENCODING_PCM_16BIT
            }

            val pcmOut = ByteArrayOutputStream()
            val maxSourceSamples = sampleRate * channelCount * maxDurationSeconds
            var collectedSourceSamples = 0

            if (mime == MediaFormat.MIMETYPE_AUDIO_RAW) {
                val rawBuf = ByteBuffer.allocate(16384)
                while (collectedSourceSamples < maxSourceSamples) {
                    rawBuf.clear()
                    val sampleSize = extractor.readSampleData(rawBuf, 0)
                    if (sampleSize < 0) break
                    val chunk = ByteArray(sampleSize)
                    rawBuf.position(0)
                    rawBuf.get(chunk)
                    pcmOut.write(chunk)
                    collectedSourceSamples += sampleSize / 2
                    extractor.advance()
                }
            } else {
                val codec = MediaCodec.createDecoderByType(mime)
                try {
                    codec.configure(inputFormat, null, null, 0)
                    codec.start()

                    val bufferInfo = MediaCodec.BufferInfo()
                    var sawInputEos = false
                    var sawOutputEos = false

                    while (!sawOutputEos && collectedSourceSamples < maxSourceSamples) {
                        if (!sawInputEos) {
                            val inIdx = codec.dequeueInputBuffer(10_000)
                            if (inIdx >= 0) {
                                val inBuf = codec.getInputBuffer(inIdx)!!
                                val sampleSize = extractor.readSampleData(inBuf, 0)
                                if (sampleSize < 0) {
                                    codec.queueInputBuffer(
                                        inIdx, 0, 0, 0L,
                                        MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                    )
                                    sawInputEos = true
                                } else {
                                    codec.queueInputBuffer(
                                        inIdx, 0, sampleSize, extractor.sampleTime, 0
                                    )
                                    extractor.advance()
                                }
                            }
                        }

                        val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000)
                        when {
                            outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                                val outFmt = codec.outputFormat
                                if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                                    sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                                }
                                if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                                    channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                                }
                                if (outFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                                    outputPcmEncoding = outFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                                }
                            }
                            outIdx >= 0 -> {
                                val outBuf = codec.getOutputBuffer(outIdx)
                                if (outBuf != null && bufferInfo.size > 0) {
                                    outBuf.position(bufferInfo.offset)
                                    outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                    val chunk = ByteArray(bufferInfo.size)
                                    outBuf.get(chunk)
                                    pcmOut.write(chunk)
                                    val bytesPerSample = if (outputPcmEncoding == AudioFormat.ENCODING_PCM_FLOAT) 4 else 2
                                    collectedSourceSamples += chunk.size / bytesPerSample
                                }
                                codec.releaseOutputBuffer(outIdx, false)
                                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                    sawOutputEos = true
                                }
                            }
                        }
                    }
                } finally {
                    codec.stop()
                    codec.release()
                }
            }

            val rawBytes = pcmOut.toByteArray()
            val interleaved = if (outputPcmEncoding == AudioFormat.ENCODING_PCM_FLOAT) {
                val totalFloats = rawBytes.size / 4
                val bb = ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN)
                ShortArray(totalFloats) {
                    (bb.float.coerceIn(-1f, 1f) * Short.MAX_VALUE).roundToInt().toShort()
                }
            } else {
                val totalShorts = rawBytes.size / 2
                val bb = ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN)
                ShortArray(totalShorts) { bb.short }
            }

            return normalizePcmToTarget(interleaved, channelCount, sampleRate, maxDurationSeconds)
        } finally {
            extractor.release()
        }
    }

    fun decodeWavStreamToPcm(
        bytes: ByteArray,
        maxDurationSeconds: Int = 10
    ): DecodedAudioResult? {
        if (bytes.size < 44) return null
        if (String(bytes, 0, 4, Charsets.US_ASCII) != "RIFF" ||
            String(bytes, 8, 4, Charsets.US_ASCII) != "WAVE"
        ) return null

        var audioFormat = 1
        var channels = 1
        var sampleRate = TARGET_SAMPLE_RATE
        var bitsPerSample = 16
        var dataOffset = -1
        var dataSize = 0

        var pos = 12
        while (pos + 8 <= bytes.size) {
            val id = String(bytes, pos, 4, Charsets.US_ASCII)
            val size = ByteBuffer.wrap(bytes, pos + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
            if (id == "fmt " && pos + 8 + 16 <= bytes.size) {
                val fmt = ByteBuffer.wrap(bytes, pos + 8, size.coerceAtLeast(16).coerceAtMost(bytes.size - (pos + 8)))
                    .order(ByteOrder.LITTLE_ENDIAN)
                audioFormat = fmt.short.toInt() and 0xFFFF
                channels = (fmt.short.toInt() and 0xFFFF).coerceAtLeast(1)
                sampleRate = fmt.int.coerceAtLeast(8000)
                fmt.int // byteRate
                fmt.short // blockAlign
                bitsPerSample = fmt.short.toInt() and 0xFFFF
                if (audioFormat == 0xFFFE && size >= 40 && pos + 8 + 26 <= bytes.size) {
                    // WAVE_FORMAT_EXTENSIBLE: SubFormat GUID first 2 bytes at offset 24
                    val subFormat = ByteBuffer.wrap(bytes, pos + 8 + 24, 2)
                        .order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xFFFF
                    audioFormat = subFormat
                }
            } else if (id == "data") {
                dataOffset = pos + 8
                dataSize = (bytes.size - dataOffset).coerceAtMost(size.coerceAtLeast(0))
                break
            }
            pos += 8 + size.coerceAtLeast(0) + (size and 1)
        }

        if ((audioFormat != 1 && audioFormat != 3) || dataOffset < 0 || dataSize <= 0) return null

        val maxFrames = sampleRate * maxDurationSeconds
        val interleaved: ShortArray = when {
            audioFormat == 3 && bitsPerSample == 32 -> {
                val maxSamples = (dataSize / 4).coerceAtMost(maxFrames * channels)
                val bb = ByteBuffer.wrap(bytes, dataOffset, maxSamples * 4).order(ByteOrder.LITTLE_ENDIAN)
                ShortArray(maxSamples) {
                    (bb.float.coerceIn(-1f, 1f) * Short.MAX_VALUE).roundToInt().toShort()
                }
            }
            audioFormat == 1 && bitsPerSample == 16 -> {
                val maxShorts = (dataSize / 2).coerceAtMost(maxFrames * channels)
                val bb = ByteBuffer.wrap(bytes, dataOffset, maxShorts * 2).order(ByteOrder.LITTLE_ENDIAN)
                ShortArray(maxShorts) { bb.short }
            }
            audioFormat == 1 && bitsPerSample == 8 -> {
                val maxSamples = dataSize.coerceAtMost(maxFrames * channels)
                ShortArray(maxSamples) { idx ->
                    val unsigned = bytes[dataOffset + idx].toInt() and 0xFF
                    ((unsigned - 128) shl 8).toShort()
                }
            }
            audioFormat == 1 && bitsPerSample == 24 -> {
                val maxSamples = (dataSize / 3).coerceAtMost(maxFrames * channels)
                ShortArray(maxSamples) { idx ->
                    val base = dataOffset + idx * 3
                    val b1 = bytes[base + 1].toInt() and 0xFF
                    val b2 = bytes[base + 2].toInt()
                    ((b2 shl 8) or b1).toShort()
                }
            }
            audioFormat == 1 && bitsPerSample == 32 -> {
                val maxSamples = (dataSize / 4).coerceAtMost(maxFrames * channels)
                val bb = ByteBuffer.wrap(bytes, dataOffset, maxSamples * 4).order(ByteOrder.LITTLE_ENDIAN)
                ShortArray(maxSamples) {
                    (bb.int shr 16).toShort()
                }
            }
            else -> return null
        }

        return normalizePcmToTarget(interleaved, channels, sampleRate, maxDurationSeconds)
    }

    private fun normalizePcmToTarget(
        interleaved: ShortArray,
        channelCount: Int,
        sampleRate: Int,
        maxDurationSeconds: Int
    ): DecodedAudioResult {
        val safeChannels = channelCount.coerceAtLeast(1)
        val frameCount = (interleaved.size / safeChannels).coerceAtMost(sampleRate * maxDurationSeconds)
        val mono = ShortArray(frameCount) { f ->
            var sum = 0
            for (c in 0 until safeChannels) {
                sum += interleaved[f * safeChannels + c]
            }
            (sum / safeChannels).toShort()
        }

        val resampled = if (sampleRate == TARGET_SAMPLE_RATE || mono.isEmpty()) {
            mono
        } else {
            val targetLen = ((mono.size.toLong() * TARGET_SAMPLE_RATE) / sampleRate).toInt().coerceAtLeast(1)
            val ratio = mono.size.toDouble() / targetLen.toDouble()
            ShortArray(targetLen) { i ->
                val srcPos = i * ratio
                val idx0 = srcPos.toInt().coerceIn(0, mono.lastIndex)
                val idx1 = (idx0 + 1).coerceIn(0, mono.lastIndex)
                val frac = srcPos - idx0
                ((mono[idx0] * (1.0 - frac)) + (mono[idx1] * frac)).roundToInt().toShort()
            }
        }

        val durationMs = ((resampled.size.toLong() * 1000L) / TARGET_SAMPLE_RATE).coerceAtLeast(1L)
        return DecodedAudioResult(resampled, durationMs)
    }

    /**
     * Mixes recorded events into a clean 44.1 kHz 16-bit mono WAV file.
     */
    fun mixEventsToWav(
        events: List<RecordedAudioEvent>,
        pcmLookup: (String) -> ShortArray?,
        outputFile: File,
        minDurationMs: Long
    ): Long {
        val minSamples = ((minDurationMs * TARGET_SAMPLE_RATE) / 1000L).toInt().coerceAtLeast(TARGET_SAMPLE_RATE / 2)
        var maxEndSample = minSamples
        val resolvedBuffers = HashMap<String, ShortArray>()

        for (ev in events) {
            val buf = resolvedBuffers.getOrPut(ev.soundId) {
                pcmLookup(ev.soundId) ?: ShortArray(0)
            }
            val end = ev.sampleOffset + buf.size
            if (end > maxEndSample) maxEndSample = end
        }

        val mixFloat = FloatArray(maxEndSample)
        for (ev in events) {
            val buf = resolvedBuffers[ev.soundId] ?: continue
            val start = ev.sampleOffset.coerceAtLeast(0)
            val gain = ev.gain.coerceIn(0f, 1.5f)
            for (i in buf.indices) {
                val dest = start + i
                if (dest < mixFloat.size) {
                    mixFloat[dest] += (buf[i] / 32768f) * gain
                }
            }
        }

        val finalSamples = ShortArray(mixFloat.size) { i ->
            val limited = tanh(mixFloat[i].toDouble() * 0.92).toFloat()
            (limited * Short.MAX_VALUE).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }

        writeWavFile(outputFile, finalSamples, TARGET_SAMPLE_RATE)
        return (finalSamples.size.toLong() * 1000L) / TARGET_SAMPLE_RATE
    }

    fun copyFileToUri(context: Context, sourceFile: File, destUri: Uri) {
        context.contentResolver.openOutputStream(destUri)?.use { out ->
            FileInputStream(sourceFile).use { input ->
                input.copyTo(out)
            }
        } ?: throw IllegalStateException("Failed to open destination stream.")
    }
}
