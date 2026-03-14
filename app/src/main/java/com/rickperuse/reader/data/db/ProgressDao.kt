package com.rickperuse.reader.data.db

import androidx.room.*
import com.rickperuse.reader.data.model.ReadingProgress
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressDao {
    @Query("SELECT * FROM reading_progress ORDER BY lastReadAt DESC")
    fun getAllProgress(): Flow<List<ReadingProgress>>

    @Query("SELECT * FROM reading_progress WHERE documentId = :docId")
    suspend fun getProgress(docId: String): ReadingProgress?

    @Upsert
    suspend fun upsert(progress: ReadingProgress)

    @Query("DELETE FROM reading_progress WHERE documentId = :docId")
    suspend fun delete(docId: String)

    @Query("SELECT * FROM reading_progress ORDER BY lastReadAt DESC")
    suspend fun getAllProgressOnce(): List<ReadingProgress>

    @Query("DELETE FROM reading_progress")
    suspend fun deleteAll()
}
