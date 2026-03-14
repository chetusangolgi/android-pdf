package com.rickperuse.reader.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rickperuse.reader.service.PdfWord

@Composable
fun TextSelectionOverlay(
    words: List<PdfWord>,
    modifier: Modifier = Modifier,
    onSearchGoogle: (String) -> Unit,
    onReadFromHere: (Int) -> Unit // word index to start TTS from
) {
    var selectedWordIndex by remember { mutableIntStateOf(-1) }
    var selectionEndIndex by remember { mutableIntStateOf(-1) }
    var showPopup by remember { mutableStateOf(false) }
    var popupOffset by remember { mutableStateOf(Offset.Zero) }
    val clipboardManager = LocalClipboardManager.current

    val selectedText = remember(selectedWordIndex, selectionEndIndex) {
        if (selectedWordIndex < 0) ""
        else {
            val start = minOf(selectedWordIndex, selectionEndIndex.coerceAtLeast(selectedWordIndex))
            val end = maxOf(selectedWordIndex, selectionEndIndex.coerceAtLeast(selectedWordIndex))
            words.filter { it.index in start..end }
                .sortedBy { it.index }
                .joinToString(" ") { it.text }
        }
    }

    Box(modifier = modifier
        .pointerInput(words) {
            detectTapGestures(
                onLongPress = { offset ->
                    // Map touch to PDF word
                    val viewW = size.width.toFloat()
                    val viewH = size.height.toFloat()

                    if (words.isEmpty()) return@detectTapGestures

                    val pageW = words.first().pageWidth
                    val pageH = words.first().pageHeight
                    val scaleX = viewW / pageW
                    val scaleY = viewH / pageH

                    // Find closest word to touch point
                    val touchPdfX = offset.x / scaleX
                    val touchPdfY = offset.y / scaleY

                    var bestDist = Float.MAX_VALUE
                    var bestIdx = -1
                    for (w in words) {
                        val cx = w.x + w.width / 2
                        val cy = w.y + w.height / 2
                        val dx = touchPdfX - cx
                        val dy = touchPdfY - cy
                        val dist = dx * dx + dy * dy
                        if (dist < bestDist) {
                            bestDist = dist
                            bestIdx = w.index
                        }
                    }
                    // Only select if reasonably close (within ~30pt)
                    val threshold = 30f * 30f
                    if (bestDist < threshold * (scaleX * scaleY).coerceAtLeast(1f)) {
                        selectedWordIndex = bestIdx
                        selectionEndIndex = bestIdx
                        popupOffset = offset
                        showPopup = true
                    }
                },
                onTap = {
                    // Dismiss selection
                    selectedWordIndex = -1
                    selectionEndIndex = -1
                    showPopup = false
                }
            )
        }
    ) {
        // Draw selection highlights
        if (selectedWordIndex >= 0 && words.isNotEmpty()) {
            val pageW = words.first().pageWidth
            val pageH = words.first().pageHeight
            val start = minOf(selectedWordIndex, selectionEndIndex.coerceAtLeast(selectedWordIndex))
            val end = maxOf(selectedWordIndex, selectionEndIndex.coerceAtLeast(selectedWordIndex))

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val viewW = constraints.maxWidth.toFloat()
                val viewH = constraints.maxHeight.toFloat()
                val scaleX = viewW / pageW
                val scaleY = viewH / pageH

                words.filter { it.index in start..end }.forEach { w ->
                    val density = LocalDensity.current
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (w.x * scaleX).toInt(),
                                    (w.y * scaleY).toInt()
                                )
                            }
                            .size(
                                width = with(density) { (w.width * scaleX).toDp() },
                                height = with(density) { (w.height * scaleY).toDp() }
                            )
                            .background(Color(0x4400AAFF))
                    )
                }
            }
        }

        // Selection popup
        if (showPopup && selectedText.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .offset {
                        IntOffset(
                            0,
                            (popupOffset.y - 160).toInt().coerceAtLeast(0)
                        )
                    },
                contentAlignment = Alignment.TopCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Selected text preview
                        Text(
                            selectedText.take(60) + if (selectedText.length > 60) "..." else "",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Search Google
                            FilledTonalButton(
                                onClick = {
                                    onSearchGoogle(selectedText)
                                    showPopup = false
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Search, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Search", fontSize = 12.sp)
                            }
                            // Read from here
                            FilledTonalButton(
                                onClick = {
                                    onReadFromHere(selectedWordIndex)
                                    showPopup = false
                                    selectedWordIndex = -1
                                    selectionEndIndex = -1
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Read", fontSize = 12.sp)
                            }
                            // Copy
                            FilledTonalButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(selectedText))
                                    showPopup = false
                                    selectedWordIndex = -1
                                    selectionEndIndex = -1
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
