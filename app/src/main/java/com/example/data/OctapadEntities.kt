package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "patches")
data class PatchEntity(
    @PrimaryKey val slotNumber: Int,
    val name: String,
    val category: String,
    val padsJson: String,
    val isCustomized: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "imported_sounds")
data class ImportedSoundEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val filePath: String,
    val durationMs: Long,
    val importedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recordings")
data class RecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val filePath: String,
    val durationMs: Long,
    val createdAt: Long = System.currentTimeMillis()
)
