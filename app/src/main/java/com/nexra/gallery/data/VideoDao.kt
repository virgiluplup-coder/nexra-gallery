package com.nexra.gallery.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoDao {
    @Query("SELECT * FROM videos ORDER BY dateAdded DESC")
    fun getAll(): Flow<List<VideoEntity>>

    @Insert
    suspend fun insert(video: VideoEntity): Long

    @Query("DELETE FROM videos WHERE id = :id")
    suspend fun deleteById(id: Long)
}