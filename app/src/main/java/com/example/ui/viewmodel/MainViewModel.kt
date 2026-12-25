package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.DocumentEntity
import com.example.data.local.PageBookmarkEntity
import com.example.data.local.SignatureEntity
import com.example.data.model.BottomNavTab
import com.example.data.model.CompressionLevel
import com.example.data.model.FileCategory
import com.example.data.model.PageColorOption
import com.example.data.model.PageOrientation
import com.example.data.model.PageSizeOption
import com.example.data.model.PageStyle
import com.example.data.model.ReadingTheme
import com.example.data.model.SortOption
import com.example.data.model.WatermarkPosition
import com.example.data.repository.PdfRepository
import com.example.engine.PageEditSpec
import com.example.engine.PageOverlayItem
import com.example.engine.PdfEngine
import com.example.engine.SystemActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

sealed interface UiEvent {
    data class Toast(
        val message: String,
        val undoDocument: DocumentEntity? = null,
        val openDocument: DocumentEntity? = null,
        val shareFile: File? = null,
        val shareMime: String = "application/pdf",
    ) : UiEvent
    data class OpenReader(val document: DocumentEntity, val tempDecryptedPath: String? = null, val initialPage: Int = 0) : UiEvent
}

class MainViewModel(
    application: Application,
    private val repository: PdfRepository,
) : AndroidViewModel(application) {

    val allDocuments: StateFlow<List<DocumentEntity>> = repository.allDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentDocuments: StateFlow<List<DocumentEntity>> = repository.recentDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarkedDocuments: StateFlow<List<DocumentEntity>> = repository.bookmarkedDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashedDocuments: StateFlow<List<DocumentEntity>> = repository.trashedDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPageBookmarks: StateFlow<List<PageBookmarkEntity>> = repository.allPageBookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val signatures: StateFlow<List<SignatureEntity>> = repository.allSignatures
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isInitialLoading = MutableStateFlow(true)
    val isInitialLoading: StateFlow<Boolean> = _isInitialLoading.asStateFlow()

    private val _selectedTab = MutableStateFlow(BottomNavTab.ALL_FILES)
    val selectedTab: StateFlow<BottomNavTab> = _selectedTab.asStateFlow()

    private val _selectedCategory = MutableStateFlow(FileCategory.ALL)
    val selectedCategory: StateFlow<FileCategory> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.DATE_DESC)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _currentFolderId = MutableStateFlow<Long?>(null)
    val currentFolderId: StateFlow<Long?> = _currentFolderId.asStateFlow()

    private val _readingTheme = MutableStateFlow(ReadingTheme.LIGHT)
    val readingTheme: StateFlow<ReadingTheme> = _readingTheme.asStateFlow()

    private val _darkMode = MutableStateFlow(false)
    val darkMode: StateFlow<Boolean> = _darkMode.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _isScanningFolder = MutableStateFlow(false)
    val isScanningFolder: StateFlow<Boolean> = _isScanningFolder.asStateFlow()

    private val _fileAccessCompleted = MutableStateFlow(
        repository.hasAllFilesAccess() || repository.isFileAccessCompleted()
    )
    val fileAccessCompleted: StateFlow<Boolean> = _fileAccessCompleted.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            if (repository.hasAllFilesAccess()) {
                _isScanningFolder.value = true
                repository.scanAllDeviceFiles()
                repository.seedInitialSampleIfEmpty()
                _fileAccessCompleted.value = true
                _isScanningFolder.value = false
            } else if (_fileAccessCompleted.value) {
                repository.seedInitialSampleIfEmpty()
            }
            delay(220)
            _isInitialLoading.value = false
        }
    }

    fun hasAllFilesAccess(): Boolean = repository.hasAllFilesAccess()

    fun onAllFilesPermissionGranted() {
        if (_isScanningFolder.value) return
        viewModelScope.launch {
            _isScanningFolder.value = true
            val found = repository.scanAllDeviceFiles()
            repository.seedInitialSampleIfEmpty()
            _fileAccessCompleted.value = true
            _isScanningFolder.value = false
            _events.emit(
                UiEvent.Toast(
                    if (found > 0) "Loaded $found files automatically" else "All files scanned — ready to use",
                )
            )
        }
    }

    fun refreshDeviceFiles() {
        if (_isScanningFolder.value) return
        viewModelScope.launch {
            _isScanningFolder.value = true
            val found = repository.scanAllDeviceFiles()
            _isScanningFolder.value = false
            _events.emit(
                UiEvent.Toast(
                    if (found > 0) "Found $found new file(s)" else "All files are up to date",
                )
            )
        }
    }

    fun grantFolderAccess(treeUri: Uri) {
        viewModelScope.launch {
            _isScanningFolder.value = true
            repository.addGrantedTreeUri(treeUri.toString())
            val found = repository.scanDocumentTree(treeUri)
            repository.seedInitialSampleIfEmpty()
            _fileAccessCompleted.value = true
            _isScanningFolder.value = false
            _events.emit(
                UiEvent.Toast(
                    if (found > 0) "Loaded $found files offline" else "Folder access granted — ready to use",
                )
            )
        }
    }

    fun rescanGrantedFolders() {
        if (repository.hasAllFilesAccess()) {
            refreshDeviceFiles()
            return
        }
        val uris = repository.getGrantedTreeUris()
        if (uris.isEmpty()) {
            viewModelScope.launch {
                _events.emit(UiEvent.Toast("Grant file access first to scan files"))
            }
            return
        }
        viewModelScope.launch {
            _isScanningFolder.value = true
            var total = 0
            for (u in uris) {
                total += repository.scanDocumentTree(Uri.parse(u))
            }
            _isScanningFolder.value = false
            _events.emit(
                UiEvent.Toast(
                    if (total > 0) "Found $total new file(s)" else "All files are up to date",
                )
            )
        }
    }

    fun skipFileAccessGate() {
        viewModelScope.launch {
            repository.setFileAccessCompleted(true)
            repository.seedInitialSampleIfEmpty()
            _fileAccessCompleted.value = true
        }
    }

    fun selectTab(tab: BottomNavTab) {
        _selectedTab.value = tab
    }

    fun selectCategory(category: FileCategory) {
        _selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun openFolder(folderId: Long?) {
        _currentFolderId.value = folderId
    }

    fun toggleDarkMode() {
        _darkMode.value = !_darkMode.value
    }

    fun cycleReadingTheme() {
        _readingTheme.value = when (_readingTheme.value) {
            ReadingTheme.LIGHT -> ReadingTheme.SEPIA
            ReadingTheme.SEPIA -> ReadingTheme.NIGHT
            ReadingTheme.NIGHT -> ReadingTheme.LIGHT
        }
    }

    fun setReadingTheme(theme: ReadingTheme) {
        _readingTheme.value = theme
    }

    fun filterAndSort(
        list: List<DocumentEntity>,
        category: FileCategory,
        query: String,
        sort: SortOption,
        folderFilter: Long? = null,
        applyFolderFilter: Boolean = false,
        showRecentlyAddedOnly: Boolean = false,
    ): List<DocumentEntity> {
        val q = query.trim().lowercase()
        val weekAgo = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
        return list
            .filter { doc ->
                val matchesQuery = q.isEmpty() || doc.name.lowercase().contains(q)
                val matchesCat = doc.isFolder || category.matches(doc.extension)
                val matchesFolder = if (applyFolderFilter && q.isEmpty() && !showRecentlyAddedOnly) {
                    doc.folderId == folderFilter
                } else true
                val matchesRecent = if (showRecentlyAddedOnly) {
                    !doc.isFolder && doc.createdAt >= weekAgo
                } else true
                matchesQuery && matchesCat && matchesFolder && matchesRecent
            }
            .let { filtered ->
                val folders = filtered.filter { it.isFolder }
                val files = filtered.filter { !it.isFolder }
                val sortedFiles = when (sort) {
                    SortOption.DATE_DESC -> files.sortedByDescending { it.createdAt }
                    SortOption.DATE_ASC -> files.sortedBy { it.createdAt }
                    SortOption.NAME_ASC -> files.sortedBy { it.name.lowercase() }
                    SortOption.NAME_DESC -> files.sortedByDescending { it.name.lowercase() }
                    SortOption.SIZE_DESC -> files.sortedByDescending { it.sizeBytes }
                }
                folders.sortedBy { it.name.lowercase() } + sortedFiles
            }
    }

    fun importFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isProcessing.value = true
            var importedCount = 0
            var lastDoc: DocumentEntity? = null
            for (uri in uris) {
                val doc = repository.importUri(uri, _currentFolderId.value)
                if (doc != null) {
                    importedCount++
                    lastDoc = doc
                }
            }
            _isProcessing.value = false
            if (importedCount > 0) {
                _events.emit(
                    UiEvent.Toast(
                        message = if (importedCount == 1) "Imported ${lastDoc?.name}" else "Imported $importedCount files",
                        openDocument = if (importedCount == 1) lastDoc else null,
                    )
                )
            } else {
                _events.emit(UiEvent.Toast("Could not import selected file(s)"))
            }
        }
    }

    fun createFolder(name: String) {
        viewModelScope.launch {
            repository.createFolder(name, _currentFolderId.value)
            _events.emit(UiEvent.Toast("Folder \"$name\" created"))
        }
    }

    fun markDocumentOpened(doc: DocumentEntity) {
        viewModelScope.launch {
            repository.markOpened(doc)
        }
    }

    fun openDocument(doc: DocumentEntity, initialPage: Int = 0) {
        viewModelScope.launch {
            if (doc.isFolder) {
                _currentFolderId.value = doc.id
                return@launch
            }
            val ext = doc.extension.lowercase()
            if (ext in setOf("docx", "txt", "csv", "rtf")) {
                _isProcessing.value = true
                val preview = PdfEngine.buildReadablePreviewPdf(
                    context = getApplication(),
                    sourceFile = File(doc.filePath),
                    docId = doc.id,
                    displayName = doc.name,
                    extension = ext,
                )
                _isProcessing.value = false
                if (preview != null) {
                    repository.markOpened(doc)
                    _events.emit(UiEvent.OpenReader(doc, tempDecryptedPath = preview.absolutePath, initialPage = initialPage))
                } else {
                    _events.emit(UiEvent.Toast("Could not open this ${ext.uppercase()} file directly"))
                }
                return@launch
            }
            repository.markOpened(doc)
            _events.emit(UiEvent.OpenReader(doc, initialPage = initialPage))
        }
    }

    fun unlockForReading(doc: DocumentEntity, password: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val temp = repository.decryptToTempCopy(doc, password)
            if (temp != null) {
                repository.markOpened(doc)
                onResult(true)
                _events.emit(UiEvent.OpenReader(doc, tempDecryptedPath = temp.absolutePath))
            } else {
                onResult(false)
            }
        }
    }

    fun toggleBookmark(doc: DocumentEntity) {
        viewModelScope.launch {
            repository.toggleBookmark(doc)
            val msg = if (!doc.isBookmarked) "Added to Bookmarks" else "Removed from Bookmarks"
            _events.emit(UiEvent.Toast(msg))
        }
    }

    fun togglePageBookmark(doc: DocumentEntity, pageIndex: Int, currentlyBookmarked: Boolean) {
        viewModelScope.launch {
            repository.togglePageBookmark(doc, pageIndex, currentlyBookmarked)
            val msg = if (!currentlyBookmarked) "Page ${pageIndex + 1} bookmarked" else "Page bookmark removed"
            _events.emit(UiEvent.Toast(msg))
        }
    }

    fun deletePageBookmark(id: Long) {
        viewModelScope.launch { repository.deletePageBookmarkById(id) }
    }

    fun pageBookmarksFor(documentId: Long) = repository.getPageBookmarksFor(documentId)

    fun renameDocument(doc: DocumentEntity, newName: String, onDone: (DocumentEntity) -> Unit = {}) {
        viewModelScope.launch {
            val updated = repository.renameDocument(doc, newName)
            onDone(updated)
            _events.emit(UiEvent.Toast("Renamed to ${updated.name}"))
        }
    }

    fun moveToTrash(doc: DocumentEntity) {
        viewModelScope.launch {
            repository.moveToTrash(doc)
            _events.emit(UiEvent.Toast("Moved to Recycle Bin", undoDocument = doc))
        }
    }

    fun restoreFromTrash(doc: DocumentEntity) {
        viewModelScope.launch {
            repository.restoreFromTrash(doc)
            _events.emit(UiEvent.Toast("Restored ${doc.name}"))
        }
    }

    fun deletePermanently(doc: DocumentEntity) {
        viewModelScope.launch {
            repository.deletePermanently(doc)
            _events.emit(UiEvent.Toast("Permanently deleted"))
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repository.emptyTrash(trashedDocuments.value)
            _events.emit(UiEvent.Toast("Recycle Bin emptied"))
        }
    }

    fun lockDocument(doc: DocumentEntity, password: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isProcessing.value = true
            val ok = repository.lockDocument(doc, password)
            _isProcessing.value = false
            onDone(ok)
            _events.emit(UiEvent.Toast(if (ok) "Locked ${doc.name}" else "Failed to lock file"))
        }
    }

    fun unlockDocument(doc: DocumentEntity, password: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isProcessing.value = true
            val ok = repository.unlockDocument(doc, password)
            _isProcessing.value = false
            onDone(ok)
            _events.emit(UiEvent.Toast(if (ok) "Unlocked ${doc.name}" else "Incorrect password"))
        }
    }

    fun createStyledPdf(
        fileName: String,
        pageStyle: PageStyle,
        pageSize: PageSizeOption,
        pageColor: PageColorOption,
        orientation: PageOrientation,
        pageCount: Int,
        onCreated: (DocumentEntity) -> Unit,
    ) {
        viewModelScope.launch {
            _isProcessing.value = true
            val dir = PdfEngine.getDocumentsDir(getApplication())
            val outFile = PdfEngine.uniqueOutputFile(dir, fileName.ifBlank { "New_Document.pdf" })
            val ok = PdfEngine.createStyledPdf(outFile, pageStyle, pageSize, pageColor, orientation, pageCount)
            _isProcessing.value = false
            if (ok) {
                val entity = repository.registerGeneratedPdf(outFile, pageCount, _currentFolderId.value, openNow = true)
                onCreated(entity)
            } else {
                _events.emit(UiEvent.Toast("Failed to create PDF"))
            }
        }
    }

    fun createTextPdf(
        fileName: String,
        title: String,
        body: String,
        fontSizeSp: Float,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _isProcessing.value = true
            val dir = PdfEngine.getDocumentsDir(getApplication())
            val outFile = PdfEngine.uniqueOutputFile(dir, fileName.ifBlank { "Text_${System.currentTimeMillis()}.pdf" })
            val pages = PdfEngine.createTextPdf(outFile, title, body, fontSizeSp)
            _isProcessing.value = false
            if (pages > 0) {
                val entity = repository.registerGeneratedPdf(outFile, pages, _currentFolderId.value)
                _events.emit(UiEvent.Toast("Saved ${entity.name}", openDocument = entity, shareFile = outFile))
                onDone()
            } else {
                _events.emit(UiEvent.Toast("Could not generate PDF"))
            }
        }
    }

    fun imagesToPdf(
        uris: List<Uri>,
        outputName: String,
        isScan: Boolean = false,
        onDone: () -> Unit,
    ) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isProcessing.value = true
            val dir = PdfEngine.getDocumentsDir(getApplication())
            val outFile = PdfEngine.uniqueOutputFile(dir, outputName.ifBlank { "Images_${System.currentTimeMillis()}.pdf" })
            val pages = PdfEngine.imagesToPdf(getApplication(), uris, outFile, applyScanFilter = isScan)
            _isProcessing.value = false
            if (pages > 0) {
                val entity = repository.registerGeneratedPdf(outFile, pages, _currentFolderId.value)
                _events.emit(UiEvent.Toast("Created ${entity.name} ($pages pages)", openDocument = entity, shareFile = outFile))
                onDone()
            } else {
                _events.emit(UiEvent.Toast("Could not convert images"))
            }
        }
    }

    fun idCardToPdf(frontUri: Uri?, backUri: Uri?, outputName: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _isProcessing.value = true
            val dir = PdfEngine.getDocumentsDir(getApplication())
            val outFile = PdfEngine.uniqueOutputFile(dir, outputName.ifBlank { "IDCard_${System.currentTimeMillis()}.pdf" })
            val ok = PdfEngine.idCardToPdf(getApplication(), frontUri, backUri, outFile)
            _isProcessing.value = false
            if (ok) {
                val entity = repository.registerGeneratedPdf(outFile, 1, _currentFolderId.value)
                _events.emit(UiEvent.Toast("Created ${entity.name}", openDocument = entity, shareFile = outFile))
                onDone()
            } else {
                _events.emit(UiEvent.Toast("Select at least one side of the ID card"))
            }
        }
    }

    fun mergePdfs(docs: List<DocumentEntity>, outputName: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _isProcessing.value = true
            val dir = PdfEngine.getDocumentsDir(getApplication())
            val outFile = PdfEngine.uniqueOutputFile(dir, outputName.ifBlank { "Merged_${System.currentTimeMillis()}.pdf" })
            val pages = PdfEngine.mergePdfs(docs.map { File(it.filePath) }, outFile)
            _isProcessing.value = false
            if (pages > 0) {
                val entity = repository.registerGeneratedPdf(outFile, pages, _currentFolderId.value)
                _events.emit(UiEvent.Toast("Merged into ${entity.name} ($pages pages)", openDocument = entity, shareFile = outFile))
                onDone()
            } else {
                _events.emit(UiEvent.Toast("Could not merge PDFs"))
            }
        }
    }

    fun splitPdfByRange(doc: DocumentEntity, rangeText: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _isProcessing.value = true
            val src = File(doc.filePath)
            val total = PdfEngine.getPageCount(src)
            val indices = PdfEngine.parsePageRange(rangeText, total)
            if (indices.isEmpty()) {
                _isProcessing.value = false
                _events.emit(UiEvent.Toast("Invalid page range (1–$total)"))
                return@launch
            }
            val dir = PdfEngine.getDocumentsDir(getApplication())
            val base = doc.name.substringBeforeLast('.')
            val outFile = PdfEngine.uniqueOutputFile(dir, "${base}_split.pdf")
            val count = PdfEngine.splitPdfByPages(src, indices, outFile)
            _isProcessing.value = false
            if (count > 0) {
                val entity = repository.registerGeneratedPdf(outFile, count, _currentFolderId.value)
                _events.emit(UiEvent.Toast("Split saved: ${entity.name}", openDocument = entity, shareFile = outFile))
                onDone()
            } else {
                _events.emit(UiEvent.Toast("Split failed"))
            }
        }
    }

    fun splitPdfEveryPage(doc: DocumentEntity, onDone: () -> Unit) {
        viewModelScope.launch {
            _isProcessing.value = true
            val src = File(doc.filePath)
            val total = PdfEngine.getPageCount(src)
            val dir = PdfEngine.getDocumentsDir(getApplication())
            val base = doc.name.substringBeforeLast('.')
            var created = 0
            for (i in 0 until total) {
                val outFile = PdfEngine.uniqueOutputFile(dir, "${base}_p${i + 1}.pdf")
                val c = PdfEngine.splitPdfByPages(src, listOf(i), outFile)
                if (c > 0) {
                    repository.registerGeneratedPdf(outFile, 1, _currentFolderId.value)
                    created++
                }
            }
            _isProcessing.value = false
            _events.emit(UiEvent.Toast("Created $created single-page PDFs"))
            if (created > 0) onDone()
        }
    }

    fun compressPdf(doc: DocumentEntity, level: CompressionLevel, onDone: () -> Unit) {
        viewModelScope.launch {
            _isProcessing.value = true
            val src = File(doc.filePath)
            val dir = PdfEngine.getDocumentsDir(getApplication())
            val base = doc.name.substringBeforeLast('.')
            val outFile = PdfEngine.uniqueOutputFile(dir, "${base}_compressed.pdf")
            val pages = PdfEngine.compressPdf(src, outFile, level)
            _isProcessing.value = false
            if (pages > 0) {
                val savedPct = if (src.length() > 0) {
                    (((src.length() - outFile.length()).toFloat() / src.length()) * 100).toInt().coerceAtLeast(0)
                } else 0
                val entity = repository.registerGeneratedPdf(outFile, pages, _currentFolderId.value)
                _events.emit(
                    UiEvent.Toast(
                        "Compressed (${savedPct}% smaller): ${entity.name}",
                        openDocument = entity,
                        shareFile = outFile,
                    )
                )
                onDone()
            } else {
                _events.emit(UiEvent.Toast("Compression failed"))
            }
        }
    }

    fun addWatermark(
        doc: DocumentEntity,
        text: String,
        opacity: Float,
        position: WatermarkPosition,
        colorArgb: Int,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _isProcessing.value = true
            val src = File(doc.filePath)
            val dir = PdfEngine.getDocumentsDir(getApplication())
            val base = doc.name.substringBeforeLast('.')
            val outFile = PdfEngine.uniqueOutputFile(dir, "${base}_watermarked.pdf")
            val pages = PdfEngine.addWatermark(src, outFile, text, opacity, position, colorArgb)
            _isProcessing.value = false
            if (pages > 0) {
                val entity = repository.registerGeneratedPdf(outFile, pages, _currentFolderId.value)
                _events.emit(UiEvent.Toast("Watermark added: ${entity.name}", openDocument = entity, shareFile = outFile))
                onDone()
            } else {
                _events.emit(UiEvent.Toast("Could not add watermark"))
            }
        }
    }

    fun managePages(doc: DocumentEntity, specs: List<PageEditSpec>, saveAsCopy: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            _isProcessing.value = true
            val src = File(doc.filePath)
            val dir = PdfEngine.getDocumentsDir(getApplication())
            val base = doc.name.substringBeforeLast('.')
            val target = if (saveAsCopy) {
                PdfEngine.uniqueOutputFile(dir, "${base}_edited.pdf")
            } else {
                File(getApplication<Application>().cacheDir, "tmp_pages_${System.currentTimeMillis()}.pdf")
            }
            val count = PdfEngine.rebuildPdfWithSpecs(src, specs, target)
            if (count > 0) {
                if (saveAsCopy) {
                    val entity = repository.registerGeneratedPdf(target, count, _currentFolderId.value)
                    _events.emit(UiEvent.Toast("Saved copy: ${entity.name}", openDocument = entity))
                } else {
                    target.copyTo(src, overwrite = true)
                    target.delete()
                    repository.updateFileMetadataAfterOverwrite(doc)
                    _events.emit(UiEvent.Toast("Pages updated ($count pages)"))
                }
                _isProcessing.value = false
                onDone()
            } else {
                _isProcessing.value = false
                _events.emit(UiEvent.Toast("Could not update pages"))
            }
        }
    }

    fun exportPdfToImages(doc: DocumentEntity, asPng: Boolean, longImage: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            _isProcessing.value = true
            val src = File(doc.filePath)
            val outDir = PdfEngine.getExportDir(getApplication())
            val base = doc.name.substringBeforeLast('.')
            if (longImage) {
                val longFile = PdfEngine.pdfToLongImage(src, outDir, base)
                _isProcessing.value = false
                if (longFile != null) {
                    SystemActions.saveImageToGallery(getApplication(), longFile, longFile.name, true)
                    _events.emit(UiEvent.Toast("Long image saved to Gallery", shareFile = longFile, shareMime = "image/png"))
                    onDone()
                } else {
                    _events.emit(UiEvent.Toast("Failed to stitch long image"))
                }
            } else {
                val files = PdfEngine.pdfToImages(src, outDir, base, asPng)
                files.forEach { f ->
                    SystemActions.saveImageToGallery(getApplication(), f, f.name, asPng)
                }
                _isProcessing.value = false
                if (files.isNotEmpty()) {
                    _events.emit(
                        UiEvent.Toast(
                            "Saved ${files.size} image(s) to Gallery",
                            shareFile = files.first(),
                            shareMime = if (asPng) "image/png" else "image/jpeg",
                        )
                    )
                    onDone()
                } else {
                    _events.emit(UiEvent.Toast("Export failed"))
                }
            }
        }
    }

    fun convertDocToPdf(uri: Uri, onDone: () -> Unit) {
        viewModelScope.launch {
            _isProcessing.value = true
            val ctx = getApplication<Application>()
            val rawName = com.example.engine.FormatUtils.queryDisplayName(ctx, uri) ?: "Document.docx"
            val ext = rawName.substringAfterLast('.', "txt")
            val text = PdfEngine.extractDocxOrText(ctx, uri, ext)
            val dir = PdfEngine.getDocumentsDir(ctx)
            val outName = rawName.substringBeforeLast('.') + ".pdf"
            val outFile = PdfEngine.uniqueOutputFile(dir, outName)
            val pages = PdfEngine.createTextPdf(
                outputFile = outFile,
                title = rawName.substringBeforeLast('.'),
                bodyText = text.ifBlank { "Converted from $rawName\n(Complex layouts and embedded binary objects require rich office conversion.)" },
            )
            _isProcessing.value = false
            if (pages > 0) {
                val entity = repository.registerGeneratedPdf(outFile, pages, _currentFolderId.value)
                _events.emit(UiEvent.Toast("Converted to ${entity.name}", openDocument = entity, shareFile = outFile))
                onDone()
            } else {
                _events.emit(UiEvent.Toast("Conversion failed"))
            }
        }
    }

    fun exportPdfToWordText(doc: DocumentEntity) {
        viewModelScope.launch {
            _isProcessing.value = true
            val ctx = getApplication<Application>()
            val src = File(doc.filePath)
            val outDir = PdfEngine.getDocumentsDir(ctx)
            val base = doc.name.substringBeforeLast('.')
            val outFile = PdfEngine.uniqueOutputFile(outDir, "${base}.docx")
            val ok = PdfEngine.pdfToDocx(src, outFile)
            _isProcessing.value = false
            if (ok) {
                val pages = doc.pageCount.coerceAtLeast(1)
                val entity = repository.registerGeneratedPdf(outFile, pages, _currentFolderId.value)
                _events.emit(
                    UiEvent.Toast(
                        "Converted to Word: ${entity.name}",
                        openDocument = entity,
                        shareFile = outFile,
                        shareMime = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    )
                )
            } else {
                outFile.delete()
                _events.emit(UiEvent.Toast("Could not convert PDF to Word"))
            }
        }
    }

    fun saveReaderEdits(
        doc: DocumentEntity,
        sourcePath: String,
        overlays: List<PageOverlayItem>,
        saveAsCopy: Boolean,
        onSaved: (DocumentEntity?) -> Unit,
    ) {
        viewModelScope.launch {
            _isProcessing.value = true
            val src = File(sourcePath)
            val dir = PdfEngine.getDocumentsDir(getApplication())
            val mustSaveAsCopy = saveAsCopy || doc.isLocked || !doc.extension.equals("pdf", ignoreCase = true)
            val target = if (mustSaveAsCopy) {
                val base = doc.name.substringBeforeLast('.')
                PdfEngine.uniqueOutputFile(dir, "${base}_edited.pdf")
            } else {
                File(getApplication<Application>().cacheDir, "save_${System.currentTimeMillis()}.pdf")
            }
            val ok = PdfEngine.applyReaderOverlays(src, target, overlays, getApplication())
            if (ok) {
                if (mustSaveAsCopy) {
                    val pages = PdfEngine.getPageCount(target)
                    val newDoc = repository.registerGeneratedPdf(target, pages, _currentFolderId.value, openNow = true)
                    _isProcessing.value = false
                    _events.emit(UiEvent.Toast("Saved copy: ${newDoc.name}"))
                    onSaved(newDoc)
                } else {
                    val dest = File(doc.filePath)
                    target.copyTo(dest, overwrite = true)
                    target.delete()
                    repository.updateFileMetadataAfterOverwrite(doc)
                    _isProcessing.value = false
                    _events.emit(UiEvent.Toast("Changes saved to ${doc.name}"))
                    onSaved(repository.getDocumentById(doc.id))
                }
            } else {
                _isProcessing.value = false
                _events.emit(UiEvent.Toast("Failed to save edits"))
                onSaved(null)
            }
        }
    }

    fun saveSignatureBitmap(bitmap: Bitmap, name: String) {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                val cropped = PdfEngine.autoCropSignature(bitmap)
                val dir = PdfEngine.getSignaturesDir(getApplication())
                val out = PdfEngine.uniqueOutputFile(dir, "sig_${System.currentTimeMillis()}.png")
                FileOutputStream(out).use { cropped.compress(Bitmap.CompressFormat.PNG, 100, it) }
                if (cropped !== bitmap) cropped.recycle()
                out
            }
            repository.saveSignature(name.ifBlank { "Signature" }, file)
            _events.emit(UiEvent.Toast("Signature saved"))
        }
    }

    fun saveSignatureFromUri(uri: Uri) {
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                PdfEngine.decodeSampledBitmap(getApplication(), uri, 900)
            }
            if (bmp != null) {
                saveSignatureBitmap(bmp, "Imported signature")
            } else {
                _events.emit(UiEvent.Toast("Could not load image"))
            }
        }
    }

    fun deleteSignature(signature: SignatureEntity) {
        viewModelScope.launch {
            repository.deleteSignature(signature)
        }
    }

    fun emitToast(message: String) {
        viewModelScope.launch { _events.emit(UiEvent.Toast(message)) }
    }
}
