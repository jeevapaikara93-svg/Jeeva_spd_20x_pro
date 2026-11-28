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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.PatchData
import com.example.ui.theme.BezelGunmetal
import com.example.ui.theme.ChassisObsidian
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HardwareBorder
import com.example.ui.theme.LcdAmberText
import com.example.ui.theme.LcdDeepScreen
import com.example.ui.theme.LcdPhosphorCyan
import com.example.ui.theme.LockGold
import com.example.ui.theme.PanelSlate
import com.example.ui.theme.RolandAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatchBrowserSheet(
    patches: List<PatchData>,
    currentSlot: Int,
    isPatchLocked: Boolean,
    onSelectPatch: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var selectedBank by remember { mutableIntStateOf(((currentSlot - 1) / 100).coerceIn(0, 4)) }
    var customOnly by remember { mutableStateOf(false) }

    val banks = listOf(
        0 to "001–100",
        1 to "101–200",
        2 to "201–300",
        3 to "301–400",
        4 to "401–500"
    )

    val filteredPatches = remember(patches, searchQuery, selectedBank, customOnly) {
        val q = searchQuery.trim().lowercase()
        patches.filter { p ->
            val matchesCustom = !customOnly || p.isCustomized
            val matchesSearch = if (q.isEmpty()) {
                val start = selectedBank * 100 + 1
                val end = start + 99
                p.slotNumber in start..end
            } else {
                p.name.lowercase().contains(q) ||
                    p.slotNumber.toString().padStart(3, '0').contains(q) ||
                    p.category.lowercase().contains(q)
            }
            matchesCustom && matchesSearch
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
                .fillMaxHeight(0.86f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "500 PATCH BANK",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = if (isPatchLocked) "Patch Lock ON — unlock to switch" else "Tap any slot to load immediately",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isPatchLocked) LockGold else TextSecondary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Patch Browser")
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("patch_search_input"),
                placeholder = { Text("Search patch # (001-500) or kit name...") },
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

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                item {
                    FilterChip(
                        selected = customOnly,
                        onClick = { customOnly = !customOnly },
                        label = { Text("Custom") }
                    )
                }
                if (searchQuery.isBlank()) {
                    items(banks) { (idx, label) ->
                        FilterChip(
                            selected = selectedBank == idx,
                            onClick = { selectedBank = idx },
                            label = { Text(label) }
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filteredPatches, key = { it.slotNumber }) { patch ->
                    val isCurrent = patch.slotNumber == currentSlot
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectPatch(patch.slotNumber) },
                        color = if (isCurrent) LcdDeepScreen else BezelGunmetal,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (isCurrent) 1.5.dp else 1.dp,
                            color = if (isCurrent) LcdPhosphorCyan else HardwareBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(ChassisObsidian)
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = patch.slotNumber.toString().padStart(3, '0'),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isCurrent) LcdPhosphorCyan else LcdAmberText
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = patch.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = patch.category,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (patch.isCustomized) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(RolandAmber.copy(alpha = 0.2f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "CUSTOM",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RolandAmber
                                        )
                                    }
                                }
                                if (isCurrent) {
                                    Icon(
                                        imageVector = if (isPatchLocked) Icons.Rounded.Lock else Icons.Rounded.Check,
                                        contentDescription = "Active Patch",
                                        tint = if (isPatchLocked) LockGold else ElectricCyan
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

@Composable
fun SavePatchDialog(
    currentPatch: PatchData,
    onSave: (name: String, targetSlot: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var nameText by remember(currentPatch.slotNumber) { mutableStateOf(currentPatch.name) }
    var slotText by remember(currentPatch.slotNumber) {
        mutableStateOf(currentPatch.slotNumber.toString())
    }
    val parsedSlot = slotText.toIntOrNull()?.coerceIn(1, 500)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PanelSlate,
        title = {
            Text(
                text = "Save Custom Patch",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Save the current 8 pad sounds & volumes to any slot (1–500).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = nameText,
                    onValueChange = { if (it.length <= 26) nameText = it },
                    label = { Text("Patch Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_patch_name_input")
                )
                OutlinedTextField(
                    value = slotText,
                    onValueChange = { input ->
                        if (input.length <= 3 && input.all { it.isDigit() }) {
                            slotText = input
                        }
                    },
                    label = { Text("Target Slot (1–500)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = parsedSlot == null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_patch_slot_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val slot = parsedSlot ?: currentPatch.slotNumber
                    onSave(nameText, slot)
                },
                enabled = parsedSlot != null && nameText.isNotBlank(),
                modifier = Modifier.testTag("confirm_save_patch_button")
            ) {
                Text("Save Patch")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
