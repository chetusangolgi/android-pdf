package com.rickperuse.reader.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rickperuse.reader.viewmodel.ReaderViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    readerVm: ReaderViewModel,
    onOpenReader: () -> Unit
) {
    val context = LocalContext.current
    val state by readerVm.state.collectAsState()
    val recentDocs by readerVm.recentDocuments.collectAsState(initial = emptyList())
    var showClearAllDialog by remember { mutableStateOf(false) }

    val bg = MaterialTheme.colorScheme.background
    val surface = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onBackground
    val accent = MaterialTheme.colorScheme.primary

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            var fileName = "document.pdf"
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) fileName = cursor.getString(idx) ?: fileName
                }
            }
            readerVm.openPdf(uri, fileName)
        }
    }

    LaunchedEffect(state.pageCount) {
        if (state.pageCount > 0 && !state.isLoading) onOpenReader()
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("Clear Library") },
            text = { Text("All saved PDFs and reading history will be deleted. This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = { readerVm.clearAllHistory(); showClearAllDialog = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete All") }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(bg),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // Hero section
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                accent.copy(alpha = 0.12f),
                                bg
                            )
                        )
                    )
                    .statusBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(38.dp),
                            tint = bg
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Rick Peruse",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Your personal PDF library",
                        fontSize = 14.sp,
                        color = textColor.copy(alpha = 0.5f)
                    )
                }
            }
        }

        // Open PDF button
        item {
            Button(
                onClick = { launcher.launch(arrayOf("application/pdf")) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                enabled = !state.isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = accent)
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = bg,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Opening...", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = bg)
                } else {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp), tint = bg)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open PDF", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = bg)
                }
            }

            state.error?.let { err ->
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    err,
                    modifier = Modifier.padding(horizontal = 24.dp),
                    color = Color(0xFFEF4444),
                    fontSize = 13.sp
                )
            }
        }

        // Library header
        if (recentDocs.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(28.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Library",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { showClearAllDialog = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            Icons.Default.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = Color(0xFFEF4444).copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "Clear",
                            fontSize = 13.sp,
                            color = Color(0xFFEF4444).copy(alpha = 0.7f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            items(recentDocs, key = { it.documentId }) { doc ->
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { value ->
                        if (value == SwipeToDismissBoxValue.EndToStart) {
                            readerVm.deleteDocument(doc.documentId, doc.internalPath)
                            true
                        } else false
                    }
                )

                SwipeToDismissBox(
                    state = dismissState,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    backgroundContent = {
                        val swipeColor by animateColorAsState(
                            targetValue = if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart)
                                Color(0xFFEF4444) else surface,
                            animationSpec = tween(150),
                            label = "swipe_bg"
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(16.dp))
                                .background(swipeColor),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Delete",
                                modifier = Modifier.padding(end = 24.dp),
                                tint = Color.White
                            )
                        }
                    },
                    enableDismissFromStartToEnd = false
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (doc.internalPath.isNotEmpty()) {
                                    readerVm.openFromInternal(doc.internalPath, doc.fileName)
                                }
                            },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp),
                                    tint = accent
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    doc.fileName.removeSuffix(".pdf"),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = textColor
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Page ${doc.currentPage + 1} of ${doc.totalPages}",
                                    fontSize = 12.sp,
                                    color = textColor.copy(alpha = 0.45f)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { doc.percentComplete.toFloat() / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = accent,
                                    trackColor = accent.copy(alpha = 0.12f)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                "${doc.percentComplete.roundToInt()}%",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                }
            }
        } else {
            item {
                Spacer(modifier = Modifier.height(40.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.LibraryBooks,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = textColor.copy(alpha = 0.15f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "Your library is empty",
                        fontSize = 15.sp,
                        color = textColor.copy(alpha = 0.35f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Open a PDF to get started",
                        fontSize = 13.sp,
                        color = textColor.copy(alpha = 0.25f)
                    )
                }
            }
        }
    }
}
