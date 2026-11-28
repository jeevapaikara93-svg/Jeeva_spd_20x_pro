package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.OctapadAudioEngine
import com.example.data.AppDatabase
import com.example.data.DefaultPatchesFactory
import com.example.data.OctapadRepository
import com.example.data.SettingsDataStore
import com.example.midi.MidiControllerState
import com.example.midi.MidiTargetDevice
import com.example.midi.OctapadMidiDeviceService
import com.example.midi.UsbMidiController
import com.example.model.ActiveSheet
import com.example.model.BuiltInSounds
import com.example.model.PadConfig
import com.example.model.PatchData
import com.example.model.RecordingInfo
import com.example.model.SoundDescriptor
import com.example.model.TaalCatalog
import com.example.model.TaalPattern
import com.example.model.UserSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class OctapadUiState(
    val isReady: Boolean = false,
    val settings: UserSettings = UserSettings(),
    val allPatches: List<PatchData> = emptyList(),
    val currentPatch: PatchData = PatchData(
        slotNumber = 1,
        name = "Bollywood Dholak",
        category = "Indian Pro",
        pads = DefaultPatchesFactory.defaultTemplatePads()
    ),
    val importedSounds: List<SoundDescriptor> = emptyList(),
    val recordings: List<RecordingInfo> = emptyList(),
    val activeTaal: TaalPattern = TaalCatalog.patterns.first(),
    val isTaalPlaying: Boolean = false,
    val currentTaalStep: Int = -1,
    val isMetronomePlaying: Boolean = false,
    val currentMetronomeBeat: Int = -1,
    val isRecording: Boolean = false,
    val recordingElapsedMs: Long = 0L,
    val playingRecordingPath: String? = null,
    val playbackProgressMs: Long = 0L,
    val playbackDurationMs: Long = 0L,
    val selectedEditPadIndex: Int = 0,
    val activeSheet: ActiveSheet = ActiveSheet.NONE,
    val isImportingAudio: Boolean = false,
    val pendingExportRecording: RecordingInfo? = null,
    val statusMessage: String? = null,
    val midiState: MidiControllerState = MidiControllerState()
) {
    val allSounds: List<SoundDescriptor>
        get() = importedSounds + BuiltInSounds.all
}

data class PadStrikeState(
    val count: Long = 0L,
    val velocity: Float = 0.85f,
    val normX: Float = 0.5f,
    val normY: Float = 0.5f
)

class OctapadViewModel(application: Application) : AndroidViewModel(application) {
    private val audioEngine = OctapadAudioEngine(application)
    private val usbMidiController = UsbMidiController(application)
    private val repository = OctapadRepository(
        context = application,
        dao = AppDatabase.getInstance(application).octapadDao(),
        settingsStore = SettingsDataStore(application),
        audioEngine = audioEngine
    )

    private val _selectedEditPadIndex = MutableStateFlow(0)
    private val _activeSheet = MutableStateFlow(ActiveSheet.NONE)
    private val _isRecording = MutableStateFlow(false)
    private val _recordingElapsedMs = MutableStateFlow(0L)
    private val _isImportingAudio = MutableStateFlow(false)
    private val _pendingExportRecording = MutableStateFlow<RecordingInfo?>(null)
    private val _statusMessage = MutableStateFlow<String?>(null)

    // Per-pad strike telemetry for 60fps LED & velocity meter animations
    private val _padStrikeStates = MutableStateFlow(List(8) { PadStrikeState() })
    val padStrikeStates: StateFlow<List<PadStrikeState>> = _padStrikeStates.asStateFlow()

    private var recordingTimerJob: Job? = null
    private var tapTempoLastTimeMs: Long = 0L
    private val tapTempoIntervals = ArrayDeque<Long>()

    private data class CoreDataBundle(
        val ready: Boolean,
        val settings: UserSettings,
        val patches: List<PatchData>,
        val imported: List<SoundDescriptor>,
        val recordings: List<RecordingInfo>
    )

    private data class TransportBundle(
        val taalPlaying: Boolean,
        val taalStep: Int,
        val metroPlaying: Boolean,
        val metroBeat: Int,
        val recording: Boolean,
        val recElapsed: Long,
        val playPath: String?,
        val playProgress: Long,
        val playDuration: Long
    )

    private data class UiOverlayBundle(
        val editPad: Int,
        val sheet: ActiveSheet,
        val importing: Boolean,
        val exportRec: RecordingInfo?,
        val message: String?
    )

    private val coreFlow = combine(
        audioEngine.engineReady,
        repository.settingsFlow,
        repository.allPatchesFlow,
        repository.importedSoundsFlow,
        repository.recordingsFlow
    ) { ready, settings, patches, imported, recordings ->
        CoreDataBundle(ready, settings, patches, imported, recordings)
    }

    private val metronomeFlow = combine(
        audioEngine.isMetronomePlaying,
        audioEngine.currentMetronomeBeat
    ) { playing, beat -> playing to beat }

    private val playbackProgressFlow = combine(
        audioEngine.playbackProgressMs,
        audioEngine.playbackDurationMs
    ) { prog, dur -> prog to dur }

    private val transportFlow = combine(
        audioEngine.isTaalPlaying,
        audioEngine.currentTaalStep,
        _isRecording,
        _recordingElapsedMs,
        audioEngine.playingRecordingPath
    ) { taalPlaying, taalStep, recording, recElapsed, playPath ->
        TransportBundle(
            taalPlaying = taalPlaying,
            taalStep = taalStep,
            metroPlaying = false,
            metroBeat = -1,
            recording = recording,
            recElapsed = recElapsed,
            playPath = playPath,
            playProgress = 0L,
            playDuration = 0L
        )
    }.combine(playbackProgressFlow) { t, (prog, dur) ->
        t.copy(playProgress = prog, playDuration = dur)
    }.combine(metronomeFlow) { t, (metroPlaying, metroBeat) ->
        t.copy(metroPlaying = metroPlaying, metroBeat = metroBeat)
    }

    private val overlayFlow = combine(
        _selectedEditPadIndex,
        _activeSheet,
        _isImportingAudio,
        _pendingExportRecording,
        _statusMessage
    ) { editPad, sheet, importing, exportRec, message ->
        UiOverlayBundle(editPad, sheet, importing, exportRec, message)
    }

    val uiState: StateFlow<OctapadUiState> = combine(
        coreFlow,
        transportFlow,
        overlayFlow,
        usbMidiController.state
    ) { core, transport, overlay, midi ->
        val activePatch = core.patches.firstOrNull { it.slotNumber == core.settings.currentPatchSlot }
            ?: core.patches.firstOrNull()
            ?: PatchData(1, "Bollywood Dholak", "Indian Pro", DefaultPatchesFactory.defaultTemplatePads())
        val taal = TaalCatalog.findById(core.settings.selectedTaalId)

        audioEngine.updateMixLevels(
            master = core.settings.masterVolume,
            taal = core.settings.taalVolume,
            bpm = core.settings.bpm,
            recordTaal = core.settings.recordTaalWithPads,
            metronomeVol = core.settings.metronomeVolume,
            metroBeatsPerBar = core.settings.metronomeBeatsPerBar,
            metroAccentDownbeat = core.settings.metronomeAccentDownbeat
        )
        audioEngine.updateActiveTaalPattern(taal)

        OctapadUiState(
            isReady = core.ready,
            settings = core.settings,
            allPatches = core.patches,
            currentPatch = activePatch,
            importedSounds = core.imported,
            recordings = core.recordings,
            activeTaal = taal,
            isTaalPlaying = transport.taalPlaying,
            currentTaalStep = transport.taalStep,
            isMetronomePlaying = transport.metroPlaying,
            currentMetronomeBeat = transport.metroBeat,
            isRecording = transport.recording,
            recordingElapsedMs = transport.recElapsed,
            playingRecordingPath = transport.playPath,
            playbackProgressMs = transport.playProgress,
            playbackDurationMs = transport.playDuration,
            selectedEditPadIndex = overlay.editPad,
            activeSheet = overlay.sheet,
            isImportingAudio = overlay.importing,
            pendingExportRecording = overlay.exportRec,
            statusMessage = overlay.message,
            midiState = midi
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = OctapadUiState()
    )

    init {
        viewModelScope.launch {
            repository.initialize()
        }
        viewModelScope.launch {
            OctapadMidiDeviceService.incomingMidiNotes.collect { (note, velocity) ->
                handleIncomingMidiNote(note, velocity)
            }
        }
        viewModelScope.launch {
            usbMidiController.incomingMidiNotes.collect { (note, velocity) ->
                handleIncomingMidiNote(note, velocity)
            }
        }
    }

    private fun handleIncomingMidiNote(note: Int, velocity: Int) {
        val state = uiState.value
        val matchingPad = state.currentPatch.pads.firstOrNull { it.midiNote == note }
        if (matchingPad != null) {
            val velGain = (velocity / 127f).coerceIn(0.1f, 1f)
            audioEngine.triggerPad(matchingPad.soundId, matchingPad.volume * velGain)
            val list = _padStrikeStates.value.toMutableList()
            val prev = list[matchingPad.padIndex]
            list[matchingPad.padIndex] = PadStrikeState(
                count = prev.count + 1L,
                velocity = velGain,
                normX = 0.5f,
                normY = 0.5f
            )
            _padStrikeStates.value = list
        }
    }

    fun onPadHit(
        padIndex: Int,
        strikeStrength: Float = 1.0f,
        normX: Float = 0.5f,
        normY: Float = 0.5f
    ) {
        if (padIndex !in 0..7) return
        val state = uiState.value
        val pad = state.currentPatch.pads.getOrNull(padIndex) ?: return

        val sensitivityScale = (0.45f + 0.55f * pad.sensitivity.coerceIn(0.2f, 1f))
        val dynamicVelocity = (strikeStrength.coerceIn(0.25f, 1f) * sensitivityScale).coerceIn(0.15f, 1f)
        val effectiveAudioGain = (pad.volume * dynamicVelocity).coerceIn(0.05f, 1f)

        if (state.settings.midiLocalSoundEnabled) {
            audioEngine.triggerPad(pad.soundId, effectiveAudioGain)
        }

        if (state.settings.midiEnabled) {
            val midiVelocity = if (state.settings.midiFixedVelocity) {
                127
            } else {
                (effectiveAudioGain * state.settings.masterVolume * 127f).toInt().coerceIn(1, 127)
            }
            usbMidiController.sendNoteOnAndScheduledOff(
                channel = state.settings.midiChannel,
                note = pad.midiNote,
                velocity = midiVelocity
            )
        }

        val list = _padStrikeStates.value.toMutableList()
        val prev = list[padIndex]
        list[padIndex] = PadStrikeState(
            count = prev.count + 1L,
            velocity = dynamicVelocity,
            normX = normX.coerceIn(0f, 1f),
            normY = normY.coerceIn(0f, 1f)
        )
        _padStrikeStates.value = list

        if (state.settings.isPadEditMode) {
            _selectedEditPadIndex.value = padIndex
        }
    }

    fun selectPadForEdit(padIndex: Int) {
        if (padIndex in 0..7) {
            _selectedEditPadIndex.value = padIndex
        }
    }

    fun openSoundPickerForPad(padIndex: Int) {
        if (padIndex in 0..7) {
            _selectedEditPadIndex.value = padIndex
            _activeSheet.value = ActiveSheet.SOUND_LIBRARY
        }
    }

    fun nextPatch() {
        val state = uiState.value
        if (state.settings.isPatchLocked) {
            showStatus("Patch Lock is ON — unlock to switch patches")
            return
        }
        val nextSlot = if (state.settings.currentPatchSlot >= DefaultPatchesFactory.TOTAL_PATCH_SLOTS) {
            1
        } else {
            state.settings.currentPatchSlot + 1
        }
        viewModelScope.launch {
            repository.updateSettings { it.copy(currentPatchSlot = nextSlot) }
            if (state.settings.midiEnabled && state.settings.midiSendProgramChange) {
                usbMidiController.sendProgramChange(state.settings.midiChannel, (nextSlot - 1) % 128)
            }
        }
    }

    fun prevPatch() {
        val state = uiState.value
        if (state.settings.isPatchLocked) {
            showStatus("Patch Lock is ON — unlock to switch patches")
            return
        }
        val prevSlot = if (state.settings.currentPatchSlot <= 1) {
            DefaultPatchesFactory.TOTAL_PATCH_SLOTS
        } else {
            state.settings.currentPatchSlot - 1
        }
        viewModelScope.launch {
            repository.updateSettings { it.copy(currentPatchSlot = prevSlot) }
            if (state.settings.midiEnabled && state.settings.midiSendProgramChange) {
                usbMidiController.sendProgramChange(state.settings.midiChannel, (prevSlot - 1) % 128)
            }
        }
    }

    fun selectPatch(slotNumber: Int) {
        val state = uiState.value
        if (state.settings.isPatchLocked) {
            showStatus("Patch Lock is ON — unlock to switch patches")
            return
        }
        val clamped = slotNumber.coerceIn(1, DefaultPatchesFactory.TOTAL_PATCH_SLOTS)
        viewModelScope.launch {
            repository.updateSettings { it.copy(currentPatchSlot = clamped) }
            if (state.settings.midiEnabled && state.settings.midiSendProgramChange) {
                usbMidiController.sendProgramChange(state.settings.midiChannel, (clamped - 1) % 128)
            }
            _activeSheet.value = ActiveSheet.NONE
        }
    }

    fun togglePatchLock() {
        val currentlyLocked = uiState.value.settings.isPatchLocked
        viewModelScope.launch {
            repository.updateSettings { it.copy(isPatchLocked = !currentlyLocked) }
        }
        showStatus(if (!currentlyLocked) "Patch Locked for performance" else "Patch Unlocked")
    }

    fun togglePadEditMode() {
        val currentlyEditing = uiState.value.settings.isPadEditMode
        viewModelScope.launch {
            repository.updateSettings { it.copy(isPadEditMode = !currentlyEditing) }
        }
    }

    fun updatePadVolume(padIndex: Int, volume: Float) {
        val state = uiState.value
        val pad = state.currentPatch.pads.getOrNull(padIndex) ?: return
        val updated = pad.copy(volume = volume.coerceIn(0f, 1f))
        viewModelScope.launch {
            repository.savePadUpdate(state.currentPatch.slotNumber, updated)
        }
    }

    fun updatePadSensitivity(padIndex: Int, sensitivity: Float) {
        val state = uiState.value
        val pad = state.currentPatch.pads.getOrNull(padIndex) ?: return
        val updated = pad.copy(sensitivity = sensitivity.coerceIn(0.2f, 1f))
        viewModelScope.launch {
            repository.savePadUpdate(state.currentPatch.slotNumber, updated)
        }
    }

    fun assignSoundToSelectedPad(sound: SoundDescriptor) {
        val state = uiState.value
        val padIndex = _selectedEditPadIndex.value
        val pad = state.currentPatch.pads.getOrNull(padIndex) ?: return
        val updated = pad.copy(
            soundId = sound.id,
            customLabel = sound.shortLabel
        )
        viewModelScope.launch {
            repository.savePadUpdate(state.currentPatch.slotNumber, updated)
            audioEngine.triggerPad(sound.id, updated.volume)
            showStatus("Pad ${padIndex + 1} → ${sound.name}")
        }
    }

    fun updateSelectedPadColor(colorIndex: Int) {
        val state = uiState.value
        val padIndex = _selectedEditPadIndex.value
        val pad = state.currentPatch.pads.getOrNull(padIndex) ?: return
        val updated = pad.copy(colorIndex = colorIndex % 8)
        viewModelScope.launch {
            repository.savePadUpdate(state.currentPatch.slotNumber, updated)
        }
    }

    fun updateSelectedPadLabel(label: String) {
        val state = uiState.value
        val padIndex = _selectedEditPadIndex.value
        val pad = state.currentPatch.pads.getOrNull(padIndex) ?: return
        val clean = label.trim().take(12).ifEmpty { pad.customLabel }
        val updated = pad.copy(customLabel = clean)
        viewModelScope.launch {
            repository.savePadUpdate(state.currentPatch.slotNumber, updated)
        }
    }

    fun previewSound(sound: SoundDescriptor) {
        audioEngine.previewSound(sound.id)
    }

    fun renameAndSavePatch(newName: String, targetSlot: Int = uiState.value.currentPatch.slotNumber) {
        val state = uiState.value
        if (state.settings.isPatchLocked && targetSlot == state.currentPatch.slotNumber) {
            showStatus("Unlock Patch Lock to overwrite locked patch")
            return
        }
        val patchToSave = state.currentPatch.copy(
            slotNumber = targetSlot.coerceIn(1, DefaultPatchesFactory.TOTAL_PATCH_SLOTS),
            name = newName.trim().ifEmpty { state.currentPatch.name },
            isCustomized = true
        )
        viewModelScope.launch {
            repository.savePatch(patchToSave)
            repository.updateSettings { it.copy(currentPatchSlot = patchToSave.slotNumber) }
            _activeSheet.value = ActiveSheet.NONE
            showStatus("Saved Patch ${patchToSave.slotNumber.toString().padStart(3, '0')}: ${patchToSave.name}")
        }
    }

    // --- Taal Sequencer ---

    fun toggleTaalPlayStop() {
        val state = uiState.value
        if (state.isTaalPlaying) {
            audioEngine.stopTaal()
        } else {
            audioEngine.startTaal(state.activeTaal, state.settings.bpm)
        }
    }

    fun stopTaal() {
        audioEngine.stopTaal()
    }

    fun selectTaal(taalId: String) {
        val taal = TaalCatalog.findById(taalId)
        audioEngine.updateActiveTaalPattern(taal)
        viewModelScope.launch {
            repository.updateSettings { it.copy(selectedTaalId = taal.id) }
        }
    }

    fun setBpm(bpm: Int) {
        val clamped = bpm.coerceIn(60, 250)
        viewModelScope.launch {
            repository.updateSettings { it.copy(bpm = clamped) }
        }
    }

    fun adjustBpm(delta: Int) {
        setBpm(uiState.value.settings.bpm + delta)
    }

    fun tapTempo() {
        val now = System.currentTimeMillis()
        if (tapTempoLastTimeMs > 0 && now - tapTempoLastTimeMs in 220..1200) {
            tapTempoIntervals.addLast(now - tapTempoLastTimeMs)
            if (tapTempoIntervals.size > 4) tapTempoIntervals.removeFirst()
            val avgMs = tapTempoIntervals.average()
            if (avgMs > 0) {
                val computedBpm = (60_000.0 / avgMs).toInt().coerceIn(60, 250)
                setBpm(computedBpm)
            }
        } else {
            tapTempoIntervals.clear()
        }
        tapTempoLastTimeMs = now
    }

    // --- Mixer & Settings ---

    fun setMasterVolume(volume: Float) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(masterVolume = volume.coerceIn(0f, 1f)) }
        }
    }

    fun setTaalVolume(volume: Float) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(taalVolume = volume.coerceIn(0f, 1f)) }
        }
    }

    // --- Metronome ---

    fun toggleMetronome() {
        val state = uiState.value
        if (state.isMetronomePlaying) {
            audioEngine.stopMetronome()
        } else {
            audioEngine.startMetronome(state.activeTaal, state.settings.bpm)
        }
    }

    fun setMetronomeVolume(volume: Float) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(metronomeVolume = volume.coerceIn(0f, 1f)) }
        }
    }

    fun setMetronomeBeatsPerBar(beats: Int) {
        val clamped = if (beats <= 0) 0 else beats.coerceIn(2, 16)
        viewModelScope.launch {
            repository.updateSettings { it.copy(metronomeBeatsPerBar = clamped) }
        }
    }

    fun toggleMetronomeAccent() {
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(metronomeAccentDownbeat = !it.metronomeAccentDownbeat)
            }
        }
    }

    fun toggleHaptic() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(hapticEnabled = !it.hapticEnabled) }
        }
    }

    fun toggleKeepScreenOn() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(keepScreenOn = !it.keepScreenOn) }
        }
    }

    fun toggleRecordTaalWithPads() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(recordTaalWithPads = !it.recordTaalWithPads) }
        }
    }

    // --- Recording & Playback ---

    fun toggleRecording() {
        if (_isRecording.value) {
            stopRecording()
        } else {
            startRecording()
        }
    }

    fun startRecording() {
        if (_isRecording.value) return
        audioEngine.stopRecordingPlayback()
        audioEngine.startRecording()
        _isRecording.value = true
        _recordingElapsedMs.value = 0L
        val startMs = System.currentTimeMillis()
        recordingTimerJob?.cancel()
        recordingTimerJob = viewModelScope.launch {
            while (isActive && _isRecording.value) {
                _recordingElapsedMs.value = System.currentTimeMillis() - startMs
                delay(100L)
            }
        }
    }

    fun stopRecording() {
        if (!_isRecording.value) return
        _isRecording.value = false
        recordingTimerJob?.cancel()
        recordingTimerJob = null
        val patchName = uiState.value.currentPatch.name
        viewModelScope.launch {
            val saved = repository.stopRecordingAndSave(patchName)
            _recordingElapsedMs.value = 0L
            showStatus("Recorded ${saved.title} (${formatDuration(saved.durationMs)})")
        }
    }

    fun playOrStopLatestRecording() {
        val state = uiState.value
        if (state.playingRecordingPath != null) {
            audioEngine.stopRecordingPlayback()
            return
        }
        val latest = state.recordings.firstOrNull()
        if (latest == null) {
            showStatus("No recordings yet — tap REC to capture performance")
            return
        }
        audioEngine.playRecording(latest.filePath)
    }

    fun playOrStopRecording(recording: RecordingInfo) {
        if (uiState.value.playingRecordingPath == recording.filePath) {
            audioEngine.stopRecordingPlayback()
        } else {
            audioEngine.playRecording(recording.filePath)
        }
    }

    fun deleteRecording(recording: RecordingInfo) {
        viewModelScope.launch {
            repository.deleteRecording(recording)
            showStatus("Deleted ${recording.title}")
        }
    }

    fun prepareExportRecording(recording: RecordingInfo) {
        _pendingExportRecording.value = recording
    }

    fun clearPendingExport() {
        _pendingExportRecording.value = null
    }

    fun exportPendingRecordingToUri(destUri: Uri) {
        val target = _pendingExportRecording.value ?: return
        _pendingExportRecording.value = null
        viewModelScope.launch {
            val res = repository.exportRecordingToUri(target, destUri)
            if (res.isSuccess) {
                showStatus("Exported WAV: ${target.title}.wav")
            } else {
                showStatus("Export failed: ${res.exceptionOrNull()?.localizedMessage ?: "error"}")
            }
        }
    }

    // --- Audio Importing (MP3 / WAV) ---

    fun importAudioFile(uri: Uri, assignToSelectedPad: Boolean) {
        viewModelScope.launch {
            _isImportingAudio.value = true
            val result = repository.importSoundFromUri(uri)
            _isImportingAudio.value = false
            result.onSuccess { descriptor ->
                if (assignToSelectedPad) {
                    assignSoundToSelectedPad(descriptor)
                } else {
                    audioEngine.previewSound(descriptor.id)
                    showStatus("Imported: ${descriptor.name}")
                }
            }.onFailure { err ->
                showStatus("Import failed: ${err.localizedMessage ?: "Unsupported audio"}")
            }
        }
    }

    fun deleteImportedSound(sound: SoundDescriptor) {
        viewModelScope.launch {
            repository.deleteImportedSound(sound)
            showStatus("Removed ${sound.name}")
        }
    }

    // --- USB MIDI Controller Actions ---

    fun refreshMidiDevices() {
        usbMidiController.refreshDevices()
    }

    fun connectMidiDevice(device: MidiTargetDevice) {
        usbMidiController.connectToDevice(device)
        showStatus("Connecting MIDI: ${device.name}")
    }

    fun disconnectMidiDevice() {
        usbMidiController.disconnectCurrentDevice()
        showStatus("Disconnected external MIDI device")
    }

    fun toggleMidiEnabled() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(midiEnabled = !it.midiEnabled) }
        }
    }

    fun setMidiChannel(channel: Int) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(midiChannel = channel.coerceIn(1, 16)) }
        }
    }

    fun toggleMidiLocalSound() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(midiLocalSoundEnabled = !it.midiLocalSoundEnabled) }
        }
    }

    fun toggleMidiProgramChange() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(midiSendProgramChange = !it.midiSendProgramChange) }
        }
    }

    fun toggleMidiFixedVelocity() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(midiFixedVelocity = !it.midiFixedVelocity) }
        }
    }

    fun updatePadMidiNote(padIndex: Int, note: Int) {
        val state = uiState.value
        val pad = state.currentPatch.pads.getOrNull(padIndex) ?: return
        val clamped = note.coerceIn(0, 127)
        val updated = pad.copy(midiNote = clamped)
        viewModelScope.launch {
            repository.savePadUpdate(state.currentPatch.slotNumber, updated)
        }
    }

    fun sendMidiTestNote() {
        val state = uiState.value
        val pad = state.currentPatch.pads.getOrNull(_selectedEditPadIndex.value)
            ?: state.currentPatch.pads.firstOrNull()
            ?: return
        usbMidiController.sendNoteOnAndScheduledOff(
            channel = state.settings.midiChannel,
            note = pad.midiNote,
            velocity = 112
        )
        showStatus("Sent MIDI Test: CH ${state.settings.midiChannel} Note ${pad.midiNote} (${UsbMidiController.midiNoteName(pad.midiNote)})")
    }

    fun sendMidiPanic() {
        val ch = uiState.value.settings.midiChannel
        usbMidiController.sendAllNotesOff(ch)
        showStatus("Sent All Notes Off on MIDI CH $ch")
    }

    // --- Sheet / Status Controls ---

    fun openSheet(sheet: ActiveSheet) {
        if (sheet == ActiveSheet.USB_MIDI) {
            usbMidiController.refreshDevices()
        }
        _activeSheet.value = sheet
    }

    fun closeSheet() {
        _activeSheet.value = ActiveSheet.NONE
    }

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }

    private fun showStatus(message: String) {
        _statusMessage.value = message
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
        usbMidiController.release()
    }

    companion object {
        fun formatDuration(ms: Long): String {
            val totalSec = (ms / 1000L).coerceAtLeast(0L)
            val mins = totalSec / 60L
            val secs = totalSec % 60L
            return "%02d:%02d".format(mins, secs)
        }
    }
}
