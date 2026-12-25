package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.view.View
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.local.DocumentEntity
import com.example.data.model.ReadingTheme
import com.example.engine.DocxHtmlRenderer
import com.example.engine.SystemActions
import com.example.ui.theme.BrandRed
import java.io.File

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun DocxViewerScreen(
    document: DocumentEntity,
    readingTheme: ReadingTheme,
    onBack: () -> Unit,
    onCycleReadingTheme: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenFileOptions: () -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var baseHtml by remember(document.filePath) { mutableStateOf<String?>(null) }
    var isLoading by remember(document.filePath) { mutableStateOf(true) }
    var loadFailed by remember(document.filePath) { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    LaunchedEffect(document.filePath) {
        isLoading = true
        loadFailed = false
        val rendered = DocxHtmlRenderer.renderToHtml(File(document.filePath))
        baseHtml = rendered
        loadFailed = rendered == null
        isLoading = false
    }

    val themedHtml = remember(baseHtml, readingTheme) {
        val raw = baseHtml ?: return@remember null
        val themeCss = when (readingTheme) {
            ReadingTheme.LIGHT -> ""
            ReadingTheme.SEPIA -> "<style>html,body{background:#E3D7C3!important;}.page{filter:sepia(0.28) brightness(0.97)!important;}</style>"
            ReadingTheme.NIGHT -> "<style>html,body{background:#181A1F!important;}.doc-wrapper{filter:invert(0.88) hue-rotate(180deg)!important;}.doc-wrapper img{filter:invert(1) hue-rotate(180deg)!important;}</style>"
        }
        if (themeCss.isEmpty()) raw else raw.replace("</head>", "$themeCss</head>")
    }

    val canvasBg = when (readingTheme) {
        ReadingTheme.LIGHT -> Color(0xFFE8EAED)
        ReadingTheme.SEPIA -> Color(0xFFE3D7C3)
        ReadingTheme.NIGHT -> Color(0xFF181A1F)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("docx_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                Text(
                    text = document.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Word · Offline original layout",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            IconButton(
                onClick = {
                    val wv = webViewRef ?: return@IconButton
                    var attempts = 0
                    while (attempts < 12 && wv.zoomOut()) attempts++
                    wv.scrollTo(0, wv.scrollY)
                },
                modifier = Modifier.testTag("docx_fit_width"),
            ) {
                Icon(Icons.Rounded.FitScreen, contentDescription = "Fit page to screen width", tint = MaterialTheme.colorScheme.onBackground)
            }
            IconButton(onClick = onToggleBookmark, modifier = Modifier.testTag("docx_bookmark")) {
                Icon(
                    if (document.isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = "Bookmark document",
                    tint = if (document.isBookmarked) BrandRed else MaterialTheme.colorScheme.onBackground,
                )
            }
            Box {
                IconButton(onClick = { showOverflowMenu = true }, modifier = Modifier.testTag("docx_more")) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More Word options", tint = MaterialTheme.colorScheme.onBackground)
                }
                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Reading mode: ${readingTheme.label}") },
                        leadingIcon = { Icon(Icons.Outlined.Contrast, contentDescription = null) },
                        onClick = { showOverflowMenu = false; onCycleReadingTheme() },
                    )
                    DropdownMenuItem(
                        text = { Text("Print / Save as PDF") },
                        leadingIcon = { Icon(Icons.Outlined.Print, contentDescription = null) },
                        onClick = {
                            showOverflowMenu = false
                            val wv = webViewRef
                            if (wv != null) {
                                val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                                if (pm != null) {
                                    val jobName = document.name.substringBeforeLast('.')
                                    pm.print(jobName, wv.createPrintDocumentAdapter(jobName), PrintAttributes.Builder().build())
                                }
                            } else {
                                onToast("Document is still loading")
                            }
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Share Word file") },
                        leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                        onClick = {
                            showOverflowMenu = false
                            SystemActions.shareFile(
                                context,
                                File(document.filePath),
                                document.mimeType.ifBlank { "application/vnd.openxmlformats-officedocument.wordprocessingml.document" },
                            )
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Open in Word app") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null) },
                        onClick = {
                            showOverflowMenu = false
                            val ok = SystemActions.openWithExternalApp(
                                context,
                                File(document.filePath),
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                            )
                            if (!ok) onToast("No Word app installed on this device")
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("File options") },
                        leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null) },
                        onClick = { showOverflowMenu = false; onOpenFileOptions() },
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(canvasBg),
        ) {
            when {
                isLoading -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CircularProgressIndicator(color = BrandRed)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Loading original Word layout...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                loadFailed || themedHtml == null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Outlined.Description, contentDescription = "Cannot preview DOCX", tint = BrandRed, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Could not load this Word file", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "The file may be missing, password-protected, or in an unsupported format.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = {
                                val ok = SystemActions.openWithExternalApp(
                                    context,
                                    File(document.filePath),
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                )
                                if (!ok) onToast("No Word app installed")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandRed, contentColor = Color.White),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open in external app")
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        TextButton(onClick = onBack) { Text("Go back", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
                else -> {
                    AndroidView(
                        modifier = Modifier.fillMaxSize().testTag("docx_webview"),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
                                isVerticalScrollBarEnabled = true
                                isHorizontalScrollBarEnabled = false
                                settings.apply {
                                    // Strictly offline sandbox: JS & external network disabled
                                    javaScriptEnabled = false
                                    blockNetworkLoads = true
                                    blockNetworkImage = true
                                    allowFileAccess = false
                                    allowContentAccess = false
                                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                    builtInZoomControls = true
                                    displayZoomControls = false
                                    useWideViewPort = true
                                    loadWithOverviewMode = true
                                    setSupportZoom(true)
                                    layoutAlgorithm = WebSettings.LayoutAlgorithm.NORMAL
                                    textZoom = 100
                                    cacheMode = WebSettings.LOAD_NO_CACHE
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = true
                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        view?.let {
                                            var attempts = 0
                                            while (attempts < 12 && it.zoomOut()) attempts++
                                        }
                                    }
                                }
                                webViewRef = this
                            }
                        },
                        update = { wv ->
                            if (wv.tag != themedHtml.hashCode()) {
                                wv.tag = themedHtml.hashCode()
                                wv.loadDataWithBaseURL(null, themedHtml, "text/html", "UTF-8", null)
                            }
                        },
                    )
                }
            }
        }
    }
}
