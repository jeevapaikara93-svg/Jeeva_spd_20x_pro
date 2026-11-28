package com.example.data

import com.example.model.BuiltInSounds
import com.example.model.PadConfig
import com.example.model.PatchData
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object DefaultPatchesFactory {
    const val TOTAL_PATCH_SLOTS = 500

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val padListType = Types.newParameterizedType(List::class.java, PadConfig::class.java)
    private val padListAdapter = moshi.adapter<List<PadConfig>>(padListType)

    fun serializePads(pads: List<PadConfig>): String = padListAdapter.toJson(pads)

    fun deserializePads(json: String): List<PadConfig> {
        return runCatching { padListAdapter.fromJson(json) }.getOrNull()
            ?.takeIf { it.size == 8 }
            ?: defaultTemplatePads()
    }

    private fun pad(index: Int, soundId: String, volume: Float = 0.92f, color: Int = index % 8): PadConfig {
        val label = BuiltInSounds.findById(soundId)?.shortLabel ?: soundId.uppercase().take(10)
        return PadConfig(
            padIndex = index,
            soundId = soundId,
            customLabel = label,
            volume = volume,
            colorIndex = color
        )
    }

    private fun kit(
        slot: Int,
        name: String,
        category: String,
        soundIds: List<String>
    ): PatchData {
        val pads = soundIds.mapIndexed { idx, sId -> pad(idx, sId) }
        return PatchData(
            slotNumber = slot,
            name = name,
            category = category,
            pads = pads,
            isCustomized = false
        )
    }

    fun defaultTemplatePads(): List<PadConfig> = listOf(
        pad(0, "tabla_na"),
        pad(1, "dholak_na"),
        pad(2, "manjira"),
        pad(3, "crash_cymbal"),
        pad(4, "dholak_bass"),
        pad(5, "snare_acoustic"),
        pad(6, "hihat_closed"),
        pad(7, "kick_acoustic")
    )

    fun buildAll500Entities(): List<PatchEntity> {
        val curatedPresets = listOf(
            kit(1, "Bollywood Dholak", "Indian Pro", listOf(
                "dholak_na", "dholak_thapi", "manjira", "ghungroo",
                "dholak_bass", "tabla_ge", "hihat_closed", "kick_punch"
            )),
            kit(2, "Classic Tabla", "Indian Classical", listOf(
                "tabla_na", "tabla_tin", "tabla_tun", "manjira",
                "tabla_ge", "tabla_kat", "daff", "ghungroo"
            )),
            kit(3, "Garba & Dandiya", "Folk Stage", listOf(
                "dhol_tilli", "dholak_na", "manjira", "chimta",
                "dhol_bass", "daff", "dholak_thapi", "ghungroo"
            )),
            kit(4, "Bhangra Dhol", "Punjabi Folk", listOf(
                "dhol_tilli", "chimta", "tasha", "crash_cymbal",
                "dhol_bass", "dholak_bass", "dholak_thapi", "kick_808"
            )),
            kit(5, "Carnatic Mridangam", "South Indian", listOf(
                "mridangam_nam", "tabla_tin", "manjira", "damaru",
                "mridangam_tha", "tabla_kat", "ghungroo", "shaker"
            )),
            kit(6, "Studio Acoustic", "Drum Kit", listOf(
                "tom_high", "tom_mid", "crash_cymbal", "ride_cymbal",
                "kick_acoustic", "snare_acoustic", "hihat_closed", "hihat_open"
            )),
            kit(7, "808 Electro Club", "Electronic", listOf(
                "clap_808", "cowbell", "hihat_open", "crash_cymbal",
                "kick_808", "snare_rimshot", "hihat_closed", "shaker"
            )),
            kit(8, "Bhajan & Kirtan", "Devotional", listOf(
                "dholak_na", "manjira", "chimta", "ghungroo",
                "dholak_bass", "tabla_ge", "daff", "damaru"
            )),
            kit(9, "Qawwali Stage", "Sufi / Folk", listOf(
                "dholak_na", "dholak_thapi", "clap_808", "manjira",
                "dholak_bass", "tabla_na", "tabla_ge", "daff"
            )),
            kit(10, "Lavani Dholki", "Marathi Folk", listOf(
                "dholak_na", "tasha", "manjira", "ghungroo",
                "dholak_bass", "dholak_thapi", "tabla_kat", "daff"
            )),
            kit(11, "Latin Conga Bongo", "World Perc", listOf(
                "conga_high", "bongo_high", "cowbell", "shaker",
                "conga_low", "rim_click", "hihat_pedal", "kick_acoustic"
            )),
            kit(12, "Marathi Sambal", "Folk Stage", listOf(
                "tasha", "dhol_tilli", "manjira", "chimta",
                "dhol_bass", "daff", "damaru", "kick_punch"
            )),
            kit(13, "Rajasthani Folk", "Folk Stage", listOf(
                "daff", "dholak_na", "manjira", "ghungroo",
                "dholak_bass", "dhol_tilli", "chimta", "shaker"
            )),
            kit(14, "Modern Pop Kit", "Drum Kit", listOf(
                "tom_high", "tom_floor", "crash_cymbal", "clap_808",
                "kick_punch", "snare_acoustic", "hihat_closed", "hihat_open"
            )),
            kit(15, "Sufi Fusion", "Fusion", listOf(
                "tabla_na", "conga_high", "shaker", "ride_cymbal",
                "tabla_ge", "snare_rimshot", "conga_low", "kick_acoustic"
            )),
            kit(16, "Tabla + Acoustic", "Fusion", listOf(
                "tabla_na", "tabla_tin", "hihat_open", "crash_cymbal",
                "tabla_ge", "snare_acoustic", "hihat_closed", "kick_acoustic"
            )),
            kit(17, "Rock Arena Kit", "Drum Kit", listOf(
                "tom_high", "tom_mid", "tom_floor", "crash_cymbal",
                "kick_punch", "snare_rimshot", "hihat_closed", "ride_cymbal"
            )),
            kit(18, "EDM Trap 808", "Electronic", listOf(
                "clap_808", "rim_click", "hihat_open", "crash_cymbal",
                "kick_808", "snare_rimshot", "hihat_closed", "cowbell"
            )),
            kit(19, "Temple Aarti", "Devotional", listOf(
                "manjira", "damaru", "ghungroo", "chimta",
                "dhol_bass", "daff", "dholak_na", "mridangam_tha"
            )),
            kit(20, "Gujarati Folk", "Folk Stage", listOf(
                "dholak_na", "manjira", "daff", "dhol_tilli",
                "dhol_bass", "dholak_bass", "ghungroo", "shaker"
            )),
            kit(21, "Percussion Ensemble", "World Perc", listOf(
                "conga_high", "bongo_high", "tabla_na", "manjira",
                "conga_low", "tabla_ge", "cowbell", "shaker"
            )),
            kit(22, "Unplugged Acoustic", "Fusion", listOf(
                "conga_high", "rim_click", "shaker", "ride_cymbal",
                "kick_acoustic", "conga_low", "hihat_pedal", "dholak_na"
            )),
            kit(23, "Synth Percussion", "Electronic", listOf(
                "tom_high", "clap_808", "cowbell", "crash_cymbal",
                "kick_808", "tom_floor", "hihat_closed", "shaker"
            )),
            kit(24, "Live Jagran Kit", "Indian Pro", listOf(
                "dholak_na", "tasha", "manjira", "crash_cymbal",
                "dholak_bass", "dhol_bass", "snare_rimshot", "kick_punch"
            ))
        )

        val presetMap = curatedPresets.associateBy { it.slotNumber }
        val result = ArrayList<PatchEntity>(TOTAL_PATCH_SLOTS)
        for (slot in 1..TOTAL_PATCH_SLOTS) {
            val preset = presetMap[slot]
            if (preset != null) {
                result.add(
                    PatchEntity(
                        slotNumber = slot,
                        name = preset.name,
                        category = preset.category,
                        padsJson = serializePads(preset.pads),
                        isCustomized = false
                    )
                )
            } else {
                val formatted = slot.toString().padStart(3, '0')
                val rotatedSounds = when (slot % 4) {
                    0 -> listOf("dholak_na", "tabla_na", "manjira", "crash_cymbal", "dholak_bass", "snare_acoustic", "hihat_closed", "kick_acoustic")
                    1 -> listOf("tabla_na", "tabla_tin", "dhol_tilli", "ghungroo", "tabla_ge", "dholak_bass", "daff", "kick_punch")
                    2 -> listOf("tom_high", "tom_mid", "crash_cymbal", "ride_cymbal", "kick_808", "clap_808", "hihat_closed", "hihat_open")
                    else -> listOf("conga_high", "bongo_high", "cowbell", "shaker", "conga_low", "snare_rimshot", "dholak_thapi", "kick_acoustic")
                }
                val pads = rotatedSounds.mapIndexed { idx, sId -> pad(idx, sId) }
                result.add(
                    PatchEntity(
                        slotNumber = slot,
                        name = "User Patch $formatted",
                        category = "User Bank",
                        padsJson = serializePads(pads),
                        isCustomized = false
                    )
                )
            }
        }
        return result
    }
}
