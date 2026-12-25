package com.example.data.model

enum class FileCategory(val label: String) {
    ALL("All"),
    PDF("PDF"),
    WORD("Word"),
    EXCEL("Excel"),
    PPT("PPT");

    fun matches(extension: String): Boolean {
        val ext = extension.lowercase()
        return when (this) {
            ALL -> true
            PDF -> ext == "pdf"
            WORD -> ext in setOf("doc", "docx", "rtf", "txt")
            EXCEL -> ext in setOf("xls", "xlsx", "csv")
            PPT -> ext in setOf("ppt", "pptx")
        }
    }
}

enum class SortOption(val label: String) {
    DATE_DESC("Newest first"),
    DATE_ASC("Oldest first"),
    NAME_ASC("Name (A–Z)"),
    NAME_DESC("Name (Z–A)"),
    SIZE_DESC("Largest first"),
}
