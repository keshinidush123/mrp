package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ToolType
import com.example.ui.components.ToolArtworkIcon

private data class ToolTileData(
    val tool: ToolType,
    val label: String = tool.title,
    val showNewBadge: Boolean = false,
)

private data class ToolSection(
    val heading: String,
    val items: List<ToolTileData>,
)

@Composable
fun ToolsScreen(
    onToolClick: (ToolType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sections = remember {
        listOf(
            ToolSection(
                heading = "Convert",
                items = listOf(
                    ToolTileData(ToolType.IMAGE_TO_PDF, "Image to PDF"),
                    ToolTileData(ToolType.SCAN_TO_PDF, "Scan to PDF"),
                    ToolTileData(ToolType.TEXT_TO_PDF, "Text to PDF", showNewBadge = true),
                    ToolTileData(ToolType.ID_CARD, "ID card"),
                    ToolTileData(ToolType.WORD_TO_PDF, "Word to PDF"),
                    ToolTileData(ToolType.PDF_TO_WORD, "PDF to Word"),
                    ToolTileData(ToolType.PPT_TO_PDF, "PPT to PDF"),
                    ToolTileData(ToolType.PDF_TO_IMAGE, "PDF to Image"),
                    ToolTileData(ToolType.PDF_TO_LONG_IMAGE, "PDF to Long Image"),
                    ToolTileData(ToolType.IMAGE_TO_TEXT, "Image to Text"),
                ),
            ),
            ToolSection(
                heading = "Edit",
                items = listOf(
                    ToolTileData(ToolType.EDIT_TEXT, "Edit Text"),
                    ToolTileData(ToolType.ANNOTATE, "Annotate"),
                    ToolTileData(ToolType.SIGN, "Sign"),
                    ToolTileData(ToolType.MERGE_PDF, "Merge PDF"),
                    ToolTileData(ToolType.SPLIT_PDF, "Split PDF"),
                    ToolTileData(ToolType.COMPRESS_PDF, "Compress PDF"),
                    ToolTileData(ToolType.ADD_TEXT, "Add Text"),
                    ToolTileData(ToolType.ADD_WATERMARK, "Add Watermark"),
                ),
            ),
            ToolSection(
                heading = "Manage",
                items = listOf(
                    ToolTileData(ToolType.IMPORT_FILES, "Import files"),
                    ToolTileData(ToolType.CREATE_PDF, "Create PDF"),
                    ToolTileData(ToolType.PRINT_PDF, "Print PDF"),
                    ToolTileData(ToolType.LOCK_PDF, "Lock PDF"),
                    ToolTileData(ToolType.UNLOCK_PDF, "Unlock PDF"),
                    ToolTileData(ToolType.RECYCLE_BIN, "Recycle Bin"),
                ),
            ),
        )
    }

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val tileBg = if (isLight) Color(0xFFF3F6F9) else MaterialTheme.colorScheme.surfaceVariant
    val labelColor = if (isLight) Color(0xFF4F555E) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        sections.forEach { section ->
            item(key = "section_${section.heading}") {
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Text(
                        text = section.heading,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2).sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    val rows = section.items.chunked(4)
                    Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                rowItems.forEach { data ->
                                    ToolGridItem(
                                        data = data,
                                        tileBackground = tileBg,
                                        labelColor = labelColor,
                                        onClick = { onToolClick(data.tool) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(4 - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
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
private fun ToolGridItem(
    data: ToolTileData,
    tileBackground: Color,
    labelColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = data.label }
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag("tool_tile_${data.tool.name.lowercase()}_${data.label.lowercase().replace(' ', '_')}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tileBackground),
                contentAlignment = Alignment.Center,
            ) {
                ToolArtworkIcon(
                    tool = data.tool,
                    tileBackground = tileBackground,
                    size = 36.dp,
                )
            }
            if (data.showNewBadge) {
                NewSpeechBubbleBadge(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 10.dp, y = (-8).dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(9.dp))
        Text(
            text = data.label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.5.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = labelColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NewSpeechBubbleBadge(
    modifier: Modifier = Modifier,
) {
    val badgeRed = Color(0xFFFF2424)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(badgeRed)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "NEW",
                color = Color.White,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.2.sp,
                lineHeight = 10.sp,
            )
        }
        Canvas(
            modifier = Modifier
                .offset(x = 6.dp, y = (-1).dp)
                .width(7.dp)
                .height(4.dp),
        ) {
            val tail = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width * 0.5f, size.height)
                close()
            }
            drawPath(tail, color = badgeRed)
        }
    }
}
