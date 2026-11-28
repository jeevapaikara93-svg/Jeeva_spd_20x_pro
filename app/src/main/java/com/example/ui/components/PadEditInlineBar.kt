package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.midi.UsbMidiController
import com.example.model.PadConfig
import com.example.ui.theme.BezelGunmetal
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.PadLedColors
import com.example.ui.theme.PanelSlate
import com.example.ui.theme.RolandAmber
import com.example.ui.theme.TaalEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PadEditInlineBar(
    selectedPad: PadConfig,
    onVolumeChange: (Float) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onOpenSoundPicker: () -> Unit,
    onCycleColor: () -> Unit,
    onUpdateLabel: (String) -> Unit,
    onOpenMidi: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLabelDialog by remember { mutableStateOf(false) }
    val ledColor = PadLedColors[selectedPad.colorIndex.mod(PadLedColors.size)]

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = PanelSlate,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(ledColor)
                        )
                        Text(
                            text = "PAD ${selectedPad.padIndex + 1}: ${selectedPad.customLabel}",
                            style = MaterialTheme.typography.titleSmall,
                            color = ElectricCyan
                        )
                    }
                    Text(
                        text = "MIDI Note ${selectedPad.midiNote} (${UsbMidiController.midiNoteName(selectedPad.midiNote)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = TaalEmerald,
                        modifier = Modifier.clickable(onClick = onOpenMidi)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(
                        onClick = onCycleColor,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("pad_color_button"),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = "Cycle Pad LED Color",
                            tint = ledColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    FilledTonalButton(
                        onClick = { showLabelDialog = true },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("pad_label_button"),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Rename Pad Label",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Button(
                        onClick = onOpenSoundPicker,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("assign_sound_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LibraryMusic,
                            contentDescription = "Assign Sound or Import MP3/WAV",
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = " SOUND",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Pad Volume & Trigger Sensitivity Sliders side-by-side
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "VOL ${(selectedPad.volume * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Slider(
                        value = selectedPad.volume,
                        onValueChange = onVolumeChange,
                        valueRange = 0f..1f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .testTag("selected_pad_volume_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = ledColor,
                            activeTrackColor = ledColor,
                            inactiveTrackColor = BezelGunmetal
                        )
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SENSITIVITY ${(selectedPad.sensitivity * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = RolandAmber
                    )
                    Slider(
                        value = selectedPad.sensitivity,
                        onValueChange = onSensitivityChange,
                        valueRange = 0.2f..1f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .testTag("selected_pad_sensitivity_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = RolandAmber,
                            activeTrackColor = RolandAmber,
                            inactiveTrackColor = BezelGunmetal
                        )
                    )
                }
            }
        }
    }

    if (showLabelDialog) {
        var text by remember(selectedPad.customLabel) { mutableStateOf(selectedPad.customLabel) }
        AlertDialog(
            onDismissRequest = { showLabelDialog = false },
            title = { Text("Rename Pad ${selectedPad.padIndex + 1} Label", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 12) text = it },
                    label = { Text("Short Pad Label (max 12 chars)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateLabel(text)
                    showLabelDialog = false
                }) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLabelDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
