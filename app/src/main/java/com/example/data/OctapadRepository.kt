package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.audio.OctapadAudioEngine
import com.example.audio.WavFileCodec
import com.example.model.BuiltInSounds
import com.example.model.PadConfig
import com.example.model.PatchData
import com.example.model.RecordingInfo
import com.example.model.SoundCategory
import com.example.model.SoundDescriptor
import com.example.model.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class OctapadRepository(
    private val context: Context,
    private val dao: OctapadDao,
    private val settingsStore: SettingsDataStore,
    val audioEngine: OctapadAudioEngine
) {
    val settingsFlow: Flow<UserSettings> = settingsStore.settingsFlow

    val allPatchesFlow: Flow<List<PatchData>> = dao.observeAllPatches().map { entities ->
        entities.map { entity ->
            PatchData(
                slotNumber = entity.slotNumber,
                name = entity.name,
                category = entity.category,
                pads = DefaultPatchesFactory.deserializePads(entity.padsJson),
                isCustomized = entity.isCustomized
            )
        }
    }

    val importedSoundsFlow: Flow<List<SoundDescriptor>> = dao.observeImportedSounds().map { list ->
        list.map { item ->
            SoundDescriptor(
                id = item.id,
                name = item.displayName,
                shortLabel = item.displayName.uppercase().take(10),
                category = SoundCategory.IMPORTED,
                isBuiltIn = false,
                filePath = item.filePath,
                durationMs = item.durationMs
            )
        }
    }

    val recordingsFlow: Flow<List<RecordingInfo>> = dao.observeRecordings().map { list ->
        list.map { rec ->
            RecordingInfo(
                id = rec.id,
                title = rec.title,
                filePath = rec.filePath,
                durationMs = rec.durationMs,
                createdAt = rec.createdAt
            )
        }
    }

    suspend fun initialize() {
        withContext(Dispatchers.IO) {
            if (dao.getPatchCount() < DefaultPatchesFactory.TOTAL_PATCH_SLOTS) {
                val existingSlots = dao.getExistingSlotNumbers().toHashSet()
                val missing = DefaultPatchesFactory.buildAll500Entities()
                    .filter { !existingSlots.contains(it.slotNumber) }
                if (missing.isNotEmpty()) {
                    dao.insertPatchesIgnore(missing)
                }
            }
            val imported = dao.getImportedSoundsOnce().map { it.id to it.filePath }
            audioEngine.initializeBuiltInSounds(imported)
        }
    }

    suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        settingsStore.update(transform)
    }

    suspend fun savePatch(patch: PatchData) {
        withContext(Dispatchers.IO) {
            dao.upsertPatch(
                PatchEntity(
                    slotNumber = patch.slotNumber,
                    name = patch.name.trim().ifEmpty { "Patch ${patch.slotNumber.toString().padStart(3, '0')}" },
                    category = if (patch.isCustomized) "Custom" else patch.category,
                    padsJson = DefaultPatchesFactory.serializePads(patch.pads),
                    isCustomized = true,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun savePadUpdate(slotNumber: Int, updatedPad: PadConfig) {
        withContext(Dispatchers.IO) {
            val current = dao.getPatch(slotNumber) ?: return@withContext
            val pads = DefaultPatchesFactory.deserializePads(current.padsJson).toMutableList()
            if (updatedPad.padIndex in 0..7) {
                pads[updatedPad.padIndex] = updatedPad
                dao.upsertPatch(
                    current.copy(
                        padsJson = DefaultPatchesFactory.serializePads(pads),
                        isCustomized = true,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun importSoundFromUri(uri: Uri): Result<SoundDescriptor> = runCatching {
        val displayName = resolveDisplayName(uri)
            .substringBeforeLast('.')
            .take(28)
            .ifBlank { "Sample_${System.currentTimeMillis() % 10000}" }
        val soundId = "imp_${System.currentTimeMillis()}"
        val (wavFile, durationMs) = audioEngine.importAudioUri(uri, soundId)
        val entity = ImportedSoundEntity(
            id = soundId,
            displayName = displayName,
            filePath = wavFile.absolutePath,
            durationMs = durationMs
        )
        dao.insertImportedSound(entity)
        SoundDescriptor(
            id = soundId,
            name = displayName,
            shortLabel = displayName.uppercase().take(10),
            category = SoundCategory.IMPORTED,
            isBuiltIn = false,
            filePath = wavFile.absolutePath,
            durationMs = durationMs
        )
    }

    suspend fun deleteImportedSound(sound: SoundDescriptor) {
        withContext(Dispatchers.IO) {
            sound.filePath?.let { path ->
                audioEngine.removeImportedSound(sound.id, path)
            }
            dao.deleteImportedSound(sound.id)
        }
    }

    suspend fun stopRecordingAndSave(patchName: String): RecordingInfo {
        val recordingsDir = File(context.filesDir, "recordings").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val title = "${patchName.take(16)}_$stamp".replace(Regex("[^A-Za-z0-9_\\-]"), "_")
        val file = File(recordingsDir, "$title.wav")
        val durationMs = audioEngine.stopRecordingAndWriteWav(file)
        val entity = RecordingEntity(
            title = title,
            filePath = file.absolutePath,
            durationMs = durationMs
        )
        val insertedId = dao.insertRecording(entity)
        return RecordingInfo(
            id = insertedId,
            title = title,
            filePath = file.absolutePath,
            durationMs = durationMs,
            createdAt = entity.createdAt
        )
    }

    suspend fun exportRecordingToUri(recording: RecordingInfo, destUri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val src = File(recording.filePath)
                require(src.exists()) { "Recording file not found." }
                WavFileCodec.copyFileToUri(context, src, destUri)
            }
        }

    suspend fun deleteRecording(recording: RecordingInfo) {
        withContext(Dispatchers.IO) {
            if (audioEngine.playingRecordingPath.value == recording.filePath) {
                audioEngine.stopRecordingPlayback()
            }
            runCatching { File(recording.filePath).delete() }
            dao.deleteRecording(recording.id)
        }
    }

    fun resolveSoundLabel(soundId: String, importedSounds: List<SoundDescriptor>): String {
        return BuiltInSounds.findById(soundId)?.shortLabel
            ?: importedSounds.firstOrNull { it.id == soundId }?.shortLabel
            ?: "CUSTOM"
    }

    private fun resolveDisplayName(uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        return uri.lastPathSegment ?: "Imported_Sound.wav"
    }
}
