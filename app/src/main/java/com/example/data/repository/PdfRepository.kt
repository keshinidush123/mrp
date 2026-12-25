package com.example.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import androidx.core.content.ContextCompat
import com.example.data.local.DocumentEntity
import com.example.data.local.PageBookmarkEntity
import com.example.data.local.PdfDao
import com.example.data.local.SignatureEntity
import com.example.engine.CryptoUtils
import com.example.engine.FormatUtils
import com.example.engine.PdfEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class PdfRepository(
    private val context: Context,
    private val dao: PdfDao,
) {
    private val prefs = context.getSharedPreferences("pdf_reader_prefs", Context.MODE_PRIVATE)

    val allDocuments: Flow<List<DocumentEntity>> = dao.getAllActiveDocuments()
    val recentDocuments: Flow<List<DocumentEntity>> = dao.getRecentDocuments()
    val bookmarkedDocuments: Flow<List<DocumentEntity>> = dao.getBookmarkedDocuments()
    val trashedDocuments: Flow<List<DocumentEntity>> = dao.getTrashedDocuments()
    val allPageBookmarks: Flow<List<PageBookmarkEntity>> = dao.getAllPageBookmarks()
    val allSignatures: Flow<List<SignatureEntity>> = dao.getAllSignatures()

    fun getPageBookmarksFor(documentId: Long): Flow<List<PageBookmarkEntity>> =
        dao.getPageBookmarksForDocument(documentId)

    suspend fun getDocumentById(id: Long): DocumentEntity? = dao.getDocumentById(id)

    fun isFileAccessCompleted(): Boolean = prefs.getBoolean("file_access_completed", false)

    fun setFileAccessCompleted(completed: Boolean) {
        prefs.edit().putBoolean("file_access_completed", completed).apply()
    }

    fun getGrantedTreeUris(): Set<String> = prefs.getStringSet("granted_tree_uris", emptySet()).orEmpty()

    fun addGrantedTreeUri(uriString: String) {
        val next = getGrantedTreeUris().toMutableSet().apply { add(uriString) }
        prefs.edit().putStringSet("granted_tree_uris", next).putBoolean("file_access_completed", true).apply()
    }

    fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE,
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    suspend fun scanAllDeviceFiles(): Int = withContext(Dispatchers.IO) {
        if (!hasAllFilesAccess()) return@withContext 0

        val supportedExts = mapOf(
            "pdf" to "application/pdf",
            "doc" to "application/msword",
            "docx" to "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "xls" to "application/vnd.ms-excel",
            "xlsx" to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "ppt" to "application/vnd.ms-powerpoint",
            "pptx" to "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "txt" to "text/plain",
            "rtf" to "application/rtf",
            "csv" to "text/csv",
        )

        val existingPaths = buildSet {
            dao.getAllActiveDocuments().first().forEach { add(it.filePath) }
            dao.getTrashedDocuments().first().forEach { add(it.filePath) }
        }.toMutableSet()

        val root = Environment.getExternalStorageDirectory() ?: return@withContext 0
        if (!root.exists() || !root.canRead()) return@withContext 0

        val maxFiles = 500
        var addedCount = 0

        suspend fun walk(dir: File, depth: Int) {
            if (depth > 6 || addedCount >= maxFiles) return
            val children = try {
                dir.listFiles()
            } catch (_: Exception) {
                null
            } ?: return

            for (child in children) {
                if (addedCount >= maxFiles) break
                val name = child.name
                if (name.startsWith(".")) continue
                if (child.isDirectory) {
                    val lowerPath = child.absolutePath.lowercase()
                    if (lowerPath.endsWith("/android/data") || lowerPath.endsWith("/android/obb")) {
                        continue
                    }
                    walk(child, depth + 1)
                } else if (child.isFile && child.length() > 0L) {
                    val ext = name.substringAfterLast('.', "").lowercase()
                    val mime = supportedExts[ext] ?: continue
                    val path = child.absolutePath
                    if (path in existingPaths) continue

                    val pages = if (ext == "pdf") PdfEngine.getPageCount(child).coerceAtLeast(1) else 1
                    try {
                        // Insert directly referencing original path so scanning is instant offline
                        dao.insertDocument(
                            DocumentEntity(
                                name = name,
                                filePath = path,
                                extension = ext,
                                mimeType = mime,
                                sizeBytes = child.length(),
                                pageCount = pages,
                                createdAt = child.lastModified().takeIf { it > 0L } ?: System.currentTimeMillis(),
                            )
                        )
                        existingPaths.add(path)
                        addedCount++
                    } catch (_: Exception) {
                        // Skip unreadable or duplicate entries gracefully
                    }
                }
            }
        }

        walk(root, 0)
        setFileAccessCompleted(true)
        addedCount
    }

    suspend fun scanDocumentTree(treeUri: Uri): Int = withContext(Dispatchers.IO) {
        val supportedExts = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "rtf", "csv")
        val existingKeys = dao.getAllActiveDocuments().first()
            .filter { !it.isFolder }
            .map { "${it.name.lowercase()}_${it.sizeBytes}" }
            .toMutableSet()

        var importedCount = 0
        val resolver = context.contentResolver
        val dir = PdfEngine.getDocumentsDir(context)

        suspend fun walk(parentDocId: String, depth: Int) {
            if (depth > 4 || importedCount >= 150) return
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
            )
            try {
                resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    while (cursor.moveToNext() && importedCount < 150) {
                        val docId = cursor.getString(0) ?: continue
                        val displayName = cursor.getString(1) ?: continue
                        val mimeType = cursor.getString(2) ?: "application/octet-stream"
                        val size = if (!cursor.isNull(3)) cursor.getLong(3) else 0L

                        if (mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                            walk(docId, depth + 1)
                            continue
                        }
                        val ext = displayName.substringAfterLast('.', "").lowercase()
                        if (ext !in supportedExts) continue

                        val key = "${displayName.lowercase()}_$size"
                        if (key in existingKeys) continue

                        // Guard against copying giant (>60MB) binaries automatically
                        if (size > 60L * 1024 * 1024) continue

                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        val target = PdfEngine.uniqueOutputFile(dir, displayName)
                        val copied = try {
                            resolver.openInputStream(docUri)?.use { input ->
                                FileOutputStream(target).use { output -> input.copyTo(output) }
                            } != null
                        } catch (_: Exception) {
                            false
                        }
                        if (!copied || !target.exists()) {
                            target.delete()
                            continue
                        }
                        val actualSize = target.length()
                        val pages = if (ext == "pdf") PdfEngine.getPageCount(target).coerceAtLeast(1) else 1
                        dao.insertDocument(
                            DocumentEntity(
                                name = displayName,
                                filePath = target.absolutePath,
                                extension = ext,
                                mimeType = mimeType,
                                sizeBytes = actualSize,
                                pageCount = pages,
                            )
                        )
                        existingKeys.add(key)
                        existingKeys.add("${displayName.lowercase()}_$actualSize")
                        importedCount++
                    }
                }
            } catch (_: Exception) {
                // Skip unreadable folders gracefully
            }
        }

        try {
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            walk(rootDocId, 0)
        } catch (_: Exception) {
            return@withContext 0
        }
        importedCount
    }

    suspend fun seedInitialSampleIfEmpty() = withContext(Dispatchers.IO) {
        if (dao.countAll() > 0) return@withContext
        val dir = PdfEngine.getDocumentsDir(context)

        val guideFile = PdfEngine.uniqueOutputFile(dir, "Welcome_Guide.pdf")
        val guideBody = """
            Welcome to J72!

            Everything works 100% offline directly on your device — no login, no cloud upload, complete privacy.

            • Read & Zoom: Smooth vertical continuous scroll with pinch-to-zoom, sepia/night reading modes, and per-page bookmarks.
            • Create PDF: Choose Blank, Line, Grid, or Graph paper in A3, A4, A5, B4, B5, Letter, or Legal size.
            • Edit & Annotate: Highlight, draw doodles, add text, insert images, draw & place signatures, and fill out forms.
            • All-in-One Toolbox: Merge, Split, Compress, Watermark, Lock/Unlock, Image to PDF, ID Card, Scan, PDF to Image & Long Image.

            ગુજરાતી, हिन्दी, અને English સહિત તમામ Unicode ભાષાઓ સંપૂર્ણ સપોર્ટ કરે છે!
            आप अपनी फ़ाइलें यहाँ आसानी से आयात, पढ़, संपादित और शेयर कर सकते हैं।
        """.trimIndent()
        val pages = PdfEngine.createTextPdf(guideFile, "J72", guideBody, fontSizeSp = 13.5f)
        if (pages > 0 && guideFile.exists()) {
            dao.insertDocument(
                DocumentEntity(
                    name = "Welcome_Guide.pdf",
                    filePath = guideFile.absolutePath,
                    extension = "pdf",
                    mimeType = "application/pdf",
                    sizeBytes = guideFile.length(),
                    pageCount = pages,
                    lastOpenedAt = System.currentTimeMillis(),
                    isBookmarked = true,
                )
            )
        }
    }

    suspend fun importUri(uri: Uri, folderId: Long? = null): DocumentEntity? = withContext(Dispatchers.IO) {
        try {
            val rawName = FormatUtils.queryDisplayName(context, uri) ?: "Imported_${System.currentTimeMillis()}.pdf"
            val ext = rawName.substringAfterLast('.', "pdf").lowercase()
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            val dir = PdfEngine.getDocumentsDir(context)
            val target = PdfEngine.uniqueOutputFile(dir, rawName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(target).use { output -> input.copyTo(output) }
            } ?: return@withContext null

            val pages = if (ext == "pdf") PdfEngine.getPageCount(target).coerceAtLeast(1) else 1
            val entity = DocumentEntity(
                name = target.name,
                filePath = target.absolutePath,
                extension = ext,
                mimeType = mime,
                sizeBytes = target.length(),
                pageCount = pages,
                folderId = folderId,
            )
            val id = dao.insertDocument(entity)
            entity.copy(id = id)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun registerGeneratedPdf(
        file: File,
        pageCount: Int,
        folderId: Long? = null,
        openNow: Boolean = false,
    ): DocumentEntity {
        val now = System.currentTimeMillis()
        val ext = file.extension.ifBlank { "pdf" }.lowercase()
        val mime = when (ext) {
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "doc" -> "application/msword"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "ppt" -> "application/vnd.ms-powerpoint"
            "txt" -> "text/plain"
            else -> "application/pdf"
        }
        val entity = DocumentEntity(
            name = file.name,
            filePath = file.absolutePath,
            extension = ext,
            mimeType = mime,
            sizeBytes = file.length(),
            pageCount = pageCount.coerceAtLeast(1),
            folderId = folderId,
            createdAt = now,
            lastOpenedAt = if (openNow) now else null,
        )
        val id = dao.insertDocument(entity)
        return entity.copy(id = id)
    }

    suspend fun createFolder(name: String, parentFolderId: Long? = null): DocumentEntity {
        val entity = DocumentEntity(
            name = name.trim().ifBlank { "New folder" },
            extension = "",
            mimeType = "inode/directory",
            sizeBytes = 0L,
            pageCount = 0,
            folderId = parentFolderId,
            isFolder = true,
        )
        val id = dao.insertDocument(entity)
        return entity.copy(id = id)
    }

    suspend fun markOpened(document: DocumentEntity) {
        dao.updateDocument(document.copy(lastOpenedAt = System.currentTimeMillis()))
    }

    suspend fun toggleBookmark(document: DocumentEntity) {
        dao.updateDocument(document.copy(isBookmarked = !document.isBookmarked))
    }

    suspend fun renameDocument(document: DocumentEntity, newName: String): DocumentEntity =
        withContext(Dispatchers.IO) {
            val trimmed = newName.trim()
            if (trimmed.isEmpty()) return@withContext document
            if (document.isFolder) {
                val updated = document.copy(name = trimmed)
                dao.updateDocument(updated)
                return@withContext updated
            }
            val oldFile = File(document.filePath)
            val desired = FormatUtils.sanitizeFileName(trimmed, document.extension.ifBlank { "pdf" })
            val newFile = if (oldFile.exists()) {
                val dest = PdfEngine.uniqueOutputFile(oldFile.parentFile ?: PdfEngine.getDocumentsDir(context), desired)
                if (oldFile.renameTo(dest)) dest else oldFile
            } else oldFile
            val updated = document.copy(name = newFile.name, filePath = newFile.absolutePath)
            dao.updateDocument(updated)
            updated
        }

    suspend fun moveToTrash(document: DocumentEntity) {
        dao.updateDocument(document.copy(isTrashed = true, trashedAt = System.currentTimeMillis()))
    }

    suspend fun restoreFromTrash(document: DocumentEntity) {
        dao.updateDocument(document.copy(isTrashed = false, trashedAt = null))
    }

    private fun isAppOwnedFile(path: String): Boolean {
        return try {
            val appDocs = PdfEngine.getDocumentsDir(context).canonicalPath
            File(path).canonicalPath.startsWith(appDocs)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun deletePermanently(document: DocumentEntity) = withContext(Dispatchers.IO) {
        if (!document.isFolder && document.filePath.isNotBlank() && isAppOwnedFile(document.filePath)) {
            File(document.filePath).delete()
        }
        dao.deleteDocumentById(document.id)
    }

    suspend fun emptyTrash(trashed: List<DocumentEntity>) = withContext(Dispatchers.IO) {
        trashed.forEach { doc ->
            if (!doc.isFolder && doc.filePath.isNotBlank() && isAppOwnedFile(doc.filePath)) {
                File(doc.filePath).delete()
            }
        }
        dao.emptyTrash()
    }

    suspend fun lockDocument(document: DocumentEntity, password: String): Boolean =
        withContext(Dispatchers.IO) {
            val file = File(document.filePath)
            if (!file.exists()) return@withContext false
            val salt = CryptoUtils.generateSalt()
            val hash = CryptoUtils.hashPassword(password, salt)
            val ok = CryptoUtils.encryptFile(file, password, salt)
            if (ok) {
                dao.updateDocument(
                    document.copy(
                        isLocked = true,
                        passwordHash = hash,
                        passwordSalt = salt,
                        sizeBytes = file.length(),
                    )
                )
            }
            ok
        }

    suspend fun unlockDocument(document: DocumentEntity, password: String): Boolean =
        withContext(Dispatchers.IO) {
            val salt = document.passwordSalt ?: return@withContext false
            val expectedHash = document.passwordHash ?: return@withContext false
            if (CryptoUtils.hashPassword(password, salt) != expectedHash) return@withContext false
            val file = File(document.filePath)
            if (!file.exists()) return@withContext false
            val temp = File(context.cacheDir, "unlock_${System.currentTimeMillis()}.pdf")
            val ok = CryptoUtils.decryptFileTo(file, temp, password, salt)
            if (ok) {
                temp.copyTo(file, overwrite = true)
                temp.delete()
                dao.updateDocument(
                    document.copy(
                        isLocked = false,
                        passwordHash = null,
                        passwordSalt = null,
                        sizeBytes = file.length(),
                    )
                )
            } else {
                temp.delete()
            }
            ok
        }

    suspend fun decryptToTempCopy(document: DocumentEntity, password: String): File? =
        withContext(Dispatchers.IO) {
            val salt = document.passwordSalt ?: return@withContext null
            val expectedHash = document.passwordHash ?: return@withContext null
            if (CryptoUtils.hashPassword(password, salt) != expectedHash) return@withContext null
            val file = File(document.filePath)
            if (!file.exists()) return@withContext null
            val temp = File(context.cacheDir, "view_${document.id}_${System.currentTimeMillis()}.pdf")
            if (CryptoUtils.decryptFileTo(file, temp, password, salt)) temp else {
                temp.delete()
                null
            }
        }

    suspend fun updateFileMetadataAfterOverwrite(document: DocumentEntity) = withContext(Dispatchers.IO) {
        val file = File(document.filePath)
        val count = PdfEngine.getPageCount(file).coerceAtLeast(1)
        dao.updateDocument(document.copy(sizeBytes = file.length(), pageCount = count))
    }

    suspend fun togglePageBookmark(document: DocumentEntity, pageIndex: Int, currentlyBookmarked: Boolean) {
        if (currentlyBookmarked) {
            dao.deletePageBookmark(document.id, pageIndex)
        } else {
            dao.insertPageBookmark(
                PageBookmarkEntity(
                    documentId = document.id,
                    documentName = document.name,
                    pageIndex = pageIndex,
                )
            )
        }
    }

    suspend fun deletePageBookmarkById(id: Long) = dao.deletePageBookmarkById(id)

    suspend fun saveSignature(name: String, file: File) {
        dao.insertSignature(SignatureEntity(name = name, imagePath = file.absolutePath))
    }

    suspend fun deleteSignature(signature: SignatureEntity) = withContext(Dispatchers.IO) {
        File(signature.imagePath).delete()
        dao.deleteSignatureById(signature.id)
    }
}
