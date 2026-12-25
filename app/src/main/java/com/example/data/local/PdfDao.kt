package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PdfDao {
    @Query("SELECT * FROM documents WHERE isTrashed = 0 ORDER BY isFolder DESC, createdAt DESC")
    fun getAllActiveDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE isTrashed = 0 AND isFolder = 0 AND lastOpenedAt IS NOT NULL ORDER BY lastOpenedAt DESC")
    fun getRecentDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE isTrashed = 0 AND isFolder = 0 AND isBookmarked = 1 ORDER BY createdAt DESC")
    fun getBookmarkedDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE isTrashed = 1 ORDER BY trashedAt DESC")
    fun getTrashedDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    suspend fun getDocumentById(id: Long): DocumentEntity?

    @Query("SELECT COUNT(*) FROM documents")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(document: DocumentEntity): Long

    @Update
    suspend fun updateDocument(document: DocumentEntity)

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteDocumentById(id: Long)

    @Query("DELETE FROM documents WHERE isTrashed = 1")
    suspend fun emptyTrash()

    // Page bookmarks
    @Query("SELECT * FROM page_bookmarks ORDER BY createdAt DESC")
    fun getAllPageBookmarks(): Flow<List<PageBookmarkEntity>>

    @Query("SELECT * FROM page_bookmarks WHERE documentId = :documentId ORDER BY pageIndex ASC")
    fun getPageBookmarksForDocument(documentId: Long): Flow<List<PageBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPageBookmark(bookmark: PageBookmarkEntity): Long

    @Query("DELETE FROM page_bookmarks WHERE documentId = :documentId AND pageIndex = :pageIndex")
    suspend fun deletePageBookmark(documentId: Long, pageIndex: Int)

    @Query("DELETE FROM page_bookmarks WHERE id = :id")
    suspend fun deletePageBookmarkById(id: Long)

    // Signatures
    @Query("SELECT * FROM signatures ORDER BY createdAt DESC")
    fun getAllSignatures(): Flow<List<SignatureEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSignature(signature: SignatureEntity): Long

    @Query("DELETE FROM signatures WHERE id = :id")
    suspend fun deleteSignatureById(id: Long)
}
