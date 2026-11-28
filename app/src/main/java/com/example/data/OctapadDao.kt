package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface OctapadDao {
    @Query("SELECT * FROM patches ORDER BY slotNumber ASC")
    fun observeAllPatches(): Flow<List<PatchEntity>>

    @Query("SELECT COUNT(*) FROM patches")
    suspend fun getPatchCount(): Int

    @Query("SELECT slotNumber FROM patches")
    suspend fun getExistingSlotNumbers(): List<Int>

    @Query("SELECT * FROM patches WHERE slotNumber = :slot LIMIT 1")
    suspend fun getPatch(slot: Int): PatchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPatches(patches: List<PatchEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPatchesIgnore(patches: List<PatchEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPatch(patch: PatchEntity)

    @Query("SELECT * FROM imported_sounds ORDER BY importedAt DESC")
    fun observeImportedSounds(): Flow<List<ImportedSoundEntity>>

    @Query("SELECT * FROM imported_sounds ORDER BY importedAt DESC")
    suspend fun getImportedSoundsOnce(): List<ImportedSoundEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImportedSound(sound: ImportedSoundEntity)

    @Query("DELETE FROM imported_sounds WHERE id = :id")
    suspend fun deleteImportedSound(id: String)

    @Query("SELECT * FROM recordings ORDER BY createdAt DESC")
    fun observeRecordings(): Flow<List<RecordingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecording(recording: RecordingEntity): Long

    @Query("DELETE FROM recordings WHERE id = :id")
    suspend fun deleteRecording(id: Long)
}
