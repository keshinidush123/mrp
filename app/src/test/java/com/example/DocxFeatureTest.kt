package com.example

import com.example.data.model.FileCategory
import com.example.data.model.ToolType
import com.example.engine.DocxHtmlRenderer
import com.example.engine.PdfEngine
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.util.Base64
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DocxFeatureTest {

    // Valid 1x1 red PNG
    private val samplePngBytes: ByteArray = Base64.getDecoder().decode(
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg=="
    )

    private fun createRichDocx(target: File): File {
        val contentTypes = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
              <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
              <Default Extension="xml" ContentType="application/xml"/>
              <Default Extension="png" ContentType="image/png"/>
              <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
              <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
            </Types>
        """.trimIndent()

        val rootRels = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
            </Relationships>
        """.trimIndent()

        val docRels = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rIdStyles" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
              <Relationship Id="rIdImg1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/sample.png"/>
            </Relationships>
        """.trimIndent()

        val stylesXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:style w:type="paragraph" w:styleId="Heading1">
                <w:name w:val="heading 1"/>
                <w:rPr>
                  <w:b/>
                  <w:color w:val="1A56DB"/>
                  <w:sz w:val="36"/>
                </w:rPr>
              </w:style>
            </w:styles>
        """.trimIndent()

        val documentXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"
                        xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"
                        xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing"
                        xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main"
                        xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture">
              <w:body>
                <w:p>
                  <w:pPr><w:pStyle w:val="Heading1"/></w:pPr>
                  <w:r><w:t>Sanskrit नमस्ते ગુજરાતી Report</w:t></w:r>
                </w:p>
                <w:p>
                  <w:pPr>
                    <w:ind w:left="-720" w:firstLine="-360"/>
                  </w:pPr>
                  <w:r>
                    <w:rPr>
                      <w:b/>
                      <w:i/>
                      <w:u w:val="single"/>
                      <w:color w:val="CC0000"/>
                      <w:highlight w:val="yellow"/>
                    </w:rPr>
                    <w:t>Styled &lt;script&gt;alert(1)&lt;/script&gt; line</w:t>
                  </w:r>
                </w:p>
                <w:tbl>
                  <w:tblPr>
                    <w:tblW w:w="12000" w:type="dxa"/>
                    <w:tblInd w:w="-400" w:type="dxa"/>
                    <w:tblBorders>
                      <w:top w:val="single" w:sz="4" w:color="333333"/>
                      <w:left w:val="single" w:sz="4" w:color="333333"/>
                      <w:bottom w:val="single" w:sz="4" w:color="333333"/>
                      <w:right w:val="single" w:sz="4" w:color="333333"/>
                      <w:insideH w:val="single" w:sz="4" w:color="999999"/>
                      <w:insideV w:val="single" w:sz="4" w:color="999999"/>
                    </w:tblBorders>
                  </w:tblPr>
                  <w:tblGrid>
                    <w:gridCol w:w="6000"/>
                    <w:gridCol w:w="9000"/>
                  </w:tblGrid>
                  <w:tr>
                    <w:trPr><w:tblHeader/></w:trPr>
                    <w:tc>
                      <w:tcPr><w:shd w:val="clear" w:fill="D9E1F2"/></w:tcPr>
                      <w:p><w:r><w:t>Header One</w:t></w:r></w:p>
                    </w:tc>
                    <w:tc>
                      <w:tcPr><w:shd w:val="clear" w:fill="D9E1F2"/></w:tcPr>
                      <w:p><w:r><w:t>Header Two</w:t></w:r></w:p>
                    </w:tc>
                  </w:tr>
                  <w:tr>
                    <w:tc><w:p><w:r><w:t>Cell देवनागरी</w:t></w:r></w:p></w:tc>
                    <w:tc><w:p><w:r><w:t>Cell માહિતી</w:t></w:r></w:p></w:tc>
                  </w:tr>
                </w:tbl>
                <w:p>
                  <w:r>
                    <w:drawing>
                      <wp:anchor>
                        <wp:extent cx="5715000" cy="3810000"/>
                        <a:graphic>
                          <a:graphicData>
                            <pic:pic>
                              <pic:blipFill>
                                <a:blip r:embed="rIdImg1"/>
                              </pic:blipFill>
                            </pic:pic>
                          </a:graphicData>
                        </a:graphic>
                      </wp:anchor>
                    </w:drawing>
                  </w:r>
                </w:p>
                <w:p>
                  <w:r>
                    <w:drawing>
                      <wp:anchor>
                        <w:txbxContent>
                          <w:p><w:r><w:t>Inside TextBox Flow</w:t></w:r></w:p>
                        </w:txbxContent>
                      </wp:anchor>
                    </w:drawing>
                  </w:r>
                </w:p>
                <w:sectPr>
                  <w:pgSz w:w="11906" w:h="16838"/>
                  <w:pgMar w:top="1440" w:right="1440" w:bottom="1440" w:left="1440"/>
                </w:sectPr>
              </w:body>
            </w:document>
        """.trimIndent()

        ZipOutputStream(FileOutputStream(target)).use { zos ->
            fun addText(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            addText("[Content_Types].xml", contentTypes)
            addText("_rels/.rels", rootRels)
            addText("word/_rels/document.xml.rels", docRels)
            addText("word/styles.xml", stylesXml)
            addText("word/document.xml", documentXml)
            zos.putNextEntry(ZipEntry("word/media/sample.png"))
            zos.write(samplePngBytes)
            zos.closeEntry()
        }
        return target
    }

    @Test
    fun docxRendererProducesFitToWidthSafeHtml() = runBlocking {
        val tempFile = createRichDocx(File.createTempFile("rich_test_", ".docx"))
        try {
            val html = DocxHtmlRenderer.renderToHtml(tempFile)
            assertNotNull("Rendered HTML should not be null", html)
            val doc = html!!

            // 1. Viewport fits A4 width (595.3pt * 96/72 + 24 ≈ 818px) and wrapper avoids flexbox negative-x clipping
            val viewportMatch = Regex("""<meta\s+name="viewport"\s+content="width=(\d+)""").find(doc)
            assertNotNull("Viewport meta tag must declare explicit pixel width", viewportMatch)
            val viewportWidth = viewportMatch!!.groupValues[1].toInt()
            assertTrue("Expected A4 viewport width near 818px, got $viewportWidth", viewportWidth in 780..860)
            assertTrue("doc-wrapper must use display: block", doc.contains(".doc-wrapper") && doc.contains("display: block"))
            assertFalse("doc-wrapper must not use flexbox alignment clipping", doc.contains("align-items: center"))

            // 2. Preserves content, styling, colors, and Devanagari/Gujarati font fallbacks
            assertTrue("Heading text missing", doc.contains("Sanskrit नमस्ते ગુજરાતી Report"))
            assertTrue("Heading color missing", doc.contains("1A56DB"))
            assertTrue("Run color missing", doc.contains("CC0000"))
            assertTrue("Highlight missing", doc.contains("background") && doc.contains("yellow", ignoreCase = true) || doc.contains("#FFFF00", ignoreCase = true))
            assertTrue("Devanagari font fallback missing", doc.contains("Noto Sans Devanagari") && doc.contains("Nirmala UI"))
            assertTrue("Gujarati font fallback missing", doc.contains("Noto Sans Gujarati"))

            // 3. XSS escaping when JS disabled
            assertFalse("Raw script tag must be escaped", doc.contains("<script>alert(1)</script>"))
            assertTrue("Escaped script text missing", doc.contains("&lt;script&gt;alert(1)&lt;/script&gt;"))

            // 4. Negative paragraph/table indents clamped
            assertFalse("Negative margin-left must not appear", doc.contains("margin-left:-") || doc.contains("margin-left: -"))
            assertFalse("Negative text-indent must not appear", doc.contains("text-indent:-") || doc.contains("text-indent: -"))

            // 5. Table width 100%, fixed layout, wrapping, repeating header, shading, normalized column % summing ~100
            assertTrue("Repeating table header <thead> missing", doc.contains("<thead>"))
            assertTrue("Table shading missing", doc.contains("D9E1F2"))
            assertTrue("Table wrapping missing", doc.contains("overflow-wrap: anywhere"))
            assertTrue("Table fixed layout missing", doc.contains("table-layout: fixed"))
            assertTrue("Table width 100% missing", doc.contains("width: 100%") || doc.contains("width:100%"))
            val colPercents = Regex("""<col[^>]*style="width:\s*([0-9.]+)%""").findAll(doc)
                .map { it.groupValues[1].toDouble() }
                .toList()
            assertEquals("Expected 2 table col elements", 2, colPercents.size)
            assertTrue("Column widths should sum to ~100%, got $colPercents", colPercents.sum() in 98.5..101.5)

            // 6. Inline centered image with data URI, locked aspect ratio
            assertTrue("Embedded PNG data URI missing", doc.contains("data:image/png;base64,"))
            assertTrue("Image max-width 100% missing", doc.contains("max-width: 100%") || doc.contains("max-width:100%"))
            assertTrue("Image height auto missing", doc.contains("height: auto") || doc.contains("height:auto"))

            // 7. Text box content converted into normal document flow
            assertTrue("Text box flow container missing", doc.contains("class=\"textbox-flow\""))
            assertTrue("Text box inner text missing", doc.contains("Inside TextBox Flow"))
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun extractDocxTextPreservesUnicodeAndTables() = runBlocking {
        val tempFile = createRichDocx(File.createTempFile("extract_test_", ".docx"))
        try {
            val text = PdfEngine.extractDocxOrTextFromFile(tempFile, "docx")
            assertTrue("Heading missing in extracted text: $text", text.contains("Sanskrit नमस्ते ગુજરાતી Report"))
            assertTrue("Table header missing in extracted text: $text", text.contains("Header One"))
            assertTrue("Devanagari cell missing in extracted text: $text", text.contains("Cell देवनागरी"))
            assertTrue("Gujarati cell missing in extracted text: $text", text.contains("Cell માહિતી"))
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun wordCategoryAndToolTypesPresent() {
        assertTrue(FileCategory.WORD.matches("docx"))
        assertTrue(FileCategory.WORD.matches("DOCX"))
        assertTrue(FileCategory.WORD.matches("doc"))
        assertTrue(FileCategory.WORD.matches("rtf"))
        assertTrue(FileCategory.WORD.matches("txt"))
        assertFalse(FileCategory.WORD.matches("pdf"))
        assertFalse(FileCategory.WORD.matches("xlsx"))
        assertFalse(FileCategory.WORD.matches("pptx"))

        val tools = ToolType.entries
        assertTrue("WORD_TO_PDF tool must exist", tools.contains(ToolType.WORD_TO_PDF))
        assertTrue("PDF_TO_WORD tool must exist", tools.contains(ToolType.PDF_TO_WORD))
    }
}
