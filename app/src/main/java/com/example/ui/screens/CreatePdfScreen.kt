package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CropLandscape
import androidx.compose.material.icons.rounded.CropPortrait
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PageColorOption
import com.example.data.model.PageOrientation
import com.example.data.model.PageSizeOption
import com.example.data.model.PageStyle
import com.example.engine.FormatUtils
import com.example.ui.theme.BrandRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePdfScreen(
    isProcessing: Boolean,
    onBack: () -> Unit,
    onCreate: (String, PageStyle, PageSizeOption, PageColorOption, PageOrientation, Int) -> Unit,
) {
    BackHandler(onBack = onBack)

    var selectedStyle by remember { mutableStateOf(PageStyle.BLANK) }
    var fileName by remember { mutableStateOf(FormatUtils.defaultCreatePdfName()) }
    var selectedSize by remember { mutableStateOf(PageSizeOption.A4) }
    var selectedColor by remember { mutableStateOf(PageColorOption.WHITE) }
    var selectedOrientation by remember { mutableStateOf(PageOrientation.PORTRAIT) }
    var pageCount by remember { mutableIntStateOf(1) }

    var showNameDialog by remember { mutableStateOf(false) }
    var showSizeSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        // App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("create_pdf_back")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = "Create PDF",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        // Scrollable config body
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 18.dp),
        ) {
            // Page style section
            Text(
                text = "Page style",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                PageStyle.entries.forEach { style ->
                    val isSelected = style == selectedStyle
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { selectedStyle = style }
                            .testTag("page_style_${style.name.lowercase()}"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 86.dp, height = 112.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(selectedColor.color)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) BrandRed else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(12.dp),
                                ),
                        ) {
                            PageStylePreviewCanvas(style = style, modifier = Modifier.fillMaxSize())
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(BrandRed),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (isSelected) BrandRed else MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            // File Name row
            ConfigRow(
                label = "File Name",
                value = fileName,
                testTag = "create_pdf_filename_row",
                onClick = { showNameDialog = true },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(horizontal = 16.dp))

            // Page Size row
            ConfigRow(
                label = "Page size",
                value = selectedSize.label,
                testTag = "create_pdf_pagesize_row",
                onClick = { showSizeSheet = true },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(horizontal = 16.dp))

            // Page Color swatches
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Page Color",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PageColorOption.entries.forEach { option ->
                        val isSelected = option == selectedColor
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(option.color)
                                .border(
                                    width = if (isSelected) 1.8.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onBackground else Color(0xFFD5D9E2),
                                    shape = RoundedCornerShape(8.dp),
                                )
                                .clickable { selectedColor = option }
                                .testTag("page_color_${option.name.lowercase()}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = option.label,
                                    tint = Color(0xFF111111),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(horizontal = 16.dp))

            // Orientation row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Orientation",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OrientationButton(
                        selected = selectedOrientation == PageOrientation.PORTRAIT,
                        label = "Portrait",
                        testTag = "orientation_portrait",
                        onClick = { selectedOrientation = PageOrientation.PORTRAIT },
                        icon = { tint -> Icon(Icons.Rounded.CropPortrait, contentDescription = "Portrait", tint = tint) },
                    )
                    OrientationButton(
                        selected = selectedOrientation == PageOrientation.LANDSCAPE,
                        label = "Landscape",
                        testTag = "orientation_landscape",
                        onClick = { selectedOrientation = PageOrientation.LANDSCAPE },
                        icon = { tint -> Icon(Icons.Rounded.CropLandscape, contentDescription = "Landscape", tint = tint) },
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(horizontal = 16.dp))

            // Page Count stepper
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Page count",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 4.dp),
                ) {
                    IconButton(
                        onClick = { if (pageCount > 1) pageCount-- },
                        enabled = pageCount > 1,
                        modifier = Modifier.testTag("page_count_minus"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Decrease pages",
                            tint = if (pageCount > 1) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "$pageCount",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )
                    IconButton(
                        onClick = { if (pageCount < 100) pageCount++ },
                        enabled = pageCount < 100,
                        modifier = Modifier.testTag("page_count_plus"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Increase pages",
                            tint = if (pageCount < 100) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Bottom full-width red pill Create button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            Button(
                onClick = {
                    onCreate(fileName, selectedStyle, selectedSize, selectedColor, selectedOrientation, pageCount)
                },
                enabled = !isProcessing,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandRed,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("create_pdf_submit_button"),
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp),
                    )
                } else {
                    Text(
                        text = "Create",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
                    )
                }
            }
        }
    }

    if (showNameDialog) {
        var draft by remember { mutableStateOf(fileName.substringBeforeLast('.')) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            containerColor = MaterialTheme.colorScheme.background,
            title = { Text("File Name", style = MaterialTheme.typography.titleMedium) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    suffix = { Text(".pdf") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleaned = draft.trim()
                        if (cleaned.isNotEmpty()) fileName = "$cleaned.pdf"
                        showNameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                ) { Text("Done") }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showSizeSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSizeSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 28.dp),
            ) {
                Text(
                    text = "Page size",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                PageSizeOption.entries.forEach { sizeOption ->
                    val isSelected = sizeOption == selectedSize
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedSize = sizeOption
                                showSizeSheet = false
                            }
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .testTag("page_size_option_${sizeOption.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sizeOption.label,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (isSelected) BrandRed else MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = sizeOption.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(BrandRed),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PageStylePreviewCanvas(style: PageStyle, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val lineColor = Color(0xFFD0D5DD)
        val majorColor = Color(0xFF9EA6B2)
        val marginColor = BrandRed.copy(alpha = 0.45f)
        when (style) {
            PageStyle.BLANK -> Unit
            PageStyle.LINE -> {
                var y = 18.dp.toPx()
                val step = 10.dp.toPx()
                while (y < size.height - 10.dp.toPx()) {
                    drawLine(lineColor, Offset(8.dp.toPx(), y), Offset(size.width - 8.dp.toPx(), y), strokeWidth = 1.dp.toPx())
                    y += step
                }
                drawLine(marginColor, Offset(18.dp.toPx(), 0f), Offset(18.dp.toPx(), size.height), strokeWidth = 1.dp.toPx())
            }
            PageStyle.GRID -> {
                val step = 12.dp.toPx()
                var x = step
                while (x < size.width) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.8.dp.toPx())
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.8.dp.toPx())
                    y += step
                }
            }
            PageStyle.GRAPH -> {
                val step = 6.dp.toPx()
                var xi = 0
                var x = 0f
                while (x <= size.width) {
                    drawLine(if (xi % 3 == 0) majorColor else lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.7.dp.toPx())
                    x += step
                    xi++
                }
                var yi = 0
                var y = 0f
                while (y <= size.height) {
                    drawLine(if (yi % 3 == 0) majorColor else lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.7.dp.toPx())
                    y += step
                    yi++
                }
            }
        }
    }
}

@Composable
private fun ConfigRow(
    label: String,
    value: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 18.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun OrientationButton(
    selected: Boolean,
    label: String,
    testTag: String,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
) {
    val tint = if (selected) BrandRed else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) BrandRed.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = if (selected) 1.5.dp else 0.dp,
                color = if (selected) BrandRed else Color.Transparent,
                shape = RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        icon(tint)
    }
}
