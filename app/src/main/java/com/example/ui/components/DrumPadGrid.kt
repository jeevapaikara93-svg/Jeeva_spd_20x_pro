package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PadConfig
import com.example.model.SoundDescriptor
import com.example.ui.PadStrikeState
import com.example.ui.theme.ChassisObsidian
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HardwareBorder
import com.example.ui.theme.PadLedColors
import com.example.ui.theme.PadRubberBase
import com.example.ui.theme.PadRubberHighlight
import com.example.ui.theme.RecCrimson
import com.example.ui.theme.RolandAmber
import com.example.ui.theme.TaalEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun DrumPadGrid(
    pads: List<PadConfig>,
    padStrikeStates: List<PadStrikeState>,
    allSounds: List<SoundDescriptor>,
    isPadEditMode: Boolean,
    selectedEditPadIndex: Int,
    hapticEnabled: Boolean,
    onPadHit: (padIndex: Int, strikeStrength: Float, normX: Float, normY: Float) -> Unit,
    onAssignSoundForPad: (padIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val soundMap = remember(allSounds) {
        allSounds.associateBy { it.id }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isLandscapeLayout = maxWidth > maxHeight && maxWidth >= 520.dp
        val columns = if (isLandscapeLayout) 4 else 2
        val rows = if (isLandscapeLayout) 2 else 4
        val spacing = if (isLandscapeLayout) 8.dp else 10.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(spacing)
        ) {
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    for (c in 0 until columns) {
                        val padIdx = r * columns + c
                        val pad = pads.getOrNull(padIdx) ?: PadConfig(padIdx, "kick_acoustic", "PAD ${padIdx + 1}")
                        val strike = padStrikeStates.getOrElse(padIdx) { PadStrikeState() }
                        val soundDesc = soundMap[pad.soundId]
                        val soundTitle = soundDesc?.name ?: pad.soundId
                        val categoryLabel = soundDesc?.category?.label ?: "Custom"

                        OctapadPad(
                            pad = pad,
                            soundTitle = soundTitle,
                            categoryLabel = categoryLabel,
                            strikeState = strike,
                            isEditMode = isPadEditMode,
                            isSelectedForEdit = isPadEditMode && selectedEditPadIndex == padIdx,
                            hapticEnabled = hapticEnabled,
                            onTrigger = { strength, nx, ny ->
                                onPadHit(padIdx, strength, nx, ny)
                            },
                            onAssignSound = { onAssignSoundForPad(padIdx) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("drum_pad_${padIdx + 1}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OctapadPad(
    pad: PadConfig,
    soundTitle: String,
    categoryLabel: String,
    strikeState: PadStrikeState,
    isEditMode: Boolean,
    isSelectedForEdit: Boolean,
    hapticEnabled: Boolean,
    onTrigger: (strikeStrength: Float, normX: Float, normY: Float) -> Unit,
    onAssignSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ledColor = PadLedColors[pad.colorIndex.mod(PadLedColors.size)]
    val haptics = LocalHapticFeedback.current
    val flashAnim = remember { Animatable(0f) }
    val velocityMeterAnim = remember { Animatable(0f) }

    LaunchedEffect(strikeState.count) {
        if (strikeState.count > 0L) {
            flashAnim.snapTo(1f)
            velocityMeterAnim.snapTo(strikeState.velocity.coerceIn(0.15f, 1f))
            flashAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 220)
            )
            velocityMeterAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 360)
            )
        }
    }

    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .graphicsLayer {
                val pressCompress = 1f - (0.025f * flashAnim.value)
                scaleX = pressCompress
                scaleY = pressCompress
            }
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(PadRubberHighlight, PadRubberBase, ChassisObsidian)
                )
            )
            .drawBehind {
                // Subtle piezo trigger zone rings (sweet-spot visualization)
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension * 0.42f
                drawCircle(
                    color = ledColor.copy(alpha = 0.06f),
                    radius = maxR,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = ledColor.copy(alpha = 0.09f),
                    radius = maxR * 0.48f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Expanding shockwave & LED perimeter glow scaled by strike velocity
                val glow = flashAnim.value
                if (glow > 0.01f) {
                    val vel = strikeState.velocity.coerceIn(0.2f, 1f)
                    val origin = Offset(
                        x = size.width * strikeState.normX,
                        y = size.height * strikeState.normY
                    )
                    val rippleRadius = size.maxDimension * (0.28f + 0.65f * (1f - glow) * vel)

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.32f * glow * vel),
                                ledColor.copy(alpha = 0.52f * glow * vel),
                                Color.Transparent
                            ),
                            center = origin,
                            radius = rippleRadius.coerceAtLeast(8f)
                        ),
                        radius = rippleRadius,
                        center = origin
                    )

                    drawRoundRect(
                        color = ledColor.copy(alpha = (0.5f + 0.5f * vel) * glow),
                        cornerRadius = CornerRadius(14.dp.toPx()),
                        style = Stroke(width = (3.dp + 2.dp * vel * glow).toPx())
                    )
                }
            }
            .border(
                width = if (isSelectedForEdit) 2.5.dp else 1.5.dp,
                color = if (isSelectedForEdit) ElectricCyan else ledColor.copy(alpha = 0.48f),
                shape = shape
            )
            .semantics {
                onClick(label = "Strike Pad ${pad.padIndex + 1} ${pad.customLabel}") {
                    if (hapticEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onTrigger(0.92f, 0.5f, 0.5f)
                    true
                }
            }
            // Multi-touch zero-latency finger-down detection with strike coordinate & velocity calculation
            .pointerInput(pad.padIndex, hapticEnabled) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press) {
                            val newDown = event.changes.firstOrNull {
                                it.pressed && !it.previousPressed && !it.isConsumed
                            }
                            if (newDown != null) {
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val nx = (newDown.position.x / w).coerceIn(0f, 1f)
                                val ny = (newDown.position.y / h).coerceIn(0f, 1f)
                                // Center sweet-spot hits yield higher trigger energy; edge hits yield softer dynamics
                                val distFromCenter = hypot((nx - 0.5f) * 2f, (ny - 0.5f) * 2f)
                                    .coerceIn(0f, 1.3f)
                                val zoneEnergy = (1.0f - (distFromCenter * 0.24f)).coerceIn(0.68f, 1.0f)
                                val pressureFactor = if (newDown.pressure > 0f && newDown.pressure <= 1f) {
                                    (0.75f + 0.25f * newDown.pressure).coerceIn(0.75f, 1.0f)
                                } else {
                                    1.0f
                                }
                                val strikeStrength = (zoneEnergy * pressureFactor).coerceIn(0.55f, 1.0f)

                                if (hapticEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onTrigger(strikeStrength, nx, ny)
                            }
                        }
                    }
                }
            }
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Pad number + LED + Direct Assign Sound chip (in Edit Mode) or Sensitivity readout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (flashAnim.value > 0.1f) Color.White else ledColor)
                    )
                    Text(
                        text = "PAD ${pad.padIndex + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ledColor
                    )
                }

                if (isEditMode) {
                    Surface(
                        onClick = onAssignSound,
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("pad_assign_sound_${pad.padIndex + 1}"),
                        shape = RoundedCornerShape(6.dp),
                        color = if (isSelectedForEdit) ElectricCyan else ledColor.copy(alpha = 0.2f),
                        border = BorderStroke(
                            1.dp,
                            if (isSelectedForEdit) ElectricCyan else ledColor.copy(alpha = 0.7f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LibraryMusic,
                                contentDescription = "Assign sound to Pad ${pad.padIndex + 1}",
                                tint = if (isSelectedForEdit) ChassisObsidian else ledColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "ASSIGN",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelectedForEdit) ChassisObsidian else ledColor
                            )
                        }
                    }
                } else {
                    val liveMeter = velocityMeterAnim.value
                    val readout = if (liveMeter > 0.05f) {
                        "VEL ${(strikeState.velocity * 127).roundToInt()}"
                    } else {
                        "SENS ${(pad.sensitivity * 100).roundToInt()}%"
                    }
                    Text(
                        text = readout,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (liveMeter > 0.05f) ledColor else TextSecondary
                    )
                }
            }

            // Center label: Custom pad name + mapped percussion sound & category
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = pad.customLabel,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$soundTitle • $categoryLabel",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Bottom: Segmented 10-LED Trigger Sensitivity & Live Peak Velocity Meter
            TriggerSensitivityMeter(
                sensitivity = pad.sensitivity,
                liveVelocity = velocityMeterAnim.value,
                padVolume = pad.volume,
                ledColor = ledColor,
                onTapAssign = if (isEditMode) onAssignSound else null
            )
        }
    }
}

@Composable
private fun TriggerSensitivityMeter(
    sensitivity: Float,
    liveVelocity: Float,
    padVolume: Float,
    ledColor: Color,
    onTapAssign: (() -> Unit)?
) {
    val segments = 10
    val sensThresholdIdx = (sensitivity.coerceIn(0.1f, 1f) * segments).roundToInt().coerceIn(1, segments)
    val activeVelSegments = (liveVelocity * segments).roundToInt().coerceIn(0, segments)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onTapAssign != null) Modifier.clickable(onClick = onTapAssign) else Modifier
            ),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 1..segments) {
                val isLitByStrike = i <= activeVelSegments
                val withinSensitivity = i <= sensThresholdIdx
                val segColor = when {
                    isLitByStrike && i >= 9 -> RecCrimson
                    isLitByStrike && i >= 7 -> RolandAmber
                    isLitByStrike -> TaalEmerald
                    withinSensitivity -> ledColor.copy(alpha = 0.34f)
                    else -> HardwareBorder.copy(alpha = 0.45f)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(segColor)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "VOL ${(padVolume * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = TextSecondary
            )
            Text(
                text = "SENS ${(sensitivity * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = ledColor.copy(alpha = 0.85f)
            )
        }
    }
}
