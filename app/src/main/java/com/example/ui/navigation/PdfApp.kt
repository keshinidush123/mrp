package com.example.ui.navigation

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.DisposableEffect
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.DocumentEntity
import com.example.data.model.BottomNavTab
import com.example.data.model.ReaderMode
import com.example.data.model.ToolType
import com.example.engine.SystemActions
import com.example.ui.components.AddActionBottomSheet
import com.example.ui.components.CreateFolderDialog
import com.example.ui.components.DetailsDialog
import com.example.ui.components.FileAccessPermissionScreen
import com.example.ui.components.PasswordDialog
import com.example.ui.components.PdfBottomNavigationBar
import com.example.ui.components.RenameDialog
import com.example.ui.screens.CompressPdfScreen
import com.example.ui.screens.CreatePdfScreen
import com.example.ui.screens.DocxViewerScreen
import com.example.ui.screens.FileListScreen
import com.example.ui.screens.FileListTabMode
import com.example.ui.screens.FileOptionsScreen
import com.example.ui.screens.IdCardToPdfScreen
import com.example.ui.screens.ImageToPdfScreen
import com.example.ui.screens.ImageToTextScreen
import com.example.ui.screens.ManagePagesScreen
import com.example.ui.screens.MergePdfScreen
import com.example.ui.screens.PdfToImageScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.screens.RecycleBinScreen
import com.example.ui.screens.SplitPdfScreen
import com.example.ui.screens.TextToPdfScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.WatermarkPdfScreen
import com.example.ui.theme.BrandRed
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiEvent
import java.io.File

private sealed interface AppDestination {
    data object Home : AppDestination
    data object CreatePdf : AppDestination
    data class Reader(
        val document: DocumentEntity,
        val readablePath: String,
        val initialPage: Int = 0,
        val initialMode: ReaderMode = ReaderMode.VIEW,
    ) : AppDestination
    data class DocxViewer(val document: DocumentEntity) : AppDestination
    data class FileOptions(val document: DocumentEntity) : AppDestination
    data class ToolFlow(val tool: ToolType, val preselectedDoc: DocumentEntity? = null) : AppDestination
}

@Composable
fun PdfApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val allDocuments by viewModel.allDocuments.collectAsStateWithLifecycle()
    val recentDocuments by viewModel.recentDocuments.collectAsStateWithLifecycle()
    val bookmarkedDocuments by viewModel.bookmarkedDocuments.collectAsStateWithLifecycle()
    val trashedDocuments by viewModel.trashedDocuments.collectAsStateWithLifecycle()
    val allPageBookmarks by viewModel.allPageBookmarks.collectAsStateWithLifecycle()
    val signatures by viewModel.signatures.collectAsStateWithLifecycle()
    val isInitialLoading by viewModel.isInitialLoading.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val currentFolderId by viewModel.currentFolderId.collectAsStateWithLifecycle()
    val readingTheme by viewModel.readingTheme.collectAsStateWithLifecycle()
    val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()
    val isScanningFolder by viewModel.isScanningFolder.collectAsStateWithLifecycle()
    val fileAccessCompleted by viewModel.fileAccessCompleted.collectAsStateWithLifecycle()

    val backStack = remember { mutableStateListOf<AppDestination>(AppDestination.Home) }
    val currentDest = backStack.lastOrNull() ?: AppDestination.Home

    var showFabSheet by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showingRecentlyAdded by remember { mutableStateOf(false) }

    var renameTarget by remember { mutableStateOf<DocumentEntity?>(null) }
    var detailsTarget by remember { mutableStateOf<DocumentEntity?>(null) }
    var lockTarget by remember { mutableStateOf<DocumentEntity?>(null) }
    var unlockToOpenTarget by remember { mutableStateOf<DocumentEntity?>(null) }
    var unlockPermanentTarget by remember { mutableStateOf<DocumentEntity?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    fun push(dest: AppDestination) {
        backStack.add(dest)
    }

    fun pop() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    // Multi-file SAF importer (zero broad storage permissions!)
    val importFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.importFiles(uris)
    }

    val convertDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.convertDocToPdf(uri) {}
    }

    val quickImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25),
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.imagesToPdf(uris, "Images_${System.currentTimeMillis() % 10000}.pdf", isScan = false) {}
        }
    }

    // Direct All Files Access permission flow (auto-loads every document without a folder picker!)
    val allFilesSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        if (viewModel.hasAllFilesAccess()) {
            viewModel.onAllFilesPermissionGranted()
        } else {
            viewModel.emitToast("Please enable 'Allow access to manage all files' to auto-load documents")
        }
    }

    val legacyStoragePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.onAllFilesPermissionGranted()
        } else {
            viewModel.emitToast("Storage permission is needed to load all files automatically")
        }
    }

    fun requestAllFilesAccess() {
        if (viewModel.hasAllFilesAccess()) {
            viewModel.onAllFilesPermissionGranted()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:${context.packageName}"),
                )
                allFilesSettingsLauncher.launch(intent)
            } catch (_: Exception) {
                try {
                    allFilesSettingsLauncher.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                } catch (_: Exception) {
                    viewModel.skipFileAccessGate()
                }
            }
        } else {
            legacyStoragePermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    // Automatically scan as soon as user returns from Android Settings after toggling All Files Access
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, fileAccessCompleted) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && !fileAccessCompleted && viewModel.hasAllFilesAccess()) {
                viewModel.onAllFilesPermissionGranted()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Listen for ViewModel events (Toasts, Undo, OpenReader)
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.OpenReader -> {
                    val path = event.tempDecryptedPath ?: event.document.filePath
                    push(AppDestination.Reader(event.document, path, event.initialPage))
                }
                is UiEvent.Toast -> {
                    val actionLabel = when {
                        event.undoDocument != null -> "Undo"
                        event.openDocument != null -> "Open"
                        event.shareFile != null -> "Share"
                        else -> null
                    }
                    val res = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = actionLabel,
                        duration = SnackbarDuration.Short,
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                        when {
                            event.undoDocument != null -> viewModel.restoreFromTrash(event.undoDocument)
                            event.openDocument != null -> {
                                val doc = event.openDocument
                                if (doc.extension.equals("docx", ignoreCase = true)) {
                                    viewModel.markDocumentOpened(doc)
                                    push(AppDestination.DocxViewer(doc))
                                } else {
                                    viewModel.openDocument(doc)
                                }
                            }
                            event.shareFile != null -> SystemActions.shareFile(context, event.shareFile, event.shareMime)
                        }
                    }
                }
            }
        }
    }

    val pdfOnlyFiles = remember(allDocuments) {
        allDocuments.filter { !it.isFolder && it.extension.equals("pdf", ignoreCase = true) && !it.isLocked }
    }

    fun launchFileOpen(doc: DocumentEntity, mode: ReaderMode = ReaderMode.VIEW) {
        if (doc.isFolder) {
            viewModel.openFolder(doc.id)
            showingRecentlyAdded = false
        } else if (doc.isLocked) {
            passwordError = null
            unlockToOpenTarget = doc
        } else if (doc.extension.equals("docx", ignoreCase = true)) {
            viewModel.markDocumentOpened(doc)
            push(AppDestination.DocxViewer(doc))
        } else if (doc.extension.lowercase() in setOf("pdf", "txt", "csv", "rtf")) {
            if (mode == ReaderMode.VIEW || !doc.extension.equals("pdf", ignoreCase = true)) {
                viewModel.openDocument(doc)
            } else {
                push(AppDestination.Reader(doc, doc.filePath, initialMode = mode))
            }
        } else {
            // Other formats open in FileOptions with Share/Details/Convert info
            push(AppDestination.FileOptions(doc))
        }
    }

    fun handleToolClick(tool: ToolType, preselected: DocumentEntity? = null) {
        when (tool) {
            ToolType.IMPORT_FILES -> importFilesLauncher.launch(
                arrayOf(
                    "application/pdf",
                    "application/msword",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    "application/vnd.ms-excel",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    "application/vnd.ms-powerpoint",
                    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                    "text/plain",
                )
            )
            ToolType.IMPORT_IMAGES -> quickImagePicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
            ToolType.CREATE_FOLDER -> showCreateFolderDialog = true
            ToolType.CREATE_PDF -> push(AppDestination.CreatePdf)
            ToolType.WORD_TO_PDF -> convertDocLauncher.launch(
                arrayOf(
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    "application/msword",
                    "text/plain",
                )
            )
            ToolType.PPT_TO_PDF -> convertDocLauncher.launch(
                arrayOf(
                    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                    "application/vnd.ms-powerpoint",
                )
            )
            ToolType.PDF_TO_WORD -> {
                val target = preselected ?: pdfOnlyFiles.firstOrNull()
                if (target != null) viewModel.exportPdfToWordText(target)
                else viewModel.emitToast("Import or create a PDF first")
            }
            ToolType.PRINT_PDF -> {
                val target = preselected ?: pdfOnlyFiles.firstOrNull()
                if (target != null) SystemActions.printPdf(context, File(target.filePath), target.name)
                else viewModel.emitToast("No PDF file selected to print")
            }
            ToolType.EDIT_TEXT -> {
                val target = preselected ?: pdfOnlyFiles.firstOrNull()
                if (target != null) launchFileOpen(target, ReaderMode.EDIT_TEXT)
                else viewModel.emitToast("Open or create a PDF first")
            }
            ToolType.ANNOTATE -> {
                val target = preselected ?: pdfOnlyFiles.firstOrNull()
                if (target != null) launchFileOpen(target, ReaderMode.ANNOTATE)
                else viewModel.emitToast("Open or create a PDF first")
            }
            ToolType.SIGN -> {
                val target = preselected ?: pdfOnlyFiles.firstOrNull()
                if (target != null) launchFileOpen(target, ReaderMode.SIGN)
                else viewModel.emitToast("Open or create a PDF first")
            }
            ToolType.ADD_TEXT -> {
                val target = preselected ?: pdfOnlyFiles.firstOrNull()
                if (target != null) launchFileOpen(target, ReaderMode.FILL_OUT)
                else push(AppDestination.ToolFlow(ToolType.TEXT_TO_PDF))
            }
            ToolType.LOCK_PDF -> {
                val target = preselected ?: pdfOnlyFiles.firstOrNull()
                if (target != null) {
                    passwordError = null
                    lockTarget = target
                } else viewModel.emitToast("No unlocked PDF available")
            }
            ToolType.UNLOCK_PDF -> {
                val locked = preselected?.takeIf { it.isLocked } ?: allDocuments.firstOrNull { it.isLocked }
                if (locked != null) {
                    passwordError = null
                    unlockPermanentTarget = locked
                } else viewModel.emitToast("No locked PDF files found")
            }
            ToolType.IMAGE_TO_TEXT -> push(AppDestination.ToolFlow(ToolType.IMAGE_TO_TEXT))
            ToolType.INSERT_PAGES, ToolType.DELETE_PAGES, ToolType.EXTRACT_PAGES, ToolType.CROP_PAGES, ToolType.MANAGE_PAGES -> {
                val target = preselected ?: pdfOnlyFiles.firstOrNull()
                if (target != null) push(AppDestination.ToolFlow(ToolType.MANAGE_PAGES, target))
                else viewModel.emitToast("Create or import a PDF first")
            }
            else -> push(AppDestination.ToolFlow(tool, preselected))
        }
    }

    // Handle back navigation inside folder/recently-added views on Home
    BackHandler(enabled = currentDest is AppDestination.Home && (currentFolderId != null || showingRecentlyAdded)) {
        if (showingRecentlyAdded) showingRecentlyAdded = false
        else viewModel.openFolder(null)
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (currentDest is AppDestination.Home && fileAccessCompleted) {
                PdfBottomNavigationBar(
                    selectedTab = selectedTab,
                    onSelectTab = { tab ->
                        viewModel.selectTab(tab)
                        if (tab != BottomNavTab.ALL_FILES) {
                            showingRecentlyAdded = false
                        }
                    },
                )
            }
        },
        floatingActionButton = {
            if (currentDest is AppDestination.Home && fileAccessCompleted && selectedTab != BottomNavTab.TOOLS) {
                FloatingActionButton(
                    onClick = { showFabSheet = true },
                    containerColor = BrandRed,
                    contentColor = Color.White,
                    shape = CircleShape,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                    modifier = Modifier.testTag("main_fab"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create or import file")
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(if (currentDest is AppDestination.Home) Modifier.windowInsetsPadding(WindowInsets.statusBars) else Modifier),
        ) {
            when (val dest = currentDest) {
                AppDestination.Home -> {
                    if (!fileAccessCompleted) {
                        FileAccessPermissionScreen(
                            isScanning = isScanningFolder,
                            onGrantAccess = { requestAllFilesAccess() },
                            onSkip = { viewModel.skipFileAccessGate() },
                        )
                    } else {
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                val forward = targetState.ordinal >= initialState.ordinal
                                if (forward) {
                                    (slideInHorizontally(tween(240)) { it / 3 } + fadeIn(tween(200))) togetherWith
                                        (slideOutHorizontally(tween(240)) { -it / 3 } + fadeOut(tween(180)))
                                } else {
                                    (slideInHorizontally(tween(240)) { -it / 3 } + fadeIn(tween(200))) togetherWith
                                        (slideOutHorizontally(tween(240)) { it / 3 } + fadeOut(tween(180)))
                                }
                            },
                            label = "bottomTabSlide",
                        ) { tab ->
                            when (tab) {
                                BottomNavTab.ALL_FILES -> {
                                    val currentFolderName = allDocuments.firstOrNull { it.id == currentFolderId }?.name
                                    val recentlyAddedCount = allDocuments.count {
                                        !it.isFolder && it.createdAt >= System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
                                    }
                                    val displayed = viewModel.filterAndSort(
                                        list = allDocuments,
                                        category = selectedCategory,
                                        query = searchQuery,
                                        sort = sortOption,
                                        folderFilter = currentFolderId,
                                        applyFolderFilter = true,
                                        showRecentlyAddedOnly = showingRecentlyAdded,
                                    )
                                    FileListScreen(
                                        mode = FileListTabMode.ALL,
                                        documents = displayed,
                                        pageBookmarks = emptyList(),
                                        recentlyAddedCount = recentlyAddedCount,
                                        selectedCategory = selectedCategory,
                                        searchQuery = searchQuery,
                                        sortOption = sortOption,
                                        isInitialLoading = isInitialLoading || isScanningFolder,
                                        currentFolderName = currentFolderName,
                                        showingRecentlyAddedOnly = showingRecentlyAdded,
                                        darkMode = darkMode,
                                        onSelectCategory = viewModel::selectCategory,
                                        onSearchQueryChange = viewModel::updateSearchQuery,
                                        onSelectSort = viewModel::updateSortOption,
                                        onToggleDarkMode = viewModel::toggleDarkMode,
                                        onImportFiles = { handleToolClick(ToolType.IMPORT_FILES) },
                                        onImageToPdf = { push(AppDestination.ToolFlow(ToolType.IMAGE_TO_PDF)) },
                                        onCreateFolder = { showCreateFolderDialog = true },
                                        onOpenRecentlyAdded = { showingRecentlyAdded = true },
                                        onExitSubView = {
                                            if (showingRecentlyAdded) showingRecentlyAdded = false
                                            else viewModel.openFolder(null)
                                        },
                                        onFileClick = { launchFileOpen(it) },
                                        onFileMoreClick = { push(AppDestination.FileOptions(it)) },
                                        onOpenPageBookmark = {},
                                        onDeletePageBookmark = {},
                                        onGrantFolderAccess = {
                                            if (viewModel.hasAllFilesAccess()) viewModel.refreshDeviceFiles()
                                            else requestAllFilesAccess()
                                        },
                                    )
                                }
                                BottomNavTab.RECENT -> {
                                    val displayed = viewModel.filterAndSort(
                                        list = recentDocuments,
                                        category = selectedCategory,
                                        query = searchQuery,
                                        sort = sortOption,
                                    )
                                    FileListScreen(
                                        mode = FileListTabMode.RECENT,
                                        documents = displayed,
                                        pageBookmarks = emptyList(),
                                        recentlyAddedCount = 0,
                                        selectedCategory = selectedCategory,
                                        searchQuery = searchQuery,
                                        sortOption = sortOption,
                                        isInitialLoading = isInitialLoading,
                                        currentFolderName = null,
                                        showingRecentlyAddedOnly = false,
                                        darkMode = darkMode,
                                        onSelectCategory = viewModel::selectCategory,
                                        onSearchQueryChange = viewModel::updateSearchQuery,
                                        onSelectSort = viewModel::updateSortOption,
                                        onToggleDarkMode = viewModel::toggleDarkMode,
                                        onImportFiles = { handleToolClick(ToolType.IMPORT_FILES) },
                                        onImageToPdf = { push(AppDestination.ToolFlow(ToolType.IMAGE_TO_PDF)) },
                                        onCreateFolder = { showCreateFolderDialog = true },
                                        onOpenRecentlyAdded = {},
                                        onExitSubView = {},
                                        onFileClick = { launchFileOpen(it) },
                                        onFileMoreClick = { push(AppDestination.FileOptions(it)) },
                                        onOpenPageBookmark = {},
                                        onDeletePageBookmark = {},
                                    )
                                }
                                BottomNavTab.BOOKMARKS -> {
                                    val displayed = viewModel.filterAndSort(
                                        list = bookmarkedDocuments,
                                        category = selectedCategory,
                                        query = searchQuery,
                                        sort = sortOption,
                                    )
                                    FileListScreen(
                                        mode = FileListTabMode.BOOKMARKS,
                                        documents = displayed,
                                        pageBookmarks = allPageBookmarks,
                                        recentlyAddedCount = 0,
                                        selectedCategory = selectedCategory,
                                        searchQuery = searchQuery,
                                        sortOption = sortOption,
                                        isInitialLoading = isInitialLoading,
                                        currentFolderName = null,
                                        showingRecentlyAddedOnly = false,
                                        darkMode = darkMode,
                                        onSelectCategory = viewModel::selectCategory,
                                        onSearchQueryChange = viewModel::updateSearchQuery,
                                        onSelectSort = viewModel::updateSortOption,
                                        onToggleDarkMode = viewModel::toggleDarkMode,
                                        onImportFiles = { handleToolClick(ToolType.IMPORT_FILES) },
                                        onImageToPdf = { push(AppDestination.ToolFlow(ToolType.IMAGE_TO_PDF)) },
                                        onCreateFolder = { showCreateFolderDialog = true },
                                        onOpenRecentlyAdded = {},
                                        onExitSubView = {},
                                        onFileClick = { launchFileOpen(it) },
                                        onFileMoreClick = { push(AppDestination.FileOptions(it)) },
                                        onOpenPageBookmark = { pb ->
                                            val doc = allDocuments.firstOrNull { it.id == pb.documentId }
                                            if (doc != null) viewModel.openDocument(doc, initialPage = pb.pageIndex)
                                        },
                                        onDeletePageBookmark = { viewModel.deletePageBookmark(it.id) },
                                    )
                                }
                                BottomNavTab.TOOLS -> {
                                    ToolsScreen(onToolClick = { handleToolClick(it) })
                                }
                            }
                        }
                    }
                }

                AppDestination.CreatePdf -> {
                    CreatePdfScreen(
                        isProcessing = isProcessing,
                        onBack = { pop() },
                        onCreate = { name, style, size, color, orient, count ->
                            viewModel.createStyledPdf(name, style, size, color, orient, count) { created ->
                                pop()
                                push(AppDestination.Reader(created, created.filePath))
                            }
                        },
                    )
                }

                is AppDestination.Reader -> {
                    val liveDoc = allDocuments.firstOrNull { it.id == dest.document.id } ?: dest.document
                    val docBookmarks by viewModel.pageBookmarksFor(liveDoc.id).collectAsStateWithLifecycle(initialValue = emptyList())
                    ReaderScreen(
                        document = liveDoc,
                        readableFilePath = dest.readablePath,
                        initialPage = dest.initialPage,
                        initialMode = dest.initialMode,
                        readingTheme = readingTheme,
                        pageBookmarks = docBookmarks,
                        signatures = signatures,
                        isProcessing = isProcessing,
                        onBack = { pop() },
                        onCycleReadingTheme = viewModel::cycleReadingTheme,
                        onConvertToWord = { viewModel.exportPdfToWordText(liveDoc) },
                        onOpenFileOptions = { push(AppDestination.FileOptions(liveDoc)) },
                        onTogglePageBookmark = { pageIdx, booked ->
                            viewModel.togglePageBookmark(liveDoc, pageIdx, booked)
                        },
                        onLaunchTool = { tool -> handleToolClick(tool, liveDoc) },
                        onSaveEdits = { overlays, saveAsCopy ->
                            viewModel.saveReaderEdits(liveDoc, dest.readablePath, overlays, saveAsCopy) { updated ->
                                if (saveAsCopy && updated != null) {
                                    pop()
                                    push(AppDestination.Reader(updated, updated.filePath))
                                }
                            }
                        },
                        onSaveSignatureBitmap = { bmp -> viewModel.saveSignatureBitmap(bmp, "Signature") },
                        onImportSignatureUri = viewModel::saveSignatureFromUri,
                        onDeleteSignature = viewModel::deleteSignature,
                        onToast = viewModel::emitToast,
                    )
                }

                is AppDestination.DocxViewer -> {
                    val liveDoc = allDocuments.firstOrNull { it.id == dest.document.id } ?: dest.document
                    DocxViewerScreen(
                        document = liveDoc,
                        readingTheme = readingTheme,
                        onBack = { pop() },
                        onCycleReadingTheme = viewModel::cycleReadingTheme,
                        onToggleBookmark = { viewModel.toggleBookmark(liveDoc) },
                        onOpenFileOptions = { push(AppDestination.FileOptions(liveDoc)) },
                        onToast = viewModel::emitToast,
                    )
                }

                is AppDestination.FileOptions -> {
                    val liveDoc = allDocuments.firstOrNull { it.id == dest.document.id } ?: dest.document
                    FileOptionsScreen(
                        document = liveDoc,
                        onBack = { pop() },
                        onOpenReader = { launchFileOpen(liveDoc) },
                        onToggleBookmark = { viewModel.toggleBookmark(liveDoc) },
                        onShare = { SystemActions.shareFile(context, File(liveDoc.filePath), liveDoc.mimeType) },
                        onRename = { renameTarget = liveDoc },
                        onDetails = { detailsTarget = liveDoc },
                        onPrint = {
                            if (liveDoc.extension.equals("pdf", ignoreCase = true) && !liveDoc.isLocked) {
                                SystemActions.printPdf(context, File(liveDoc.filePath), liveDoc.name)
                            } else {
                                viewModel.emitToast("Unlock a PDF file to print it")
                            }
                        },
                        onViewSettings = { viewModel.cycleReadingTheme(); viewModel.emitToast("Reading theme switched to ${readingTheme.label}") },
                        onLaunchTool = { tool -> handleToolClick(tool, liveDoc) },
                        onLockOrUnlock = {
                            passwordError = null
                            if (liveDoc.isLocked) unlockPermanentTarget = liveDoc else lockTarget = liveDoc
                        },
                        onDelete = {
                            viewModel.moveToTrash(liveDoc)
                            pop()
                        },
                    )
                }

                is AppDestination.ToolFlow -> {
                    when (dest.tool) {
                        ToolType.TEXT_TO_PDF -> TextToPdfScreen(
                            isProcessing = isProcessing,
                            onBack = { pop() },
                            onCreate = { name, title, body, size ->
                                viewModel.createTextPdf(name, title, body, size) { pop() }
                            },
                        )
                        ToolType.IMAGE_TO_PDF -> ImageToPdfScreen(
                            isScanMode = false,
                            isProcessing = isProcessing,
                            onBack = { pop() },
                            onConvert = { uris, name, scan ->
                                viewModel.imagesToPdf(uris, name, scan) { pop() }
                            },
                        )
                        ToolType.SCAN, ToolType.SCAN_TO_PDF -> ImageToPdfScreen(
                            isScanMode = true,
                            isProcessing = isProcessing,
                            onBack = { pop() },
                            onConvert = { uris, name, scan ->
                                viewModel.imagesToPdf(uris, name, scan) { pop() }
                            },
                        )
                        ToolType.ID_CARD -> IdCardToPdfScreen(
                            isProcessing = isProcessing,
                            onBack = { pop() },
                            onGenerate = { front, back, name ->
                                viewModel.idCardToPdf(front, back, name) { pop() }
                            },
                        )
                        ToolType.MERGE_PDF -> MergePdfScreen(
                            pdfFiles = pdfOnlyFiles,
                            preselected = dest.preselectedDoc,
                            isProcessing = isProcessing,
                            onBack = { pop() },
                            onMerge = { docs, name ->
                                viewModel.mergePdfs(docs, name) { pop() }
                            },
                        )
                        ToolType.SPLIT_PDF -> SplitPdfScreen(
                            pdfFiles = pdfOnlyFiles,
                            preselected = dest.preselectedDoc,
                            isProcessing = isProcessing,
                            onBack = { pop() },
                            onSplitRange = { doc, range ->
                                viewModel.splitPdfByRange(doc, range) { pop() }
                            },
                            onSplitAll = { doc ->
                                viewModel.splitPdfEveryPage(doc) { pop() }
                            },
                        )
                        ToolType.COMPRESS_PDF -> CompressPdfScreen(
                            pdfFiles = pdfOnlyFiles,
                            preselected = dest.preselectedDoc,
                            isProcessing = isProcessing,
                            onBack = { pop() },
                            onCompress = { doc, level ->
                                viewModel.compressPdf(doc, level) { pop() }
                            },
                        )
                        ToolType.ADD_WATERMARK -> WatermarkPdfScreen(
                            pdfFiles = pdfOnlyFiles,
                            preselected = dest.preselectedDoc,
                            isProcessing = isProcessing,
                            onBack = { pop() },
                            onApply = { doc, text, opacity, pos, color ->
                                viewModel.addWatermark(doc, text, opacity, pos, color) { pop() }
                            },
                        )
                        ToolType.PDF_TO_IMAGE -> PdfToImageScreen(
                            pdfFiles = pdfOnlyFiles,
                            preselected = dest.preselectedDoc,
                            isLongMode = false,
                            isProcessing = isProcessing,
                            onBack = { pop() },
                            onExport = { doc, asPng, longImg ->
                                viewModel.exportPdfToImages(doc, asPng, longImg) { pop() }
                            },
                        )
                        ToolType.PDF_TO_LONG_IMAGE -> PdfToImageScreen(
                            pdfFiles = pdfOnlyFiles,
                            preselected = dest.preselectedDoc,
                            isLongMode = true,
                            isProcessing = isProcessing,
                            onBack = { pop() },
                            onExport = { doc, asPng, longImg ->
                                viewModel.exportPdfToImages(doc, asPng, longImg) { pop() }
                            },
                        )
                        ToolType.MANAGE_PAGES -> {
                            val target = dest.preselectedDoc ?: pdfOnlyFiles.firstOrNull()
                            if (target != null) {
                                ManagePagesScreen(
                                    document = target,
                                    isProcessing = isProcessing,
                                    onBack = { pop() },
                                    onSave = { specs, copy ->
                                        viewModel.managePages(target, specs, copy) { pop() }
                                    },
                                )
                            } else {
                                LaunchedEffect(Unit) { pop() }
                            }
                        }
                        ToolType.IMAGE_TO_TEXT -> ImageToTextScreen(
                            isProcessing = isProcessing,
                            onBack = { pop() },
                            onSaveAsPdf = { name, title, body ->
                                viewModel.createTextPdf(name, title, body, 13f) { pop() }
                            },
                            onToast = viewModel::emitToast,
                        )
                        ToolType.RECYCLE_BIN -> RecycleBinScreen(
                            trashed = trashedDocuments,
                            onBack = { pop() },
                            onRestore = viewModel::restoreFromTrash,
                            onDeleteForever = viewModel::deletePermanently,
                            onEmptyAll = viewModel::emptyTrash,
                        )
                        else -> LaunchedEffect(Unit) { pop() }
                    }
                }
            }
        }
    }

    // Global sheets & dialogs
    if (showFabSheet) {
        AddActionBottomSheet(
            onDismiss = { showFabSheet = false },
            onImportFiles = { handleToolClick(ToolType.IMPORT_FILES) },
            onImageToPdf = { push(AppDestination.ToolFlow(ToolType.IMAGE_TO_PDF)) },
            onCreateFolder = { showCreateFolderDialog = true },
            onCreatePdf = { push(AppDestination.CreatePdf) },
            onScan = { push(AppDestination.ToolFlow(ToolType.SCAN_TO_PDF)) },
        )
    }

    if (showCreateFolderDialog) {
        CreateFolderDialog(
            onDismiss = { showCreateFolderDialog = false },
            onCreate = { name ->
                showCreateFolderDialog = false
                viewModel.createFolder(name)
            },
        )
    }

    renameTarget?.let { target ->
        RenameDialog(
            initialName = target.name,
            onDismiss = { renameTarget = null },
            onRename = { newName ->
                renameTarget = null
                viewModel.renameDocument(target, newName)
            },
        )
    }

    detailsTarget?.let { target ->
        DetailsDialog(document = target, onDismiss = { detailsTarget = null })
    }

    lockTarget?.let { target ->
        PasswordDialog(
            title = "Lock PDF",
            subtitle = "Encrypt ${target.name} with AES-256. Remember this password to open it later.",
            confirmLabel = "Lock",
            errorText = passwordError,
            onDismiss = { lockTarget = null; passwordError = null },
            onConfirm = { pw ->
                viewModel.lockDocument(target, pw) { ok ->
                    if (ok) lockTarget = null else passwordError = "Could not encrypt file"
                }
            },
        )
    }

    unlockToOpenTarget?.let { target ->
        PasswordDialog(
            title = "Unlock to view",
            subtitle = "Enter the password for ${target.name}",
            confirmLabel = "Open",
            errorText = passwordError,
            onDismiss = { unlockToOpenTarget = null; passwordError = null },
            onConfirm = { pw ->
                viewModel.unlockForReading(target, pw) { ok ->
                    if (ok) {
                        unlockToOpenTarget = null
                        passwordError = null
                    } else {
                        passwordError = "Incorrect password"
                    }
                }
            },
        )
    }

    unlockPermanentTarget?.let { target ->
        PasswordDialog(
            title = "Unlock PDF",
            subtitle = "Remove password protection from ${target.name}",
            confirmLabel = "Unlock",
            errorText = passwordError,
            onDismiss = { unlockPermanentTarget = null; passwordError = null },
            onConfirm = { pw ->
                viewModel.unlockDocument(target, pw) { ok ->
                    if (ok) {
                        unlockPermanentTarget = null
                        passwordError = null
                    } else {
                        passwordError = "Incorrect password"
                    }
                }
            },
        )
    }
}
