package com.example.engine

import androidx.annotation.FontRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.example.R
import com.example.ui.theme.BrandRed
import com.example.ui.theme.HighlightYellow

enum class EditTool { EDIT_TEXT, INSERT_TEXT, INSERT_IMAGE }

enum class AnnotateTool(val label: String) {
    DOODLE("Doodle"),
    TEXT_HIGHLIGHT("Text highlight"),
    AREA_HIGHLIGHT("Area highlight"),
    UNDERLINE("Underline"),
    STRIKETHROUGH("Strikethrough"),
    COPY("Copy"),
}

enum class FillOutTool(val label: String) {
    TEXT("Text"),
    SIGNATURE("Signature"),
    DATE("Date"),
    CHECK("Check"),
    CROSS("Cross"),
    DOT("Dot"),
    CHECKBOX("Checkbox"),
}

enum class FillOutPanelMode {
    TOOLS,
    KEYBOARD_BAR,
    COLOR_BAR,
    FORMAT,
    FONTS,
}

enum class TextParagraphAlign(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right"),
    JUSTIFY("Justify"),
}

data class NormalizedPoint(val x: Float, val y: Float)

sealed interface PageOverlayItem {
    val id: String
    val pageIndex: Int

    data class Stroke(
        override val id: String,
        override val pageIndex: Int,
        val points: List<NormalizedPoint>,
        val colorArgb: Int,
        val strokeWidthNorm: Float,
        val isHighlighter: Boolean = false,
    ) : PageOverlayItem

    data class HighlightRect(
        override val id: String,
        override val pageIndex: Int,
        val start: NormalizedPoint,
        val end: NormalizedPoint,
        val colorArgb: Int = 0x77FFE047,
        val style: RectStyle = RectStyle.AREA,
    ) : PageOverlayItem

    data class TextAnnotation(
        override val id: String,
        override val pageIndex: Int,
        val x: Float,
        val y: Float,
        val text: String,
        val fontSizeSp: Float = 14f,
        val colorArgb: Int = 0xFF000000.toInt(),
        val bold: Boolean = false,
        val italic: Boolean = false,
        val underline: Boolean = false,
        val alignment: TextParagraphAlign = TextParagraphAlign.LEFT,
        val fontFamily: TextFontFamily = TextFontFamily.SERIF,
        val fontId: String = DEFAULT_FONT_ID,
        val widthNorm: Float? = null,
    ) : PageOverlayItem

    data class ImagePlacement(
        override val id: String,
        override val pageIndex: Int,
        val x: Float,
        val y: Float,
        val widthNorm: Float,
        val heightNorm: Float,
        val filePath: String,
        val rotationDeg: Float = 0f,
    ) : PageOverlayItem

    data class FormStamp(
        override val id: String,
        override val pageIndex: Int,
        val x: Float,
        val y: Float,
        val kind: FillOutTool,
        val value: String = "",
        val checked: Boolean = true,
        val colorArgb: Int = 0xFF000000.toInt(),
    ) : PageOverlayItem
}

enum class RectStyle {
    AREA,
    TEXT_LINE,
    UNDERLINE,
    STRIKETHROUGH,
}

enum class TextFontFamily(val label: String) {
    SANS("Sans"),
    SERIF("Serif"),
    CURSIVE("Script"),
    MONO("Mono"),
}

const val DEFAULT_FONT_ID = "times_roman"

data class ReaderFontOption(
    val id: String,
    val displayName: String,
    @FontRes val resId: Int?,
    val fallback: TextFontFamily,
) {
    val indexLetter: Char get() = displayName.first().uppercaseChar()

    fun toComposeFontFamily(): FontFamily = if (resId != null) {
        FontFamily(Font(resId))
    } else {
        when (fallback) {
            TextFontFamily.SANS -> FontFamily.SansSerif
            TextFontFamily.SERIF -> FontFamily.Serif
            TextFontFamily.CURSIVE -> FontFamily.Cursive
            TextFontFamily.MONO -> FontFamily.Monospace
        }
    }
}

object ReaderFontCatalog {
    val all: List<ReaderFontOption> = listOf(
        ReaderFontOption("arimo", "Arimo", R.font.arimo, TextFontFamily.SANS),
        ReaderFontOption("crimson_text", "Crimson Text", R.font.crimson_text, TextFontFamily.SERIF),
        ReaderFontOption("dm_sans", "DM Sans", R.font.dm_sans, TextFontFamily.SANS),
        ReaderFontOption("fira_sans", "Fira Sans", R.font.fira_sans, TextFontFamily.SANS),
        ReaderFontOption("inter", "Inter", R.font.inter, TextFontFamily.SANS),
        ReaderFontOption("lato", "Lato", R.font.lato, TextFontFamily.SANS),
        ReaderFontOption("merriweather", "Merriweather", R.font.merriweather, TextFontFamily.SERIF),
        ReaderFontOption("montserrat", "Montserrat", R.font.montserrat, TextFontFamily.SANS),
        ReaderFontOption("noto_sans", "Noto Sans", R.font.noto_sans, TextFontFamily.SANS),
        ReaderFontOption("open_sans", "Open Sans", R.font.open_sans, TextFontFamily.SANS),
        ReaderFontOption("oswald", "Oswald", R.font.oswald, TextFontFamily.SANS),
        ReaderFontOption("playfair_display", "Playfair Display", R.font.playfair_display, TextFontFamily.SERIF),
        ReaderFontOption("roboto", "Roboto", R.font.roboto, TextFontFamily.SANS),
        ReaderFontOption("roboto_slab", "Roboto Slab", R.font.roboto_slab, TextFontFamily.SERIF),
        ReaderFontOption("slabo_27px", "Slabo 27px", R.font.slabo_27px, TextFontFamily.SERIF),
        ReaderFontOption("source_serif_4", "Source Serif 4", R.font.source_serif_4, TextFontFamily.SERIF),
        ReaderFontOption("times_roman", "Times-Roman", null, TextFontFamily.SERIF),
        ReaderFontOption("ubuntu", "Ubuntu", R.font.ubuntu, TextFontFamily.SANS),
    )

    val indexLetters: List<Char> = all.map { it.indexLetter }.distinct()

    fun findById(id: String): ReaderFontOption =
        all.firstOrNull { it.id == id } ?: all.first { it.id == DEFAULT_FONT_ID }

    fun firstIndexForLetter(letter: Char): Int =
        all.indexOfFirst { it.indexLetter == letter }.coerceAtLeast(0)
}

// Primary color swatches matching the Fill-out editor palette
val TextInkColorPalette = listOf(
    Color(0xFF000000), // Black
    Color(0xFFFFFFFF), // White
    Color(0xFF808080), // Grey
    Color(0xFFFF0000), // Red
    Color(0xFF00E600), // Green
    Color(0xFF1A2BFF), // Blue
    Color(0xFFFF00B8), // Magenta
    Color(0xFF00E5FF), // Cyan
    Color(0xFFFF5500), // Orange
    Color(0xFFFFBE3B), // Amber
)

val AnnotationColorPalette = listOf(
    Color(0xFF111111),
    BrandRed,
    Color(0xFF2F6BFF),
    Color(0xFF22A552),
    Color(0xFFF59B1A),
    HighlightYellow,
)
