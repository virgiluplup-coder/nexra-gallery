package com.nexra.gallery.repo

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.nexra.gallery.data.AppDatabase
import com.nexra.gallery.data.VideoEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class VideoRepository(private val context: Context) {

    private val dao = AppDatabase.get(context).videoDao()

    private val videoDir: File
        get() = File(context.filesDir, "videos").apply { mkdirs() }

    fun getAll(): Flow<List<VideoEntity>> = dao.getAll()

    fun fileFor(video: VideoEntity): File = File(videoDir, video.fileName)

    suspend fun importFromUri(uri: Uri): VideoEntity? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver

        var displayName = "video_${System.currentTimeMillis()}.mp4"
        resolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx)?.let { displayName = it }
            }
        }

        val safeName = "v_${System.currentTimeMillis()}_${displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}"
        val dest = File(videoDir, safeName)

        val input = resolver.openInputStream(uri) ?: return@withContext null
        input.use { ins ->
            dest.outputStream().use { outs -> ins.copyTo(outs) }
        }

        val durationMs = extractDuration(uri)
        val mediaStoreId = extractMediaStoreId(uri)

        val entity = VideoEntity(
            displayName = displayName,
            fileName = safeName,
            sizeBytes = dest.length(),
            durationMs = durationMs,
            dateAdded = System.currentTimeMillis(),
            mediaStoreId = mediaStoreId
        )
        val id = dao.insert(entity)
        entity.copy(id = id)
    }

    suspend fun deleteFromApp(video: VideoEntity) = withContext(Dispatchers.IO) {
        fileFor(video).delete()
        dao.deleteById(video.id)
    }

    suspend fun deleteFromDevice(video: VideoEntity): Boolean = withContext(Dispatchers.IO) {
        val id = video.mediaStoreId ?: return@withContext false
        val uri = ContentUris.withAppendedId(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id
        )
        return@withContext try {
            val deleted = context.contentResolver.delete(uri, null, null)
            deleted > 0
        } catch (e: SecurityException) {
            false
        }
    }

    private fun extractDuration(uri: Uri): Long {
        return try {
            val mmr = android.media.MediaMetadataRetriever()
            mmr.setDataSource(context, uri)
            val d = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
            mmr.release()
            d?.toLongOrNull() ?: 0L
        } catch (e: Exception) { 0L }
    }

    private fun extractMediaStoreId(uri: Uri): Long? {
        return try {
            if (uri.authority?.contains("media") == true) {
                ContentUris.parseId(uri)
            } else null
        } catch (e: Exception) { null }
    }
}