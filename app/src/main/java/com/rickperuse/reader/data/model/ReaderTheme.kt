package com.rickperuse.reader.data.model

import androidx.compose.ui.graphics.Color

data class ReaderTheme(
    val id: String,
    val name: String,
    val background: Color,
    val surface: Color,
    val text: Color,
    val accent: Color,
    val highlight: Color = Color(0xFFFFFFFF),
    val pageFilterMatrix: FloatArray? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ReaderTheme) return false
        return id == other.id
    }

    override fun hashCode() = id.hashCode()
}

/**
 * Tint matrix that multiplies white PDF page pixels by the theme background color.
 * White (255,255,255) → bgColor, Black (0,0,0) → stays black.
 * bg values are in 0–255 range.
 */
private fun tintMatrix(r: Int, g: Int, b: Int): FloatArray = floatArrayOf(
    r / 255f, 0f, 0f, 0f, 0f,
    0f, g / 255f, 0f, 0f, 0f,
    0f, 0f, b / 255f, 0f, 0f,
    0f, 0f, 0f, 1f, 0f
)

/** Full invert matrix for dark themes. */
private val invertMatrix = floatArrayOf(
    -1f, 0f, 0f, 0f, 255f,
    0f, -1f, 0f, 0f, 255f,
    0f, 0f, -1f, 0f, 255f,
    0f, 0f, 0f, 1f, 0f
)

/**
 * Invert + tint: inverts then multiplies by bg color for dark themed pages.
 * Black text on white → white text on dark bg, then tinted.
 */
private fun darkTintMatrix(r: Int, g: Int, b: Int): FloatArray = floatArrayOf(
    -r / 255f, 0f, 0f, 0f, r.toFloat(),
    0f, -g / 255f, 0f, 0f, g.toFloat(),
    0f, 0f, -b / 255f, 0f, b.toFloat(),
    0f, 0f, 0f, 1f, 0f
)

// Exact ports of BUILT_IN_THEMES from src/types/theme.ts
val BuiltInThemes = listOf(
    ReaderTheme(
        id = "light",
        name = "Clean Light",
        background = Color(0xFFFFFFFF),
        surface = Color(0xFFF3F4F6),
        text = Color(0xFF1A1A1A),
        accent = Color(0xFF2563EB),
        highlight = Color(0xFFFFBF24),
        pageFilterMatrix = null // white PDF looks native
    ),
    ReaderTheme(
        id = "ultra-dark",
        name = "Ultra-Dark Charcoal",
        background = Color(0xFF1A1A1A),
        surface = Color(0xFF2A2A2A),
        text = Color(0xFFF4F4F4),
        accent = Color(0xFF6BA3F7),
        highlight = Color(0xFFFFBF24),
        pageFilterMatrix = invertMatrix
    ),
    ReaderTheme(
        id = "warm-sepia",
        name = "Classic Warm Sepia",
        background = Color(0xFFE5C287),
        surface = Color(0xFFD9B577),
        text = Color(0xFF222222),
        accent = Color(0xFF8B4513),
        highlight = Color(0xFFD4A047),
        // Tint white → #E5C287 (r=229, g=194, b=135)
        pageFilterMatrix = tintMatrix(229, 194, 135)
    ),
    ReaderTheme(
        id = "dyslexia-peach",
        name = "Dyslexia Peach",
        background = Color(0xFFEDD1B0),
        surface = Color(0xFFE0C29E),
        text = Color(0xFF000000),
        accent = Color(0xFFA0522D),
        highlight = Color(0xFFDCA068),
        // Tint white → #EDD1B0 (r=237, g=209, b=176)
        pageFilterMatrix = tintMatrix(237, 209, 176)
    ),
    ReaderTheme(
        id = "dyslexia-yellow",
        name = "Dyslexia Yellow",
        background = Color(0xFFF8FD89),
        surface = Color(0xFFECF07A),
        text = Color(0xFF000000),
        accent = Color(0xFF8B8000),
        highlight = Color(0xFFE0E070),
        // Tint white → #F8FD89 (r=248, g=253, b=137)
        pageFilterMatrix = tintMatrix(248, 253, 137)
    ),
    ReaderTheme(
        id = "dyslexia-green",
        name = "Dyslexia Green",
        background = Color(0xFFA8F29A),
        surface = Color(0xFF96E088),
        text = Color(0xFF000000),
        accent = Color(0xFF2E7D32),
        highlight = Color(0xFF80C878),
        // Tint white → #A8F29A (r=168, g=242, b=154)
        pageFilterMatrix = tintMatrix(168, 242, 154)
    )
)
