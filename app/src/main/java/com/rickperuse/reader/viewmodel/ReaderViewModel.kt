package com.rickperuse.reader.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rickperuse.reader.data.db.AppDatabase
import com.rickperuse.reader.data.model.Bookmark
import com.rickperuse.reader.data.model.ReadingProgress
import com.rickperuse.reader.util.PdfBitmapCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class ReaderState(
    val uri: Uri? = null,
    val fileName: String = "",
    val pageCount: Int = 0,
    val currentPage: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null,
    val internalPath: String = ""
)

class ReaderViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.getInstance(app)
    private val cache = PdfBitmapCache()
    private var renderer: PdfRenderer? = null

    private val _state = MutableStateFlow(ReaderState())
    val state = _state.asStateFlow()

    val bookmarks: Flow<List<Bookmark>>
        get() {
            val docId = documentId() ?: return flowOf(emptyList())
            return db.bookmarkDao().getBookmarks(docId)
        }

    val recentDocuments = db.progressDao().getAllProgress()

    fun openPdf(uri: Uri, fileName: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val internalPath = withContext(Dispatchers.IO) {
                    renderer?.close()
                    cache.clear()

                    // Copy PDF to internal storage
                    val app = getApplication<Application>()
                    val pdfDir = File(app.filesDir, "pdfs")
                    pdfDir.mkdirs()
                    val destFile = File(pdfDir, fileName)
                    if (!destFile.exists()) {
                        app.contentResolver.openInputStream(uri)?.use { input ->
                            destFile.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                    }

                    // Open from internal copy
                    val fd = ParcelFileDescriptor.open(destFile, ParcelFileDescriptor.MODE_READ_ONLY)
                    renderer = PdfRenderer(fd)
                    destFile.absolutePath
                }

                val pageCount = renderer!!.pageCount
                val docId = "${fileName}::${pageCount}"

                // Restore reading progress
                val progress = withContext(Dispatchers.IO) {
                    db.progressDao().getProgress(docId)
                }

                _state.update {
                    it.copy(
                        uri = uri,
                        fileName = fileName,
                        pageCount = pageCount,
                        currentPage = progress?.currentPage ?: 0,
                        isLoading = false,
                        internalPath = internalPath
                    )
                }

                // Save progress with internal path
                withContext(Dispatchers.IO) {
                    db.progressDao().upsert(
                        ReadingProgress(
                            documentId = docId,
                            fileName = fileName,
                            currentPage = progress?.currentPage ?: 0,
                            totalPages = pageCount,
                            internalPath = internalPath
                        )
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(isLoading = false, error = e.message ?: "Failed to open PDF")
                }
            }
        }
    }

    fun openFromInternal(internalPath: String, fileName: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                withContext(Dispatchers.IO) {
                    renderer?.close()
                    cache.clear()
                    val file = File(internalPath)
                    if (!file.exists()) throw Exception("PDF file not found")
                    val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                    renderer = PdfRenderer(fd)
                }

                val pageCount = renderer!!.pageCount
                val docId = "${fileName}::${pageCount}"

                val progress = withContext(Dispatchers.IO) {
                    db.progressDao().getProgress(docId)
                }

                _state.update {
                    it.copy(
                        uri = null,
                        fileName = fileName,
                        pageCount = pageCount,
                        currentPage = progress?.currentPage ?: 0,
                        isLoading = false,
                        internalPath = internalPath
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(isLoading = false, error = e.message ?: "Failed to open PDF")
                }
            }
        }
    }

    fun getCachedPage(pageIndex: Int, scale: Float): Bitmap? = cache.get(pageIndex, scale)

    suspend fun renderPage(pageIndex: Int, scale: Float = 2f): Bitmap? {
        // Check cache first
        cache.get(pageIndex, scale)?.let { return it }

        return withContext(Dispatchers.IO) {
            try {
                val r = renderer ?: return@withContext null
                if (pageIndex < 0 || pageIndex >= r.pageCount) return@withContext null
                val page = r.openPage(pageIndex)
                val bitmap = Bitmap.createBitmap(
                    (page.width * scale).toInt(),
                    (page.height * scale).toInt(),
                    Bitmap.Config.ARGB_8888
                )
                bitmap.eraseColor(android.graphics.Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                cache.put(pageIndex, scale, bitmap)
                bitmap
            } catch (e: Exception) {
                null
            }
        }
    }

    fun getPageDimensions(pageIndex: Int): Pair<Int, Int>? {
        val r = renderer ?: return null
        return try {
            val page = r.openPage(pageIndex)
            val dims = page.width to page.height
            page.close()
            dims
        } catch (e: Exception) {
            null
        }
    }

    fun setCurrentPage(page: Int) {
        _state.update { it.copy(currentPage = page.coerceIn(0, it.pageCount - 1)) }
        saveProgress()
    }

    fun toggleBookmark() {
        val docId = documentId() ?: return
        val page = _state.value.currentPage
        viewModelScope.launch(Dispatchers.IO) {
            if (db.bookmarkDao().isBookmarked(docId, page)) {
                db.bookmarkDao().deleteByPage(docId, page)
            } else {
                db.bookmarkDao().insert(
                    Bookmark(
                        documentId = docId,
                        pageIndex = page,
                        label = "Page ${page + 1}"
                    )
                )
            }
        }
    }

    suspend fun isCurrentPageBookmarked(): Boolean {
        val docId = documentId() ?: return false
        return db.bookmarkDao().isBookmarked(docId, _state.value.currentPage)
    }

    private fun saveProgress() {
        val s = _state.value
        val docId = documentId() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            // Preserve existing internalPath
            val existing = db.progressDao().getProgress(docId)
            db.progressDao().upsert(
                ReadingProgress(
                    documentId = docId,
                    fileName = s.fileName,
                    currentPage = s.currentPage,
                    totalPages = s.pageCount,
                    internalPath = existing?.internalPath ?: ""
                )
            )
        }
    }

    fun deleteDocument(documentId: String, internalPath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.progressDao().delete(documentId)
            db.bookmarkDao().deleteAll(documentId)
            // Delete the internal PDF file
            if (internalPath.isNotEmpty()) {
                File(internalPath).delete()
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            val allDocs = db.progressDao().getAllProgressOnce()
            for (doc in allDocs) {
                if (doc.internalPath.isNotEmpty()) {
                    File(doc.internalPath).delete()
                }
            }
            db.progressDao().deleteAll()
        }
    }

    private fun documentId(): String? {
        val s = _state.value
        if (s.fileName.isEmpty() || s.pageCount == 0) return null
        return "${s.fileName}::${s.pageCount}"
    }

    override fun onCleared() {
        renderer?.close()
        cache.clear()
    }
}
