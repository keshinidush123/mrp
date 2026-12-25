package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val filePath: String = "",
    val extension: String = "pdf",
    val mimeType: String = "application/pdf",
    val sizeBytes: Long = 0L,
    val pageCount: Int = 1,
    val folderId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long? = null,
    val isBookmarked: Boolean = false,
    val isLocked: Boolean = false,
    val passwordHash: String? = null,
    val passwordSalt: String? = null,
    val isTrashed: Boolean = false,
    val trashedAt: Long? = null,
    val isFolder: Boolean = false,
)
