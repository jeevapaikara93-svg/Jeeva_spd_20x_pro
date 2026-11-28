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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.PadConfig
import com.example.model.TaalCatalog
import com.example.model.TaalPattern
import com.example.model.UserSettings
import com.example.ui.theme.BezelGunmetal
import com.example.ui.theme.ChassisObsidian
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HardwareBorder
import com.example.ui.theme.LcdDeepScreen
import com.example.ui.theme.LcdPhosphorCyan
import com.example.ui.theme.PadLedColors
import com.example.ui.theme.PanelSlate
import com.example.ui.theme.RolandAmber
import com.example.ui.theme.TaalEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaalAndMixerSheet(
    settings: UserSettings,
    activeTaal: TaalPattern,
    isTaalPlaying: Boolean,
    currentTaalStep: Int,
    isMetronomePlaying: Boolean,
    currentMetronomeBeat: Int,
    pads: List<PadConfig>,
    onSelectTaal: (String) -> Unit,
    onToggleTaalPlay: () -> Unit,
    onToggleMetronome: () -> Unit,
    onMetronomeVolumeChange: (Float) -> Unit,
    onSetMetronomeBeatsPerBar: (Int) -> Unit,
    onToggleMetronomeAccent: () -> Unit,
    onSetBpm: (Int) -> Unit,
    onTapTempo: () -> Unit,
    onMasterVolumeChange: (Float) -> Unit,
    onTaalVolumeChange: (Float) -> Unit,
    onPadVolumeChange: (Int, Float) -> Unit,
    onToggleHaptic: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onToggleRecordTaal: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PanelSlate,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "TAAL, MIXER & SETTINGS",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "All volumes, Taal tempo & settings auto-save",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Taal and Mixer")
                }
            }

            Spacer(Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                // --- Section 1: BPM & Taal Transport ---
                item {
                    Surface(
                        color = LcdDeepScreen,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, TaalEmerald.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "ACTIVE TAAL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TaalEmerald
                                    )
                                    Text(
                                        text = "${activeTaal.name} (${activeTaal.beatsCount} Matras)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = LcdPhosphorCyan
                                    )
                                }
                                Button(
                                    onClick = onToggleTaalPlay,
                                    modifier = Modifier.height(48.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isTaalPlaying) TaalEmerald else BezelGunmetal,
                                        contentColor = if (isTaalPlaying) ChassisObsidian else TaalEmerald
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (isTaalPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = null
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (isTaalPlaying) "STOP" else "PLAY TAAL",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }

                            // Bol Strip with live step highlight
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                activeTaal.steps.take(16).forEachIndexed { idx, step ->
                                    val isCur = idx == currentTaalStep
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                when {
                                                    isCur && step.isSam -> RolandAmber
                                                    isCur -> TaalEmerald
                                                    step.isSam -> RolandAmber.copy(alpha = 0.2f)
                                                    else -> BezelGunmetal
                                                }
                                            )
                                            .padding(vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = step.bol,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isCur) ChassisObsidian else TextPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            // BPM 60..250 Controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { onSetBpm(settings.bpm - 1) },
                                    modifier = Modifier.size(48.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "BPM -1")
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "${settings.bpm} BPM",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = LcdPhosphorCyan
                                    )
                                    Slider(
                                        value = settings.bpm.toFloat(),
                                        onValueChange = { onSetBpm(it.toInt()) },
                                        valueRange = 60f..250f,
                                        modifier = Modifier.testTag("bpm_slider"),
                                        colors = SliderDefaults.colors(
                                            thumbColor = TaalEmerald,
                                            activeTrackColor = TaalEmerald
                                        )
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onSetBpm(settings.bpm + 1) },
                                    modifier = Modifier.size(48.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "BPM +1")
                                }
                                FilledTonalButton(
                                    onClick = onTapTempo,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("tap_tempo_button"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TouchApp,
                                        contentDescription = "Tap Tempo",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("TAP", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                // --- Section 1B: Built-in Metronome & Tempo Sync ---
                item {
                    val effectiveBeats = if (settings.metronomeBeatsPerBar > 0) {
                        settings.metronomeBeatsPerBar
                    } else {
                        activeTaal.beatsCount.coerceAtLeast(1)
                    }
                    Surface(
                        color = BezelGunmetal,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isMetronomePlaying) ElectricCyan.copy(alpha = 0.7f) else HardwareBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "PRACTICE METRONOME",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan
                                    )
                                    Text(
                                        text = "SYNCED TO ${settings.bpm} BPM • $effectiveBeats BEATS/BAR",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                }
                                Button(
                                    onClick = onToggleMetronome,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("sheet_metronome_toggle"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isMetronomePlaying) ElectricCyan else ChassisObsidian,
                                        contentColor = if (isMetronomePlaying) ChassisObsidian else ElectricCyan
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (isMetronomePlaying) Icons.Rounded.Stop else Icons.Rounded.AvTimer,
                                        contentDescription = null
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (isMetronomePlaying) "STOP" else "START",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }

                            // Live Beat LED Bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (i in 0 until effectiveBeats.coerceAtMost(16)) {
                                    val isCur = isMetronomePlaying && i == currentMetronomeBeat
                                    val isDownbeat = i == 0 && settings.metronomeAccentDownbeat
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                when {
                                                    isCur && isDownbeat -> RolandAmber
                                                    isCur -> ElectricCyan
                                                    isDownbeat -> RolandAmber.copy(alpha = 0.22f)
                                                    else -> ChassisObsidian
                                                }
                                            )
                                            .padding(vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${i + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isCur) ChassisObsidian else TextPrimary
                                        )
                                    }
                                }
                            }

                            MixerSliderRow(
                                label = "METRONOME VOLUME",
                                value = settings.metronomeVolume,
                                accent = ElectricCyan,
                                sliderModifier = Modifier.testTag("sheet_metronome_volume_slider"),
                                onValueChange = onMetronomeVolumeChange
                            )

                            // Beats / Bar Selector (0 = Sync to active Taal matras)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "TIME SIGNATURE / BAR LENGTH",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                val meterOptions = listOf(
                                    0 to "Sync Taal (${activeTaal.beatsCount})",
                                    3 to "3/4",
                                    4 to "4/4",
                                    5 to "5/4",
                                    6 to "6/8",
                                    7 to "7/8",
                                    8 to "8/8"
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    meterOptions.forEach { (beats, label) ->
                                        val selected = settings.metronomeBeatsPerBar == beats
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onSetMetronomeBeatsPerBar(beats) },
                                            label = {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                                                selectedLabelColor = ElectricCyan
                                            )
                                        )
                                    }
                                }
                            }

                            SettingSwitchRow(
                                title = "Accent Beat 1 (Sam)",
                                subtitle = "Higher wood-block click on the downbeat of every bar",
                                checked = settings.metronomeAccentDownbeat,
                                onCheckedChange = { onToggleMetronomeAccent() }
                            )
                        }
                    }
                }

                // --- Section 2: Indian Taal Pattern Selector ---
                item {
                    Text(
                        text = "INDIAN TAAL PATTERNS",
                        style = MaterialTheme.typography.labelLarge,
                        color = RolandAmber
                    )
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TaalCatalog.patterns.forEach { pattern ->
                            val selected = pattern.id == activeTaal.id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectTaal(pattern.id) },
                                color = if (selected) TaalEmerald.copy(alpha = 0.14f) else BezelGunmetal,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) TaalEmerald else HardwareBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pattern.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "${pattern.subtitle} • ${pattern.steps.take(8).joinToString(" ") { it.bol }}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected Taal",
                                            tint = TaalEmerald
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // --- Section 3: Master, Taal & 8-Pad Mixer ---
                item {
                    HorizontalDivider(color = HardwareBorder)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "MASTER & 8-PAD MIXER",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricCyan
                    )
                    Spacer(Modifier.height(8.dp))

                    MixerSliderRow(
                        label = "MASTER VOLUME",
                        value = settings.masterVolume,
                        accent = RolandAmber,
                        onValueChange = onMasterVolumeChange
                    )
                    MixerSliderRow(
                        label = "TAAL VOLUME",
                        value = settings.taalVolume,
                        accent = TaalEmerald,
                        onValueChange = onTaalVolumeChange
                    )

                    Spacer(Modifier.height(6.dp))

                    pads.forEach { pad ->
                        val color = PadLedColors[pad.colorIndex.mod(PadLedColors.size)]
                        MixerSliderRow(
                            label = "PAD ${pad.padIndex + 1} (${pad.customLabel})",
                            value = pad.volume,
                            accent = color,
                            onValueChange = { vol -> onPadVolumeChange(pad.padIndex, vol) }
                        )
                    }
                }

                // --- Section 4: Persisted User Settings ---
                item {
                    HorizontalDivider(color = HardwareBorder)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "INSTRUMENT SETTINGS",
                        style = MaterialTheme.typography.labelLarge,
                        color = RolandAmber
                    )
                    Spacer(Modifier.height(6.dp))

                    SettingSwitchRow(
                        title = "Haptic Pad Feedback",
                        subtitle = "Tactile vibration pulse on pad strikes",
                        checked = settings.hapticEnabled,
                        onCheckedChange = { onToggleHaptic() }
                    )
                    SettingSwitchRow(
                        title = "Keep Screen On",
                        subtitle = "Prevent screen sleep during live performance",
                        checked = settings.keepScreenOn,
                        onCheckedChange = { onToggleKeepScreenOn() }
                    )
                    SettingSwitchRow(
                        title = "Record Taal with Pads",
                        subtitle = "Include active Taal groove in exported WAV recordings",
                        checked = settings.recordTaalWithPads,
                        onCheckedChange = { onToggleRecordTaal() }
                    )
                }
            }
        }
    }
}

@Composable
private fun MixerSliderRow(
    label: String,
    value: Float,
    accent: androidx.compose.ui.graphics.Color,
    sliderModifier: Modifier = Modifier,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
            }
            Text(
                text = "${(value * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = accent
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            modifier = sliderModifier,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = BezelGunmetal
            )
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
