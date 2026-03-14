package com.rickperuse.reader.service

import android.content.Context
import android.net.Uri
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PdfTextExtractor(private val context: Context) {

    suspend fun extractPage(uri: Uri, pageIndex: Int): String = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val doc = PDDocument.load(stream)
            doc.use {
                val stripper = PDFTextStripper().apply {
                    startPage = pageIndex + 1
                    endPage = pageIndex + 1
                }
                stripper.getText(doc).trim()
            }
        } ?: ""
    }

    suspend fun extractAll(uri: Uri): String = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val doc = PDDocument.load(stream)
            doc.use {
                PDFTextStripper().getText(doc).trim()
            }
        } ?: ""
    }

    suspend fun extractPageRange(uri: Uri, startPage: Int, endPage: Int): String =
        withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val doc = PDDocument.load(stream)
                doc.use {
                    val stripper = PDFTextStripper().apply {
                        this.startPage = startPage + 1
                        this.endPage = endPage + 1
                    }
                    stripper.getText(doc).trim()
                }
            } ?: ""
        }
}
