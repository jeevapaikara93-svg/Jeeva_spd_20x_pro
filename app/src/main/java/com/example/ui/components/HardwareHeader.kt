package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PatchData
import com.example.ui.theme.BezelGunmetal
import com.example.ui.theme.ChassisObsidian
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HardwareBorder
import com.example.ui.theme.LcdAmberText
import com.example.ui.theme.LcdDeepScreen
import com.example.ui.theme.LcdMutedText
import com.example.ui.theme.LcdPhosphorCyan
import com.example.ui.theme.LockGold
import com.example.ui.theme.PanelSlate
import com.example.ui.theme.RolandAmber
import com.example.ui.theme.TaalEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HardwareHeader(
    currentPatch: PatchData,
    isPatchLocked: Boolean,
    isPadEditMode: Boolean,
    isMidiConnected: Boolean,
    isMidiEnabled: Boolean,
    isCompactLandscape: Boolean,
    onPrevPatch: () -> Unit,
    onNextPatch: () -> Unit,
    onOpenPatchBrowser: () -> Unit,
    onTogglePatchLock: () -> Unit,
    onTogglePadEdit: () -> Unit,
    onOpenSavePatch: () -> Unit,
    onOpenMidi: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = PanelSlate,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, HardwareBorder)
    ) {
        if (isCompactLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BrandBadge(compact = true)
                PatchNavButton(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Previous Patch",
                    enabled = !isPatchLocked,
                    onClick = onPrevPatch,
                    modifier = Modifier.testTag("prev_patch_button")
                )
                PatchLcdDisplay(
                    currentPatch = currentPatch,
                    isPatchLocked = isPatchLocked,
                    isPadEditMode = isPadEditMode,
                    onClick = onOpenPatchBrowser,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("patch_lcd_display")
                )
                PatchNavButton(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Next Patch",
                    enabled = !isPatchLocked,
                    onClick = onNextPatch,
                    modifier = Modifier.testTag("next_patch_button")
                )
                HardwareModeButton(
                    label = "MIDI",
                    icon = Icons.Rounded.Usb,
                    active = isMidiConnected || isMidiEnabled,
                    activeColor = if (isMidiConnected) TaalEmerald else ElectricCyan,
                    compact = true,
                    onClick = onOpenMidi,
                    modifier = Modifier.testTag("usb_midi_button")
                )
                HardwareModeButton(
                    label = "LOCK",
                    icon = if (isPatchLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    active = isPatchLocked,
                    activeColor = LockGold,
                    compact = true,
                    onClick = onTogglePatchLock,
                    modifier = Modifier.testTag("patch_lock_button")
                )
                HardwareModeButton(
                    label = "EDIT",
                    icon = Icons.Rounded.Tune,
                    active = isPadEditMode,
                    activeColor = ElectricCyan,
                    compact = true,
                    onClick = onTogglePadEdit,
                    modifier = Modifier.testTag("pad_edit_button")
                )
                HardwareModeButton(
                    label = "SAVE",
                    icon = Icons.Rounded.Save,
                    active = false,
                    activeColor = RolandAmber,
                    compact = true,
                    onClick = onOpenSavePatch,
                    modifier = Modifier.testTag("save_patch_button")
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Top Row: Instrument nameplate + Mode buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BrandBadge(compact = true)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HardwareModeButton(
                            label = "MIDI",
                            icon = Icons.Rounded.Usb,
                            active = isMidiConnected || isMidiEnabled,
                            activeColor = if (isMidiConnected) TaalEmerald else ElectricCyan,
                            compact = true,
                            onClick = onOpenMidi,
                            modifier = Modifier.testTag("usb_midi_button")
                        )
                        HardwareModeButton(
                            label = "LOCK",
                            icon = if (isPatchLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            active = isPatchLocked,
                            activeColor = LockGold,
                            compact = true,
                            onClick = onTogglePatchLock,
                            modifier = Modifier.testTag("patch_lock_button")
                        )
                        HardwareModeButton(
                            label = "EDIT",
                            icon = Icons.Rounded.Tune,
                            active = isPadEditMode,
                            activeColor = ElectricCyan,
                            compact = true,
                            onClick = onTogglePadEdit,
                            modifier = Modifier.testTag("pad_edit_button")
                        )
                        HardwareModeButton(
                            label = "SAVE",
                            icon = Icons.Rounded.Save,
                            active = false,
                            activeColor = RolandAmber,
                            compact = true,
                            onClick = onOpenSavePatch,
                            modifier = Modifier.testTag("save_patch_button")
                        )
                    }
                }

                // Second Row: Prev + Backlit LCD Patch Display + Next
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PatchNavButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous Patch",
                        enabled = !isPatchLocked,
                        onClick = onPrevPatch,
                        modifier = Modifier.testTag("prev_patch_button")
                    )
                    PatchLcdDisplay(
                        currentPatch = currentPatch,
                        isPatchLocked = isPatchLocked,
                        isPadEditMode = isPadEditMode,
                        onClick = onOpenPatchBrowser,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("patch_lcd_display")
                    )
                    PatchNavButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next Patch",
                        enabled = !isPatchLocked,
                        onClick = onNextPatch,
                        modifier = Modifier.testTag("next_patch_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandBadge(compact: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(RolandAmber)
        )
        Column {
            Text(
                text = "JEEVA",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp
                ),
                color = RolandAmber
            )
            Text(
                text = if (compact) "SPD-20X" else "SPD-20X PRO",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                ),
                color = TextPrimary
            )
        }
    }
}

@Composable
private fun PatchNavButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.size(48.dp),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = BezelGunmetal,
            contentColor = if (enabled) TextPrimary else TextSecondary.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, HardwareBorder)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
private fun PatchLcdDisplay(
    currentPatch: PatchData,
    isPatchLocked: Boolean,
    isPadEditMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val slotStr = currentPatch.slotNumber.toString().padStart(3, '0')
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF051115), LcdDeepScreen, Color(0xFF091E24))
                )
            )
            .border(
                width = 1.dp,
                color = if (isPatchLocked) LockGold.copy(alpha = 0.65f) else LcdPhosphorCyan.copy(alpha = 0.4f),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp)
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
                    Text(
                        text = "P-$slotStr / 500",
                        style = MaterialTheme.typography.labelMedium,
                        color = LcdAmberText
                    )
                    Text(
                        text = currentPatch.category.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = LcdMutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = currentPatch.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = LcdPhosphorCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isPatchLocked) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked",
                        tint = LockGold,
                        modifier = Modifier.size(16.dp)
                    )
                }
                if (isPadEditMode) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(ElectricCyan.copy(alpha = 0.2f))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "EDIT",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HardwareModeButton(
    label: String,
    icon: ImageVector,
    active: Boolean,
    activeColor: Color,
    compact: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (active) activeColor.copy(alpha = 0.18f) else BezelGunmetal,
        border = BorderStroke(
            width = if (active) 1.5.dp else 1.dp,
            color = if (active) activeColor else HardwareBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 7.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (active) activeColor else ChassisObsidian)
            )
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) activeColor else TextSecondary,
                modifier = Modifier.size(if (compact) 14.dp else 16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = if (compact) 11.sp else 12.sp
                ),
                color = if (active) activeColor else TextSecondary
            )
        }
    }
}
