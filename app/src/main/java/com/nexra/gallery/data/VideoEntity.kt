package com.nexra.gallery.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "videos")
data class VideoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val displayName: String,
    val fileName: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val dateAdded: Long,
    val mediaStoreId: Long? = null
)