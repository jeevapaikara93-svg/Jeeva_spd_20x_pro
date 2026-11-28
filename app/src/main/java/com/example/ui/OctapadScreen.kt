package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ActiveSheet
import com.example.ui.components.DrumPadGrid
import com.example.ui.components.HardwareHeader
import com.example.ui.components.LandscapeSideControlDeck
import com.example.ui.components.PadEditInlineBar
import com.example.ui.components.PatchBrowserSheet
import com.example.ui.components.PortraitControlDeck
import com.example.ui.components.RecordingsSheet
import com.example.ui.components.SavePatchDialog
import com.example.ui.components.SoundLibrarySheet
import com.example.ui.components.TaalAndMixerSheet
import com.example.ui.components.UsbMidiSheet
import com.example.ui.theme.ChassisObsidian
import com.example.ui.theme.PanelSlate
import com.example.ui.theme.RolandAmber
import com.example.ui.theme.TextPrimary

@Composable
fun OctapadScreen(
    viewModel: OctapadViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val padStrikeStates by viewModel.padStrikeStates.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val view = LocalView.current

    // Keep screen awake during live performance when enabled in user settings
    DisposableEffect(view, uiState.settings.keepScreenOn) {
        view.keepScreenOn = uiState.settings.keepScreenOn
        onDispose {
            view.keepScreenOn = false
        }
    }

    // SAF MP3/WAV audio importer (zero storage permissions needed)
    val importAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val assignNow = uiState.activeSheet == ActiveSheet.SOUND_LIBRARY ||
                uiState.settings.isPadEditMode
            viewModel.importAudioFile(uri, assignToSelectedPad = assignNow)
        }
    }

    // SAF WAV recording exporter
    val exportWavLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/wav")
    ) { destUri ->
        if (destUri != null) {
            viewModel.exportPendingRecordingToUri(destUri)
        } else {
            viewModel.clearPendingExport()
        }
    }

    LaunchedEffect(uiState.pendingExportRecording) {
        val rec = uiState.pendingExportRecording
        if (rec != null) {
            exportWavLauncher.launch("${rec.title}.wav")
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short
            )
            viewModel.consumeStatusMessage()
        }
    }

    BackHandler(enabled = uiState.activeSheet != ActiveSheet.NONE) {
        viewModel.closeSheet()
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(ChassisObsidian),
        containerColor = ChassisObsidian,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = PanelSlate,
                    contentColor = TextPrimary,
                    actionColor = RolandAmber
                )
            }
        }
    ) { _ ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ChassisObsidian)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            val isLandscape = maxWidth > maxHeight && maxWidth >= 540.dp
            val selectedEditPad = uiState.currentPatch.pads.getOrNull(uiState.selectedEditPadIndex)

            if (isLandscape) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HardwareHeader(
                        currentPatch = uiState.currentPatch,
                        isPatchLocked = uiState.settings.isPatchLocked,
                        isPadEditMode = uiState.settings.isPadEditMode,
                        isMidiConnected = uiState.midiState.connectedDeviceName != null,
                        isMidiEnabled = uiState.settings.midiEnabled,
                        isCompactLandscape = true,
                        onPrevPatch = viewModel::prevPatch,
                        onNextPatch = viewModel::nextPatch,
                        onOpenPatchBrowser = { viewModel.openSheet(ActiveSheet.PATCH_BROWSER) },
                        onTogglePatchLock = viewModel::togglePatchLock,
                        onTogglePadEdit = viewModel::togglePadEditMode,
                        onOpenSavePatch = { viewModel.openSheet(ActiveSheet.RENAME_PATCH) },
                        onOpenMidi = { viewModel.openSheet(ActiveSheet.USB_MIDI) }
                    )

                    AnimatedVisibility(visible = uiState.settings.isPadEditMode && selectedEditPad != null) {
                        if (selectedEditPad != null) {
                            PadEditInlineBar(
                                selectedPad = selectedEditPad,
                                onVolumeChange = { vol ->
                                    viewModel.updatePadVolume(selectedEditPad.padIndex, vol)
                                },
                                onSensitivityChange = { sens ->
                                    viewModel.updatePadSensitivity(selectedEditPad.padIndex, sens)
                                },
                                onOpenSoundPicker = { viewModel.openSheet(ActiveSheet.SOUND_LIBRARY) },
                                onCycleColor = {
                                    viewModel.updateSelectedPadColor(selectedEditPad.colorIndex + 1)
                                },
                                onUpdateLabel = viewModel::updateSelectedPadLabel,
                                onOpenMidi = { viewModel.openSheet(ActiveSheet.USB_MIDI) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            DrumPadGrid(
                                pads = uiState.currentPatch.pads,
                                padStrikeStates = padStrikeStates,
                                allSounds = uiState.allSounds,
                                isPadEditMode = uiState.settings.isPadEditMode,
                                selectedEditPadIndex = uiState.selectedEditPadIndex,
                                hapticEnabled = uiState.settings.hapticEnabled,
                                onPadHit = viewModel::onPadHit,
                                onAssignSoundForPad = viewModel::openSoundPickerForPad
                            )
                        }

                        val effectiveMetroBeats = if (uiState.settings.metronomeBeatsPerBar > 0) {
                            uiState.settings.metronomeBeatsPerBar
                        } else {
                            uiState.activeTaal.beatsCount.coerceAtLeast(1)
                        }
                        LandscapeSideControlDeck(
                            activeTaal = uiState.activeTaal,
                            isTaalPlaying = uiState.isTaalPlaying,
                            currentTaalStep = uiState.currentTaalStep,
                            isMetronomePlaying = uiState.isMetronomePlaying,
                            currentMetronomeBeat = uiState.currentMetronomeBeat,
                            metronomeVolume = uiState.settings.metronomeVolume,
                            metronomeBeatsCount = effectiveMetroBeats,
                            bpm = uiState.settings.bpm,
                            masterVolume = uiState.settings.masterVolume,
                            isRecording = uiState.isRecording,
                            recordingElapsedMs = uiState.recordingElapsedMs,
                            isPlayingRecording = uiState.playingRecordingPath != null,
                            recordingsCount = uiState.recordings.size,
                            onToggleTaalPlay = viewModel::toggleTaalPlayStop,
                            onToggleMetronome = viewModel::toggleMetronome,
                            onMetronomeVolumeChange = viewModel::setMetronomeVolume,
                            onAdjustBpm = viewModel::adjustBpm,
                            onOpenTaalMixer = { viewModel.openSheet(ActiveSheet.TAAL_MIXER) },
                            onToggleRecord = viewModel::toggleRecording,
                            onPlayOrStopLatest = viewModel::playOrStopLatestRecording,
                            onOpenRecordings = { viewModel.openSheet(ActiveSheet.RECORDINGS) },
                            onMasterVolumeChange = viewModel::setMasterVolume,
                            onOpenSoundLibrary = { viewModel.openSheet(ActiveSheet.SOUND_LIBRARY) }
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HardwareHeader(
                        currentPatch = uiState.currentPatch,
                        isPatchLocked = uiState.settings.isPatchLocked,
                        isPadEditMode = uiState.settings.isPadEditMode,
                        isMidiConnected = uiState.midiState.connectedDeviceName != null,
                        isMidiEnabled = uiState.settings.midiEnabled,
                        isCompactLandscape = false,
                        onPrevPatch = viewModel::prevPatch,
                        onNextPatch = viewModel::nextPatch,
                        onOpenPatchBrowser = { viewModel.openSheet(ActiveSheet.PATCH_BROWSER) },
                        onTogglePatchLock = viewModel::togglePatchLock,
                        onTogglePadEdit = viewModel::togglePadEditMode,
                        onOpenSavePatch = { viewModel.openSheet(ActiveSheet.RENAME_PATCH) },
                        onOpenMidi = { viewModel.openSheet(ActiveSheet.USB_MIDI) }
                    )

                    AnimatedVisibility(visible = uiState.settings.isPadEditMode && selectedEditPad != null) {
                        if (selectedEditPad != null) {
                            PadEditInlineBar(
                                selectedPad = selectedEditPad,
                                onVolumeChange = { vol ->
                                    viewModel.updatePadVolume(selectedEditPad.padIndex, vol)
                                },
                                onSensitivityChange = { sens ->
                                    viewModel.updatePadSensitivity(selectedEditPad.padIndex, sens)
                                },
                                onOpenSoundPicker = { viewModel.openSheet(ActiveSheet.SOUND_LIBRARY) },
                                onCycleColor = {
                                    viewModel.updateSelectedPadColor(selectedEditPad.colorIndex + 1)
                                },
                                onUpdateLabel = viewModel::updateSelectedPadLabel,
                                onOpenMidi = { viewModel.openSheet(ActiveSheet.USB_MIDI) }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        DrumPadGrid(
                            pads = uiState.currentPatch.pads,
                            padStrikeStates = padStrikeStates,
                            allSounds = uiState.allSounds,
                            isPadEditMode = uiState.settings.isPadEditMode,
                            selectedEditPadIndex = uiState.selectedEditPadIndex,
                            hapticEnabled = uiState.settings.hapticEnabled,
                            onPadHit = viewModel::onPadHit,
                            onAssignSoundForPad = viewModel::openSoundPickerForPad
                        )
                    }

                    val effectiveMetroBeats = if (uiState.settings.metronomeBeatsPerBar > 0) {
                        uiState.settings.metronomeBeatsPerBar
                    } else {
                        uiState.activeTaal.beatsCount.coerceAtLeast(1)
                    }
                    PortraitControlDeck(
                        activeTaal = uiState.activeTaal,
                        isTaalPlaying = uiState.isTaalPlaying,
                        currentTaalStep = uiState.currentTaalStep,
                        isMetronomePlaying = uiState.isMetronomePlaying,
                        currentMetronomeBeat = uiState.currentMetronomeBeat,
                        metronomeVolume = uiState.settings.metronomeVolume,
                        metronomeBeatsCount = effectiveMetroBeats,
                        bpm = uiState.settings.bpm,
                        masterVolume = uiState.settings.masterVolume,
                        isRecording = uiState.isRecording,
                        recordingElapsedMs = uiState.recordingElapsedMs,
                        isPlayingRecording = uiState.playingRecordingPath != null,
                        recordingsCount = uiState.recordings.size,
                        onToggleTaalPlay = viewModel::toggleTaalPlayStop,
                        onToggleMetronome = viewModel::toggleMetronome,
                        onMetronomeVolumeChange = viewModel::setMetronomeVolume,
                        onAdjustBpm = viewModel::adjustBpm,
                        onOpenTaalMixer = { viewModel.openSheet(ActiveSheet.TAAL_MIXER) },
                        onToggleRecord = viewModel::toggleRecording,
                        onPlayOrStopLatest = viewModel::playOrStopLatestRecording,
                        onOpenRecordings = { viewModel.openSheet(ActiveSheet.RECORDINGS) },
                        onMasterVolumeChange = viewModel::setMasterVolume,
                        onOpenSoundLibrary = { viewModel.openSheet(ActiveSheet.SOUND_LIBRARY) }
                    )
                }
            }
        }
    }

    // Active Sheets & Dialogs
    when (uiState.activeSheet) {
        ActiveSheet.PATCH_BROWSER -> {
            PatchBrowserSheet(
                patches = uiState.allPatches,
                currentSlot = uiState.currentPatch.slotNumber,
                isPatchLocked = uiState.settings.isPatchLocked,
                onSelectPatch = viewModel::selectPatch,
                onDismiss = viewModel::closeSheet
            )
        }

        ActiveSheet.SOUND_LIBRARY -> {
            SoundLibrarySheet(
                pads = uiState.currentPatch.pads,
                selectedPadIndex = uiState.selectedEditPadIndex,
                allSounds = uiState.allSounds,
                isImportingAudio = uiState.isImportingAudio,
                onSelectTargetPad = viewModel::selectPadForEdit,
                onPreviewSound = viewModel::previewSound,
                onAssignSound = viewModel::assignSoundToSelectedPad,
                onImportAudioClick = {
                    importAudioLauncher.launch(
                        arrayOf("audio/mpeg", "audio/wav", "audio/x-wav", "audio/*")
                    )
                },
                onDeleteImportedSound = viewModel::deleteImportedSound,
                onDismiss = viewModel::closeSheet
            )
        }

        ActiveSheet.RECORDINGS -> {
            RecordingsSheet(
                recordings = uiState.recordings,
                playingRecordingPath = uiState.playingRecordingPath,
                playbackProgressMs = uiState.playbackProgressMs,
                playbackDurationMs = uiState.playbackDurationMs,
                onPlayOrStop = viewModel::playOrStopRecording,
                onExportWav = viewModel::prepareExportRecording,
                onDelete = viewModel::deleteRecording,
                onDismiss = viewModel::closeSheet
            )
        }

        ActiveSheet.TAAL_MIXER -> {
            TaalAndMixerSheet(
                settings = uiState.settings,
                activeTaal = uiState.activeTaal,
                isTaalPlaying = uiState.isTaalPlaying,
                currentTaalStep = uiState.currentTaalStep,
                isMetronomePlaying = uiState.isMetronomePlaying,
                currentMetronomeBeat = uiState.currentMetronomeBeat,
                pads = uiState.currentPatch.pads,
                onSelectTaal = viewModel::selectTaal,
                onToggleTaalPlay = viewModel::toggleTaalPlayStop,
                onToggleMetronome = viewModel::toggleMetronome,
                onMetronomeVolumeChange = viewModel::setMetronomeVolume,
                onSetMetronomeBeatsPerBar = viewModel::setMetronomeBeatsPerBar,
                onToggleMetronomeAccent = viewModel::toggleMetronomeAccent,
                onSetBpm = viewModel::setBpm,
                onTapTempo = viewModel::tapTempo,
                onMasterVolumeChange = viewModel::setMasterVolume,
                onTaalVolumeChange = viewModel::setTaalVolume,
                onPadVolumeChange = viewModel::updatePadVolume,
                onToggleHaptic = viewModel::toggleHaptic,
                onToggleKeepScreenOn = viewModel::toggleKeepScreenOn,
                onToggleRecordTaal = viewModel::toggleRecordTaalWithPads,
                onDismiss = viewModel::closeSheet
            )
        }

        ActiveSheet.RENAME_PATCH -> {
            SavePatchDialog(
                currentPatch = uiState.currentPatch,
                onSave = { newName, slot -> viewModel.renameAndSavePatch(newName, slot) },
                onDismiss = viewModel::closeSheet
            )
        }

        ActiveSheet.USB_MIDI -> {
            UsbMidiSheet(
                midiState = uiState.midiState,
                settings = uiState.settings,
                pads = uiState.currentPatch.pads,
                onRefreshDevices = viewModel::refreshMidiDevices,
                onConnectDevice = viewModel::connectMidiDevice,
                onDisconnectDevice = viewModel::disconnectMidiDevice,
                onToggleMidiEnabled = viewModel::toggleMidiEnabled,
                onSelectChannel = viewModel::setMidiChannel,
                onToggleLocalSound = viewModel::toggleMidiLocalSound,
                onToggleProgramChange = viewModel::toggleMidiProgramChange,
                onToggleFixedVelocity = viewModel::toggleMidiFixedVelocity,
                onUpdatePadMidiNote = viewModel::updatePadMidiNote,
                onSendTestNote = viewModel::sendMidiTestNote,
                onSendPanic = viewModel::sendMidiPanic,
                onDismiss = viewModel::closeSheet
            )
        }

        ActiveSheet.NONE -> Unit
    }
}
