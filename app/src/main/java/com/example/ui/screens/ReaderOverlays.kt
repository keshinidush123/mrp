package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CallSplit
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatStrikethrough
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.Highlight
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardHide
import androidx.compose.material.icons.outlined.MergeType
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Pages
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.TextIncrease
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.SignatureEntity
import com.example.data.model.ToolType
import com.example.engine.AnnotateTool
import com.example.engine.AnnotationColorPalette
import com.example.engine.EditTool
import com.example.engine.FillOutPanelMode
import com.example.engine.FillOutTool
import com.example.engine.ReaderFontCatalog
import com.example.engine.ReaderFontOption
import com.example.engine.TextFontFamily
import com.example.engine.TextInkColorPalette
import com.example.engine.TextParagraphAlign
import kotlinx.coroutines.launch
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentBlueSoft
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentCyanSoft
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentGreenSoft
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentOrangeSoft
import com.example.ui.theme.AccentPurple
import com.example.ui.theme.AccentPurpleSoft
import com.example.ui.theme.BrandRed
import com.example.ui.theme.BrandRedSoft
import java.io.File

// Shared Top Bar for Edit / Annotate / Sign / Fill-out modes (Sections 8C–8F)
@Composable
fun ReaderModeTopBar(
    canUndo: Boolean,
    canRedo: Boolean,
    hasChanges: Boolean,
    onClose: () -> Unit,
    onHelp: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: (saveAsCopy: Boolean) -> Unit,
) {
    var saveMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onClose, modifier = Modifier.testTag("mode_close")) {
            Icon(Icons.Rounded.Close, contentDescription = "Close mode", tint = MaterialTheme.colorScheme.onBackground)
        }
        IconButton(onClick = onHelp, modifier = Modifier.testTag("mode_help")) {
            Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = "Help", tint = MaterialTheme.colorScheme.onBackground)
        }
        Spacer(modifier = Modifier.weight(1f))
        IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.testTag("mode_undo")) {
            Icon(
                Icons.AutoMirrored.Rounded.Undo,
                contentDescription = "Undo",
                tint = if (canUndo) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            )
        }
        IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.testTag("mode_redo")) {
            Icon(
                Icons.AutoMirrored.Rounded.Redo,
                contentDescription = "Redo",
                tint = if (canRedo) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            )
        }
        Box(modifier = Modifier.padding(end = 8.dp)) {
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (hasChanges) BrandRed else MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { saveMenuExpanded = true }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("mode_save_pill"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Save",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    color = if (hasChanges) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = "Save options",
                    tint = if (hasChanges) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
            DropdownMenu(
                expanded = saveMenuExpanded,
                onDismissRequest = { saveMenuExpanded = false },
                containerColor = MaterialTheme.colorScheme.background,
            ) {
                DropdownMenuItem(
                    text = { Text("Save (overwrite)") },
                    onClick = { saveMenuExpanded = false; onSave(false) },
                )
                DropdownMenuItem(
                    text = { Text("Save as copy") },
                    onClick = { saveMenuExpanded = false; onSave(true) },
                )
            }
        }
    }
}

// Section 8A: More tools bottom sheet
private data class PastelToolItem(
    val tool: ToolType,
    val label: String,
    val icon: ImageVector,
    val iconColor: Color,
    val bgColor: Color,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderMoreToolsSheet(
    onDismiss: () -> Unit,
    onToolSelected: (ToolType) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val convertItems = listOf(
        PastelToolItem(ToolType.PDF_TO_IMAGE, "PDF to Image", Icons.Outlined.Collections, BrandRed, BrandRedSoft),
        PastelToolItem(ToolType.PDF_TO_WORD, "PDF to Word", Icons.Outlined.PictureAsPdf, AccentOrange, AccentOrangeSoft),
    )
    val pageItems = listOf(
        PastelToolItem(ToolType.MANAGE_PAGES, "Manage Pages", Icons.Outlined.Pages, AccentPurple, AccentPurpleSoft),
        PastelToolItem(ToolType.INSERT_PAGES, "Insert Pages", Icons.Outlined.PostAdd, BrandRed, BrandRedSoft),
        PastelToolItem(ToolType.DELETE_PAGES, "Delete Pages", Icons.Outlined.DeleteOutline, AccentCyan, AccentCyanSoft),
        PastelToolItem(ToolType.EXTRACT_PAGES, "Extract Pages", Icons.Outlined.NoteAdd, AccentBlue, AccentBlueSoft),
        PastelToolItem(ToolType.CROP_PAGES, "Crop Pages", Icons.Outlined.Crop, AccentGreen, AccentGreenSoft),
    )
    val processItems = listOf(
        PastelToolItem(ToolType.COMPRESS_PDF, "Compress PDF", Icons.Outlined.Compress, AccentGreen, AccentGreenSoft),
        PastelToolItem(ToolType.MERGE_PDF, "Merge PDF", Icons.Outlined.MergeType, AccentPurple, AccentPurpleSoft),
        PastelToolItem(ToolType.SPLIT_PDF, "Split PDF", Icons.Outlined.CallSplit, AccentBlue, AccentBlueSoft),
        PastelToolItem(ToolType.ADD_WATERMARK, "Watermark", Icons.Outlined.WaterDrop, AccentOrange, AccentOrangeSoft),
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            PastelSection("Convert PDF", convertItems) { onDismiss(); onToolSelected(it) }
            PastelSection("Page Management", pageItems) { onDismiss(); onToolSelected(it) }
            PastelSection("Document Processing", processItems) { onDismiss(); onToolSelected(it) }
        }
    }
}

@Composable
private fun PastelSection(
    title: String,
    items: List<PastelToolItem>,
    onSelect: (ToolType) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
        items.chunked(4).forEach { rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowItems.forEach { item ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(item.tool) }
                            .padding(vertical = 4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(item.bgColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(item.icon, contentDescription = item.label, tint = item.iconColor, modifier = Modifier.size(25.dp))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 15.sp),
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                repeat(4 - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

// Section 8C: Edit-text bottom toolbar
@Composable
fun EditTextToolbar(
    selectedTool: EditTool,
    onSelectTool: (EditTool) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(vertical = 10.dp, horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EditModeTabButton(
            icon = Icons.Outlined.Edit,
            label = "Edit text",
            selected = selectedTool == EditTool.EDIT_TEXT,
            isBlueStyle = true,
            onClick = { onSelectTool(EditTool.EDIT_TEXT) },
        )
        EditModeTabButton(
            icon = Icons.Outlined.TextIncrease,
            label = "Insert text",
            selected = selectedTool == EditTool.INSERT_TEXT,
            isBlueStyle = false,
            onClick = { onSelectTool(EditTool.INSERT_TEXT) },
        )
        EditModeTabButton(
            icon = Icons.Outlined.AddPhotoAlternate,
            label = "Insert Images",
            selected = selectedTool == EditTool.INSERT_IMAGE,
            isBlueStyle = false,
            onClick = { onSelectTool(EditTool.INSERT_IMAGE) },
        )
    }
}

@Composable
private fun EditModeTabButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    isBlueStyle: Boolean,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    when {
                        selected && isBlueStyle -> AccentBlueSoft
                        selected -> BrandRedSoft
                        else -> Color.Transparent
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = when {
                    selected && isBlueStyle -> AccentBlue
                    selected -> BrandRed
                    else -> MaterialTheme.colorScheme.onBackground
                },
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 20.dp else 0.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (isBlueStyle) AccentBlue else BrandRed)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = when {
                selected && isBlueStyle -> AccentBlue
                selected -> BrandRed
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

// Section 8D: Annotate bottom toolbar
@Composable
fun AnnotateToolbar(
    selectedTool: AnnotateTool,
    selectedColor: Color,
    onSelectTool: (AnnotateTool) -> Unit,
    onSelectColor: (Color) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        // Color picker row
        if (selectedTool != AnnotateTool.COPY) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Color", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AnnotationColorPalette.forEach { color ->
                    val active = color == selectedColor
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (active) 2.5.dp else 1.dp,
                                color = if (active) BrandRed else Color(0xFFD0D5DD),
                                shape = CircleShape,
                            )
                            .clickable { onSelectColor(color) },
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnnotateTool.entries.forEach { tool ->
                val isSelected = tool == selectedTool
                val icon = when (tool) {
                    AnnotateTool.DOODLE -> Icons.Outlined.Draw
                    AnnotateTool.TEXT_HIGHLIGHT -> Icons.Outlined.Highlight
                    AnnotateTool.AREA_HIGHLIGHT -> Icons.Outlined.Crop
                    AnnotateTool.UNDERLINE -> Icons.Outlined.FormatUnderlined
                    AnnotateTool.STRIKETHROUGH -> Icons.Outlined.FormatStrikethrough
                    AnnotateTool.COPY -> Icons.Outlined.ContentCopy
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectTool(tool) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    if (tool == AnnotateTool.AREA_HIGHLIGHT && isSelected) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .drawBehind {
                                    drawRoundRect(
                                        color = Color(0xFF111111),
                                        style = Stroke(
                                            width = 1.6.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
                                        ),
                                        cornerRadius = CornerRadius(6.dp.toPx()),
                                    )
                                }
                                .padding(4.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color(0xCCFFE047)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(icon, contentDescription = tool.label, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tool.label,
                                tint = if (isSelected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tool.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = if (isSelected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

// Section 8E: Sign panel & Create signature bottom sheet
@Composable
fun SignatureBottomPanel(
    signatures: List<SignatureEntity>,
    onCreateSignatureClick: () -> Unit,
    onSelectSignature: (SignatureEntity) -> Unit,
    onDeleteSignature: (SignatureEntity) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (signatures.isEmpty()) {
                Text(
                    text = "No signatures yet",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Create one to sign.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(16.dp))
            } else {
                Text(
                    text = "Tap a signature to place it on the page",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(signatures, key = { it.id }) { sig ->
                        Box(
                            modifier = Modifier
                                .size(width = 128.dp, height = 64.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                .clickable { onSelectSignature(sig) },
                        ) {
                            AsyncImage(
                                model = File(sig.imagePath),
                                contentDescription = sig.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().padding(8.dp),
                            )
                            IconButton(
                                onClick = { onDeleteSignature(sig) },
                                modifier = Modifier.align(Alignment.TopEnd).size(48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete signature",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Full-width dashed-outline rounded button "+ Create signature"
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .drawBehind {
                        drawRoundRect(
                            color = Color(0xFFB8BDC7),
                            style = Stroke(
                                width = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)),
                            ),
                            cornerRadius = CornerRadius(14.dp.toPx()),
                        )
                    }
                    .clickable(onClick = onCreateSignatureClick)
                    .testTag("create_signature_button"),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Create signature",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateSignatureSheet(
    onDismiss: () -> Unit,
    onDrawSignature: () -> Unit,
    onScanSignature: () -> Unit,
    onImportGallery: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = "Create signature",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            SignatureSheetRow(Icons.Outlined.Draw, "Draw signature") { onDismiss(); onDrawSignature() }
            SignatureSheetRow(Icons.Outlined.DocumentScanner, "Scan signature") { onDismiss(); onScanSignature() }
            SignatureSheetRow(Icons.Outlined.Image, "Import from Gallery") { onDismiss(); onImportGallery() }
        }
    }
}

@Composable
private fun SignatureSheetRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable
fun DrawSignatureDialog(
    onDismiss: () -> Unit,
    onSaveBitmap: (Bitmap) -> Unit,
) {
    val strokes = remember { mutableStateListOf<Pair<List<Offset>, Color>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var penColor by remember { mutableStateOf(Color(0xFF111111)) }
    var strokeWidth by remember { mutableFloatStateOf(5f) }
    var padSize by remember { mutableStateOf(IntSize(600, 320)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        title = { Text("Draw signature", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFD5D9E2), RoundedCornerShape(12.dp))
                        .onSizeChanged { padSize = it }
                        .pointerInput(penColor) {
                            detectDragGestures(
                                onDragStart = { offset -> currentStroke = listOf(offset) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    currentStroke = currentStroke + change.position
                                },
                                onDragEnd = {
                                    if (currentStroke.size >= 2) {
                                        strokes.add(currentStroke to penColor)
                                    }
                                    currentStroke = emptyList()
                                },
                            )
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        (strokes.toList() + if (currentStroke.isNotEmpty()) listOf(currentStroke to penColor) else emptyList()).forEach { (pts, col) ->
                            if (pts.size >= 2) {
                                val path = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    pts.drop(1).forEach { lineTo(it.x, it.y) }
                                }
                                drawPath(path, col, style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                        }
                    }
                    if (strokes.isEmpty() && currentStroke.isEmpty()) {
                        Text(
                            text = "Sign here with your finger",
                            color = Color(0xFFB0B7C3),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(Color(0xFF111111), Color(0xFF2F6BFF), BrandRed).forEach { c ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(if (penColor == c) 2.5.dp else 1.dp, if (penColor == c) BrandRed else Color(0xFFD0D5DD), CircleShape)
                                .clickable { penColor = c },
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = { strokes.clear(); currentStroke = emptyList() }) {
                        Text("Clear")
                    }
                }
                Slider(
                    value = strokeWidth,
                    onValueChange = { strokeWidth = it },
                    valueRange = 2f..12f,
                    colors = SliderDefaults.colors(thumbColor = BrandRed, activeTrackColor = BrandRed),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = strokes.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                onClick = {
                    val bmp = Bitmap.createBitmap(padSize.width.coerceAtLeast(300), padSize.height.coerceAtLeast(180), Bitmap.Config.ARGB_8888)
                    val canvas = AndroidCanvas(bmp)
                    canvas.drawColor(android.graphics.Color.WHITE)
                    strokes.forEach { (pts, col) ->
                        val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                            color = col.toArgb()
                            this.strokeWidth = strokeWidth
                            style = AndroidPaint.Style.STROKE
                            strokeCap = AndroidPaint.Cap.ROUND
                            strokeJoin = AndroidPaint.Join.ROUND
                        }
                        val path = AndroidPath()
                        path.moveTo(pts.first().x, pts.first().y)
                        pts.drop(1).forEach { path.lineTo(it.x, it.y) }
                        canvas.drawPath(path, p)
                    }
                    onSaveBitmap(bmp)
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

// Section 8F: Fill-out toolbar matching the exact compact bar, Color strip, Format panel, and Fonts picker
@Composable
fun FillOutToolbar(
    selectedTool: FillOutTool,
    panelMode: FillOutPanelMode,
    isKeyboardVisible: Boolean,
    textSizeSp: Float,
    textBold: Boolean,
    textItalic: Boolean,
    textUnderline: Boolean,
    textAlign: TextParagraphAlign,
    selectedFont: ReaderFontOption,
    textColor: Color,
    onSelectTool: (FillOutTool) -> Unit,
    onQuickAddText: () -> Unit,
    onChangePanelMode: (FillOutPanelMode) -> Unit,
    onToggleKeyboard: () -> Unit,
    onTextSizeChange: (Float) -> Unit,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onToggleUnderline: () -> Unit,
    onSelectAlign: (TextParagraphAlign) -> Unit,
    onSelectFont: (ReaderFontOption) -> Unit,
    onSelectColor: (Color) -> Unit,
    onClosePanel: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars)),
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        when (panelMode) {
            FillOutPanelMode.TOOLS -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Prominent "+" button spawns the red teardrop typing box & compact formatting bar immediately
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BrandRedSoft)
                            .clickable(onClick = onQuickAddText)
                            .testTag("fill_out_quick_add_text"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add text",
                            tint = BrandRed,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    FillOutTool.entries.forEach { tool ->
                        val selected = tool == selectedTool
                        val icon = when (tool) {
                            FillOutTool.TEXT -> Icons.Outlined.TextFields
                            FillOutTool.SIGNATURE -> Icons.Outlined.Draw
                            FillOutTool.DATE -> Icons.Outlined.CalendarToday
                            FillOutTool.CHECK -> Icons.Rounded.Check
                            FillOutTool.CROSS -> Icons.Rounded.Close
                            FillOutTool.DOT -> Icons.Rounded.FiberManualRecord
                            FillOutTool.CHECKBOX -> Icons.Outlined.CheckBox
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) Color(0xFFF2F4F8) else Color.Transparent)
                                .clickable { onSelectTool(tool) }
                                .testTag("fill_out_tool_${tool.name.lowercase()}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tool.label,
                                tint = if (selected) BrandRed else MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(if (tool == FillOutTool.DOT) 14.dp else 22.dp),
                            )
                        }
                    }
                }
            }

            FillOutPanelMode.KEYBOARD_BAR, FillOutPanelMode.COLOR_BAR -> {
                val showColors = panelMode == FillOutPanelMode.COLOR_BAR
                if (showColors) {
                    ColorSwatchStrip(
                        colors = TextInkColorPalette,
                        selectedColor = textColor,
                        onSelectColor = onSelectColor,
                    )
                }
                InlineTextCompactToolbar(
                    bold = textBold,
                    selectedColor = textColor,
                    isColorBarOpen = showColors,
                    isKeyboardVisible = isKeyboardVisible,
                    onToggleBold = onToggleBold,
                    onDecreaseSize = { onTextSizeChange((textSizeSp - 2f).coerceIn(8f, 72f)) },
                    onIncreaseSize = { onTextSizeChange((textSizeSp + 2f).coerceIn(8f, 72f)) },
                    onOpenFonts = { onChangePanelMode(FillOutPanelMode.FONTS) },
                    onToggleColorStrip = {
                        onChangePanelMode(
                            if (showColors) FillOutPanelMode.KEYBOARD_BAR else FillOutPanelMode.COLOR_BAR
                        )
                    },
                    onOpenFormat = { onChangePanelMode(FillOutPanelMode.FORMAT) },
                    onToggleKeyboard = onToggleKeyboard,
                )
            }

            FillOutPanelMode.FORMAT -> {
                TextFormatPanel(
                    fontSizeSp = textSizeSp,
                    bold = textBold,
                    italic = textItalic,
                    underline = textUnderline,
                    alignment = textAlign,
                    currentFont = selectedFont,
                    selectedColor = textColor,
                    onFontSizeChange = onTextSizeChange,
                    onToggleBold = onToggleBold,
                    onToggleItalic = onToggleItalic,
                    onToggleUnderline = onToggleUnderline,
                    onSelectAlign = onSelectAlign,
                    onOpenFontPicker = { onChangePanelMode(FillOutPanelMode.FONTS) },
                    onSelectColor = onSelectColor,
                    onOpenMoreColors = { onChangePanelMode(FillOutPanelMode.COLOR_BAR) },
                    onSwitchToKeyboard = onToggleKeyboard,
                    onClose = onClosePanel,
                )
            }

            FillOutPanelMode.FONTS -> {
                TextFontPickerPanel(
                    currentFont = selectedFont,
                    onSelectFont = onSelectFont,
                    onSwitchToKeyboard = onToggleKeyboard,
                    onClose = { onChangePanelMode(FillOutPanelMode.FORMAT) },
                )
            }
        }
    }
}

@Composable
private fun ColorSwatchStrip(
    colors: List<Color>,
    selectedColor: Color,
    onSelectColor: (Color) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        colors.forEach { color ->
            val selected = color == selectedColor
            RoundedColorSwatch(
                color = color,
                selected = selected,
                sizeDp = 28,
                onClick = { onSelectColor(color) },
            )
        }
    }
}

@Composable
private fun RoundedColorSwatch(
    color: Color,
    selected: Boolean,
    sizeDp: Int,
    onClick: () -> Unit,
) {
    val isLight = color.luminance() > 0.72f
    val borderColor = if (isLight) Color(0xFFD0D5DD) else Color.Transparent
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(color)
            .border(width = 1.dp, color = borderColor, shape = RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected color",
                tint = if (isLight) Color(0xFF111111) else Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun InlineTextCompactToolbar(
    bold: Boolean,
    selectedColor: Color,
    isColorBarOpen: Boolean,
    isKeyboardVisible: Boolean,
    onToggleBold: () -> Unit,
    onDecreaseSize: () -> Unit,
    onIncreaseSize: () -> Unit,
    onOpenFonts: () -> Unit,
    onToggleColorStrip: () -> Unit,
    onOpenFormat: () -> Unit,
    onToggleKeyboard: () -> Unit,
) {
    val softPill = Color(0xFFF1F3F6)
    val inkDark = Color(0xFF111111)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .background(Color.White)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Bold ("B")
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (bold) softPill else Color.Transparent)
                .clickable(onClick = onToggleBold)
                .testTag("compact_text_bold"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "B",
                fontSize = 20.sp,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
                color = inkDark,
            )
        }

        // Decrease font size ("A-")
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onDecreaseSize)
                .testTag("compact_size_decrease"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "A⁻",
                fontSize = 19.sp,
                fontWeight = FontWeight.Normal,
                color = inkDark,
            )
        }

        // Increase font size ("A+")
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onIncreaseSize)
                .testTag("compact_size_increase"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "A⁺",
                fontSize = 19.sp,
                fontWeight = FontWeight.Normal,
                color = inkDark,
            )
        }

        // Fonts picker trigger ("T")
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onOpenFonts)
                .testTag("compact_open_fonts"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "T",
                fontFamily = FontFamily.Serif,
                fontSize = 21.sp,
                fontWeight = FontWeight.Medium,
                color = inkDark,
            )
        }

        // Color square swatch button
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isColorBarOpen) softPill else Color.Transparent)
                .clickable(onClick = onToggleColorStrip)
                .testTag("compact_color_toggle"),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .border(1.2.dp, Color(0xFF222222), RoundedCornerShape(4.dp))
                    .padding(3.dp)
                    .background(selectedColor, RoundedCornerShape(1.5.dp)),
            )
        }

        // 4-shape Format panel trigger
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onOpenFormat)
                .testTag("compact_open_format"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Widgets,
                contentDescription = "Format options",
                tint = inkDark,
                modifier = Modifier.size(23.dp),
            )
        }

        // Thin vertical divider
        VerticalDivider(
            modifier = Modifier.height(24.dp),
            thickness = 1.dp,
            color = Color(0xFFE5E7EB),
        )

        // Keyboard hide / show pill button
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(44.dp, 38.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isKeyboardVisible) softPill else Color.Transparent)
                .clickable(onClick = onToggleKeyboard)
                .testTag("compact_keyboard_toggle"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isKeyboardVisible) Icons.Outlined.KeyboardHide else Icons.Outlined.Keyboard,
                contentDescription = if (isKeyboardVisible) "Hide keyboard" else "Show keyboard",
                tint = inkDark,
                modifier = Modifier.size(23.dp),
            )
        }
    }
}

@Composable
private fun TextFormatPanel(
    fontSizeSp: Float,
    bold: Boolean,
    italic: Boolean,
    underline: Boolean,
    alignment: TextParagraphAlign,
    currentFont: ReaderFontOption,
    selectedColor: Color,
    onFontSizeChange: (Float) -> Unit,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onToggleUnderline: () -> Unit,
    onSelectAlign: (TextParagraphAlign) -> Unit,
    onOpenFontPicker: () -> Unit,
    onSelectColor: (Color) -> Unit,
    onOpenMoreColors: () -> Unit,
    onSwitchToKeyboard: () -> Unit,
    onClose: () -> Unit,
) {
    val softSurface = Color(0xFFF1F3F6)
    val labelMuted = Color(0xFF9AA0AA)
    val inkDark = Color(0xFF111111)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header: "Format" | Keyboard icon | Divider | Close icon
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Format",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = inkDark,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onSwitchToKeyboard,
                modifier = Modifier.testTag("format_panel_keyboard"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Keyboard,
                    contentDescription = "Show keyboard",
                    tint = inkDark,
                    modifier = Modifier.size(24.dp),
                )
            }
            VerticalDivider(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .height(22.dp),
                thickness = 1.dp,
                color = Color(0xFFE5E7EB),
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("format_panel_close"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close format panel",
                    tint = Color(0xFF9AA0AA),
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        // Row 1: Font size stepper + Font style (B / I / U)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Font size", fontSize = 13.sp, color = labelMuted)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(softSurface),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onFontSizeChange((fontSizeSp - 2f).coerceIn(8f, 72f)) }
                            .testTag("format_font_size_minus"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Decrease font size",
                            tint = Color(0xFF6B7280),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    VerticalDivider(modifier = Modifier.fillMaxHeight(), thickness = 1.5.dp, color = Color.White)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = fontSizeSp.toInt().toString(),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = inkDark,
                        )
                    }
                    VerticalDivider(modifier = Modifier.fillMaxHeight(), thickness = 1.5.dp, color = Color.White)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onFontSizeChange((fontSizeSp + 2f).coerceIn(8f, 72f)) }
                            .testTag("format_font_size_plus"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Increase font size",
                            tint = Color(0xFF6B7280),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Font style", fontSize = 13.sp, color = labelMuted)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (bold) softSurface else Color.Transparent)
                            .clickable(onClick = onToggleBold)
                            .testTag("format_style_bold"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "B",
                            fontSize = 20.sp,
                            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
                            color = inkDark,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (italic) softSurface else Color.Transparent)
                            .clickable(onClick = onToggleItalic)
                            .testTag("format_style_italic"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "I",
                            fontSize = 20.sp,
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Medium,
                            color = inkDark,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (underline) softSurface else Color.Transparent)
                            .clickable(onClick = onToggleUnderline)
                            .testTag("format_style_underline"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "U",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Medium,
                            textDecoration = TextDecoration.Underline,
                            color = inkDark,
                        )
                    }
                }
            }
        }

        // Row 2: Current font dropdown pill
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Current font", fontSize = 13.sp, color = labelMuted)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(softSurface)
                    .clickable(onClick = onOpenFontPicker)
                    .padding(horizontal = 16.dp)
                    .testTag("format_current_font_pill"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = currentFont.displayName,
                    fontFamily = currentFont.toComposeFontFamily(),
                    fontSize = 15.sp,
                    color = inkDark,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Row 3: Color swatches + gradient more-colors swatch
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Color", fontSize = 13.sp, color = labelMuted)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextInkColorPalette.take(7).forEach { color ->
                    RoundedColorSwatch(
                        color = color,
                        selected = color == selectedColor,
                        sizeDp = 30,
                        onClick = { onSelectColor(color) },
                    )
                }
                // Gradient swatch opens the full color strip
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(30.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF00E5FF), Color(0xFFBDF8FF), Color.White)
                            )
                        )
                        .clickable(onClick = onOpenMoreColors)
                        .testTag("format_more_colors"),
                )
            }
        }

        // Row 4: Paragraph alignment icons
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = "Paragraph", fontSize = 13.sp, color = labelMuted)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextParagraphAlign.entries.forEach { align ->
                    val selected = align == alignment
                    val icon = when (align) {
                        TextParagraphAlign.LEFT -> Icons.AutoMirrored.Rounded.FormatAlignLeft
                        TextParagraphAlign.CENTER -> Icons.Rounded.FormatAlignCenter
                        TextParagraphAlign.RIGHT -> Icons.AutoMirrored.Rounded.FormatAlignRight
                        TextParagraphAlign.JUSTIFY -> Icons.Rounded.FormatAlignJustify
                    }
                    Box(
                        modifier = Modifier
                            .size(56.dp, 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) softSurface else Color.Transparent)
                            .clickable { onSelectAlign(align) }
                            .testTag("format_align_${align.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = align.label,
                            tint = inkDark,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TextFontPickerPanel(
    currentFont: ReaderFontOption,
    onSelectFont: (ReaderFontOption) -> Unit,
    onSwitchToKeyboard: () -> Unit,
    onClose: () -> Unit,
) {
    val fonts = remember { ReaderFontCatalog.all }
    val letters = remember { ReaderFontCatalog.indexLetters }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val labelMuted = Color(0xFF9AA0AA)
    val inkDark = Color(0xFF111111)

    val activeLetter by remember {
        derivedStateOf {
            val idx = (listState.firstVisibleItemIndex - 1).coerceIn(0, (fonts.size - 1).coerceAtLeast(0))
            fonts.getOrNull(idx)?.indexLetter ?: 'A'
        }
    }

    var railHeightPx by remember { mutableFloatStateOf(1f) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 260.dp, max = 340.dp)
            .background(Color.White)
            .padding(start = 18.dp, end = 6.dp, top = 12.dp, bottom = 8.dp),
    ) {
        // Header: "Fonts" | Keyboard | Divider | Close
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Fonts",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = inkDark,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onSwitchToKeyboard,
                modifier = Modifier.testTag("fonts_panel_keyboard"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Keyboard,
                    contentDescription = "Show keyboard",
                    tint = inkDark,
                    modifier = Modifier.size(24.dp),
                )
            }
            VerticalDivider(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .height(22.dp),
                thickness = 1.dp,
                color = Color(0xFFE5E7EB),
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("fonts_panel_close"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close fonts panel",
                    tint = Color(0xFF9AA0AA),
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(end = 30.dp),
            ) {
                item(key = "header_current") {
                    Column(modifier = Modifier.padding(bottom = 14.dp)) {
                        Text(text = "Current font", fontSize = 13.sp, color = labelMuted)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = currentFont.displayName,
                            fontFamily = currentFont.toComposeFontFamily(),
                            fontSize = 17.sp,
                            color = BrandRed,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(text = "Fonts", fontSize = 13.sp, color = labelMuted)
                    }
                }
                itemsIndexed(fonts, key = { _, f -> f.id }) { _, fontOption ->
                    val isSelected = fontOption.id == currentFont.id
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) BrandRedSoft.copy(alpha = 0.6f) else Color.Transparent)
                            .clickable { onSelectFont(fontOption) }
                            .padding(horizontal = 4.dp, vertical = 10.dp)
                            .testTag("font_item_${fontOption.id}"),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            text = fontOption.displayName,
                            fontFamily = fontOption.toComposeFontFamily(),
                            fontSize = 17.sp,
                            color = if (isSelected) BrandRed else inkDark,
                        )
                    }
                }
            }

            // Right-side A–Z quick-jump index rail
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(26.dp)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp)
                    .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1).toFloat() }
                    .pointerInput(letters) {
                        detectTapGestures { offset ->
                            val idx = ((offset.y / railHeightPx) * letters.size).toInt()
                                .coerceIn(0, letters.lastIndex)
                            val target = ReaderFontCatalog.firstIndexForLetter(letters[idx]) + 1
                            coroutineScope.launch { listState.scrollToItem(target) }
                        }
                    }
                    .pointerInput(letters) {
                        detectVerticalDragGestures { change, _ ->
                            change.consume()
                            val idx = ((change.position.y / railHeightPx) * letters.size).toInt()
                                .coerceIn(0, letters.lastIndex)
                            val target = ReaderFontCatalog.firstIndexForLetter(letters[idx]) + 1
                            coroutineScope.launch { listState.scrollToItem(target) }
                        }
                    }
                    .testTag("fonts_index_rail"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                letters.forEach { ch ->
                    val active = ch == activeLetter
                    Text(
                        text = ch.toString(),
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        color = if (active) inkDark else labelMuted,
                    )
                }
            }
        }
    }
}

@Composable
fun InsertTextDialog(
    title: String = "Insert text",
    onDismiss: () -> Unit,
    onConfirm: (text: String, fontSizeSp: Float, colorArgb: Int, bold: Boolean, italic: Boolean, fontFamily: TextFontFamily) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    var fontSize by remember { mutableFloatStateOf(16f) }
    var selectedColor by remember { mutableStateOf(Color(0xFF111111)) }
    var bold by remember { mutableStateOf(false) }
    var italic by remember { mutableStateOf(false) }
    var fontFamily by remember { mutableStateOf(TextFontFamily.SANS) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("Enter text (Unicode supported)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Size: ${fontSize.toInt()} pt", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = fontSize,
                    onValueChange = { fontSize = it },
                    valueRange = 8f..48f,
                    colors = SliderDefaults.colors(thumbColor = BrandRed, activeTrackColor = BrandRed),
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TextFontFamily.entries.forEach { family ->
                        val active = family == fontFamily
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) BrandRedSoft else MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, if (active) BrandRed else Color.Transparent, RoundedCornerShape(8.dp))
                                .clickable { fontFamily = family }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = family.label,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                color = if (active) BrandRed else MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextInkColorPalette.forEach { c ->
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(if (selectedColor == c) 2.5.dp else 1.dp, if (selectedColor == c) BrandRed else Color(0xFFD0D5DD), CircleShape)
                                .clickable { selectedColor = c },
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = bold, onCheckedChange = { bold = it })
                    Text("Bold", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.width(12.dp))
                    Checkbox(checked = italic, onCheckedChange = { italic = it })
                    Text("Italic", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = text.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                onClick = { onConfirm(text.trim(), fontSize, selectedColor.toArgb(), bold, italic, fontFamily) },
            ) { Text("Place") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
