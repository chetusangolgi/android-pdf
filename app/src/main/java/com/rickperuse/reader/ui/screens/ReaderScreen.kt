package com.rickperuse.reader.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rickperuse.reader.ui.components.GoogleSearchSheet
import com.rickperuse.reader.ui.components.PdfPageView
import com.rickperuse.reader.ui.components.ThemePanel
import com.rickperuse.reader.ui.components.TtsControls
import com.rickperuse.reader.viewmodel.ReaderViewModel
import com.rickperuse.reader.viewmodel.ThemeViewModel
import com.rickperuse.reader.viewmodel.TtsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    readerVm: ReaderViewModel,
    themeVm: ThemeViewModel,
    ttsVm: TtsViewModel,
    onBack: () -> Unit
) {
    val readerState by readerVm.state.collectAsState()
    val theme by themeVm.activeTheme.collectAsState()
    val ttsState by ttsVm.state.collectAsState()
    val bookmarks by readerVm.bookmarks.collectAsState(initial = emptyList())

    var controlsVisible by remember { mutableStateOf(true) }
    var showSidebar by remember { mutableStateOf(false) }
    var sidebarTab by remember { mutableStateOf("theme") }
    var searchQuery by remember { mutableStateOf<String?>(null) }

    // Zoom state — only activates on two-finger pinch, never fights single-finger scroll
    var zoom by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = readerState.currentPage
    )
    val scope = rememberCoroutineScope()

    val visiblePage by remember { derivedStateOf { listState.firstVisibleItemIndex } }

    LaunchedEffect(visiblePage) {
        readerVm.setCurrentPage(visiblePage)
    }

    // Animated control visibility
    val topBarAlpha by animateFloatAsState(
        targetValue = if (controlsVisible) 1f else 0f,
        animationSpec = tween(250),
        label = "topbar"
    )
    val bottomBarAlpha by animateFloatAsState(
        targetValue = if (controlsVisible) 1f else 0f,
        animationSpec = tween(250),
        label = "bottombar"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(theme.background.value))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                if (!showSidebar) controlsVisible = !controlsVisible
                if (showSidebar) showSidebar = false
            }
    ) {
        // PDF pages — pinch zoom via pointerInput (only 2+ fingers), scroll via LazyColumn
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        // Wait for first finger down
                        awaitFirstDown(requireUnconsumed = false)
                        // Track whether a second finger arrives
                        var pinching = false
                        do {
                            val event = awaitPointerEvent()
                            val fingerCount = event.changes.count { it.pressed }
                            if (fingerCount >= 2) {
                                pinching = true
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()

                                val newZoom = (zoom * zoomChange).coerceIn(1f, 5f)
                                zoom = newZoom

                                if (newZoom > 1f) {
                                    val maxX = (newZoom - 1f) * size.width / 2f
                                    val maxY = (newZoom - 1f) * size.height / 2f
                                    offset = Offset(
                                        x = (offset.x + panChange.x).coerceIn(-maxX, maxX),
                                        y = (offset.y + panChange.y).coerceIn(-maxY, maxY)
                                    )
                                } else {
                                    offset = Offset.Zero
                                }

                                // Consume so scroll doesn't fire during pinch
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        } while (event.changes.any { it.pressed })

                        // Snap back to 1x if barely zoomed
                        if (zoom < 1.05f) {
                            zoom = 1f
                            offset = Offset.Zero
                        }
                    }
                }
                .graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = offset.x
                    translationY = offset.y
                }
        ) {
            LazyColumn(
                state = listState,
                userScrollEnabled = zoom <= 1.05f,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = 72.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items(readerState.pageCount) { pageIndex ->
                    PdfPageView(
                        readerVm = readerVm,
                        pageIndex = pageIndex,
                        theme = theme,
                        internalPath = readerState.internalPath,
                        onSearchGoogle = { query -> searchQuery = query },
                        onReadFromHere = { page, wordIdx ->
                            if (readerState.internalPath.isNotEmpty()) {
                                ttsVm.playFromWord(readerState.internalPath, page, wordIdx)
                            }
                        }
                    )
                }
            }
        }

        // Top bar — frosted glass floating
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = topBarAlpha }
                .align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(theme.background.value).copy(alpha = 0.97f),
                                Color(theme.background.value).copy(alpha = 0f)
                            )
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(theme.text.value)
                        )
                    }
                    Text(
                        text = readerState.fileName.removeSuffix(".pdf"),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(theme.text.value)
                    )
                    // Page indicator pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(theme.text.value).copy(alpha = 0.08f))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            "${readerState.currentPage + 1} / ${readerState.pageCount}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(theme.text.value).copy(alpha = 0.7f)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
            }
        }

        // Thin progress line at very top
        LinearProgressIndicator(
            progress = {
                if (readerState.pageCount > 0)
                    (readerState.currentPage + 1).toFloat() / readerState.pageCount
                else 0f
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .align(Alignment.TopCenter),
            color = Color(theme.accent.value),
            trackColor = Color.Transparent
        )

        // Bottom toolbar — floating pill
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
                .graphicsLayer { alpha = bottomBarAlpha }
        ) {
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = Color(theme.surface.value).copy(alpha = 0.95f),
                shadowElevation = 12.dp,
                tonalElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ToolbarButton(
                        icon = Icons.Default.Palette,
                        label = "Theme",
                        tint = if (showSidebar && sidebarTab == "theme") Color(theme.accent.value) else Color(theme.text.value),
                        onClick = {
                            if (showSidebar && sidebarTab == "theme") {
                                showSidebar = false
                            } else {
                                sidebarTab = "theme"
                                showSidebar = true
                            }
                        }
                    )
                    ToolbarButton(
                        icon = Icons.Default.VolumeUp,
                        label = "Read",
                        tint = if (showSidebar && sidebarTab == "tts") Color(theme.accent.value) else Color(theme.text.value),
                        onClick = {
                            if (showSidebar && sidebarTab == "tts") {
                                showSidebar = false
                            } else {
                                sidebarTab = "tts"
                                showSidebar = true
                            }
                        }
                    )
                    val isBookmarked = bookmarks.any { it.pageIndex == readerState.currentPage }
                    ToolbarButton(
                        icon = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        label = "Mark",
                        tint = if (isBookmarked) Color(theme.accent.value) else Color(theme.text.value),
                        onClick = { readerVm.toggleBookmark() }
                    )
                    ToolbarButton(
                        icon = Icons.Default.List,
                        label = "Marks",
                        tint = if (showSidebar && sidebarTab == "bookmarks") Color(theme.accent.value) else Color(theme.text.value),
                        onClick = {
                            if (showSidebar && sidebarTab == "bookmarks") {
                                showSidebar = false
                            } else {
                                sidebarTab = "bookmarks"
                                showSidebar = true
                            }
                        }
                    )
                    // Reset zoom
                    AnimatedVisibility(visible = zoom > 1.05f) {
                        ToolbarButton(
                            icon = Icons.Default.FitScreen,
                            label = "Fit",
                            tint = Color(theme.accent.value),
                            onClick = {
                                zoom = 1f
                                offset = Offset.Zero
                            }
                        )
                    }
                }
            }
        }

        // Sidebar sheet
        AnimatedVisibility(
            visible = showSidebar,
            enter = slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 400f)
            ),
            exit = slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = tween(200)
            ),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Surface(
                modifier = Modifier
                    .width(300.dp)
                    .fillMaxHeight(),
                color = Color(theme.surface.value),
                shadowElevation = 16.dp,
                shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(start = 20.dp, end = 8.dp, top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            when (sidebarTab) {
                                "theme" -> "Themes"
                                "tts" -> "Read Aloud"
                                "bookmarks" -> "Bookmarks"
                                else -> ""
                            },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(theme.text.value)
                        )
                        IconButton(onClick = { showSidebar = false }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Close",
                                tint = Color(theme.text.value).copy(alpha = 0.6f)
                            )
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        color = Color(theme.text.value).copy(alpha = 0.08f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    when (sidebarTab) {
                        "theme" -> ThemePanel(
                            themes = themeVm.themes,
                            activeTheme = theme,
                            onSelect = { themeVm.setTheme(it) }
                        )
                        "tts" -> TtsControls(
                            ttsState = ttsState,
                            theme = theme,
                            onPlay = {
                                if (readerState.internalPath.isNotEmpty()) {
                                    ttsVm.playPageFromFile(readerState.internalPath, readerState.currentPage)
                                } else {
                                    readerState.uri?.let { ttsVm.playPage(it, readerState.currentPage) }
                                }
                            },
                            onPause = { ttsVm.pause() },
                            onResume = { ttsVm.resume() },
                            onStop = { ttsVm.stop() },
                            onSpeedChange = { ttsVm.setSpeed(it) },
                            onPitchChange = { ttsVm.setPitch(it) }
                        )
                        "bookmarks" -> BookmarksList(
                            bookmarks = bookmarks,
                            theme = theme,
                            onJump = { page ->
                                scope.launch { listState.animateScrollToItem(page) }
                                showSidebar = false
                            }
                        )
                    }
                }
            }
        }
    }

    // Google search bottom sheet
    searchQuery?.let { query ->
        GoogleSearchSheet(
            query = query,
            onDismiss = { searchQuery = null }
        )
    }
}

@Composable
private fun ToolbarButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun BookmarksList(
    bookmarks: List<com.rickperuse.reader.data.model.Bookmark>,
    theme: com.rickperuse.reader.data.model.ReaderTheme,
    onJump: (Int) -> Unit
) {
    if (bookmarks.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(40.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.BookmarkBorder,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = Color(theme.text.value).copy(alpha = 0.2f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "No bookmarks yet",
                    fontSize = 14.sp,
                    color = Color(theme.text.value).copy(alpha = 0.4f)
                )
                Text(
                    "Tap the bookmark icon while reading",
                    fontSize = 12.sp,
                    color = Color(theme.text.value).copy(alpha = 0.3f)
                )
            }
        }
    } else {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            bookmarks.forEach { bm ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onJump(bm.pageIndex) }
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Bookmark,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = Color(theme.accent.value)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            bm.label,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(theme.text.value)
                        )
                        Text(
                            "Page ${bm.pageIndex + 1}",
                            fontSize = 12.sp,
                            color = Color(theme.text.value).copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }
}
