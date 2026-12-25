package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.ToolType

private object ToolPalette {
    val Red = Color(0xFFEE4848)
    val RedSoft = Color(0xFFF68181)
    val Cyan = Color(0xFF10B2F0)
    val CyanSoft = Color(0xFF6CD1F8)
    val Orange = Color(0xFFF79C1B)
    val OrangeSoft = Color(0xFFFAC068)
    val Blue = Color(0xFF3370FF)
    val BlueSoft = Color(0xFF7FA5FF)
    val Purple = Color(0xFF8C52FF)
    val PurpleSoft = Color(0xFFBA96FF)
    val Green = Color(0xFF28C159)
    val White = Color.White
}

@Composable
fun ToolArtworkIcon(
    tool: ToolType,
    tileBackground: Color,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        when (tool) {
            ToolType.IMAGE_TO_PDF -> drawImageToPdf(w, h, tileBackground)
            ToolType.SCAN_TO_PDF, ToolType.SCAN -> drawScanToPdf(w, h)
            ToolType.TEXT_TO_PDF -> drawTextToPdf(w, h, tileBackground)
            ToolType.ID_CARD -> drawIdCard(w, h)
            ToolType.WORD_TO_PDF -> drawWordToPdf(w, h, tileBackground)
            ToolType.PDF_TO_WORD -> drawPdfToWord(w, h, tileBackground)
            ToolType.PPT_TO_PDF -> drawPptToPdf(w, h, tileBackground)
            ToolType.PDF_TO_IMAGE -> drawPdfToImage(w, h, tileBackground)
            ToolType.PDF_TO_LONG_IMAGE -> drawPdfToLongImage(w, h, tileBackground)
            ToolType.IMAGE_TO_TEXT -> drawImageToText(w, h)

            ToolType.EDIT_TEXT -> drawEditText(w, h, tileBackground)
            ToolType.ANNOTATE -> drawAnnotate(w, h)
            ToolType.SIGN -> drawSign(w, h)
            ToolType.MERGE_PDF -> drawMergePdf(w, h, tileBackground)
            ToolType.SPLIT_PDF -> drawSplitPdf(w, h, tileBackground)
            ToolType.COMPRESS_PDF -> drawCompressPdf(w, h)
            ToolType.ADD_TEXT -> drawAddText(w, h, tileBackground)
            ToolType.ADD_WATERMARK -> drawAddWatermark(w, h)

            ToolType.IMPORT_FILES -> drawImportFolder(w, h)
            ToolType.CREATE_PDF -> drawCreatePdf(w, h, tileBackground)
            ToolType.PRINT_PDF -> drawPrintPdf(w, h)
            ToolType.LOCK_PDF -> drawLockPdf(w, h, isOpen = false)
            ToolType.UNLOCK_PDF -> drawLockPdf(w, h, isOpen = true)
            ToolType.RECYCLE_BIN -> drawRecycleBin(w, h)

            else -> drawCreatePdf(w, h, tileBackground)
        }
    }
}

private fun DrawScope.drawCenteredText(
    text: String,
    cx: Float,
    cy: Float,
    textSize: Float,
    color: Color,
    bold: Boolean = true,
    serif: Boolean = false,
) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toArgb()
        this.textSize = textSize
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(
            if (serif) Typeface.SERIF else Typeface.SANS_SERIF,
            if (bold) Typeface.BOLD else Typeface.NORMAL,
        )
    }
    val fm = paint.fontMetrics
    val baseline = cy - (fm.ascent + fm.descent) / 2f
    drawContext.canvas.nativeCanvas.drawText(text, cx, baseline, paint)
}

/** Stylized PDF ribbon "A" loop centered inside (cx, cy) of radius-ish [r]. */
private fun DrawScope.drawPdfGlyph(
    cx: Float,
    cy: Float,
    r: Float,
    color: Color,
    strokeWidth: Float,
) {
    val path = Path().apply {
        moveTo(cx - r * 0.62f, cy + r * 0.56f)
        cubicTo(
            cx - r * 0.25f, cy - r * 0.15f,
            cx - r * 0.05f, cy - r * 0.72f,
            cx + r * 0.04f, cy - r * 0.72f,
        )
        cubicTo(
            cx + r * 0.15f, cy - r * 0.72f,
            cx + r * 0.34f, cy + r * 0.20f,
            cx + r * 0.66f, cy + r * 0.45f,
        )
    }
    drawPath(path, color = color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawLine(
        color = color,
        start = Offset(cx - r * 0.70f, cy + r * 0.24f),
        end = Offset(cx + r * 0.68f, cy + r * 0.16f),
        strokeWidth = strokeWidth * 0.92f,
        cap = StrokeCap.Round,
    )
}

/** Small overlapping rounded-square badge with tile cutout border at bottom-right. */
private fun DrawScope.drawSubBadge(
    left: Float,
    top: Float,
    badgeSize: Float,
    tileBg: Color,
    fillColor: Color,
    content: DrawScope.(cx: Float, cy: Float, bs: Float) -> Unit,
) {
    val pad = badgeSize * 0.13f
    drawRoundRect(
        color = tileBg,
        topLeft = Offset(left - pad, top - pad),
        size = Size(badgeSize + pad * 2f, badgeSize + pad * 2f),
        cornerRadius = CornerRadius(badgeSize * 0.34f),
    )
    drawRoundRect(
        color = fillColor,
        topLeft = Offset(left, top),
        size = Size(badgeSize, badgeSize),
        cornerRadius = CornerRadius(badgeSize * 0.26f),
    )
    content(left + badgeSize / 2f, top + badgeSize / 2f, badgeSize)
}

private fun DrawScope.drawMountainScene(
    left: Float,
    top: Float,
    boxSize: Float,
    color: Color,
) {
    // Sun dot
    drawCircle(
        color = color,
        radius = boxSize * 0.105f,
        center = Offset(left + boxSize * 0.70f, top + boxSize * 0.31f),
    )
    // Mountains silhouette
    val m = Path().apply {
        moveTo(left + boxSize * 0.12f, top + boxSize * 0.78f)
        lineTo(left + boxSize * 0.39f, top + boxSize * 0.42f)
        lineTo(left + boxSize * 0.56f, top + boxSize * 0.63f)
        lineTo(left + boxSize * 0.67f, top + boxSize * 0.52f)
        lineTo(left + boxSize * 0.88f, top + boxSize * 0.78f)
        close()
    }
    drawPath(m, color = color)
}

private fun DrawScope.drawCornerBrackets(
    inset: Float,
    w: Float,
    h: Float,
    arm: Float,
    stroke: Float,
    color: Color,
) {
    val s = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val l = inset
    val t = inset
    val r = w - inset
    val b = h - inset
    val p = Path().apply {
        // Top-left
        moveTo(l, t + arm)
        lineTo(l, t)
        lineTo(l + arm, t)
        // Top-right
        moveTo(r - arm, t)
        lineTo(r, t)
        lineTo(r, t + arm)
        // Bottom-left
        moveTo(l, b - arm)
        lineTo(l, b)
        lineTo(l + arm, b)
        // Bottom-right
        moveTo(r - arm, b)
        lineTo(r, b)
        lineTo(r, b - arm)
    }
    drawPath(p, color = color, style = s)
}

// ---------- CONVERT ----------

private fun DrawScope.drawImageToPdf(w: Float, h: Float, tileBg: Color) {
    val mainSize = w * 0.72f
    val ox = w * 0.08f
    val oy = h * 0.10f
    drawRoundRect(
        color = ToolPalette.Red,
        topLeft = Offset(ox, oy),
        size = Size(mainSize, mainSize),
        cornerRadius = CornerRadius(w * 0.16f),
    )
    drawMountainScene(ox, oy, mainSize, ToolPalette.White)

    val bs = w * 0.42f
    drawSubBadge(w - bs - w * 0.05f, h - bs - h * 0.06f, bs, tileBg, ToolPalette.RedSoft) { cx, cy, s ->
        drawPdfGlyph(cx, cy, s * 0.34f, ToolPalette.White, s * 0.095f)
    }
}

private fun DrawScope.drawScanToPdf(w: Float, h: Float) {
    drawCornerBrackets(w * 0.12f, w, h, w * 0.18f, w * 0.085f, ToolPalette.Cyan)
    // Inner rounded frame
    drawRoundRect(
        color = ToolPalette.Cyan,
        topLeft = Offset(w * 0.25f, h * 0.28f),
        size = Size(w * 0.50f, h * 0.44f),
        cornerRadius = CornerRadius(w * 0.08f),
        style = Stroke(width = w * 0.07f),
    )
    // Horizontal scan bar protruding slightly
    drawLine(
        color = ToolPalette.Cyan,
        start = Offset(w * 0.15f, h * 0.50f),
        end = Offset(w * 0.85f, h * 0.50f),
        strokeWidth = w * 0.085f,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawTextToPdf(w: Float, h: Float, tileBg: Color) {
    val mainSize = w * 0.72f
    val ox = w * 0.08f
    val oy = h * 0.10f
    drawRoundRect(
        color = ToolPalette.Cyan,
        topLeft = Offset(ox, oy),
        size = Size(mainSize, mainSize),
        cornerRadius = CornerRadius(w * 0.16f),
    )
    drawCenteredText("T", ox + mainSize * 0.46f, oy + mainSize * 0.48f, mainSize * 0.66f, ToolPalette.White)

    val bs = w * 0.42f
    drawSubBadge(w - bs - w * 0.05f, h - bs - h * 0.06f, bs, tileBg, ToolPalette.CyanSoft) { cx, cy, s ->
        drawPdfGlyph(cx, cy, s * 0.34f, ToolPalette.White, s * 0.095f)
    }
}

private fun DrawScope.drawIdCard(w: Float, h: Float) {
    // Subtle back tab on top-left
    drawRoundRect(
        color = ToolPalette.OrangeSoft,
        topLeft = Offset(w * 0.18f, h * 0.18f),
        size = Size(w * 0.40f, h * 0.18f),
        cornerRadius = CornerRadius(w * 0.08f),
    )
    // Main card
    drawRoundRect(
        color = ToolPalette.Orange,
        topLeft = Offset(w * 0.09f, h * 0.25f),
        size = Size(w * 0.82f, h * 0.54f),
        cornerRadius = CornerRadius(w * 0.12f),
    )
    // Person head + shoulders
    drawCircle(
        color = ToolPalette.White,
        radius = w * 0.085f,
        center = Offset(w * 0.31f, h * 0.44f),
    )
    drawRoundRect(
        color = ToolPalette.White,
        topLeft = Offset(w * 0.20f, h * 0.55f),
        size = Size(w * 0.22f, h * 0.13f),
        cornerRadius = CornerRadius(w * 0.065f),
    )
    // Text lines on right
    drawLine(ToolPalette.White, Offset(w * 0.51f, h * 0.46f), Offset(w * 0.78f, h * 0.46f), w * 0.075f, StrokeCap.Round)
    drawLine(ToolPalette.White, Offset(w * 0.51f, h * 0.61f), Offset(w * 0.71f, h * 0.61f), w * 0.075f, StrokeCap.Round)
}

private fun DrawScope.drawWordToPdf(w: Float, h: Float, tileBg: Color) {
    val mainSize = w * 0.72f
    val ox = w * 0.08f
    val oy = h * 0.10f
    drawRoundRect(
        color = ToolPalette.Blue,
        topLeft = Offset(ox, oy),
        size = Size(mainSize, mainSize),
        cornerRadius = CornerRadius(w * 0.16f),
    )
    drawCenteredText("W", ox + mainSize * 0.46f, oy + mainSize * 0.48f, mainSize * 0.56f, ToolPalette.White)

    val bs = w * 0.42f
    drawSubBadge(w - bs - w * 0.05f, h - bs - h * 0.06f, bs, tileBg, ToolPalette.BlueSoft) { cx, cy, s ->
        drawPdfGlyph(cx, cy, s * 0.34f, ToolPalette.White, s * 0.095f)
    }
}

private fun DrawScope.drawPdfToWord(w: Float, h: Float, tileBg: Color) {
    val mainSize = w * 0.72f
    val ox = w * 0.08f
    val oy = h * 0.10f
    drawRoundRect(
        color = ToolPalette.Purple,
        topLeft = Offset(ox, oy),
        size = Size(mainSize, mainSize),
        cornerRadius = CornerRadius(w * 0.16f),
    )
    drawPdfGlyph(ox + mainSize * 0.46f, oy + mainSize * 0.48f, mainSize * 0.30f, ToolPalette.White, mainSize * 0.09f)

    val bs = w * 0.42f
    drawSubBadge(w - bs - w * 0.05f, h - bs - h * 0.06f, bs, tileBg, ToolPalette.PurpleSoft) { cx, cy, s ->
        drawCenteredText("W", cx, cy, s * 0.62f, ToolPalette.White)
    }
}

private fun DrawScope.drawPptToPdf(w: Float, h: Float, tileBg: Color) {
    val mainSize = w * 0.72f
    val ox = w * 0.08f
    val oy = h * 0.10f
    drawRoundRect(
        color = ToolPalette.Orange,
        topLeft = Offset(ox, oy),
        size = Size(mainSize, mainSize),
        cornerRadius = CornerRadius(w * 0.16f),
    )
    // Crisp pie chart icon
    val pr = mainSize * 0.30f
    val pcx = ox + mainSize * 0.48f
    val pcy = oy + mainSize * 0.48f
    drawCircle(
        color = ToolPalette.White,
        radius = pr,
        center = Offset(pcx, pcy),
        style = Stroke(width = mainSize * 0.075f),
    )
    drawLine(ToolPalette.White, Offset(pcx, pcy), Offset(pcx, pcy - pr), mainSize * 0.075f, StrokeCap.Round)
    drawLine(ToolPalette.White, Offset(pcx, pcy), Offset(pcx + pr, pcy), mainSize * 0.075f, StrokeCap.Round)

    val bs = w * 0.42f
    drawSubBadge(w - bs - w * 0.05f, h - bs - h * 0.06f, bs, tileBg, ToolPalette.OrangeSoft) { cx, cy, s ->
        drawPdfGlyph(cx, cy, s * 0.34f, ToolPalette.White, s * 0.095f)
    }
}

private fun DrawScope.drawPdfToImage(w: Float, h: Float, tileBg: Color) {
    val mainSize = w * 0.72f
    val ox = w * 0.08f
    val oy = h * 0.10f
    drawRoundRect(
        color = ToolPalette.Red,
        topLeft = Offset(ox, oy),
        size = Size(mainSize, mainSize),
        cornerRadius = CornerRadius(w * 0.16f),
    )
    drawPdfGlyph(ox + mainSize * 0.46f, oy + mainSize * 0.48f, mainSize * 0.30f, ToolPalette.White, mainSize * 0.09f)

    val bs = w * 0.42f
    drawSubBadge(w - bs - w * 0.05f, h - bs - h * 0.06f, bs, tileBg, ToolPalette.RedSoft) { cx, cy, s ->
        drawMountainScene(cx - s / 2f, cy - s / 2f, s, ToolPalette.White)
    }
}

private fun DrawScope.drawPdfToLongImage(w: Float, h: Float, tileBg: Color) {
    val mainSize = w * 0.68f
    val ox = w * 0.06f
    val oy = h * 0.09f
    drawRoundRect(
        color = ToolPalette.Orange,
        topLeft = Offset(ox, oy),
        size = Size(mainSize, mainSize),
        cornerRadius = CornerRadius(w * 0.16f),
    )
    drawPdfGlyph(ox + mainSize * 0.42f, oy + mainSize * 0.48f, mainSize * 0.28f, ToolPalette.White, mainSize * 0.085f)

    // Tall fading long-image card overlapping right
    val rx = w * 0.46f
    val ry = h * 0.26f
    val rw = w * 0.46f
    val rh = h * 0.68f
    val pad = w * 0.045f
    drawRoundRect(
        color = tileBg,
        topLeft = Offset(rx - pad, ry - pad),
        size = Size(rw + pad * 2f, rh + pad),
        cornerRadius = CornerRadius(w * 0.13f),
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(ToolPalette.OrangeSoft, ToolPalette.OrangeSoft.copy(alpha = 0.25f)),
            startY = ry,
            endY = ry + rh,
        ),
        topLeft = Offset(rx, ry),
        size = Size(rw, rh),
        cornerRadius = CornerRadius(w * 0.11f),
    )
    drawMountainScene(rx, ry + rh * 0.04f, rw, ToolPalette.White)
    // Dashed divider line representing stitched pages
    drawLine(
        color = ToolPalette.White,
        start = Offset(rx + rw * 0.10f, ry + rh * 0.66f),
        end = Offset(rx + rw * 0.90f, ry + rh * 0.66f),
        strokeWidth = w * 0.04f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.07f, w * 0.05f), 0f),
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawImageToText(w: Float, h: Float) {
    drawCornerBrackets(w * 0.11f, w, h, w * 0.18f, w * 0.085f, ToolPalette.Green)
    drawRoundRect(
        color = ToolPalette.Green,
        topLeft = Offset(w * 0.21f, h * 0.28f),
        size = Size(w * 0.58f, h * 0.44f),
        cornerRadius = CornerRadius(w * 0.10f),
    )
    drawCenteredText("OCR", w / 2f, h / 2f + h * 0.01f, w * 0.255f, ToolPalette.White)
}

// ---------- EDIT ----------

private fun DrawScope.drawEditText(w: Float, h: Float, tileBg: Color) {
    val l = w * 0.18f
    val t = h * 0.18f
    val s = w * 0.64f
    drawRoundRect(
        color = ToolPalette.Blue,
        topLeft = Offset(l, t),
        size = Size(s, s),
        cornerRadius = CornerRadius(w * 0.06f),
        style = Stroke(width = w * 0.08f),
    )
    // 4 corner anchor handles
    val hs = w * 0.16f
    val corners = listOf(
        Offset(l - hs / 2f, t - hs / 2f),
        Offset(l + s - hs / 2f, t - hs / 2f),
        Offset(l - hs / 2f, t + s - hs / 2f),
        Offset(l + s - hs / 2f, t + s - hs / 2f),
    )
    corners.forEach { pos ->
        drawRoundRect(
            color = ToolPalette.Blue,
            topLeft = pos,
            size = Size(hs, hs),
            cornerRadius = CornerRadius(hs * 0.28f),
        )
        drawCircle(
            color = tileBg,
            radius = hs * 0.15f,
            center = Offset(pos.x + hs / 2f, pos.y + hs / 2f),
        )
    }
    drawCenteredText("T", w / 2f, h / 2f + h * 0.01f, w * 0.42f, ToolPalette.Blue, bold = true, serif = true)
}

private fun DrawScope.drawFoldedDoc(w: Float, h: Float, color: Color, left: Float = w * 0.16f, top: Float = h * 0.10f, dw: Float = w * 0.64f, dh: Float = h * 0.80f) {
    val fold = dw * 0.30f
    val r = dw * 0.14f
    val p = Path().apply {
        moveTo(left + r, top)
        lineTo(left + dw - fold, top)
        lineTo(left + dw, top + fold)
        lineTo(left + dw, top + dh - r)
        quadraticTo(left + dw, top + dh, left + dw - r, top + dh)
        lineTo(left + r, top + dh)
        quadraticTo(left, top + dh, left, top + dh - r)
        lineTo(left, top + r)
        quadraticTo(left, top, left + r, top)
        close()
    }
    drawPath(p, color = color)
}

private fun DrawScope.drawAnnotate(w: Float, h: Float) {
    drawFoldedDoc(w, h, ToolPalette.Purple, left = w * 0.18f, top = h * 0.10f, dw = w * 0.64f, dh = h * 0.80f)
    // Tilted white highlighter marker inside doc
    rotate(degrees = 40f, pivot = Offset(w * 0.48f, h * 0.56f)) {
        drawRoundRect(
            color = ToolPalette.White,
            topLeft = Offset(w * 0.38f, h * 0.34f),
            size = Size(w * 0.21f, h * 0.31f),
            cornerRadius = CornerRadius(w * 0.045f),
        )
        // Chisel tip
        val tip = Path().apply {
            moveTo(w * 0.41f, h * 0.68f)
            lineTo(w * 0.56f, h * 0.68f)
            lineTo(w * 0.52f, h * 0.77f)
            lineTo(w * 0.41f, h * 0.73f)
            close()
        }
        drawPath(tip, color = ToolPalette.White)
    }
}

private fun DrawScope.drawSign(w: Float, h: Float) {
    // Clipboard body
    drawRoundRect(
        color = ToolPalette.Green,
        topLeft = Offset(w * 0.18f, h * 0.17f),
        size = Size(w * 0.64f, h * 0.73f),
        cornerRadius = CornerRadius(w * 0.10f),
    )
    // Top clip
    drawRoundRect(
        color = ToolPalette.Green,
        topLeft = Offset(w * 0.35f, h * 0.09f),
        size = Size(w * 0.30f, h * 0.14f),
        cornerRadius = CornerRadius(w * 0.06f),
    )
    drawLine(
        color = ToolPalette.White,
        start = Offset(w * 0.42f, h * 0.17f),
        end = Offset(w * 0.58f, h * 0.17f),
        strokeWidth = w * 0.045f,
        cap = StrokeCap.Round,
    )
    // Fountain pen nib rotated inside clipboard
    rotate(degrees = 38f, pivot = Offset(w * 0.50f, h * 0.56f)) {
        val nib = Path().apply {
            moveTo(w * 0.50f, h * 0.34f)
            lineTo(w * 0.63f, h * 0.58f)
            lineTo(w * 0.57f, h * 0.72f)
            lineTo(w * 0.43f, h * 0.72f)
            lineTo(w * 0.37f, h * 0.58f)
            close()
        }
        drawPath(nib, color = ToolPalette.White)
        drawLine(ToolPalette.Green, Offset(w * 0.50f, h * 0.35f), Offset(w * 0.50f, h * 0.54f), w * 0.035f, StrokeCap.Round)
        drawCircle(ToolPalette.Green, radius = w * 0.042f, center = Offset(w * 0.50f, h * 0.56f))
    }
}

private fun DrawScope.drawMergePdf(w: Float, h: Float, tileBg: Color) {
    val sq = w * 0.52f
    // Back square (top-right)
    drawRoundRect(
        color = ToolPalette.OrangeSoft,
        topLeft = Offset(w * 0.36f, h * 0.12f),
        size = Size(sq, sq),
        cornerRadius = CornerRadius(w * 0.12f),
    )
    // Front square with cutout
    val pad = w * 0.05f
    drawRoundRect(
        color = tileBg,
        topLeft = Offset(w * 0.12f - pad, h * 0.36f - pad),
        size = Size(sq + pad * 2f, sq + pad * 2f),
        cornerRadius = CornerRadius(w * 0.15f),
    )
    drawRoundRect(
        color = ToolPalette.Orange,
        topLeft = Offset(w * 0.12f, h * 0.36f),
        size = Size(sq, sq),
        cornerRadius = CornerRadius(w * 0.12f),
    )
    // Inward diagonal arrow pointing down-left
    val s = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawLine(ToolPalette.White, Offset(w * 0.49f, h * 0.51f), Offset(w * 0.27f, h * 0.73f), w * 0.075f, StrokeCap.Round)
    val head = Path().apply {
        moveTo(w * 0.27f, h * 0.56f)
        lineTo(w * 0.27f, h * 0.73f)
        lineTo(w * 0.44f, h * 0.73f)
    }
    drawPath(head, color = ToolPalette.White, style = s)
}

private fun DrawScope.drawSplitPdf(w: Float, h: Float, tileBg: Color) {
    val sq = w * 0.52f
    // Back square (top-right)
    drawRoundRect(
        color = ToolPalette.RedSoft,
        topLeft = Offset(w * 0.36f, h * 0.12f),
        size = Size(sq, sq),
        cornerRadius = CornerRadius(w * 0.12f),
    )
    // Front square with cutout
    val pad = w * 0.05f
    drawRoundRect(
        color = tileBg,
        topLeft = Offset(w * 0.12f - pad, h * 0.36f - pad),
        size = Size(sq + pad * 2f, sq + pad * 2f),
        cornerRadius = CornerRadius(w * 0.15f),
    )
    drawRoundRect(
        color = ToolPalette.Red,
        topLeft = Offset(w * 0.12f, h * 0.36f),
        size = Size(sq, sq),
        cornerRadius = CornerRadius(w * 0.12f),
    )
    // Outward diagonal arrow pointing up-right
    val s = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawLine(ToolPalette.White, Offset(w * 0.27f, h * 0.73f), Offset(w * 0.49f, h * 0.51f), w * 0.075f, StrokeCap.Round)
    val head = Path().apply {
        moveTo(w * 0.32f, h * 0.51f)
        lineTo(w * 0.49f, h * 0.51f)
        lineTo(w * 0.49f, h * 0.68f)
    }
    drawPath(head, color = ToolPalette.White, style = s)
}

private fun DrawScope.drawCompressPdf(w: Float, h: Float) {
    // Center rounded green body pinched horizontally
    val body = Path().apply {
        moveTo(w * 0.31f, h * 0.22f)
        lineTo(w * 0.69f, h * 0.22f)
        quadraticTo(w * 0.58f, h * 0.50f, w * 0.69f, h * 0.78f)
        lineTo(w * 0.31f, h * 0.78f)
        quadraticTo(w * 0.42f, h * 0.50f, w * 0.31f, h * 0.22f)
        close()
    }
    drawPath(body, color = ToolPalette.Green)
    // Two inward squeeze brackets on left & right
    val arcStroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round)
    drawArc(
        color = ToolPalette.Green,
        startAngle = -55f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(-w * 0.20f, h * 0.16f),
        size = Size(w * 0.44f, h * 0.68f),
        style = arcStroke,
    )
    drawArc(
        color = ToolPalette.Green,
        startAngle = 125f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(w * 0.76f, h * 0.16f),
        size = Size(w * 0.44f, h * 0.68f),
        style = arcStroke,
    )
    // Two crisp white horizontal lines in center
    drawLine(ToolPalette.White, Offset(w * 0.42f, h * 0.43f), Offset(w * 0.58f, h * 0.43f), w * 0.068f, StrokeCap.Round)
    drawLine(ToolPalette.White, Offset(w * 0.42f, h * 0.58f), Offset(w * 0.58f, h * 0.58f), w * 0.068f, StrokeCap.Round)
}

private fun DrawScope.drawAddText(w: Float, h: Float, tileBg: Color) {
    val mainSize = w * 0.68f
    val ox = w * 0.10f
    val oy = h * 0.12f
    drawRoundRect(
        color = ToolPalette.Cyan,
        topLeft = Offset(ox, oy),
        size = Size(mainSize, mainSize),
        cornerRadius = CornerRadius(w * 0.14f),
        style = Stroke(width = w * 0.082f),
    )
    drawCenteredText("T", ox + mainSize / 2f, oy + mainSize / 2f + h * 0.01f, mainSize * 0.62f, ToolPalette.Cyan)

    // Bottom-right plus circle with cutout
    val cr = w * 0.22f
    val cx = w * 0.74f
    val cy = h * 0.74f
    drawCircle(tileBg, radius = cr + w * 0.055f, center = Offset(cx, cy))
    drawCircle(ToolPalette.Cyan, radius = cr, center = Offset(cx, cy))
    val arm = cr * 0.48f
    drawLine(ToolPalette.White, Offset(cx - arm, cy), Offset(cx + arm, cy), w * 0.072f, StrokeCap.Round)
    drawLine(ToolPalette.White, Offset(cx, cy - arm), Offset(cx, cy + arm), w * 0.072f, StrokeCap.Round)
}

private fun DrawScope.drawAddWatermark(w: Float, h: Float) {
    drawFoldedDoc(w, h, ToolPalette.Purple, left = w * 0.18f, top = h * 0.10f, dw = w * 0.64f, dh = h * 0.80f)
    val waveStroke = Stroke(width = w * 0.062f, cap = StrokeCap.Round)
    val ys = listOf(h * 0.40f, h * 0.54f, h * 0.68f)
    ys.forEach { y ->
        val wave = Path().apply {
            moveTo(w * 0.29f, y)
            cubicTo(w * 0.37f, y - h * 0.075f, w * 0.43f, y + h * 0.075f, w * 0.50f, y)
            cubicTo(w * 0.57f, y - h * 0.075f, w * 0.63f, y + h * 0.075f, w * 0.71f, y)
        }
        drawPath(wave, color = ToolPalette.White, style = waveStroke)
    }
}

// ---------- MANAGE ----------

private fun DrawScope.drawImportFolder(w: Float, h: Float) {
    // Back tab
    val tab = Path().apply {
        moveTo(w * 0.10f, h * 0.28f)
        quadraticTo(w * 0.10f, h * 0.20f, w * 0.18f, h * 0.20f)
        lineTo(w * 0.40f, h * 0.20f)
        lineTo(w * 0.48f, h * 0.30f)
        lineTo(w * 0.82f, h * 0.30f)
        quadraticTo(w * 0.90f, h * 0.30f, w * 0.90f, h * 0.38f)
        lineTo(w * 0.90f, h * 0.73f)
        quadraticTo(w * 0.90f, h * 0.82f, w * 0.81f, h * 0.82f)
        lineTo(w * 0.19f, h * 0.82f)
        quadraticTo(w * 0.10f, h * 0.82f, w * 0.10f, h * 0.73f)
        close()
    }
    drawPath(tab, color = ToolPalette.Blue)
    // Subtle crisp white seam bar inside folder
    drawLine(
        color = ToolPalette.White.copy(alpha = 0.85f),
        start = Offset(w * 0.11f, h * 0.40f),
        end = Offset(w * 0.89f, h * 0.40f),
        strokeWidth = w * 0.045f,
    )
}

private fun DrawScope.drawCreatePdf(w: Float, h: Float, tileBg: Color) {
    drawFoldedDoc(w, h, ToolPalette.Red, left = w * 0.14f, top = h * 0.10f, dw = w * 0.60f, dh = h * 0.76f)
    val cr = w * 0.23f
    val cx = w * 0.72f
    val cy = h * 0.72f
    drawCircle(tileBg, radius = cr + w * 0.06f, center = Offset(cx, cy))
    drawCircle(ToolPalette.Red, radius = cr, center = Offset(cx, cy))
    val arm = cr * 0.48f
    drawLine(ToolPalette.White, Offset(cx - arm, cy), Offset(cx + arm, cy), w * 0.072f, StrokeCap.Round)
    drawLine(ToolPalette.White, Offset(cx, cy - arm), Offset(cx, cy + arm), w * 0.072f, StrokeCap.Round)
}

private fun DrawScope.drawPrintPdf(w: Float, h: Float) {
    // Top paper
    drawRoundRect(
        color = ToolPalette.OrangeSoft,
        topLeft = Offset(w * 0.25f, h * 0.11f),
        size = Size(w * 0.50f, h * 0.24f),
        cornerRadius = CornerRadius(w * 0.06f),
    )
    // Printer body
    drawRoundRect(
        color = ToolPalette.Orange,
        topLeft = Offset(w * 0.10f, h * 0.30f),
        size = Size(w * 0.80f, h * 0.40f),
        cornerRadius = CornerRadius(w * 0.12f),
    )
    // Small white indicator dot
    drawCircle(ToolPalette.White, radius = w * 0.045f, center = Offset(w * 0.76f, h * 0.42f))
    // Bottom white paper tray + printed sheet
    drawRoundRect(
        color = ToolPalette.White,
        topLeft = Offset(w * 0.22f, h * 0.52f),
        size = Size(w * 0.56f, h * 0.34f),
        cornerRadius = CornerRadius(w * 0.07f),
    )
    drawRoundRect(
        color = ToolPalette.OrangeSoft,
        topLeft = Offset(w * 0.27f, h * 0.57f),
        size = Size(w * 0.46f, h * 0.28f),
        cornerRadius = CornerRadius(w * 0.05f),
    )
}

private fun DrawScope.drawLockPdf(w: Float, h: Float, isOpen: Boolean) {
    val color = if (isOpen) ToolPalette.Purple else ToolPalette.Cyan
    val shackleStroke = Stroke(width = w * 0.105f, cap = StrokeCap.Round)
    val shacklePath = Path().apply {
        val left = if (isOpen) w * 0.18f else w * 0.29f
        val right = if (isOpen) w * 0.58f else w * 0.71f
        val top = if (isOpen) h * 0.08f else h * 0.13f
        val arcBottom = top + h * 0.36f
        if (isOpen) {
            moveTo(right, h * 0.46f)
            lineTo(right, top + h * 0.18f)
            arcTo(
                rect = Rect(left, top, right, arcBottom),
                startAngleDegrees = 0f,
                sweepAngleDegrees = -180f,
                forceMoveTo = false,
            )
            lineTo(left, top + h * 0.28f)
        } else {
            moveTo(left, h * 0.46f)
            lineTo(left, top + h * 0.18f)
            arcTo(
                rect = Rect(left, top, right, arcBottom),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false,
            )
            lineTo(right, h * 0.46f)
        }
    }
    drawPath(shacklePath, color = color, style = shackleStroke)
    // Lock body
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.16f, h * 0.42f),
        size = Size(w * 0.68f, h * 0.48f),
        cornerRadius = CornerRadius(w * 0.15f),
    )
    // White keyhole slot
    drawLine(
        color = ToolPalette.White,
        start = Offset(w * 0.50f, h * 0.58f),
        end = Offset(w * 0.50f, h * 0.73f),
        strokeWidth = w * 0.09f,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawRecycleBin(w: Float, h: Float) {
    // Handle
    drawRoundRect(
        color = ToolPalette.Green,
        topLeft = Offset(w * 0.37f, h * 0.10f),
        size = Size(w * 0.26f, h * 0.12f),
        cornerRadius = CornerRadius(w * 0.05f),
    )
    // Lid bar
    drawRoundRect(
        color = ToolPalette.Green,
        topLeft = Offset(w * 0.14f, h * 0.20f),
        size = Size(w * 0.72f, h * 0.11f),
        cornerRadius = CornerRadius(w * 0.055f),
    )
    // Bin body
    val body = Path().apply {
        moveTo(w * 0.21f, h * 0.36f)
        lineTo(w * 0.79f, h * 0.36f)
        lineTo(w * 0.73f, h * 0.80f)
        quadraticTo(w * 0.72f, h * 0.89f, w * 0.63f, h * 0.89f)
        lineTo(w * 0.37f, h * 0.89f)
        quadraticTo(w * 0.28f, h * 0.89f, w * 0.27f, h * 0.80f)
        close()
    }
    drawPath(body, color = ToolPalette.Green)
    // 3 white vertical slots
    listOf(0.37f, 0.50f, 0.63f).forEach { x ->
        drawLine(
            color = ToolPalette.White,
            start = Offset(w * x, h * 0.49f),
            end = Offset(w * x, h * 0.73f),
            strokeWidth = w * 0.07f,
            cap = StrokeCap.Round,
        )
    }
}
