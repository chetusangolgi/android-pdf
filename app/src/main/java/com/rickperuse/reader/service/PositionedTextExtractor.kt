package com.rickperuse.reader.service

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class PdfWord(
    val text: String,
    val x: Float,      // left edge in PDF points
    val y: Float,      // top edge in PDF points
    val width: Float,
    val height: Float,
    val pageWidth: Float,
    val pageHeight: Float,
    val index: Int      // word index on the page
)

class PositionedTextExtractor : PDFTextStripper() {

    private val words = mutableListOf<PdfWord>()
    private var pageW = 0f
    private var pageH = 0f
    private var wordIndex = 0

    override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
        if (text == null || textPositions.isNullOrEmpty()) return

        // Group text positions into words by splitting on spaces
        val currentWord = StringBuilder()
        var wordStartX = -1f
        var wordMinY = Float.MAX_VALUE
        var wordMaxY = Float.MIN_VALUE
        var wordEndX = 0f

        for (tp in textPositions) {
            val ch = tp.unicode ?: continue
            if (ch.isBlank()) {
                if (currentWord.isNotEmpty()) {
                    words.add(
                        PdfWord(
                            text = currentWord.toString(),
                            x = wordStartX,
                            y = wordMinY,
                            width = wordEndX - wordStartX,
                            height = wordMaxY - wordMinY,
                            pageWidth = pageW,
                            pageHeight = pageH,
                            index = wordIndex++
                        )
                    )
                    currentWord.clear()
                    wordStartX = -1f
                    wordMinY = Float.MAX_VALUE
                    wordMaxY = Float.MIN_VALUE
                }
            } else {
                if (wordStartX < 0f) wordStartX = tp.xDirAdj
                wordEndX = tp.xDirAdj + tp.widthDirAdj
                wordMinY = minOf(wordMinY, tp.yDirAdj - tp.heightDir)
                wordMaxY = maxOf(wordMaxY, tp.yDirAdj)
                currentWord.append(ch)
            }
        }
        // Flush last word
        if (currentWord.isNotEmpty()) {
            words.add(
                PdfWord(
                    text = currentWord.toString(),
                    x = wordStartX,
                    y = wordMinY,
                    width = wordEndX - wordStartX,
                    height = wordMaxY - wordMinY,
                    pageWidth = pageW,
                    pageHeight = pageH,
                    index = wordIndex++
                )
            )
        }
    }

    companion object {
        suspend fun extractWords(filePath: String, pageIndex: Int): List<PdfWord> =
            withContext(Dispatchers.IO) {
                try {
                    val doc = PDDocument.load(File(filePath))
                    doc.use {
                        val page = doc.getPage(pageIndex)
                        val mediaBox = page.mediaBox
                        val extractor = PositionedTextExtractor().apply {
                            startPage = pageIndex + 1
                            endPage = pageIndex + 1
                            sortByPosition = true
                            pageW = mediaBox.width
                            pageH = mediaBox.height
                        }
                        extractor.getText(doc)
                        extractor.words.toList()
                    }
                } catch (e: Exception) {
                    emptyList()
                }
            }

        suspend fun extractPageText(filePath: String, pageIndex: Int): String =
            withContext(Dispatchers.IO) {
                try {
                    val doc = PDDocument.load(File(filePath))
                    doc.use {
                        val stripper = PDFTextStripper().apply {
                            startPage = pageIndex + 1
                            endPage = pageIndex + 1
                        }
                        stripper.getText(doc).trim()
                    }
                } catch (e: Exception) {
                    ""
                }
            }
    }
}
