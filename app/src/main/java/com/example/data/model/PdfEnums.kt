package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.PageCream
import com.example.ui.theme.PageLightBlue
import com.example.ui.theme.PageLightGreen
import com.example.ui.theme.PageWhite

enum class PageStyle(val label: String) {
    BLANK("Blank"),
    LINE("Line"),
    GRID("Grid"),
    GRAPH("Graph"),
}

enum class PageSizeOption(val label: String, val widthPt: Int, val heightPt: Int, val detail: String) {
    A3("A3", 842, 1191, "297 × 420 mm"),
    A4("A4", 595, 842, "210 × 297 mm"),
    A5("A5", 420, 595, "148 × 210 mm"),
    B4("B4", 709, 1001, "250 × 353 mm"),
    B5("B5", 499, 709, "176 × 250 mm"),
    LETTER("Letter", 612, 792, "8.5 × 11 in"),
    LEGAL("Legal", 612, 1008, "8.5 × 14 in"),
}

enum class PageColorOption(val label: String, val color: Color, val androidColor: Int) {
    WHITE("White", PageWhite, 0xFFFFFFFF.toInt()),
    LIGHT_GREEN("Light Green", PageLightGreen, 0xFFE5F4E3.toInt()),
    CREAM("Cream", PageCream, 0xFFFBF3DF.toInt()),
    LIGHT_BLUE("Light Blue", PageLightBlue, 0xFFE3F0FB.toInt()),
}

enum class PageOrientation(val label: String) {
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape"),
}

enum class CompressionLevel(val label: String, val scale: Float, val quality: Int, val description: String) {
    LOW("Low", 0.90f, 82, "Best quality, slight reduction"),
    MEDIUM("Medium", 0.72f, 62, "Balanced quality & smaller size"),
    HIGH("High", 0.55f, 40, "Smallest size, compact archive"),
}

enum class WatermarkPosition(val label: String) {
    DIAGONAL("Diagonal"),
    CENTER("Center"),
    TOP("Top"),
    BOTTOM("Bottom"),
    TILED("Tiled"),
}

enum class ReadingTheme(val label: String) {
    LIGHT("Light"),
    SEPIA("Sepia"),
    NIGHT("Night"),
}

enum class ReaderMode {
    VIEW,
    EDIT_TEXT,
    ANNOTATE,
    SIGN,
    FILL_OUT,
}

enum class BottomNavTab(val label: String) {
    ALL_FILES("All files"),
    RECENT("Recent"),
    BOOKMARKS("Bookmarks"),
    TOOLS("Tools"),
}

enum class ToolType(val title: String, val badge: String? = null) {
    // Import
    IMPORT_FILES("Files"),
    IMPORT_IMAGES("Images"),
    SCAN("Scan"),
    // Create
    CREATE_PDF("Create PDF"),
    CREATE_FOLDER("Create folder"),
    // Convert
    IMAGE_TO_PDF("Image to PDF"),
    SCAN_TO_PDF("Scan to PDF"),
    TEXT_TO_PDF("Text to PDF", "NEW"),
    ID_CARD("ID card"),
    WORD_TO_PDF("Word to PDF"),
    PDF_TO_WORD("PDF to Word"),
    PPT_TO_PDF("PPT to PDF"),
    PDF_TO_IMAGE("PDF to Image"),
    PDF_TO_LONG_IMAGE("PDF to Long Image"),
    IMAGE_TO_TEXT("Image to Text"),
    // Edit
    EDIT_TEXT("Edit Text"),
    ANNOTATE("Annotate"),
    SIGN("Sign"),
    MERGE_PDF("Merge PDF"),
    SPLIT_PDF("Split PDF"),
    COMPRESS_PDF("Compress PDF"),
    ADD_TEXT("Add Text"),
    ADD_WATERMARK("Add Watermark"),
    // Manage
    PRINT_PDF("Print PDF"),
    LOCK_PDF("Lock PDF"),
    UNLOCK_PDF("Unlock PDF"),
    RECYCLE_BIN("Recycle Bin"),
    // Reader extra page management
    MANAGE_PAGES("Manage Pages"),
    INSERT_PAGES("Insert Pages"),
    DELETE_PAGES("Delete Pages"),
    EXTRACT_PAGES("Extract Pages"),
    CROP_PAGES("Crop Pages"),
}
