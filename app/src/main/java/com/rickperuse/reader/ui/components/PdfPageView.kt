package com.rickperuse.reader.ui.components

import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import com.rickperuse.reader.data.model.ReaderTheme
import com.rickperuse.reader.service.PdfWord
import com.rickperuse.reader.service.PositionedTextExtractor
import com.rickperuse.reader.viewmodel.ReaderViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val RENDER_SCALE = 1.5f

@Composable
fun PdfPageView(
    readerVm: ReaderViewModel,
    pageIndex: Int,
    theme: ReaderTheme,
    internalPath: String = "",
    onSearchGoogle: (String) -> Unit = {},
    onReadFromHere: (Int, Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    // Try cache synchronously first to avoid a blank frame
    var bitmap by remember(pageIndex) {
        mutableStateOf(readerVm.getCachedPage(pageIndex, RENDER_SCALE))
    }
    var words by remember(pageIndex) { mutableStateOf<List<PdfWord>>(emptyList()) }

    // Render if not cached, and pre-render adjacent pages
    LaunchedEffect(pageIndex) {
        if (bitmap == null) {
            bitmap = withContext(Dispatchers.IO) {
                readerVm.renderPage(pageIndex, scale = RENDER_SCALE)
            }
        }
        // Pre-render next and previous pages in background
        launch(Dispatchers.IO) { readerVm.renderPage(pageIndex + 1, scale = RENDER_SCALE) }
        launch(Dispatchers.IO) { readerVm.renderPage(pageIndex - 1, scale = RENDER_SCALE) }
    }

    // Extract word positions for text selection
    LaunchedEffect(pageIndex, internalPath) {
        if (internalPath.isNotEmpty()) {
            words = PositionedTextExtractor.extractWords(internalPath, pageIndex)
        }
    }

    val bmp = bitmap
    if (bmp != null) {
        val aspectRatio = bmp.width.toFloat() / bmp.height.toFloat()
        val paint = remember(theme.id) {
            android.graphics.Paint().apply {
                isAntiAlias = true
                isFilterBitmap = true
                theme.pageFilterMatrix?.let {
                    colorFilter = ColorMatrixColorFilter(ColorMatrix(it))
                }
            }
        }

        Box(
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawContext.canvas.nativeCanvas.drawBitmap(
                    bmp,
                    null,
                    android.graphics.RectF(0f, 0f, size.width, size.height),
                    paint
                )
            }

            // Text selection overlay
            if (words.isNotEmpty()) {
                TextSelectionOverlay(
                    words = words,
                    modifier = Modifier.fillMaxSize(),
                    onSearchGoogle = onSearchGoogle,
                    onReadFromHere = { wordIdx ->
                        onReadFromHere(pageIndex, wordIdx)
                    }
                )
            }
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(8.5f / 11f)
        )
    }
}
