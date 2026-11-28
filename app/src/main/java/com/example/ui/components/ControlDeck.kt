package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.TaalPattern
import com.example.ui.OctapadViewModel
import com.example.ui.theme.BezelGunmetal
import com.example.ui.theme.ChassisObsidian
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HardwareBorder
import com.example.ui.theme.LcdDeepScreen
import com.example.ui.theme.LcdPhosphorCyan
import com.example.ui.theme.PanelSlate
import com.example.ui.theme.RecCrimson
import com.example.ui.theme.RolandAmber
import com.example.ui.theme.TaalEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PortraitControlDeck(
    activeTaal: TaalPattern,
    isTaalPlaying: Boolean,
    currentTaalStep: Int,
    isMetronomePlaying: Boolean,
    currentMetronomeBeat: Int,
    metronomeVolume: Float,
    metronomeBeatsCount: Int,
    bpm: Int,
    masterVolume: Float,
    isRecording: Boolean,
    recordingElapsedMs: Long,
    isPlayingRecording: Boolean,
    recordingsCount: Int,
    onToggleTaalPlay: () -> Unit,
    onToggleMetronome: () -> Unit,
    onMetronomeVolumeChange: (Float) -> Unit,
    onAdjustBpm: (Int) -> Unit,
    onOpenTaalMixer: () -> Unit,
    onToggleRecord: () -> Unit,
    onPlayOrStopLatest: () -> Unit,
    onOpenRecordings: () -> Unit,
    onMasterVolumeChange: (Float) -> Unit,
    onOpenSoundLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = PanelSlate,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, HardwareBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Row 1: Indian Taal Engine + BPM + Play/Stop
            TaalTransportRow(
                activeTaal = activeTaal,
                isTaalPlaying = isTaalPlaying,
                currentTaalStep = currentTaalStep,
                bpm = bpm,
                onToggleTaalPlay = onToggleTaalPlay,
                onAdjustBpm = onAdjustBpm,
                onOpenTaalMixer = onOpenTaalMixer
            )

            // Row 2: Recording + Playback + Export/Sounds/Mixer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RecButton(
                    isRecording = isRecording,
                    elapsedMs = recordingElapsedMs,
                    onClick = onToggleRecord,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("record_button")
                )
                PlayRecordingButton(
                    isPlaying = isPlayingRecording,
                    onClick = onPlayOrStopLatest,
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("play_recording_button")
                )
                DeckToolButton(
                    icon = Icons.Rounded.FolderOpen,
                    label = if (recordingsCount > 0) "WAV ($recordingsCount)" else "WAV",
                    tint = RolandAmber,
                    onClick = onOpenRecordings,
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("recordings_sheet_button")
                )
                DeckToolButton(
                    icon = Icons.Rounded.LibraryMusic,
                    label = "SOUNDS",
                    tint = ElectricCyan,
                    onClick = onOpenSoundLibrary,
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("sounds_sheet_button")
                )
            }

            // Row 3: Metronome Toggle + Master Volume Fader + Mixer shortcut
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MetronomeQuickButton(
                    isPlaying = isMetronomePlaying,
                    currentBeat = currentMetronomeBeat,
                    onClick = onToggleMetronome,
                    modifier = Modifier.testTag("metronome_toggle_button")
                )
                Icon(
                    imageVector = Icons.Rounded.VolumeUp,
                    contentDescription = "Master Volume",
                    tint = RolandAmber,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${(masterVolume * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Slider(
                    value = masterVolume,
                    onValueChange = onMasterVolumeChange,
                    valueRange = 0f..1f,
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .testTag("master_volume_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = RolandAmber,
                        activeTrackColor = RolandAmber,
                        inactiveTrackColor = BezelGunmetal
                    )
                )
                Surface(
                    onClick = onOpenTaalMixer,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("mixer_sheet_button"),
                    shape = RoundedCornerShape(10.dp),
                    color = BezelGunmetal,
                    border = BorderStroke(1.dp, HardwareBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Equalizer,
                            contentDescription = "Mixer and Settings",
                            tint = TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "MIXER",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LandscapeSideControlDeck(
    activeTaal: TaalPattern,
    isTaalPlaying: Boolean,
    currentTaalStep: Int,
    isMetronomePlaying: Boolean,
    currentMetronomeBeat: Int,
    metronomeVolume: Float,
    metronomeBeatsCount: Int,
    bpm: Int,
    masterVolume: Float,
    isRecording: Boolean,
    recordingElapsedMs: Long,
    isPlayingRecording: Boolean,
    recordingsCount: Int,
    onToggleTaalPlay: () -> Unit,
    onToggleMetronome: () -> Unit,
    onMetronomeVolumeChange: (Float) -> Unit,
    onAdjustBpm: (Int) -> Unit,
    onOpenTaalMixer: () -> Unit,
    onToggleRecord: () -> Unit,
    onPlayOrStopLatest: () -> Unit,
    onOpenRecordings: () -> Unit,
    onMasterVolumeChange: (Float) -> Unit,
    onOpenSoundLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .width(248.dp)
            .fillMaxHeight(),
        color = PanelSlate,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, HardwareBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Taal Card
            Surface(
                color = BezelGunmetal,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, HardwareBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onOpenTaalMixer)
                        ) {
                            Text(
                                text = "INDIAN TAAL",
                                style = MaterialTheme.typography.labelSmall,
                                color = TaalEmerald
                            )
                            Text(
                                text = activeTaal.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TaalPlayButton(
                            isPlaying = isTaalPlaying,
                            onClick = onToggleTaalPlay,
                            modifier = Modifier.testTag("taal_play_button")
                        )
                    }

                    TaalBeatLedStrip(
                        pattern = activeTaal,
                        currentStep = currentTaalStep
                    )

                    BpmControlCluster(
                        bpm = bpm,
                        onAdjustBpm = onAdjustBpm,
                        onOpenTaalMixer = onOpenTaalMixer,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Metronome Practice Card (tempo-synced to BPM)
            Surface(
                color = BezelGunmetal,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isMetronomePlaying) ElectricCyan.copy(alpha = 0.65f) else HardwareBorder
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onOpenTaalMixer)
                        ) {
                            Text(
                                text = "METRONOME",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                            Text(
                                text = "${bpm} BPM · ${metronomeBeatsCount}/BAR",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        MetronomeQuickButton(
                            isPlaying = isMetronomePlaying,
                            currentBeat = currentMetronomeBeat,
                            onClick = onToggleMetronome,
                            modifier = Modifier.testTag("metronome_toggle_button")
                        )
                    }

                    MetronomeBeatDotStrip(
                        beatsCount = metronomeBeatsCount,
                        currentBeat = currentMetronomeBeat,
                        isPlaying = isMetronomePlaying
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "VOL ${(metronomeVolume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Slider(
                            value = metronomeVolume,
                            onValueChange = onMetronomeVolumeChange,
                            valueRange = 0f..1f,
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp)
                                .testTag("metronome_volume_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = ElectricCyan,
                                activeTrackColor = ElectricCyan,
                                inactiveTrackColor = ChassisObsidian
                            )
                        )
                    }
                }
            }

            // Recorder Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RecButton(
                    isRecording = isRecording,
                    elapsedMs = recordingElapsedMs,
                    onClick = onToggleRecord,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("record_button")
                )
                PlayRecordingButton(
                    isPlaying = isPlayingRecording,
                    onClick = onPlayOrStopLatest,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("play_recording_button")
                )
            }

            // WAV Export / Sounds / Mixer Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DeckToolButton(
                    icon = Icons.Rounded.FolderOpen,
                    label = if (recordingsCount > 0) "WAV ($recordingsCount)" else "WAV",
                    tint = RolandAmber,
                    onClick = onOpenRecordings,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("recordings_sheet_button")
                )
                DeckToolButton(
                    icon = Icons.Rounded.LibraryMusic,
                    label = "SOUNDS",
                    tint = ElectricCyan,
                    onClick = onOpenSoundLibrary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sounds_sheet_button")
                )
            }

            // Master Volume + Mixer
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MASTER VOL",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "${(masterVolume * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = RolandAmber
                    )
                }
                Slider(
                    value = masterVolume,
                    onValueChange = onMasterVolumeChange,
                    valueRange = 0f..1f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .testTag("master_volume_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = RolandAmber,
                        activeTrackColor = RolandAmber,
                        inactiveTrackColor = BezelGunmetal
                    )
                )
            }

            FilledTonalButton(
                onClick = onOpenTaalMixer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("mixer_sheet_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = BezelGunmetal,
                    contentColor = TextPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Equalizer,
                    contentDescription = "Mixer and Settings",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("MIXER & SETTINGS", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun TaalTransportRow(
    activeTaal: TaalPattern,
    isTaalPlaying: Boolean,
    currentTaalStep: Int,
    bpm: Int,
    onToggleTaalPlay: () -> Unit,
    onAdjustBpm: (Int) -> Unit,
    onOpenTaalMixer: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Taal Name + Beat LEDs
        Surface(
            onClick = onOpenTaalMixer,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("taal_selector_button"),
            shape = RoundedCornerShape(10.dp),
            color = LcdDeepScreen,
            border = BorderStroke(1.dp, TaalEmerald.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = activeTaal.name.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = TaalEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${activeTaal.beatsCount}M",
                        style = MaterialTheme.typography.labelSmall,
                        color = LcdPhosphorCyan
                    )
                }
                TaalBeatLedStrip(
                    pattern = activeTaal,
                    currentStep = currentTaalStep
                )
            }
        }

        // BPM - / Value / +
        BpmControlCluster(
            bpm = bpm,
            onAdjustBpm = onAdjustBpm,
            onOpenTaalMixer = onOpenTaalMixer
        )

        // Taal Play / Stop
        TaalPlayButton(
            isPlaying = isTaalPlaying,
            onClick = onToggleTaalPlay,
            modifier = Modifier.testTag("taal_play_button")
        )
    }
}

@Composable
private fun TaalBeatLedStrip(
    pattern: TaalPattern,
    currentStep: Int
) {
    val count = pattern.steps.size.coerceAtMost(16)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until count) {
            val step = pattern.steps[i]
            val active = i == currentStep
            val color = when {
                active && step.isSam -> RolandAmber
                active && step.isKhali -> ElectricCyan
                active -> TaalEmerald
                step.isSam -> RolandAmber.copy(alpha = 0.25f)
                else -> HardwareBorder
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun BpmControlCluster(
    bpm: Int,
    onAdjustBpm: (Int) -> Unit,
    onOpenTaalMixer: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(BezelGunmetal)
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onAdjustBpm(-2) }
                .testTag("bpm_minus_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Remove,
                contentDescription = "Decrease BPM",
                tint = TextPrimary,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(
            modifier = Modifier
                .clickable(onClick = onOpenTaalMixer)
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = bpm.toString(),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = LcdPhosphorCyan
            )
            Text(
                text = "BPM",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }

        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onAdjustBpm(2) }
                .testTag("bpm_plus_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Increase BPM",
                tint = TextPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun TaalPlayButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (isPlaying) TaalEmerald else BezelGunmetal,
        border = BorderStroke(1.dp, if (isPlaying) TaalEmerald else TaalEmerald.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Stop Taal" else "Play Taal",
                tint = if (isPlaying) ChassisObsidian else TaalEmerald,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = if (isPlaying) "STOP" else "TAAL",
                style = MaterialTheme.typography.labelLarge,
                color = if (isPlaying) ChassisObsidian else TaalEmerald
            )
        }
    }
}

@Composable
private fun RecButton(
    isRecording: Boolean,
    elapsedMs: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (isRecording) RecCrimson else BezelGunmetal,
        border = BorderStroke(1.dp, if (isRecording) RecCrimson else RecCrimson.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord,
                contentDescription = if (isRecording) "Stop Recording" else "Start Recording",
                tint = if (isRecording) Color.White else RecCrimson,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (isRecording) OctapadViewModel.formatDuration(elapsedMs) else "REC",
                style = MaterialTheme.typography.labelLarge,
                color = if (isRecording) Color.White else RecCrimson,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PlayRecordingButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (isPlaying) ElectricCyan else BezelGunmetal,
        border = BorderStroke(1.dp, if (isPlaying) ElectricCyan else HardwareBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Stop Playback" else "Play Recording",
                tint = if (isPlaying) ChassisObsidian else TextPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = if (isPlaying) "STOP" else "PLAY",
                style = MaterialTheme.typography.labelLarge,
                color = if (isPlaying) ChassisObsidian else TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MetronomeQuickButton(
    isPlaying: Boolean,
    currentBeat: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotColor = when {
        !isPlaying -> TextSecondary.copy(alpha = 0.45f)
        currentBeat == 0 -> RolandAmber
        currentBeat > 0 -> ElectricCyan
        else -> ElectricCyan.copy(alpha = 0.65f)
    }
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (isPlaying) ElectricCyan.copy(alpha = 0.16f) else BezelGunmetal,
        border = BorderStroke(
            width = 1.dp,
            color = if (isPlaying) ElectricCyan else HardwareBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Icon(
                imageVector = Icons.Rounded.AvTimer,
                contentDescription = if (isPlaying) "Stop Metronome" else "Start Metronome",
                tint = if (isPlaying) ElectricCyan else TextPrimary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "METRO",
                style = MaterialTheme.typography.labelLarge,
                color = if (isPlaying) ElectricCyan else TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MetronomeBeatDotStrip(
    beatsCount: Int,
    currentBeat: Int,
    isPlaying: Boolean
) {
    val count = beatsCount.coerceIn(2, 16)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until count) {
            val active = isPlaying && i == currentBeat
            val color = when {
                active && i == 0 -> RolandAmber
                active -> ElectricCyan
                i == 0 -> RolandAmber.copy(alpha = 0.25f)
                else -> HardwareBorder
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun DeckToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(10.dp),
        color = BezelGunmetal,
        border = BorderStroke(1.dp, HardwareBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
