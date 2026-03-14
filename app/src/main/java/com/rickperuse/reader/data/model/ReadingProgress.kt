package com.rickperuse.reader.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reading_progress")
data class ReadingProgress(
    @PrimaryKey val documentId: String,
    val fileName: String,
    val currentPage: Int,
    val totalPages: Int,
    val internalPath: String = "",  // Path to PDF saved in app internal storage
    val lastReadAt: Long = System.currentTimeMillis()
) {
    val percentComplete: Float
        get() = if (totalPages > 0) (currentPage + 1).toFloat() / totalPages * 100 else 0f
}
