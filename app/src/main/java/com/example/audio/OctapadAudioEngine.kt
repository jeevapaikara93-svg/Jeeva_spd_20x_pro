package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.SoundPool
import android.net.Uri
import com.example.model.BuiltInSounds
import com.example.model.TaalPattern
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

class OctapadAudioEngine(private val context: Context) {
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(24)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val soundIdToPoolId = ConcurrentHashMap<String, Int>()
    private val loadedPoolIds = ConcurrentHashMap.newKeySet<Int>()
    private val pcmCache = ConcurrentHashMap<String, ShortArray>()

    private val _engineReady = MutableStateFlow(false)
    val engineReady: StateFlow<Boolean> = _engineReady.asStateFlow()

    // Synchronized Taal + Metronome master beat clock
    private var beatClockJob: Job? = null
    private val _isTaalPlaying = MutableStateFlow(false)
    val isTaalPlaying: StateFlow<Boolean> = _isTaalPlaying.asStateFlow()

    private val _currentTaalStep = MutableStateFlow(-1)
    val currentTaalStep: StateFlow<Int> = _currentTaalStep.asStateFlow()

    private val _isMetronomePlaying = MutableStateFlow(false)
    val isMetronomePlaying: StateFlow<Boolean> = _isMetronomePlaying.asStateFlow()

    private val _currentMetronomeBeat = MutableStateFlow(-1)
    val currentMetronomeBeat: StateFlow<Int> = _currentMetronomeBeat.asStateFlow()

    @Volatile
    private var activeTaalPattern: TaalPattern? = null
    @Volatile
    private var activeBpm: Int = 112
    @Volatile
    private var masterGain: Float = 0.85f
    @Volatile
    private var taalGain: Float = 0.72f
    @Volatile
    private var recordTaalEnabled: Boolean = true
    @Volatile
    private var metronomeGain: Float = 0.75f
    @Volatile
    private var metronomeBeatsPerBar: Int = 0
    @Volatile
    private var metronomeAccentDownbeat: Boolean = true

    // Recorder state
    private val isRecordingFlag = AtomicBoolean(false)
    private var recordingStartNanos: Long = 0L
    private val recordedEvents = Collections.synchronizedList(mutableListOf<RecordedAudioEvent>())

    // Playback state
    private var mediaPlayer: MediaPlayer? = null
    private var playbackProgressJob: Job? = null

    private val _playingRecordingPath = MutableStateFlow<String?>(null)
    val playingRecordingPath: StateFlow<String?> = _playingRecordingPath.asStateFlow()

    private val _playbackProgressMs = MutableStateFlow(0L)
    val playbackProgressMs: StateFlow<Long> = _playbackProgressMs.asStateFlow()

    private val _playbackDurationMs = MutableStateFlow(0L)
    val playbackDurationMs: StateFlow<Long> = _playbackDurationMs.asStateFlow()

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedPoolIds.add(sampleId)
            }
        }
    }

    suspend fun initializeBuiltInSounds(importedSoundPaths: List<Pair<String, String>>) {
        withContext(Dispatchers.IO) {
            val builtInDir = File(context.filesDir, "builtin_sounds").apply { mkdirs() }
            val expectedPoolIds = mutableListOf<Int>()

            for (desc in BuiltInSounds.all) {
                val wavFile = File(builtInDir, "${desc.id}.wav")
                val pcm = if (wavFile.exists()) {
                    WavFileCodec.readWavFile(wavFile) ?: PercussionSynthesizer.synthesize(desc.id).also {
                        WavFileCodec.writeWavFile(wavFile, it)
                    }
                } else {
                    PercussionSynthesizer.synthesize(desc.id).also {
                        WavFileCodec.writeWavFile(wavFile, it)
                    }
                }
                pcmCache[desc.id] = pcm
                val poolId = soundPool.load(wavFile.absolutePath, 1)
                if (poolId > 0) {
                    soundIdToPoolId[desc.id] = poolId
                    expectedPoolIds.add(poolId)
                }
            }

            for (metroId in listOf(METRONOME_ACCENT_ID, METRONOME_TICK_ID)) {
                val wavFile = File(builtInDir, "$metroId.wav")
                val pcm = if (wavFile.exists()) {
                    WavFileCodec.readWavFile(wavFile) ?: PercussionSynthesizer.synthesize(metroId).also {
                        WavFileCodec.writeWavFile(wavFile, it)
                    }
                } else {
                    PercussionSynthesizer.synthesize(metroId).also {
                        WavFileCodec.writeWavFile(wavFile, it)
                    }
                }
                pcmCache[metroId] = pcm
                val poolId = soundPool.load(wavFile.absolutePath, 1)
                if (poolId > 0) {
                    soundIdToPoolId[metroId] = poolId
                    expectedPoolIds.add(poolId)
                }
            }

            // Load previously imported sounds
            for ((soundId, path) in importedSoundPaths) {
                val f = File(path)
                if (f.exists()) {
                    WavFileCodec.readWavFile(f)?.let { pcm ->
                        pcmCache[soundId] = pcm
                    }
                    val poolId = soundPool.load(f.absolutePath, 1)
                    if (poolId > 0) {
                        soundIdToPoolId[soundId] = poolId
                        expectedPoolIds.add(poolId)
                    }
                }
            }

            // Wait briefly for SoundPool decoding to finish so first pad taps are instant
            var waitedMs = 0
            while (waitedMs < 1500 && expectedPoolIds.any { !loadedPoolIds.contains(it) }) {
                delay(20)
                waitedMs += 20
            }
            _engineReady.value = true
        }
    }

    fun updateMixLevels(
        master: Float,
        taal: Float,
        bpm: Int,
        recordTaal: Boolean,
        metronomeVol: Float,
        metroBeatsPerBar: Int,
        metroAccentDownbeat: Boolean
    ) {
        masterGain = master.coerceIn(0f, 1f)
        taalGain = taal.coerceIn(0f, 1f)
        activeBpm = bpm.coerceIn(60, 250)
        recordTaalEnabled = recordTaal
        metronomeGain = metronomeVol.coerceIn(0f, 1f)
        metronomeBeatsPerBar = metroBeatsPerBar.coerceIn(0, 16)
        metronomeAccentDownbeat = metroAccentDownbeat
        runCatching { mediaPlayer?.setVolume(masterGain, masterGain) }
    }

    fun updateActiveTaalPattern(pattern: TaalPattern) {
        activeTaalPattern = pattern
    }

    /**
     * Triggers a pad hit immediately with polyphonic support and zero UI thread blocking.
     */
    fun triggerPad(soundId: String, padVolume: Float) {
        val clampedPadVol = padVolume.coerceIn(0f, 1f)
        val effectiveGain = (clampedPadVol * masterGain).coerceIn(0f, 1f)
        playSoundInternal(soundId, effectiveGain)

        if (isRecordingFlag.get()) {
            val elapsedNanos = (System.nanoTime() - recordingStartNanos).coerceAtLeast(0L)
            val offsetSamples = ((elapsedNanos * WavFileCodec.TARGET_SAMPLE_RATE) / 1_000_000_000L).toInt()
            recordedEvents.add(RecordedAudioEvent(offsetSamples, soundId, clampedPadVol))
        }
    }

    fun previewSound(soundId: String) {
        playSoundInternal(soundId, masterGain.coerceAtLeast(0.5f))
    }

    private fun playSoundInternal(soundId: String, gain: Float) {
        if (gain <= 0.001f) return
        val poolId = soundIdToPoolId[soundId]
        val streamId = if (poolId != null && loadedPoolIds.contains(poolId)) {
            soundPool.play(poolId, gain, gain, 1, 0, 1.0f)
        } else {
            0
        }
        if (streamId == 0) {
            // Immediate PCM AudioTrack fallback if SoundPool is still loading or hit stream limit
            val pcm = pcmCache[soundId] ?: return
            playPcmFallbackAsync(pcm, gain)
        }
    }

    private fun playPcmFallbackAsync(pcm: ShortArray, gain: Float) {
        if (pcm.isEmpty()) return
        engineScope.launch(Dispatchers.IO) {
            runCatching {
                val scaled = if (gain >= 0.99f) {
                    pcm
                } else {
                    ShortArray(pcm.size) { i ->
                        (pcm[i] * gain).roundToInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()
                    }
                }
                val byteCount = scaled.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(WavFileCodec.TARGET_SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(byteCount.coerceAtLeast(4096))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(scaled, 0, scaled.size)
                track.play()
                val durationMs = ((scaled.size.toLong() * 1000L) / WavFileCodec.TARGET_SAMPLE_RATE) + 60L
                delay(durationMs)
                runCatching { track.stop() }
                track.release()
            }
        }
    }

    suspend fun importAudioUri(
        uri: Uri,
        soundId: String
    ): Pair<File, Long> = withContext(Dispatchers.IO) {
        val decoded = WavFileCodec.decodeAudioUriToPcm(context, uri, maxDurationSeconds = 9)
        val importDir = File(context.filesDir, "imported_sounds").apply { mkdirs() }
        val targetFile = File(importDir, "$soundId.wav")
        WavFileCodec.writeWavFile(targetFile, decoded.samples)
        pcmCache[soundId] = decoded.samples
        val poolId = soundPool.load(targetFile.absolutePath, 1)
        soundIdToPoolId[soundId] = poolId
        var waitedMs = 0
        while (!loadedPoolIds.contains(poolId) && waitedMs < 600) {
            delay(15)
            waitedMs += 15
        }
        targetFile to decoded.durationMs
    }

    fun removeImportedSound(soundId: String, filePath: String) {
        soundIdToPoolId.remove(soundId)?.let { poolId ->
            soundPool.unload(poolId)
            loadedPoolIds.remove(poolId)
        }
        pcmCache.remove(soundId)
        runCatching { File(filePath).delete() }
    }

    // --- Synchronized Taal & Metronome Master Beat Sequencer ---

    fun startTaal(pattern: TaalPattern, bpm: Int) {
        activeTaalPattern = pattern
        activeBpm = bpm.coerceIn(60, 250)
        _isTaalPlaying.value = true
        ensureBeatClockRunning()
    }

    fun stopTaal() {
        _isTaalPlaying.value = false
        _currentTaalStep.value = -1
        stopBeatClockIfIdle()
    }

    fun startMetronome(pattern: TaalPattern, bpm: Int) {
        activeTaalPattern = pattern
        activeBpm = bpm.coerceIn(60, 250)
        _isMetronomePlaying.value = true
        ensureBeatClockRunning()
    }

    fun stopMetronome() {
        _isMetronomePlaying.value = false
        _currentMetronomeBeat.value = -1
        stopBeatClockIfIdle()
    }

    private fun ensureBeatClockRunning() {
        if (beatClockJob?.isActive == true) return
        beatClockJob = engineScope.launch {
            var globalBeatIndex = 0
            var nextBeatNanos = System.nanoTime()

            while (isActive && (_isTaalPlaying.value || _isMetronomePlaying.value)) {
                val currentPattern = activeTaalPattern

                if (_isTaalPlaying.value && currentPattern != null && currentPattern.steps.isNotEmpty()) {
                    val steps = currentPattern.steps
                    val idx = globalBeatIndex % steps.size
                    val step = steps[idx]
                    val recTaalGain = (step.accentGain * taalGain).coerceIn(0f, 1f)
                    val stepGain = (recTaalGain * masterGain).coerceIn(0f, 1f)

                    playSoundInternal(step.soundId, stepGain)
                    if (isRecordingFlag.get() && recordTaalEnabled) {
                        val elapsedNanos = (System.nanoTime() - recordingStartNanos).coerceAtLeast(0L)
                        val offsetSamples = ((elapsedNanos * WavFileCodec.TARGET_SAMPLE_RATE) / 1_000_000_000L).toInt()
                        recordedEvents.add(RecordedAudioEvent(offsetSamples, step.soundId, recTaalGain))
                    }
                    _currentTaalStep.value = idx
                }

                if (_isMetronomePlaying.value) {
                    val barLen = if (metronomeBeatsPerBar > 0) {
                        metronomeBeatsPerBar
                    } else {
                        currentPattern?.beatsCount?.coerceIn(1, 16) ?: 4
                    }
                    val beatInBar = globalBeatIndex % barLen
                    val isDownbeat = beatInBar == 0 && metronomeAccentDownbeat
                    val clickId = if (isDownbeat) METRONOME_ACCENT_ID else METRONOME_TICK_ID
                    val clickGain = ((if (isDownbeat) 1.0f else 0.72f) * metronomeGain * masterGain).coerceIn(0f, 1f)
                    playSoundInternal(clickId, clickGain)
                    _currentMetronomeBeat.value = beatInBar
                }

                val beatIntervalNanos = (60_000_000_000L / activeBpm.coerceIn(60, 250))
                nextBeatNanos += beatIntervalNanos
                val sleepNanos = nextBeatNanos - System.nanoTime()
                if (sleepNanos > 0) {
                    delay(sleepNanos / 1_000_000L)
                } else {
                    nextBeatNanos = System.nanoTime()
                }
                globalBeatIndex++
            }
        }
    }

    private fun stopBeatClockIfIdle() {
        if (!_isTaalPlaying.value && !_isMetronomePlaying.value) {
            beatClockJob?.cancel()
            beatClockJob = null
        }
    }

    // --- Performance Recording ---

    fun startRecording() {
        recordedEvents.clear()
        recordingStartNanos = System.nanoTime()
        isRecordingFlag.set(true)
    }

    suspend fun stopRecordingAndWriteWav(outputFile: File): Long {
        isRecordingFlag.set(false)
        val elapsedMs = ((System.nanoTime() - recordingStartNanos) / 1_000_000L).coerceAtLeast(500L)
        val snapshot = synchronized(recordedEvents) { recordedEvents.toList() }
        return withContext(Dispatchers.IO) {
            WavFileCodec.mixEventsToWav(
                events = snapshot,
                pcmLookup = { id -> pcmCache[id] },
                outputFile = outputFile,
                minDurationMs = elapsedMs
            )
        }
    }

    // --- Recording Playback ---

    fun playRecording(filePath: String) {
        stopRecordingPlayback()
        val file = File(filePath)
        if (!file.exists()) return

        val player = MediaPlayer()
        runCatching {
            player.setDataSource(filePath)
            player.prepare()
            player.setVolume(masterGain, masterGain)
            _playbackDurationMs.value = player.duration.toLong().coerceAtLeast(1L)
            _playbackProgressMs.value = 0L
            _playingRecordingPath.value = filePath

            player.setOnCompletionListener {
                stopRecordingPlayback()
            }
            player.start()
            mediaPlayer = player

            playbackProgressJob = engineScope.launch {
                while (isActive && mediaPlayer != null) {
                    runCatching {
                        if (player.isPlaying) {
                            _playbackProgressMs.value = player.currentPosition.toLong()
                        }
                    }
                    delay(60L)
                }
            }
        }.onFailure {
            player.release()
            stopRecordingPlayback()
        }
    }

    fun stopRecordingPlayback() {
        playbackProgressJob?.cancel()
        playbackProgressJob = null
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
        _playingRecordingPath.value = null
        _playbackProgressMs.value = 0L
    }

    fun release() {
        stopTaal()
        stopMetronome()
        stopRecordingPlayback()
        soundPool.release()
    }

    companion object {
        const val METRONOME_ACCENT_ID = "__metro_accent"
        const val METRONOME_TICK_ID = "__metro_tick"
    }
}
