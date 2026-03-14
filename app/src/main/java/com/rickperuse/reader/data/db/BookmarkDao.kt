package com.rickperuse.reader.data.db

import androidx.room.*
import com.rickperuse.reader.data.model.Bookmark
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE documentId = :docId ORDER BY pageIndex ASC")
    fun getBookmarks(docId: String): Flow<List<Bookmark>>

    @Insert
    suspend fun insert(bookmark: Bookmark)

    @Delete
    suspend fun delete(bookmark: Bookmark)

    @Query("DELETE FROM bookmarks WHERE documentId = :docId AND pageIndex = :page")
    suspend fun deleteByPage(docId: String, page: Int)

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE documentId = :docId AND pageIndex = :page)")
    suspend fun isBookmarked(docId: String, page: Int): Boolean

    @Query("DELETE FROM bookmarks WHERE documentId = :docId")
    suspend fun deleteAll(docId: String)
}
