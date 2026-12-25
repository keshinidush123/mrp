package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.example.data.local.DocumentEntity
import com.example.data.model.CompressionLevel
import com.example.data.model.WatermarkPosition
import com.example.engine.FormatUtils
import com.example.engine.PageEditSpec
import com.example.engine.PdfEngine
import com.example.ui.components.EmptyFilesState
import com.example.ui.components.FileTypeBadge
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.BrandRed
import java.io.File

@Composable
fun ToolScaffold(
    title: String,
    isProcessing: Boolean,
    primaryLabel: String? = null,
    primaryEnabled: Boolean = true,
    onBack: () -> Unit,
    onPrimaryClick: (() -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    BackHandler(onBack = onBack)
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
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("tool_flow_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            trailingAction?.invoke()
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            content()
            if (isProcessing) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color(0x44000000)),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.background) {
                        Row(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            CircularProgressIndicator(color = BrandRed, strokeWidth = 2.5.dp, modifier = Modifier.size(24.dp))
                            Text("Processing...", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }

        if (primaryLabel != null && onPrimaryClick != null) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Button(
                    onClick = onPrimaryClick,
                    enabled = primaryEnabled && !isProcessing,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("tool_flow_submit"),
                ) {
                    Text(primaryLabel, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
fun TextToPdfScreen(
    isProcessing: Boolean,
    onBack: () -> Unit,
    onCreate: (fileName: String, title: String, body: String, fontSize: Float) -> Unit,
) {
    var fileName by remember { mutableStateOf("Notes_${System.currentTimeMillis() % 10000}.pdf") }
    var docTitle by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var fontSize by remember { mutableFloatStateOf(13f) }

    ToolScaffold(
        title = "Text to PDF",
        isProcessing = isProcessing,
        primaryLabel = "Create PDF",
        primaryEnabled = body.isNotBlank() || docTitle.isNotBlank(),
        onBack = onBack,
        onPrimaryClick = { onCreate(fileName, docTitle, body, fontSize) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OutlinedTextField(
                value = fileName,
                onValueChange = { fileName = it },
                label = { Text("File name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = docTitle,
                onValueChange = { docTitle = it },
                label = { Text("Heading (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text("Text (Gujarati, Hindi, English supported)") },
                minLines = 8,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Font size: ${fontSize.toInt()} pt", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Slider(
                value = fontSize,
                onValueChange = { fontSize = it },
                valueRange = 10f..24f,
                colors = SliderDefaults.colors(thumbColor = BrandRed, activeTrackColor = BrandRed),
            )
        }
    }
}

@Composable
fun ImageToPdfScreen(
    isScanMode: Boolean,
    isProcessing: Boolean,
    onBack: () -> Unit,
    onConvert: (uris: List<Uri>, outputName: String, isScan: Boolean) -> Unit,
) {
    val selectedUris = remember { mutableStateListOf<Uri>() }
    var outputName by remember { mutableStateOf(if (isScanMode) "Scan_${System.currentTimeMillis() % 10000}.pdf" else "Images_${System.currentTimeMillis() % 10000}.pdf") }
    var enhanceContrast by remember { mutableStateOf(isScanMode) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 30),
    ) { uris ->
        selectedUris.addAll(uris)
    }

    ToolScaffold(
        title = if (isScanMode) "Scan to PDF" else "Image to PDF",
        isProcessing = isProcessing,
        primaryLabel = "Create PDF (${selectedUris.size} ${if (selectedUris.size == 1) "page" else "pages"})",
        primaryEnabled = selectedUris.isNotEmpty(),
        onBack = onBack,
        onPrimaryClick = { onConvert(selectedUris.toList(), outputName, enhanceContrast) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OutlinedTextField(
                value = outputName,
                onValueChange = { outputName = it },
                label = { Text("Output file name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Scan contrast filter", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text("Sharpens text & paper background", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = enhanceContrast,
                    onCheckedChange = { enhanceContrast = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = BrandRed),
                )
            }
            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (selectedUris.isEmpty()) "Select images" else "Add more images")
            }

            if (selectedUris.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(selectedUris) { idx, uri ->
                        Box(
                            modifier = Modifier
                                .size(width = 110.dp, height = 146.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "Selected image ${idx + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xAA000000))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text("${idx + 1}", color = Color.White, fontSize = 11.sp)
                            }
                            IconButton(
                                onClick = { selectedUris.removeAt(idx) },
                                modifier = Modifier.align(Alignment.TopEnd).size(48.dp),
                            ) {
                                Box(
                                    modifier = Modifier.size(22.dp).clip(CircleShape).background(Color(0xB3000000)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IdCardToPdfScreen(
    isProcessing: Boolean,
    onBack: () -> Unit,
    onGenerate: (front: Uri?, back: Uri?, name: String) -> Unit,
) {
    var frontUri by remember { mutableStateOf<Uri?>(null) }
    var backUri by remember { mutableStateOf<Uri?>(null) }
    var outputName by remember { mutableStateOf("IDCard_${System.currentTimeMillis() % 10000}.pdf") }

    val frontPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { frontUri = it }
    val backPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { backUri = it }

    ToolScaffold(
        title = "ID card to PDF",
        isProcessing = isProcessing,
        primaryLabel = "Create A4 ID Card PDF",
        primaryEnabled = frontUri != null || backUri != null,
        onBack = onBack,
        onPrimaryClick = { onGenerate(frontUri, backUri, outputName) },
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "Place the front and back of an ID card neatly on a single A4 page with cut guides.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = outputName,
                onValueChange = { outputName = it },
                label = { Text("Output file name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            IdCardSlot("Front side", frontUri) {
                frontPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            IdCardSlot("Back side", backUri) {
                backPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        }
    }
}

@Composable
private fun IdCardSlot(label: String, uri: Uri?, onPick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .clickable(onClick = onPick),
        contentAlignment = Alignment.Center,
    ) {
        if (uri != null) {
            AsyncImage(
                model = uri,
                contentDescription = label,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(10.dp),
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = label, tint = BrandRed, modifier = Modifier.size(34.dp))
                Spacer(modifier = Modifier.height(6.dp))
                Text("Tap to add $label", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun MergePdfScreen(
    pdfFiles: List<DocumentEntity>,
    preselected: DocumentEntity?,
    isProcessing: Boolean,
    onBack: () -> Unit,
    onMerge: (List<DocumentEntity>, String) -> Unit,
) {
    val selectedIds = remember {
        mutableStateListOf<Long>().apply { preselected?.let { add(it.id) } }
    }
    var outputName by remember { mutableStateOf("Merged_${System.currentTimeMillis() % 10000}.pdf") }

    ToolScaffold(
        title = "Merge PDF",
        isProcessing = isProcessing,
        primaryLabel = "Merge (${selectedIds.size} selected)",
        primaryEnabled = selectedIds.size >= 2,
        onBack = onBack,
        onPrimaryClick = {
            val ordered = selectedIds.mapNotNull { id -> pdfFiles.find { it.id == id } }
            onMerge(ordered, outputName)
        },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = outputName,
                onValueChange = { outputName = it },
                label = { Text("Merged file name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            )
            Text(
                "Select 2 or more PDF files to combine in order:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            if (pdfFiles.isEmpty()) {
                EmptyFilesState("No PDF files available to merge")
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                    items(pdfFiles, key = { it.id }) { doc ->
                        val checked = selectedIds.contains(doc.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedIds.remove(doc.id) else selectedIds.add(doc.id)
                                }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (checked) selectedIds.remove(doc.id) else selectedIds.add(doc.id)
                                },
                                colors = CheckboxDefaults.colors(checkedColor = BrandRed),
                            )
                            FileTypeBadge(doc.extension)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${doc.pageCount} pages · ${FormatUtils.formatFileSize(doc.sizeBytes)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (checked) {
                                Box(
                                    modifier = Modifier.size(24.dp).clip(CircleShape).background(BrandRed),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("${selectedIds.indexOf(doc.id) + 1}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SplitPdfScreen(
    pdfFiles: List<DocumentEntity>,
    preselected: DocumentEntity?,
    isProcessing: Boolean,
    onBack: () -> Unit,
    onSplitRange: (DocumentEntity, String) -> Unit,
    onSplitAll: (DocumentEntity) -> Unit,
) {
    var selectedDoc by remember { mutableStateOf(preselected ?: pdfFiles.firstOrNull()) }
    var splitEveryPage by remember { mutableStateOf(false) }
    var rangeText by remember { mutableStateOf("1") }

    ToolScaffold(
        title = "Split PDF",
        isProcessing = isProcessing,
        primaryLabel = if (splitEveryPage) "Split every page" else "Extract range",
        primaryEnabled = selectedDoc != null && (splitEveryPage || rangeText.isNotBlank()),
        onBack = onBack,
        onPrimaryClick = {
            selectedDoc?.let { doc ->
                if (splitEveryPage) onSplitAll(doc) else onSplitRange(doc, rangeText)
            }
        },
    ) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Source PDF", style = MaterialTheme.typography.titleSmall)
            PdfPickerStrip(pdfFiles, selectedDoc) { selectedDoc = it }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { splitEveryPage = false }) {
                RadioButton(selected = !splitEveryPage, onClick = { splitEveryPage = false }, colors = RadioButtonDefaults.colors(selectedColor = BrandRed))
                Text("Extract page range (e.g. 1-2, 4)")
            }
            if (!splitEveryPage) {
                OutlinedTextField(
                    value = rangeText,
                    onValueChange = { rangeText = it },
                    label = { Text("Pages (max ${selectedDoc?.pageCount ?: 1})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { splitEveryPage = true }) {
                RadioButton(selected = splitEveryPage, onClick = { splitEveryPage = true }, colors = RadioButtonDefaults.colors(selectedColor = BrandRed))
                Text("Split every page into its own PDF")
            }
        }
    }
}

@Composable
fun CompressPdfScreen(
    pdfFiles: List<DocumentEntity>,
    preselected: DocumentEntity?,
    isProcessing: Boolean,
    onBack: () -> Unit,
    onCompress: (DocumentEntity, CompressionLevel) -> Unit,
) {
    var selectedDoc by remember { mutableStateOf(preselected ?: pdfFiles.firstOrNull()) }
    var level by remember { mutableStateOf(CompressionLevel.MEDIUM) }

    ToolScaffold(
        title = "Compress PDF",
        isProcessing = isProcessing,
        primaryLabel = "Compress PDF",
        primaryEnabled = selectedDoc != null,
        onBack = onBack,
        onPrimaryClick = { selectedDoc?.let { onCompress(it, level) } },
    ) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Source PDF", style = MaterialTheme.typography.titleSmall)
            PdfPickerStrip(pdfFiles, selectedDoc) { selectedDoc = it }
            Text("Compression level", style = MaterialTheme.typography.titleSmall)
            CompressionLevel.entries.forEach { opt ->
                val active = opt == level
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(if (active) 1.5.dp else 0.dp, if (active) BrandRed else Color.Transparent, RoundedCornerShape(12.dp))
                        .clickable { level = opt }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(opt.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        Text(opt.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (active) Icon(Icons.Rounded.Check, contentDescription = null, tint = BrandRed)
                }
            }
        }
    }
}

@Composable
fun WatermarkPdfScreen(
    pdfFiles: List<DocumentEntity>,
    preselected: DocumentEntity?,
    isProcessing: Boolean,
    onBack: () -> Unit,
    onApply: (DocumentEntity, String, Float, WatermarkPosition, Int) -> Unit,
) {
    var selectedDoc by remember { mutableStateOf(preselected ?: pdfFiles.firstOrNull()) }
    var text by remember { mutableStateOf("CONFIDENTIAL") }
    var opacity by remember { mutableFloatStateOf(0.28f) }
    var position by remember { mutableStateOf(WatermarkPosition.DIAGONAL) }
    var color by remember { mutableStateOf(BrandRed) }

    ToolScaffold(
        title = "Add Watermark",
        isProcessing = isProcessing,
        primaryLabel = "Apply Watermark",
        primaryEnabled = selectedDoc != null && text.isNotBlank(),
        onBack = onBack,
        onPrimaryClick = { selectedDoc?.let { onApply(it, text.trim(), opacity, position, color.toArgb()) } },
    ) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Source PDF", style = MaterialTheme.typography.titleSmall)
            PdfPickerStrip(pdfFiles, selectedDoc) { selectedDoc = it }
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Watermark text") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Opacity: ${(opacity * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
            Slider(
                value = opacity,
                onValueChange = { opacity = it },
                valueRange = 0.1f..0.9f,
                colors = SliderDefaults.colors(thumbColor = BrandRed, activeTrackColor = BrandRed),
            )
            Text("Position", style = MaterialTheme.typography.titleSmall)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WatermarkPosition.entries.forEach { pos ->
                    FilterChip(
                        selected = pos == position,
                        onClick = { position = pos },
                        label = { Text(pos.label) },
                        colors = FilterChipDefaults.filterChipSelectedColorsCompat(),
                    )
                }
            }
            Text("Color", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(BrandRed, Color(0xFF111111), AccentBlue, AccentGreen, AccentOrange).forEach { c ->
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(if (c == color) 2.5.dp else 1.dp, if (c == color) MaterialTheme.colorScheme.onBackground else Color.Transparent, CircleShape)
                            .clickable { color = c },
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChipDefaults.filterChipSelectedColorsCompat() = filterChipColors(
    selectedContainerColor = BrandRed.copy(alpha = 0.12f),
    selectedLabelColor = BrandRed,
)

@Composable
fun PdfToImageScreen(
    pdfFiles: List<DocumentEntity>,
    preselected: DocumentEntity?,
    isLongMode: Boolean,
    isProcessing: Boolean,
    onBack: () -> Unit,
    onExport: (DocumentEntity, asPng: Boolean, longImage: Boolean) -> Unit,
) {
    var selectedDoc by remember { mutableStateOf(preselected ?: pdfFiles.firstOrNull()) }
    var asPng by remember { mutableStateOf(true) }
    var longImage by remember { mutableStateOf(isLongMode) }

    ToolScaffold(
        title = if (longImage) "PDF to Long Image" else "PDF to Image",
        isProcessing = isProcessing,
        primaryLabel = "Export to Gallery",
        primaryEnabled = selectedDoc != null,
        onBack = onBack,
        onPrimaryClick = { selectedDoc?.let { onExport(it, asPng, longImage) } },
    ) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Source PDF", style = MaterialTheme.typography.titleSmall)
            PdfPickerStrip(pdfFiles, selectedDoc) { selectedDoc = it }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Stitch into one long image", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text("Great for sharing on WhatsApp", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = longImage, onCheckedChange = { longImage = it }, colors = SwitchDefaults.colors(checkedTrackColor = BrandRed))
            }
            if (!longImage) {
                Text("Format", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(selected = asPng, onClick = { asPng = true }, label = { Text("PNG (Crisp)") }, colors = FilterChipDefaults.filterChipSelectedColorsCompat())
                    FilterChip(selected = !asPng, onClick = { asPng = false }, label = { Text("JPG (Compact)") }, colors = FilterChipDefaults.filterChipSelectedColorsCompat())
                }
            }
        }
    }
}

@Composable
fun ManagePagesScreen(
    document: DocumentEntity,
    isProcessing: Boolean,
    onBack: () -> Unit,
    onSave: (specs: List<PageEditSpec>, saveAsCopy: Boolean) -> Unit,
) {
    val specs = remember { mutableStateListOf<PageEditSpec>() }
    LaunchedEffect(document.filePath) {
        val count = PdfEngine.getPageCount(File(document.filePath)).coerceAtLeast(1)
        specs.clear()
        repeat(count) { i -> specs.add(PageEditSpec(sourcePageIndex = i)) }
    }

    ToolScaffold(
        title = "Manage Pages",
        isProcessing = isProcessing,
        primaryLabel = "Save copy (${specs.size} pages)",
        primaryEnabled = specs.isNotEmpty(),
        onBack = onBack,
        onPrimaryClick = { onSave(specs.toList(), true) },
        trailingAction = {
            IconButton(onClick = { specs.add(PageEditSpec(sourcePageIndex = -1)) }) {
                Icon(Icons.Rounded.Add, contentDescription = "Insert blank page", tint = BrandRed)
            }
        },
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(specs) { idx, spec ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.background),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${idx + 1}", style = MaterialTheme.typography.titleSmall, color = BrandRed)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (spec.sourcePageIndex < 0) "Blank page" else "Page ${spec.sourcePageIndex + 1}",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        val info = buildList {
                            if (spec.rotationDeg != 0) add("Rotated ${spec.rotationDeg}°")
                            if (spec.cropFraction > 0f) add("Cropped")
                        }.joinToString(" · ")
                        if (info.isNotEmpty()) {
                            Text(info, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = {
                        if (idx > 0) {
                            val item = specs.removeAt(idx)
                            specs.add(idx - 1, item)
                        }
                    }, enabled = idx > 0) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = {
                        if (idx < specs.lastIndex) {
                            val item = specs.removeAt(idx)
                            specs.add(idx + 1, item)
                        }
                    }, enabled = idx < specs.lastIndex) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = {
                        specs[idx] = spec.copy(rotationDeg = (spec.rotationDeg + 90) % 360)
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate 90°", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = {
                        specs[idx] = spec.copy(cropFraction = if (spec.cropFraction > 0f) 0f else 0.10f)
                    }) {
                        Icon(
                            Icons.Rounded.Crop,
                            contentDescription = "Toggle crop margin",
                            tint = if (spec.cropFraction > 0f) BrandRed else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = { if (specs.size > 1) specs.removeAt(idx) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete page", tint = BrandRed, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun RecycleBinScreen(
    trashed: List<DocumentEntity>,
    onBack: () -> Unit,
    onRestore: (DocumentEntity) -> Unit,
    onDeleteForever: (DocumentEntity) -> Unit,
    onEmptyAll: () -> Unit,
) {
    ToolScaffold(
        title = "Recycle Bin",
        isProcessing = false,
        onBack = onBack,
        trailingAction = {
            if (trashed.isNotEmpty()) {
                TextButton(onClick = onEmptyAll) {
                    Text("Empty", color = BrandRed)
                }
            }
        },
    ) {
        if (trashed.isEmpty()) {
            EmptyFilesState("Recycle Bin is empty")
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                items(trashed, key = { it.id }) { doc ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FileTypeBadge(doc.extension, isFolder = doc.isFolder)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(doc.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(FormatUtils.formatFileSize(doc.sizeBytes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onRestore(doc) }) {
                            Icon(Icons.Outlined.RestoreFromTrash, contentDescription = "Restore", tint = AccentGreen)
                        }
                        IconButton(onClick = { onDeleteForever(doc) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete permanently", tint = BrandRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPickerStrip(
    pdfFiles: List<DocumentEntity>,
    selected: DocumentEntity?,
    onSelect: (DocumentEntity) -> Unit,
) {
    if (pdfFiles.isEmpty()) {
        Text("No PDFs found. Create or import a PDF first.", color = BrandRed, style = MaterialTheme.typography.bodySmall)
        return
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(pdfFiles, key = { it.id }) { doc ->
            val active = doc.id == selected?.id
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) BrandRed.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant)
                    .border(if (active) 1.5.dp else 0.dp, if (active) BrandRed else Color.Transparent, RoundedCornerShape(12.dp))
                    .clickable { onSelect(doc) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FileTypeBadge(doc.extension, modifier = Modifier.size(width = 30.dp, height = 34.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        doc.name,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(120.dp),
                    )
                    Text("${doc.pageCount}p · ${FormatUtils.formatFileSize(doc.sizeBytes)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun ImageToTextScreen(
    isProcessing: Boolean,
    onBack: () -> Unit,
    onSaveAsPdf: (fileName: String, title: String, text: String) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var extractedText by remember { mutableStateOf("") }
    var fileName by remember { mutableStateOf("OCR_Text") }
    var isScanning by remember { mutableStateOf(false) }

    val recognizer = remember {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }
    DisposableEffect(Unit) {
        onDispose { recognizer.close() }
    }

    fun runOcr(uri: Uri) {
        isScanning = true
        try {
            val image = InputImage.fromFilePath(context, uri)
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    val text = result.text.trim()
                    extractedText = text
                    isScanning = false
                    if (text.isEmpty()) {
                        onToast("No text detected in this image")
                    } else {
                        onToast("Text extracted successfully")
                    }
                }
                .addOnFailureListener {
                    isScanning = false
                    onToast("Could not read text from image")
                }
        } catch (_: Exception) {
            isScanning = false
            onToast("Failed to load selected image")
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            runOcr(uri)
        }
    }

    ToolScaffold(
        title = "Image to Text (OCR)",
        isProcessing = isProcessing || isScanning,
        primaryLabel = if (extractedText.isNotBlank()) "Save as PDF" else "Select Image",
        primaryEnabled = !isProcessing && !isScanning,
        onBack = onBack,
        onPrimaryClick = {
            if (extractedText.isNotBlank()) {
                onSaveAsPdf(fileName, fileName.ifBlank { "OCR Text" }, extractedText)
            } else {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Extract text from photos 100% offline. Copy, share, or save the recognized text directly as a PDF.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                    .clickable {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    .testTag("ocr_image_preview"),
                contentAlignment = Alignment.Center,
            ) {
                if (selectedUri != null) {
                    AsyncImage(
                        model = selectedUri,
                        contentDescription = "Selected image for OCR",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.DocumentScanner,
                            contentDescription = "Pick image to scan text",
                            tint = AccentGreen,
                            modifier = Modifier.size(44.dp),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Tap to choose a photo", fontWeight = FontWeight.Medium)
                        Text(
                            "Printed documents, receipts & notes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (selectedUri != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ocr_change_image_button"),
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Change")
                    }
                    Button(
                        onClick = { selectedUri?.let { runOcr(it) } },
                        enabled = !isScanning,
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ocr_rescan_button"),
                    ) {
                        Text(if (isScanning) "Scanning..." else "Extract Text")
                    }
                }
            }

            if (extractedText.isNotEmpty() || selectedUri != null) {
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text("PDF file name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ocr_file_name_input"),
                )

                OutlinedTextField(
                    value = extractedText,
                    onValueChange = { extractedText = it },
                    label = { Text("Extracted text (editable)") },
                    placeholder = { Text("Recognized text will appear here...") },
                    minLines = 6,
                    maxLines = 14,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ocr_result_input"),
                )

                if (extractedText.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("OCR Text", extractedText))
                                onToast("Text copied to clipboard")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("ocr_copy_button"),
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy")
                        }
                        OutlinedButton(
                            onClick = {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, extractedText)
                                }
                                context.startActivity(Intent.createChooser(share, "Share extracted text"))
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("ocr_share_button"),
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share")
                        }
                    }
                }
            }
        }
    }
}

