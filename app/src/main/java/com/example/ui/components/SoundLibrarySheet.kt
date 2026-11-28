package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.PadConfig
import com.example.model.SoundCategory
import com.example.model.SoundDescriptor
import com.example.ui.OctapadViewModel
import com.example.ui.theme.BezelGunmetal
import com.example.ui.theme.ChassisObsidian
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HardwareBorder
import com.example.ui.theme.PadLedColors
import com.example.ui.theme.PanelSlate
import com.example.ui.theme.RecCrimson
import com.example.ui.theme.RolandAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundLibrarySheet(
    pads: List<PadConfig>,
    selectedPadIndex: Int,
    allSounds: List<SoundDescriptor>,
    isImportingAudio: Boolean,
    onSelectTargetPad: (Int) -> Unit,
    onPreviewSound: (SoundDescriptor) -> Unit,
    onAssignSound: (SoundDescriptor) -> Unit,
    onImportAudioClick: () -> Unit,
    onDeleteImportedSound: (SoundDescriptor) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategory by remember { mutableStateOf<SoundCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val activePad = pads.getOrNull(selectedPadIndex)
    val filteredSounds = remember(allSounds, selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        allSounds.filter { sound ->
            val catOk = selectedCategory == null || sound.category == selectedCategory
            val qOk = q.isEmpty() ||
                sound.name.lowercase().contains(q) ||
                sound.shortLabel.lowercase().contains(q)
            catOk && qOk
        }
    }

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
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SOUND LIBRARY & MP3/WAV",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Assigning to PAD ${selectedPadIndex + 1} (${activePad?.customLabel ?: ""})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ElectricCyan
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Sound Library")
                }
            }

            // Target Pad Quick Switcher (PAD 1 .. PAD 8)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(8) { idx ->
                    val padColor = PadLedColors[(pads.getOrNull(idx)?.colorIndex ?: idx) % 8]
                    val isSel = idx == selectedPadIndex
                    FilterChip(
                        selected = isSel,
                        onClick = { onSelectTargetPad(idx) },
                        label = {
                            Text(
                                text = "PAD ${idx + 1}",
                                color = if (isSel) padColor else TextSecondary
                            )
                        }
                    )
                }
            }

            // Import MP3 / WAV Button
            Button(
                onClick = onImportAudioClick,
                enabled = !isImportingAudio,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("import_audio_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RolandAmber,
                    contentColor = ChassisObsidian
                )
            ) {
                if (isImportingAudio) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = ChassisObsidian,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("DECODING AUDIO...", style = MaterialTheme.typography.labelLarge)
                } else {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "IMPORT MP3 / WAV FROM PHONE",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            // Search + Category Filter Chips
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search Tabla, Dholak, Kick, Snare, Imported...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${allSounds.size})") }
                    )
                }
                items(SoundCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.label) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (filteredSounds.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (selectedCategory == SoundCategory.IMPORTED) {
                                    "No imported MP3 or WAV files yet"
                                } else {
                                    "No sounds match your filter"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Use Import MP3 / WAV above to load your own drum hits.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                } else {
                    items(filteredSounds, key = { it.id }) { sound ->
                        val isAssigned = activePad?.soundId == sound.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onAssignSound(sound) },
                            color = BezelGunmetal,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                width = if (isAssigned) 1.5.dp else 1.dp,
                                color = if (isAssigned) ElectricCyan else HardwareBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = { onPreviewSound(sound) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Preview ${sound.name}",
                                        tint = RolandAmber
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 4.dp)
                                ) {
                                    Text(
                                        text = sound.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = if (!sound.isBuiltIn && sound.durationMs > 0) {
                                        "${sound.category.label} • ${OctapadViewModel.formatDuration(sound.durationMs)}"
                                    } else {
                                        sound.category.label
                                    }
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }

                                if (!sound.isBuiltIn) {
                                    IconButton(
                                        onClick = { onDeleteImportedSound(sound) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete imported sound",
                                            tint = RecCrimson
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { onAssignSound(sound) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isAssigned) Icons.Rounded.CheckCircle else Icons.Rounded.AddCircleOutline,
                                        contentDescription = "Assign to Pad ${selectedPadIndex + 1}",
                                        tint = if (isAssigned) ElectricCyan else TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
