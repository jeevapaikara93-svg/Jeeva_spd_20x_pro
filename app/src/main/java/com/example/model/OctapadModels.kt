package com.example.model

import com.squareup.moshi.JsonClass

enum class SoundCategory(val label: String) {
    INDIAN_PERCUSSION("Indian"),
    DRUMS("Drums"),
    CYMBALS_HATS("Cymbals & Hats"),
    WORLD_FX("World & FX"),
    IMPORTED("Imported")
}

data class SoundDescriptor(
    val id: String,
    val name: String,
    val shortLabel: String,
    val category: SoundCategory,
    val isBuiltIn: Boolean = true,
    val filePath: String? = null,
    val durationMs: Long = 0L
)

@JsonClass(generateAdapter = true)
data class PadConfig(
    val padIndex: Int,
    val soundId: String,
    val customLabel: String,
    val volume: Float = 0.9f,
    val colorIndex: Int = padIndex % 8,
    val midiNote: Int = defaultMidiNoteForPad(padIndex),
    val sensitivity: Float = 0.80f
) {
    companion object {
        private val DEFAULT_GM_NOTES = intArrayOf(48, 45, 49, 51, 36, 38, 42, 46)
        fun defaultMidiNoteForPad(padIndex: Int): Int =
            DEFAULT_GM_NOTES[padIndex.coerceIn(0, 7)]
    }
}

data class PatchData(
    val slotNumber: Int,
    val name: String,
    val category: String,
    val pads: List<PadConfig>,
    val isCustomized: Boolean = false
)

data class TaalStep(
    val bol: String,
    val soundId: String,
    val accentGain: Float,
    val isSam: Boolean = false,
    val isKhali: Boolean = false
)

data class TaalPattern(
    val id: String,
    val name: String,
    val subtitle: String,
    val beatsCount: Int,
    val subdivisionPerBeat: Int = 1,
    val steps: List<TaalStep>
)

data class RecordingInfo(
    val id: Long = 0L,
    val title: String,
    val filePath: String,
    val durationMs: Long,
    val createdAt: Long
)

data class UserSettings(
    val currentPatchSlot: Int = 1,
    val masterVolume: Float = 0.85f,
    val taalVolume: Float = 0.72f,
    val selectedTaalId: String = "kaharwa",
    val bpm: Int = 112,
    val isPatchLocked: Boolean = false,
    val isPadEditMode: Boolean = false,
    val hapticEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val recordTaalWithPads: Boolean = true,
    val midiEnabled: Boolean = true,
    val midiChannel: Int = 10,
    val midiLocalSoundEnabled: Boolean = true,
    val midiSendProgramChange: Boolean = false,
    val midiFixedVelocity: Boolean = false,
    val metronomeVolume: Float = 0.75f,
    val metronomeBeatsPerBar: Int = 0, // 0 = Sync to active Taal beatsCount
    val metronomeAccentDownbeat: Boolean = true
)

enum class ActiveSheet {
    NONE,
    PATCH_BROWSER,
    SOUND_LIBRARY,
    RECORDINGS,
    TAAL_MIXER,
    RENAME_PATCH,
    USB_MIDI
}

object BuiltInSounds {
    val all: List<SoundDescriptor> = listOf(
        // Indian Percussion
        SoundDescriptor("tabla_na", "Tabla Na (Chaanti)", "TABLA NA", SoundCategory.INDIAN_PERCUSSION),
        SoundDescriptor("tabla_tin", "Tabla Tin (Open)", "TABLA TIN", SoundCategory.INDIAN_PERCUSSION),
        SoundDescriptor("tabla_tun", "Tabla Tun (Resonant)", "TABLA TUN", SoundCategory.INDIAN_PERCUSSION),
        SoundDescriptor("tabla_ge", "Tabla Ge (Bayan Bass)", "BAYAN GE", SoundCategory.INDIAN_PERCUSSION),
        SoundDescriptor("tabla_kat", "Tabla Kat (Bayan Slap)", "BAYAN KAT", SoundCategory.INDIAN_PERCUSSION),
        SoundDescriptor("dholak_na", "Dholak Na (Treble)", "DHOLAK NA", SoundCategory.INDIAN_PERCUSSION),
        SoundDescriptor("dholak_bass", "Dholak Dha (Bass)", "DHOLAK BA", SoundCategory.INDIAN_PERCUSSION),
        SoundDescriptor("dholak_thapi", "Dholak Thapi (Slap)", "THAPI", SoundCategory.INDIAN_PERCUSSION),
        SoundDescriptor("dhol_bass", "Dhol Bass (Bhangra)", "DHOL BASS", SoundCategory.INDIAN_PERCUSSION),
        SoundDescriptor("dhol_tilli", "Dhol Tilli (Stick)", "DHOL TILLI", SoundCategory.INDIAN_PERCUSSION),
        SoundDescriptor("mridangam_tha", "Mridangam Tha", "MRID THA", SoundCategory.INDIAN_PERCUSSION),
        SoundDescriptor("mridangam_nam", "Mridangam Nam", "MRID NAM", SoundCategory.INDIAN_PERCUSSION),
        SoundDescriptor("manjira", "Manjira / Jhanj", "MANJIRA", SoundCategory.INDIAN_PERCUSSION),
        SoundDescriptor("ghungroo", "Ghungroo Shake", "GHUNGROO", SoundCategory.INDIAN_PERCUSSION),
        SoundDescriptor("daff", "Daff / Khanjari", "DAFF", SoundCategory.INDIAN_PERCUSSION),
        SoundDescriptor("chimta", "Chimta Ring", "CHIMTA", SoundCategory.INDIAN_PERCUSSION),
        SoundDescriptor("tasha", "Tasha Roll Hit", "TASHA", SoundCategory.INDIAN_PERCUSSION),
        SoundDescriptor("damaru", "Damaru Strike", "DAMARU", SoundCategory.INDIAN_PERCUSSION),

        // Drums
        SoundDescriptor("kick_acoustic", "Kick Studio", "KICK STU", SoundCategory.DRUMS),
        SoundDescriptor("kick_808", "Kick 808 Sub", "KICK 808", SoundCategory.DRUMS),
        SoundDescriptor("kick_punch", "Kick Rock Punch", "KICK ROCK", SoundCategory.DRUMS),
        SoundDescriptor("snare_acoustic", "Snare Studio", "SNARE STU", SoundCategory.DRUMS),
        SoundDescriptor("snare_rimshot", "Snare Rimshot", "RIMSHOT", SoundCategory.DRUMS),
        SoundDescriptor("clap_808", "Hand Clap 808", "CLAP 808", SoundCategory.DRUMS),
        SoundDescriptor("tom_high", "Tom High", "TOM HI", SoundCategory.DRUMS),
        SoundDescriptor("tom_mid", "Tom Mid", "TOM MID", SoundCategory.DRUMS),
        SoundDescriptor("tom_floor", "Tom Floor", "TOM FLR", SoundCategory.DRUMS),
        SoundDescriptor("rim_click", "Sidestick / Rim", "SIDESTICK", SoundCategory.DRUMS),

        // Cymbals & Hats
        SoundDescriptor("hihat_closed", "Hi-Hat Closed", "HH CLOSED", SoundCategory.CYMBALS_HATS),
        SoundDescriptor("hihat_open", "Hi-Hat Open", "HH OPEN", SoundCategory.CYMBALS_HATS),
        SoundDescriptor("hihat_pedal", "Hi-Hat Pedal", "HH PEDAL", SoundCategory.CYMBALS_HATS),
        SoundDescriptor("crash_cymbal", "Crash Cymbal", "CRASH", SoundCategory.CYMBALS_HATS),
        SoundDescriptor("ride_cymbal", "Ride Cymbal", "RIDE", SoundCategory.CYMBALS_HATS),

        // World & FX
        SoundDescriptor("conga_high", "Conga High Slap", "CONGA HI", SoundCategory.WORLD_FX),
        SoundDescriptor("conga_low", "Conga Low Open", "CONGA LO", SoundCategory.WORLD_FX),
        SoundDescriptor("bongo_high", "Bongo High", "BONGO HI", SoundCategory.WORLD_FX),
        SoundDescriptor("cowbell", "Cowbell Classic", "COWBELL", SoundCategory.WORLD_FX),
        SoundDescriptor("shaker", "Shaker / Cabasa", "SHAKER", SoundCategory.WORLD_FX)
    )

    private val byId = all.associateBy { it.id }

    fun findById(id: String): SoundDescriptor? = byId[id]
}

object TaalCatalog {
    val patterns: List<TaalPattern> = listOf(
        TaalPattern(
            id = "kaharwa",
            name = "Kaharwa",
            subtitle = "8 Matras • Folk & Film Groove",
            beatsCount = 8,
            steps = listOf(
                TaalStep("Dha", "dholak_bass", 1.0f, isSam = true),
                TaalStep("Ge", "tabla_ge", 0.72f),
                TaalStep("Na", "dholak_na", 0.85f),
                TaalStep("Ti", "tabla_kat", 0.70f),
                TaalStep("Na", "tabla_na", 0.88f, isKhali = true),
                TaalStep("Ka", "tabla_kat", 0.68f),
                TaalStep("Dhi", "dholak_bass", 0.84f),
                TaalStep("Na", "dholak_na", 0.78f)
            )
        ),
        TaalPattern(
            id = "dadra",
            name = "Dadra",
            subtitle = "6 Matras • Waltz & Light Classical",
            beatsCount = 6,
            steps = listOf(
                TaalStep("Dha", "dholak_bass", 1.0f, isSam = true),
                TaalStep("Dhi", "tabla_ge", 0.80f),
                TaalStep("Na", "tabla_na", 0.84f),
                TaalStep("Dha", "tabla_tin", 0.88f, isKhali = true),
                TaalStep("Tu", "tabla_tun", 0.76f),
                TaalStep("Na", "dholak_na", 0.80f)
            )
        ),
        TaalPattern(
            id = "teental",
            name = "Teen Taal",
            subtitle = "16 Matras • Classical Tabla",
            beatsCount = 16,
            steps = listOf(
                TaalStep("Dha", "tabla_ge", 1.0f, isSam = true),
                TaalStep("Dhin", "tabla_tun", 0.80f),
                TaalStep("Dhin", "tabla_tun", 0.78f),
                TaalStep("Dha", "tabla_na", 0.86f),
                TaalStep("Dha", "tabla_ge", 0.90f),
                TaalStep("Dhin", "tabla_tun", 0.78f),
                TaalStep("Dhin", "tabla_tun", 0.78f),
                TaalStep("Dha", "tabla_na", 0.84f),
                TaalStep("Dha", "tabla_tin", 0.86f, isKhali = true),
                TaalStep("Tin", "tabla_tin", 0.74f),
                TaalStep("Tin", "tabla_tin", 0.74f),
                TaalStep("Ta", "tabla_kat", 0.78f),
                TaalStep("Ta", "tabla_kat", 0.84f),
                TaalStep("Dhin", "tabla_ge", 0.82f),
                TaalStep("Dhin", "tabla_tun", 0.80f),
                TaalStep("Dha", "tabla_na", 0.86f)
            )
        ),
        TaalPattern(
            id = "rupak",
            name = "Rupak",
            subtitle = "7 Matras • 3 + 2 + 2 Cycle",
            beatsCount = 7,
            steps = listOf(
                TaalStep("Tin", "tabla_tin", 1.0f, isSam = true, isKhali = true),
                TaalStep("Tin", "tabla_tin", 0.74f),
                TaalStep("Na", "tabla_na", 0.80f),
                TaalStep("Dhi", "tabla_ge", 0.90f),
                TaalStep("Na", "tabla_na", 0.78f),
                TaalStep("Dhi", "tabla_ge", 0.88f),
                TaalStep("Na", "tabla_na", 0.78f)
            )
        ),
        TaalPattern(
            id = "jhaptaal",
            name = "Jhaptaal",
            subtitle = "10 Matras • 2 + 3 + 2 + 3",
            beatsCount = 10,
            steps = listOf(
                TaalStep("Dhi", "tabla_ge", 1.0f, isSam = true),
                TaalStep("Na", "tabla_na", 0.78f),
                TaalStep("Dhi", "tabla_ge", 0.88f),
                TaalStep("Dhi", "tabla_tun", 0.78f),
                TaalStep("Na", "tabla_na", 0.80f),
                TaalStep("Ti", "tabla_tin", 0.86f, isKhali = true),
                TaalStep("Na", "tabla_kat", 0.74f),
                TaalStep("Dhi", "tabla_ge", 0.88f),
                TaalStep("Dhi", "tabla_tun", 0.78f),
                TaalStep("Na", "tabla_na", 0.80f)
            )
        ),
        TaalPattern(
            id = "ektaal",
            name = "Ektaal",
            subtitle = "12 Matras • Slow & Devotional",
            beatsCount = 12,
            steps = listOf(
                TaalStep("Dhin", "tabla_ge", 1.0f, isSam = true),
                TaalStep("Dhin", "tabla_tun", 0.78f),
                TaalStep("Dha", "dholak_bass", 0.86f, isKhali = true),
                TaalStep("Trk", "tabla_kat", 0.74f),
                TaalStep("Tu", "tabla_tun", 0.82f),
                TaalStep("Na", "tabla_na", 0.78f),
                TaalStep("Kat", "tabla_kat", 0.86f, isKhali = true),
                TaalStep("Ta", "tabla_tin", 0.74f),
                TaalStep("Dha", "tabla_ge", 0.88f),
                TaalStep("Ge", "dholak_bass", 0.76f),
                TaalStep("Dhi", "tabla_tun", 0.82f),
                TaalStep("Na", "tabla_na", 0.80f)
            )
        ),
        TaalPattern(
            id = "garba",
            name = "Garba / Dandiya",
            subtitle = "8 Matras • Gujarati Folk",
            beatsCount = 8,
            steps = listOf(
                TaalStep("Dha", "dhol_bass", 1.0f, isSam = true),
                TaalStep("Ta", "manjira", 0.65f),
                TaalStep("Dhin", "dholak_bass", 0.86f),
                TaalStep("Na", "dholak_na", 0.82f),
                TaalStep("Ta", "daff", 0.88f, isKhali = true),
                TaalStep("Ki", "dholak_thapi", 0.78f),
                TaalStep("Dhin", "dhol_bass", 0.85f),
                TaalStep("Jhan", "manjira", 0.72f)
            )
        ),
        TaalPattern(
            id = "bhangra",
            name = "Bhangra Chaal",
            subtitle = "8 Matras • Punjabi Dhol Groove",
            beatsCount = 8,
            steps = listOf(
                TaalStep("Dha", "dhol_bass", 1.0f, isSam = true),
                TaalStep("Ti", "dhol_tilli", 0.78f),
                TaalStep("Na", "dhol_tilli", 0.84f),
                TaalStep("Dha", "dhol_bass", 0.88f),
                TaalStep("Chi", "chimta", 0.76f, isKhali = true),
                TaalStep("Ti", "dhol_tilli", 0.82f),
                TaalStep("Dha", "dhol_bass", 0.92f),
                TaalStep("Ta", "dhol_tilli", 0.84f)
            )
        ),
        TaalPattern(
            id = "metronome",
            name = "Click 4/4",
            subtitle = "4 Beats • Studio Metronome",
            beatsCount = 4,
            steps = listOf(
                TaalStep("1", "cowbell", 1.0f, isSam = true),
                TaalStep("2", "rim_click", 0.76f),
                TaalStep("3", "rim_click", 0.82f),
                TaalStep("4", "rim_click", 0.76f)
            )
        )
    )

    fun findById(id: String): TaalPattern = patterns.firstOrNull { it.id == id } ?: patterns.first()
}
