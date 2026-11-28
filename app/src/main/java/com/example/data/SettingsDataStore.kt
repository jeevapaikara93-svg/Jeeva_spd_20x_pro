package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.octapadDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "jeeva_spd20x_settings"
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val CURRENT_PATCH_SLOT = intPreferencesKey("current_patch_slot")
        val MASTER_VOLUME = floatPreferencesKey("master_volume")
        val TAAL_VOLUME = floatPreferencesKey("taal_volume")
        val SELECTED_TAAL_ID = stringPreferencesKey("selected_taal_id")
        val BPM = intPreferencesKey("bpm")
        val PATCH_LOCKED = booleanPreferencesKey("patch_locked")
        val PAD_EDIT_MODE = booleanPreferencesKey("pad_edit_mode")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val RECORD_TAAL_WITH_PADS = booleanPreferencesKey("record_taal_with_pads")
        val MIDI_ENABLED = booleanPreferencesKey("midi_enabled")
        val MIDI_CHANNEL = intPreferencesKey("midi_channel")
        val MIDI_LOCAL_SOUND = booleanPreferencesKey("midi_local_sound")
        val MIDI_PROGRAM_CHANGE = booleanPreferencesKey("midi_program_change")
        val MIDI_FIXED_VELOCITY = booleanPreferencesKey("midi_fixed_velocity")
        val METRONOME_VOLUME = floatPreferencesKey("metronome_volume")
        val METRONOME_BEATS_PER_BAR = intPreferencesKey("metronome_beats_per_bar")
        val METRONOME_ACCENT_DOWNBEAT = booleanPreferencesKey("metronome_accent_downbeat")
    }

    private fun readSettings(prefs: Preferences): UserSettings = UserSettings(
        currentPatchSlot = (prefs[Keys.CURRENT_PATCH_SLOT] ?: 1).coerceIn(1, 500),
        masterVolume = (prefs[Keys.MASTER_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
        taalVolume = (prefs[Keys.TAAL_VOLUME] ?: 0.72f).coerceIn(0f, 1f),
        selectedTaalId = prefs[Keys.SELECTED_TAAL_ID] ?: "kaharwa",
        bpm = (prefs[Keys.BPM] ?: 112).coerceIn(60, 250),
        isPatchLocked = prefs[Keys.PATCH_LOCKED] ?: false,
        isPadEditMode = prefs[Keys.PAD_EDIT_MODE] ?: false,
        hapticEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
        keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
        recordTaalWithPads = prefs[Keys.RECORD_TAAL_WITH_PADS] ?: true,
        midiEnabled = prefs[Keys.MIDI_ENABLED] ?: true,
        midiChannel = (prefs[Keys.MIDI_CHANNEL] ?: 10).coerceIn(1, 16),
        midiLocalSoundEnabled = prefs[Keys.MIDI_LOCAL_SOUND] ?: true,
        midiSendProgramChange = prefs[Keys.MIDI_PROGRAM_CHANGE] ?: false,
        midiFixedVelocity = prefs[Keys.MIDI_FIXED_VELOCITY] ?: false,
        metronomeVolume = (prefs[Keys.METRONOME_VOLUME] ?: 0.75f).coerceIn(0f, 1f),
        metronomeBeatsPerBar = (prefs[Keys.METRONOME_BEATS_PER_BAR] ?: 0).coerceIn(0, 16),
        metronomeAccentDownbeat = prefs[Keys.METRONOME_ACCENT_DOWNBEAT] ?: true
    )

    val settingsFlow: Flow<UserSettings> = context.octapadDataStore.data.map(::readSettings)

    suspend fun update(transform: (UserSettings) -> UserSettings) {
        context.octapadDataStore.edit { prefs ->
            val updated = transform(readSettings(prefs))
            prefs[Keys.CURRENT_PATCH_SLOT] = updated.currentPatchSlot.coerceIn(1, 500)
            prefs[Keys.MASTER_VOLUME] = updated.masterVolume.coerceIn(0f, 1f)
            prefs[Keys.TAAL_VOLUME] = updated.taalVolume.coerceIn(0f, 1f)
            prefs[Keys.SELECTED_TAAL_ID] = updated.selectedTaalId
            prefs[Keys.BPM] = updated.bpm.coerceIn(60, 250)
            prefs[Keys.PATCH_LOCKED] = updated.isPatchLocked
            prefs[Keys.PAD_EDIT_MODE] = updated.isPadEditMode
            prefs[Keys.HAPTIC_ENABLED] = updated.hapticEnabled
            prefs[Keys.KEEP_SCREEN_ON] = updated.keepScreenOn
            prefs[Keys.RECORD_TAAL_WITH_PADS] = updated.recordTaalWithPads
            prefs[Keys.MIDI_ENABLED] = updated.midiEnabled
            prefs[Keys.MIDI_CHANNEL] = updated.midiChannel.coerceIn(1, 16)
            prefs[Keys.MIDI_LOCAL_SOUND] = updated.midiLocalSoundEnabled
            prefs[Keys.MIDI_PROGRAM_CHANGE] = updated.midiSendProgramChange
            prefs[Keys.MIDI_FIXED_VELOCITY] = updated.midiFixedVelocity
            prefs[Keys.METRONOME_VOLUME] = updated.metronomeVolume.coerceIn(0f, 1f)
            prefs[Keys.METRONOME_BEATS_PER_BAR] = updated.metronomeBeatsPerBar.coerceIn(0, 16)
            prefs[Keys.METRONOME_ACCENT_DOWNBEAT] = updated.metronomeAccentDownbeat
        }
    }
}
