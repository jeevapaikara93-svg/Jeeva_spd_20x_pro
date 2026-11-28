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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.midi.MidiControllerState
import com.example.midi.MidiTargetDevice
import com.example.midi.UsbMidiController
import com.example.model.PadConfig
import com.example.model.UserSettings
import com.example.ui.theme.BezelGunmetal
import com.example.ui.theme.ChassisObsidian
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HardwareBorder
import com.example.ui.theme.LcdDeepScreen
import com.example.ui.theme.LcdPhosphorCyan
import com.example.ui.theme.PadLedColors
import com.example.ui.theme.PanelSlate
import com.example.ui.theme.RecCrimson
import com.example.ui.theme.RolandAmber
import com.example.ui.theme.TaalEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsbMidiSheet(
    midiState: MidiControllerState,
    settings: UserSettings,
    pads: List<PadConfig>,
    onRefreshDevices: () -> Unit,
    onConnectDevice: (MidiTargetDevice) -> Unit,
    onDisconnectDevice: () -> Unit,
    onToggleMidiEnabled: () -> Unit,
    onSelectChannel: (Int) -> Unit,
    onToggleLocalSound: () -> Unit,
    onToggleProgramChange: () -> Unit,
    onToggleFixedVelocity: () -> Unit,
    onUpdatePadMidiNote: (Int, Int) -> Unit,
    onSendTestNote: () -> Unit,
    onSendPanic: () -> Unit,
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "USB MIDI CONTROLLER",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = midiState.connectedDeviceName?.let { "Connected: $it" }
                            ?: "Connect USB-MIDI synth/interface or PC/Mac DAW",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (midiState.connectedDeviceName != null) TaalEmerald else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close USB MIDI")
                }
            }

            Spacer(Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                // --- Status & Live TX Monitor ---
                item {
                    Surface(
                        color = LcdDeepScreen,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (midiState.connectedDeviceName != null) TaalEmerald else ElectricCyan.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    !midiState.isMidiSupported -> RecCrimson
                                                    midiState.connectedDeviceName != null -> TaalEmerald
                                                    settings.midiEnabled -> ElectricCyan
                                                    else -> TextSecondary
                                                }
                                            )
                                    )
                                    Text(
                                        text = when {
                                            !midiState.isMidiSupported -> "MIDI UNSUPPORTED ON THIS DEVICE"
                                            midiState.connectedDeviceName != null -> "USB MIDI ACTIVE"
                                            else -> "VIRTUAL MIDI PORT READY"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = LcdPhosphorCyan
                                    )
                                }

                                Text(
                                    text = "CH ${settings.midiChannel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RolandAmber
                                )
                            }

                            Text(
                                text = "TX: ${midiState.lastTxSummary}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )

                            midiState.connectionError?.let { err ->
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RecCrimson
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onSendTestNote,
                                    enabled = settings.midiEnabled && midiState.isMidiSupported,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("midi_test_note_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricCyan,
                                        contentColor = ChassisObsidian
                                    )
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("TEST NOTE", style = MaterialTheme.typography.labelLarge)
                                }
                                FilledTonalButton(
                                    onClick = onSendPanic,
                                    enabled = midiState.isMidiSupported,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("midi_panic_button"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Rounded.StopCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ALL OFF", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                // --- External USB / MIDI Devices ---
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "EXTERNAL USB / MIDI TARGETS",
                            style = MaterialTheme.typography.labelLarge,
                            color = RolandAmber
                        )
                        FilledTonalButton(
                            onClick = onRefreshDevices,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("midi_refresh_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Scan MIDI Devices", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("SCAN", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                if (midiState.availableDevices.isEmpty()) {
                    item {
                        Surface(
                            color = BezelGunmetal,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, HardwareBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Usb, contentDescription = null, tint = ElectricCyan)
                                    Text(
                                        text = "No external USB MIDI target detected",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                }
                                Text(
                                    text = "• Synth / Interface: Connect via USB-OTG cable and tap SCAN.\n• PC / Mac DAW: Connect USB cable, switch Android USB Preferences to \"MIDI\", or select \"Jeeva Audio SPD-20X Pro\" in your MIDI bridge.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(midiState.availableDevices, key = { it.id }) { dev ->
                        val isConnected = midiState.connectedDeviceId == dev.id
                        Surface(
                            color = if (isConnected) TaalEmerald.copy(alpha = 0.14f) else BezelGunmetal,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                width = if (isConnected) 1.5.dp else 1.dp,
                                color = if (isConnected) TaalEmerald else HardwareBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (dev.isUsb) Icons.Rounded.Usb else Icons.Rounded.Cable,
                                        contentDescription = null,
                                        tint = if (isConnected) TaalEmerald else ElectricCyan
                                    )
                                    Column {
                                        Text(
                                            text = dev.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${dev.typeLabel} • ${dev.inputPortCount} In / ${dev.outputPortCount} Out",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                    }
                                }

                                if (isConnected) {
                                    FilledTonalButton(
                                        onClick = onDisconnectDevice,
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("DISCONNECT", style = MaterialTheme.typography.labelLarge)
                                    }
                                } else {
                                    Button(
                                        onClick = { onConnectDevice(dev) },
                                        modifier = Modifier.height(48.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = TaalEmerald,
                                            contentColor = ChassisObsidian
                                        )
                                    ) {
                                        Text("CONNECT", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }

                // --- MIDI Channel & Controller Options ---
                item {
                    HorizontalDivider(color = HardwareBorder)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "MIDI OUTPUT CHANNEL (1–16)",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricCyan
                    )
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(16) { idx ->
                            val ch = idx + 1
                            FilterChip(
                                selected = settings.midiChannel == ch,
                                onClick = { onSelectChannel(ch) },
                                label = {
                                    Text(if (ch == 10) "CH 10 (DRUM)" else "CH $ch")
                                }
                            )
                        }
                    }
                }

                item {
                    MidiSwitchRow(
                        title = "Enable USB MIDI Output",
                        subtitle = "Send MIDI Note On/Off messages when tapping pads",
                        checked = settings.midiEnabled,
                        onCheckedChange = { onToggleMidiEnabled() }
                    )
                    MidiSwitchRow(
                        title = "Local Audio Control",
                        subtitle = "Turn OFF to mute internal sounds and control external DAW/Synth only",
                        checked = settings.midiLocalSoundEnabled,
                        onCheckedChange = { onToggleLocalSound() }
                    )
                    MidiSwitchRow(
                        title = "Send Program Change on Patch Switch",
                        subtitle = "Broadcasts MIDI Program Change (1–128) when changing patches",
                        checked = settings.midiSendProgramChange,
                        onCheckedChange = { onToggleProgramChange() }
                    )
                    MidiSwitchRow(
                        title = "Fixed Velocity (127)",
                        subtitle = "Always output max MIDI velocity 127 regardless of pad level",
                        checked = settings.midiFixedVelocity,
                        onCheckedChange = { onToggleFixedVelocity() }
                    )
                }

                // --- Per-Pad MIDI Note Map ---
                item {
                    HorizontalDivider(color = HardwareBorder)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "8-PAD MIDI NOTE MAP (CURRENT PATCH)",
                        style = MaterialTheme.typography.labelLarge,
                        color = RolandAmber
                    )
                    Spacer(Modifier.height(6.dp))
                }

                items(pads, key = { it.padIndex }) { pad ->
                    val ledColor = PadLedColors[pad.colorIndex.mod(PadLedColors.size)]
                    Surface(
                        color = BezelGunmetal,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, HardwareBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(ledColor)
                                )
                                Column {
                                    Text(
                                        text = "PAD ${pad.padIndex + 1} • ${pad.customLabel}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "MIDI Note ${pad.midiNote} (${UsbMidiController.midiNoteName(pad.midiNote)})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ElectricCyan
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { onUpdatePadMidiNote(pad.padIndex, pad.midiNote - 1) },
                                    modifier = Modifier.size(48.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease MIDI Note")
                                }
                                Text(
                                    text = pad.midiNote.toString(),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = LcdPhosphorCyan,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                FilledTonalButton(
                                    onClick = { onUpdatePadMidiNote(pad.padIndex, pad.midiNote + 1) },
                                    modifier = Modifier.size(48.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Increase MIDI Note")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MidiSwitchRow(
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
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
