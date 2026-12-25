package com.example.engine

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.StringReader
import java.util.Locale
import java.util.zip.ZipFile
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Offline, high-fidelity OOXML (.docx) -> paginated HTML/CSS renderer.
 * Preserves Word theme colors, style inheritance, fonts, sizes, bold/italic/underline/strike,
 * highlights, shading, alignments, spacing, borders, tables (100% width, normalized columns,
 * repeating header rows, shading/borders/colspan/rowspan, text wrapping), inline centered
 * images with locked aspect ratios, text box content in flow, lists, headers/footers,
 * Devanagari/Gujarati/Sanskrit font fallbacks, and fit-to-width viewport (no side clipping).
 * Strictly escapes all text so JavaScript can remain disabled in WebView.
 */
object DocxHtmlRenderer {

    private val hexColorRegex = Regex("^[0-9A-Fa-f]{6}$")

    private data class BorderSpec(
        val style: String = "none",
        val sizePt: Float = 0f,
        val colorHex: String = "000000",
        val spacePt: Float = 0f,
    ) {
        fun toCss(): String {
            if (style == "none" || style == "nil") return "none"
            val cssStyle = when (style.lowercase(Locale.ROOT)) {
                "dotted" -> "dotted"
                "dashed", "dashsmallgap", "dotdash", "dotdotdash" -> "dashed"
                "double", "triple", "thickthinmediumgap", "thinthickmediumgap" -> "double"
                "inset" -> "inset"
                "outset" -> "outset"
                else -> "solid"
            }
            val width = max(0.5f, sizePt)
            val safeHex = safeColor(colorHex) ?: "000000"
            return "${fmt(width)}pt $cssStyle #$safeHex"
        }
    }

    private data class RunProps(
        val colorHex: String? = null,
        val highlightCss: String? = null,
        val shadingHex: String? = null,
        val fontFamily: String? = null,
        val fontSizePt: Float? = null,
        val bold: Boolean? = null,
        val italic: Boolean? = null,
        val underlineStyle: String? = null,
        val underlineColorHex: String? = null,
        val strike: Boolean? = null,
        val doubleStrike: Boolean? = null,
        val caps: Boolean? = null,
        val smallCaps: Boolean? = null,
        val vertAlign: String? = null,
        val letterSpacingPt: Float? = null,
        val rtl: Boolean? = null,
    ) {
        fun merge(override: RunProps): RunProps = RunProps(
            colorHex = override.colorHex ?: colorHex,
            highlightCss = override.highlightCss ?: highlightCss,
            shadingHex = override.shadingHex ?: shadingHex,
            fontFamily = override.fontFamily ?: fontFamily,
            fontSizePt = override.fontSizePt ?: fontSizePt,
            bold = override.bold ?: bold,
            italic = override.italic ?: italic,
            underlineStyle = override.underlineStyle ?: underlineStyle,
            underlineColorHex = override.underlineColorHex ?: underlineColorHex,
            strike = override.strike ?: strike,
            doubleStrike = override.doubleStrike ?: doubleStrike,
            caps = override.caps ?: caps,
            smallCaps = override.smallCaps ?: smallCaps,
            vertAlign = override.vertAlign ?: vertAlign,
            letterSpacingPt = override.letterSpacingPt ?: letterSpacingPt,
            rtl = override.rtl ?: rtl,
        )

        fun toCss(): String {
            val sb = StringBuilder()
            safeColor(colorHex)?.let { sb.append("color:#").append(it).append(';') }
            val bg = highlightCss ?: safeColor(shadingHex)?.let { "#$it" }
            if (bg != null) sb.append("background-color:").append(bg).append(';')
            if (!fontFamily.isNullOrBlank()) {
                sb.append("font-family:").append(mapFontFamily(fontFamily)).append(';')
            }
            if (fontSizePt != null && fontSizePt > 0f) {
                sb.append("font-size:").append(fmt(fontSizePt)).append("pt;")
            }
            if (bold == true) sb.append("font-weight:700;")
            else if (bold == false) sb.append("font-weight:400;")
            if (italic == true) sb.append("font-style:italic;")
            else if (italic == false) sb.append("font-style:normal;")

            val decs = mutableListOf<String>()
            val hasUnderline = !underlineStyle.isNullOrBlank() && underlineStyle != "none"
            if (hasUnderline) decs.add("underline")
            if (strike == true || doubleStrike == true) decs.add("line-through")
            if (decs.isNotEmpty()) {
                sb.append("text-decoration-line:").append(decs.joinToString(" ")).append(';')
                if (hasUnderline) {
                    val uStyle = when (underlineStyle?.lowercase(Locale.ROOT)) {
                        "double" -> "double"
                        "dotted", "dottedheavy" -> "dotted"
                        "dash", "dashedheavy", "dashlong" -> "dashed"
                        "wave", "wavyheavy", "wavydouble" -> "wavy"
                        else -> "solid"
                    }
                    sb.append("text-decoration-style:").append(uStyle).append(';')
                    safeColor(underlineColorHex)?.let {
                        sb.append("text-decoration-color:#").append(it).append(';')
                    }
                }
            }
            if (caps == true) sb.append("text-transform:uppercase;")
            if (smallCaps == true) sb.append("font-variant:small-caps;")
            when (vertAlign) {
                "superscript" -> sb.append("vertical-align:super;font-size:0.7em;")
                "subscript" -> sb.append("vertical-align:sub;font-size:0.7em;")
            }
            if (letterSpacingPt != null && letterSpacingPt != 0f) {
                sb.append("letter-spacing:").append(fmt(letterSpacingPt)).append("pt;")
            }
            if (rtl == true) sb.append("direction:rtl;unicode-bidi:embed;")
            return sb.toString()
        }
    }

    private data class ParaProps(
        val align: String? = null,
        val marginLeftPt: Float? = null,
        val marginRightPt: Float? = null,
        val firstLinePt: Float? = null,
        val hangingPt: Float? = null,
        val spaceBeforePt: Float? = null,
        val spaceAfterPt: Float? = null,
        val lineHeightCss: String? = null,
        val shadingHex: String? = null,
        val borderTop: BorderSpec? = null,
        val borderBottom: BorderSpec? = null,
        val borderLeft: BorderSpec? = null,
        val borderRight: BorderSpec? = null,
        val pageBreakBefore: Boolean? = null,
        val bidi: Boolean? = null,
        val numId: String? = null,
        val ilvl: Int? = null,
        val rPr: RunProps = RunProps(),
    ) {
        fun merge(override: ParaProps): ParaProps = ParaProps(
            align = override.align ?: align,
            marginLeftPt = override.marginLeftPt ?: marginLeftPt,
            marginRightPt = override.marginRightPt ?: marginRightPt,
            firstLinePt = override.firstLinePt ?: firstLinePt,
            hangingPt = override.hangingPt ?: hangingPt,
            spaceBeforePt = override.spaceBeforePt ?: spaceBeforePt,
            spaceAfterPt = override.spaceAfterPt ?: spaceAfterPt,
            lineHeightCss = override.lineHeightCss ?: lineHeightCss,
            shadingHex = override.shadingHex ?: shadingHex,
            borderTop = override.borderTop ?: borderTop,
            borderBottom = override.borderBottom ?: borderBottom,
            borderLeft = override.borderLeft ?: borderLeft,
            borderRight = override.borderRight ?: borderRight,
            pageBreakBefore = override.pageBreakBefore ?: pageBreakBefore,
            bidi = override.bidi ?: bidi,
            numId = override.numId ?: numId,
            ilvl = override.ilvl ?: ilvl,
            rPr = rPr.merge(override.rPr),
        )
    }

    private data class DocStyle(
        val id: String,
        val type: String,
        val basedOn: String? = null,
        val isDefault: Boolean = false,
        val pPr: ParaProps = ParaProps(),
        val rPr: RunProps = RunProps(),
        val tableBorders: Map<String, BorderSpec> = emptyMap(),
        val tableCellShading: String? = null,
        val tableCellMarginsPt: FloatArray? = null,
    )

    private data class NumLevel(
        val ilvl: Int,
        val start: Int = 1,
        val numFmt: String = "bullet",
        val lvlText: String = "•",
        val leftPt: Float? = null,
        val hangingPt: Float? = null,
        val rPr: RunProps = RunProps(),
    )

    private data class SectionProps(
        val widthPt: Float = 595.3f, // A4 portrait
        val heightPt: Float = 841.9f,
        val marginTopPt: Float = 72f, // 2.54 cm (1 in)
        val marginRightPt: Float = 72f,
        val marginBottomPt: Float = 72f,
        val marginLeftPt: Float = 72f,
        val headerPt: Float = 24f,
        val footerPt: Float = 24f,
        val headerRef: String? = null,
        val footerRef: String? = null,
        val pgBorders: Map<String, BorderSpec> = emptyMap(),
    )

    private data class RelEntry(
        val target: String,
        val type: String,
        val external: Boolean = false,
    )

    private data class TableCellData(
        val html: String,
        val widthPt: Float? = null,
        val gridSpan: Int = 1,
        val vMerge: String? = null,
        val borders: Map<String, BorderSpec> = emptyMap(),
        val shadingHex: String? = null,
        val vAlign: String? = null,
        val marginsPt: FloatArray? = null,
        val hiddenByRowSpan: Boolean = false,
        val rowSpan: Int = 1,
    )

    private data class TableRowData(
        val cells: MutableList<TableCellData> = mutableListOf(),
        var minHeightPt: Float? = null,
        var exactHeightPt: Float? = null,
        var isHeader: Boolean = false,
    )

    suspend fun renderToHtml(file: File): String? = withContext(Dispatchers.IO) {
        if (!file.exists() || file.length() == 0L) return@withContext null
        try {
            ZipFile(file).use { zip ->
                val docEntry = zip.getEntry("word/document.xml") ?: return@withContext null
                val themeColors = readEntryText(zip, "word/theme/theme1.xml")
                    ?.let { parseThemeColors(it) } ?: emptyMap()
                val styleBundle = readEntryText(zip, "word/styles.xml")
                    ?.let { parseStyles(it, themeColors) } ?: StyleBundle()
                val numbering = readEntryText(zip, "word/numbering.xml")
                    ?.let { parseNumbering(it, themeColors) } ?: NumberingBundle()
                val rels = readEntryText(zip, "word/_rels/document.xml.rels")
                    ?.let { parseRels(it) } ?: emptyMap()
                val docXml = zip.getInputStream(docEntry).bufferedReader(Charsets.UTF_8).readText()
                RenderContext(
                    zip = zip,
                    themeColors = themeColors,
                    styles = styleBundle,
                    numbering = numbering,
                    rels = rels,
                    imageCache = mutableMapOf(),
                ).renderDocumentHtml(docXml)
            }
        } catch (_: Throwable) {
            null
        }
    }

    private data class StyleBundle(
        val defaultRun: RunProps = RunProps(fontSizePt = 11f, colorHex = "111111"),
        val defaultPara: ParaProps = ParaProps(spaceAfterPt = 6f, lineHeightCss = "1.15"),
        val defaultParaStyleId: String? = null,
        val defaultTableStyleId: String? = null,
        val styles: Map<String, DocStyle> = emptyMap(),
    ) {
        fun resolveParaProps(styleId: String?): ParaProps {
            val id = styleId ?: defaultParaStyleId
            var result = defaultPara.copy(rPr = defaultRun.merge(defaultPara.rPr))
            for (s in collectStyleChain(id)) {
                result = result.merge(s.pPr.copy(rPr = s.rPr.merge(s.pPr.rPr)))
            }
            return result
        }

        fun resolveRunProps(charStyleId: String?): RunProps {
            if (charStyleId == null) return RunProps()
            var result = RunProps()
            for (s in collectStyleChain(charStyleId)) result = result.merge(s.rPr)
            return result
        }

        fun resolveTableStyle(styleId: String?): DocStyle? {
            val id = styleId ?: defaultTableStyleId ?: return null
            val chain = collectStyleChain(id)
            if (chain.isEmpty()) return null
            val borders = mutableMapOf<String, BorderSpec>()
            var shading: String? = null
            var margins: FloatArray? = null
            var pPr = ParaProps()
            var rPr = RunProps()
            for (s in chain) {
                borders.putAll(s.tableBorders)
                if (s.tableCellShading != null) shading = s.tableCellShading
                if (s.tableCellMarginsPt != null) margins = s.tableCellMarginsPt
                pPr = pPr.merge(s.pPr)
                rPr = rPr.merge(s.rPr)
            }
            return DocStyle(id, "table", pPr = pPr, rPr = rPr, tableBorders = borders, tableCellShading = shading, tableCellMarginsPt = margins)
        }

        private fun collectStyleChain(styleId: String?): List<DocStyle> {
            val chain = mutableListOf<DocStyle>()
            val visited = mutableSetOf<String>()
            var curr = styleId
            while (curr != null && curr !in visited) {
                visited.add(curr)
                val s = styles[curr] ?: break
                chain.add(s)
                curr = s.basedOn
            }
            chain.reverse()
            return chain
        }
    }

    private data class NumberingBundle(
        val abstractLevels: Map<String, Map<Int, NumLevel>> = emptyMap(),
        val numToAbstract: Map<String, String> = emptyMap(),
    )

    private class RenderContext(
        val zip: ZipFile,
        val themeColors: Map<String, String>,
        val styles: StyleBundle,
        val numbering: NumberingBundle,
        val rels: Map<String, RelEntry>,
        val imageCache: MutableMap<String, String>,
    ) {
        private val counters = mutableMapOf<Pair<String, Int>, Int>()

        fun nextListMarker(numId: String, ilvl: Int): Pair<String, NumLevel?> {
            val abstractId = numbering.numToAbstract[numId] ?: return "•" to null
            val levels = numbering.abstractLevels[abstractId] ?: return "•" to null
            val level = levels[ilvl] ?: return "•" to null
            for (d in (ilvl + 1)..9) counters.remove(numId to d)
            val key = numId to ilvl
            val current = (counters[key] ?: (level.start - 1)) + 1
            counters[key] = current
            if (level.numFmt.equals("bullet", ignoreCase = true)) {
                val raw = level.lvlText
                val marker = when {
                    raw.isBlank() || raw == "\uF0B7" || raw == "\uF0A7" -> when (ilvl % 3) {
                        0 -> "•"
                        1 -> "○"
                        else -> "▪"
                    }
                    raw == "o" -> "○"
                    raw.startsWith('\uF0D8') || raw == "\u25AA" -> "▪"
                    raw.any { it.code in 0xF000..0xF8FF } -> "•"
                    else -> raw
                }
                return marker to level
            }
            val formatted = formatCounter(current, level.numFmt)
            return level.lvlText.replace("%${ilvl + 1}", formatted).ifBlank { "$formatted." } to level
        }

        fun resolveImageDataUri(rId: String, activeRels: Map<String, RelEntry>): String? {
            val rel = activeRels[rId] ?: return null
            if (rel.external) return null
            val zipPath = normalizeZipTarget(rel.target)
            imageCache[zipPath]?.let { return it }
            val entry = zip.getEntry(zipPath) ?: return null
            if (entry.size > 15L * 1024 * 1024) return null
            val ext = zipPath.substringAfterLast('.', "").lowercase(Locale.ROOT)
            val mime = when (ext) {
                "png" -> "image/png"
                "jpg", "jpeg" -> "image/jpeg"
                "gif" -> "image/gif"
                "webp" -> "image/webp"
                "bmp" -> "image/bmp"
                else -> return null
            }
            return try {
                val bytes = zip.getInputStream(entry).use { it.readBytes() }
                if (bytes.isEmpty() || bytes.size > 15 * 1024 * 1024) return null
                val uri = "data:$mime;base64,${Base64.encodeToString(bytes, Base64.NO_WRAP)}"
                imageCache[zipPath] = uri
                uri
            } catch (_: Throwable) {
                null
            }
        }

        fun renderDocumentHtml(docXml: String): String {
            val parser = newParser(docXml)
            var pageBgHex: String? = null
            val pages = mutableListOf<String>()
            val currentPage = StringBuilder()
            var sectPr = SectionProps()

            fun flushPageIfNotEmpty() {
                val content = currentPage.toString()
                if (content.isNotBlank()) {
                    pages.add(content)
                    currentPage.setLength(0)
                }
            }

            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    when (local(parser)) {
                        "background" -> pageBgHex = safeColor(attr(parser, "color"))
                        "body" -> {
                            var bodyEvent = parser.next()
                            while (bodyEvent != XmlPullParser.END_DOCUMENT) {
                                if (bodyEvent == XmlPullParser.END_TAG && local(parser) == "body") break
                                if (bodyEvent == XmlPullParser.START_TAG) {
                                    when (local(parser)) {
                                        "p" -> {
                                            val res = renderParagraph(parser, rels, tableContext = null)
                                            if (res.pageBreakBefore) flushPageIfNotEmpty()
                                            currentPage.append(res.html)
                                            if (res.hasTrailingPageBreak) flushPageIfNotEmpty()
                                            if (res.sectionBreak != null) {
                                                sectPr = res.sectionBreak
                                                flushPageIfNotEmpty()
                                            }
                                        }
                                        "tbl" -> currentPage.append(renderTable(parser, rels))
                                        "sectPr" -> sectPr = parseSectionProps(parser, themeColors)
                                    }
                                }
                                bodyEvent = parser.next()
                            }
                        }
                    }
                }
                event = parser.next()
            }
            flushPageIfNotEmpty()
            if (pages.isEmpty()) pages.add("<p></p>")

            val headerHtml = renderPartByRel(sectPr.headerRef)
            val footerHtml = renderPartByRel(sectPr.footerRef)
            val pageBgCss = safeColor(pageBgHex)?.let { "#$it" } ?: "#FFFFFF"
            val borderCss = buildBorderCss(sectPr.pgBorders)
            val contentWidthPt = max(120f, sectPr.widthPt - sectPr.marginLeftPt - sectPr.marginRightPt)
            val pageOuterWidthPx = ((sectPr.widthPt * (96f / 72f)) + 24f).roundToInt().coerceAtLeast(360)

            val sb = StringBuilder()
            sb.append("<!DOCTYPE html><html><head><meta charset=\"UTF-8\">")
            sb.append("<meta name=\"viewport\" content=\"width=$pageOuterWidthPx, user-scalable=yes\">")
            sb.append("<style>")
            sb.append("""
                * { box-sizing: border-box; }
                html, body {
                    margin: 0; padding: 0; width: 100%; min-width: ${pageOuterWidthPx}px;
                    background: #E8EAED; color: #111111;
                    font-family: 'Nirmala UI', 'Noto Sans Devanagari', 'Noto Sans Gujarati', 'Noto Sans', Roboto, sans-serif;
                    -webkit-text-size-adjust: 100%; -webkit-font-smoothing: antialiased;
                }
                .doc-wrapper { display: block; width: ${pageOuterWidthPx}px; margin: 0 auto; padding: 12px 12px 28px 12px; }
                .page {
                    position: relative; width: ${fmt(sectPr.widthPt)}pt; max-width: ${fmt(sectPr.widthPt)}pt;
                    min-height: ${fmt(sectPr.heightPt)}pt; margin: 0 auto 14px auto; background: $pageBgCss;
                    box-shadow: 0 2px 10px rgba(0, 0, 0, 0.14);
                    padding: ${fmt(sectPr.marginTopPt)}pt ${fmt(sectPr.marginRightPt)}pt ${fmt(sectPr.marginBottomPt)}pt ${fmt(sectPr.marginLeftPt)}pt;
                    word-wrap: break-word; overflow-wrap: break-word; overflow: hidden;
                    $borderCss
                }
                .page:last-child { margin-bottom: 0; }
                .page-header {
                    position: absolute; top: ${fmt(min(sectPr.headerPt, max(8f, sectPr.marginTopPt - 20f)))}pt;
                    left: ${fmt(sectPr.marginLeftPt)}pt; right: ${fmt(sectPr.marginRightPt)}pt; opacity: 0.92;
                }
                .page-footer {
                    position: absolute; bottom: ${fmt(min(sectPr.footerPt, max(8f, sectPr.marginBottomPt - 20f)))}pt;
                    left: ${fmt(sectPr.marginLeftPt)}pt; right: ${fmt(sectPr.marginRightPt)}pt; opacity: 0.92;
                }
                p { margin: 0; max-width: 100%; overflow-wrap: break-word; word-wrap: break-word; }
                table { border-collapse: collapse; border-spacing: 0; table-layout: fixed; max-width: ${fmt(contentWidthPt)}pt !important; width: 100%; }
                thead { display: table-header-group; }
                tr { page-break-inside: auto; }
                td, th { vertical-align: top; word-wrap: break-word; overflow-wrap: anywhere; word-break: break-word; white-space: normal; }
                img { max-width: 100% !important; height: auto !important; vertical-align: middle; }
                .textbox-flow { margin: 4pt 0; max-width: 100%; overflow-wrap: break-word; }
                .list-row { display: flex; align-items: baseline; max-width: 100%; }
                .list-marker { flex-shrink: 0; display: inline-block; padding-right: 4pt; }
                .list-body { flex: 1; min-width: 0; overflow-wrap: break-word; word-wrap: break-word; }
                a { color: #${safeColor(themeColors["hlink"]) ?: "0563C1"}; text-decoration: underline; overflow-wrap: anywhere; }
                .page-num-badge { position: absolute; bottom: 6pt; right: 10pt; font-size: 7.5pt; color: #9AA0AA; }
                @media print {
                    html, body { background: #FFFFFF; min-width: 0; }
                    .doc-wrapper { width: auto; padding: 0; }
                    .page { box-shadow: none; margin: 0; page-break-after: always; }
                    .page:last-child { page-break-after: auto; }
                    .page-num-badge { display: none; }
                }
            """.trimIndent())
            sb.append("</style></head><body><div class=\"doc-wrapper\">")
            pages.forEachIndexed { idx, pageContent ->
                sb.append("<div class=\"page\">")
                if (!headerHtml.isNullOrBlank()) sb.append("<div class=\"page-header\">").append(headerHtml).append("</div>")
                sb.append(pageContent)
                if (!footerHtml.isNullOrBlank()) sb.append("<div class=\"page-footer\">").append(footerHtml).append("</div>")
                if (pages.size > 1) sb.append("<div class=\"page-num-badge\">${idx + 1} / ${pages.size}</div>")
                sb.append("</div>")
            }
            sb.append("</div></body></html>")
            return sb.toString()
        }

        private fun renderPartByRel(rId: String?): String? {
            if (rId.isNullOrBlank()) return null
            val rel = rels[rId] ?: return null
            if (rel.external) return null
            val partPath = normalizeZipTarget(rel.target)
            val xml = readEntryText(zip, partPath) ?: return null
            val partName = partPath.substringAfterLast('/')
            val partDir = partPath.substringBeforeLast('/', "word")
            val partRels = readEntryText(zip, "$partDir/_rels/$partName.rels")?.let { parseRels(it) } ?: emptyMap()
            val mergedRels = rels + partRels
            val parser = newParser(xml)
            val out = StringBuilder()
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    when (local(parser)) {
                        "p" -> out.append(renderParagraph(parser, mergedRels, tableContext = null).html)
                        "tbl" -> out.append(renderTable(parser, mergedRels))
                    }
                }
                event = parser.next()
            }
            return out.toString()
        }

        private data class ParaResult(
            val html: String,
            val pageBreakBefore: Boolean = false,
            val hasTrailingPageBreak: Boolean = false,
            val sectionBreak: SectionProps? = null,
        )

        private fun renderParagraph(
            parser: XmlPullParser,
            activeRels: Map<String, RelEntry>,
            tableContext: DocStyle?,
        ): ParaResult {
            var styleId: String? = null
            var directPPr = ParaProps()
            var sectionBreak: SectionProps? = null
            var hasPageBreak = false
            val runsHtml = StringBuilder()

            val startDepth = parser.depth
            var event = parser.next()
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.END_TAG && parser.depth == startDepth && local(parser) == "p") break
                if (event == XmlPullParser.START_TAG) {
                    when (local(parser)) {
                        "pPr" -> {
                            val parsed = parseParaProps(parser, themeColors)
                            styleId = parsed.styleId ?: styleId
                            directPPr = directPPr.merge(parsed.props)
                            if (parsed.sectionProps != null) sectionBreak = parsed.sectionProps
                        }
                        "r" -> {
                            val runRes = renderRun(parser, buildEffectiveParaProps(styleId, directPPr, tableContext).rPr, activeRels)
                            if (runRes.hasPageBreak) hasPageBreak = true
                            runsHtml.append(runRes.html)
                        }
                        "hyperlink" -> {
                            runsHtml.append(renderHyperlink(parser, attr(parser, "id"), buildEffectiveParaProps(styleId, directPPr, tableContext).rPr, activeRels))
                        }
                        "del" -> skipElement(parser)
                    }
                }
                event = parser.next()
            }

            val p = buildEffectiveParaProps(styleId, directPPr, tableContext)
            val css = StringBuilder()
            p.align?.let { css.append("text-align:").append(it).append(';') }
            if (p.bidi == true) css.append("direction:rtl;")

            var leftPt = p.marginLeftPt ?: 0f
            var firstLinePt = p.firstLinePt ?: 0f
            val hangingPt = p.hangingPt ?: 0f

            val listMarkerPair = if (!p.numId.isNullOrBlank() && p.numId != "0") {
                nextListMarker(p.numId, p.ilvl ?: 0)
            } else null

            val listLevel = listMarkerPair?.second
            if (listLevel != null) {
                if (directPPr.marginLeftPt == null && listLevel.leftPt != null) leftPt = listLevel.leftPt
                if (directPPr.hangingPt == null && listLevel.hangingPt != null) firstLinePt = -listLevel.hangingPt
                else if (hangingPt > 0f) firstLinePt = -hangingPt
            } else if (hangingPt > 0f) {
                firstLinePt = -hangingPt
            }

            // Clamp negative indents so text never clips outside the left or right margin
            val safeLeftPt = max(0f, leftPt)
            val safeRightPt = max(0f, p.marginRightPt ?: 0f)
            val safeFirstLinePt = if (listMarkerPair == null && safeLeftPt + firstLinePt < 0f) -safeLeftPt else firstLinePt
            if (safeLeftPt > 0f) css.append("margin-left:").append(fmt(safeLeftPt)).append("pt;")
            if (safeRightPt > 0f) css.append("margin-right:").append(fmt(safeRightPt)).append("pt;")
            if (safeFirstLinePt != 0f && listMarkerPair == null) {
                css.append("text-indent:").append(fmt(safeFirstLinePt)).append("pt;")
            }

            css.append("margin-top:").append(fmt(p.spaceBeforePt ?: 0f)).append("pt;")
            css.append("margin-bottom:").append(fmt(p.spaceAfterPt ?: if (tableContext != null) 0f else 4f)).append("pt;")
            p.lineHeightCss?.let { css.append("line-height:").append(it).append(';') }
            safeColor(p.shadingHex)?.let { css.append("background-color:#").append(it).append(';') }
            p.borderTop?.let { css.append("border-top:").append(it.toCss()).append(";padding-top:").append(fmt(it.spacePt)).append("pt;") }
            p.borderBottom?.let { css.append("border-bottom:").append(it.toCss()).append(";padding-bottom:").append(fmt(it.spacePt)).append("pt;") }
            p.borderLeft?.let { css.append("border-left:").append(it.toCss()).append(";padding-left:").append(fmt(it.spacePt)).append("pt;") }
            p.borderRight?.let { css.append("border-right:").append(it.toCss()).append(";padding-right:").append(fmt(it.spacePt)).append("pt;") }

            val baseRunCss = p.rPr.toCss()
            val innerHtml = runsHtml.toString().ifEmpty { "&nbsp;" }

            val html = if (listMarkerPair != null) {
                val (marker, lvl) = listMarkerPair
                val markerCss = p.rPr.merge(lvl?.rPr ?: RunProps()).toCss()
                val markerWidth = max(14f, (listLevel?.hangingPt ?: hangingPt).takeIf { it > 0f } ?: 18f)
                "<div class=\"list-row\" style=\"$css$baseRunCss\">" +
                    "<span class=\"list-marker\" style=\"min-width:${fmt(markerWidth)}pt;$markerCss\">${escapeHtml(marker)}</span>" +
                    "<span class=\"list-body\">$innerHtml</span></div>"
            } else {
                "<p style=\"$css$baseRunCss\">$innerHtml</p>"
            }

            return ParaResult(html, p.pageBreakBefore == true, hasPageBreak, sectionBreak)
        }

        private fun buildEffectiveParaProps(styleId: String?, directPPr: ParaProps, tableContext: DocStyle?): ParaProps {
            val base = styles.resolveParaProps(styleId)
            val withTable = if (tableContext != null) {
                base.merge(tableContext.pPr.copy(rPr = base.rPr.merge(tableContext.rPr)))
            } else base
            return withTable.merge(directPPr)
        }

        private data class RunResult(val html: String, val hasPageBreak: Boolean = false)

        private fun renderRun(parser: XmlPullParser, baseRunProps: RunProps, activeRels: Map<String, RelEntry>): RunResult {
            var charStyleId: String? = null
            var directRPr = RunProps()
            val content = StringBuilder()
            var hasPageBreak = false

            val startDepth = parser.depth
            var event = parser.next()
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.END_TAG && parser.depth == startDepth && local(parser) == "r") break
                if (event == XmlPullParser.START_TAG) {
                    when (local(parser)) {
                        "rPr" -> {
                            val parsed = parseRunProps(parser, themeColors)
                            charStyleId = parsed.charStyleId ?: charStyleId
                            directRPr = directRPr.merge(parsed.props)
                        }
                        "t" -> content.append(escapeHtml(safeNextText(parser)))
                        "tab" -> content.append("<span style=\"display:inline-block;width:24pt;\">&nbsp;</span>")
                        "br" -> if (attr(parser, "type").equals("page", ignoreCase = true)) hasPageBreak = true else content.append("<br/>")
                        "cr" -> content.append("<br/>")
                        "noBreakHyphen" -> content.append("&#8209;")
                        "softHyphen" -> content.append("&shy;")
                        "drawing" -> renderDrawingHtml(parser, activeRels)?.let { content.append(it) }
                        "pict" -> renderPictHtml(parser, activeRels)?.let { content.append(it) }
                    }
                }
                event = parser.next()
            }

            if (content.isEmpty()) return RunResult("", hasPageBreak)
            val css = baseRunProps.merge(styles.resolveRunProps(charStyleId)).merge(directRPr).toCss()
            val html = if (css.isNotBlank()) "<span style=\"$css\">$content</span>" else content.toString()
            return RunResult(html, hasPageBreak)
        }

        private fun renderHyperlink(parser: XmlPullParser, rId: String?, baseRunProps: RunProps, activeRels: Map<String, RelEntry>): String {
            val inner = StringBuilder()
            val startDepth = parser.depth
            var event = parser.next()
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.END_TAG && parser.depth == startDepth && local(parser) == "hyperlink") break
                if (event == XmlPullParser.START_TAG && local(parser) == "r") {
                    inner.append(renderRun(parser, baseRunProps, activeRels).html)
                }
                event = parser.next()
            }
            val safeHref = rId?.let { activeRels[it]?.target }?.takeIf {
                it.startsWith("http://", ignoreCase = true) ||
                    it.startsWith("https://", ignoreCase = true) ||
                    it.startsWith("mailto:", ignoreCase = true)
            }
            return if (safeHref != null) "<a href=\"${escapeHtml(safeHref)}\">$inner</a>" else "<span>$inner</span>"
        }

        private fun renderDrawingHtml(parser: XmlPullParser, activeRels: Map<String, RelEntry>): String? {
            var widthPt: Float? = null
            var heightPt: Float? = null
            var embedId: String? = null
            val textBoxHtml = StringBuilder()
            val startDepth = parser.depth
            var event = parser.next()
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.END_TAG && parser.depth == startDepth && local(parser) == "drawing") break
                if (event == XmlPullParser.START_TAG) {
                    when (local(parser)) {
                        "extent" -> {
                            attr(parser, "cx")?.toLongOrNull()?.takeIf { it > 0 }?.let { widthPt = it / 12700f }
                            attr(parser, "cy")?.toLongOrNull()?.takeIf { it > 0 }?.let { heightPt = it / 12700f }
                        }
                        "blip" -> embedId = attr(parser, "embed") ?: attr(parser, "link")
                        "txbxContent" -> textBoxHtml.append(renderTextBoxContent(parser, activeRels))
                    }
                }
                event = parser.next()
            }
            if (textBoxHtml.isNotEmpty() && embedId == null) return "<div class=\"textbox-flow\">$textBoxHtml</div>"
            val dataUri = embedId?.let { resolveImageDataUri(it, activeRels) }
                ?: return if (textBoxHtml.isNotEmpty()) "<div class=\"textbox-flow\">$textBoxHtml</div>" else null
            val style = StringBuilder("max-width:100%;height:auto;display:block;margin:4pt auto;")
            if (widthPt != null && widthPt > 0f) style.append("width:").append(fmt(widthPt)).append("pt;")
            else if (heightPt != null && heightPt > 0f) style.append("max-height:").append(fmt(heightPt)).append("pt;")
            val imgTag = "<img src=\"$dataUri\" style=\"$style\" alt=\"Document image\"/>"
            return if (textBoxHtml.isNotEmpty()) "$imgTag<div class=\"textbox-flow\">$textBoxHtml</div>" else imgTag
        }

        private fun renderPictHtml(parser: XmlPullParser, activeRels: Map<String, RelEntry>): String? {
            var rId: String? = null
            var styleAttr: String? = null
            val textBoxHtml = StringBuilder()
            val startDepth = parser.depth
            var event = parser.next()
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.END_TAG && parser.depth == startDepth && local(parser) == "pict") break
                if (event == XmlPullParser.START_TAG) {
                    when (local(parser)) {
                        "shape" -> styleAttr = attr(parser, "style")
                        "imagedata" -> rId = attr(parser, "id") ?: attr(parser, "href")
                        "txbxContent" -> textBoxHtml.append(renderTextBoxContent(parser, activeRels))
                    }
                }
                event = parser.next()
            }
            if (rId == null) return if (textBoxHtml.isNotEmpty()) "<div class=\"textbox-flow\">$textBoxHtml</div>" else null
            val dataUri = resolveImageDataUri(rId, activeRels)
                ?: return if (textBoxHtml.isNotEmpty()) "<div class=\"textbox-flow\">$textBoxHtml</div>" else null
            val widthMatch = styleAttr?.let { Regex("width\\s*:\\s*([0-9.]+pt)").find(it)?.groupValues?.get(1) }
            val extra = if (widthMatch != null) "width:$widthMatch;" else ""
            val imgTag = "<img src=\"$dataUri\" style=\"max-width:100%;height:auto;display:block;margin:4pt auto;$extra\" alt=\"Document image\"/>"
            return if (textBoxHtml.isNotEmpty()) "$imgTag<div class=\"textbox-flow\">$textBoxHtml</div>" else imgTag
        }

        private fun renderTextBoxContent(parser: XmlPullParser, activeRels: Map<String, RelEntry>): String {
            val out = StringBuilder()
            val startDepth = parser.depth
            var event = parser.next()
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.END_TAG && parser.depth == startDepth && local(parser) == "txbxContent") break
                if (event == XmlPullParser.START_TAG) {
                    when (local(parser)) {
                        "p" -> out.append(renderParagraph(parser, activeRels, tableContext = null).html)
                        "tbl" -> out.append(renderTable(parser, activeRels))
                    }
                }
                event = parser.next()
            }
            return out.toString()
        }

        private fun renderTable(parser: XmlPullParser, activeRels: Map<String, RelEntry>): String {
            var tblStyleId: String? = null
            var tblAlign: String? = null
            val tblBorders = mutableMapOf<String, BorderSpec>()
            var tblCellMargins: FloatArray? = null
            val gridColsPt = mutableListOf<Float>()
            val rows = mutableListOf<TableRowData>()

            val startDepth = parser.depth
            var event = parser.next()
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.END_TAG && parser.depth == startDepth && local(parser) == "tbl") break
                if (event == XmlPullParser.START_TAG) {
                    when (local(parser)) {
                        "tblPr" -> {
                            val d = parser.depth
                            var e = parser.next()
                            while (e != XmlPullParser.END_DOCUMENT) {
                                if (e == XmlPullParser.END_TAG && parser.depth == d && local(parser) == "tblPr") break
                                if (e == XmlPullParser.START_TAG) {
                                    when (local(parser)) {
                                        "tblStyle" -> tblStyleId = attr(parser, "val")
                                        "jc" -> tblAlign = attr(parser, "val")?.lowercase(Locale.ROOT)
                                        "tblBorders" -> tblBorders.putAll(parseBordersBlock(parser, themeColors))
                                        "tblCellMar" -> tblCellMargins = parseCellMargins(parser)
                                    }
                                }
                                e = parser.next()
                            }
                        }
                        "tblGrid" -> {
                            val d = parser.depth
                            var e = parser.next()
                            while (e != XmlPullParser.END_DOCUMENT) {
                                if (e == XmlPullParser.END_TAG && parser.depth == d && local(parser) == "tblGrid") break
                                if (e == XmlPullParser.START_TAG && local(parser) == "gridCol") {
                                    twipsToPt(attr(parser, "w"))?.let { gridColsPt.add(it) }
                                }
                                e = parser.next()
                            }
                        }
                        "tr" -> {
                            val rowData = TableRowData()
                            val d = parser.depth
                            var e = parser.next()
                            while (e != XmlPullParser.END_DOCUMENT) {
                                if (e == XmlPullParser.END_TAG && parser.depth == d && local(parser) == "tr") break
                                if (e == XmlPullParser.START_TAG) {
                                    when (local(parser)) {
                                        "trPr" -> {
                                            val pd = parser.depth
                                            var pe = parser.next()
                                            while (pe != XmlPullParser.END_DOCUMENT) {
                                                if (pe == XmlPullParser.END_TAG && parser.depth == pd && local(parser) == "trPr") break
                                                if (pe == XmlPullParser.START_TAG) {
                                                    when (local(parser)) {
                                                        "trHeight" -> {
                                                            val h = twipsToPt(attr(parser, "val"))
                                                            if (attr(parser, "hRule") == "exact") rowData.exactHeightPt = h else rowData.minHeightPt = h
                                                        }
                                                        "tblHeader" -> rowData.isHeader = true
                                                    }
                                                }
                                                pe = parser.next()
                                            }
                                        }
                                        "tc" -> rowData.cells.add(parseTableCell(parser, activeRels, styles.resolveTableStyle(tblStyleId)))
                                    }
                                }
                                e = parser.next()
                            }
                            rows.add(rowData)
                        }
                    }
                }
                event = parser.next()
            }

            // Compute vertical merges (rowspan)
            val maxCols = max(gridColsPt.size, rows.maxOfOrNull { r -> r.cells.sumOf { it.gridSpan } } ?: 0)
            val activeRowStart = arrayOfNulls<TableCellData>(max(1, maxCols))
            val activeRowSpanCount = IntArray(max(1, maxCols))
            for (r in rows) {
                var colIdx = 0
                for (i in r.cells.indices) {
                    val cell = r.cells[i]
                    val span = max(1, cell.gridSpan)
                    if (cell.vMerge == "continue" && colIdx < activeRowStart.size && activeRowStart[colIdx] != null) {
                        val starter = activeRowStart[colIdx]!!
                        val newCount = activeRowSpanCount[colIdx] + 1
                        activeRowSpanCount[colIdx] = newCount
                        r.cells[i] = cell.copy(hiddenByRowSpan = true)
                        outer@ for (prev in rows) {
                            for (pi in prev.cells.indices) {
                                if (prev.cells[pi] === starter) {
                                    prev.cells[pi] = starter.copy(rowSpan = newCount)
                                    activeRowStart[colIdx] = prev.cells[pi]
                                    break@outer
                                }
                            }
                        }
                    } else if (cell.vMerge == "restart") {
                        if (colIdx < activeRowStart.size) {
                            activeRowStart[colIdx] = cell
                            activeRowSpanCount[colIdx] = 1
                        }
                    } else {
                        for (c in colIdx until min(colIdx + span, activeRowStart.size)) {
                            activeRowStart[c] = null
                            activeRowSpanCount[c] = 0
                        }
                    }
                    colIdx += span
                }
            }

            val tableStyle = styles.resolveTableStyle(tblStyleId)
            val effectiveBorders = (tableStyle?.tableBorders ?: emptyMap()) + tblBorders
            val defaultMargins = tblCellMargins ?: tableStyle?.tableCellMarginsPt ?: floatArrayOf(2f, 5f, 2f, 5f)
            val tblCss = StringBuilder("margin-bottom:6pt;width:100%;max-width:100%;margin-left:0;margin-right:0;")
            if (tblAlign == "center") tblCss.append("margin-left:auto;margin-right:auto;")
            else if (tblAlign == "right" || tblAlign == "end") tblCss.append("margin-left:auto;")

            val sb = StringBuilder("<table style=\"$tblCss\">")
            if (gridColsPt.isNotEmpty()) {
                val totalW = gridColsPt.sum().coerceAtLeast(1f)
                sb.append("<colgroup>")
                for (cw in gridColsPt) {
                    sb.append("<col style=\"width:").append(fmt((cw / totalW) * 100f)).append("%;\"/>")
                }
                sb.append("</colgroup>")
            }

            fun appendRow(ri: Int, row: TableRowData, isHeaderTag: Boolean) {
                val trStyle = buildString {
                    row.exactHeightPt?.let { append("height:").append(fmt(it)).append("pt;") }
                    row.minHeightPt?.let { append("min-height:").append(fmt(it)).append("pt;") }
                }
                sb.append(if (trStyle.isNotBlank()) "<tr style=\"$trStyle\">" else "<tr>")
                val tag = if (isHeaderTag) "th" else "td"
                for (ci in row.cells.indices) {
                    val cell = row.cells[ci]
                    if (cell.hiddenByRowSpan) continue
                    val cs = StringBuilder()
                    val m = cell.marginsPt ?: defaultMargins
                    cs.append("padding:${fmt(m[0])}pt ${fmt(m[3])}pt ${fmt(m[2])}pt ${fmt(m[1])}pt;")
                    if (isHeaderTag) cs.append("text-align:left;font-weight:inherit;")
                    safeColor(cell.shadingHex ?: tableStyle?.tableCellShading)?.let { cs.append("background-color:#").append(it).append(';') }
                    when (cell.vAlign) {
                        "center" -> cs.append("vertical-align:middle;")
                        "bottom" -> cs.append("vertical-align:bottom;")
                        else -> cs.append("vertical-align:top;")
                    }
                    val topB = cell.borders["top"] ?: if (ri == 0) effectiveBorders["top"] else (effectiveBorders["insideH"] ?: effectiveBorders["top"])
                    val bottomB = cell.borders["bottom"] ?: if (ri == rows.lastIndex) effectiveBorders["bottom"] else (effectiveBorders["insideH"] ?: effectiveBorders["bottom"])
                    val leftB = cell.borders["left"] ?: if (ci == 0) effectiveBorders["left"] else (effectiveBorders["insideV"] ?: effectiveBorders["left"])
                    val rightB = cell.borders["right"] ?: if (ci == row.cells.lastIndex) effectiveBorders["right"] else (effectiveBorders["insideV"] ?: effectiveBorders["right"])
                    topB?.let { cs.append("border-top:").append(it.toCss()).append(';') }
                    bottomB?.let { cs.append("border-bottom:").append(it.toCss()).append(';') }
                    leftB?.let { cs.append("border-left:").append(it.toCss()).append(';') }
                    rightB?.let { cs.append("border-right:").append(it.toCss()).append(';') }
                    if (gridColsPt.isEmpty() && cell.widthPt != null && cell.widthPt > 0f) {
                        val rowSum = row.cells.sumOf { (it.widthPt ?: 0f).toDouble() }.toFloat()
                        if (rowSum > 0f) cs.append("width:").append(fmt((cell.widthPt / rowSum) * 100f)).append("%;")
                    }
                    sb.append('<').append(tag)
                    if (cell.gridSpan > 1) sb.append(" colspan=\"").append(cell.gridSpan).append('"')
                    if (cell.rowSpan > 1) sb.append(" rowspan=\"").append(cell.rowSpan).append('"')
                    sb.append(" style=\"").append(cs).append("\">").append(cell.html.ifBlank { "&nbsp;" }).append("</").append(tag).append('>')
                }
                sb.append("</tr>")
            }

            val headerRows = rows.withIndex().takeWhile { it.value.isHeader }
            if (headerRows.isNotEmpty()) {
                sb.append("<thead>")
                for ((ri, row) in headerRows) appendRow(ri, row, isHeaderTag = true)
                sb.append("</thead>")
            }
            sb.append("<tbody>")
            for (ri in headerRows.size until rows.size) appendRow(ri, rows[ri], isHeaderTag = false)
            sb.append("</tbody></table>")
            return sb.toString()
        }

        private fun parseTableCell(parser: XmlPullParser, activeRels: Map<String, RelEntry>, tableStyle: DocStyle?): TableCellData {
            var widthPt: Float? = null
            var gridSpan = 1
            var vMerge: String? = null
            val borders = mutableMapOf<String, BorderSpec>()
            var shading: String? = null
            var vAlign: String? = null
            var margins: FloatArray? = null
            val innerHtml = StringBuilder()

            val startDepth = parser.depth
            var event = parser.next()
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.END_TAG && parser.depth == startDepth && local(parser) == "tc") break
                if (event == XmlPullParser.START_TAG) {
                    when (local(parser)) {
                        "tcPr" -> {
                            val d = parser.depth
                            var e = parser.next()
                            while (e != XmlPullParser.END_DOCUMENT) {
                                if (e == XmlPullParser.END_TAG && parser.depth == d && local(parser) == "tcPr") break
                                if (e == XmlPullParser.START_TAG) {
                                    when (local(parser)) {
                                        "tcW" -> if (attr(parser, "type") != "pct") widthPt = twipsToPt(attr(parser, "w"))
                                        "gridSpan" -> gridSpan = attr(parser, "val")?.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                        "vMerge" -> vMerge = if (attr(parser, "val").equals("restart", ignoreCase = true)) "restart" else "continue"
                                        "tcBorders" -> borders.putAll(parseBordersBlock(parser, themeColors))
                                        "shd" -> shading = resolveShading(parser, themeColors)
                                        "vAlign" -> vAlign = attr(parser, "val")?.lowercase(Locale.ROOT)
                                        "tcMar" -> margins = parseCellMargins(parser)
                                    }
                                }
                                e = parser.next()
                            }
                        }
                        "p" -> innerHtml.append(renderParagraph(parser, activeRels, tableContext = tableStyle).html)
                        "tbl" -> innerHtml.append(renderTable(parser, activeRels))
                    }
                }
                event = parser.next()
            }
            return TableCellData(innerHtml.toString(), widthPt, gridSpan, vMerge, borders, shading, vAlign, margins)
        }
    }

    // ---------- XML Parsers & Utilities ----------

    private fun parseThemeColors(xml: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        val parser = newParser(xml)
        var inClrScheme = false
        var currentKey: String? = null
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val name = local(parser)
                    if (name == "clrScheme") inClrScheme = true
                    else if (inClrScheme && name in setOf("dk1", "lt1", "dk2", "lt2", "accent1", "accent2", "accent3", "accent4", "accent5", "accent6", "hlink", "folHlink")) currentKey = name
                    else if (currentKey != null) safeColor(attr(parser, "val") ?: attr(parser, "lastClr"))?.let { map[currentKey!!] = it }
                }
                XmlPullParser.END_TAG -> {
                    val name = local(parser)
                    if (name == "clrScheme") inClrScheme = false
                    if (name == currentKey) currentKey = null
                }
            }
            event = parser.next()
        }
        map["dk1"]?.let { map["dark1"] = it; map["text1"] = it }
        map["lt1"]?.let { map["light1"] = it; map["background1"] = it }
        map["dk2"]?.let { map["dark2"] = it; map["text2"] = it }
        map["lt2"]?.let { map["light2"] = it; map["background2"] = it }
        return map
    }

    private fun parseStyles(xml: String, themeColors: Map<String, String>): StyleBundle {
        var defaultRun = RunProps(fontSizePt = 11f, colorHex = "111111")
        var defaultPara = ParaProps(spaceAfterPt = 6f, lineHeightCss = "1.15")
        var defaultParaStyleId: String? = null
        var defaultTableStyleId: String? = null
        val styles = mutableMapOf<String, DocStyle>()
        val parser = newParser(xml)
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                when (local(parser)) {
                    "docDefaults" -> {
                        val d = parser.depth
                        var e = parser.next()
                        while (e != XmlPullParser.END_DOCUMENT) {
                            if (e == XmlPullParser.END_TAG && parser.depth == d && local(parser) == "docDefaults") break
                            if (e == XmlPullParser.START_TAG) {
                                when (local(parser)) {
                                    "rPr" -> defaultRun = defaultRun.merge(parseRunProps(parser, themeColors).props)
                                    "pPr" -> defaultPara = defaultPara.merge(parseParaProps(parser, themeColors).props)
                                }
                            }
                            e = parser.next()
                        }
                    }
                    "style" -> {
                        val id = attr(parser, "styleId")
                        val type = attr(parser, "type") ?: "paragraph"
                        val isDef = attr(parser, "default") == "1" || attr(parser, "default") == "true"
                        var basedOn: String? = null
                        var pPr = ParaProps()
                        var rPr = RunProps()
                        val tblBorders = mutableMapOf<String, BorderSpec>()
                        var tblShd: String? = null
                        var tblMargins: FloatArray? = null
                        val d = parser.depth
                        var e = parser.next()
                        while (e != XmlPullParser.END_DOCUMENT) {
                            if (e == XmlPullParser.END_TAG && parser.depth == d && local(parser) == "style") break
                            if (e == XmlPullParser.START_TAG) {
                                when (local(parser)) {
                                    "basedOn" -> basedOn = attr(parser, "val")
                                    "pPr" -> pPr = pPr.merge(parseParaProps(parser, themeColors).props)
                                    "rPr" -> rPr = rPr.merge(parseRunProps(parser, themeColors).props)
                                    "tblBorders" -> tblBorders.putAll(parseBordersBlock(parser, themeColors))
                                    "tblCellMar" -> tblMargins = parseCellMargins(parser)
                                    "tcPr" -> {
                                        val td = parser.depth
                                        var te = parser.next()
                                        while (te != XmlPullParser.END_DOCUMENT) {
                                            if (te == XmlPullParser.END_TAG && parser.depth == td && local(parser) == "tcPr") break
                                            if (te == XmlPullParser.START_TAG && local(parser) == "shd") tblShd = resolveShading(parser, themeColors)
                                            te = parser.next()
                                        }
                                    }
                                    "tblStylePr" -> skipElement(parser)
                                }
                            }
                            e = parser.next()
                        }
                        if (!id.isNullOrBlank()) {
                            styles[id] = DocStyle(id, type, basedOn, isDef, pPr, rPr, tblBorders, tblShd, tblMargins)
                            if (isDef && type == "paragraph") defaultParaStyleId = id
                            if (isDef && type == "table") defaultTableStyleId = id
                        }
                    }
                }
            }
            event = parser.next()
        }
        return StyleBundle(defaultRun, defaultPara, defaultParaStyleId, defaultTableStyleId, styles)
    }

    private fun parseNumbering(xml: String, themeColors: Map<String, String>): NumberingBundle {
        val abstractLevels = mutableMapOf<String, MutableMap<Int, NumLevel>>()
        val numToAbstract = mutableMapOf<String, String>()
        val parser = newParser(xml)
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                when (local(parser)) {
                    "abstractNum" -> {
                        val absId = attr(parser, "abstractNumId") ?: continue
                        val levels = mutableMapOf<Int, NumLevel>()
                        val d = parser.depth
                        var e = parser.next()
                        while (e != XmlPullParser.END_DOCUMENT) {
                            if (e == XmlPullParser.END_TAG && parser.depth == d && local(parser) == "abstractNum") break
                            if (e == XmlPullParser.START_TAG && local(parser) == "lvl") {
                                val ilvl = attr(parser, "ilvl")?.toIntOrNull() ?: 0
                                var start = 1; var fmtStr = "bullet"; var lvlText = "•"
                                var leftPt: Float? = null; var hangingPt: Float? = null; var rPr = RunProps()
                                val ld = parser.depth
                                var le = parser.next()
                                while (le != XmlPullParser.END_DOCUMENT) {
                                    if (le == XmlPullParser.END_TAG && parser.depth == ld && local(parser) == "lvl") break
                                    if (le == XmlPullParser.START_TAG) {
                                        when (local(parser)) {
                                            "start" -> start = attr(parser, "val")?.toIntOrNull() ?: 1
                                            "numFmt" -> fmtStr = attr(parser, "val") ?: "bullet"
                                            "lvlText" -> lvlText = attr(parser, "val") ?: "•"
                                            "ind" -> {
                                                leftPt = twipsToPt(attr(parser, "left") ?: attr(parser, "start"))
                                                hangingPt = twipsToPt(attr(parser, "hanging"))
                                            }
                                            "rPr" -> rPr = rPr.merge(parseRunProps(parser, themeColors).props)
                                        }
                                    }
                                    le = parser.next()
                                }
                                levels[ilvl] = NumLevel(ilvl, start, fmtStr, lvlText, leftPt, hangingPt, rPr)
                            }
                            e = parser.next()
                        }
                        abstractLevels[absId] = levels
                    }
                    "num" -> {
                        val numId = attr(parser, "numId") ?: continue
                        val d = parser.depth
                        var e = parser.next()
                        while (e != XmlPullParser.END_DOCUMENT) {
                            if (e == XmlPullParser.END_TAG && parser.depth == d && local(parser) == "num") break
                            if (e == XmlPullParser.START_TAG && local(parser) == "abstractNumId") attr(parser, "val")?.let { numToAbstract[numId] = it }
                            e = parser.next()
                        }
                    }
                }
            }
            event = parser.next()
        }
        return NumberingBundle(abstractLevels, numToAbstract)
    }

    private fun parseRels(xml: String): Map<String, RelEntry> {
        val map = mutableMapOf<String, RelEntry>()
        val parser = newParser(xml)
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && local(parser) == "Relationship") {
                val id = attr(parser, "Id")
                val target = attr(parser, "Target")
                if (!id.isNullOrBlank() && !target.isNullOrBlank()) {
                    map[id] = RelEntry(target, attr(parser, "Type") ?: "", attr(parser, "TargetMode").equals("External", ignoreCase = true))
                }
            }
            event = parser.next()
        }
        return map
    }

    private data class ParsedRunProps(val charStyleId: String? = null, val props: RunProps = RunProps())

    private fun parseRunProps(parser: XmlPullParser, themeColors: Map<String, String>): ParsedRunProps {
        var charStyleId: String? = null; var colorHex: String? = null; var highlightCss: String? = null
        var shadingHex: String? = null; var fontFamily: String? = null; var fontSizePt: Float? = null
        var bold: Boolean? = null; var italic: Boolean? = null; var uStyle: String? = null; var uColor: String? = null
        var strike: Boolean? = null; var dstrike: Boolean? = null; var caps: Boolean? = null; var smallCaps: Boolean? = null
        var vertAlign: String? = null; var letterSpacingPt: Float? = null; var rtl: Boolean? = null
        val startDepth = parser.depth
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.END_TAG && parser.depth == startDepth && local(parser) == "rPr") break
            if (event == XmlPullParser.START_TAG) {
                when (local(parser)) {
                    "rStyle" -> charStyleId = attr(parser, "val")
                    "color" -> colorHex = resolveColorAttr(parser, themeColors)
                    "highlight" -> highlightCss = mapHighlight(attr(parser, "val"))
                    "shd" -> shadingHex = resolveShading(parser, themeColors)
                    "rFonts" -> fontFamily = attr(parser, "ascii") ?: attr(parser, "hAnsi") ?: attr(parser, "cs") ?: attr(parser, "eastAsia")
                    "sz" -> attr(parser, "val")?.toFloatOrNull()?.let { fontSizePt = it / 2f }
                    "szCs" -> if (fontSizePt == null) attr(parser, "val")?.toFloatOrNull()?.let { fontSizePt = it / 2f }
                    "b" -> bold = parseBoolAttr(parser)
                    "i" -> italic = parseBoolAttr(parser)
                    "u" -> { uStyle = attr(parser, "val") ?: "single"; uColor = safeColor(attr(parser, "color")) }
                    "strike" -> strike = parseBoolAttr(parser)
                    "dstrike" -> dstrike = parseBoolAttr(parser)
                    "caps" -> caps = parseBoolAttr(parser)
                    "smallCaps" -> smallCaps = parseBoolAttr(parser)
                    "vertAlign" -> vertAlign = attr(parser, "val")?.lowercase(Locale.ROOT)
                    "spacing" -> letterSpacingPt = twipsToPt(attr(parser, "val"))
                    "rtl" -> rtl = parseBoolAttr(parser)
                }
            }
            event = parser.next()
        }
        return ParsedRunProps(charStyleId, RunProps(colorHex, highlightCss, shadingHex, fontFamily, fontSizePt, bold, italic, uStyle, uColor, strike, dstrike, caps, smallCaps, vertAlign, letterSpacingPt, rtl))
    }

    private data class ParsedParaProps(val styleId: String? = null, val props: ParaProps = ParaProps(), val sectionProps: SectionProps? = null)

    private fun parseParaProps(parser: XmlPullParser, themeColors: Map<String, String>): ParsedParaProps {
        var styleId: String? = null; var align: String? = null
        var leftPt: Float? = null; var rightPt: Float? = null; var firstLinePt: Float? = null; var hangingPt: Float? = null
        var beforePt: Float? = null; var afterPt: Float? = null; var lineHeightCss: String? = null; var shadingHex: String? = null
        var bTop: BorderSpec? = null; var bBottom: BorderSpec? = null; var bLeft: BorderSpec? = null; var bRight: BorderSpec? = null
        var pageBreakBefore: Boolean? = null; var bidi: Boolean? = null; var numId: String? = null; var ilvl: Int? = null
        var pRunProps = RunProps(); var sectPr: SectionProps? = null
        val startDepth = parser.depth
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.END_TAG && parser.depth == startDepth && local(parser) == "pPr") break
            if (event == XmlPullParser.START_TAG) {
                when (local(parser)) {
                    "pStyle" -> styleId = attr(parser, "val")
                    "jc" -> align = when (attr(parser, "val")?.lowercase(Locale.ROOT)) {
                        "center" -> "center"
                        "right", "end" -> "right"
                        "both", "distribute" -> "justify"
                        else -> "left"
                    }
                    "ind" -> {
                        leftPt = twipsToPt(attr(parser, "left") ?: attr(parser, "start")) ?: leftPt
                        rightPt = twipsToPt(attr(parser, "right") ?: attr(parser, "end")) ?: rightPt
                        firstLinePt = twipsToPt(attr(parser, "firstLine")) ?: firstLinePt
                        hangingPt = twipsToPt(attr(parser, "hanging")) ?: hangingPt
                    }
                    "spacing" -> {
                        beforePt = twipsToPt(attr(parser, "before")) ?: beforePt
                        afterPt = twipsToPt(attr(parser, "after")) ?: afterPt
                        val lineVal = attr(parser, "line")?.toFloatOrNull()
                        val lineRule = attr(parser, "lineRule")?.lowercase(Locale.ROOT)
                        if (lineVal != null && lineVal > 0f) {
                            lineHeightCss = if (lineRule == "exact" || lineRule == "atleast") "${fmt(lineVal / 20f)}pt"
                            else fmt((lineVal / 240f).coerceIn(0.85f, 3.5f))
                        }
                    }
                    "shd" -> shadingHex = resolveShading(parser, themeColors)
                    "pBdr" -> {
                        val bm = parseBordersBlock(parser, themeColors)
                        bTop = bm["top"]; bBottom = bm["bottom"]; bLeft = bm["left"]; bRight = bm["right"]
                    }
                    "pageBreakBefore" -> pageBreakBefore = parseBoolAttr(parser)
                    "bidi" -> bidi = parseBoolAttr(parser)
                    "numPr" -> {
                        val nd = parser.depth
                        var ne = parser.next()
                        while (ne != XmlPullParser.END_DOCUMENT) {
                            if (ne == XmlPullParser.END_TAG && parser.depth == nd && local(parser) == "numPr") break
                            if (ne == XmlPullParser.START_TAG) {
                                when (local(parser)) {
                                    "numId" -> numId = attr(parser, "val")
                                    "ilvl" -> ilvl = attr(parser, "val")?.toIntOrNull() ?: 0
                                }
                            }
                            ne = parser.next()
                        }
                    }
                    "rPr" -> pRunProps = pRunProps.merge(parseRunProps(parser, themeColors).props)
                    "sectPr" -> sectPr = parseSectionProps(parser, themeColors)
                }
            }
            event = parser.next()
        }
        return ParsedParaProps(styleId, ParaProps(align, leftPt, rightPt, firstLinePt, hangingPt, beforePt, afterPt, lineHeightCss, shadingHex, bTop, bBottom, bLeft, bRight, pageBreakBefore, bidi, numId, ilvl, pRunProps), sectPr)
    }

    private fun parseSectionProps(parser: XmlPullParser, themeColors: Map<String, String>): SectionProps {
        var widthPt = 595.3f; var heightPt = 841.9f
        var top = 72f; var right = 72f; var bottom = 72f; var left = 72f
        var header = 24f; var footer = 24f; var headerRef: String? = null; var footerRef: String? = null
        val pgBorders = mutableMapOf<String, BorderSpec>()
        val startDepth = parser.depth
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.END_TAG && parser.depth == startDepth && local(parser) == "sectPr") break
            if (event == XmlPullParser.START_TAG) {
                when (local(parser)) {
                    "pgSz" -> {
                        twipsToPt(attr(parser, "w"))?.let { widthPt = it }
                        twipsToPt(attr(parser, "h"))?.let { heightPt = it }
                        if (attr(parser, "orient").equals("landscape", ignoreCase = true) && widthPt < heightPt) {
                            val t = widthPt; widthPt = heightPt; heightPt = t
                        }
                    }
                    "pgMar" -> {
                        twipsToPt(attr(parser, "top"))?.let { top = max(12f, it) }
                        twipsToPt(attr(parser, "right"))?.let { right = max(12f, it) }
                        twipsToPt(attr(parser, "bottom"))?.let { bottom = max(12f, it) }
                        twipsToPt(attr(parser, "left"))?.let { left = max(12f, it) }
                        twipsToPt(attr(parser, "header"))?.let { header = max(8f, it) }
                        twipsToPt(attr(parser, "footer"))?.let { footer = max(8f, it) }
                    }
                    "headerReference" -> if (attr(parser, "type") == null || attr(parser, "type") == "default") headerRef = attr(parser, "id")
                    "footerReference" -> if (attr(parser, "type") == null || attr(parser, "type") == "default") footerRef = attr(parser, "id")
                    "pgBorders" -> pgBorders.putAll(parseBordersBlock(parser, themeColors))
                }
            }
            event = parser.next()
        }
        return SectionProps(widthPt, heightPt, top, right, bottom, left, header, footer, headerRef, footerRef, pgBorders)
    }

    private fun parseBordersBlock(parser: XmlPullParser, themeColors: Map<String, String>): Map<String, BorderSpec> {
        val map = mutableMapOf<String, BorderSpec>()
        val startDepth = parser.depth
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.END_TAG && parser.depth == startDepth) break
            if (event == XmlPullParser.START_TAG) {
                map[local(parser)] = BorderSpec(
                    style = attr(parser, "val") ?: "none",
                    sizePt = (attr(parser, "sz")?.toFloatOrNull() ?: 4f) / 8f,
                    colorHex = resolveColorAttr(parser, themeColors) ?: "000000",
                    spacePt = attr(parser, "space")?.toFloatOrNull() ?: 0f,
                )
            }
            event = parser.next()
        }
        return map
    }

    private fun parseCellMargins(parser: XmlPullParser): FloatArray {
        val m = floatArrayOf(2f, 5f, 2f, 5f)
        val startDepth = parser.depth
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.END_TAG && parser.depth == startDepth) break
            if (event == XmlPullParser.START_TAG) {
                val v = twipsToPt(attr(parser, "w")) ?: 0f
                when (local(parser)) {
                    "top" -> m[0] = v
                    "left", "start" -> m[1] = v
                    "bottom" -> m[2] = v
                    "right", "end" -> m[3] = v
                }
            }
            event = parser.next()
        }
        return m
    }

    private fun resolveColorAttr(parser: XmlPullParser, themeColors: Map<String, String>): String? {
        val raw = attr(parser, "val") ?: attr(parser, "color")
        if (raw != null && !raw.equals("auto", ignoreCase = true)) safeColor(raw)?.let { return it }
        val theme = attr(parser, "themeColor") ?: return null
        val base = themeColors[theme] ?: themeColors[theme.lowercase(Locale.ROOT)] ?: return null
        return applyTintShade(base, attr(parser, "themeTint")?.toIntOrNull(16), attr(parser, "themeShade")?.toIntOrNull(16))
    }

    private fun resolveShading(parser: XmlPullParser, themeColors: Map<String, String>): String? {
        val fill = attr(parser, "fill")
        if (fill != null && !fill.equals("auto", ignoreCase = true) && !fill.equals("clear", ignoreCase = true)) safeColor(fill)?.let { return it }
        val themeFill = attr(parser, "themeFill") ?: return null
        val base = themeColors[themeFill] ?: themeColors[themeFill.lowercase(Locale.ROOT)] ?: return null
        return applyTintShade(base, attr(parser, "themeFillTint")?.toIntOrNull(16), attr(parser, "themeFillShade")?.toIntOrNull(16))
    }

    private fun applyTintShade(hex: String, tint: Int?, shade: Int?): String {
        val clean = safeColor(hex) ?: return hex
        var r = clean.substring(0, 2).toInt(16)
        var g = clean.substring(2, 4).toInt(16)
        var b = clean.substring(4, 6).toInt(16)
        if (tint != null && tint in 0..255) {
            val f = tint / 255f
            r = (r + (255 - r) * (1f - f)).roundToInt()
            g = (g + (255 - g) * (1f - f)).roundToInt()
            b = (b + (255 - b) * (1f - f)).roundToInt()
        }
        if (shade != null && shade in 0..255) {
            val f = shade / 255f
            r = (r * f).roundToInt()
            g = (g * f).roundToInt()
            b = (b * f).roundToInt()
        }
        return String.format(Locale.ROOT, "%02X%02X%02X", r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
    }

    private fun mapHighlight(name: String?): String? = when (name?.lowercase(Locale.ROOT)) {
        "yellow" -> "#FFFF00"; "green" -> "#00FF00"; "cyan" -> "#00FFFF"; "magenta" -> "#FF00FF"
        "blue" -> "#0000FF"; "red" -> "#FF0000"; "darkblue" -> "#000080"; "darkcyan" -> "#008080"
        "darkgreen" -> "#008000"; "darkmagenta" -> "#800080"; "darkred" -> "#800000"; "darkyellow" -> "#808000"
        "darkgray" -> "#A9A9A9"; "lightgray" -> "#D3D3D3"; "black" -> "#000000"; "white" -> "#FFFFFF"
        else -> null
    }

    private fun mapFontFamily(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9 \\-_]"), "").trim()
        val lower = cleaned.lowercase(Locale.ROOT)
        return when {
            lower.contains("devanagari") || lower.contains("sanskrit") || lower.contains("mangal") ||
                lower.contains("nirmala") || lower.contains("lohit") || lower.contains("kokila") ->
                "'$cleaned', 'Nirmala UI', 'Noto Sans Devanagari', 'Noto Sans Gujarati', sans-serif"
            lower.contains("times") || lower.contains("georgia") || lower.contains("cambria") ||
                lower.contains("garamond") || lower.contains("palatino") || lower.contains("serif") ->
                "'$cleaned', Georgia, 'Noto Serif Devanagari', 'Noto Serif Gujarati', serif"
            lower.contains("courier") || lower.contains("consolas") || lower.contains("mono") ->
                "'$cleaned', monospace"
            lower.contains("script") || lower.contains("comic") || lower.contains("brush") ->
                "'$cleaned', cursive"
            else -> "'$cleaned', 'Nirmala UI', 'Noto Sans Devanagari', 'Noto Sans Gujarati', 'Noto Sans', Roboto, sans-serif"
        }
    }

    private fun buildBorderCss(borders: Map<String, BorderSpec>): String = buildString {
        borders["top"]?.let { append("border-top:").append(it.toCss()).append(';') }
        borders["bottom"]?.let { append("border-bottom:").append(it.toCss()).append(';') }
        borders["left"]?.let { append("border-left:").append(it.toCss()).append(';') }
        borders["right"]?.let { append("border-right:").append(it.toCss()).append(';') }
    }

    private fun formatCounter(n: Int, fmt: String): String = when (fmt.lowercase(Locale.ROOT)) {
        "lowerletter" -> toAlpha(n).lowercase(Locale.ROOT)
        "upperletter" -> toAlpha(n)
        "lowerroman" -> toRoman(n).lowercase(Locale.ROOT)
        "upperroman" -> toRoman(n)
        "decimalzero" -> String.format(Locale.ROOT, "%02d", n)
        else -> n.toString()
    }

    private fun toAlpha(num: Int): String {
        var n = num.coerceAtLeast(1)
        val sb = StringBuilder()
        while (n > 0) { n--; sb.insert(0, ('A' + (n % 26))); n /= 26 }
        return sb.toString()
    }

    private fun toRoman(num: Int): String {
        val values = intArrayOf(1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1)
        val symbols = arrayOf("M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I")
        var n = num.coerceIn(1, 3999)
        val sb = StringBuilder()
        for (i in values.indices) while (n >= values[i]) { n -= values[i]; sb.append(symbols[i]) }
        return sb.toString()
    }

    private fun normalizeZipTarget(rawTarget: String): String {
        val t = rawTarget.replace('\\', '/')
        if (t.startsWith("/")) return t.removePrefix("/")
        if (t.startsWith("word/")) return t
        val parts = mutableListOf<String>()
        for (p in "word/$t".split('/')) when (p) {
            "", "." -> Unit
            ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
            else -> parts.add(p)
        }
        return parts.joinToString("/")
    }

    private fun readEntryText(zip: ZipFile, path: String): String? = try {
        zip.getEntry(path)?.let { zip.getInputStream(it).bufferedReader(Charsets.UTF_8).readText() }
    } catch (_: Exception) { null }

    private fun newParser(xml: String): XmlPullParser =
        XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }.newPullParser().apply { setInput(StringReader(xml)) }

    private fun local(parser: XmlPullParser): String = parser.name ?: ""

    private fun attr(parser: XmlPullParser, localName: String): String? {
        for (i in 0 until parser.attributeCount) {
            val n = parser.getAttributeName(i)
            if (n == localName || n.endsWith(":$localName")) return parser.getAttributeValue(i)
        }
        return null
    }

    private fun parseBoolAttr(parser: XmlPullParser): Boolean {
        val v = attr(parser, "val") ?: return true
        return v != "0" && !v.equals("false", ignoreCase = true) && !v.equals("off", ignoreCase = true)
    }

    private fun safeNextText(parser: XmlPullParser): String = try { parser.nextText() ?: "" } catch (_: Exception) { "" }

    private fun skipElement(parser: XmlPullParser) {
        val targetDepth = parser.depth
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.END_TAG && parser.depth == targetDepth) return
            event = parser.next()
        }
    }

    private fun twipsToPt(raw: String?): Float? = raw?.toFloatOrNull()?.let { it / 20f }
    private fun safeColor(raw: String?): String? = raw?.trim()?.removePrefix("#")?.takeIf { hexColorRegex.matches(it) }?.uppercase(Locale.ROOT)
    private fun fmt(value: Float): String = String.format(Locale.US, "%.2f", value)
    private fun escapeHtml(text: String): String = buildString(text.length) {
        for (ch in text) when (ch) {
            '&' -> append("&amp;"); '<' -> append("&lt;"); '>' -> append("&gt;")
            '"' -> append("&quot;"); '\'' -> append("&#39;"); else -> append(ch)
        }
    }
}
